package app.teil.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import app.teil.MainActivity
import app.teil.R
import app.teil.TeilApplication
import app.teil.domain.Chore
import app.teil.domain.ChoreKind
import app.teil.domain.HouseholdAction
import app.teil.ui.components.drawableRes
import app.teil.ui.theme.MunichDeepNavy
import app.teil.ui.theme.MunichMeadowTile
import app.teil.ui.theme.MunichOrange
import app.teil.ui.theme.MunichSkyTile
import app.teil.ui.theme.MunichWhite
import app.teil.ui.theme.NightMeadowTile
import app.teil.ui.theme.NightNavyGround
import app.teil.ui.theme.NightOrange
import app.teil.ui.theme.NightSkyTile

private val ChoreIdParam = ActionParameters.Key<String>("chore_id")

/**
 * Material You Quick Log widget backed directly by the shared local-first HouseholdStore.
 * One tap logs directly to the household Ledger and updates Tilt across app and widgets.
 */
class QuickLogWidget : GlanceAppWidget() {
  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val state = TeilApplication.storeFrom(context).state.value
    val quickChores = state.chores
      .filter { it.id !in state.currentMember.hardLimitChoreIds }
      .take(3)
    val recentTitle = state.contributions.firstOrNull { it.daysAgo == 0 && state.currentMemberId in it.contributorIds }?.title
    provideContent {
      GlanceTheme {
        QuickLogWidgetContent(context = context, chores = quickChores, recentTitle = recentTitle)
      }
    }
  }
}

@Composable
private fun QuickLogWidgetContent(
  context: Context,
  chores: List<Chore>,
  recentTitle: String?,
) {
  val openLogIntent = Intent(context, MainActivity::class.java).apply {
    putExtra("teil_sheet", "log")
  }

  Column(
    modifier = GlanceModifier
      .fillMaxSize()
      .background(GlanceTheme.colors.widgetBackground)
      .cornerRadius(24.dp)
      .padding(14.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = GlanceModifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = recentTitle?.let { context.getString(R.string.widget_quick_log_logged, it) }
          ?: context.getString(R.string.widget_quick_log_title),
        style = TextStyle(
          color = GlanceTheme.colors.onSurface,
          fontSize = 15.sp,
          fontWeight = FontWeight.Bold,
        ),
        modifier = GlanceModifier.defaultWeight(),
        maxLines = 1,
      )
      Spacer(GlanceModifier.width(8.dp))
      Box(
        modifier = GlanceModifier
          .height(48.dp)
          .cornerRadius(24.dp)
          .background(ColorProvider(day = MunichOrange, night = NightOrange))
          .padding(horizontal = 16.dp)
          .clickable(actionStartActivity(openLogIntent)),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = context.getString(R.string.widget_quick_log_other),
          style = TextStyle(
            color = ColorProvider(day = MunichDeepNavy, night = NightNavyGround),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
          ),
        )
      }
    }

    Spacer(GlanceModifier.height(10.dp))

    Row(modifier = GlanceModifier.fillMaxWidth()) {
      chores.forEachIndexed { idx, chore ->
        if (idx > 0) Spacer(GlanceModifier.width(8.dp))
        QuickLogTile(
          chore = chore,
          modifier = GlanceModifier.defaultWeight(),
        )
      }
    }
  }
}

@Composable
private fun QuickLogTile(
  chore: Chore,
  modifier: GlanceModifier = GlanceModifier,
) {
  val tileBg = if (chore.kind == ChoreKind.PHYSICAL) {
    ColorProvider(day = MunichMeadowTile, night = NightMeadowTile)
  } else {
    ColorProvider(day = MunichSkyTile, night = NightSkyTile)
  }
  val tileFg = ColorProvider(day = MunichWhite, night = NightNavyGround)

  Column(
    modifier = modifier
      .cornerRadius(12.dp)
      .background(GlanceTheme.colors.secondaryContainer)
      .padding(vertical = 10.dp, horizontal = 6.dp)
      .clickable(
        actionRunCallback<QuickLogTileAction>(
          parameters = actionParametersOf(ChoreIdParam to chore.id),
        ),
      ),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = GlanceModifier
        .size(36.dp)
        .cornerRadius(4.dp)
        .background(tileBg),
      contentAlignment = Alignment.Center,
    ) {
      Image(
        provider = ImageProvider(chore.pictogram.drawableRes()),
        contentDescription = chore.name,
        colorFilter = ColorFilter.tint(tileFg),
        modifier = GlanceModifier.size(26.dp),
      )
    }
    Spacer(GlanceModifier.height(6.dp))
    Text(
      text = chore.name.substringBefore(' '),
      style = TextStyle(
        color = GlanceTheme.colors.onSecondaryContainer,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
      ),
      maxLines = 1,
    )
  }
}

class QuickLogTileAction : ActionCallback {
  override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
    val choreId = parameters[ChoreIdParam] ?: return
    TeilApplication.storeFrom(context).dispatch(HouseholdAction.LogChore(choreId))
  }
}

class QuickLogWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = QuickLogWidget()
}
