package app.teil.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import app.teil.R
import app.teil.ui.components.SilverDividerBand
import app.teil.ui.components.TeilLogoPlaque
import app.teil.ui.sheets.HowTeilWorksSheetContent
import app.teil.ui.theme.TeilTheme
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.launch

private enum class OnboardingMode {
  START,
  JOIN,
  RECOVER,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
  onCreateHousehold: suspend (memberName: String, householdName: String, includeStarterChores: Boolean) -> Result<Unit>,
  onJoinHousehold: suspend (memberName: String, inviteRaw: String) -> Result<Unit>,
  onRecoverEmail: suspend (email: String, password: String) -> Result<Unit>,
  onEnterLocalPreview: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = TeilTheme.colors
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var mode by remember { mutableStateOf(OnboardingMode.START) }
  var memberName by remember { mutableStateOf("") }
  var householdName by remember { mutableStateOf("Home") }
  var includeStarters by remember { mutableStateOf(true) }
  var inviteInput by remember { mutableStateOf("") }
  var email by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var busy by remember { mutableStateOf(false) }
  var statusMessage by remember { mutableStateOf<String?>(null) }
  var showHowItWorks by remember { mutableStateOf(false) }

  val qrReadyMessage = stringResource(R.string.onboarding_qr_ready)

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .verticalScroll(rememberScrollState())
      .imePadding()
      .navigationBarsPadding(),
  ) {
    // Full-bleed Munich '72 Sky Band welcome header
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(colors.skyBand)
        .statusBarsPadding()
        .padding(horizontal = 20.dp, vertical = 22.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        TeilLogoPlaque(size = 36.dp)
        Text(
          text = stringResource(R.string.app_name),
          style = MaterialTheme.typography.headlineLarge,
          color = colors.onSkyBand,
        )
      }
      Spacer(Modifier.height(8.dp))
      Text(
        text = stringResource(R.string.onboarding_tagline),
        style = MaterialTheme.typography.bodyLarge,
        color = colors.onSkyBand,
      )
    }

    SilverDividerBand()

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp, vertical = 22.dp),
    ) {
      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        val entries = OnboardingMode.entries
        entries.forEachIndexed { idx, entry ->
          SegmentedButton(
            selected = mode == entry,
            onClick = {
              mode = entry
              statusMessage = null
            },
            shape = SegmentedButtonDefaults.itemShape(index = idx, count = entries.size),
            colors = SegmentedButtonDefaults.colors(
              activeContainerColor = colors.navIndicator,
              activeContentColor = colors.onNavIndicator,
            ),
            modifier = Modifier.heightIn(min = 48.dp),
          ) {
            Text(
              when (entry) {
                OnboardingMode.START -> stringResource(R.string.onboarding_tab_start)
                OnboardingMode.JOIN -> stringResource(R.string.onboarding_tab_join)
                OnboardingMode.RECOVER -> stringResource(R.string.onboarding_tab_recover)
              },
            )
          }
        }
      }

      Spacer(Modifier.height(20.dp))

      when (mode) {
        OnboardingMode.START -> {
          OutlinedTextField(
            value = memberName,
            onValueChange = { memberName = it },
            label = { Text(stringResource(R.string.onboarding_your_name)) },
            placeholder = { Text(stringResource(R.string.onboarding_your_name_placeholder)) },
            singleLine = true,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(Modifier.height(14.dp))
          OutlinedTextField(
            value = householdName,
            onValueChange = { householdName = it },
            label = { Text(stringResource(R.string.onboarding_household_name)) },
            placeholder = { Text(stringResource(R.string.onboarding_household_name_placeholder)) },
            singleLine = true,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(Modifier.height(16.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
              Text(
                text = stringResource(R.string.onboarding_starter_chores),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = stringResource(R.string.onboarding_starter_chores_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = includeStarters,
              onCheckedChange = { includeStarters = it },
              enabled = !busy,
            )
          }
          Spacer(Modifier.height(22.dp))
          Button(
            onClick = {
              busy = true
              statusMessage = null
              scope.launch {
                val res = onCreateHousehold(memberName, householdName, includeStarters)
                busy = false
                res.onFailure { statusMessage = it.message ?: "Could not create household." }
              }
            },
            enabled = !busy && memberName.isNotBlank(),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            shape = RoundedCornerShape(26.dp),
          ) {
            if (busy) {
              CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            } else {
              Text(stringResource(R.string.onboarding_create_cta))
            }
          }
        }

        OnboardingMode.JOIN -> {
          OutlinedTextField(
            value = memberName,
            onValueChange = { memberName = it },
            label = { Text(stringResource(R.string.onboarding_your_name)) },
            placeholder = { Text(stringResource(R.string.onboarding_your_name_placeholder)) },
            singleLine = true,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(Modifier.height(14.dp))
          OutlinedButton(
            onClick = {
              val options = GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build()
              GmsBarcodeScanning.getClient(context, options)
                .startScan()
                .addOnSuccessListener { barcode ->
                  val raw = barcode.rawValue.orEmpty()
                  if (raw.isNotBlank()) {
                    inviteInput = raw
                    statusMessage = qrReadyMessage
                  }
                }
                .addOnFailureListener { e ->
                  statusMessage = e.message ?: "Scanner unavailable — paste the invite link below."
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
          ) {
            Text(stringResource(R.string.onboarding_scan_qr))
          }
          Spacer(Modifier.height(14.dp))
          OutlinedTextField(
            value = inviteInput,
            onValueChange = { inviteInput = it },
            label = { Text(stringResource(R.string.onboarding_invite_code_label)) },
            placeholder = { Text(stringResource(R.string.onboarding_invite_code_placeholder)) },
            singleLine = true,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(Modifier.height(22.dp))
          Button(
            onClick = {
              busy = true
              statusMessage = null
              scope.launch {
                val res = onJoinHousehold(memberName, inviteInput)
                busy = false
                res.onFailure { statusMessage = it.message ?: "Could not join household." }
              }
            },
            enabled = !busy && memberName.isNotBlank() && inviteInput.isNotBlank(),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            shape = RoundedCornerShape(26.dp),
          ) {
            if (busy) {
              CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            } else {
              Text(stringResource(R.string.onboarding_join_cta))
            }
          }
        }

        OnboardingMode.RECOVER -> {
          OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text(stringResource(R.string.onboarding_email_label)) },
            singleLine = true,
            enabled = !busy,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth(),
          )
          Spacer(Modifier.height(14.dp))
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
          Spacer(Modifier.height(22.dp))
          Button(
            onClick = {
              busy = true
              statusMessage = null
              scope.launch {
                val res = onRecoverEmail(email, password)
                busy = false
                res.onFailure { statusMessage = it.message ?: "Could not sign in." }
              }
            },
            enabled = !busy && email.isNotBlank() && password.length >= 6,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            shape = RoundedCornerShape(26.dp),
          ) {
            if (busy) {
              CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            } else {
              Text(stringResource(R.string.onboarding_recover_cta))
            }
          }
        }
      }

      if (statusMessage != null) {
        Spacer(Modifier.height(14.dp))
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .background(colors.warmNotice, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
          Text(
            text = statusMessage.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onWarmNotice,
          )
        }
      }

      Spacer(Modifier.height(28.dp))
      TextButton(
        onClick = { showHowItWorks = true },
        enabled = !busy,
        modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp),
      ) {
        Text(
          text = stringResource(R.string.household_how_it_works),
          color = MaterialTheme.colorScheme.primary,
        )
      }
      TextButton(
        onClick = onEnterLocalPreview,
        enabled = !busy,
        modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp),
      ) {
        Text(
          text = stringResource(R.string.onboarding_preview_cta),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }

  if (showHowItWorks) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { showHowItWorks = false },
      sheetState = sheetState,
      containerColor = MaterialTheme.colorScheme.surface,
    ) {
      HowTeilWorksSheetContent(onDismiss = { showHowItWorks = false })
    }
  }
}
