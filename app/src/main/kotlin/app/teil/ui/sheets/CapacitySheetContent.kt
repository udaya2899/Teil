package app.teil.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.teil.R
import app.teil.domain.CapacityLevel
import app.teil.domain.HouseholdState
import app.teil.domain.SampleHousehold
import app.teil.ui.components.CapacityGlyph
import app.teil.ui.components.CapacityPaceBars
import app.teil.ui.components.CheckGlyph
import app.teil.ui.theme.TeilTheme

@Composable
fun CapacitySheetContent(
  state: HouseholdState,
  onSelectCapacity: (CapacityLevel) -> Unit,
  onOpenCheckIn: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = TeilTheme.colors
  val haptic = LocalHapticFeedback.current
  val current = state.currentMember.capacity
  val partner = state.otherMembers.firstOrNull()
  val partnerName = partner?.name ?: "your household"

  Column(
    modifier = modifier
      .fillMaxWidth()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp)
      .navigationBarsPadding()
      .padding(bottom = 24.dp),
  ) {
    Text(
      text = stringResource(R.string.capacity_sheet_title),
      style = MaterialTheme.typography.headlineMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(Modifier.height(4.dp))
    Text(
      text = stringResource(R.string.capacity_sheet_subtitle, partnerName),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(16.dp))

    CapacityOptionRow(
      level = CapacityLevel.FULL,
      title = stringResource(R.string.capacity_full),
      description = stringResource(R.string.capacity_full_desc),
      selected = current == CapacityLevel.FULL,
      onClick = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onSelectCapacity(CapacityLevel.FULL)
      },
    )
    Spacer(Modifier.height(10.dp))
    CapacityOptionRow(
      level = CapacityLevel.LOW,
      title = stringResource(R.string.capacity_low),
      description = stringResource(R.string.capacity_low_desc),
      selected = current == CapacityLevel.LOW,
      onClick = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onSelectCapacity(CapacityLevel.LOW)
      },
    )
    Spacer(Modifier.height(10.dp))
    CapacityOptionRow(
      level = CapacityLevel.PAUSED,
      title = stringResource(R.string.capacity_paused),
      description = stringResource(R.string.capacity_paused_desc),
      selected = current == CapacityLevel.PAUSED,
      onClick = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onSelectCapacity(CapacityLevel.PAUSED)
      },
    )

    if (partner != null) {
      val partnerCap = when (partner.capacity) {
        CapacityLevel.FULL -> stringResource(R.string.capacity_short_full)
        CapacityLevel.LOW -> stringResource(R.string.capacity_short_low)
        CapacityLevel.PAUSED -> stringResource(R.string.capacity_short_paused)
      }
      Spacer(Modifier.height(16.dp))
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CapacityGlyph(level = partner.capacity, color = MaterialTheme.colorScheme.onSurfaceVariant, size = 14.dp)
        Text(
          text = stringResource(R.string.capacity_other_status, partner.name, partnerCap),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    if (state.needsSustainedCapacityReview) {
      Spacer(Modifier.height(16.dp))
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(colors.cognitiveTint, RoundedCornerShape(12.dp))
          .padding(16.dp),
      ) {
        Text(
          text = stringResource(R.string.capacity_sustained_title),
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = stringResource(R.string.capacity_sustained_body),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
          onClick = onOpenCheckIn,
          modifier = Modifier.heightIn(min = 48.dp),
          shape = RoundedCornerShape(24.dp),
        ) {
          Text(stringResource(R.string.capacity_review_shares))
        }
      }
    }
  }
}

@Composable
private fun CapacityOptionRow(
  level: CapacityLevel,
  title: String,
  description: String,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val colors = TeilTheme.colors
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(12.dp),
    color = if (selected) colors.cognitiveTint else MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = if (selected) 2.dp else 1.dp,
      color = if (selected) MaterialTheme.colorScheme.primary else colors.hairline,
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      CapacityGlyph(level = level, color = MaterialTheme.colorScheme.onSurface, size = 20.dp)
      Column(modifier = Modifier.weight(1f)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(text = description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      CapacityPaceBars(
        level = level,
        activeColor = MaterialTheme.colorScheme.primary,
        mutedColor = colors.hairline,
        size = 18.dp,
      )
      if (selected) {
        CheckGlyph(color = MaterialTheme.colorScheme.primary)
      }
    }
  }
}

@Preview(name = "Capacity Sheet", showBackground = true, widthDp = 412)
@Composable
fun CapacitySheetPreview() {
  TeilTheme {
    Surface {
      CapacitySheetContent(
        state = SampleHousehold.initial,
        onSelectCapacity = {},
        onOpenCheckIn = {},
        modifier = Modifier.padding(top = 16.dp),
      )
    }
  }
}
