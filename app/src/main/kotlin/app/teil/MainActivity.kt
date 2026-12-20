package app.teil

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import app.teil.domain.HouseholdAction
import app.teil.ui.TeilApp
import app.teil.ui.TeilDestination
import app.teil.ui.theme.TeilTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    val initialTab = when (intent?.getStringExtra("teil_tab")?.lowercase()) {
      "rounds" -> TeilDestination.ROUNDS
      "ledger" -> TeilDestination.LEDGER
      "household" -> TeilDestination.HOUSEHOLD
      else -> TeilDestination.NOW
    }
    val sheet = intent?.getStringExtra("teil_sheet")?.lowercase()

    setContent {
      val darkTheme = isSystemInDarkTheme()
      DisposableEffect(darkTheme) {
        enableEdgeToEdge(
          statusBarStyle = if (darkTheme) {
            SystemBarStyle.dark(Color.TRANSPARENT)
          } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
          },
          navigationBarStyle = if (darkTheme) {
            SystemBarStyle.dark(Color.TRANSPARENT)
          } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
          },
        )
        onDispose {}
      }

      TeilTheme(darkTheme = darkTheme) {
        TeilApp(
          initialTab = initialTab,
          openQuickLogOnLaunch = sheet == "log",
          openCapacityOnLaunch = sheet == "capacity",
          openFirstRoundOnLaunch = sheet == "round",
        )
      }
    }
  }

  override fun onResume() {
    super.onResume()
    TeilApplication.storeFrom(this).dispatch(HouseholdAction.RefreshDueRounds)
    TeilApplication.updateManagerFrom(this).refreshInstallPermission()
  }
}
