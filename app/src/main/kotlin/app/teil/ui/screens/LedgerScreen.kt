package app.teil.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.teil.R
import app.teil.domain.Contribution
import app.teil.domain.HouseholdState
import app.teil.domain.SampleHousehold
import app.teil.ui.components.FlatPictogramRow
import app.teil.ui.components.PictogramTile
import app.teil.ui.components.SilverDividerBand
import app.teil.ui.components.TeilHeaderBand
import app.teil.ui.components.WeightDots
import app.teil.ui.components.memberColor
import app.teil.ui.theme.TeilTheme

@Composable
fun LedgerScreen(
  state: HouseholdState,
  onCapacityClick: () -> Unit,
  onOwnContributionClick: (Contribution) -> Unit,
  onOpenHowItWorks: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val colors = TeilTheme.colors
  val partner = state.otherMembers.firstOrNull()
  val partnerName = partner?.name ?: "your household"

  val myWork = state.contributions.filter { state.currentMemberId in it.contributorIds }
  // ADR-0002: un-totalled list of what the other member(s) recently completed
  val partnerOnlyWork = if (partner != null) {
    state.contributions.filter { partner.id in it.contributorIds && state.currentMemberId !in it.contributorIds }
  } else emptyList()

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .verticalScroll(rememberScrollState()),
  ) {
    TeilHeaderBand(
      title = stringResource(R.string.ledger_title),
      capacity = state.currentMember.capacity,
      onCapacityClick = onCapacityClick,
      members = state.members,
      tilt = state.tilt,
      sensoryProfile = state.sensoryProfile,
      showTilt = true,
      onTiltClick = onOpenHowItWorks,
    )

    // Visual Weekly Mosaic: every finished round shown as a 30dp Munich '72 plaque strip
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(colors.physicalTint)
        .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        state.contributions.take(10).forEach { entry ->
          PictogramTile(
            kind = entry.kind,
            pictogram = entry.pictogram,
            size = 30.dp,
          )
        }
      }
      Spacer(Modifier.height(12.dp))
      Text(
        text = stringResource(R.string.ledger_recap_count, state.contributions.size),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Text(
        text = stringResource(R.string.ledger_recap_with, partnerName),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    Text(
      text = stringResource(R.string.ledger_your_work),
      style = MaterialTheme.typography.titleLarge,
      color = MaterialTheme.colorScheme.onBackground,
      modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 6.dp),
    )

    myWork.forEachIndexed { idx, entry ->
      FlatPictogramRow(
        kind = entry.kind,
        pictogram = entry.pictogram,
        title = entry.title,
        subtitle = entry.whenLabel,
        onClick = { onOwnContributionClick(entry) },
        trailing = { WeightDots(weight = entry.weight) },
        sensoryProfile = state.sensoryProfile,
        showDivider = idx < myWork.lastIndex,
      )
    }

    if (partnerOnlyWork.isNotEmpty() && partner != null) {
      Spacer(Modifier.height(10.dp))
      SilverDividerBand()

      Row(
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(Modifier.size(14.dp).background(memberColor(partner.colorSlot)))
        Text(
          text = stringResource(R.string.ledger_partner_work, partner.name),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )
      }

      partnerOnlyWork.forEachIndexed { idx, entry ->
        FlatPictogramRow(
          kind = entry.kind,
          pictogram = entry.pictogram,
          title = entry.title,
          subtitle = entry.whenLabel,
          sensoryProfile = state.sensoryProfile,
          showDivider = idx < partnerOnlyWork.lastIndex,
        )
      }
    }

    Spacer(Modifier.height(48.dp))
  }
}

@Preview(name = "Ledger Light", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
fun LedgerScreenLightPreview() {
  TeilTheme(darkTheme = false) {
    LedgerScreen(
      state = SampleHousehold.initial,
      onCapacityClick = {},
      onOwnContributionClick = {},
    )
  }
}

@Preview(name = "Ledger Dark", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
fun LedgerScreenDarkPreview() {
  TeilTheme(darkTheme = true) {
    LedgerScreen(
      state = SampleHousehold.initial,
      onCapacityClick = {},
      onOwnContributionClick = {},
    )
  }
}
