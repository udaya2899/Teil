package app.teil.domain

import kotlinx.serialization.json.Json

sealed interface HouseholdAction {
  data class ClaimRound(val roundId: String) : HouseholdAction
  data class ReleaseRound(val roundId: String) : HouseholdAction
  data class PassRound(val roundId: String) : HouseholdAction
  data class CompleteRound(val roundId: String, val doneTogether: Boolean = false) : HouseholdAction
  data class SkipRound(val roundId: String) : HouseholdAction
  data class CloseByOutsideHelp(val roundId: String) : HouseholdAction
  data class ToggleStep(val roundId: String, val stepId: String) : HouseholdAction
  data class RecordCostReaction(val reaction: CostReaction) : HouseholdAction
  data object DismissCostReaction : HouseholdAction
  data class LogChore(val choreId: String, val doneTogether: Boolean = false) : HouseholdAction
  data class LogAdHoc(
    val title: String,
    val weight: WeightSize,
    val kind: ChoreKind,
    val doneTogether: Boolean = false,
  ) : HouseholdAction
  data class NoticeAndRaiseRound(val title: String) : HouseholdAction
  data class RemoveOwnContribution(val contributionId: String) : HouseholdAction
  data class SetCapacity(val level: CapacityLevel) : HouseholdAction
  data class RespondToInvitation(val join: Boolean) : HouseholdAction
  data class ResolveProposal(val proposalId: String, val agree: Boolean) : HouseholdAction
  data class SetSensoryProfile(val profile: SensoryProfile) : HouseholdAction
  data class SetHouseholdPaused(val paused: Boolean) : HouseholdAction
  data class AddChore(
    val name: String,
    val kind: ChoreKind,
    val pictogram: ChorePictogram,
    val weight: WeightSize,
    val estimatedMinutes: Int,
    val intervalDays: Int = 7,
    val isAsNeeded: Boolean = false,
    val steps: List<String> = emptyList(),
  ) : HouseholdAction
  data class UpdateChore(
    val choreId: String,
    val name: String,
    val kind: ChoreKind,
    val pictogram: ChorePictogram,
    val estimatedMinutes: Int,
    val weight: WeightSize,
    val intervalDays: Int,
    val isAsNeeded: Boolean,
    val steps: List<String>,
  ) : HouseholdAction
  data class ArchiveChore(val choreId: String) : HouseholdAction
  data class RaiseRound(val choreId: String) : HouseholdAction
  data object RefreshDueRounds : HouseholdAction
  data class ToggleHardLimit(val choreId: String) : HouseholdAction
  data class InviteTogether(val roundId: String) : HouseholdAction
  data class RotateInviteCode(val newCode: String) : HouseholdAction
  data object Undo : HouseholdAction
}

data class HouseholdSession(
  val state: HouseholdState,
  val undoStack: List<HouseholdState> = emptyList(),
)

/**
 * Deep pure-Kotlin Household Engine (ADR-0001, ADR-0002, ADR-0004, ADR-0006, ADR-0007).
 * Owns all household state transitions, recurrence scheduling, hard-limit & cost-aware suggestion
 * ranking, self-approval guards on proposals, noticing contributions, and undo history behind one seam.
 */
object HouseholdEngine {
  private const val MAX_UNDO_DEPTH = 12

  val json: Json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  fun encodeState(state: HouseholdState): String = json.encodeToString(state)

  fun decodeState(raw: String): HouseholdState = json.decodeFromString(raw)

  fun reduce(
    session: HouseholdSession,
    action: HouseholdAction,
    nextId: () -> String,
  ): HouseholdSession = reduce(session, action, System.currentTimeMillis(), nextId)

