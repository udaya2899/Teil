package app.teil.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.teil.R
import app.teil.domain.ChoreKind
import app.teil.domain.HouseholdAction
import app.teil.domain.HouseholdState
import app.teil.domain.Invitation
import app.teil.domain.Round
import app.teil.domain.RoundStatus
import app.teil.domain.SampleHousehold
import app.teil.ui.components.FlatPictogramRow
import app.teil.ui.components.PictogramTile
import app.teil.ui.components.SilverDividerBand
import app.teil.ui.components.TeilHeaderBand
import app.teil.ui.components.WeightDots
import app.teil.ui.components.rememberReduceMotion
import app.teil.ui.theme.TeilTheme

private enum class RoundsFilter {
  ALL,
  QUICK,
  PHYSICAL,
  COGNITIVE,
}

@Composable
fun RoundsScreen(
  state: HouseholdState,
  onCapacityClick: () -> Unit,
  onRoundClick: (Round) -> Unit,
  onAddChore: (() -> Unit)? = null,
  onOpenAllChores: (() -> Unit)? = null,
  onAction: (HouseholdAction) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  var filter by remember { mutableStateOf(RoundsFilter.ALL) }
  val partnerName = state.otherMembers.firstOrNull()?.name.orEmpty()

  val filtered = state.rounds.filter { r ->
    val isOpen = r.status == RoundStatus.READY || r.status == RoundStatus.CLAIMED || r.status == RoundStatus.SUGGESTED
    if (!isOpen) return@filter false
    when (filter) {
      RoundsFilter.ALL -> true
      RoundsFilter.QUICK -> r.chore.estimatedMinutes <= 10
      RoundsFilter.PHYSICAL -> r.chore.kind == ChoreKind.PHYSICAL
      RoundsFilter.COGNITIVE -> r.chore.kind == ChoreKind.COGNITIVE
    }
  }

  val claimed = filtered.filter { it.status == RoundStatus.CLAIMED }
  val ready = filtered.filter { it.status != RoundStatus.CLAIMED }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .verticalScroll(rememberScrollState()),
  ) {
    TeilHeaderBand(
      title = stringResource(R.string.rounds_title),
      capacity = state.currentMember.capacity,
      onCapacityClick = onCapacityClick,
      members = state.members,
      tilt = state.tilt,
      sensoryProfile = state.sensoryProfile,
      showTilt = false,
    )

    // Body-doubling invitation expands/collapses smoothly
    val reduceMotion = rememberReduceMotion(state.sensoryProfile)
    val activeInvite = state.activeInvitation
    AnimatedVisibility(
      visible = activeInvite != null,
      enter = if (reduceMotion) fadeIn(tween(100)) else expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(160)),
      exit = if (reduceMotion) fadeOut(tween(100)) else shrinkVertically(tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(120)),
    ) {
      if (activeInvite != null) {
        RoundsInvitationBand(
          invitation = activeInvite,
          fromName = state.members.firstOrNull { it.id == activeInvite.fromMemberId }?.name ?: partnerName,
          onRespond = { join -> onAction(HouseholdAction.RespondToInvitation(join)) },
        )
      }
    }

    val chipColors = FilterChipDefaults.filterChipColors(
      selectedContainerColor = TeilTheme.colors.navIndicator,
      selectedLabelColor = TeilTheme.colors.onNavIndicator,
    )
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 14.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      FilterChip(
        selected = filter == RoundsFilter.ALL,
        onClick = { filter = RoundsFilter.ALL },
        label = { Text(stringResource(R.string.rounds_filter_all), style = MaterialTheme.typography.labelMedium) },
        colors = chipColors,
        modifier = Modifier.heightIn(min = 48.dp),
      )
      FilterChip(
        selected = filter == RoundsFilter.QUICK,
        onClick = { filter = RoundsFilter.QUICK },
        label = { Text(stringResource(R.string.rounds_filter_quick), style = MaterialTheme.typography.labelMedium) },
        colors = chipColors,
        modifier = Modifier.heightIn(min = 48.dp),
      )
      FilterChip(
        selected = filter == RoundsFilter.PHYSICAL,
        onClick = { filter = RoundsFilter.PHYSICAL },
        label = { Text(stringResource(R.string.rounds_filter_physical), style = MaterialTheme.typography.labelMedium) },
        colors = chipColors,
        modifier = Modifier.heightIn(min = 48.dp),
      )
      FilterChip(
        selected = filter == RoundsFilter.COGNITIVE,
        onClick = { filter = RoundsFilter.COGNITIVE },
        label = { Text(stringResource(R.string.rounds_filter_cognitive), style = MaterialTheme.typography.labelMedium) },
        colors = chipColors,
        modifier = Modifier.heightIn(min = 48.dp),
      )
    }

    if (filtered.isEmpty()) {
      Text(
        text = stringResource(R.string.rounds_empty),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
      )
    } else {
      if (claimed.isNotEmpty()) {
        Text(
          text = stringResource(R.string.rounds_section_claimed),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onBackground,
          modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 6.dp),
        )
        claimed.forEachIndexed { idx, round ->
          val who = state.members.firstOrNull { it.id == round.claimedByMemberId }?.name.orEmpty()
          FlatPictogramRow(
            kind = round.chore.kind,
            pictogram = round.chore.pictogram,
            title = round.chore.name,
            subtitle = "${stringResource(R.string.now_claimed_by, who)} · ${stringResource(R.string.now_minutes, round.chore.estimatedMinutes)}",
            onClick = { onRoundClick(round) },
            trailing = { WeightDots(weight = round.chore.weight) },
            sensoryProfile = state.sensoryProfile,
            showDivider = idx < claimed.lastIndex,
          )
        }
        if (ready.isNotEmpty()) {
          Spacer(Modifier.height(8.dp))
          SilverDividerBand()
        }
      }

      if (ready.isNotEmpty()) {
        Text(
          text = stringResource(R.string.rounds_section_ready),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onBackground,
          modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 6.dp),
        )
        ready.forEachIndexed { idx, round ->
          FlatPictogramRow(
            kind = round.chore.kind,
            pictogram = round.chore.pictogram,
            title = round.chore.name,
            subtitle = stringResource(R.string.now_ready_meta, round.chore.estimatedMinutes, round.readySinceLabel),
            onClick = { onRoundClick(round) },
            trailing = { WeightDots(weight = round.chore.weight) },
            sensoryProfile = state.sensoryProfile,
            showDivider = idx < ready.lastIndex,
          )
        }
      }
    }

    if (onAddChore != null || onOpenAllChores != null) {
      Spacer(Modifier.height(16.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (onAddChore != null) {
          OutlinedButton(
            onClick = onAddChore,
            modifier = Modifier.heightIn(min = 48.dp),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
          ) {
            Text(stringResource(R.string.rounds_add_chore))
          }
        }
        if (onOpenAllChores != null) {
          OutlinedButton(
            onClick = onOpenAllChores,
            modifier = Modifier.heightIn(min = 48.dp),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
          ) {
            Text(stringResource(R.string.rounds_all_chores, state.chores.size))
          }
        }
      }
    }

    Spacer(Modifier.height(96.dp))
  }
}

