package app.teil.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import app.teil.R
import app.teil.domain.Chore
import app.teil.ui.components.HardLimitPictogramTile
import app.teil.ui.components.PictogramTile
import app.teil.ui.theme.TeilTheme
import kotlinx.coroutines.launch

@Composable
fun HardLimitsSheetContent(
  chores: List<Chore>,
  myLimitIds: Set<String>,
  onToggleLimit: (String) -> Unit,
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
      text = stringResource(R.string.hard_limits_sheet_title),
      style = MaterialTheme.typography.headlineMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(Modifier.height(6.dp))
    Text(
      text = stringResource(R.string.hard_limits_sheet_body),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(14.dp))

    chores.forEach { chore ->
      val isLimit = chore.id in myLimitIds
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 56.dp)
          .clickable(role = Role.Checkbox) { onToggleLimit(chore.id) }
          .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (isLimit) {
          HardLimitPictogramTile(pictogram = chore.pictogram, size = 40.dp)
        } else {
          PictogramTile(kind = chore.kind, pictogram = chore.pictogram, size = 40.dp)
        }
        Text(
          text = chore.name,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f),
        )
        Checkbox(
          checked = isLimit,
          onCheckedChange = { onToggleLimit(chore.id) },
        )
      }
    }
  }
}

@Composable
fun LinkEmailSheetContent(
  onLinkEmail: suspend (email: String, password: String) -> Result<Unit>,
  onLinked: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = TeilTheme.colors
  val scope = rememberCoroutineScope()
  var email by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var busy by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }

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
      text = stringResource(R.string.link_email_sheet_title),
      style = MaterialTheme.typography.headlineMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(Modifier.height(6.dp))
    Text(
      text = stringResource(R.string.link_email_sheet_body),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(16.dp))

    OutlinedTextField(
      value = email,
      onValueChange = { email = it },
      label = { Text(stringResource(R.string.onboarding_email_label)) },
      singleLine = true,
      enabled = !busy,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
      modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(12.dp))
    OutlinedTextField(
      value = password,
      onValueChange = { password = it },
      label = { Text(stringResource(R.string.onboarding_password_label)) },
      singleLine = true,
      enabled = !busy,
      visualTransformation = PasswordVisualTransformation(),
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
      modifier = Modifier.fillMaxWidth(),
    )

    if (errorText != null) {
      Spacer(Modifier.height(12.dp))
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .background(colors.warmNotice, RoundedCornerShape(12.dp))
          .padding(horizontal = 14.dp, vertical = 10.dp),
      ) {
        Text(
          text = errorText.orEmpty(),
          style = MaterialTheme.typography.bodyMedium,
          color = colors.onWarmNotice,
        )
      }
    }

    Spacer(Modifier.height(20.dp))
    Button(
      onClick = {
        busy = true
        errorText = null
        scope.launch {
          val result = onLinkEmail(email, password)
          busy = false
          result.onSuccess { onLinked() }
            .onFailure { errorText = it.message ?: "Could not link email." }
        }
      },
      enabled = !busy && email.contains("@") && password.length >= 6,
      modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
      shape = RoundedCornerShape(26.dp),
    ) {
      if (busy) {
        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
      } else {
        Text(stringResource(R.string.link_email_submit))
      }
    }
  }
}