  fun reduce(
    session: HouseholdSession,
    action: HouseholdAction,
    nowMs: Long,
    nextId: () -> String,
  ): HouseholdSession {
    if (action is HouseholdAction.Undo) {
      val previous = session.undoStack.lastOrNull() ?: return session
      return HouseholdSession(state = previous, undoStack = session.undoStack.dropLast(1))
    }

    val base = promoteDueRounds(session.state, nowMs)
    val nextState = when (action) {
      is HouseholdAction.ClaimRound -> claimRound(base, action.roundId)
      is HouseholdAction.ReleaseRound -> releaseRound(base, action.roundId)
      is HouseholdAction.PassRound -> passRound(base, action.roundId)
      is HouseholdAction.CompleteRound -> completeRound(base, action.roundId, action.doneTogether, nowMs, nextId)
      is HouseholdAction.SkipRound -> skipOrCloseRound(base, action.roundId, nowMs, nextId)
      is HouseholdAction.CloseByOutsideHelp -> skipOrCloseRound(base, action.roundId, nowMs, nextId)
      is HouseholdAction.ToggleStep -> toggleStep(base, action.roundId, action.stepId)
      is HouseholdAction.RecordCostReaction -> recordCostReaction(base, action.reaction)
      HouseholdAction.DismissCostReaction -> base.copy(pendingCostReactionRoundTitle = null)
      is HouseholdAction.LogChore -> logChore(base, action.choreId, action.doneTogether, nowMs, nextId)
      is HouseholdAction.LogAdHoc -> logAdHoc(base, action.title, action.weight, action.kind, action.doneTogether, nextId)
      is HouseholdAction.NoticeAndRaiseRound -> noticeAndRaise(base, action.title, nowMs, nextId)
      is HouseholdAction.RemoveOwnContribution -> removeOwnContribution(base, action.contributionId)
      is HouseholdAction.SetCapacity -> setCapacity(base, action.level)
      is HouseholdAction.RespondToInvitation -> respondToInvitation(base, action.join, nowMs, nextId)
      is HouseholdAction.ResolveProposal -> resolveProposal(base, action.proposalId, action.agree, nowMs, nextId)
      is HouseholdAction.SetSensoryProfile -> base.copy(sensoryProfile = action.profile)
      is HouseholdAction.SetHouseholdPaused -> base.copy(householdPaused = action.paused)
      is HouseholdAction.AddChore -> addChore(base, action, nowMs, nextId)
      is HouseholdAction.UpdateChore -> updateChore(base, action, nowMs, nextId)
      is HouseholdAction.ArchiveChore -> archiveChore(base, action.choreId)
      is HouseholdAction.RaiseRound -> raiseRound(base, action.choreId, nowMs, nextId)
      HouseholdAction.RefreshDueRounds -> base
      is HouseholdAction.ToggleHardLimit -> toggleHardLimit(base, action.choreId)
      is HouseholdAction.InviteTogether -> inviteTogether(base, action.roundId)
      is HouseholdAction.RotateInviteCode -> base.copy(inviteCode = action.newCode.trim().take(32))
      HouseholdAction.Undo -> base
    }

    if (nextState == session.state) return session

    val recordUndo = when (action) {
      is HouseholdAction.ClaimRound,
      is HouseholdAction.ReleaseRound,
      is HouseholdAction.PassRound,
      is HouseholdAction.CompleteRound,
      is HouseholdAction.SkipRound,
      is HouseholdAction.CloseByOutsideHelp,
      is HouseholdAction.LogChore,
      is HouseholdAction.LogAdHoc,
      is HouseholdAction.NoticeAndRaiseRound,
      is HouseholdAction.RemoveOwnContribution,
      is HouseholdAction.RespondToInvitation,
      is HouseholdAction.ArchiveChore,
      is HouseholdAction.RaiseRound -> true
      else -> false
    }

    val updatedStack = if (recordUndo) {
      (session.undoStack + session.state).takeLast(MAX_UNDO_DEPTH)
    } else {
      session.undoStack
    }
    return HouseholdSession(state = nextState, undoStack = updatedStack)
  }

  /**
   * Returns true when editing the chore touches shared standards (weight, cadence, or steps)
   * in a multi-member household and therefore creates a proposal instead of applying directly.
   */
  fun choreChangeNeedsAgreement(s: HouseholdState, action: HouseholdAction.UpdateChore): Boolean {
    if (s.members.size <= 1) return false
    val chore = s.chores.firstOrNull { it.id == action.choreId } ?: return false
    val weightChanged = action.weight != chore.weight
    val cleanInterval = if (action.isAsNeeded) 0 else action.intervalDays.coerceIn(1, 365)
    val cadenceChanged = action.isAsNeeded != chore.isAsNeeded ||
      (!action.isAsNeeded && cleanInterval != chore.intervalDays)
    val stepsChanged = cleanStepLabels(action.steps) != chore.steps.map { it.label }
    return weightChanged || cadenceChanged || stepsChanged
  }

