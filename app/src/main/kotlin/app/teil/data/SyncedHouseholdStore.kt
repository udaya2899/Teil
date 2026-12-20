package app.teil.data

import android.content.Context
import android.util.Log
import androidx.glance.appwidget.updateAll
import app.teil.domain.CapacityLevel
import app.teil.domain.CostReaction
import app.teil.domain.HouseholdAction
import app.teil.domain.HouseholdEngine
import app.teil.domain.HouseholdSession
import app.teil.domain.HouseholdState
import app.teil.domain.InviteLinkCodec
import app.teil.domain.Member
import app.teil.domain.MemberColorSlot
import app.teil.domain.Round
import app.teil.domain.RoundStatus
import app.teil.domain.SampleHousehold
import app.teil.domain.SensoryProfile
import app.teil.widget.NextUpWidget
import app.teil.widget.QuickLogWidget
import com.google.firebase.Firebase
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.io.File
import java.util.UUID

/**
 * Local-first HouseholdStore backed by Firebase Auth (Anonymous + optional email linking)
 * and Cloud Firestore EU (Standard edition with persistent offline cache).
 *
 * Every action applies locally first (<16ms UI & Glance widget feedback), persists to
 * `teil_household_v1.json`, and syncs targeted entity documents to Firestore in the background.
 */
