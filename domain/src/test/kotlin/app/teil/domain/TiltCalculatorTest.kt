package app.teil.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TiltCalculatorTest {
  @Test
  fun equalRecentWorkIsLevel() {
    val state = SampleHousehold.initial
    val tilt = TiltCalculator.compute(state.members, state.contributions)
    assertEquals(TiltDirection.LEVEL, tilt.direction)
    assertTrue(tilt.firstFraction in 0.42f..0.58f)
  }

  @Test
  fun loweredCapacityNeverCountsAgainstMember() {
    val members = listOf(
      Member("a", "Mika", MemberColorSlot.ORANGE, CapacityLevel.FULL, agreedShare = 0.5f),
      Member("b", "Jo", MemberColorSlot.LILAC, CapacityLevel.LOW, agreedShare = 0.5f),
    )
    val contributions = listOf(
      Contribution("1", "Groceries", ChoreKind.PHYSICAL, ChorePictogram.GROCERIES, WeightSize.MEDIUM, listOf("a"), 1, "Yesterday"),
      Contribution("2", "Dishes", ChoreKind.PHYSICAL, ChorePictogram.DISHES, WeightSize.SMALL, listOf("b"), 1, "Yesterday"),
    )
    // Mika did 2x Jo while Jo is at 0.5 capacity => exact level!
    val tilt = TiltCalculator.compute(members, contributions)
    assertEquals(TiltDirection.LEVEL, tilt.direction)
  }
}