  private fun promoteDueRounds(s: HouseholdState, nowMs: Long): HouseholdState {
    var changed = false
    val promoted = s.rounds.map { r ->
      if (r.status == RoundStatus.UPCOMING && r.readyAtEpochMs <= nowMs) {
        changed = true
        r.copy(status = RoundStatus.READY, readySinceLabel = "ready today")
      } else r
    }
    if (!changed) return s
    return ensureSuggestion(s.copy(rounds = promoted))
  }

  private fun scheduleNextRound(
    s: HouseholdState,
    choreId: String,
    nowMs: Long,
    nextId: () -> String,
  ): HouseholdState {
    val chore = s.chores.firstOrNull { it.id == choreId } ?: return s
    if (chore.isAsNeeded || chore.intervalDays <= 0) return s
    if (s.rounds.any { it.chore.id == choreId }) return s
    val nextRound = Round(
      id = "r-${nextId()}",
      chore = chore,
      status = RoundStatus.UPCOMING,
      readySinceLabel = "",
      readyAtEpochMs = nowMs + chore.intervalDays * DAY_MS,
    )
    return s.copy(rounds = s.rounds + nextRound)
  }

  private fun applyChoreChange(
    s: HouseholdState,
    choreId: String,
    newChore: Chore,
    nowMs: Long,
    nextId: () -> String,
  ): HouseholdState {
    val oldChore = s.chores.firstOrNull { it.id == choreId } ?: return s
    val stepsChanged = oldChore.steps.map { it.label } != newChore.steps.map { it.label }

    val updatedChores = s.chores.map { if (it.id == choreId) newChore else it }
    var updatedRounds = s.rounds.map { r ->
      if (r.chore.id == choreId) {
        r.copy(
          chore = newChore,
          steps = if (stepsChanged) newChore.steps else r.steps,
        )
      } else r
    }

    val becameAsNeeded = newChore.isAsNeeded || newChore.intervalDays <= 0
    val intervalChanged = oldChore.intervalDays != newChore.intervalDays
    if (becameAsNeeded) {
      updatedRounds = updatedRounds.filterNot { it.chore.id == choreId && it.status == RoundStatus.UPCOMING }
    } else if (intervalChanged) {
      updatedRounds = updatedRounds.map { r ->
        if (r.chore.id == choreId && r.status == RoundStatus.UPCOMING) {
          val adjusted = r.readyAtEpochMs - oldChore.intervalDays * DAY_MS + newChore.intervalDays * DAY_MS
          r.copy(readyAtEpochMs = adjusted)
        } else r
      }
    }

    val withChanges = s.copy(chores = updatedChores, rounds = updatedRounds)
    val withScheduled = if (!becameAsNeeded && withChanges.rounds.none { it.chore.id == choreId }) {
      scheduleNextRound(withChanges, choreId, nowMs, nextId)
    } else {
      withChanges
    }
    return ensureSuggestion(withScheduled)
  }

  private fun claimRound(s: HouseholdState, roundId: String): HouseholdState =
    s.copy(
      rounds = s.rounds.map { r ->
        if (r.id == roundId) {
          r.copy(status = RoundStatus.CLAIMED, claimedByMemberId = s.currentMemberId, suggestedForMemberId = null)
        } else r
      },
    )

  private fun releaseRound(s: HouseholdState, roundId: String): HouseholdState {
    val released = s.copy(
      rounds = s.rounds.map { r ->
        if (r.id == roundId && r.claimedByMemberId == s.currentMemberId) {
          r.copy(status = RoundStatus.READY, claimedByMemberId = null)
        } else r
      },
    )
    return ensureSuggestion(released)
  }

