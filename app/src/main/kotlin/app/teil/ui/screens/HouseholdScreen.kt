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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.teil.R
import app.teil.data.SyncStatus
import app.teil.domain.AppUpdateManifest
import app.teil.domain.AppUpdateValidator
import app.teil.domain.CapacityLevel
import app.teil.domain.HouseholdAction
import app.teil.domain.HouseholdState
import app.teil.domain.SampleHousehold
import app.teil.domain.SensoryProfile
import app.teil.update.AppUpdateUiState
import app.teil.ui.components.CapacityGlyph
import app.teil.ui.components.HardLimitPictogramTile
import app.teil.ui.components.SilverDividerBand
import app.teil.ui.components.TeilHeaderBand
import app.teil.ui.components.memberColor
import app.teil.ui.theme.TeilTheme

@Composable
fun HouseholdScreen(
  state: HouseholdState,
  onCapacityClick: () -> Unit,
  onOpenCheckIn: () -> Unit,
  onAction: (HouseholdAction) -> Unit,
  syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
  linkedEmail: String? = null,
  isLocalDemo: Boolean = false,
  onInvitePartner: (() -> Unit)? = null,
  onEditHardLimits: (() -> Unit)? = null,
  onLinkEmail: (() -> Unit)? = null,
  onExportJson: (() -> Unit)? = null,
  onExitPreview: (() -> Unit)? = null,
  onLeaveHousehold: (suspend () -> Result<Unit>)? = null,
  onLeaveError: ((String) -> Unit)? = null,
  onOpenHowItWorks: (() -> Unit)? = null,
  installedVersionLabel: String? = null,
  updateState: AppUpdateUiState = AppUpdateUiState.Idle,
  onCheckUpdates: (() -> Unit)? = null,
  onDownloadUpdate: ((AppUpdateManifest) -> Unit)? = null,
  onInstallUpdate: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val colors = TeilTheme.colors
  val partnerName = state.otherMembers.firstOrNull()?.name ?: "your household"
  val scope = rememberCoroutineScope()
  var showExitPreviewDialog by remember { mutableStateOf(false) }
  var showLeaveDialog by remember { mutableStateOf(false) }
  var isLeaving by remember { mutableStateOf(false) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .verticalScroll(rememberScrollState()),
  ) {
    TeilHeaderBand(
      title = stringResource(R.string.household_title),
      capacity = state.currentMember.capacity,
      onCapacityClick = onCapacityClick,
      members = state.members,
      tilt = state.tilt,
      sensoryProfile = state.sensoryProfile,
      showTilt = false,
    )

    // Members & visual baseline share bar
    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.household_members_heading),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = stringResource(R.string.household_equal_share),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (state.members.size >= 2) {
        Spacer(Modifier.height(12.dp))
        Row(
          modifier = Modifier.fillMaxWidth().height(10.dp),
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          state.members.forEach { member ->
            Box(
              modifier = Modifier
                .weight(member.agreedShare.coerceAtLeast(0.1f))
                .height(10.dp)
                .background(memberColor(member.colorSlot)),
            )
          }
        }
      }

      Spacer(Modifier.height(12.dp))
      state.members.forEachIndexed { idx, member ->
        val capShort = when (member.capacity) {
          CapacityLevel.FULL -> stringResource(R.string.capacity_short_full)
          CapacityLevel.LOW -> stringResource(R.string.capacity_short_low)
          CapacityLevel.PAUSED -> stringResource(R.string.capacity_short_paused)
        }
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier = Modifier
              .size(20.dp)
              .background(memberColor(member.colorSlot)),
          )
          Text(
            text = member.name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            CapacityGlyph(level = member.capacity, color = MaterialTheme.colorScheme.onSurfaceVariant, size = 14.dp)
            Text(
              text = capShort,
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        if (idx < state.members.lastIndex) {
          HorizontalDivider(color = colors.hairline)
        }
      }

      if (onInvitePartner != null && !state.householdId.isNullOrBlank() && !state.inviteCode.isNullOrBlank()) {
        Spacer(Modifier.height(14.dp))
        if (state.members.size < 2) {
          Text(
            text = stringResource(R.string.household_waiting_partner),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(10.dp))
          Button(
            onClick = onInvitePartner,
            modifier = Modifier.heightIn(min = 48.dp),
            shape = RoundedCornerShape(24.dp),
          ) {
            Text(stringResource(R.string.household_invite_partner))
          }
        } else {
          OutlinedButton(
            onClick = onInvitePartner,
            modifier = Modifier.heightIn(min = 48.dp),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
          ) {
            Text(stringResource(R.string.household_invite_partner))
          }
        }
      }
    }

    SilverDividerBand()

    // Pending async proposals (ADR-0006: steps, weights, shares, intervals)
    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
      Text(
        text = stringResource(R.string.household_proposals_heading),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = stringResource(R.string.household_proposals_desc),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(Modifier.height(10.dp))
      if (state.proposals.isEmpty()) {
        Text(
          text = stringResource(R.string.household_proposals_empty),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        state.proposals.forEachIndexed { idx, proposal ->
          Column(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
            Text(
              text = proposal.title,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text = proposal.summary,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text = stringResource(R.string.household_proposal_expires, proposal.expiresInDays),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            val isOwnProposal = proposal.proposedByMemberId == state.currentMemberId
            if (isOwnProposal) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Text(
                  text = stringResource(R.string.household_proposal_waiting, partnerName),
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                  onClick = { onAction(HouseholdAction.ResolveProposal(proposal.id, agree = false)) },
                  modifier = Modifier.heightIn(min = 48.dp),
                  shape = RoundedCornerShape(24.dp),
                  border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                ) {
                  Text(stringResource(R.string.household_proposal_withdraw))
                }
              }
            } else {
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                  onClick = { onAction(HouseholdAction.ResolveProposal(proposal.id, agree = true)) },
                  modifier = Modifier.heightIn(min = 48.dp),
                  shape = RoundedCornerShape(24.dp),
                ) {
                  Text(stringResource(R.string.household_proposal_agree))
                }
                OutlinedButton(
                  onClick = { onAction(HouseholdAction.ResolveProposal(proposal.id, agree = false)) },
                  modifier = Modifier.heightIn(min = 48.dp),
                  shape = RoundedCornerShape(24.dp),
                  border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                ) {
                  Text(stringResource(R.string.household_proposal_quiet))
                }
              }
            }
          }
          if (idx < state.proposals.lastIndex) {
            HorizontalDivider(color = colors.hairline)
          }
        }
      }
    }

    SilverDividerBand()

    // Visible Hard Limits shown visually via slashed pictogram plaques (ADR-0001)
    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.household_hard_limits_heading),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )
        if (onEditHardLimits != null) {
          TextButton(onClick = onEditHardLimits, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(stringResource(R.string.household_hard_limits_edit))
          }
        }
      }
      Text(
        text = stringResource(R.string.household_hard_limits_note),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(Modifier.height(12.dp))
      val anyLimits = state.members.any { m -> state.chores.any { it.id in m.hardLimitChoreIds } }
      if (!anyLimits) {
        Text(
          text = stringResource(R.string.household_hard_limits_empty),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      state.members.forEach { member ->
        val limitChores = state.chores.filter { it.id in member.hardLimitChoreIds }
        limitChores.forEach { chore ->
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            HardLimitPictogramTile(pictogram = chore.pictogram, size = 40.dp)
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = chore.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Box(Modifier.size(10.dp).background(memberColor(member.colorSlot)))
                Text(
                  text = member.name,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }

    // Fortnightly Check-in band with compact visual step pills instead of a long summary sentence
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(colors.cognitiveTint)
        .padding(horizontal = 20.dp, vertical = 20.dp),
    ) {
      Text(
        text = stringResource(R.string.household_checkin_heading),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Spacer(Modifier.height(10.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
          R.string.household_checkin_pill_1,
          R.string.household_checkin_pill_2,
          R.string.household_checkin_pill_3,
        ).forEach { res ->
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(14.dp))
              .background(MaterialTheme.colorScheme.surface)
              .padding(horizontal = 12.dp, vertical = 6.dp),
          ) {
            Text(
              text = stringResource(res),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
      Spacer(Modifier.height(14.dp))
      Button(
        onClick = onOpenCheckIn,
        modifier = Modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(24.dp),
      ) {
        Text(stringResource(R.string.household_checkin_start))
      }
    }

    // Sensory profile + Household pause
    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
      Text(
        text = stringResource(R.string.household_sensory_heading),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = stringResource(R.string.household_sensory_desc),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(Modifier.height(10.dp))
      val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = colors.navIndicator,
        selectedLabelColor = colors.onNavIndicator,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
          selected = state.sensoryProfile == SensoryProfile.CALM,
          onClick = { onAction(HouseholdAction.SetSensoryProfile(SensoryProfile.CALM)) },
          label = { Text(stringResource(R.string.household_sensory_calm)) },
          colors = chipColors,
          modifier = Modifier.heightIn(min = 48.dp),
        )
        FilterChip(
          selected = state.sensoryProfile == SensoryProfile.BALANCED,
          onClick = { onAction(HouseholdAction.SetSensoryProfile(SensoryProfile.BALANCED)) },
          label = { Text(stringResource(R.string.household_sensory_balanced)) },
          colors = chipColors,
          modifier = Modifier.heightIn(min = 48.dp),
        )
        FilterChip(
          selected = state.sensoryProfile == SensoryProfile.LIVELY,
          onClick = { onAction(HouseholdAction.SetSensoryProfile(SensoryProfile.LIVELY)) },
          label = { Text(stringResource(R.string.household_sensory_lively)) },
          colors = chipColors,
          modifier = Modifier.heightIn(min = 48.dp),
        )
      }

      Spacer(Modifier.height(18.dp))
      HorizontalDivider(color = colors.hairline)
      Spacer(Modifier.height(14.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
          Text(
            text = stringResource(R.string.household_pause_label),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = stringResource(R.string.household_pause_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Spacer(Modifier.width(4.dp))
        Switch(
          checked = state.householdPaused,
          onCheckedChange = { onAction(HouseholdAction.SetHouseholdPaused(it)) },
        )
      }

      if (onLinkEmail != null || onExportJson != null) {
        Spacer(Modifier.height(18.dp))
        HorizontalDivider(color = colors.hairline)
        Spacer(Modifier.height(18.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.household_backup_heading),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = when (syncStatus) {
              SyncStatus.SYNCED -> stringResource(R.string.household_sync_synced)
              SyncStatus.OFFLINE_CACHED -> stringResource(R.string.household_sync_offline)
              SyncStatus.CONNECTING -> stringResource(R.string.household_sync_connecting)
              SyncStatus.LOCAL_ONLY -> stringResource(R.string.household_sync_local)
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Spacer(Modifier.height(12.dp))

        if (linkedEmail != null) {
          Text(
            text = stringResource(R.string.household_email_linked, linkedEmail),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(10.dp))
        } else if (onLinkEmail != null && syncStatus != SyncStatus.LOCAL_ONLY) {
          OutlinedButton(
            onClick = onLinkEmail,
            modifier = Modifier.heightIn(min = 48.dp),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
          ) {
            Text(stringResource(R.string.household_link_email))
          }
          Spacer(Modifier.height(10.dp))
        }

        if (onExportJson != null) {
          TextButton(
            onClick = onExportJson,
            modifier = Modifier.heightIn(min = 48.dp),
          ) {
            Text(stringResource(R.string.household_export_json))
          }
        }
      }

      if (onCheckUpdates != null) {
        Spacer(Modifier.height(18.dp))
        HorizontalDivider(color = colors.hairline)
        Spacer(Modifier.height(18.dp))

        Text(
          text = stringResource(R.string.update_section_heading),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )
        if (!installedVersionLabel.isNullOrBlank()) {
          Spacer(Modifier.height(4.dp))
          Text(
            text = installedVersionLabel,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Spacer(Modifier.height(12.dp))

        when (val current = updateState) {
          AppUpdateUiState.Idle -> {
            OutlinedButton(
              onClick = onCheckUpdates,
              modifier = Modifier.heightIn(min = 48.dp),
              shape = RoundedCornerShape(24.dp),
              border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
            ) {
              Text(stringResource(R.string.update_check_cta))
            }
          }

          AppUpdateUiState.UpToDate -> {
            Text(
              text = stringResource(R.string.update_up_to_date),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
              onClick = onCheckUpdates,
              modifier = Modifier.heightIn(min = 48.dp),
              shape = RoundedCornerShape(24.dp),
              border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
            ) {
              Text(stringResource(R.string.update_check_cta))
            }
          }

          AppUpdateUiState.Checking -> {
            Text(
              text = stringResource(R.string.update_checking),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
          }

          is AppUpdateUiState.Available -> {
            val sizeText = AppUpdateValidator.formatSizeMb(current.manifest.sizeBytes)
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .background(colors.cognitiveTint, RoundedCornerShape(12.dp))
                .padding(16.dp),
            ) {
              Text(
                text = stringResource(R.string.update_available_title, current.manifest.versionName),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              if (sizeText.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                  text = stringResource(R.string.update_available_with_size, current.manifest.versionName, sizeText),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (current.manifest.notes.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                  text = current.manifest.notes,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(Modifier.height(12.dp))
              Button(
                onClick = { onDownloadUpdate?.invoke(current.manifest) },
                enabled = onDownloadUpdate != null,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(24.dp),
              ) {
                Text(stringResource(R.string.update_download_cta))
              }
            }
          }

          is AppUpdateUiState.Downloading -> {
            val pct = current.progress?.let { (it * 100f).toInt().coerceIn(0, 100) }
            Text(
              text = if (pct != null) {
                stringResource(R.string.update_downloading_percent, pct)
              } else {
                stringResource(R.string.update_downloading)
              },
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            if (current.progress != null) {
              LinearProgressIndicator(
                progress = { current.progress },
                modifier = Modifier.fillMaxWidth(),
              )
            } else {
              LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
          }

          is AppUpdateUiState.ReadyToInstall -> {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .background(colors.physicalTint, RoundedCornerShape(12.dp))
                .padding(16.dp),
            ) {
              Text(
                text = stringResource(R.string.update_ready_title, current.manifest.versionName),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              if (current.needsInstallPermission) {
                Spacer(Modifier.height(4.dp))
                Text(
                  text = stringResource(R.string.update_permission_hint),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(Modifier.height(12.dp))
              Button(
                onClick = { onInstallUpdate?.invoke() },
                enabled = onInstallUpdate != null,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(24.dp),
              ) {
                Text(
                  stringResource(
                    if (current.needsInstallPermission) R.string.update_allow_install_cta
                    else R.string.update_install_cta,
                  ),
                )
              }
            }
          }

          is AppUpdateUiState.Failed -> {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .background(colors.warmNotice, RoundedCornerShape(12.dp))
                .padding(16.dp),
            ) {
              Text(
                text = current.message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onWarmNotice,
              )
              Spacer(Modifier.height(10.dp))
              OutlinedButton(
                onClick = {
                  val retry = current.retryManifest
                  if (retry != null && onDownloadUpdate != null) {
                    onDownloadUpdate(retry)
                  } else {
                    onCheckUpdates()
                  }
                },
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.5.dp, colors.onWarmNotice),
              ) {
                Text(stringResource(R.string.update_retry_cta), color = colors.onWarmNotice)
              }
            }
          }
        }
      }

      if (onOpenHowItWorks != null) {
        Spacer(Modifier.height(18.dp))
        HorizontalDivider(color = colors.hairline)
        Spacer(Modifier.height(18.dp))
        OutlinedButton(
          onClick = onOpenHowItWorks,
          modifier = Modifier.heightIn(min = 48.dp),
          shape = RoundedCornerShape(24.dp),
          border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
        ) {
          Text(stringResource(R.string.household_how_it_works))
        }
      }

      if ((isLocalDemo && onExitPreview != null) || (!isLocalDemo && onLeaveHousehold != null)) {
        Spacer(Modifier.height(18.dp))
        HorizontalDivider(color = colors.hairline)
        Spacer(Modifier.height(18.dp))

        Text(
          text = stringResource(R.string.household_account_heading),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(12.dp))

        if (isLocalDemo && onExitPreview != null) {
          Button(
            onClick = { showExitPreviewDialog = true },
            modifier = Modifier.heightIn(min = 48.dp),
            shape = RoundedCornerShape(24.dp),
          ) {
            Text(stringResource(R.string.household_exit_preview))
          }
        } else if (onLeaveHousehold != null) {
          OutlinedButton(
            onClick = { showLeaveDialog = true },
            enabled = !isLeaving,
            modifier = Modifier.heightIn(min = 48.dp),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
          ) {
            Text(stringResource(R.string.household_leave))
          }
        }
      }
    }

    Spacer(Modifier.height(96.dp))
  }

  if (showExitPreviewDialog && onExitPreview != null) {
    AlertDialog(
      onDismissRequest = { showExitPreviewDialog = false },
      title = { Text(stringResource(R.string.household_exit_preview_title)) },
      text = { Text(stringResource(R.string.household_exit_preview_body)) },
      confirmButton = {
        TextButton(
          onClick = {
            showExitPreviewDialog = false
            onExitPreview()
          },
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Text(stringResource(R.string.household_exit_preview_confirm))
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showExitPreviewDialog = false },
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Text(stringResource(R.string.action_cancel))
        }
      },
    )
  }

  if (showLeaveDialog && onLeaveHousehold != null) {
    AlertDialog(
      onDismissRequest = { if (!isLeaving) showLeaveDialog = false },
      title = { Text(stringResource(R.string.household_leave_title)) },
      text = {
        Text(
          stringResource(
            if (state.members.size <= 1) R.string.household_leave_body_solo
            else R.string.household_leave_body_multi,
          ),
        )
      },
      confirmButton = {
        TextButton(
          enabled = !isLeaving,
          onClick = {
            showLeaveDialog = false
            isLeaving = true
            scope.launch {
              onLeaveHousehold()
                .onFailure { err ->
                  isLeaving = false
                  onLeaveError?.invoke(err.message ?: "Could not leave household.")
                }
            }
          },
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Text(stringResource(R.string.household_leave_confirm))
        }
      },
      dismissButton = {
        TextButton(
          enabled = !isLeaving,
          onClick = { showLeaveDialog = false },
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Text(stringResource(R.string.action_cancel))
        }
      },
    )
  }
}

@Preview(name = "Household Light", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
fun HouseholdScreenPreview() {
  TeilTheme(darkTheme = false) {
    HouseholdScreen(
      state = SampleHousehold.initial,
      onCapacityClick = {},
      onOpenCheckIn = {},
      onAction = {},
    )
  }
}
