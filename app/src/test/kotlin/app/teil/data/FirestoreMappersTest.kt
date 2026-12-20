package app.teil.data

import app.teil.domain.CapacityLevel
import app.teil.domain.Chore
import app.teil.domain.ChoreKind
import app.teil.domain.ChorePictogram
import app.teil.domain.CostReaction
import app.teil.domain.DAY_MS
import app.teil.domain.Member
import app.teil.domain.MemberColorSlot
import app.teil.domain.Proposal
import app.teil.domain.ProposalKind
import app.teil.domain.Round
import app.teil.domain.RoundStatus
import app.teil.domain.SensoryProfile
import app.teil.domain.Step
import app.teil.domain.WeightSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FirestoreMappersTest {
  @Test
  fun `assembleState merges members, owner private costs, rounds, and partner together-invitation`() {
    val now = 1_800_000_000_000L
    val household = FirestoreMappers.householdCreateMap("Our Flat", "uid-a", "ABCD-EFGH-2345", now)
    val memberA = FirestoreMappers.memberMap(
      Member("uid-a", "Mika", MemberColorSlot.ORANGE, CapacityLevel.FULL),
      SensoryProfile.BALANCED,
      now,
      now,
    )
    val memberB = FirestoreMappers.memberMap(
      Member("uid-b", "Jo", MemberColorSlot.LILAC, CapacityLevel.LOW),
      SensoryProfile.CALM,
      now,
      now,
    )
    val chore = Chore(
      id = "ch-1",
      name = "Water the plants",
      kind = ChoreKind.PHYSICAL,
      pictogram = ChorePictogram.PLANTS,
      weight = WeightSize.SMALL,
      estimatedMinutes = 5,
      intervalDays = 4,
      steps = listOf(Step("s1", "Check soil")),
    )
    val choreDoc = FirestoreMappers.choreMap(chore, createdByUid = "uid-a", nowMs = now)
    val roundDoc = FirestoreMappers.roundMap(
      Round(id = "r-1", chore = chore, status = RoundStatus.READY, readySinceLabel = "ready today"),
      invitedTogetherByUid = "uid-b",
      readySinceEpochMs = now,
      nowMs = now,
    )
    val privateCosts = FirestoreMappers.privateCostsMap(mapOf("ch-1" to CostReaction.EASY), now)

    val state = FirestoreMappers.assembleState(
      householdId = "hh-1",
      myUid = "uid-a",
      householdData = household,
      memberDocs = listOf(memberB, memberA),
      privateCostsData = privateCosts,
      choreDocs = listOf(choreDoc),
      roundDocs = listOf(roundDoc),
      contributionDocs = emptyList(),
      proposalDocs = emptyList(),
      pendingCostReactionRoundTitle = null,
      nowMs = now,
    )

    assertEquals("Our Flat", state.householdName)
    assertEquals("hh-1", state.householdId)
    assertEquals("ABCD-EFGH-2345", state.inviteCode)
    assertEquals(listOf("uid-a", "uid-b"), state.members.map { it.id })
    assertEquals(SensoryProfile.BALANCED, state.sensoryProfile)
    assertEquals(CostReaction.EASY, state.chores.single().personalCost)
    assertNotNull(state.activeInvitation)
    assertEquals("uid-b", state.activeInvitation!!.fromMemberId)
    assertTrue(state.nextUpRound != null)
  }

  @Test
  fun `upcoming round maps to READY with future timestamp and restores as UPCOMING`() {
    val now = 1_800_000_000_000L
    val future = now + 4 * DAY_MS
    val household = FirestoreMappers.householdCreateMap("Our Flat", "uid-a", "ABCD-EFGH-2345", now)
    val memberA = FirestoreMappers.memberMap(
      Member("uid-a", "Mika", MemberColorSlot.ORANGE, CapacityLevel.FULL),
      SensoryProfile.CALM,
      now,
      now,
    )
    val chore = Chore(
      id = "ch-1",
      name = "Water the plants",
      kind = ChoreKind.PHYSICAL,
      pictogram = ChorePictogram.PLANTS,
      weight = WeightSize.SMALL,
      estimatedMinutes = 5,
      intervalDays = 4,
    )
    val choreDoc = FirestoreMappers.choreMap(chore, createdByUid = "uid-a", nowMs = now)
    val roundDoc = FirestoreMappers.roundMap(
      Round(
        id = "r-upcoming",
        chore = chore,
        status = RoundStatus.UPCOMING,
        readySinceLabel = "",
        readyAtEpochMs = future,
      ),
      readySinceEpochMs = future,
      nowMs = now,
    )
    assertEquals("READY", roundDoc["status"])
    assertEquals(future, roundDoc["readySinceEpochMs"])

    val state = FirestoreMappers.assembleState(
      householdId = "hh-1",
      myUid = "uid-a",
      householdData = household,
      memberDocs = listOf(memberA),
      privateCostsData = null,
      choreDocs = listOf(choreDoc),
      roundDocs = listOf(roundDoc),
      contributionDocs = emptyList(),
      proposalDocs = emptyList(),
      pendingCostReactionRoundTitle = null,
      nowMs = now,
    )
    val restored = state.rounds.single()
    assertEquals(RoundStatus.UPCOMING, restored.status)
    assertEquals(future, restored.readyAtEpochMs)
    assertNull(state.nextUpRound)
  }

  @Test
  fun `proposal payload round trips with sentinel values for unchanged fields`() {
    val now = 1_800_000_000_000L
    val household = FirestoreMappers.householdCreateMap("Our Flat", "uid-a", "ABCD-EFGH-2345", now)
    val memberA = FirestoreMappers.memberMap(
      Member("uid-a", "Mika", MemberColorSlot.ORANGE, CapacityLevel.FULL),
      SensoryProfile.CALM,
      now,
      now,
    )
    val partialProposal = Proposal(
      id = "prop-w",
      kind = ProposalKind.CHORE_CHANGE,
      title = "Change Kettle",
      summary = "Mika suggests: weight Medium → Large",
      proposedByMemberId = "uid-a",
      expiresInDays = 7,
      choreId = "ch-kettle",
      proposedWeight = WeightSize.LARGE,
      proposedIntervalDays = null,
      proposedSteps = null,
    )
    val partialDoc = FirestoreMappers.proposalCreateMap(partialProposal, nowMs = now)
    assertEquals("LARGE", partialDoc["proposedWeight"])
    assertEquals(-1, partialDoc["proposedIntervalDays"])
    assertEquals(false, partialDoc["changesSteps"])

    val asNeededProposal = partialProposal.copy(
      id = "prop-s",
      proposedWeight = null,
      proposedIntervalDays = 0,
      proposedSteps = listOf("Rinse"),
    )
    val asNeededDoc = FirestoreMappers.proposalCreateMap(asNeededProposal, nowMs = now)
    assertEquals("", asNeededDoc["proposedWeight"])
    assertEquals(0, asNeededDoc["proposedIntervalDays"])
    assertEquals(true, asNeededDoc["changesSteps"])

    val state = FirestoreMappers.assembleState(
      householdId = "hh-1",
      myUid = "uid-a",
      householdData = household,
      memberDocs = listOf(memberA),
      privateCostsData = null,
      choreDocs = emptyList(),
      roundDocs = emptyList(),
      contributionDocs = emptyList(),
      proposalDocs = listOf(partialDoc, asNeededDoc),
      pendingCostReactionRoundTitle = null,
      nowMs = now,
    )
    val p1 = state.proposals.first { it.id == "prop-w" }
    assertEquals(ProposalKind.CHORE_CHANGE, p1.kind)
    assertEquals(WeightSize.LARGE, p1.proposedWeight)
    assertNull(p1.proposedIntervalDays)
    assertNull(p1.proposedSteps)

    val p2 = state.proposals.first { it.id == "prop-s" }
    assertEquals(ProposalKind.CHORE_CHANGE, p2.kind)
    assertNull(p2.proposedWeight)
    assertEquals(0, p2.proposedIntervalDays)
    assertEquals(listOf("Rinse"), p2.proposedSteps)
  }

  @Test
  fun `choreUpdateMap omits createdByUid`() {
    val chore = Chore(
      id = "ch-1",
      name = "Water the plants",
      kind = ChoreKind.PHYSICAL,
      pictogram = ChorePictogram.PLANTS,
      weight = WeightSize.SMALL,
      estimatedMinutes = 5,
    )
    val updateMap = FirestoreMappers.choreUpdateMap(chore, archived = true, nowMs = 1_800_000_000_000L)
    assertFalse(updateMap.containsKey("createdByUid"))
    assertEquals(true, updateMap["archived"])
  }
}
