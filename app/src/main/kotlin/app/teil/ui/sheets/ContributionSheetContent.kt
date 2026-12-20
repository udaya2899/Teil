package app.teil.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.teil.R
import app.teil.domain.Contribution
import app.teil.ui.components.PictogramTile
import app.teil.ui.components.WeightDots

@Composable
fun ContributionSheetContent(
  entry: Contribution,
  onRemove: () -> Unit,
  onKeep: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp)
      .navigationBarsPadding()
      .padding(bottom = 24.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      PictogramTile(kind = entry.kind, pictogram = entry.pictogram, size = 52.dp)
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = entry.title,
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = entry.whenLabel,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      WeightDots(weight = entry.weight)
    }
    Spacer(Modifier.height(10.dp))
    Text(
      text = stringResource(R.string.ledger_own_sheet_hint),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(18.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Button(
        onClick = onRemove,
        modifier = Modifier.weight(1f).heightIn(min = 52.dp),
        shape = RoundedCornerShape(26.dp),
      ) {
        Text(stringResource(R.string.ledger_delete_own))
      }
      OutlinedButton(
        onClick = onKeep,
        modifier = Modifier.heightIn(min = 52.dp),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
      ) {
        Text(stringResource(R.string.ledger_keep_entry))
      }
    }
  }
}
