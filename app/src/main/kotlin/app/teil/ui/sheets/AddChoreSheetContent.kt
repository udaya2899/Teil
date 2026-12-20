package app.teil.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.teil.R
import app.teil.domain.Chore
import app.teil.domain.ChoreKind
import app.teil.domain.ChorePictogram
import app.teil.domain.HouseholdAction
import app.teil.domain.WeightSize
import app.teil.ui.components.PictogramTile
import app.teil.ui.theme.TeilTheme

@Composable
fun AddChoreSheetContent(
  onAdd: (HouseholdAction.AddChore) -> Unit,
  modifier: Modifier = Modifier,
) {
  ChoreFormContent(
    initial = null,
    title = stringResource(R.string.add_chore_title),
    submitLabel = stringResource(R.string.add_chore_submit),
    agreementNote = null,
    onSubmit = { name, kind, pictogram, weight, minutes, intervalDays, isAsNeeded, steps ->
      onAdd(
        HouseholdAction.AddChore(
          name = name,
          kind = kind,
          pictogram = pictogram,
          weight = weight,
          estimatedMinutes = minutes,
          intervalDays = intervalDays,
          isAsNeeded = isAsNeeded,
          steps = steps,
        ),
      )
    },
    modifier = modifier,
  )
}

@Composable
fun EditChoreSheetContent(
  chore: Chore,
  partnerName: String?,
  onSave: (HouseholdAction.UpdateChore) -> Unit,
  modifier: Modifier = Modifier,
) {
  val agreementNote = partnerName?.let { stringResource(R.string.chore_edit_agreement_note, it) }
  ChoreFormContent(
    initial = chore,
    title = stringResource(R.string.chore_edit_title),
    submitLabel = stringResource(R.string.chore_edit_submit),
    agreementNote = agreementNote,
    onSubmit = { name, kind, pictogram, weight, minutes, intervalDays, isAsNeeded, steps ->
      onSave(
        HouseholdAction.UpdateChore(
          choreId = chore.id,
          name = name,
          kind = kind,
          pictogram = pictogram,
          estimatedMinutes = minutes,
          weight = weight,
          intervalDays = intervalDays,
          isAsNeeded = isAsNeeded,
          steps = steps,
        ),
      )
    },
    modifier = modifier,
  )
}