  private fun passRound(s: HouseholdState, roundId: String): HouseholdState {
    val passed = s.rounds.firstOrNull { it.id == roundId } ?: return s
    val others = s.rounds.filterNot { it.id == roundId }
    // Passing is free and reason-less: return to READY at the back and promote the best eligible suggestion.
    val updatedPassed = passed.copy(
      status = RoundStatus.READY,
      suggestedForMemberId = null,
      claimedByMemberId = null,
    )
    return ensureSuggestion(s.copy(rounds = others + updatedPassed), excludeRoundId = roundId)
  }

  private fun completeRound(
    s: HouseholdState,
    roundId: String,
    doneTogether: Boolean,
    nowMs: Long,
    nextId: () -> String,
  ): HouseholdState {
    val target = s.rounds.firstOrNull { it.id == roundId } ?: return s
    val contributors = if (doneTogether) s.members.map { it.id } else listOf(s.currentMemberId)
    val contribution = Contribution(
      id = "c-${nextId()}",
      title = target.chore.name,
      kind = target.chore.kind,
      pictogram = target.chore.pictogram,
      weight = target.chore.weight,
      contributorIds = contributors,
      daysAgo = 0,
      whenLabel = if (doneTogether) "Just now · together" else "Just now",
      origin = ContributionOrigin.ROUND,
      choreId = target.chore.id,
      authorMemberId = s.currentMemberId,
    )
    val remaining = s.rounds.filterNot { it.id == roundId }
    val next = s.copy(
      rounds = remaining,
      contributions = listOf(contribution) + s.contributions,
      pendingCostReactionRoundTitle = target.chore.name,
    )
    return ensureSuggestion(scheduleNextRound(next, target.chore.id, nowMs, nextId))
  }

  private fun skipOrCloseRound(
    s: HouseholdState,
    roundId: String,
    nowMs: Long,
    nextId: () -> String,
  ): HouseholdState {
    val target = s.rounds.firstOrNull { it.id == roundId } ?: return s
    val removed = s.copy(rounds = s.rounds.filterNot { it.id == roundId })
    return ensureSuggestion(scheduleNextRound(removed, target.chore.id, nowMs, nextId))
  }

  private fun toggleStep(s: HouseholdState, roundId: String, stepId: String): HouseholdState =
    s.copy(
      rounds = s.rounds.map { r ->
        if (r.id == roundId) {
          r.copy(steps = r.steps.map { st -> if (st.id == stepId) st.copy(checked = !st.checked) else st })
        } else r
      },
    )

  private fun recordCostReaction(s: HouseholdState, reaction: CostReaction): HouseholdState {
    val title = s.pendingCostReactionRoundTitle ?: return s
    return s.copy(
      chores = s.chores.map { c -> if (c.name == title) c.copy(personalCost = reaction) else c },
      rounds = s.rounds.map { r ->
        if (r.chore.name == title) r.copy(chore = r.chore.copy(personalCost = reaction)) else r
      },
      pendingCostReactionRoundTitle = null,
    )
  }

  private fun logChore(
    s: HouseholdState,
    choreId: String,
    doneTogether: Boolean,
    nowMs: Long,
    nextId: () -> String,
  ): HouseholdState {
    val chore = s.chores.firstOrNull { it.id == choreId } ?: return s
    val contributors = if (doneTogether) s.members.map { it.id } else listOf(s.currentMemberId)
    val entry = Contribution(
      id = "c-${nextId()}",
      title = chore.name,
      kind = chore.kind,
      pictogram = chore.pictogram,
      weight = chore.weight,
      contributorIds = contributors,
      daysAgo = 0,
      whenLabel = if (doneTogether) "Just now · together" else "Just now",
      choreId = chore.id,
      authorMemberId = s.currentMemberId,
    )
    val openRound = s.rounds.firstOrNull {
      it.chore.id == choreId && it.status == RoundStatus.CLAIMED && it.claimedByMemberId == s.currentMemberId
    } ?: s.openRoundFor(choreId)

    val updated = if (openRound != null) {
      val removed = s.copy(
        rounds = s.rounds.filterNot { it.id == openRound.id },
        contributions = listOf(entry) + s.contributions,
      )
      scheduleNextRound(removed, choreId, nowMs, nextId)
    } else {
      val upcoming = s.upcomingRoundFor(choreId)
      if (upcoming != null && !chore.isAsNeeded && chore.intervalDays > 0) {
        s.copy(
          rounds = s.rounds.map { r ->
            if (r.id == upcoming.id) r.copy(readyAtEpochMs = nowMs + chore.intervalDays * DAY_MS) else r
          },
          contributions = listOf(entry) + s.contributions,
        )
      } else {
        scheduleNextRound(
          s.copy(contributions = listOf(entry) + s.contributions),
          choreId,
          nowMs,
          nextId,
        )
      }
    }
    return ensureSuggestion(updated)
  }

