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
import androidx.glance.appwidget.components.FilledButton
import androidx.glance.appwidget.components.OutlineButton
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
import app.teil.domain.ChoreKind
import app.teil.domain.HouseholdAction
import app.teil.domain.Round
import app.teil.ui.components.drawableRes
import app.teil.ui.theme.MunichMeadowTile
import app.teil.ui.theme.MunichSkyTile
import app.teil.ui.theme.MunichWhite
import app.teil.ui.theme.NightMeadowTile
import app.teil.ui.theme.NightNavyGround
import app.teil.ui.theme.NightSkyTile

private val RoundIdParam = ActionParameters.Key<String>("round_id")

/**
 * Material You Next Up widget backed directly by the shared local-first HouseholdStore
 * and single-source Munich '72 vector pictograms.
 */
class NextUpWidget : GlanceAppWidget() {
  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val store = TeilApplication.storeFrom(context)
    store.dispatch(HouseholdAction.RefreshDueRounds)
    val state = store.state.value
    val nextRound = state.nextUpRound
    provideContent {
      GlanceTheme {
        NextUpWidgetContent(context = context, round = nextRound)
      }
    }
  }
}

@Composable
private fun NextUpWidgetContent(context: Context, round: Round?) {
  val openIntent = Intent(context, MainActivity::class.java)

  Column(
    modifier = GlanceModifier
      .fillMaxSize()
      .background(GlanceTheme.colors.widgetBackground)
      .cornerRadius(24.dp)
      .padding(16.dp)
      .clickable(actionStartActivity(openIntent)),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (round == null) {
      Text(
        text = context.getString(R.string.now_all_quiet_title),
        style = TextStyle(
          color = GlanceTheme.colors.onSurface,
          fontSize = 18.sp,
          fontWeight = FontWeight.Bold,
        ),
      )
      Spacer(GlanceModifier.height(4.dp))
      Text(
        text = context.getString(R.string.now_all_quiet_body),
        style = TextStyle(
          color = GlanceTheme.colors.onSurfaceVariant,
          fontSize = 13.sp,
        ),
      )
      return@Column
    }

    val tileBg = if (round.chore.kind == ChoreKind.PHYSICAL) {
      ColorProvider(day = MunichMeadowTile, night = NightMeadowTile)
    } else {
      ColorProvider(day = MunichSkyTile, night = NightSkyTile)
    }
    val tileFg = ColorProvider(day = MunichWhite, night = NightNavyGround)

    Row(
      modifier = GlanceModifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = GlanceModifier
          .size(52.dp)
          .cornerRadius(4.dp)
          .background(tileBg),
        contentAlignment = Alignment.Center,
      ) {
        Image(
          provider = ImageProvider(round.chore.pictogram.drawableRes()),
          contentDescription = round.chore.name,
          colorFilter = ColorFilter.tint(tileFg),
          modifier = GlanceModifier.size(36.dp),
        )
      }
      Spacer(GlanceModifier.width(14.dp))
      Column(modifier = GlanceModifier.defaultWeight()) {
        Text(
          text = round.chore.name,
          style = TextStyle(
            color = GlanceTheme.colors.onSurface,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
          ),
          maxLines = 1,
        )
        Spacer(GlanceModifier.height(2.dp))
        Text(
          text = context.getString(R.string.now_ready_meta, round.chore.estimatedMinutes, round.readySinceLabel),
          style = TextStyle(
            color = GlanceTheme.colors.onSurfaceVariant,
            fontSize = 13.sp,
          ),
          maxLines = 1,
        )
      }
    }

    Spacer(GlanceModifier.height(14.dp))

    Row(modifier = GlanceModifier.fillMaxWidth()) {
      FilledButton(
        text = context.getString(R.string.now_done),
        onClick = actionRunCallback<CompleteNextUpWidgetAction>(
          parameters = actionParametersOf(RoundIdParam to round.id),
        ),
        modifier = GlanceModifier.defaultWeight(),
      )
      Spacer(GlanceModifier.width(10.dp))
      OutlineButton(
        text = context.getString(R.string.now_pass),
        contentColor = GlanceTheme.colors.onSurface,
        onClick = actionRunCallback<PassNextUpWidgetAction>(
          parameters = actionParametersOf(RoundIdParam to round.id),
        ),
        modifier = GlanceModifier.defaultWeight(),
      )
    }
  }
}

class CompleteNextUpWidgetAction : ActionCallback {
  override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
    val roundId = parameters[RoundIdParam] ?: return
    TeilApplication.storeFrom(context).dispatch(HouseholdAction.CompleteRound(roundId))
  }
}

class PassNextUpWidgetAction : ActionCallback {
  override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
    val roundId = parameters[RoundIdParam] ?: return
    TeilApplication.storeFrom(context).dispatch(HouseholdAction.PassRound(roundId))
  }
}

class NextUpWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = NextUpWidget()
}