@Composable
private fun ChoreFormContent(
  initial: Chore?,
  title: String,
  submitLabel: String,
  agreementNote: String?,
  onSubmit: (
    name: String,
    kind: ChoreKind,
    pictogram: ChorePictogram,
    weight: WeightSize,
    estimatedMinutes: Int,
    intervalDays: Int,
    isAsNeeded: Boolean,
    steps: List<String>,
  ) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = TeilTheme.colors
  var name by remember(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
  var kind by remember(initial?.id) { mutableStateOf(initial?.kind ?: ChoreKind.PHYSICAL) }
  var pictogram by remember(initial?.id) { mutableStateOf(initial?.pictogram ?: ChorePictogram.DISHES) }
  var weight by remember(initial?.id) { mutableStateOf(initial?.weight ?: WeightSize.SMALL) }
  var minutes by remember(initial?.id) { mutableIntStateOf(initial?.estimatedMinutes ?: 10) }
  var intervalDays by remember(initial?.id) {
    mutableIntStateOf(
      when {
        initial == null -> 7
        initial.isAsNeeded || initial.intervalDays <= 0 -> 0
        else -> initial.intervalDays
      },
    )
  }
  var stepsRaw by remember(initial?.id) {
    mutableStateOf(initial?.steps?.joinToString("\n") { it.label }.orEmpty())
  }

  val minuteOptions = remember(initial?.estimatedMinutes) {
    buildList {
      addAll(listOf(5, 10, 15, 20, 30, 45, 60))
      if (initial != null && initial.estimatedMinutes > 0 && initial.estimatedMinutes !in this) {
        add(initial.estimatedMinutes)
      }
    }.sorted()
  }

  val cadenceOptions = remember(initial?.intervalDays, initial?.isAsNeeded) {
    buildList {
      addAll(listOf(1, 2, 3, 7, 14, 30))
      if (initial != null && !initial.isAsNeeded && initial.intervalDays > 0 && initial.intervalDays !in this) {
        add(initial.intervalDays)
      }
    }.sorted() + 0
  }

  val chipColors = FilterChipDefaults.filterChipColors(
    selectedContainerColor = colors.navIndicator,
    selectedLabelColor = colors.onNavIndicator,
  )

  Column(
    modifier = modifier
      .fillMaxWidth()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp)
      .imePadding()
      .navigationBarsPadding()
      .padding(bottom = 24.dp),
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.headlineMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(Modifier.height(14.dp))

    OutlinedTextField(
      value = name,
      onValueChange = { name = it },
      label = { Text(stringResource(R.string.add_chore_name_label)) },
      placeholder = { Text(stringResource(R.string.add_chore_name_placeholder)) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )

    Spacer(Modifier.height(14.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FilterChip(
        selected = kind == ChoreKind.PHYSICAL,
        onClick = { kind = ChoreKind.PHYSICAL },
        label = { Text(stringResource(R.string.rounds_filter_physical)) },
        colors = chipColors,
        modifier = Modifier.heightIn(min = 48.dp),
      )
      FilterChip(
        selected = kind == ChoreKind.COGNITIVE,
        onClick = { kind = ChoreKind.COGNITIVE },
        label = { Text(stringResource(R.string.rounds_filter_cognitive)) },
        colors = chipColors,
        modifier = Modifier.heightIn(min = 48.dp),
      )
    }
    if (kind == ChoreKind.COGNITIVE) {
      Spacer(Modifier.height(4.dp))
      Text(
        text = stringResource(R.string.chore_kind_mental_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    Spacer(Modifier.height(14.dp))
    Text(
      text = stringResource(R.string.add_chore_icon_label),
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(8.dp))
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      ChorePictogram.entries.forEach { picto ->
        val selected = picto == pictogram
        Box(
          modifier = Modifier
            .then(
              if (selected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(6.dp))
              else Modifier
            )
            .clickable(role = Role.RadioButton) { pictogram = picto }
            .padding(3.dp),
        ) {
          PictogramTile(kind = kind, pictogram = picto, size = 44.dp)
        }
      }
    }

    Spacer(Modifier.height(14.dp))
    Text(
      text = stringResource(R.string.log_weight_label),
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(2.dp))
    Text(
      text = stringResource(R.string.log_effort_hint),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(6.dp))
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      WeightSize.entries.forEach { size ->
        FilterChip(
          selected = weight == size,
          onClick = { weight = size },
          label = {
            Text(
              when (size) {
                WeightSize.SMALL -> stringResource(R.string.round_weight_small)
                WeightSize.MEDIUM -> stringResource(R.string.round_weight_medium)
                WeightSize.LARGE -> stringResource(R.string.round_weight_large)
              },
            )
          },
          colors = chipColors,
          modifier = Modifier.heightIn(min = 48.dp),
        )
      }
    }

    Spacer(Modifier.height(14.dp))
    Text(
      text = stringResource(R.string.add_chore_minutes_label),
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(6.dp))
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      minuteOptions.forEach { mins ->
        FilterChip(
          selected = minutes == mins,
          onClick = { minutes = mins },
          label = { Text(stringResource(R.string.now_minutes, mins)) },
          colors = chipColors,
          modifier = Modifier.heightIn(min = 48.dp),
        )
      }
    }

    Spacer(Modifier.height(14.dp))
    Text(
      text = stringResource(R.string.add_chore_cadence_label),
      style = MaterialTheme.typography.titleSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(6.dp))
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      cadenceOptions.forEach { days ->
        FilterChip(
          selected = intervalDays == days,
          onClick = { intervalDays = days },
          label = { Text(cadenceChipLabel(days)) },
          colors = chipColors,
          modifier = Modifier.heightIn(min = 48.dp),
        )
      }
    }

    Spacer(Modifier.height(14.dp))
    OutlinedTextField(
      value = stepsRaw,
      onValueChange = { stepsRaw = it },
      label = { Text(stringResource(R.string.add_chore_steps_label)) },
      placeholder = { Text(stringResource(R.string.add_chore_steps_placeholder)) },
      minLines = 2,
      maxLines = 5,
      modifier = Modifier.fillMaxWidth(),
    )

    if (agreementNote != null) {
      Spacer(Modifier.height(14.dp))
      Text(
        text = agreementNote,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
          .fillMaxWidth()
          .background(colors.cognitiveTint, RoundedCornerShape(10.dp))
          .padding(horizontal = 14.dp, vertical = 10.dp),
      )
    }

    Spacer(Modifier.height(20.dp))
    Button(
      onClick = {
        val parsedSteps = stepsRaw.lines().map { it.trim() }.filter { it.isNotEmpty() }
        onSubmit(
          name,
          kind,
          pictogram,
          weight,
          minutes,
          intervalDays,
          intervalDays == 0,
          parsedSteps,
        )
      },
      enabled = name.isNotBlank(),
      modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
      shape = RoundedCornerShape(26.dp),
    ) {
      Text(submitLabel)
    }
  }
}

@Composable
private fun cadenceChipLabel(days: Int): String = when (days) {
  0 -> stringResource(R.string.add_chore_cadence_as_needed)
  1 -> stringResource(R.string.chore_cadence_daily)
  7 -> stringResource(R.string.add_chore_cadence_7d)
  14 -> stringResource(R.string.add_chore_cadence_14d)
  30 -> stringResource(R.string.chore_cadence_monthly)
  else -> stringResource(R.string.chore_cadence_every_days, days)
}