  private fun logAdHoc(
    s: HouseholdState,
    title: String,
    weight: WeightSize,
    kind: ChoreKind,
    doneTogether: Boolean,
    nextId: () -> String,
  ): HouseholdState {
    val clean = title.trim()
    if (clean.isEmpty()) return s
    val contributors = if (doneTogether) s.members.map { it.id } else listOf(s.currentMemberId)
    val entry = Contribution(
      id = "c-${nextId()}",
      title = clean,
      kind = kind,
      pictogram = if (kind == ChoreKind.PHYSICAL) ChorePictogram.PHYSICAL_DEFAULT else ChorePictogram.COGNITIVE_DEFAULT,
      weight = weight,
      contributorIds = contributors,
      daysAgo = 0,
      whenLabel = if (doneTogether) "Just now · together" else "Just now",
      origin = ContributionOrigin.AD_HOC,
      authorMemberId = s.currentMemberId,
    )
    return s.copy(contributions = listOf(entry) + s.contributions)
  }

  /**
   * ADR-0006: Noticing and raising an as-needed round earns a small contribution.
   */
  private fun noticeAndRaise(
    s: HouseholdState,
    title: String,
    nowMs: Long,
    nextId: () -> String,
  ): HouseholdState {
    val clean = title.trim()
    if (clean.isEmpty()) return s
    val newChore = Chore(
      id = "chore-${nextId()}",
      name = clean,
      kind = ChoreKind.COGNITIVE,
      pictogram = ChorePictogram.COGNITIVE_DEFAULT,
      weight = WeightSize.SMALL,
      estimatedMinutes = 10,
      isAsNeeded = true,
    )
    val newRound = Round(
      id = "r-${nextId()}",
      chore = newChore,
      status = RoundStatus.READY,
      readySinceLabel = "raised just now",
      readyAtEpochMs = nowMs,
    )
    val noticeEntry = Contribution(
      id = "c-${nextId()}",
      title = "Noticed: $clean",
      kind = ChoreKind.COGNITIVE,
      pictogram = ChorePictogram.KEEP_TIDY,
      weight = WeightSize.SMALL,
      contributorIds = listOf(s.currentMemberId),
      daysAgo = 0,
      whenLabel = "Just now · noticed",
      origin = ContributionOrigin.NOTICED_ROUND,
      choreId = newChore.id,
      authorMemberId = s.currentMemberId,
    )
    return ensureSuggestion(
      s.copy(
        chores = s.chores + newChore,
        rounds = s.rounds + newRound,
        contributions = listOf(noticeEntry) + s.contributions,
      ),
    )
  }

  private fun removeOwnContribution(s: HouseholdState, contributionId: String): HouseholdState =
    s.copy(
      contributions = s.contributions.filterNot {
        val isOwn = if (it.authorMemberId != null) {
          it.authorMemberId == s.currentMemberId
        } else {
          s.currentMemberId in it.contributorIds
        }
        it.id == contributionId && isOwn
      },
    )

  private fun setCapacity(s: HouseholdState, level: CapacityLevel): HouseholdState {
    val autoSensory = if (level != CapacityLevel.FULL) SensoryProfile.CALM else s.sensoryProfile
    val updated = s.copy(
      members = s.members.map { m ->
        if (m.id == s.currentMemberId) m.copy(capacity = level, daysInCurrentCapacity = 0) else m
      },
      sensoryProfile = autoSensory,
    )
    return ensureSuggestion(updated)
  }

