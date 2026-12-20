package app.teil.data

import app.teil.domain.CapacityLevel
import app.teil.domain.Chore
import app.teil.domain.ChoreKind
import app.teil.domain.ChorePictogram
import app.teil.domain.Contribution
import app.teil.domain.ContributionOrigin
import app.teil.domain.CostReaction
import app.teil.domain.DAY_MS
import app.teil.domain.HouseholdEngine
import app.teil.domain.HouseholdState
import app.teil.domain.Invitation
import app.teil.domain.Member
import app.teil.domain.MemberColorSlot
import app.teil.domain.Proposal
import app.teil.domain.ProposalKind
import app.teil.domain.Round
import app.teil.domain.RoundStatus
import app.teil.domain.SensoryProfile
import app.teil.domain.Step
import app.teil.domain.WeightSize
import kotlin.math.max

/**
 * Exact Firestore document mappers matching every field name, type, and size constraint
 * enforced by `/firestore.rules`.
 */
internal object FirestoreMappers {
  fun householdCreateMap(
    name: String,
    creatorUid: String,
    inviteCode: String,
    nowMs: Long,
  ): Map<String, Any> = mapOf(
    "name" to name.trim().take(64).ifEmpty { "Home" },
    "paused" to false,
    "pausedSinceEpochMs" to 0L,
    "memberUids" to listOf(creatorUid),
    "inviteCode" to inviteCode.take(32),
    "createdAtEpochMs" to nowMs,
    "updatedAtEpochMs" to nowMs,
  )

  fun memberMap(
    member: Member,
    sensoryProfile: SensoryProfile,
    capacityChangedAtMs: Long,
    nowMs: Long,
  ): Map<String, Any> = mapOf(
    "uid" to member.id,
    "name" to member.name.trim().take(40).ifEmpty { "Member" },
    "colorSlot" to member.colorSlot.name,
    "shareRatio" to member.agreedShare.toDouble().coerceIn(0.1, 0.9),
    "capacity" to member.capacity.name,
    "capacityChangedAtEpochMs" to capacityChangedAtMs.coerceAtLeast(0L),
    "sensoryProfile" to sensoryProfile.name,
    "hardLimitChoreIds" to member.hardLimitChoreIds.take(100),
    "updatedAtEpochMs" to nowMs,
  )

  fun privateCostsMap(
    costsByChoreId: Map<String, CostReaction>,
    nowMs: Long,
  ): Map<String, Any> = mapOf(
    "costsByChoreId" to costsByChoreId.entries.take(200).associate { it.key to it.value.name },
    "updatedAtEpochMs" to nowMs,
  )

  fun choreMap(
    chore: Chore,
    createdByUid: String,
    archived: Boolean = false,
    nowMs: Long,
  ): Map<String, Any> = choreUpdateMap(chore, archived = archived, nowMs = nowMs) + mapOf(
    "createdByUid" to createdByUid,
  )

  fun choreUpdateMap(
    chore: Chore,
    archived: Boolean = false,
    nowMs: Long,
  ): Map<String, Any> = mapOf(
    "id" to chore.id.take(128),
    "name" to chore.name.trim().take(80).ifEmpty { "Chore" },
    "kind" to chore.kind.name,
    "pictogram" to chore.pictogram.name,
    "weight" to chore.weight.name,
    "estimatedMinutes" to chore.estimatedMinutes.coerceIn(1, 480),
    "intervalDays" to (if (chore.isAsNeeded) 0 else chore.intervalDays.coerceIn(0, 365)),
    "asNeeded" to chore.isAsNeeded,
    "steps" to chore.steps.take(20).map { it.label.take(120) },
    "archived" to archived,
    "updatedAtEpochMs" to nowMs,
  )

  fun roundMap(
    round: Round,
    statusOverride: String? = null,
    passedByUids: List<String> = emptyList(),
    invitedTogetherByUid: String = "",
    readySinceEpochMs: Long,
    nowMs: Long,
  ): Map<String, Any> {
    val firestoreStatus = statusOverride ?: when (round.status) {
      RoundStatus.CLAIMED -> "CLAIMED"
      RoundStatus.DONE -> "DONE"
      RoundStatus.SKIPPED -> "SKIPPED"
      RoundStatus.READY, RoundStatus.SUGGESTED, RoundStatus.UPCOMING -> "READY"
    }
    val completedIndices = round.steps.mapIndexedNotNull { idx, step -> if (step.checked) idx else null }
    return mapOf(
      "id" to round.id.take(128),
      "choreId" to round.chore.id.take(64),
      "status" to firestoreStatus,
      "claimedByUid" to (round.claimedByMemberId.orEmpty().take(128)),
      "completedStepIndices" to completedIndices.take(20),
      "passedByUids" to passedByUids.distinct().take(10),
      "readySinceLabel" to round.readySinceLabel.take(64),
      "readySinceEpochMs" to readySinceEpochMs.coerceAtLeast(0L),
      "invitedTogetherByUid" to invitedTogetherByUid.take(128),
      "updatedAtEpochMs" to nowMs,
    )
  }

