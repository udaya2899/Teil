package app.teil.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HouseholdEngineTest {
  private var seq = 0
  private fun nextId(): String = "id-${++seq}"
  private val baseTime = 1_800_000_000_000L

  @Test
  fun claimCompleteAndUndoRestoresRoundAndLedger() {
    var session = HouseholdSession(SampleHousehold.initial)
    val heroId = session.state.nextUpRound!!.id
    val initialContributions = session.state.contributions.size

    session = HouseholdEngine.reduce(session, HouseholdAction.ClaimRound(heroId), ::nextId)
    assertEquals(RoundStatus.CLAIMED, session.state.rounds.first { it.id == heroId }.status)

    session = HouseholdEngine.reduce(session, HouseholdAction.CompleteRound(heroId), ::nextId)
    assertEquals(initialContributions + 1, session.state.contributions.size)
    assertFalse(session.state.rounds.any { it.id == heroId })
    assertEquals("Descale the kettle", session.state.pendingCostReactionRoundTitle)

    session = HouseholdEngine.reduce(session, HouseholdAction.Undo, ::nextId)
    assertEquals(initialContributions, session.state.contributions.size)
    assertTrue(session.state.rounds.any { it.id == heroId && it.status == RoundStatus.CLAIMED })
  }

  @Test
  fun completingRecurringRoundSchedulesUpcomingAndPromotesWhenDue() {
    val initial = HouseholdSession(SampleHousehold.initial)
    val openCountBefore = initial.state.allOpenRoundsCount
    val kettleRound = initial.state.rounds.first { it.chore.id == "chore-kettle" }

    val afterComplete = HouseholdEngine.reduce(
      initial,
      HouseholdAction.CompleteRound(kettleRound.id),
      nowMs = baseTime,
      nextId = ::nextId,
    )
    assertFalse(afterComplete.state.rounds.any { it.id == kettleRound.id })
    val upcoming = afterComplete.state.rounds.filter { it.chore.id == "chore-kettle" }
    assertEquals(1, upcoming.size)
    assertEquals(RoundStatus.UPCOMING, upcoming.single().status)
    assertEquals(baseTime + 30 * DAY_MS, upcoming.single().readyAtEpochMs)
    assertNotEquals(upcoming.single().id, afterComplete.state.nextUpRound?.id)
    assertEquals(openCountBefore - 1, afterComplete.state.allOpenRoundsCount)

    // Refresh before due keeps it UPCOMING (same state instance)
    val tooEarly = HouseholdEngine.reduce(
      afterComplete,
      HouseholdAction.RefreshDueRounds,
      nowMs = baseTime + 10 * DAY_MS,
      nextId = ::nextId,
    )
    assertEquals(RoundStatus.UPCOMING, tooEarly.state.upcomingRoundFor("chore-kettle")?.status)

    // Refresh at due time promotes it to READY/SUGGESTED
    val whenDue = HouseholdEngine.reduce(
      afterComplete,
      HouseholdAction.RefreshDueRounds,
      nowMs = baseTime + 30 * DAY_MS,
      nextId = ::nextId,
    )
    assertNotNull(whenDue.state.openRoundFor("chore-kettle"))
    assertNull(whenDue.state.upcomingRoundFor("chore-kettle"))
  }

  @Test
  fun completingAsNeededChoreSchedulesNothing() {
    val dentistRound = SampleHousehold.initial.rounds.first { it.chore.id == "chore-dentist" }
    val after = HouseholdEngine.reduce(
      HouseholdSession(SampleHousehold.initial),
      HouseholdAction.CompleteRound(dentistRound.id),
      nowMs = baseTime,
      nextId = ::nextId,
    ).state
    assertTrue(after.rounds.none { it.chore.id == "chore-dentist" })
  }

  @Test
  fun skipSchedulesNextRoundForRecurringChore() {
    val plantsRound = SampleHousehold.initial.rounds.first { it.chore.id == "chore-plants" }
    val after = HouseholdEngine.reduce(
      HouseholdSession(SampleHousehold.initial),
      HouseholdAction.SkipRound(plantsRound.id),
      nowMs = baseTime,
      nextId = ::nextId,
    ).state
    val upcoming = after.upcomingRoundFor("chore-plants")
    assertNotNull(upcoming)
    assertEquals(baseTime + 4 * DAY_MS, upcoming!!.readyAtEpochMs)
  }

  @Test
  fun logChoreClosesOpenRoundAndReschedulesUpcomingRound() {
    val initial = HouseholdSession(SampleHousehold.initial)
    val contribBefore = initial.state.contributions.size

    // Water the plants has an open round -> closes it, adds 1 contribution, schedules UPCOMING in 4d
    val afterFirst = HouseholdEngine.reduce(
      initial,
      HouseholdAction.LogChore("chore-plants"),
      nowMs = baseTime,
      nextId = ::nextId,
    )
    assertEquals(contribBefore + 1, afterFirst.state.contributions.size)
    assertNull(afterFirst.state.openRoundFor("chore-plants"))
    assertEquals(baseTime + 4 * DAY_MS, afterFirst.state.upcomingRoundFor("chore-plants")?.readyAtEpochMs)

    // Logging again 2 days later reschedules the UPCOMING round to (baseTime + 2d) + 4d
    val later = baseTime + 2 * DAY_MS
    val afterSecond = HouseholdEngine.reduce(
      afterFirst,
      HouseholdAction.LogChore("chore-plants"),
      nowMs = later,
      nextId = ::nextId,
    )
    assertEquals(contribBefore + 2, afterSecond.state.contributions.size)
    assertEquals(later + 4 * DAY_MS, afterSecond.state.upcomingRoundFor("chore-plants")?.readyAtEpochMs)
  }

  @Test
  fun archiveChoreRemovesChoreRoundsAndProposalsKeepsContributionsAndUndoRestores() {
    val contribCount = SampleHousehold.initial.contributions.size
    val initial = HouseholdSession(SampleHousehold.initial)
    assertTrue(initial.state.proposals.any { it.choreId == "chore-kettle" })

    val archived = HouseholdEngine.reduce(
      initial,
      HouseholdAction.ArchiveChore("chore-kettle"),
      nowMs = baseTime,
      nextId = ::nextId,
    )
    assertTrue(archived.state.chores.none { it.id == "chore-kettle" })
    assertTrue(archived.state.rounds.none { it.chore.id == "chore-kettle" })
    assertTrue(archived.state.proposals.none { it.choreId == "chore-kettle" })
    assertEquals(contribCount, archived.state.contributions.size)

    val undone = HouseholdEngine.reduce(archived, HouseholdAction.Undo, nowMs = baseTime, nextId = ::nextId)
    assertTrue(undone.state.chores.any { it.id == "chore-kettle" })
    assertTrue(undone.state.rounds.any { it.chore.id == "chore-kettle" })
    assertTrue(undone.state.proposals.any { it.choreId == "chore-kettle" })
  }

  @Test
  fun updateChoreMultiMemberAppliesMetadataAndProposesSharedChanges() {
    val kettle = SampleHousehold.initial.chores.first { it.id == "chore-kettle" }
    val initial = HouseholdSession(SampleHousehold.initial)

    val action = HouseholdAction.UpdateChore(
      choreId = kettle.id,
      name = "Descale kettle",
      kind = kettle.kind,
      pictogram = kettle.pictogram,
      estimatedMinutes = 12,
      weight = WeightSize.LARGE,
      intervalDays = 14,
      isAsNeeded = false,
      steps = listOf("Fill with citric acid", "Rinse well"),
    )
    assertTrue(HouseholdEngine.choreChangeNeedsAgreement(initial.state, action))

    val afterEdit = HouseholdEngine.reduce(initial, action, nowMs = baseTime, nextId = ::nextId)
    val editedKettle = afterEdit.state.chores.first { it.id == kettle.id }
    // Immediate metadata applied
    assertEquals("Descale kettle", editedKettle.name)
    assertEquals(12, editedKettle.estimatedMinutes)
    // Shared standards unchanged until agreed
    assertEquals(WeightSize.MEDIUM, editedKettle.weight)
    assertEquals(30, editedKettle.intervalDays)
    assertEquals(3, editedKettle.steps.size)

    val proposal = afterEdit.state.proposals.first()
    assertEquals(ProposalKind.CHORE_CHANGE, proposal.kind)
    assertEquals(WeightSize.LARGE, proposal.proposedWeight)
    assertEquals(14, proposal.proposedIntervalDays)
    assertEquals(listOf("Fill with citric acid", "Rinse well"), proposal.proposedSteps)

    // Switch to Jo (the other member) and agree -> shared standards applied + open round updated & steps reset
    val asJo = afterEdit.copy(state = afterEdit.state.copy(currentMemberId = SampleHousehold.JO_ID))
    val afterAgree = HouseholdEngine.reduce(
      asJo,
      HouseholdAction.ResolveProposal(proposal.id, agree = true),
      nowMs = baseTime,
      nextId = ::nextId,
    ).state
    val updatedKettle = afterAgree.chores.first { it.id == kettle.id }
    assertEquals(WeightSize.LARGE, updatedKettle.weight)
    assertEquals(14, updatedKettle.intervalDays)
    assertEquals(listOf("Fill with citric acid", "Rinse well"), updatedKettle.steps.map { it.label })

    val updatedRound = afterAgree.rounds.first { it.chore.id == kettle.id }
    assertEquals(WeightSize.LARGE, updatedRound.chore.weight)
    assertEquals(listOf("Fill with citric acid", "Rinse well"), updatedRound.steps.map { it.label })
    assertTrue(updatedRound.steps.none { it.checked })
  }

  @Test
  fun updateChoreSoloHouseholdAppliesAllChangesDirectly() {
    val soloState = SampleHousehold.initial.copy(
      members = listOf(SampleHousehold.initial.members.first()),
      proposals = emptyList(),
    )
    val kettle = soloState.chores.first { it.id == "chore-kettle" }
    val action = HouseholdAction.UpdateChore(
      choreId = kettle.id,
      name = "Quick descale",
      kind = kettle.kind,
      pictogram = kettle.pictogram,
      estimatedMinutes = 8,
      weight = WeightSize.SMALL,
      intervalDays = 7,
      isAsNeeded = false,
      steps = listOf("Descaler in", "Rinse"),
    )
    assertFalse(HouseholdEngine.choreChangeNeedsAgreement(soloState, action))

    val after = HouseholdEngine.reduce(
      HouseholdSession(soloState),
      action,
      nowMs = baseTime,
      nextId = ::nextId,
    ).state
    val updated = after.chores.first { it.id == kettle.id }
    assertEquals("Quick descale", updated.name)
    assertEquals(WeightSize.SMALL, updated.weight)
    assertEquals(7, updated.intervalDays)
    assertEquals(listOf("Descaler in", "Rinse"), updated.steps.map { it.label })
    assertTrue(after.proposals.isEmpty())
  }

  @Test
  fun raiseRoundAddsReadyRoundAndNoticingContributionForAsNeededAndNoOpsWhenOpen() {
    val initial = HouseholdSession(SampleHousehold.initial)
    // Insurer call is as-needed and has no round initially
    val contribBefore = initial.state.contributions.size
    val raised = HouseholdEngine.reduce(
      initial,
      HouseholdAction.RaiseRound("chore-insurer"),
      nowMs = baseTime,
      nextId = ::nextId,
    )
    assertNotNull(raised.state.openRoundFor("chore-insurer"))
    assertEquals(contribBefore + 1, raised.state.contributions.size)
    assertEquals(ContributionOrigin.NOTICED_ROUND, raised.state.contributions.first().origin)

    // Calling RaiseRound again while already open is a no-op
    val duplicate = HouseholdEngine.reduce(
      raised,
      HouseholdAction.RaiseRound("chore-insurer"),
      nowMs = baseTime,
      nextId = ::nextId,
    )
    assertEquals(raised.state, duplicate.state)
  }

  @Test
  fun joinInvitationWithRoundIdRemovesRoundAndSchedulesNext() {
    val plantsRound = SampleHousehold.initial.rounds.first { it.chore.id == "chore-plants" }
    val withInvite = SampleHousehold.initial.copy(
      activeInvitation = Invitation(
        id = "inv-plants",
        choreName = plantsRound.chore.name,
        pictogram = plantsRound.chore.pictogram,
        kind = plantsRound.chore.kind,
        fromMemberId = SampleHousehold.JO_ID,
        estimatedMinutes = plantsRound.chore.estimatedMinutes,
        roundId = plantsRound.id,
      ),
    )
    val after = HouseholdEngine.reduce(
      HouseholdSession(withInvite),
      HouseholdAction.RespondToInvitation(join = true),
      nowMs = baseTime,
      nextId = ::nextId,
    ).state
    assertNull(after.activeInvitation)
    assertFalse(after.rounds.any { it.id == plantsRound.id })
    assertEquals(WeightSize.SMALL, after.contributions.first().weight)
    assertEquals("chore-plants", after.contributions.first().choreId)
    assertNotNull(after.upcomingRoundFor("chore-plants"))
  }

  @Test
  fun suggestionRankerNeverSuggestsHardLimitAndPrefersEasyChores() {
    val hardLimitChore = SampleHousehold.initial.chores.first { it.id in SampleHousehold.initial.currentMember.hardLimitChoreIds }
    val easyChore = SampleHousehold.initial.chores.first { it.personalCost == CostReaction.EASY }
    val drainingChore = SampleHousehold.initial.chores.first { it.personalCost == CostReaction.DRAINING && it.id != hardLimitChore.id }

    val customState = SampleHousehold.initial.copy(
      rounds = listOf(
        Round("r-limit", hardLimitChore, RoundStatus.READY, readySinceLabel = "today"),
        Round("r-drain", drainingChore, RoundStatus.READY, readySinceLabel = "today"),
        Round("r-easy", easyChore, RoundStatus.READY, readySinceLabel = "today"),
      ),
    )

    // Passing r-drain promotes r-easy and never touches r-limit
    val next = HouseholdEngine.reduce(
      HouseholdSession(customState),
      HouseholdAction.PassRound("r-drain"),
      ::nextId,
    ).state

    assertNotNull(next.nextUpRound)
    assertEquals("r-easy", next.nextUpRound?.id)
    assertNotEquals("r-limit", next.nextUpRound?.id)
  }

  @Test
  fun selfAuthoredProposalCannotBeAgreedToOnlyWithdrawn() {
    val initial = HouseholdSession(SampleHousehold.initial)
    val ownProposal = initial.state.proposals.first { it.proposedByMemberId == initial.state.currentMemberId }
    val partnerProposal = initial.state.proposals.first { it.proposedByMemberId != initial.state.currentMemberId }

    // Attempting to agree to own proposal is a no-op (ADR-0006 / Principle 2)
    val blocked = HouseholdEngine.reduce(initial, HouseholdAction.ResolveProposal(ownProposal.id, agree = true), ::nextId)
    assertTrue(blocked.state.proposals.any { it.id == ownProposal.id })

    // Withdrawing own proposal succeeds
    val withdrawn = HouseholdEngine.reduce(initial, HouseholdAction.ResolveProposal(ownProposal.id, agree = false), ::nextId)
    assertFalse(withdrawn.state.proposals.any { it.id == ownProposal.id })

    // Agreeing to partner proposal succeeds and applies the step change
    val agreed = HouseholdEngine.reduce(initial, HouseholdAction.ResolveProposal(partnerProposal.id, agree = true), ::nextId)
    assertFalse(agreed.state.proposals.any { it.id == partnerProposal.id })
    assertTrue(agreed.state.chores.first { it.id == "chore-kettle" }.steps.any { it.label == "Wipe the base dry" })
  }

  @Test
  fun noticingRoundAddsBothReadyRoundAndSmallContribution() {
    val initial = HouseholdSession(SampleHousehold.initial)
    val after = HouseholdEngine.reduce(
      initial,
      HouseholdAction.NoticeAndRaiseRound("Order dishwasher salt"),
      ::nextId,
    ).state

    assertTrue(after.rounds.any { it.chore.name == "Order dishwasher salt" })
    val top = after.contributions.first()
    assertEquals(ContributionOrigin.NOTICED_ROUND, top.origin)
    assertEquals(WeightSize.SMALL, top.weight)
  }

  @Test
  fun lowCapacitySwitchesSensoryToCalmAndPausedHidesSuggestions() {
    var session = HouseholdSession(SampleHousehold.initial.copy(sensoryProfile = SensoryProfile.LIVELY))
    session = HouseholdEngine.reduce(session, HouseholdAction.SetCapacity(CapacityLevel.LOW), ::nextId)
    assertEquals(SensoryProfile.CALM, session.state.sensoryProfile)

    session = HouseholdEngine.reduce(session, HouseholdAction.SetCapacity(CapacityLevel.PAUSED), ::nextId)
    assertNull(session.state.nextUpRound)
  }

  @Test
  fun stateRoundTripsThroughJsonSerialization() {
    val encoded = HouseholdEngine.encodeState(SampleHousehold.initial)
    val decoded = HouseholdEngine.decodeState(encoded)
    assertEquals(SampleHousehold.initial, decoded)
  }
}
