package app.teil

import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.then
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.teil.data.InMemoryHouseholdStore
import app.teil.domain.AppUpdateManifest
import app.teil.domain.CapacityLevel
import app.teil.domain.SampleHousehold
import app.teil.ui.TeilAppContent
import app.teil.ui.sheets.ActiveSheet
import app.teil.ui.theme.TeilTheme
import app.teil.update.AppUpdateUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Adaptive layout (tablet NavigationRail + 1.3x font scale) and ADR-0007 sustained-capacity
 * share-review workflow tests using DeviceConfigurationOverride and InMemoryHouseholdStore.
 */
@RunWith(AndroidJUnit4::class)
class TeilAdaptiveAndStateTest {

  @get:Rule
  val composeRule = createAndroidComposeRule<ComponentActivity>()

  @Test
  fun tabletWidthRendersNavigationRailAndSwitchesTabs() {
    val store = InMemoryHouseholdStore(SampleHousehold.initial)
    composeRule.setContent {
      DeviceConfigurationOverride(
        DeviceConfigurationOverride.ForcedSize(DpSize(840.dp, 915.dp)) then
          DeviceConfigurationOverride.FontScale(1.3f),
      ) {
        TeilTheme {
          val state by store.state.collectAsState()
          TeilAppContent(state = state, onAction = store::dispatch)
        }
      }
    }

    val robot = TeilRobot(composeRule)
    robot.assertDisplayed("Descale the kettle")
    robot.openTab(R.string.nav_ledger)
    robot.assertResDisplayed(R.string.ledger_recap_count, 7)
    robot.openTab(R.string.nav_household)
    robot.assertResDisplayed(R.string.household_members_heading)
  }

  @Test
  fun sustainedLowCapacityPromptsShareReviewAndOpensCheckIn() {
    val sustainedLowState = SampleHousehold.initial.copy(
      members = SampleHousehold.initial.members.map { m ->
        if (m.id == SampleHousehold.MIKA_ID) {
          m.copy(capacity = CapacityLevel.LOW, daysInCurrentCapacity = 12)
        } else m
      },
    )
    val store = InMemoryHouseholdStore(sustainedLowState)
    composeRule.setContent {
      TeilTheme {
        val state by store.state.collectAsState()
        TeilAppContent(
          state = state,
          initialSheet = ActiveSheet.Capacity,
          onAction = store::dispatch,
        )
      }
    }

    val robot = TeilRobot(composeRule)
    robot.assertResDisplayed(R.string.capacity_sustained_title)
    robot.assertResDisplayed(R.string.capacity_sustained_body)

    // Tapping Open check-in transitions directly from Capacity sheet to Check-in sheet
    robot.tapRes(R.string.capacity_review_shares)
    robot.assertResDisplayed(R.string.checkin_sheet_title)
    robot.assertResDisplayed(R.string.checkin_step_3_body)
  }

  @Test
  fun freshLowCapacityDoesNotPrematurelyShowShareReview() {
    val freshLowState = SampleHousehold.initial.copy(
      members = SampleHousehold.initial.members.map { m ->
        if (m.id == SampleHousehold.MIKA_ID) {
          m.copy(capacity = CapacityLevel.LOW, daysInCurrentCapacity = 2)
        } else m
      },
    )
    val store = InMemoryHouseholdStore(freshLowState)
    composeRule.setContent {
      TeilTheme {
        val state by store.state.collectAsState()
        TeilAppContent(
          state = state,
          initialSheet = ActiveSheet.Capacity,
          onAction = store::dispatch,
        )
      }
    }

    val robot = TeilRobot(composeRule)
    robot.assertResDisplayed(R.string.capacity_sheet_title)
    composeRule.onNodeWithText(robot.str(R.string.capacity_sustained_title)).assertDoesNotExist()
  }

