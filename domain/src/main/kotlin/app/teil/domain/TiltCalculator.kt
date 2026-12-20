package app.teil.domain

import kotlin.math.abs
import kotlin.math.pow

/**
 * Computes the soft, decaying household tilt (ADR-0002).
 * Older contributions fade with a 14-day half-life, and expectations scale with
 * each member's agreed share and current capacity so low/paused capacity never
 * counts against anyone.
 */
object TiltCalculator {
  private const val HALF_LIFE_DAYS = 14.0

  fun compute(members: List<Member>, contributions: List<Contribution>): TiltState {
    if (members.size < 2) {
      return TiltState(0.5f, 0.5f, TiltDirection.LEVEL, null)
    }
    val first = members[0]
    val second = members[1]

    var firstScore = 0.0
    var secondScore = 0.0

    for (entry in contributions) {
      val decay = 0.5.pow(entry.daysAgo / HALF_LIFE_DAYS)
      val splitWeight = (entry.weight.units * decay) / entry.contributorIds.size.coerceAtLeast(1)
      if (first.id in entry.contributorIds) firstScore += splitWeight
      if (second.id in entry.contributorIds) secondScore += splitWeight
    }

    val firstCapacityFactor = capacityFactor(first.capacity)
    val secondCapacityFactor = capacityFactor(second.capacity)

    val firstExpected = (first.agreedShare * firstCapacityFactor).coerceAtLeast(0.05)
    val secondExpected = (second.agreedShare * secondCapacityFactor).coerceAtLeast(0.05)
    val expectedSum = firstExpected + secondExpected

    val totalScore = firstScore + secondScore
    if (totalScore <= 0.01) {
      return TiltState(0.5f, 0.5f, TiltDirection.LEVEL, null)
    }

    // Compare actual ratio against capacity-adjusted share ratio, clamped softly
    // so the visual bands always stay calm and readable rather than extreme.
    val actualFirstRatio = firstScore / totalScore
    val targetFirstRatio = firstExpected / expectedSum
    val delta = actualFirstRatio - targetFirstRatio

    val bandFirst = (0.5 + delta * 0.6).coerceIn(0.28, 0.72).toFloat()
    val bandSecond = 1f - bandFirst

    return when {
      abs(delta) < 0.08 -> TiltState(bandFirst, bandSecond, TiltDirection.LEVEL, null)
      delta > 0 -> TiltState(bandFirst, bandSecond, TiltDirection.TOWARD_FIRST, first.name)
      else -> TiltState(bandFirst, bandSecond, TiltDirection.TOWARD_SECOND, second.name)
    }
  }

  private fun capacityFactor(level: CapacityLevel): Double = when (level) {
    CapacityLevel.FULL -> 1.0
    CapacityLevel.LOW -> 0.5
    CapacityLevel.PAUSED -> 0.1
  }
}
