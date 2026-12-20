package app.teil.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InviteLinkCodecTest {
  @Test
  fun `encode and decode round-trips QR invite link`() {
    val code = InviteLinkCodec.generateInviteCode()
    assertTrue(code.length in 8..32)
    val uri = InviteLinkCodec.encode("hh-abc123", code)
    val parsed = InviteLinkCodec.decode(uri)
    assertNotNull(parsed)
    assertEquals("hh-abc123", parsed!!.householdId)
    assertEquals(code, parsed.inviteCode)
  }

  @Test
  fun `decode accepts manual colon format and rejects malformed input`() {
    val parsed = InviteLinkCodec.decode("hh-999:ABCD-EFGH-2345")
    assertNotNull(parsed)
    assertEquals("hh-999", parsed!!.householdId)
    assertEquals("ABCD-EFGH-2345", parsed.inviteCode)

    assertNull(InviteLinkCodec.decode(""))
    assertNull(InviteLinkCodec.decode("short"))
    assertNull(InviteLinkCodec.decode("teil://join?h=only-id"))
  }

  @Test
  fun `addChore creates chore and opens ready round, toggleHardLimit updates member`() {
    var counter = 0
    val start = HouseholdSession(SampleHousehold.initial)
    val afterAdd = HouseholdEngine.reduce(
      start,
      HouseholdAction.AddChore(
        name = "Clean coffee machine",
        kind = ChoreKind.PHYSICAL,
        pictogram = ChorePictogram.KETTLE,
        weight = WeightSize.MEDIUM,
        estimatedMinutes = 10,
        intervalDays = 7,
        steps = listOf("Empty grounds", "Rinse drip tray"),
      ),
    ) { "${++counter}" }

    val added = afterAdd.state.chores.firstOrNull { it.name == "Clean coffee machine" }
    assertNotNull(added)
    assertEquals(2, added!!.steps.size)
    assertTrue(afterAdd.state.rounds.any { it.chore.id == added.id })

    val afterLimit = HouseholdEngine.reduce(
      afterAdd,
      HouseholdAction.ToggleHardLimit(added.id),
    ) { "${++counter}" }
    assertTrue(added.id in afterLimit.state.currentMember.hardLimitChoreIds)
  }
}
