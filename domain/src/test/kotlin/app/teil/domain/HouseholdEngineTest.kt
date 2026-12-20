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

    // Agreeing to partner proposal succeeds
    val agreed = HouseholdEngine.reduce(initial, HouseholdAction.ResolveProposal(partnerProposal.id, agree = true), ::nextId)
    assertFalse(agreed.state.proposals.any { it.id == partnerProposal.id })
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
