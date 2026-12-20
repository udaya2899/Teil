package app.teil.widget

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.teil.domain.ChoreKind
import app.teil.domain.ChorePictogram
import app.teil.ui.components.PictogramTile
import app.teil.ui.theme.TeilTheme

/**
 * Visual Compose previews matching the two Material You Glance home-screen widgets
 * (Next up and Quick log) so both widgets can be inspected beside the app screens.
 */
@Composable
fun WidgetGalleryCard(modifier: Modifier = Modifier) {
  val colors = TeilTheme.colors
  Column(
    modifier = modifier
      .fillMaxWidth()
      .background(MaterialTheme.colorScheme.surfaceContainer)
      .padding(20.dp),
    verticalArrangement = Arrangement.spacedBy(20.dp),
  ) {
    // Next up 4x2 widget preview
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, colors.hairline),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          PictogramTile(kind = ChoreKind.PHYSICAL, pictogram = ChorePictogram.KETTLE, size = 52.dp)
          Spacer(Modifier.width(14.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Descale the kettle",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "About 10 min · ready since Tuesday",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Button(
            onClick = {},
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            shape = RoundedCornerShape(24.dp),
          ) { Text("Done") }
          OutlinedButton(
            onClick = {},
            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
          ) { Text("Pass") }
        }
      }
    }

    // Quick log 4x2 widget preview
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, colors.hairline),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Quick log",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(16.dp))
              .background(colors.memberOrange)
              .padding(horizontal = 12.dp, vertical = 6.dp),
          ) {
            Text(
              text = "+ Other",
              style = MaterialTheme.typography.labelMedium,
              color = colors.onMemberOrange,
            )
          }
        }
        Spacer(Modifier.height(12.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(
            "Dishes" to ChorePictogram.DISHES,
            "Plants" to ChorePictogram.PLANTS,
            "Laundry" to ChorePictogram.LAUNDRY,
          ).forEach { (label, picto) ->
            Column(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.cognitiveTint)
                .padding(vertical = 10.dp, horizontal = 6.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              PictogramTile(kind = ChoreKind.PHYSICAL, pictogram = picto, size = 36.dp)
              Spacer(Modifier.height(6.dp))
              Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }
    }
  }
}

@Preview(name = "Glance Widgets Light", showBackground = true, widthDp = 380)
@Composable
fun GlanceWidgetsLightPreview() {
  TeilTheme(darkTheme = false) { WidgetGalleryCard() }
}

@Preview(name = "Glance Widgets Dark", showBackground = true, widthDp = 380)
@Composable
fun GlanceWidgetsDarkPreview() {
  TeilTheme(darkTheme = true) { WidgetGalleryCard() }
}
