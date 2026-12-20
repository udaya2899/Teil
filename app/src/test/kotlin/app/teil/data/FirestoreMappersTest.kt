package app.teil.data

import app.teil.domain.CapacityLevel
import app.teil.domain.Chore
import app.teil.domain.ChoreKind
import app.teil.domain.ChorePictogram
import app.teil.domain.CostReaction
import app.teil.domain.Member
import app.teil.domain.MemberColorSlot
import app.teil.domain.Round
import app.teil.domain.RoundStatus
import app.teil.domain.SensoryProfile
import app.teil.domain.Step
import app.teil.domain.WeightSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
}