@Composable
private fun RoundsInvitationBand(
  invitation: Invitation,
  fromName: String,
  onRespond: (Boolean) -> Unit,
) {
  val colors = TeilTheme.colors
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(colors.warmNotice)
      .padding(horizontal = 20.dp, vertical = 16.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      PictogramTile(kind = invitation.kind, pictogram = invitation.pictogram, size = 44.dp)
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = invitation.choreName,
          style = MaterialTheme.typography.titleMedium,
          color = colors.onWarmNotice,
        )
        Text(
          text = "${stringResource(R.string.now_invite_prefix, fromName)} · ${stringResource(R.string.now_minutes, invitation.estimatedMinutes)}",
          style = MaterialTheme.typography.bodyMedium,
          color = colors.onWarmNotice,
        )
      }
    }
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Button(
        onClick = { onRespond(true) },
        modifier = Modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
      ) {
        Text(stringResource(R.string.now_invite_join))
      }
      OutlinedButton(
        onClick = { onRespond(false) },
        modifier = Modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.5.dp, colors.onWarmNotice),
      ) {
        Text(stringResource(R.string.now_pass), color = colors.onWarmNotice)
      }
    }
  }
}

@Preview(name = "Rounds Light", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
fun RoundsScreenPreview() {
  TeilTheme(darkTheme = false) {
    RoundsScreen(state = SampleHousehold.initial, onCapacityClick = {}, onRoundClick = {})
  }
}
