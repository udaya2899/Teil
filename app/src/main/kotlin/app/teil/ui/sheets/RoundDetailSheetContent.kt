package app.teil.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.teil.R
import app.teil.domain.ChoreKind
import app.teil.domain.HouseholdAction
import app.teil.domain.Round
import app.teil.domain.RoundStatus
import app.teil.domain.SampleHousehold
import app.teil.ui.components.PictogramTile
import app.teil.ui.components.SharedMembersGlyph
import app.teil.ui.components.WeightDots
import app.teil.ui.theme.TeilTheme

@Composable
fun RoundDetailSheetContent(
  round: Round,
  currentMemberId: String,
  partnerName: String,
  onAction: (HouseholdAction) -> Unit,
  onStartFocus: () -> Unit,
  onInviteTogether: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = TeilTheme.colors
  val haptic = LocalHapticFeedback.current
  val isClaimedByMe = round.status == RoundStatus.CLAIMED && round.claimedByMemberId == currentMemberId

  Column(
    modifier = modifier
      .fillMaxWidth()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp)
      .navigationBarsPadding()
      .padding(bottom = 24.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      PictogramTile(kind = round.chore.kind, pictogram = round.chore.pictogram, size = 64.dp)
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = round.chore.name,
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(4.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          WeightDots(weight = round.chore.weight)
          Text(
            text = stringResource(R.string.now_ready_meta, round.chore.estimatedMinutes, round.readySinceLabel),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    Spacer(Modifier.height(20.dp))

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Button(
        onClick = {
          onAction(
            if (isClaimedByMe) HouseholdAction.CompleteRound(round.id)
            else HouseholdAction.ClaimRound(round.id),
          )
          onDismiss()
        },
        modifier = Modifier.weight(1f).heightIn(min = 52.dp),
        shape = RoundedCornerShape(26.dp),
      ) {
        Text(if (isClaimedByMe) stringResource(R.string.now_done) else stringResource(R.string.now_claim))
      }
      if (!isClaimedByMe) {
        OutlinedButton(
          onClick = {
            onAction(HouseholdAction.CompleteRound(round.id))
            onDismiss()
          },
          modifier = Modifier.heightIn(min = 52.dp),
          shape = RoundedCornerShape(26.dp),
          border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        ) {
          Text(stringResource(R.string.now_done))
        }
      }
    }

    if (round.steps.isNotEmpty()) {
      Spacer(Modifier.height(22.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.round_steps_heading),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        TextButton(onClick = onStartFocus, modifier = Modifier.heightIn(min = 48.dp)) {
          Text(stringResource(R.string.round_focus_mode))
        }
      }

      round.steps.forEach { step ->
        val textColor by animateColorAsState(
          targetValue = if (step.checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
          animationSpec = tween(150),
          label = "stepTextColor",
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Checkbox) {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onAction(HouseholdAction.ToggleStep(round.id, step.id))
            }
            .padding(vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Checkbox(
            checked = step.checked,
            onCheckedChange = {
              haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onAction(HouseholdAction.ToggleStep(round.id, step.id))
            },
          )
          Text(
            text = step.label,
            style = MaterialTheme.typography.bodyLarge,
            color = textColor,
            textDecoration = if (step.checked) TextDecoration.LineThrough else TextDecoration.None,
          )
        }
      }

      TextButton(
        onClick = {
          onAction(HouseholdAction.ProposeStepChange(round.id))
          onDismiss()
        },
        modifier = Modifier.heightIn(min = 48.dp),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          SharedMembersGlyph(
            firstColor = colors.memberOrange,
            secondColor = colors.memberLilac,
            size = 18.dp,
          )
          Text(stringResource(R.string.round_propose_step_change))
        }
      }
    }

    Spacer(Modifier.height(10.dp))
    HorizontalDivider(color = colors.hairline)
    Spacer(Modifier.height(12.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedButton(
        onClick = onInviteTogether,
        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
      ) {
        Text(stringResource(R.string.round_invite_together, partnerName))
      }
      OutlinedButton(
        onClick = {
          onAction(HouseholdAction.SkipRound(round.id))
          onDismiss()
        },
        modifier = Modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
      ) {
        Text(stringResource(R.string.round_skip))
      }
    }

    TextButton(
      onClick = {
        onAction(HouseholdAction.CloseByOutsideHelp(round.id))
        onDismiss()
      },
      modifier = Modifier.heightIn(min = 48.dp),
    ) {
      Text(
        text = stringResource(R.string.round_outside_help),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun FocusModeSheetContent(
  round: Round,
  onToggleStep: (String) -> Unit,
  onExitFocus: () -> Unit,
  onDone: () -> Unit,
) {
  val colors = TeilTheme.colors
  val haptic = LocalHapticFeedback.current
  val currentIndex = round.steps.indexOfFirst { !it.checked }.let { if (it == -1) round.steps.lastIndex else it }
  val currentStep = round.steps[currentIndex]
  val allDone = round.steps.all { it.checked }
  val activeBarColor = if (round.chore.kind == ChoreKind.PHYSICAL) colors.physicalTile else colors.cognitiveTile

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 24.dp, vertical = 16.dp)
      .navigationBarsPadding()
      .padding(bottom = 24.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      round.steps.forEachIndexed { idx, step ->
        val barColor by animateColorAsState(
          targetValue = when {
            step.checked -> activeBarColor
            idx == currentIndex -> MaterialTheme.colorScheme.primary
            else -> colors.hairline
          },
          animationSpec = tween(180, easing = FastOutSlowInEasing),
          label = "focusBar$idx",
        )
        Box(
          modifier = Modifier
            .weight(1f)
            .height(6.dp)
            .background(barColor),
        )
      }
    }

    Spacer(Modifier.height(12.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = stringResource(R.string.round_focus_step_of, currentIndex + 1, round.steps.size),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      TextButton(onClick = onExitFocus, modifier = Modifier.heightIn(min = 48.dp)) {
        Text(stringResource(R.string.round_focus_close))
      }
    }

    Spacer(Modifier.height(16.dp))
    PictogramTile(kind = round.chore.kind, pictogram = round.chore.pictogram, size = 72.dp)
    Spacer(Modifier.height(18.dp))

    AnimatedContent(
      targetState = currentStep.label,
      transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(100)) },
      label = "focusStep",
    ) { label ->
      Text(
        text = label,
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
    Spacer(Modifier.height(28.dp))

    Button(
      onClick = {
        haptic.performHapticFeedback(if (allDone) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove)
        if (allDone) onDone() else onToggleStep(currentStep.id)
      },
      modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
      shape = RoundedCornerShape(28.dp),
    ) {
      Text(
        text = if (allDone) stringResource(R.string.round_focus_finish) else stringResource(R.string.round_focus_next_step),
        style = MaterialTheme.typography.labelLarge,
      )
    }
  }
}

@Preview(name = "Round Detail Sheet", showBackground = true, widthDp = 412)
@Composable
fun RoundDetailSheetPreview() {
  TeilTheme {
    Surface {
      RoundDetailSheetContent(
        round = SampleHousehold.initial.rounds.first(),
        currentMemberId = SampleHousehold.MIKA_ID,
        partnerName = "Jo",
        onAction = {},
        onStartFocus = {},
        onInviteTogether = {},
        onDismiss = {},
        modifier = Modifier.padding(top = 16.dp),
      )
    }
  }
}
