package app.teil.data

import android.content.Context
import androidx.glance.appwidget.updateAll
import app.teil.domain.HouseholdAction
import app.teil.domain.HouseholdEngine
import app.teil.domain.HouseholdSession
import app.teil.domain.HouseholdState
import app.teil.domain.SampleHousehold
import app.teil.widget.NextUpWidget
import app.teil.widget.QuickLogWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

sealed interface OnboardingState {
  data object Loading : OnboardingState
  data object NeedsSetup : OnboardingState
  data class Ready(val householdId: String, val isLocalDemo: Boolean = false) : OnboardingState
}

enum class SyncStatus {
  LOCAL_ONLY,
  CONNECTING,
  SYNCED,
  OFFLINE_CACHED,
}

/**
 * Shared local-first Household store seam serving both the Compose app and Glance widgets.
 */
interface HouseholdStore {
  val state: StateFlow<HouseholdState>
  val onboardingState: StateFlow<OnboardingState>
  val syncStatus: StateFlow<SyncStatus>
  val linkedEmail: StateFlow<String?>

  fun dispatch(action: HouseholdAction)
  fun resetForTesting(initialState: HouseholdState = SampleHousehold.initial)

  suspend fun createHousehold(
    memberName: String,
    householdName: String,
    includeStarterChores: Boolean,
  ): Result<Unit> = Result.failure(UnsupportedOperationException("Sync unavailable in this store"))

  suspend fun joinHousehold(
    memberName: String,
    inviteRaw: String,
  ): Result<Unit> = Result.failure(UnsupportedOperationException("Sync unavailable in this store"))

  suspend fun linkEmailAccount(email: String, password: String): Result<Unit> =
    Result.failure(UnsupportedOperationException("Sync unavailable in this store"))

  suspend fun signInWithEmail(email: String, password: String): Result<Unit> =
    Result.failure(UnsupportedOperationException("Sync unavailable in this store"))

  fun enterLocalPreview() {}

  fun exitLocalPreview() {}

  suspend fun leaveHousehold(): Result<Unit> =
    Result.failure(UnsupportedOperationException("Sync unavailable in this store"))

  fun exportHouseholdJson(): String = HouseholdEngine.encodeState(state.value)
}

class InMemoryHouseholdStore(
  initialState: HouseholdState = SampleHousehold.initial,
  private val nextId: () -> String = { UUID.randomUUID().toString() },
) : HouseholdStore {
  private var session = HouseholdSession(initialState)
  private val _state = MutableStateFlow(initialState)
  override val state: StateFlow<HouseholdState> = _state.asStateFlow()

  private val _onboardingState = MutableStateFlow<OnboardingState>(
    OnboardingState.Ready(householdId = "in-memory", isLocalDemo = true),
  )
  override val onboardingState: StateFlow<OnboardingState> = _onboardingState.asStateFlow()

  private val _syncStatus = MutableStateFlow(SyncStatus.LOCAL_ONLY)
  override val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

  private val _linkedEmail = MutableStateFlow<String?>(null)
  override val linkedEmail: StateFlow<String?> = _linkedEmail.asStateFlow()

  @Synchronized
  override fun dispatch(action: HouseholdAction) {
    session = HouseholdEngine.reduce(session, action, nextId)
    _state.value = session.state
  }

  @Synchronized
  override fun resetForTesting(initialState: HouseholdState) {
    session = HouseholdSession(initialState)
    _state.value = initialState
    _onboardingState.value = OnboardingState.Ready(householdId = "in-memory", isLocalDemo = true)
  }
}

class LocalFileHouseholdStore(
  private val appContext: Context,
  private val storageFile: File = File(appContext.filesDir, "teil_household_v1.json"),
  private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : HouseholdStore {
  private var session: HouseholdSession = HouseholdSession(loadOrSeed())
  private val _state = MutableStateFlow(session.state)
  override val state: StateFlow<HouseholdState> = _state.asStateFlow()

  private val _onboardingState = MutableStateFlow<OnboardingState>(
    OnboardingState.Ready(householdId = "local-file", isLocalDemo = true),
  )
  override val onboardingState: StateFlow<OnboardingState> = _onboardingState.asStateFlow()

  private val _syncStatus = MutableStateFlow(SyncStatus.LOCAL_ONLY)
  override val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

  private val _linkedEmail = MutableStateFlow<String?>(null)
  override val linkedEmail: StateFlow<String?> = _linkedEmail.asStateFlow()

  @Synchronized
  override fun dispatch(action: HouseholdAction) {
    val updated = HouseholdEngine.reduce(session, action) { UUID.randomUUID().toString() }
    if (updated === session) return
    session = updated
    val snapshot = updated.state
    _state.value = snapshot
    scope.launch {
      persist(snapshot)
      runCatching { NextUpWidget().updateAll(appContext) }
      runCatching { QuickLogWidget().updateAll(appContext) }
    }
  }

  @Synchronized
  override fun resetForTesting(initialState: HouseholdState) {
    session = HouseholdSession(initialState)
    _state.value = initialState
    _onboardingState.value = OnboardingState.Ready(householdId = "local-file", isLocalDemo = true)
    if (storageFile.exists()) storageFile.delete()
  }

  private fun loadOrSeed(): HouseholdState {
    if (!storageFile.exists()) return SampleHousehold.initial
    return runCatching {
      HouseholdEngine.decodeState(storageFile.readText())
    }.getOrElse { SampleHousehold.initial }
  }

  private fun persist(snapshot: HouseholdState) {
    runCatching {
      storageFile.parentFile?.mkdirs()
      storageFile.writeText(HouseholdEngine.encodeState(snapshot))
    }
  }
}
