package app.teil.domain

import kotlinx.serialization.Serializable

const val DAY_MS = 86_400_000L

@Serializable
enum class ChoreKind {
  PHYSICAL,
  COGNITIVE,
}

@Serializable
enum class ChorePictogram {
  KETTLE,
  DENTIST,
  PLANTS,
  DISHES,
  LAUNDRY,
  KEEP_TIDY,
  MAIL,
  GROCERIES,
  FLOOR,
  BIN,
  PHYSICAL_DEFAULT,
  COGNITIVE_DEFAULT,
}

@Serializable
enum class CapacityLevel {
  FULL,
  LOW,
  PAUSED,
}

@Serializable
enum class SensoryProfile {
  CALM,
  BALANCED,
  LIVELY,
}

@Serializable
enum class NotificationPreset {
  GENTLE_DIGEST,
  NUDGE_ME,
  QUIET,
}

@Serializable
enum class WeightSize(val units: Int) {
  SMALL(1),
  MEDIUM(2),
  LARGE(3),
}

@Serializable
enum class CostReaction(val rank: Int) {
  EASY(0),
  OKAY(1),
  DRAINING(2),
}

@Serializable
enum class MemberColorSlot {
  ORANGE,
  LILAC,
}

@Serializable
data class Member(
  val id: String,
  val name: String,
  val colorSlot: MemberColorSlot,
  val capacity: CapacityLevel,
  val daysInCurrentCapacity: Int = 0,
  val agreedShare: Float = 0.5f,
  val hardLimitChoreIds: Set<String> = emptySet(),
)

@Serializable
data class Step(
  val id: String,
  val label: String,
  val checked: Boolean = false,
)

@Serializable
data class Chore(
  val id: String,
  val name: String,
  val kind: ChoreKind,
  val pictogram: ChorePictogram,
  val weight: WeightSize,
  val estimatedMinutes: Int,
  val steps: List<Step> = emptyList(),
  val intervalDays: Int = 0,
  val isAsNeeded: Boolean = false,
  val personalCost: CostReaction = CostReaction.OKAY,
  val shareCostWithHousehold: Boolean = false,
)

@Serializable
enum class RoundStatus {
  UPCOMING,
  SUGGESTED,
  CLAIMED,
  READY,
  DONE,
  SKIPPED,
}

@Serializable
data class Round(
  val id: String,
  val chore: Chore,
  val status: RoundStatus,
  val suggestedForMemberId: String? = null,
  val claimedByMemberId: String? = null,
  val readySinceLabel: String,
  val reasonHint: String? = null,
  val steps: List<Step> = chore.steps,
  val readyAtEpochMs: Long = 0L,
)

fun Round.isOpen(): Boolean =
  status == RoundStatus.READY || status == RoundStatus.SUGGESTED || status == RoundStatus.CLAIMED

@Serializable
enum class ContributionOrigin {
  ROUND,
  AD_HOC,
  NOTICED_ROUND,
}

@Serializable
data class Contribution(
  val id: String,
  val title: String,
  val kind: ChoreKind,
  val pictogram: ChorePictogram,
  val weight: WeightSize,
  val contributorIds: List<String>,
  val daysAgo: Int,
  val whenLabel: String,
  val origin: ContributionOrigin = ContributionOrigin.ROUND,
  val choreId: String? = null,
  val authorMemberId: String? = null,
  val completedAtEpochMs: Long = 0L,
)

@Serializable
enum class ProposalKind {
  WEIGHT,
  SHARE,
  INTERVAL,
  STEPS,
  CHORE_CHANGE,
}

@Serializable
data class Proposal(
  val id: String,
  val kind: ProposalKind,
  val title: String,
  val summary: String,
  val proposedByMemberId: String,
  val expiresInDays: Int,
  val choreId: String? = null,
  val proposedWeight: WeightSize? = null,
  val proposedIntervalDays: Int? = null,
  val proposedSteps: List<String>? = null,
)

@Serializable
data class Invitation(
  val id: String,
  val choreName: String,
  val pictogram: ChorePictogram,
  val kind: ChoreKind,
  val fromMemberId: String,
  val estimatedMinutes: Int,
  val roundId: String? = null,
)

enum class TiltDirection {
  LEVEL,
  TOWARD_FIRST,
  TOWARD_SECOND,
}

data class TiltState(
  val firstFraction: Float,
  val secondFraction: Float,
  val direction: TiltDirection,
  val leaningMemberName: String?,
)

@Serializable
data class HouseholdState(
  val householdName: String,
  val currentMemberId: String,
  val members: List<Member>,
  val chores: List<Chore>,
  val rounds: List<Round>,
  val contributions: List<Contribution>,
  val proposals: List<Proposal>,
  val activeInvitation: Invitation?,
  val sensoryProfile: SensoryProfile = SensoryProfile.CALM,
  val notificationPreset: NotificationPreset = NotificationPreset.GENTLE_DIGEST,
  val householdPaused: Boolean = false,
  val pendingCostReactionRoundTitle: String? = null,
  val householdId: String? = null,
  val inviteCode: String? = null,
) {
  val currentMember: Member
    get() = members.firstOrNull { it.id == currentMemberId }
      ?: members.firstOrNull()
      ?: Member(
        id = currentMemberId,
        name = "You",
        colorSlot = MemberColorSlot.ORANGE,
        capacity = CapacityLevel.FULL,
      )

  val otherMembers: List<Member>
    get() = members.filter { it.id != currentMemberId }

  val tilt: TiltState
    get() = TiltCalculator.compute(members, contributions)

  val nextUpRound: Round?
    get() {
      if (householdPaused || currentMember.capacity == CapacityLevel.PAUSED) return null
      val limits = currentMember.hardLimitChoreIds
      return rounds.firstOrNull {
        it.status == RoundStatus.CLAIMED && it.claimedByMemberId == currentMemberId
      }
        ?: rounds.firstOrNull {
          it.status == RoundStatus.SUGGESTED &&
            it.suggestedForMemberId == currentMemberId &&
            it.chore.id !in limits
        }
        ?: rounds.firstOrNull {
          it.status == RoundStatus.READY && it.chore.id !in limits
        }
    }

  val alsoReadyRounds: List<Round>
    get() {
      val heroId = nextUpRound?.id
      return rounds
        .filter {
          it.id != heroId &&
            (it.status == RoundStatus.READY || it.status == RoundStatus.CLAIMED || it.status == RoundStatus.SUGGESTED)
        }
        .take(2)
    }

  val allOpenRoundsCount: Int
    get() = rounds.count {
      it.status == RoundStatus.READY || it.status == RoundStatus.CLAIMED || it.status == RoundStatus.SUGGESTED
    }

  val needsSustainedCapacityReview: Boolean
    get() = members.any { it.capacity != CapacityLevel.FULL && it.daysInCurrentCapacity >= 10 }

  fun openRoundFor(choreId: String): Round? =
    rounds.firstOrNull { it.chore.id == choreId && it.isOpen() }

  fun upcomingRoundFor(choreId: String): Round? =
    rounds.firstOrNull { it.chore.id == choreId && it.status == RoundStatus.UPCOMING }
}
