package app.teil.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.teil.R
import app.teil.domain.Chore
import app.teil.domain.DAY_MS
import app.teil.domain.HouseholdState
import app.teil.domain.RoundStatus
import app.teil.ui.components.FlatPictogramRow
import app.teil.ui.components.PictogramTile
import app.teil.ui.components.WeightDots
import app.teil.ui.theme.TeilTheme

@Composable
fun ChoreListSheetContent(
  state: HouseholdState,
  onSelectChore: (String) -> Unit,
  onAddChore: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val nowMs = remember { System.currentTimeMillis() }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .verticalScroll(rememberScrollState())
      .navigationBarsPadding()
      .padding(bottom = 24.dp),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = stringResource(R.string.chore_list_title),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      OutlinedButton(
        onClick = onAddChore,
        modifier = Modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
      ) {
        Text(stringResource(R.string.rounds_add_chore))
      }
    }

    Spacer(Modifier.height(10.dp))

    if (state.chores.isEmpty()) {
      Text(
        text = stringResource(R.string.chore_list_empty),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
      )
    } else {
      state.chores.forEachIndexed { idx, chore ->
        val status = choreStatusLabel(chore = chore, state = state, nowMs = nowMs)
        val cadence = choreCadenceLabel(chore = chore)
        val subtitle = if (status == cadence) status else "$status · $cadence"
        FlatPictogramRow(
          kind = chore.kind,
          pictogram = chore.pictogram,
          title = chore.name,
          subtitle = subtitle,
          onClick = { onSelectChore(chore.id) },
          trailing = { WeightDots(weight = chore.weight) },
          sensoryProfile = state.sensoryProfile,
          showDivider = idx < state.chores.lastIndex,
        )
      }
    }
  }
}

@Composable
fun ChoreDetailSheetContent(
  chore: Chore,
  state: HouseholdState,
  onEdit: () -> Unit,
  onRaiseRound: () -> Unit,
  onArchive: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = TeilTheme.colors
  val nowMs = remember { System.currentTimeMillis() }
  val openRound = state.openRoundFor(chore.id)
  var confirmingRemove by remember { mutableStateOf(false) }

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
      PictogramTile(kind = chore.kind, pictogram = chore.pictogram, size = 64.dp)
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = chore.name,
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(4.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          WeightDots(weight = chore.weight)
          Text(
            text = "${stringResource(R.string.now_minutes, chore.estimatedMinutes)} · ${choreCadenceLabel(chore)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Spacer(Modifier.height(2.dp))
        Text(
          text = choreStatusLabel(chore = chore, state = state, nowMs = nowMs),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    if (chore.steps.isNotEmpty()) {
      Spacer(Modifier.height(18.dp))
      Text(
        text = stringResource(R.string.chore_steps_heading),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(Modifier.height(6.dp))
      chore.steps.forEachIndexed { idx, step ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = Modifier
              .background(colors.hairline, RoundedCornerShape(4.dp))
              .padding(horizontal = 7.dp, vertical = 2.dp),
          ) {
            Text(
              text = "${idx + 1}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Text(
            text = step.label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }

    Spacer(Modifier.height(20.dp))
    HorizontalDivider(color = colors.hairline)
    Spacer(Modifier.height(16.dp))

    if (confirmingRemove) {
      Text(
        text = stringResource(R.string.chore_remove_confirm_body, chore.name),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(Modifier.height(16.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
          onClick = onArchive,
          modifier = Modifier.weight(1f).heightIn(min = 52.dp),
          shape = RoundedCornerShape(26.dp),
        ) {
          Text(stringResource(R.string.chore_remove_confirm_cta))
        }
        OutlinedButton(
          onClick = { confirmingRemove = false },
          modifier = Modifier.heightIn(min = 52.dp),
          shape = RoundedCornerShape(26.dp),
          border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        ) {
          Text(stringResource(R.string.chore_remove_keep))
        }
      }
    } else {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = onEdit,
          modifier = Modifier.weight(1f).heightIn(min = 52.dp),
          shape = RoundedCornerShape(26.dp),
        ) {
          Text(stringResource(R.string.chore_edit_title))
        }
        if (openRound == null) {
          OutlinedButton(
            onClick = onRaiseRound,
            modifier = Modifier.heightIn(min = 52.dp),
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
          ) {
            Text(stringResource(R.string.chore_raise_round))
          }
        }
      }
      Spacer(Modifier.height(6.dp))
      TextButton(
        onClick = { confirmingRemove = true },
        modifier = Modifier.heightIn(min = 48.dp),
      ) {
        Text(
          text = stringResource(R.string.chore_remove),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
internal fun choreCadenceLabel(chore: Chore): String = when {
  chore.isAsNeeded || chore.intervalDays <= 0 -> stringResource(R.string.chore_status_as_needed)
  chore.intervalDays == 1 -> stringResource(R.string.chore_cadence_daily)
  chore.intervalDays == 7 -> stringResource(R.string.chore_cadence_weekly)
  chore.intervalDays == 14 -> stringResource(R.string.chore_cadence_fortnightly)
  chore.intervalDays == 30 -> stringResource(R.string.chore_cadence_monthly)
  else -> stringResource(R.string.chore_cadence_every_days, chore.intervalDays)
}

@Composable
internal fun choreStatusLabel(
  chore: Chore,
  state: HouseholdState,
  nowMs: Long,
): String {
  val open = state.openRoundFor(chore.id)
  if (open != null) {
    if (open.status == RoundStatus.CLAIMED && open.claimedByMemberId != null) {
      val who = state.members.firstOrNull { it.id == open.claimedByMemberId }?.name.orEmpty()
      if (who.isNotBlank()) return stringResource(R.string.now_claimed_by, who)
    }
    return stringResource(R.string.chore_status_open)
  }
  val upcoming = state.upcomingRoundFor(chore.id)
  if (upcoming != null) {
    val diffMs = upcoming.readyAtEpochMs - nowMs
    val diffDays = if (diffMs <= 0L) 0 else ((diffMs + DAY_MS - 1L) / DAY_MS).toInt()
    return when {
      diffDays <= 0 -> stringResource(R.string.chore_status_next_today)
      diffDays == 1 -> stringResource(R.string.chore_status_next_tomorrow)
      else -> stringResource(R.string.chore_status_next_days, diffDays)
    }
  }
  return if (chore.isAsNeeded || chore.intervalDays <= 0) {
    stringResource(R.string.chore_status_as_needed)
  } else {
    stringResource(R.string.chore_status_none)
  }
}