  fun contributionMap(
    contribution: Contribution,
    authorUid: String,
    nowMs: Long,
  ): Map<String, Any> {
    val contributors = (listOf(authorUid) + contribution.contributorIds).distinct().take(10)
    return mapOf(
      "id" to contribution.id.take(128),
      "choreId" to contribution.choreId.orEmpty().take(64),
      "title" to contribution.title.trim().take(80).ifEmpty { "Contribution" },
      "kind" to contribution.kind.name,
      "pictogram" to contribution.pictogram.name,
      "weight" to contribution.weight.name,
      "contributorUids" to contributors,
      "authorUid" to authorUid,
      "completedAtEpochMs" to (if (contribution.completedAtEpochMs > 0L) contribution.completedAtEpochMs else nowMs),
      "isNoticing" to (contribution.origin == ContributionOrigin.NOTICED_ROUND),
    )
  }

  fun proposalCreateMap(
    proposal: Proposal,
    nowMs: Long,
  ): Map<String, Any> = mapOf(
    "id" to proposal.id.take(128),
    "choreId" to proposal.choreId.orEmpty().take(64),
    "title" to proposal.title.trim().take(80),
    "summary" to proposal.summary.trim().take(200),
    "proposedByUid" to proposal.proposedByMemberId,
    "proposedSteps" to proposal.proposedSteps.orEmpty().take(20).map { it.take(120) },
    "changesSteps" to (proposal.proposedSteps != null),
    "proposedWeight" to (proposal.proposedWeight?.name ?: ""),
    "proposedIntervalDays" to (proposal.proposedIntervalDays ?: -1),
    "expiresAtEpochMs" to (nowMs + proposal.expiresInDays.coerceAtLeast(1) * DAY_MS),
    "status" to "OPEN",
    "resolvedByUid" to "",
    "createdAtEpochMs" to nowMs,
    "updatedAtEpochMs" to nowMs,
  )

  fun starterChores(nowIdPrefix: String): List<Chore> = listOf(
    Chore(
      id = "${nowIdPrefix}-dishes",
      name = "Empty the dishwasher",
      kind = ChoreKind.PHYSICAL,
      pictogram = ChorePictogram.DISHES,
      weight = WeightSize.SMALL,
      estimatedMinutes = 5,
      intervalDays = 2,
      steps = listOf(
        Step("s1", "Put away clean mugs and plates"),
        Step("s2", "Load any cups from the counter"),
      ),
    ),
    Chore(
      id = "${nowIdPrefix}-plants",
      name = "Water the plants",
      kind = ChoreKind.PHYSICAL,
      pictogram = ChorePictogram.PLANTS,
      weight = WeightSize.SMALL,
      estimatedMinutes = 5,
      intervalDays = 4,
    ),
    Chore(
      id = "${nowIdPrefix}-laundry",
      name = "Run a load of laundry",
      kind = ChoreKind.PHYSICAL,
      pictogram = ChorePictogram.LAUNDRY,
      weight = WeightSize.MEDIUM,
      estimatedMinutes = 15,
      intervalDays = 4,
      steps = listOf(
        Step("s1", "Load washer and start cycle"),
        Step("s2", "Hang or dry once done"),
      ),
    ),
    Chore(
      id = "${nowIdPrefix}-bins",
      name = "Take out recycling and bins",
      kind = ChoreKind.PHYSICAL,
      pictogram = ChorePictogram.BIN,
      weight = WeightSize.SMALL,
      estimatedMinutes = 5,
      intervalDays = 3,
    ),
    Chore(
      id = "${nowIdPrefix}-mail",
      name = "Sort mail and bills",
      kind = ChoreKind.COGNITIVE,
      pictogram = ChorePictogram.MAIL,
      weight = WeightSize.MEDIUM,
      estimatedMinutes = 10,
      intervalDays = 7,
    ),
  )

