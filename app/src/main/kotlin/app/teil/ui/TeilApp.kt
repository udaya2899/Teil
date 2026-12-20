package app.teil.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.teil.R
import app.teil.data.OnboardingState
import app.teil.data.SyncStatus
import app.teil.domain.AppUpdateManifest
import app.teil.domain.HouseholdAction
import app.teil.domain.HouseholdEngine
import app.teil.domain.HouseholdState
import app.teil.domain.InviteLinkCodec
import app.teil.domain.SampleHousehold
import app.teil.ui.components.NavDestinationGlyph
import app.teil.ui.components.PlusGlyph
import app.teil.ui.components.TeilLogoPlaque
import app.teil.ui.components.TeilNavIcon
import app.teil.ui.components.pressScale
import app.teil.ui.components.rememberReduceMotion
import app.teil.ui.screens.HouseholdScreen
import app.teil.ui.screens.LedgerScreen
import app.teil.ui.screens.NowScreen
import app.teil.ui.screens.OnboardingScreen
import app.teil.ui.screens.RoundsScreen
import app.teil.ui.sheets.ActiveSheet
import app.teil.ui.sheets.TeilSheetHost
import app.teil.ui.theme.TeilTheme
import app.teil.update.AppUpdateUiState
import kotlinx.coroutines.launch

enum class TeilDestination(
  val labelRes: Int,
  val icon: TeilNavIcon,
) {
  NOW(R.string.nav_now, TeilNavIcon.NOW),
  ROUNDS(R.string.nav_rounds, TeilNavIcon.ROUNDS),
  LEDGER(R.string.nav_ledger, TeilNavIcon.LEDGER),
  HOUSEHOLD(R.string.nav_household, TeilNavIcon.HOUSEHOLD),
}

@Composable
fun TeilApp(
  initialTab: TeilDestination = TeilDestination.NOW,
  openQuickLogOnLaunch: Boolean = false,
  openCapacityOnLaunch: Boolean = false,
  openFirstRoundOnLaunch: Boolean = false,
  viewModel: TeilViewModel = viewModel(),
) {
  val state by viewModel.state.collectAsStateWithLifecycle()
  val onboarding by viewModel.onboardingState.collectAsStateWithLifecycle()
  val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
  val linkedEmail by viewModel.linkedEmail.collectAsStateWithLifecycle()
  val updateState by viewModel.updateState.collectAsStateWithLifecycle()
  val context = LocalContext.current

  when (val currentOnboarding = onboarding) {
    OnboardingState.Loading -> {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(TeilTheme.colors.skyBand),
        contentAlignment = Alignment.Center,
      ) {
        TeilLogoPlaque(size = 56.dp)
      }
    }

    OnboardingState.NeedsSetup -> {
      OnboardingScreen(
        onCreateHousehold = viewModel::createHousehold,
        onJoinHousehold = viewModel::joinHousehold,
        onRecoverEmail = viewModel::signInWithEmail,
        onEnterLocalPreview = viewModel::enterLocalPreview,
      )
    }

    is OnboardingState.Ready -> {
      LaunchedEffect(currentOnboarding.isLocalDemo) {
        if (!currentOnboarding.isLocalDemo) {
          viewModel.maybeAutoCheckUpdates()
        }
      }
      val initialSheet = remember(openQuickLogOnLaunch, openCapacityOnLaunch, openFirstRoundOnLaunch) {
        when {
          openQuickLogOnLaunch -> ActiveSheet.QuickLog
          openCapacityOnLaunch -> ActiveSheet.Capacity
          openFirstRoundOnLaunch -> state.nextUpRound?.id?.let { ActiveSheet.RoundDetail(it) }
          else -> null
        }
      }
      TeilAppContent(
        state = state,
        initialTab = initialTab,
        initialSheet = initialSheet,
        syncStatus = syncStatus,
        linkedEmail = linkedEmail,
        isLocalDemo = currentOnboarding.isLocalDemo,
        onAction = viewModel::dispatch,
        onLinkEmail = viewModel::linkEmailAccount,
        onExportJson = viewModel::exportHouseholdJson,
        onExitPreview = viewModel::exitLocalPreview,
        onLeaveHousehold = viewModel::leaveHousehold,
        installedVersionLabel = viewModel.installedVersionLabel,
        updateState = updateState,
        onCheckUpdates = viewModel::checkForUpdates,
        onDownloadUpdate = viewModel::downloadUpdate,
        onInstallUpdate = { viewModel.installDownloadedUpdate(context) },
      )
    }
  }
}