  private fun respondToInvitation(
    s: HouseholdState,
    join: Boolean,
    nowMs: Long,
    nextId: () -> String,
  ): HouseholdState {
    val invite = s.activeInvitation ?: return s
    if (!join) {
      return s.copy(activeInvitation = null)
    }
    val round = invite.roundId?.let { rId -> s.rounds.firstOrNull { it.id == rId } }
    val entry = Contribution(
      id = "c-${nextId()}",
      title = round?.chore?.name ?: invite.choreName,
      kind = round?.chore?.kind ?: invite.kind,
      pictogram = round?.chore?.pictogram ?: invite.pictogram,
      weight = round?.chore?.weight ?: WeightSize.MEDIUM,
      contributorIds = s.members.map { it.id },
      daysAgo = 0,
      whenLabel = "Just now · together",
      choreId = round?.chore?.id,
      authorMemberId = s.currentMemberId,
    )
    val remainingRounds = if (round != null) s.rounds.filterNot { it.id == round.id } else s.rounds
    val base = s.copy(
      activeInvitation = null,
      rounds = remainingRounds,
      contributions = listOf(entry) + s.contributions,
    )
    val scheduled = if (round != null) scheduleNextRound(base, round.chore.id, nowMs, nextId) else base
    return ensureSuggestion(scheduled)
  }

  /**
   * ADR-0006 & Principle 2: A member may never unilaterally agree to their own proposal;
   * they may only withdraw it (agree = false).
   */
  private fun resolveProposal(
    s: HouseholdState,
    proposalId: String,
    agree: Boolean,
    nowMs: Long,
    nextId: () -> String,
  ): HouseholdState {
    val target = s.proposals.firstOrNull { it.id == proposalId } ?: return s
    if (agree && target.proposedByMemberId == s.currentMemberId) return s
    val withoutProposal = s.copy(proposals = s.proposals.filterNot { it.id == proposalId })
    if (!agree) return withoutProposal

    val hasPayload = target.proposedWeight != null || target.proposedIntervalDays != null || target.proposedSteps != null
    val choreId = target.choreId
    val existing = if (choreId != null) withoutProposal.chores.firstOrNull { it.id == choreId } else null
    if (!hasPayload || existing == null) return withoutProposal

    val nextInterval = target.proposedIntervalDays
    val nextAsNeeded = when {
      nextInterval == null -> existing.isAsNeeded
      nextInterval == 0 -> true
      else -> false
    }
    val nextIntervalDays = when {
      nextInterval == null -> existing.intervalDays
      nextInterval == 0 -> 0
      else -> nextInterval.coerceIn(1, 365)
    }
    val nextChore = existing.copy(
      weight = target.proposedWeight ?: existing.weight,
      isAsNeeded = nextAsNeeded,
      intervalDays = nextIntervalDays,
      steps = target.proposedSteps?.let { buildSteps(existing.id, cleanStepLabels(it)) } ?: existing.steps,
    )
    return applyChoreChange(withoutProposal, existing.id, nextChore, nowMs, nextId)
  }

  private fun addChore(
    s: HouseholdState,
    action: HouseholdAction.AddChore,
    nowMs: Long,
    nextId: () -> String,
  ): HouseholdState {
    val clean = action.name.trim().take(80)
    if (clean.isEmpty()) return s
    val choreId = "chore-${nextId()}"
    val stepModels = buildSteps(choreId, cleanStepLabels(action.steps))
    val newChore = Chore(
      id = choreId,
      name = clean,
      kind = action.kind,
      pictogram = action.pictogram,
      weight = action.weight,
      estimatedMinutes = action.estimatedMinutes.coerceIn(1, 480),
      steps = stepModels,
      intervalDays = if (action.isAsNeeded) 0 else action.intervalDays.coerceIn(1, 365),
      isAsNeeded = action.isAsNeeded,
    )
    val newRound = Round(
      id = "r-${nextId()}",
      chore = newChore,
      status = RoundStatus.READY,
      readySinceLabel = "ready now",
      readyAtEpochMs = nowMs,
    )
    return ensureSuggestion(
      s.copy(
        chores = s.chores + newChore,
        rounds = s.rounds + newRound,
      ),
    )
  }