  @Test
  fun howTeilWorksOpensFromTiltBarAndHouseholdAndDismisses() {
    val store = InMemoryHouseholdStore(SampleHousehold.initial)
    composeRule.setContent {
      TeilTheme {
        val state by store.state.collectAsState()
        TeilAppContent(state = state, onAction = store::dispatch)
      }
    }

    val robot = TeilRobot(composeRule)
    val howTitle = robot.str(R.string.how_it_works_title)
    // Open via tapping the balance bar on Now
    robot.tapRes(R.string.tilt_level)
    composeRule.onNode(hasText(howTitle) and hasAnyAncestor(isDialog())).assertIsDisplayed()
    robot.assertResDisplayed(R.string.how_it_works_1_title)
    composeRule.onNodeWithText(robot.str(R.string.how_it_works_5_title)).performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText(robot.str(R.string.how_it_works_done)).performScrollTo().performClick()
    composeRule.waitUntil(3_000) {
      composeRule.onAllNodes(hasText(howTitle) and hasAnyAncestor(isDialog())).fetchSemanticsNodes().isEmpty()
    }

    // Open via Household button
    robot.openTab(R.string.nav_household)
    composeRule.onNodeWithText(robot.str(R.string.household_how_it_works)).performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNode(hasText(howTitle) and hasAnyAncestor(isDialog())).assertIsDisplayed()
    robot.assertResDisplayed(R.string.how_it_works_3_title)
    composeRule.onNodeWithText(robot.str(R.string.how_it_works_done)).performScrollTo().performClick()
    composeRule.waitUntil(3_000) {
      composeRule.onAllNodes(hasText(howTitle) and hasAnyAncestor(isDialog())).fetchSemanticsNodes().isEmpty()
    }
  }

  @Test
  fun availableAndReadyUpdateStatesShowNowNoticeAndHouseholdActions() {
    val manifest = AppUpdateManifest(
      versionCode = 42,
      versionName = "1.0-abc1234",
      apkUrl = "https://github.com/udaya2899/Teil/releases/download/latest/teil-v42.apk",
      sha256 = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
      sizeBytes = 8_808_038L,
      notes = "Clearer copy and in-app updates.",
    )
    val store = InMemoryHouseholdStore(SampleHousehold.initial)
    composeRule.setContent {
      TeilTheme {
        val state by store.state.collectAsState()
        var updateState by remember { mutableStateOf<AppUpdateUiState>(AppUpdateUiState.Available(manifest)) }
        TeilAppContent(
          state = state,
          onAction = store::dispatch,
          installedVersionLabel = "Installed: 1.0 (build 1)",
          updateState = updateState,
          onCheckUpdates = {},
          onDownloadUpdate = {
            updateState = AppUpdateUiState.ReadyToInstall(
              manifest = it,
              apkFilePath = "/tmp/teil-v42.apk",
              needsInstallPermission = false,
            )
          },
          onInstallUpdate = {},
        )
      }
    }

    val robot = TeilRobot(composeRule)
    // Quiet notice appears on Now and navigates to Household
    composeRule.onNodeWithText(robot.str(R.string.update_now_banner_title, manifest.versionName))
      .performScrollTo()
      .assertIsDisplayed()
    composeRule.onNodeWithText(robot.str(R.string.update_now_banner_view))
      .performScrollTo()
      .performClick()
    composeRule.waitForIdle()

    // Household shows available update & Download CTA -> transitions to Install CTA
    composeRule.onNodeWithText(robot.str(R.string.update_available_title, manifest.versionName))
      .performScrollTo()
      .assertIsDisplayed()
    composeRule.onNodeWithText(robot.str(R.string.update_download_cta))
      .performScrollTo()
      .performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithText(robot.str(R.string.update_ready_title, manifest.versionName))
      .performScrollTo()
      .assertIsDisplayed()
    composeRule.onNodeWithText(robot.str(R.string.update_install_cta))
      .performScrollTo()
      .assertIsDisplayed()
  }
}
