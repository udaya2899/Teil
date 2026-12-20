package app.teil.ui.sheets

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.teil.R
import app.teil.domain.Chore
import app.teil.domain.ChoreKind
import app.teil.domain.HouseholdAction
import app.teil.domain.SampleHousehold
import app.teil.domain.WeightSize
import app.teil.ui.components.FlatPictogramRow
import app.teil.ui.components.WeightDots
import app.teil.ui.theme.TeilTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickLogSheetContent(
  chores: List<Chore>,
  partnerName: String,
  onAction: (HouseholdAction) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = TeilTheme.colors
  var tab by remember { mutableIntStateOf(0) }
  var doneTogether by remember { mutableStateOf(false) }
  var adHocText by remember { mutableStateOf("") }
  var adHocWeight by remember { mutableStateOf(WeightSize.SMALL) }
  var adHocKind by remember { mutableStateOf(ChoreKind.PHYSICAL) }
  var noticeText by remember { mutableStateOf("") }

  val chipColors = FilterChipDefaults.filterChipColors(
    selectedContainerColor = colors.navIndicator,
    selectedLabelColor = colors.onNavIndicator,
  )

  Column(
    modifier = modifier
      .fillMaxWidth()
      .heightIn(min = 440.dp)
      .animateContentSize(tween(180, easing = FastOutSlowInEasing))
      .verticalScroll(rememberScrollState())
      .imePadding()
      .navigationBarsPadding()
      .padding(bottom = 24.dp),
  ) {
    Text(
      text = stringResource(R.string.log_sheet_title),
      style = MaterialTheme.typography.headlineMedium,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.padding(horizontal = 20.dp),
    )

    Spacer(Modifier.height(14.dp))

    SingleChoiceSegmentedButtonRow(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
    ) {
      val tabs = listOf(
        stringResource(R.string.log_tab_chore),
        stringResource(R.string.log_tab_adhoc),
        stringResource(R.string.log_tab_notice),
      )
      tabs.forEachIndexed { idx, label ->
        SegmentedButton(
          selected = tab == idx,
          onClick = { tab = idx },
          shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
          colors = SegmentedButtonDefaults.colors(
            activeContainerColor = colors.navIndicator,
            activeContentColor = colors.onNavIndicator,
          ),
          label = { Text(label) },
        )
      }
    }

    Spacer(Modifier.height(14.dp))

    AnimatedContent(
      targetState = tab,
      transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(100)) },
      label = "quickLogTab",
    ) { currentTab ->
      Column(modifier = Modifier.fillMaxWidth()) {
        when (currentTab) {
          0 -> {
            TogetherSwitchRow(
              partnerName = partnerName,
              checked = doneTogether,
              onCheckedChange = { doneTogether = it },
            )
            chores.forEachIndexed { idx, chore ->
              FlatPictogramRow(
                kind = chore.kind,
                pictogram = chore.pictogram,
                title = chore.name,
                subtitle = stringResource(R.string.now_minutes, chore.estimatedMinutes),
                onClick = { onAction(HouseholdAction.LogChore(chore.id, doneTogether)) },
                trailing = { WeightDots(weight = chore.weight) },
                showDivider = idx < chores.lastIndex,
              )
            }
          }
          1 -> {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
              OutlinedTextField(
                value = adHocText,
                onValueChange = { adHocText = it },
                label = { Text(stringResource(R.string.log_adhoc_label)) },
                placeholder = { Text(stringResource(R.string.log_adhoc_placeholder)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
              Spacer(Modifier.height(16.dp))
              Text(
                text = stringResource(R.string.log_weight_label),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(Modifier.height(2.dp))
              Text(
                text = stringResource(R.string.log_effort_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(Modifier.height(8.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                WeightSize.entries.forEach { w ->
                  val label = when (w) {
                    WeightSize.SMALL -> stringResource(R.string.log_size_s)
                    WeightSize.MEDIUM -> stringResource(R.string.log_size_m)
                    WeightSize.LARGE -> stringResource(R.string.log_size_l)
                  }
                  val selected = adHocWeight == w
                  Surface(
                    onClick = { adHocWeight = w },
                    modifier = Modifier.weight(1f).heightIn(min = 58.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) colors.navIndicator else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                      width = if (selected) 1.5.dp else 1.dp,
                      color = if (selected) MaterialTheme.colorScheme.primary else colors.hairline,
                    ),
                  ) {
                    Column(
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      WeightDots(
                        weight = w,
                        color = if (selected) colors.onNavIndicator else MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) colors.onNavIndicator else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                      )
                    }
                  }
                }
              }
              Spacer(Modifier.height(10.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                  selected = adHocKind == ChoreKind.PHYSICAL,
                  onClick = { adHocKind = ChoreKind.PHYSICAL },
                  colors = chipColors,
                  label = { Text(stringResource(R.string.ledger_kind_physical)) },
                  modifier = Modifier.heightIn(min = 48.dp),
                )
                FilterChip(
                  selected = adHocKind == ChoreKind.COGNITIVE,
                  onClick = { adHocKind = ChoreKind.COGNITIVE },
                  colors = chipColors,
                  label = { Text(stringResource(R.string.ledger_kind_cognitive)) },
                  modifier = Modifier.heightIn(min = 48.dp),
                )
              }
              if (adHocKind == ChoreKind.COGNITIVE) {
                Spacer(Modifier.height(4.dp))
                Text(
                  text = stringResource(R.string.chore_kind_mental_hint),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(Modifier.height(8.dp))
            }
            TogetherSwitchRow(
              partnerName = partnerName,
              checked = doneTogether,
              onCheckedChange = { doneTogether = it },
            )
            Spacer(Modifier.height(12.dp))
            Button(
              onClick = { onAction(HouseholdAction.LogAdHoc(adHocText, adHocWeight, adHocKind, doneTogether)) },
              enabled = adHocText.isNotBlank(),
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .heightIn(min = 52.dp),
              shape = RoundedCornerShape(26.dp),
            ) {
              Text(stringResource(R.string.log_submit))
            }
          }
          else -> {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                WeightDots(weight = WeightSize.SMALL)
                Text(
                  text = stringResource(R.string.log_notice_hint),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(Modifier.height(14.dp))
              OutlinedTextField(
                value = noticeText,
                onValueChange = { noticeText = it },
                label = { Text(stringResource(R.string.log_notice_label)) },
                placeholder = { Text(stringResource(R.string.log_notice_placeholder)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
              Spacer(Modifier.height(18.dp))
              Button(
                onClick = { onAction(HouseholdAction.NoticeAndRaiseRound(noticeText)) },
                enabled = noticeText.isNotBlank(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(26.dp),
              ) {
                Text(stringResource(R.string.log_notice_submit))
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TogetherSwitchRow(
  partnerName: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(
        text = stringResource(R.string.log_together_toggle, partnerName),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = stringResource(R.string.log_together_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}

@Preview(name = "Quick Log Sheet", showBackground = true, widthDp = 412)
@Composable
fun QuickLogSheetPreview() {
  TeilTheme {
    Surface {
      QuickLogSheetContent(
        chores = SampleHousehold.initial.chores,
        partnerName = "Jo",
        onAction = {},
        modifier = Modifier.padding(top = 16.dp),
      )
    }
  }
}