  private fun updateChore(
    s: HouseholdState,
    action: HouseholdAction.UpdateChore,
    nowMs: Long,
    nextId: () -> String,
  ): HouseholdState {
    val existing = s.chores.firstOrNull { it.id == action.choreId } ?: return s
    val cleanName = action.name.trim().take(80).ifEmpty { existing.name }
    val cleanMinutes = action.estimatedMinutes.coerceIn(1, 480)
    val cleanInterval = if (action.isAsNeeded) 0 else action.intervalDays.coerceIn(1, 365)
    val cleanSteps = cleanStepLabels(action.steps)

    if (s.members.size <= 1) {
      val updatedChore = existing.copy(
        name = cleanName,
        kind = action.kind,
        pictogram = action.pictogram,
        estimatedMinutes = cleanMinutes,
        weight = action.weight,
        intervalDays = cleanInterval,
        isAsNeeded = action.isAsNeeded,
        steps = buildSteps(existing.id, cleanSteps),
      )
      return applyChoreChange(s, existing.id, updatedChore, nowMs, nextId)
    }

    val immediateChore = existing.copy(
      name = cleanName,
      kind = action.kind,
      pictogram = action.pictogram,
      estimatedMinutes = cleanMinutes,
    )
    val afterImmediate = applyChoreChange(s, existing.id, immediateChore, nowMs, nextId)

    val weightChanged = action.weight != existing.weight
    val cadenceChanged = action.isAsNeeded != existing.isAsNeeded ||
      (!action.isAsNeeded && cleanInterval != existing.intervalDays)
    val stepsChanged = cleanSteps != existing.steps.map { it.label }

    if (!weightChanged && !cadenceChanged && !stepsChanged) {
      return afterImmediate
    }

    val parts = buildList {
      if (weightChanged) {
        add("weight ${weightLabel(existing.weight)} → ${weightLabel(action.weight)}")
      }
      if (cadenceChanged) {
        val from = if (existing.isAsNeeded || existing.intervalDays <= 0) "as needed" else "every ${existing.intervalDays}d"
        val to = if (action.isAsNeeded) "as needed" else "every ${cleanInterval}d"
        add("$from → $to")
      }
      if (stepsChanged) {
        add("steps updated")
      }
    }
    val summary = "${s.currentMember.name} suggests: ${parts.joinToString(" · ")}".take(200)
    val proposal = Proposal(
      id = "prop-${nextId()}",
      kind = ProposalKind.CHORE_CHANGE,
      title = "Change $cleanName".take(80),
      summary = summary,
      proposedByMemberId = s.currentMemberId,
      expiresInDays = 7,
      choreId = existing.id,
      proposedWeight = if (weightChanged) action.weight else null,
      proposedIntervalDays = if (cadenceChanged) cleanInterval else null,
      proposedSteps = if (stepsChanged) cleanSteps else null,
    )
    return afterImmediate.copy(proposals = listOf(proposal) + afterImmediate.proposals)
  }

  private fun archiveChore(s: HouseholdState, choreId: String): HouseholdState {
    if (s.chores.none { it.id == choreId }) return s
    val removedRoundIds = s.rounds.filter { it.chore.id == choreId }.map { it.id }.toSet()
    val updatedInvitation = s.activeInvitation?.takeUnless { it.roundId != null && it.roundId in removedRoundIds }
    return ensureSuggestion(
      s.copy(
        chores = s.chores.filterNot { it.id == choreId },
        rounds = s.rounds.filterNot { it.chore.id == choreId },
        proposals = s.proposals.filterNot { it.choreId == choreId },
        activeInvitation = updatedInvitation,
      ),
    )
  }

  private fun raiseRound(
    s: HouseholdState,
    choreId: String,
    nowMs: Long,
    nextId: () -> String,
  ): HouseholdState {
    val chore = s.chores.firstOrNull { it.id == choreId } ?: return s
    if (s.openRoundFor(choreId) != null) return s
    val upcoming = s.upcomingRoundFor(choreId)
    val updatedRounds = if (upcoming != null) {
      s.rounds.map { r ->
        if (r.id == upcoming.id) {
          r.copy(status = RoundStatus.READY, readySinceLabel = "raised just now", readyAtEpochMs = nowMs)
        } else r
      }
    } else {
      s.rounds + Round(
        id = "r-${nextId()}",
        chore = chore,
        status = RoundStatus.READY,
        readySinceLabel = "raised just now",
        readyAtEpochMs = nowMs,
      )
    }
    val updatedContributions = if (chore.isAsNeeded) {
      val noticeEntry = Contribution(
        id = "c-${nextId()}",
        title = "Noticed: ${chore.name}",
        kind = ChoreKind.COGNITIVE,
        pictogram = ChorePictogram.KEEP_TIDY,
        weight = WeightSize.SMALL,
        contributorIds = listOf(s.currentMemberId),
        daysAgo = 0,
        whenLabel = "Just now · noticed",
        origin = ContributionOrigin.NOTICED_ROUND,
        choreId = chore.id,
        authorMemberId = s.currentMemberId,
      )
      listOf(noticeEntry) + s.contributions
    } else {
      s.contributions
    }
    return ensureSuggestion(s.copy(rounds = updatedRounds, contributions = updatedContributions))
  }

