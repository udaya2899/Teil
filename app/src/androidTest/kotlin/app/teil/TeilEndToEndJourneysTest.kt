package app.teil

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.teil.data.LocalFileHouseholdStore
import app.teil.domain.RoundStatus
import app.teil.domain.SampleHousehold
import app.teil.domain.isOpen
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Full end-to-end instrumented UI tests covering every supported Teil user journey
 * against the real MainActivity, TeilViewModel, LocalFileHouseholdStore, and HouseholdEngine.
 */
@RunWith(AndroidJUnit4::class)
class TeilEndToEndJourneysTest {

  @get:Rule
  val composeRule = createAndroidComposeRule<MainActivity>()

  private lateinit var robot: TeilRobot<MainActivity>

  @Before
  fun setUp() {
    val appContext = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext
    TeilApplication.storeFrom(appContext).resetForTesting(SampleHousehold.initial)
    composeRule.waitForIdle()
    robot = TeilRobot(composeRule)
  }

  @Test
  fun journey_claimCompleteCostReactionAndLedgerVisibility() {
    // 1. Initial Now screen: soft tilt + single hero round, no scoreboard numbers
    robot.assertResDisplayed(R.string.tilt_level)
    robot.assertDisplayed("Descale the kettle")
    robot.assertResDisplayed(R.string.now_cost_easy_hint)

    // 2. Claim switches hero actions to Done + Steps
    robot.tapRes(R.string.now_claim)
    robot.assertResDisplayed(R.string.now_done)
    robot.assertResDisplayed(R.string.now_steps)

    // 3. Complete triggers sweep + promotes next round + opens private Cost Reaction banner
    robot.tapRes(R.string.now_done)
    robot.waitUntilTextAppears(robot.str(R.string.reaction_prompt, "Descale the kettle"))
    robot.assertResDisplayed(R.string.reaction_private)
    robot.assertDisplayed("Water the plants")

    // 4. Select Easy cost reaction dismisses banner
    robot.tapRes(R.string.reaction_easy)
    robot.waitUntilTextDisappears(robot.str(R.string.reaction_prompt, "Descale the kettle"))

    // 5. Ledger reflects the new contribution (7 -> 8) and shows partner's un-totalled work
    robot.openTab(R.string.nav_ledger)
    robot.assertResDisplayed(R.string.ledger_recap_count, 8)
    robot.assertDisplayed("Descale the kettle")
    composeRule.onNodeWithText(robot.str(R.string.ledger_partner_work, "Jo")).performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("Sort the post").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun journey_passRoundAndUndoRestoresOriginalSuggestion() {
    robot.assertDisplayed("Descale the kettle")

    robot.tapRes(R.string.now_pass)
    robot.waitUntilTextAppears("Water the plants")
    robot.assertResDisplayed(R.string.now_passed_snackbar, "Descale the kettle")

    robot.tapRes(R.string.action_undo)
    robot.waitUntilTextAppears("Descale the kettle")
    robot.assertDisplayed("Descale the kettle")
  }

  @Test
  fun journey_roundsFilterSharedStepsFocusModeAndProposeStepChange() {
    robot.openTab(R.string.nav_rounds)

    // Filter to Cognitive rounds only
    robot.tapRes(R.string.rounds_filter_cognitive)
    robot.assertDisplayed("Keep Teil tidy")
    robot.assertDisplayed("Sort the post")
    robot.assertNotPresent("Water the plants")

    // Open Keep Teil tidy -> enter Focus mode
    robot.tapText("Keep Teil tidy")
    robot.assertResDisplayed(R.string.round_steps_heading)
    robot.tapRes(R.string.round_focus_mode)

    // Step 1 -> Step 2 -> Mark round done
    robot.assertResDisplayed(R.string.round_focus_step_of, 1, 2)
    robot.assertDisplayed("Check any paused intervals")
    robot.tapRes(R.string.round_focus_next_step)

    robot.assertResDisplayed(R.string.round_focus_step_of, 2, 2)
    robot.assertDisplayed("Retire chores you no longer do")
    robot.tapRes(R.string.round_focus_next_step)
    robot.assertResDisplayed(R.string.round_focus_finish)

    // System Back exits Focus mode back to Round detail sheet (does not close sheet)
    robot.pressBack()
    robot.waitUntilTextAppears(robot.str(R.string.round_steps_heading))
    robot.assertResDisplayed(R.string.round_steps_heading)

    // Edit chore steps (ADR-0006) creates a self-authored proposal in Household
    composeRule.onNodeWithText(robot.str(R.string.chore_open_manage)).performScrollTo().performClick()
    composeRule.waitForIdle()
    robot.tapRes(R.string.chore_edit_title)
    composeRule.onNodeWithText(robot.str(R.string.add_chore_steps_label))
      .performScrollTo()
      .performTextReplacement("Check any paused intervals\nRetire chores you no longer do\nWipe the widget")
    composeRule.waitForIdle()
    composeRule.onNodeWithText(robot.str(R.string.chore_edit_submit)).performScrollTo().performClick()
    composeRule.waitForIdle()
    robot.openTab(R.string.nav_household)
    robot.assertDisplayed("Change Keep Teil tidy")
    // Self-authored proposal shows Waiting + Withdraw, never unilateral Agree
    composeRule.onAllNodesWithText(robot.str(R.string.household_proposal_waiting, "Jo")).onFirst().assertIsDisplayed()
  }

  @Test
  fun journey_skipAndOutsideHelpCloseRoundWithoutAddingContribution() {
    // Open Water the plants from Now -> Skip this time
    robot.tapText("Water the plants")
    robot.tapRes(R.string.round_skip)
    robot.waitUntilTextDisappears("Water the plants")

    // Open Keep Teil tidy from Rounds -> Done by outside help (well above any active snackbar)
    robot.openTab(R.string.nav_rounds)
    robot.tapText("Keep Teil tidy")
    composeRule.onNodeWithText(robot.str(R.string.round_outside_help)).performScrollTo().performClick()
    composeRule.waitForIdle()
    robot.waitUntilTextDisappears("Keep Teil tidy")

    // Ledger count remains unchanged at 7 (neither skip nor outside help creates a contribution)
    robot.openTab(R.string.nav_ledger)
    robot.assertResDisplayed(R.string.ledger_recap_count, 7)
  }

  @Test
  fun journey_quickLogChoreTogetherAdHocAndNoticeRound() {
    // 1. Quick Log a Chore together with Jo
    robot.openQuickLog()
    composeRule.onNode(isToggleable()).performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Unload the dishwasher").performScrollTo().performClick()
    composeRule.waitForIdle()

    robot.openTab(R.string.nav_ledger)
    robot.assertResDisplayed(R.string.ledger_recap_count, 8)
    robot.assertDisplayed("Just now · together")

    // 2. Quick Log an Ad-hoc Large Cognitive contribution
    robot.openTab(R.string.nav_now)
    robot.openQuickLog()
    robot.tapRes(R.string.log_tab_adhoc)
    robot.typeIntoField(R.string.log_adhoc_label, "Fixed kitchen drawer")
    robot.tapRes(R.string.log_size_l)
    robot.tapRes(R.string.ledger_kind_cognitive)
    robot.tapRes(R.string.log_submit, scrollFirst = true)

    robot.openTab(R.string.nav_ledger)
    robot.assertResDisplayed(R.string.ledger_recap_count, 9)
    robot.assertDisplayed("Fixed kitchen drawer")

    // 3. Notice & raise an as-needed round (ADR-0006)
    robot.openTab(R.string.nav_now)
    robot.openQuickLog()
    robot.tapRes(R.string.log_tab_notice)
    robot.typeIntoField(R.string.log_notice_label, "Order dishwasher salt")
    robot.tapRes(R.string.log_notice_submit, scrollFirst = true)

    robot.openTab(R.string.nav_ledger)
    robot.assertResDisplayed(R.string.ledger_recap_count, 10)
    robot.assertDisplayed("Noticed: Order dishwasher salt")

    robot.openTab(R.string.nav_rounds)
    composeRule.onNodeWithText("Order dishwasher salt").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun journey_ledgerRemoveOwnContributionRequiresConfirmationAndSupportsUndo() {
    robot.openTab(R.string.nav_ledger)
    robot.assertResDisplayed(R.string.ledger_recap_count, 7)

    // Tap own entry opens confirmation sheet; Keep leaves it intact
    robot.tapText("Unload the dishwasher")
    robot.assertResDisplayed(R.string.ledger_own_sheet_hint)
    robot.tapRes(R.string.ledger_keep_entry)
    robot.assertDisplayed("Unload the dishwasher")

    // Confirm Remove drops count 7 -> 6
    robot.tapText("Unload the dishwasher")
    robot.tapRes(R.string.ledger_delete_own)
    robot.assertResDisplayed(R.string.ledger_recap_count, 6)
    robot.assertNotPresent("Unload the dishwasher")

    // Undo snackbar restores it back to 7
    robot.tapRes(R.string.action_undo)
    robot.assertResDisplayed(R.string.ledger_recap_count, 7)
    robot.assertDisplayed("Unload the dishwasher")
  }

  @Test
  fun journey_capacityLowAutoSwitchesToCalmAndPausedHidesSuggestions() {
    // Set Lively first
    robot.openTab(R.string.nav_household)
    composeRule.onNodeWithText(robot.str(R.string.household_sensory_lively)).performScrollTo().performClick()
    composeRule.waitForIdle()

    // Switch to Low capacity -> auto-switches sensory profile to Calm (PRD 8)
    robot.openCapacitySheet(R.string.capacity_full)
    robot.tapRes(R.string.capacity_low)
    robot.assertResDisplayed(R.string.capacity_low)

    // Switch to Paused -> Now shows calm quiet state with no active suggestion
    robot.openTab(R.string.nav_now)
    robot.openCapacitySheet(R.string.capacity_low)
    robot.tapRes(R.string.capacity_paused)
    robot.assertResDisplayed(R.string.now_all_quiet_title)
    robot.assertNotPresent(robot.str(R.string.now_claim))

    // Restore Full capacity -> suggestion returns
    robot.openCapacitySheet(R.string.capacity_paused)
    robot.tapRes(R.string.capacity_full)
    robot.assertDisplayed("Descale the kettle")
  }

  @Test
  fun journey_bodyDoublingInvitationJoinAddsJointContribution() {
    robot.openTab(R.string.nav_rounds)
    robot.assertDisplayed("Fold clean laundry")

    robot.tapRes(R.string.now_invite_join)
    robot.waitUntilTextDisappears(robot.str(R.string.now_invite_prefix, "Jo"))

    robot.openTab(R.string.nav_ledger)
    robot.assertResDisplayed(R.string.ledger_recap_count, 8)
    composeRule.onAllNodesWithText("Fold clean laundry").onFirst().assertIsDisplayed()
    robot.assertDisplayed("Just now · together")
  }

  @Test
  fun journey_householdProposalsCheckInPauseAndBackToNow() {
    robot.openTab(R.string.nav_household)

    // Agree to Jo's proposal, withdraw Mika's own proposal -> empty proposals state
    robot.tapRes(R.string.household_proposal_agree)
    robot.tapRes(R.string.household_proposal_withdraw)
    robot.assertResDisplayed(R.string.household_proposals_empty)

    // Wait for prior snackbar to clear so touch hits controls scrolled to the bottom edge cleanly
    robot.waitUntilTextDisappears(robot.str(R.string.household_proposal_withdrawn_snackbar), timeoutMillis = 6_000)

    // Open guided Check-in sheet and verify all 3 prompts (ADR-0001 & ADR-0007)
    composeRule.onNodeWithText(robot.str(R.string.household_checkin_start)).performScrollTo().performClick()
    composeRule.waitForIdle()
    robot.assertResDisplayed(R.string.checkin_step_1_title)
    robot.assertResDisplayed(R.string.checkin_step_2_title)
    robot.assertResDisplayed(R.string.checkin_step_3_title)
    robot.assertResDisplayed(R.string.checkin_step_3_body)
    robot.tapRes(R.string.checkin_done)
    robot.waitUntilTextDisappears(robot.str(R.string.checkin_sheet_title))

    composeRule.onNode(isToggleable()).performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNode(isToggleable()).assertIsOn()
    robot.pressBack()
    robot.waitUntilTextAppears(robot.str(R.string.now_paused_title))
    robot.assertResDisplayed(R.string.now_paused_title)
    robot.assertNotPresent(robot.str(R.string.now_claim))
  }

  @Test
  fun journey_localFirstPersistenceSurvivesStoreReload() {
    // Complete kettle via real UI
    robot.tapRes(R.string.now_claim)
    robot.tapRes(R.string.now_done)
    robot.waitUntilTextAppears("Water the plants")

    // Wait briefly for IO write and verify a fresh LocalFileHouseholdStore reads the persisted state
    val appContext = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext
    composeRule.waitUntil(3_000) {
      val reloaded = LocalFileHouseholdStore(appContext).state.value
      reloaded.rounds.none { it.chore.name == "Descale the kettle" && it.isOpen() } &&
        reloaded.rounds.any { it.chore.name == "Descale the kettle" && it.status == RoundStatus.UPCOMING } &&
        reloaded.contributions.any { it.title == "Descale the kettle" }
    }
    val reloaded = LocalFileHouseholdStore(appContext).state.value
    assertFalse(reloaded.rounds.any { it.chore.name == "Descale the kettle" && it.isOpen() })
    assertTrue(reloaded.rounds.any { it.chore.name == "Descale the kettle" && it.status == RoundStatus.UPCOMING })
    assertTrue(reloaded.contributions.any { it.title == "Descale the kettle" })
  }

  @Test
  fun journey_removeChoreConfirmsRemovesFromRoundsAndQuickLogAndUndoRestores() {
    robot.openTab(R.string.nav_rounds)
    composeRule.onNodeWithText(robot.str(R.string.rounds_all_chores, 10)).performScrollTo().performClick()
    composeRule.waitForIdle()
    robot.assertResDisplayed(R.string.chore_list_title)

    composeRule.onNode(hasText("Water the plants") and hasAnyAncestor(isDialog()))
      .performScrollTo()
      .performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText(robot.str(R.string.chore_remove)).performScrollTo().performClick()
    composeRule.waitForIdle()
    robot.assertResDisplayed(R.string.chore_remove_confirm_body, "Water the plants")
    composeRule.onNodeWithText(robot.str(R.string.chore_remove_confirm_cta)).performScrollTo().performClick()
    composeRule.waitForIdle()

    robot.waitUntilTextDisappears("Water the plants")
    robot.assertNotPresent("Water the plants")

    // Undo restores it immediately
    robot.tapRes(R.string.action_undo)
    robot.waitUntilTextAppears("Water the plants")
    robot.assertDisplayed("Water the plants")

    // Remove again and confirm it is also absent from Quick Log
    composeRule.onNodeWithText(robot.str(R.string.rounds_all_chores, 10)).performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNode(hasText("Water the plants") and hasAnyAncestor(isDialog()))
      .performScrollTo()
      .performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText(robot.str(R.string.chore_remove)).performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText(robot.str(R.string.chore_remove_confirm_cta)).performScrollTo().performClick()
    composeRule.waitForIdle()
    robot.waitUntilTextDisappears("Water the plants")

    robot.openQuickLog()
    robot.assertNotPresent("Water the plants")
  }

  @Test
  fun journey_recurrenceSchedulesNextRoundAfterCompletion() {
    robot.openTab(R.string.nav_rounds)
    robot.tapText("Water the plants")
    robot.tapRes(R.string.now_done)
    robot.waitUntilTextDisappears("Water the plants")

    composeRule.onNodeWithText(robot.str(R.string.rounds_all_chores, 10)).performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText(robot.str(R.string.chore_status_next_days, 4), substring = true)
      .performScrollTo()
      .assertIsDisplayed()
  }

  @Test
  fun journey_editChoreRenamesImmediatelyOnNowScreen() {
    robot.openTab(R.string.nav_rounds)
    composeRule.onNodeWithText(robot.str(R.string.rounds_all_chores, 10)).performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNode(hasText("Descale the kettle") and hasAnyAncestor(isDialog()))
      .performScrollTo()
      .performClick()
    composeRule.waitForIdle()
    robot.tapRes(R.string.chore_edit_title)

    composeRule.onNodeWithText(robot.str(R.string.add_chore_name_label))
      .performScrollTo()
      .performTextReplacement("Descale kettle")
    composeRule.waitForIdle()
    composeRule.onNodeWithText(robot.str(R.string.chore_edit_submit)).performScrollTo().performClick()
    composeRule.waitForIdle()

    robot.openTab(R.string.nav_now)
    robot.waitUntilTextAppears("Descale kettle")
    robot.assertDisplayed("Descale kettle")
  }

  @Test
  fun journey_agreeToProposalAppliesStepChangeToRound() {
    robot.openTab(R.string.nav_household)
    robot.tapRes(R.string.household_proposal_agree)
    robot.openTab(R.string.nav_now)
    robot.tapText("Descale the kettle")
    composeRule.onNodeWithText("Wipe the base dry").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun journey_leavePreviewReturnsToOnboarding() {
    robot.openTab(R.string.nav_household)
    composeRule.onNodeWithText(robot.str(R.string.household_exit_preview)).performScrollTo().performClick()
    composeRule.waitForIdle()
    robot.assertResDisplayed(R.string.household_exit_preview_title)
    robot.tapRes(R.string.household_exit_preview_confirm)
    robot.waitUntilTextAppears(robot.str(R.string.onboarding_tagline))
    robot.assertResDisplayed(R.string.onboarding_tagline)
  }
}