  /**
   * Reconstructs a full [HouseholdState] from the latest Firestore snapshots, applying
   * owner-only private costs and the local suggestion ranker.
   */
  fun assembleState(
    householdId: String,
    myUid: String,
    householdData: Map<String, Any>,
    memberDocs: List<Map<String, Any>>,
    privateCostsData: Map<String, Any>?,
    choreDocs: List<Map<String, Any>>,
    roundDocs: List<Map<String, Any>>,
    contributionDocs: List<Map<String, Any>>,
    proposalDocs: List<Map<String, Any>>,
    pendingCostReactionRoundTitle: String?,
    nowMs: Long = System.currentTimeMillis(),
  ): HouseholdState {
    val householdName = (householdData["name"] as? String).orEmpty().ifBlank { "Home" }
    val paused = (householdData["paused"] as? Boolean) ?: false
    val inviteCode = householdData["inviteCode"] as? String

    @Suppress("UNCHECKED_CAST")
    val rawCosts = (privateCostsData?.get("costsByChoreId") as? Map<String, Any>).orEmpty()
    val privateCosts: Map<String, CostReaction> = rawCosts.mapNotNull { (choreId, raw) ->
      val reaction = runCatching { CostReaction.valueOf(raw.toString()) }.getOrNull()
      if (reaction != null) choreId to reaction else null
    }.toMap()

    var mySensoryProfile = SensoryProfile.CALM
    val members = memberDocs.mapNotNull { data ->
      val uid = data["uid"] as? String ?: return@mapNotNull null
      val name = (data["name"] as? String).orEmpty().ifBlank { "Member" }
      val colorSlot = runCatching {
        MemberColorSlot.valueOf((data["colorSlot"] as? String).orEmpty())
      }.getOrDefault(MemberColorSlot.ORANGE)
      val capacity = runCatching {
        CapacityLevel.valueOf((data["capacity"] as? String).orEmpty())
      }.getOrDefault(CapacityLevel.FULL)
      val share = ((data["shareRatio"] as? Number)?.toFloat() ?: 0.5f).coerceIn(0.1f, 0.9f)
      val capChangedAt = (data["capacityChangedAtEpochMs"] as? Number)?.toLong() ?: nowMs
      val daysInCap = if (capChangedAt > 0L) ((nowMs - capChangedAt).coerceAtLeast(0L) / DAY_MS).toInt() else 0
      val limits = (data["hardLimitChoreIds"] as? List<*>)?.mapNotNull { it as? String }?.toSet().orEmpty()
      if (uid == myUid) {
        mySensoryProfile = runCatching {
          SensoryProfile.valueOf((data["sensoryProfile"] as? String).orEmpty())
        }.getOrDefault(SensoryProfile.CALM)
      }
      Member(
        id = uid,
        name = name,
        colorSlot = colorSlot,
        capacity = capacity,
        daysInCurrentCapacity = daysInCap,
        agreedShare = share,
        hardLimitChoreIds = limits,
      )
    }.sortedWith(compareBy<Member> { it.colorSlot.ordinal }.thenBy { it.name })

    val chores = choreDocs.mapNotNull { data ->
      val archived = (data["archived"] as? Boolean) ?: false
      if (archived) return@mapNotNull null
      val id = data["id"] as? String ?: return@mapNotNull null
      val name = (data["name"] as? String).orEmpty().ifBlank { return@mapNotNull null }
      val kind = runCatching { ChoreKind.valueOf((data["kind"] as? String).orEmpty()) }
        .getOrDefault(ChoreKind.PHYSICAL)
      val picto = runCatching { ChorePictogram.valueOf((data["pictogram"] as? String).orEmpty()) }
        .getOrDefault(if (kind == ChoreKind.PHYSICAL) ChorePictogram.PHYSICAL_DEFAULT else ChorePictogram.COGNITIVE_DEFAULT)
      val weight = runCatching { WeightSize.valueOf((data["weight"] as? String).orEmpty()) }
        .getOrDefault(WeightSize.SMALL)
      val minutes = ((data["estimatedMinutes"] as? Number)?.toInt() ?: 10).coerceIn(1, 480)
      val intervalDays = ((data["intervalDays"] as? Number)?.toInt() ?: 0).coerceIn(0, 365)
      val asNeeded = (data["asNeeded"] as? Boolean) ?: (intervalDays == 0)
      val stepLabels = (data["steps"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
      val steps = stepLabels.mapIndexed { idx, label -> Step(id = "$id-s$idx", label = label) }
      Chore(
        id = id,
        name = name,
        kind = kind,
        pictogram = picto,
        weight = weight,
        estimatedMinutes = minutes,
        steps = steps,
        intervalDays = intervalDays,
        isAsNeeded = asNeeded,
        personalCost = privateCosts[id] ?: CostReaction.OKAY,
      )
    }.sortedBy { it.name }

    val choreById = chores.associateBy { it.id }

    var activeInvitation: Invitation? = null
    val rounds = roundDocs.mapNotNull { data ->
      val id = data["id"] as? String ?: return@mapNotNull null
      val choreId = data["choreId"] as? String ?: return@mapNotNull null
      val chore = choreById[choreId] ?: return@mapNotNull null
      val rawStatus = (data["status"] as? String).orEmpty()
      if (rawStatus == "DONE" || rawStatus == "SKIPPED" || rawStatus == "OUTSIDE_HELP") {
        return@mapNotNull null
      }
      val claimedBy = (data["claimedByUid"] as? String).orEmpty().ifBlank { null }
      val completedIndices = (data["completedStepIndices"] as? List<*>)
        ?.mapNotNull { (it as? Number)?.toInt() }
        ?.toSet()
        .orEmpty()
      val readySinceMs = (data["readySinceEpochMs"] as? Number)?.toLong() ?: nowMs
      val status = when {
        rawStatus == "CLAIMED" && claimedBy != null -> RoundStatus.CLAIMED
        readySinceMs > nowMs -> RoundStatus.UPCOMING
        else -> RoundStatus.READY
      }
      val readySinceLabel = if (status == RoundStatus.UPCOMING) {
        ""
      } else {
        (data["readySinceLabel"] as? String).orEmpty().ifBlank {
          relativeReadyLabel(readySinceMs, nowMs)
        }
      }
      val invitedBy = (data["invitedTogetherByUid"] as? String).orEmpty()
      if (invitedBy.isNotBlank() && invitedBy != myUid && activeInvitation == null) {
        activeInvitation = Invitation(
          id = "inv-$id",
          choreName = chore.name,
          pictogram = chore.pictogram,
          kind = chore.kind,
          fromMemberId = invitedBy,
          estimatedMinutes = chore.estimatedMinutes,
          roundId = id,
        )
      }
      Round(
        id = id,
        chore = chore,
        status = status,
        claimedByMemberId = claimedBy,
        readySinceLabel = readySinceLabel,
        reasonHint = if (chore.personalCost == CostReaction.EASY) "Easy last time" else null,
        steps = chore.steps.mapIndexed { idx, step -> step.copy(checked = idx in completedIndices) },
        readyAtEpochMs = readySinceMs,
      )
    }

    val contributions = contributionDocs.mapNotNull { data ->
      val id = data["id"] as? String ?: return@mapNotNull null
      val title = (data["title"] as? String).orEmpty().ifBlank { return@mapNotNull null }
      val kind = runCatching { ChoreKind.valueOf((data["kind"] as? String).orEmpty()) }
        .getOrDefault(ChoreKind.PHYSICAL)
      val picto = runCatching { ChorePictogram.valueOf((data["pictogram"] as? String).orEmpty()) }
        .getOrDefault(if (kind == ChoreKind.PHYSICAL) ChorePictogram.PHYSICAL_DEFAULT else ChorePictogram.COGNITIVE_DEFAULT)
      val weight = runCatching { WeightSize.valueOf((data["weight"] as? String).orEmpty()) }
        .getOrDefault(WeightSize.SMALL)
      val contributorIds = (data["contributorUids"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
      val authorUid = data["authorUid"] as? String
      val completedAt = (data["completedAtEpochMs"] as? Number)?.toLong() ?: nowMs
      val isNoticing = (data["isNoticing"] as? Boolean) ?: false
      val choreId = (data["choreId"] as? String).orEmpty().ifBlank { null }
      val daysAgo = ((nowMs - completedAt).coerceAtLeast(0L) / DAY_MS).toInt()
      val together = contributorIds.size > 1
      val origin = when {
        isNoticing -> ContributionOrigin.NOTICED_ROUND
        choreId == null -> ContributionOrigin.AD_HOC
        else -> ContributionOrigin.ROUND
      }
      Contribution(
        id = id,
        title = title,
        kind = kind,
        pictogram = picto,
        weight = weight,
        contributorIds = contributorIds,
        daysAgo = daysAgo,
        whenLabel = relativeContributionLabel(completedAt, nowMs, together, isNoticing),
        origin = origin,
        choreId = choreId,
        authorMemberId = authorUid,
        completedAtEpochMs = completedAt,
      )
    }.sortedByDescending { it.completedAtEpochMs }

    val proposals = proposalDocs.mapNotNull { data ->
      val status = (data["status"] as? String).orEmpty()
      if (status != "OPEN") return@mapNotNull null
      val id = data["id"] as? String ?: return@mapNotNull null
      val title = (data["title"] as? String).orEmpty().ifBlank { return@mapNotNull null }
      val summary = (data["summary"] as? String).orEmpty()
      val proposedBy = data["proposedByUid"] as? String ?: return@mapNotNull null
      val expiresAt = (data["expiresAtEpochMs"] as? Number)?.toLong() ?: (nowMs + 7 * DAY_MS)
      if (expiresAt <= nowMs) return@mapNotNull null
      val expiresInDays = max(1, ((expiresAt - nowMs) / DAY_MS).toInt())
      val choreId = (data["choreId"] as? String).orEmpty().ifBlank { null }
      val changesSteps = (data["changesSteps"] as? Boolean) ?: false
      val proposedSteps = if (changesSteps) {
        (data["proposedSteps"] as? List<*>)?.mapNotNull { it as? String }?.map { it.take(120) }.orEmpty()
      } else {
        null
      }
      val rawWeight = (data["proposedWeight"] as? String).orEmpty()
      val proposedWeight = if (rawWeight.isNotEmpty()) {
        runCatching { WeightSize.valueOf(rawWeight) }.getOrNull()
      } else {
        null
      }
      val rawInterval = (data["proposedIntervalDays"] as? Number)?.toInt() ?: -1
      val proposedIntervalDays = if (rawInterval >= 0) rawInterval else null
      val hasPayload = proposedWeight != null || proposedIntervalDays != null || proposedSteps != null
      Proposal(
        id = id,
        kind = if (hasPayload) ProposalKind.CHORE_CHANGE else ProposalKind.STEPS,
        title = title,
        summary = summary,
        proposedByMemberId = proposedBy,
        expiresInDays = expiresInDays,
        choreId = choreId,
        proposedWeight = proposedWeight,
        proposedIntervalDays = proposedIntervalDays,
        proposedSteps = proposedSteps,
      )
    }

    val assembled = HouseholdState(
      householdName = householdName,
      currentMemberId = myUid,
      members = members.ifEmpty {
        listOf(
          Member(
            id = myUid,
            name = "You",
            colorSlot = MemberColorSlot.ORANGE,
            capacity = CapacityLevel.FULL,
          ),
        )
      },
      chores = chores,
      rounds = rounds,
      contributions = contributions,
      proposals = proposals,
      activeInvitation = activeInvitation,
      sensoryProfile = mySensoryProfile,
      householdPaused = paused,
      pendingCostReactionRoundTitle = pendingCostReactionRoundTitle,
      householdId = householdId,
      inviteCode = inviteCode,
    )
    return HouseholdEngine.applySuggestionRanker(assembled)
  }

  private fun relativeReadyLabel(readySinceMs: Long, nowMs: Long): String {
    val diffHours = ((nowMs - readySinceMs).coerceAtLeast(0L) / 3_600_000L).toInt()
    return when {
      diffHours < 1 -> "ready just now"
      diffHours < 24 -> "ready today"
      diffHours < 48 -> "ready since yesterday"
      else -> "ready ${diffHours / 24} days"
    }
  }

  private fun relativeContributionLabel(
    completedAtMs: Long,
    nowMs: Long,
    together: Boolean,
    isNoticing: Boolean,
  ): String {
    val diffMins = ((nowMs - completedAtMs).coerceAtLeast(0L) / 60_000L).toInt()
    val base = when {
      diffMins < 5 -> "Just now"
      diffMins < 60 -> "${diffMins}m ago"
      diffMins < 24 * 60 -> "Today"
      diffMins < 48 * 60 -> "Yesterday"
      else -> "${diffMins / (24 * 60)} days ago"
    }
    return when {
      isNoticing -> "$base · noticed"
      together -> "$base · together"
      else -> base
    }
  }
}
