package app.teil.ui.sheets

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import app.teil.domain.HouseholdAction
import app.teil.domain.HouseholdState

/**
 * Mutually-exclusive modal sheet state: at most one sheet can be open at a time.
 */
sealed interface ActiveSheet {
  data class RoundDetail(val roundId: String) : ActiveSheet
  data class FocusMode(val roundId: String) : ActiveSheet
  data object QuickLog : ActiveSheet
  data object AddChore : ActiveSheet
  data object ChoreList : ActiveSheet
  data class ChoreDetail(val choreId: String) : ActiveSheet
  data class EditChore(val choreId: String) : ActiveSheet
  data object Capacity : ActiveSheet
  data object CheckIn : ActiveSheet
  data object HowTeilWorks : ActiveSheet
  data object InvitePartner : ActiveSheet
  data object HardLimits : ActiveSheet
  data object LinkEmail : ActiveSheet
  data class OwnContribution(val contributionId: String) : ActiveSheet
}

/**
 * Single modal sheet host seam: owns ModalBottomSheet chrome and dismissal for all flows.
 * Dismissing or pressing Back from FocusMode steps back to RoundDetail before closing the sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeilSheetHost(
  activeSheet: ActiveSheet?,
  state: HouseholdState,
  onDismiss: () -> Unit,
  onOpenSheet: (ActiveSheet) -> Unit,
  onAction: (HouseholdAction) -> Unit,
  onInviteSent: (String) -> Unit,
  onRotateInviteCode: () -> Unit = {},
  onLinkEmail: suspend (email: String, password: String) -> Result<Unit> = { _, _ -> Result.failure(UnsupportedOperationException()) },
  onEmailLinked: () -> Unit = {},
) {
  if (activeSheet == null) return
  val partnerName = state.otherMembers.firstOrNull()?.name ?: "your household"

  // Keyed per sheet class so transitioning (e.g. FocusMode -> RoundDetail on Back,
  // or Capacity -> CheckIn) mounts a fresh visible ModalBottomSheet state cleanly.
  key(activeSheet::class) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
      onDismissRequest = {
        if (activeSheet is ActiveSheet.FocusMode) {
          onOpenSheet(ActiveSheet.RoundDetail(activeSheet.roundId))
        } else {
          onDismiss()
        }
      },
      sheetState = sheetState,
      containerColor = MaterialTheme.colorScheme.surface,
    ) {
    when (activeSheet) {
      is ActiveSheet.RoundDetail -> {
        val round = state.rounds.firstOrNull { it.id == activeSheet.roundId }
        if (round == null) {
          onDismiss()
        } else {
          RoundDetailSheetContent(
            round = round,
            currentMemberId = state.currentMemberId,
            partnerName = partnerName,
            onAction = onAction,
            onStartFocus = { onOpenSheet(ActiveSheet.FocusMode(round.id)) },
            onInviteTogether = {
              onAction(HouseholdAction.InviteTogether(round.id))
              onInviteSent(round.chore.name)
              onDismiss()
            },
            onOpenChore = { onOpenSheet(ActiveSheet.ChoreDetail(round.chore.id)) },
            onDismiss = onDismiss,
          )
        }
      }

      is ActiveSheet.FocusMode -> {
        val round = state.rounds.firstOrNull { it.id == activeSheet.roundId }
        if (round == null || round.steps.isEmpty()) {
          onDismiss()
        } else {
          FocusModeSheetContent(
            round = round,
            onToggleStep = { stepId -> onAction(HouseholdAction.ToggleStep(round.id, stepId)) },
            onExitFocus = { onOpenSheet(ActiveSheet.RoundDetail(round.id)) },
            onDone = {
              onAction(HouseholdAction.CompleteRound(round.id))
              onDismiss()
            },
          )
        }
      }

      ActiveSheet.QuickLog -> QuickLogSheetContent(
        chores = state.chores,
        partnerName = partnerName,
        onAction = { action ->
          onAction(action)
          onDismiss()
        },
      )

      ActiveSheet.AddChore -> AddChoreSheetContent(
        onAdd = { action ->
          onAction(action)
          onDismiss()
        },
      )

      ActiveSheet.ChoreList -> ChoreListSheetContent(
        state = state,
        onSelectChore = { choreId -> onOpenSheet(ActiveSheet.ChoreDetail(choreId)) },
        onAddChore = { onOpenSheet(ActiveSheet.AddChore) },
      )

      is ActiveSheet.ChoreDetail -> {
        val chore = state.chores.firstOrNull { it.id == activeSheet.choreId }
        if (chore == null) {
          onDismiss()
        } else {
          ChoreDetailSheetContent(
            chore = chore,
            state = state,
            onEdit = { onOpenSheet(ActiveSheet.EditChore(chore.id)) },
            onRaiseRound = {
              onAction(HouseholdAction.RaiseRound(chore.id))
              onDismiss()
            },
            onArchive = {
              onAction(HouseholdAction.ArchiveChore(chore.id))
              onDismiss()
            },
          )
        }
      }

      is ActiveSheet.EditChore -> {
        val chore = state.chores.firstOrNull { it.id == activeSheet.choreId }
        if (chore == null) {
          onDismiss()
        } else {
          EditChoreSheetContent(
            chore = chore,
            partnerName = if (state.members.size > 1) partnerName else null,
            onSave = { action ->
              onAction(action)
              onDismiss()
            },
          )
        }
      }

      ActiveSheet.Capacity -> CapacitySheetContent(
        state = state,
        onSelectCapacity = { level ->
          onAction(HouseholdAction.SetCapacity(level))
          onDismiss()
        },
        onOpenCheckIn = { onOpenSheet(ActiveSheet.CheckIn) },
      )

      ActiveSheet.CheckIn -> CheckInSheetContent(onDismiss = onDismiss)

      ActiveSheet.HowTeilWorks -> HowTeilWorksSheetContent(onDismiss = onDismiss)

      ActiveSheet.InvitePartner -> {
        val hid = state.householdId
        val code = state.inviteCode
        if (hid.isNullOrBlank() || code.isNullOrBlank()) {
          onDismiss()
        } else {
          InvitePartnerSheetContent(
            householdId = hid,
            inviteCode = code,
            onRotateCode = onRotateInviteCode,
          )
        }
      }

      ActiveSheet.HardLimits -> HardLimitsSheetContent(
        chores = state.chores,
        myLimitIds = state.currentMember.hardLimitChoreIds,
        onToggleLimit = { choreId -> onAction(HouseholdAction.ToggleHardLimit(choreId)) },
      )

      ActiveSheet.LinkEmail -> LinkEmailSheetContent(
        onLinkEmail = onLinkEmail,
        onLinked = {
          onEmailLinked()
          onDismiss()
        },
      )

      is ActiveSheet.OwnContribution -> {
        val entry = state.contributions.firstOrNull { it.id == activeSheet.contributionId }
        if (entry == null) {
          onDismiss()
        } else {
          ContributionSheetContent(
            entry = entry,
            onRemove = {
              onAction(HouseholdAction.RemoveOwnContribution(entry.id))
              onDismiss()
            },
            onKeep = onDismiss,
          )
        }
      }
    }
  }
}
}
