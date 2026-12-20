package app.teil.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.teil.R
import app.teil.ui.theme.TeilTheme

@Composable
fun HowTeilWorksSheetContent(
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp)
      .navigationBarsPadding()
      .padding(bottom = 24.dp),
  ) {
    Text(
      text = stringResource(R.string.how_it_works_title),
      style = MaterialTheme.typography.headlineMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(Modifier.height(4.dp))
    Text(
      text = stringResource(R.string.how_it_works_subtitle),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(16.dp))
    GuideBlock(
      title = stringResource(R.string.how_it_works_1_title),
      body = stringResource(R.string.how_it_works_1_body),
    )
    Spacer(Modifier.height(10.dp))
    GuideBlock(
      title = stringResource(R.string.how_it_works_2_title),
      body = stringResource(R.string.how_it_works_2_body),
    )
    Spacer(Modifier.height(10.dp))
    GuideBlock(
      title = stringResource(R.string.how_it_works_3_title),
      body = stringResource(R.string.how_it_works_3_body),
    )
    Spacer(Modifier.height(10.dp))
    GuideBlock(
      title = stringResource(R.string.how_it_works_4_title),
      body = stringResource(R.string.how_it_works_4_body),
    )
    Spacer(Modifier.height(10.dp))
    GuideBlock(
      title = stringResource(R.string.how_it_works_5_title),
      body = stringResource(R.string.how_it_works_5_body),
    )
    Spacer(Modifier.height(22.dp))
    Button(
      onClick = onDismiss,
      modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
      shape = RoundedCornerShape(26.dp),
    ) {
      Text(stringResource(R.string.how_it_works_done))
    }
  }
}

@Composable
private fun GuideBlock(title: String, body: String) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(12.dp))
      .padding(16.dp),
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(Modifier.height(4.dp))
    Text(
      text = body,
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Preview(name = "How Teil Works Sheet", showBackground = true, widthDp = 412)
@Composable
fun HowTeilWorksSheetPreview() {
  TeilTheme {
    Surface {
      HowTeilWorksSheetContent(
        onDismiss = {},
        modifier = Modifier.padding(top = 16.dp),
      )
    }
  }
}
