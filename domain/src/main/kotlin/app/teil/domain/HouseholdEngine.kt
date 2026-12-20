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
  data class ProposeStepChange(val roundId: String) : HouseholdAction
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
 * Owns all household state transitions, hard-limit & cost-aware suggestion ranking,
 * self-approval guards on proposals, noticing contributions, and undo history behind one seam.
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
  ): HouseholdSession {
    if (action is HouseholdAction.Undo) {
      val previous = session.undoStack.lastOrNull() ?: return session
      return HouseholdSession(state = previous, undoStack = session.undoStack.dropLast(1))
    }

    val current = session.state
    val nextState = when (action) {
      is HouseholdAction.ClaimRound -> claimRound(current, action.roundId)
      is HouseholdAction.ReleaseRound -> releaseRound(current, action.roundId)
      is HouseholdAction.PassRound -> passRound(current, action.roundId)
      is HouseholdAction.CompleteRound -> completeRound(current, action.roundId, action.doneTogether, nextId)
      is HouseholdAction.SkipRound -> skipOrCloseRound(current, action.roundId)
      is HouseholdAction.CloseByOutsideHelp -> skipOrCloseRound(current, action.roundId)
      is HouseholdAction.ToggleStep -> toggleStep(current, action.roundId, action.stepId)
      is HouseholdAction.ProposeStepChange -> proposeStepChange(current, action.roundId, nextId)
      is HouseholdAction.RecordCostReaction -> recordCostReaction(current, action.reaction)
      HouseholdAction.DismissCostReaction -> current.copy(pendingCostReactionRoundTitle = null)
      is HouseholdAction.LogChore -> logChore(current, action.choreId, action.doneTogether, nextId)
      is HouseholdAction.LogAdHoc -> logAdHoc(current, action.title, action.weight, action.kind, action.doneTogether, nextId)
      is HouseholdAction.NoticeAndRaiseRound -> noticeAndRaise(current, action.title, nextId)
      is HouseholdAction.RemoveOwnContribution -> removeOwnContribution(current, action.contributionId)
      is HouseholdAction.SetCapacity -> setCapacity(current, action.level)
      is HouseholdAction.RespondToInvitation -> respondToInvitation(current, action.join, nextId)
      is HouseholdAction.ResolveProposal -> resolveProposal(current, action.proposalId, action.agree)
      is HouseholdAction.SetSensoryProfile -> current.copy(sensoryProfile = action.profile)
      is HouseholdAction.SetHouseholdPaused -> current.copy(householdPaused = action.paused)
      is HouseholdAction.AddChore -> addChore(current, action, nextId)
      is HouseholdAction.ToggleHardLimit -> toggleHardLimit(current, action.choreId)
      is HouseholdAction.InviteTogether -> inviteTogether(current, action.roundId, nextId)
      is HouseholdAction.RotateInviteCode -> current.copy(inviteCode = action.newCode.trim().take(32))
      HouseholdAction.Undo -> current
    }

    if (nextState == current) return session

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
      is HouseholdAction.RespondToInvitation -> true
      else -> false
    }

    val updatedStack = if (recordUndo) {
      (session.undoStack + current).takeLast(MAX_UNDO_DEPTH)
    } else {
      session.undoStack
    }
    return HouseholdSession(state = nextState, undoStack = updatedStack)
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
    return ensureSuggestion(next)
  }

  private fun skipOrCloseRound(s: HouseholdState, roundId: String): HouseholdState {
    if (s.rounds.none { it.id == roundId }) return s
    return ensureSuggestion(s.copy(rounds = s.rounds.filterNot { it.id == roundId }))
  }

  private fun toggleStep(s: HouseholdState, roundId: String, stepId: String): HouseholdState =
    s.copy(
      rounds = s.rounds.map { r ->
        if (r.id == roundId) {
          r.copy(steps = r.steps.map { st -> if (st.id == stepId) st.copy(checked = !st.checked) else st })
        } else r
      },
    )

  private fun proposeStepChange(s: HouseholdState, roundId: String, nextId: () -> String): HouseholdState {
    val round = s.rounds.firstOrNull { it.id == roundId } ?: return s
    val proposal = Proposal(
      id = "prop-${nextId()}",
      kind = ProposalKind.STEPS,
      title = "Update steps for ${round.chore.name}",
      summary = "${s.currentMember.name} proposed a step update for shared review.",
      proposedByMemberId = s.currentMemberId,
      expiresInDays = 7,
      choreId = round.chore.id,
    )
    return s.copy(proposals = listOf(proposal) + s.proposals)
  }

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
    return s.copy(contributions = listOf(entry) + s.contributions)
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
  private fun noticeAndRaise(s: HouseholdState, title: String, nextId: () -> String): HouseholdState {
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

  private fun respondToInvitation(s: HouseholdState, join: Boolean, nextId: () -> String): HouseholdState {
    val invite = s.activeInvitation ?: return s
    val updatedContributions = if (join) {
      val entry = Contribution(
        id = "c-${nextId()}",
        title = invite.choreName,
        kind = invite.kind,
        pictogram = invite.pictogram,
        weight = WeightSize.MEDIUM,
        contributorIds = s.members.map { it.id },
        daysAgo = 0,
        whenLabel = "Just now · together",
        authorMemberId = s.currentMemberId,
      )
      listOf(entry) + s.contributions
    } else s.contributions
    return s.copy(activeInvitation = null, contributions = updatedContributions)
  }

  /**
   * ADR-0006 & Principle 2: A member may never unilaterally agree to their own proposal;
   * they may only withdraw it (agree = false).
   */
  private fun resolveProposal(s: HouseholdState, proposalId: String, agree: Boolean): HouseholdState {
    val target = s.proposals.firstOrNull { it.id == proposalId } ?: return s
    if (agree && target.proposedByMemberId == s.currentMemberId) return s
    return s.copy(proposals = s.proposals.filterNot { it.id == proposalId })
  }

  private fun addChore(
    s: HouseholdState,
    action: HouseholdAction.AddChore,
    nextId: () -> String,
  ): HouseholdState {
    val clean = action.name.trim().take(80)
    if (clean.isEmpty()) return s
    val choreId = "chore-${nextId()}"
    val stepModels = action.steps
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .take(20)
      .mapIndexed { idx, label -> Step(id = "$choreId-s$idx", label = label) }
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
    )
    return ensureSuggestion(
      s.copy(
        chores = s.chores + newChore,
        rounds = s.rounds + newRound,
      ),
    )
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

  private fun inviteTogether(s: HouseholdState, roundId: String, nextId: () -> String): HouseholdState {
    val round = s.rounds.firstOrNull { it.id == roundId } ?: return s
    // Keep activeInvitation clean for the sender locally; remote sync writes invitedTogetherByUid on the round
    // so the partner sees the warm invitation banner on their phone.
    return s.copy(
      rounds = s.rounds.map { r ->
        if (r.id == roundId) r else r
      },
    )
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