@Composable
fun TeilAppContent(
  state: HouseholdState,
  initialTab: TeilDestination = TeilDestination.NOW,
  initialSheet: ActiveSheet? = null,
  syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
  linkedEmail: String? = null,
  isLocalDemo: Boolean = true,
  onAction: (HouseholdAction) -> Unit,
  onLinkEmail: suspend (email: String, password: String) -> Result<Unit> = { _, _ -> Result.failure(UnsupportedOperationException()) },
  onExportJson: () -> String = { "" },
  onExitPreview: (() -> Unit)? = null,
  onLeaveHousehold: (suspend () -> Result<Unit>)? = null,
  installedVersionLabel: String? = null,
  updateState: AppUpdateUiState = AppUpdateUiState.Idle,
  onCheckUpdates: (() -> Unit)? = null,
  onDownloadUpdate: ((AppUpdateManifest) -> Unit)? = null,
  onInstallUpdate: (() -> Unit)? = null,
) {
  var currentDestination by rememberSaveable { mutableStateOf(initialTab) }
  var activeSheet by remember { mutableStateOf(initialSheet) }
  var dismissedUpdateVersion by rememberSaveable { mutableStateOf<String?>(null) }

  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val context = LocalContext.current
  val colors = TeilTheme.colors
  val partnerName = state.otherMembers.firstOrNull()?.name ?: "your household"
  val reduceMotion = rememberReduceMotion(state.sensoryProfile)

  fun showSnackbar(message: String, undoable: Boolean) {
    scope.launch {
      snackbarHostState.currentSnackbarData?.dismiss()
      val result = snackbarHostState.showSnackbar(
        message = message,
        actionLabel = if (undoable) context.getString(R.string.action_undo) else null,
        duration = SnackbarDuration.Short,
      )
      if (undoable && result == SnackbarResult.ActionPerformed) {
        onAction(HouseholdAction.Undo)
      }
    }
  }

  /**
   * Single dispatch entry point pairing domain actions with localized feedback & Undo.
   */
  fun dispatch(action: HouseholdAction) {
    val roundName = when (action) {
      is HouseholdAction.ClaimRound -> state.rounds.firstOrNull { it.id == action.roundId }?.chore?.name
      is HouseholdAction.PassRound -> state.rounds.firstOrNull { it.id == action.roundId }?.chore?.name
      is HouseholdAction.CompleteRound -> state.rounds.firstOrNull { it.id == action.roundId }?.chore?.name
      is HouseholdAction.SkipRound -> state.rounds.firstOrNull { it.id == action.roundId }?.chore?.name
      is HouseholdAction.CloseByOutsideHelp -> state.rounds.firstOrNull { it.id == action.roundId }?.chore?.name
      else -> null
    }
    val choreName = when (action) {
      is HouseholdAction.LogChore -> state.chores.firstOrNull { it.id == action.choreId }?.name
      is HouseholdAction.ArchiveChore -> state.chores.firstOrNull { it.id == action.choreId }?.name
      is HouseholdAction.UpdateChore -> action.name.trim().ifEmpty {
        state.chores.firstOrNull { it.id == action.choreId }?.name
      }
      is HouseholdAction.RaiseRound -> state.chores.firstOrNull { it.id == action.choreId }?.name
      else -> null
    }
    val choreChangeNeedsAgreement = (action as? HouseholdAction.UpdateChore)?.let {
      HouseholdEngine.choreChangeNeedsAgreement(state, it)
    } == true
    val proposal = (action as? HouseholdAction.ResolveProposal)?.let { a ->
      state.proposals.firstOrNull { it.id == a.proposalId }
    }

    onAction(action)

    when (action) {
      is HouseholdAction.ClaimRound -> roundName?.let {
        showSnackbar(context.getString(R.string.now_claimed_snackbar, it), undoable = true)
      }
      is HouseholdAction.PassRound -> roundName?.let {
        showSnackbar(context.getString(R.string.now_passed_snackbar, it), undoable = true)
      }
      is HouseholdAction.CompleteRound -> roundName?.let {
        showSnackbar(context.getString(R.string.now_done_snackbar, it), undoable = true)
      }
      is HouseholdAction.SkipRound -> roundName?.let {
        showSnackbar(context.getString(R.string.round_skipped_snackbar, it), undoable = true)
      }
      is HouseholdAction.CloseByOutsideHelp -> roundName?.let {
        showSnackbar(context.getString(R.string.round_outside_snackbar, it), undoable = true)
      }
      is HouseholdAction.LogChore -> choreName?.let {
        showSnackbar(context.getString(R.string.now_done_snackbar, it), undoable = true)
      }
      is HouseholdAction.LogAdHoc -> if (action.title.isNotBlank()) {
        showSnackbar(context.getString(R.string.now_done_snackbar, action.title.trim()), undoable = true)
      }
      is HouseholdAction.NoticeAndRaiseRound -> if (action.title.isNotBlank()) {
        showSnackbar(context.getString(R.string.log_noticed_snackbar), undoable = true)
      }
      is HouseholdAction.RemoveOwnContribution -> {
        showSnackbar(context.getString(R.string.ledger_removed_snackbar), undoable = true)
      }
      is HouseholdAction.ResolveProposal -> if (proposal != null) {
        if (action.agree) {
          showSnackbar(context.getString(R.string.household_proposal_agreed_snackbar, proposal.title), undoable = false)
        } else if (proposal.proposedByMemberId == state.currentMemberId) {
          showSnackbar(context.getString(R.string.household_proposal_withdrawn_snackbar), undoable = false)
        }
      }
      is HouseholdAction.AddChore -> if (action.name.isNotBlank()) {
        showSnackbar(context.getString(R.string.add_chore_snackbar, action.name.trim()), undoable = false)
      }
      is HouseholdAction.ArchiveChore -> choreName?.let {
        showSnackbar(context.getString(R.string.chore_removed_snackbar, it), undoable = true)
      }
      is HouseholdAction.UpdateChore -> {
        if (choreChangeNeedsAgreement) {
          showSnackbar(context.getString(R.string.chore_edit_proposed_snackbar, partnerName), undoable = false)
        } else if (choreName != null) {
          showSnackbar(context.getString(R.string.chore_edit_saved_snackbar, choreName), undoable = false)
        }
      }
      is HouseholdAction.RaiseRound -> choreName?.let {
        showSnackbar(context.getString(R.string.chore_raise_snackbar, it), undoable = true)
      }
      is HouseholdAction.RotateInviteCode -> {
        showSnackbar(context.getString(R.string.invite_sheet_code_rotated), undoable = false)
      }
      else -> Unit
    }
  }

  BackHandler(enabled = currentDestination != TeilDestination.NOW) {
    currentDestination = TeilDestination.NOW
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Row(modifier = Modifier.fillMaxSize()) {
      if (useRail) {
        NavigationRail(
          containerColor = colors.navSurface,
          contentColor = MaterialTheme.colorScheme.onSurface,
          header = {
            TeilLogoPlaque(
              size = 36.dp,
              containerColor = colors.skyBand,
              glyphColor = colors.onSkyBand,
              modifier = Modifier.padding(top = 12.dp, bottom = 12.dp),
            )
          },
          modifier = Modifier.fillMaxHeight(),
        ) {
          TeilDestination.entries.forEach { dest ->
            val selected = dest == currentDestination
            NavigationRailItem(
              selected = selected,
              onClick = { currentDestination = dest },
              icon = {
                NavDestinationGlyph(
                  icon = dest.icon,
                  color = if (selected) colors.onNavIndicator else MaterialTheme.colorScheme.onSurfaceVariant,
                  filled = selected,
                )
              },
              label = { Text(stringResource(dest.labelRes)) },
              colors = NavigationRailItemDefaults.colors(
                indicatorColor = colors.navIndicator,
                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
              ),
            )
          }
        }
      }

      Scaffold(
        modifier = Modifier.weight(1f),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
          if (currentDestination == TeilDestination.NOW || currentDestination == TeilDestination.ROUNDS) {
            val fabDesc = stringResource(R.string.log_sheet_title)
            val fabInteraction = remember { MutableInteractionSource() }
            FloatingActionButton(
              onClick = { activeSheet = ActiveSheet.QuickLog },
              interactionSource = fabInteraction,
              modifier = Modifier
                .semantics { contentDescription = fabDesc }
                .pressScale(fabInteraction, reduceMotion, pressedScale = 0.94f),
              shape = RoundedCornerShape(16.dp),
              containerColor = colors.memberOrange,
              contentColor = colors.onMemberOrange,
              elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 0.dp,
                pressedElevation = 0.dp,
                focusedElevation = 0.dp,
                hoveredElevation = 0.dp,
              ),
            ) {
              PlusGlyph(color = colors.onMemberOrange, size = 24.dp)
            }
          }
        },
        bottomBar = {
          if (!useRail) {
            NavigationBar(
              containerColor = colors.navSurface,
              tonalElevation = 0.dp,
            ) {
              TeilDestination.entries.forEach { dest ->
                val selected = dest == currentDestination
                NavigationBarItem(
                  selected = selected,
                  onClick = { currentDestination = dest },
                  icon = {
                    NavDestinationGlyph(
                      icon = dest.icon,
                      color = if (selected) colors.onNavIndicator else MaterialTheme.colorScheme.onSurfaceVariant,
                      filled = selected,
                    )
                  },
                  label = {
                    Text(
                      text = stringResource(dest.labelRes),
                      style = MaterialTheme.typography.labelMedium,
                    )
                  },
                  colors = NavigationBarItemDefaults.colors(
                    indicatorColor = colors.navIndicator,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  ),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          AnimatedContent(
            targetState = currentDestination,
            transitionSpec = {
              if (reduceMotion) {
                EnterTransition.None togetherWith ExitTransition.None
              } else {
                val forward = targetState.ordinal >= initialState.ordinal
                val sign = if (forward) 1 else -1
                (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { sign * (it / 8) } +
                  fadeIn(tween(180))) togetherWith
                  (slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { -sign * (it / 8) } +
                    fadeOut(tween(140)))
              }
            },
            label = "tabTransition",
          ) { dest ->
            when (dest) {
              TeilDestination.NOW -> {
                val availableVersion = when (updateState) {
                  is AppUpdateUiState.Available -> updateState.manifest.versionName
                  is AppUpdateUiState.ReadyToInstall -> updateState.manifest.versionName
                  else -> null
                }?.takeIf { it != dismissedUpdateVersion }
                NowScreen(
                  state = state,
                  onCapacityClick = { activeSheet = ActiveSheet.Capacity },
                  onRoundClick = { activeSheet = ActiveSheet.RoundDetail(it.id) },
                  onOpenAllRounds = { currentDestination = TeilDestination.ROUNDS },
                  onAction = ::dispatch,
                  onOpenHowItWorks = { activeSheet = ActiveSheet.HowTeilWorks },
                  availableUpdateVersion = availableVersion,
                  onViewUpdate = { currentDestination = TeilDestination.HOUSEHOLD },
                  onDismissUpdateNotice = { dismissedUpdateVersion = availableVersion },
                )
              }

              TeilDestination.ROUNDS -> RoundsScreen(
                state = state,
                onCapacityClick = { activeSheet = ActiveSheet.Capacity },
                onRoundClick = { activeSheet = ActiveSheet.RoundDetail(it.id) },
                onAddChore = { activeSheet = ActiveSheet.AddChore },
                onOpenAllChores = { activeSheet = ActiveSheet.ChoreList },
                onAction = ::dispatch,
              )

              TeilDestination.LEDGER -> LedgerScreen(
                state = state,
                onCapacityClick = { activeSheet = ActiveSheet.Capacity },
                onOwnContributionClick = { activeSheet = ActiveSheet.OwnContribution(it.id) },
                onOpenHowItWorks = { activeSheet = ActiveSheet.HowTeilWorks },
              )

              TeilDestination.HOUSEHOLD -> HouseholdScreen(
                state = state,
                onCapacityClick = { activeSheet = ActiveSheet.Capacity },
                onOpenCheckIn = { activeSheet = ActiveSheet.CheckIn },
                onAction = ::dispatch,
                syncStatus = syncStatus,
                linkedEmail = linkedEmail,
                isLocalDemo = isLocalDemo,
                onInvitePartner = { activeSheet = ActiveSheet.InvitePartner },
                onEditHardLimits = { activeSheet = ActiveSheet.HardLimits },
                onLinkEmail = { activeSheet = ActiveSheet.LinkEmail },
                onExitPreview = onExitPreview,
                onLeaveHousehold = onLeaveHousehold,
                onLeaveError = { msg -> showSnackbar(msg, undoable = false) },
                onOpenHowItWorks = { activeSheet = ActiveSheet.HowTeilWorks },
                installedVersionLabel = installedVersionLabel,
                updateState = updateState,
                onCheckUpdates = onCheckUpdates,
                onDownloadUpdate = onDownloadUpdate,
                onInstallUpdate = onInstallUpdate,
                onExportJson = {
                  val jsonText = onExportJson()
                  if (jsonText.isNotBlank()) {
                    val share = Intent(Intent.ACTION_SEND).apply {
                      type = "application/json"
                      putExtra(Intent.EXTRA_SUBJECT, "${state.householdName} — Teil export")
                      putExtra(Intent.EXTRA_TEXT, jsonText)
                    }
                    context.startActivity(Intent.createChooser(share, context.getString(R.string.household_export_json)))
                  }
                },
              )
            }
          }
        }
      }
    }
  }

  TeilSheetHost(
    activeSheet = activeSheet,
    state = state,
    onDismiss = { activeSheet = null },
    onOpenSheet = { activeSheet = it },
    onAction = ::dispatch,
    onInviteSent = { choreName ->
      showSnackbar(context.getString(R.string.round_invited_snackbar, partnerName, choreName), undoable = false)
    },
    onRotateInviteCode = {
      dispatch(HouseholdAction.RotateInviteCode(InviteLinkCodec.generateInviteCode()))
    },
    onLinkEmail = onLinkEmail,
    onEmailLinked = {
      showSnackbar(context.getString(R.string.link_email_success), undoable = false)
    },
  )
}

@Preview(name = "Teil App Compact Light", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
fun TeilAppCompactPreview() {
  TeilTheme(darkTheme = false) {
    TeilAppContent(state = SampleHousehold.initial, onAction = {})
  }
}

@Preview(name = "Teil App Compact Dark", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
fun TeilAppCompactDarkPreview() {
  TeilTheme(darkTheme = true) {
    TeilAppContent(state = SampleHousehold.initial, onAction = {})
  }
}

@Preview(name = "Teil App Tablet Rail", showBackground = true, widthDp = 840, heightDp = 915)
@Composable
fun TeilAppTabletPreview() {
  TeilTheme(darkTheme = false) {
    TeilAppContent(state = SampleHousehold.initial, onAction = {})
  }
}