  private fun toggleHardLimit(s: HouseholdState, choreId: String): HouseholdState {
    val updated = s.copy(
      members = s.members.map { m ->
        if (m.id == s.currentMemberId) {
          val nextLimits = if (choreId in m.hardLimitChoreIds) {
            m.hardLimitChoreIds - choreId
          } else {
            m.hardLimitChoreIds + choreId
          }
          m.copy(hardLimitChoreIds = nextLimits)
        } else m
      },
    )
    return ensureSuggestion(updated)
  }

  private fun inviteTogether(s: HouseholdState, roundId: String): HouseholdState {
    if (s.rounds.none { it.id == roundId }) return s
    // Keep activeInvitation clean for the sender locally; remote sync writes invitedTogetherByUid on the round
    // so the partner sees the warm invitation banner on their phone.
    return s
  }

  private fun cleanStepLabels(raw: List<String>): List<String> =
    raw.map { it.trim().take(120) }.filter { it.isNotEmpty() }.take(20)

  private fun buildSteps(choreId: String, labels: List<String>): List<Step> =
    labels.mapIndexed { idx, label -> Step(id = "$choreId-s$idx", label = label) }

  private fun weightLabel(weight: WeightSize): String = when (weight) {
    WeightSize.SMALL -> "Small"
    WeightSize.MEDIUM -> "Medium"
    WeightSize.LARGE -> "Large"
  }

  /**
   * Public entrypoint so remote sync snapshots reuse the exact same local hard-limit
   * and private-cost suggestion ranker.
   */
  fun applySuggestionRanker(s: HouseholdState): HouseholdState = ensureSuggestion(s)

  /**
   * Suggestion ranker (ADR-0001, ADR-0007):
   * - Never suggests a chore on currentMember's hardLimitChoreIds.
   * - Never promotes while household or currentMember is paused.
   * - Prefers lower personalCost; under LOW capacity also prioritizes smaller weight & shorter duration.
   */
  private fun ensureSuggestion(s: HouseholdState, excludeRoundId: String? = null): HouseholdState {
    val me = s.currentMember
    if (s.householdPaused || me.capacity == CapacityLevel.PAUSED) return s
    val hasActiveHero = s.rounds.any {
      (it.status == RoundStatus.CLAIMED && it.claimedByMemberId == me.id) ||
        (it.status == RoundStatus.SUGGESTED && it.suggestedForMemberId == me.id && it.chore.id !in me.hardLimitChoreIds)
    }
    if (hasActiveHero) return s

    val candidates = s.rounds.filter {
      it.status == RoundStatus.READY &&
        it.chore.id !in me.hardLimitChoreIds &&
        it.id != excludeRoundId
    }.ifEmpty {
      s.rounds.filter { it.status == RoundStatus.READY && it.chore.id !in me.hardLimitChoreIds }
    }

    val best = candidates.minWithOrNull(
      compareBy<Round> { it.chore.personalCost.rank }
        .thenBy { if (me.capacity == CapacityLevel.LOW) it.chore.weight.units else 0 }
        .thenBy { if (me.capacity == CapacityLevel.LOW) it.chore.estimatedMinutes else 0 },
    ) ?: return s

    return s.copy(
      rounds = s.rounds.map { r ->
        if (r.id == best.id) r.copy(status = RoundStatus.SUGGESTED, suggestedForMemberId = me.id) else r
      },
    )
  }
}