class SyncedHouseholdStore(
  private val appContext: Context,
  private val storageFile: File = File(appContext.filesDir, "teil_household_v1.json"),
  private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : HouseholdStore {
  private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  private val auth: FirebaseAuth by lazy { Firebase.auth }
  private val db: FirebaseFirestore by lazy {
    Firebase.firestore.also { instance ->
      runCatching {
        instance.firestoreSettings = firestoreSettings {
          setLocalCacheSettings(persistentCacheSettings {})
        }
      }
    }
  }

  private var session: HouseholdSession = HouseholdSession(loadCachedOrSeed())
  private val _state = MutableStateFlow(session.state)
  override val state: StateFlow<HouseholdState> = _state.asStateFlow()

  private val _onboardingState = MutableStateFlow<OnboardingState>(OnboardingState.Loading)
  override val onboardingState: StateFlow<OnboardingState> = _onboardingState.asStateFlow()

  private val _syncStatus = MutableStateFlow(SyncStatus.LOCAL_ONLY)
  override val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

  private val _linkedEmail = MutableStateFlow<String?>(null)
  override val linkedEmail: StateFlow<String?> = _linkedEmail.asStateFlow()

  // Live snapshot cache for multi-collection assembly
  private val listeners = mutableListOf<ListenerRegistration>()
  private var activeHouseholdId: String? = null
  private var activeUid: String? = null
  private var householdData: Map<String, Any>? = null
  private var memberDocs: List<Map<String, Any>> = emptyList()
  private var privateCostsData: Map<String, Any>? = null
  private var choreDocs: List<Map<String, Any>> = emptyList()
  private var roundDocs: List<Map<String, Any>> = emptyList()
  private var contributionDocs: List<Map<String, Any>> = emptyList()
  private var proposalDocs: List<Map<String, Any>> = emptyList()
  private var capacityChangedAtMs: Long = System.currentTimeMillis()
  private var isLocalDemoMode: Boolean = false

  init {
    bootstrapSession()
  }

  private fun bootstrapSession() {
    val savedHouseholdId = prefs.getString(KEY_HOUSEHOLD_ID, null)
    val savedDemo = prefs.getBoolean(KEY_DEMO_MODE, false)
    val currentUser = runCatching { auth.currentUser }.getOrNull()
    _linkedEmail.value = currentUser?.email?.takeIf { it.isNotBlank() }

    when {
      savedDemo -> {
        isLocalDemoMode = true
        _syncStatus.value = SyncStatus.LOCAL_ONLY
        _onboardingState.value = OnboardingState.Ready(householdId = "local-demo", isLocalDemo = true)
      }
      !savedHouseholdId.isNullOrBlank() && currentUser != null -> {
        _onboardingState.value = OnboardingState.Ready(householdId = savedHouseholdId, isLocalDemo = false)
        attachHouseholdListeners(savedHouseholdId, currentUser.uid)
      }
      currentUser != null -> {
        // Recover household automatically if user is already signed in
        _onboardingState.value = OnboardingState.Loading
        scope.launch {
          val recoveredId = runCatching { findHouseholdForUid(currentUser.uid) }.getOrNull()
          if (recoveredId != null) {
            prefs.edit().putString(KEY_HOUSEHOLD_ID, recoveredId).putBoolean(KEY_DEMO_MODE, false).apply()
            _onboardingState.value = OnboardingState.Ready(householdId = recoveredId, isLocalDemo = false)
            attachHouseholdListeners(recoveredId, currentUser.uid)
          } else {
            _onboardingState.value = OnboardingState.NeedsSetup
          }
        }
      }
      else -> {
        _onboardingState.value = OnboardingState.NeedsSetup
      }
    }
  }

  override fun enterLocalPreview() {
    detachListeners()
    isLocalDemoMode = true
    prefs.edit().remove(KEY_HOUSEHOLD_ID).putBoolean(KEY_DEMO_MODE, true).apply()
    session = HouseholdSession(SampleHousehold.initial)
    _state.value = session.state
    _syncStatus.value = SyncStatus.LOCAL_ONLY
    _onboardingState.value = OnboardingState.Ready(householdId = "local-demo", isLocalDemo = true)
    scope.launch { persistAndRefreshWidgets(session.state) }
  }

  @Synchronized
  override fun resetForTesting(initialState: HouseholdState) {
    detachListeners()
    isLocalDemoMode = true
    prefs.edit().remove(KEY_HOUSEHOLD_ID).putBoolean(KEY_DEMO_MODE, true).apply()
    session = HouseholdSession(initialState)
    _state.value = initialState
    _syncStatus.value = SyncStatus.LOCAL_ONLY
    _onboardingState.value = OnboardingState.Ready(householdId = "local-test", isLocalDemo = true)
    if (storageFile.exists()) storageFile.delete()
  }

  override suspend fun createHousehold(
    memberName: String,
    householdName: String,
    includeStarterChores: Boolean,
  ): Result<Unit> = runCatching {
    val cleanName = memberName.trim().take(40).ifEmpty { error("Please enter your name.") }
    val cleanHouse = householdName.trim().take(64).ifEmpty { "Home" }
    val user = ensureSignedIn()
    val uid = user.uid
    val nowMs = System.currentTimeMillis()
    val householdId = "hh-${UUID.randomUUID().toString().take(12)}"
    val inviteCode = InviteLinkCodec.generateInviteCode()

    val houseRef = db.collection("households").document(householdId)
    houseRef.set(
      FirestoreMappers.householdCreateMap(
        name = cleanHouse,
        creatorUid = uid,
        inviteCode = inviteCode,
        nowMs = nowMs,
      ),
    ).await()

    val me = Member(
      id = uid,
      name = cleanName,
      colorSlot = MemberColorSlot.ORANGE,
      capacity = CapacityLevel.FULL,
    )
    val batch = db.batch()
    batch.set(
      houseRef.collection("members").document(uid),
      FirestoreMappers.memberMap(me, SensoryProfile.CALM, nowMs, nowMs),
    )
    batch.set(
      houseRef.collection("privateCosts").document(uid),
      FirestoreMappers.privateCostsMap(emptyMap(), nowMs),
    )

    val starterChores = if (includeStarterChores) FirestoreMappers.starterChores(householdId.takeLast(6)) else emptyList()
    val starterRounds = starterChores.mapIndexed { idx, chore ->
      Round(
        id = "r-${householdId.takeLast(6)}-$idx",
        chore = chore,
        status = RoundStatus.READY,
        readySinceLabel = "ready today",
      )
    }
    starterChores.forEach { chore ->
      batch.set(
        houseRef.collection("chores").document(chore.id),
        FirestoreMappers.choreMap(chore, createdByUid = uid, nowMs = nowMs),
      )
    }
    starterRounds.forEach { round ->
      batch.set(
        houseRef.collection("rounds").document(round.id),
        FirestoreMappers.roundMap(round, readySinceEpochMs = nowMs, nowMs = nowMs),
      )
    }
    batch.commit().await()

    val initialState = HouseholdEngine.applySuggestionRanker(
      HouseholdState(
        householdName = cleanHouse,
        currentMemberId = uid,
        members = listOf(me),
        chores = starterChores,
        rounds = starterRounds,
        contributions = emptyList(),
        proposals = emptyList(),
        activeInvitation = null,
        householdId = householdId,
        inviteCode = inviteCode,
      ),
    )
    activateLiveHousehold(householdId, uid, initialState)
  }

  override suspend fun joinHousehold(
    memberName: String,
    inviteRaw: String,
  ): Result<Unit> = runCatching {
    val cleanName = memberName.trim().take(40).ifEmpty { error("Please enter your name.") }
    val parsed = InviteLinkCodec.decode(inviteRaw)
      ?: error("Could not read that invite. Scan the QR code or paste the invite link from your partner's phone.")
    val user = ensureSignedIn()
    val uid = user.uid
    val nowMs = System.currentTimeMillis()
    val houseRef = db.collection("households").document(parsed.householdId)

    // Proof-of-possession join validated by firestore.rules isValidQrInviteJoinUpdate()
    houseRef.update(
      mapOf(
        "memberUids" to FieldValue.arrayUnion(uid),
        "lastJoinCode" to parsed.inviteCode,
        "updatedAtEpochMs" to nowMs,
      ),
    ).await()

    val existingMembers = houseRef.collection("members").get().await()
    val takenSlots = existingMembers.documents.mapNotNull { it.getString("colorSlot") }.toSet()
    val mySlot = if (MemberColorSlot.ORANGE.name in takenSlots) MemberColorSlot.LILAC else MemberColorSlot.ORANGE

    val me = Member(
      id = uid,
      name = cleanName,
      colorSlot = mySlot,
      capacity = CapacityLevel.FULL,
    )
    val batch = db.batch()
    batch.set(
      houseRef.collection("members").document(uid),
      FirestoreMappers.memberMap(me, SensoryProfile.CALM, nowMs, nowMs),
    )
    batch.set(
      houseRef.collection("privateCosts").document(uid),
      FirestoreMappers.privateCostsMap(emptyMap(), nowMs),
    )
    batch.commit().await()

    val houseSnap = houseRef.get().await()
    val initialState = HouseholdState(
      householdName = houseSnap.getString("name").orEmpty().ifBlank { "Home" },
      currentMemberId = uid,
      members = listOf(me),
      chores = emptyList(),
      rounds = emptyList(),
      contributions = emptyList(),
      proposals = emptyList(),
      activeInvitation = null,
      householdId = parsed.householdId,
      inviteCode = houseSnap.getString("inviteCode"),
    )
    activateLiveHousehold(parsed.householdId, uid, initialState)
  }

  override suspend fun linkEmailAccount(email: String, password: String): Result<Unit> = runCatching {
    val cleanEmail = email.trim()
    if (!cleanEmail.contains("@") || password.length < 6) {
      error("Enter a valid email and a password of at least 6 characters.")
    }
    val user = ensureSignedIn()
    val credential = EmailAuthProvider.getCredential(cleanEmail, password)
    user.linkWithCredential(credential).await()
    _linkedEmail.value = user.email ?: cleanEmail
  }

  override suspend fun signInWithEmail(email: String, password: String): Result<Unit> = runCatching {
    val cleanEmail = email.trim()
    if (!cleanEmail.contains("@") || password.length < 6) {
      error("Enter your linked email and password.")
    }
    val result = auth.signInWithEmailAndPassword(cleanEmail, password).await()
    val uid = result.user?.uid ?: error("Sign-in did not return an account.")
    _linkedEmail.value = result.user?.email ?: cleanEmail
    val householdId = findHouseholdForUid(uid)
      ?: error("Signed in, but no household was found for this email.")

    val placeholder = session.state.copy(currentMemberId = uid, householdId = householdId)
    activateLiveHousehold(householdId, uid, placeholder)
  }

  @Synchronized
  override fun dispatch(action: HouseholdAction) {
    val previousState = session.state
    val updated = HouseholdEngine.reduce(session, action) { UUID.randomUUID().toString().take(12) }
    if (updated === session && action !is HouseholdAction.InviteTogether) return

    session = updated
    val nextState = updated.state
    _state.value = nextState

    scope.launch {
      persistAndRefreshWidgets(nextState)
      if (!isLocalDemoMode) {
        pushActionToFirestore(action, previousState, nextState)
      }
    }
  }

  private fun activateLiveHousehold(householdId: String, uid: String, initialState: HouseholdState) {
    isLocalDemoMode = false
    prefs.edit().putString(KEY_HOUSEHOLD_ID, householdId).putBoolean(KEY_DEMO_MODE, false).apply()
    synchronized(this) {
      session = HouseholdSession(initialState)
      _state.value = initialState
    }
    _onboardingState.value = OnboardingState.Ready(householdId = householdId, isLocalDemo = false)
    scope.launch { persistAndRefreshWidgets(initialState) }
    attachHouseholdListeners(householdId, uid)
  }

  private suspend fun ensureSignedIn() =
    auth.currentUser ?: auth.signInAnonymously().await().user ?: error("Anonymous sign-in failed.")

  private suspend fun findHouseholdForUid(uid: String): String? {
    val snap = db.collection("households")
      .whereArrayContains("memberUids", uid)
      .limit(1)
      .get()
      .await()
    return snap.documents.firstOrNull()?.id
  }

  private fun attachHouseholdListeners(householdId: String, uid: String) {
    detachListeners()
    activeHouseholdId = householdId
    activeUid = uid
    _syncStatus.value = SyncStatus.CONNECTING

    val houseRef = db.collection("households").document(householdId)

    listeners += houseRef.addSnapshotListener { snap, err ->
      if (err != null) {
        Log.w(TAG, "Household listener error", err)
        _syncStatus.value = SyncStatus.OFFLINE_CACHED
        return@addSnapshotListener
      }
      if (snap != null && snap.exists()) {
        householdData = snap.data
        _syncStatus.value = if (snap.metadata.isFromCache) SyncStatus.OFFLINE_CACHED else SyncStatus.SYNCED
        rebuildFromSnapshots()
      }
    }

    listeners += houseRef.collection("members").addSnapshotListener { snap, err ->
      if (err != null || snap == null) return@addSnapshotListener
      memberDocs = snap.documents.mapNotNull { it.data }
      val myDoc = snap.documents.firstOrNull { it.id == uid }
      (myDoc?.get("capacityChangedAtEpochMs") as? Number)?.toLong()?.let { capacityChangedAtMs = it }
      rebuildFromSnapshots()
    }

    listeners += houseRef.collection("privateCosts").document(uid).addSnapshotListener { snap, err ->
      if (err != null) return@addSnapshotListener
      privateCostsData = snap?.data
      rebuildFromSnapshots()
    }

    listeners += houseRef.collection("chores").addSnapshotListener { snap, err ->
      if (err != null || snap == null) return@addSnapshotListener
      choreDocs = snap.documents.mapNotNull { it.data }
      rebuildFromSnapshots()
    }

    listeners += houseRef.collection("rounds").addSnapshotListener { snap, err ->
      if (err != null || snap == null) return@addSnapshotListener
      roundDocs = snap.documents.mapNotNull { it.data }
      rebuildFromSnapshots()
    }

    listeners += houseRef.collection("contributions").addSnapshotListener { snap, err ->
      if (err != null || snap == null) return@addSnapshotListener
      contributionDocs = snap.documents.mapNotNull { it.data }
      rebuildFromSnapshots()
    }

    listeners += houseRef.collection("proposals").addSnapshotListener { snap, err ->
      if (err != null || snap == null) return@addSnapshotListener
      proposalDocs = snap.documents.mapNotNull { it.data }
      rebuildFromSnapshots()
    }
  }

  private fun detachListeners() {
    listeners.forEach { runCatching { it.remove() } }
    listeners.clear()
    activeHouseholdId = null
    activeUid = null
    householdData = null
    memberDocs = emptyList()
    privateCostsData = null
    choreDocs = emptyList()
    roundDocs = emptyList()
    contributionDocs = emptyList()
    proposalDocs = emptyList()
  }

  @Synchronized
  private fun rebuildFromSnapshots() {
    val hid = activeHouseholdId ?: return
    val uid = activeUid ?: return
    val hData = householdData ?: return
    if (memberDocs.isEmpty()) return

    val assembled = FirestoreMappers.assembleState(
      householdId = hid,
      myUid = uid,
      householdData = hData,
      memberDocs = memberDocs,
      privateCostsData = privateCostsData,
      choreDocs = choreDocs,
      roundDocs = roundDocs,
      contributionDocs = contributionDocs,
      proposalDocs = proposalDocs,
      pendingCostReactionRoundTitle = session.state.pendingCostReactionRoundTitle,
    )
    session = session.copy(state = assembled)
    _state.value = assembled
    scope.launch { persistAndRefreshWidgets(assembled) }
  }

  private suspend fun pushActionToFirestore(
    action: HouseholdAction,
    prev: HouseholdState,
    next: HouseholdState,
  ) {
    val hid = activeHouseholdId ?: return
    val uid = activeUid ?: return
    val nowMs = System.currentTimeMillis()
    val houseRef = db.collection("households").document(hid)

    runCatching {
      when (action) {
        is HouseholdAction.ClaimRound -> {
          val round = next.rounds.firstOrNull { it.id == action.roundId } ?: return
          houseRef.collection("rounds").document(round.id)
            .set(FirestoreMappers.roundMap(round, readySinceEpochMs = nowMs, nowMs = nowMs))
            .await()
        }

        is HouseholdAction.ReleaseRound -> {
          val round = next.rounds.firstOrNull { it.id == action.roundId } ?: return
          houseRef.collection("rounds").document(round.id)
            .set(FirestoreMappers.roundMap(round, readySinceEpochMs = nowMs, nowMs = nowMs))
            .await()
        }

        is HouseholdAction.PassRound -> {
          val round = next.rounds.firstOrNull { it.id == action.roundId } ?: return
          houseRef.collection("rounds").document(round.id)
            .set(
              FirestoreMappers.roundMap(
                round = round,
                passedByUids = listOf(uid),
                readySinceEpochMs = nowMs,
                nowMs = nowMs,
              ),
            )
            .await()
        }

        is HouseholdAction.ToggleStep -> {
          val round = next.rounds.firstOrNull { it.id == action.roundId } ?: return
          houseRef.collection("rounds").document(round.id)
            .set(FirestoreMappers.roundMap(round, readySinceEpochMs = nowMs, nowMs = nowMs))
            .await()
        }

        is HouseholdAction.InviteTogether -> {
          val round = next.rounds.firstOrNull { it.id == action.roundId } ?: return
          houseRef.collection("rounds").document(round.id)
            .set(
              FirestoreMappers.roundMap(
                round = round,
                invitedTogetherByUid = uid,
                readySinceEpochMs = nowMs,
                nowMs = nowMs,
              ),
            )
            .await()
        }

        is HouseholdAction.CompleteRound -> {
          val prevRound = prev.rounds.firstOrNull { it.id == action.roundId } ?: return
          val newContribution = next.contributions.firstOrNull()
          val batch = db.batch()
          batch.set(
            houseRef.collection("rounds").document(prevRound.id),
            FirestoreMappers.roundMap(prevRound, statusOverride = "DONE", readySinceEpochMs = nowMs, nowMs = nowMs),
          )
          if (newContribution != null) {
            batch.set(
              houseRef.collection("contributions").document(newContribution.id),
              FirestoreMappers.contributionMap(newContribution, authorUid = uid, nowMs = nowMs),
            )
          }
          batch.commit().await()
        }

        is HouseholdAction.SkipRound -> {
          val prevRound = prev.rounds.firstOrNull { it.id == action.roundId } ?: return
          houseRef.collection("rounds").document(prevRound.id)
            .set(FirestoreMappers.roundMap(prevRound, statusOverride = "SKIPPED", readySinceEpochMs = nowMs, nowMs = nowMs))
            .await()
        }

        is HouseholdAction.CloseByOutsideHelp -> {
          val prevRound = prev.rounds.firstOrNull { it.id == action.roundId } ?: return
          houseRef.collection("rounds").document(prevRound.id)
            .set(FirestoreMappers.roundMap(prevRound, statusOverride = "OUTSIDE_HELP", readySinceEpochMs = nowMs, nowMs = nowMs))
            .await()
        }

        is HouseholdAction.ProposeStepChange -> {
          val newProposal = next.proposals.firstOrNull() ?: return
          val round = prev.rounds.firstOrNull { it.id == action.roundId }
          houseRef.collection("proposals").document(newProposal.id)
            .set(
              FirestoreMappers.proposalCreateMap(
                proposal = newProposal,
                choreId = round?.chore?.id.orEmpty(),
                proposedSteps = round?.steps?.map { it.label }.orEmpty(),
                nowMs = nowMs,
              ),
            )
            .await()
        }

        is HouseholdAction.ResolveProposal -> {
          val status = if (action.agree) "AGREED" else "DISMISSED"
          // Matches firestore.rules isValidProposalUpdate() affectedKeys exactly
          houseRef.collection("proposals").document(action.proposalId)
            .update(
              mapOf(
                "status" to status,
                "resolvedByUid" to uid,
                "updatedAtEpochMs" to nowMs,
              ),
            )
            .await()
        }

        is HouseholdAction.RecordCostReaction -> {
          val costsMap = next.chores.associate { it.id to it.personalCost }
          houseRef.collection("privateCosts").document(uid)
            .set(FirestoreMappers.privateCostsMap(costsMap, nowMs))
            .await()
        }

        HouseholdAction.DismissCostReaction -> Unit

        is HouseholdAction.LogChore,
        is HouseholdAction.LogAdHoc -> {
          val newContribution = next.contributions.firstOrNull() ?: return
          houseRef.collection("contributions").document(newContribution.id)
            .set(FirestoreMappers.contributionMap(newContribution, authorUid = uid, nowMs = nowMs))
            .await()
        }

        is HouseholdAction.NoticeAndRaiseRound -> {
          val newChore = next.chores.lastOrNull() ?: return
          val newRound = next.rounds.lastOrNull() ?: return
          val newContribution = next.contributions.firstOrNull() ?: return
          val batch = db.batch()
          batch.set(
            houseRef.collection("chores").document(newChore.id),
            FirestoreMappers.choreMap(newChore, createdByUid = uid, nowMs = nowMs),
          )
          batch.set(
            houseRef.collection("rounds").document(newRound.id),
            FirestoreMappers.roundMap(newRound, readySinceEpochMs = nowMs, nowMs = nowMs),
          )
          batch.set(
            houseRef.collection("contributions").document(newContribution.id),
            FirestoreMappers.contributionMap(newContribution, authorUid = uid, nowMs = nowMs),
          )
          batch.commit().await()
        }

        is HouseholdAction.AddChore -> {
          val newChore = next.chores.lastOrNull() ?: return
          val newRound = next.rounds.lastOrNull() ?: return
          val batch = db.batch()
          batch.set(
            houseRef.collection("chores").document(newChore.id),
            FirestoreMappers.choreMap(newChore, createdByUid = uid, nowMs = nowMs),
          )
          batch.set(
            houseRef.collection("rounds").document(newRound.id),
            FirestoreMappers.roundMap(newRound, readySinceEpochMs = nowMs, nowMs = nowMs),
          )
          batch.commit().await()
        }

        is HouseholdAction.RemoveOwnContribution -> {
          houseRef.collection("contributions").document(action.contributionId)
            .delete()
            .await()
        }

        is HouseholdAction.SetCapacity -> {
          capacityChangedAtMs = nowMs
          houseRef.collection("members").document(uid)
            .set(FirestoreMappers.memberMap(next.currentMember, next.sensoryProfile, capacityChangedAtMs, nowMs))
            .await()
        }

        is HouseholdAction.SetSensoryProfile,
        is HouseholdAction.ToggleHardLimit -> {
          houseRef.collection("members").document(uid)
            .set(FirestoreMappers.memberMap(next.currentMember, next.sensoryProfile, capacityChangedAtMs, nowMs))
            .await()
        }

        is HouseholdAction.SetHouseholdPaused -> {
          houseRef.update(
            mapOf(
              "paused" to action.paused,
              "pausedSinceEpochMs" to (if (action.paused) nowMs else 0L),
              "updatedAtEpochMs" to nowMs,
            ),
          ).await()
        }

        is HouseholdAction.RotateInviteCode -> {
          val code = next.inviteCode ?: return
          houseRef.update(
            mapOf(
              "inviteCode" to code,
              "updatedAtEpochMs" to nowMs,
            ),
          ).await()
        }

        is HouseholdAction.RespondToInvitation -> {
          val invite = prev.activeInvitation ?: return
          val batch = db.batch()
          invite.roundId?.let { rId ->
            val round = prev.rounds.firstOrNull { it.id == rId }
            if (round != null) {
              batch.set(
                houseRef.collection("rounds").document(rId),
                FirestoreMappers.roundMap(
                  round = round,
                  statusOverride = if (action.join) "DONE" else null,
                  invitedTogetherByUid = "",
                  readySinceEpochMs = nowMs,
                  nowMs = nowMs,
                ),
              )
            }
          }
          if (action.join) {
            next.contributions.firstOrNull()?.let { entry ->
              batch.set(
                houseRef.collection("contributions").document(entry.id),
                FirestoreMappers.contributionMap(entry, authorUid = uid, nowMs = nowMs),
              )
            }
          }
          batch.commit().await()
        }

        HouseholdAction.Undo -> {
          // Restore any removed rounds or delete newly added contributions on undo
          val restoredRounds = next.rounds.filter { r -> prev.rounds.none { it.id == r.id } || prev.rounds.firstOrNull { it.id == r.id } != r }
          val removedContribs = prev.contributions.filter { c -> next.contributions.none { it.id == c.id } }
          val restoredContribs = next.contributions.filter { c -> prev.contributions.none { it.id == c.id } }
          val batch = db.batch()
          restoredRounds.forEach { round ->
            batch.set(
              houseRef.collection("rounds").document(round.id),
              FirestoreMappers.roundMap(round, readySinceEpochMs = nowMs, nowMs = nowMs),
            )
          }
          removedContribs.forEach { c ->
            if (c.authorMemberId == uid || c.authorMemberId == null) {
              batch.delete(houseRef.collection("contributions").document(c.id))
            }
          }
          restoredContribs.forEach { c ->
            if (c.authorMemberId == uid || c.authorMemberId == null) {
              batch.set(
                houseRef.collection("contributions").document(c.id),
                FirestoreMappers.contributionMap(c, authorUid = uid, nowMs = nowMs),
              )
            }
          }
          batch.commit().await()
        }
      }
    }.onFailure { e ->
      Log.w(TAG, "Firestore sync failed for $action (queued/retained locally)", e)
    }
  }

  private fun loadCachedOrSeed(): HouseholdState {
    if (!storageFile.exists()) return SampleHousehold.initial
    return runCatching {
      HouseholdEngine.decodeState(storageFile.readText())
    }.getOrElse { SampleHousehold.initial }
  }

  private suspend fun persistAndRefreshWidgets(snapshot: HouseholdState) {
    runCatching {
      storageFile.parentFile?.mkdirs()
      storageFile.writeText(HouseholdEngine.encodeState(snapshot))
    }
    runCatching { NextUpWidget().updateAll(appContext) }
    runCatching { QuickLogWidget().updateAll(appContext) }
  }

  companion object {
    private const val TAG = "TeilSync"
    private const val PREFS_NAME = "teil_sync_prefs"
    private const val KEY_HOUSEHOLD_ID = "household_id"
    private const val KEY_DEMO_MODE = "local_demo_mode"
  }
}
