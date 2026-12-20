package app.teil

import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.rules.ActivityScenarioRule

/**
 * Semantic-first UI test robot wrapping resource lookups and common Teil journeys
 * so E2E tests stay readable, resilient, and free of brittle hardcoded strings.
 */
class TeilRobot<A : ComponentActivity>(
  private val rule: AndroidComposeTestRule<ActivityScenarioRule<A>, A>,
) {
  fun str(@StringRes id: Int, vararg args: Any): String =
    if (args.isEmpty()) rule.activity.getString(id) else rule.activity.getString(id, *args)

  fun text(value: String, substring: Boolean = false): SemanticsNodeInteraction =
    rule.onNodeWithText(value, substring = substring)

  fun textRes(@StringRes id: Int, vararg args: Any): SemanticsNodeInteraction =
    rule.onNodeWithText(str(id, *args))

  fun tapText(value: String, scrollFirst: Boolean = false) {
    val node = rule.onAllNodesWithText(value).onFirst()
    if (scrollFirst) node.performScrollTo()
    node.performClick()
    rule.waitForIdle()
  }

  fun tapRes(@StringRes id: Int, vararg args: Any, scrollFirst: Boolean = false) {
    tapText(str(id, *args), scrollFirst = scrollFirst)
  }

  fun tapClickableText(value: String, scrollFirst: Boolean = false) {
    val node = rule.onNode(hasText(value) and hasClickAction())
    if (scrollFirst) node.performScrollTo()
    node.performClick()
    rule.waitForIdle()
  }

  fun openTab(@StringRes navLabelRes: Int) {
    tapRes(navLabelRes)
  }

  fun openQuickLog() {
    rule.onNodeWithContentDescription(str(R.string.log_sheet_title)).performClick()
    rule.waitForIdle()
    textRes(R.string.log_sheet_title).assertIsDisplayed()
  }

  fun openCapacitySheet(@StringRes currentCapacityLabel: Int) {
    tapRes(currentCapacityLabel, scrollFirst = true)
    textRes(R.string.capacity_sheet_title).assertIsDisplayed()
  }

  fun typeIntoField(@StringRes labelRes: Int, input: String) {
    rule.onNodeWithText(str(labelRes)).performTextInput(input)
    rule.waitForIdle()
  }

  fun pressBack() {
    Espresso.pressBack()
    rule.waitForIdle()
  }

  fun waitUntilTextAppears(value: String, timeoutMillis: Long = 3_000) {
    rule.waitUntil(timeoutMillis) {
      rule.onAllNodesWithText(value).fetchSemanticsNodes().isNotEmpty()
    }
  }

  fun waitUntilTextDisappears(value: String, timeoutMillis: Long = 3_000) {
    rule.waitUntil(timeoutMillis) {
      rule.onAllNodesWithText(value).fetchSemanticsNodes().isEmpty()
    }
  }

  fun assertDisplayed(value: String, substring: Boolean = false) {
    text(value, substring = substring).assertIsDisplayed()
  }

  fun assertResDisplayed(@StringRes id: Int, vararg args: Any) {
    textRes(id, *args).assertIsDisplayed()
  }

  fun assertNotPresent(value: String) {
    rule.onNodeWithText(value).assertDoesNotExist()
  }
}
