package app.teil.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.teil.R
import app.teil.domain.CapacityLevel
import app.teil.domain.ChoreKind
import app.teil.domain.CostReaction
import app.teil.domain.HouseholdAction
import app.teil.domain.HouseholdState
import app.teil.domain.Round
import app.teil.domain.RoundStatus
import app.teil.domain.SampleHousehold
import app.teil.domain.SensoryProfile
import app.teil.ui.components.CostReactionBanner
import app.teil.ui.components.CostReactionGlyph
import app.teil.ui.components.FlatPictogramRow
import app.teil.ui.components.PictogramTile
import app.teil.ui.components.QuietLevelGlyph
import app.teil.ui.components.SilverDividerBand
import app.teil.ui.components.TeilHeaderBand
import app.teil.ui.components.WeightDots
import app.teil.ui.components.pressScale
import app.teil.ui.components.rememberReduceMotion
import app.teil.ui.theme.TeilTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun NowScreen(
  state: HouseholdState,
  onCapacityClick: () -> Unit,
  onRoundClick: (Round) -> Unit,
  onOpenAllRounds: () -> Unit,
  onAction: (HouseholdAction) -> Unit,
  onOpenHowItWorks: (() -> Unit)? = null,
  availableUpdateVersion: String? = null,
  onViewUpdate: (() -> Unit)? = null,
  onDismissUpdateNotice: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val scrollState = rememberScrollState()
  val reduceMotion = rememberReduceMotion(state.sensoryProfile)

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .verticalScroll(scrollState),
  ) {
    TeilHeaderBand(
      title = stringResource(R.string.app_name),
      capacity = state.currentMember.capacity,
      onCapacityClick = onCapacityClick,
      members = state.members,
      tilt = state.tilt,
      sensoryProfile = state.sensoryProfile,
      showTilt = true,
      showBrandMark = true,
      onTiltClick = onOpenHowItWorks,
    )

    // Private post-completion cost reaction banner glides open smoothly
    val reactionTitle = state.pendingCostReactionRoundTitle
    AnimatedVisibility(
      visible = reactionTitle != null,
      enter = if (reduceMotion) fadeIn(tween(100)) else expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
      exit = if (reduceMotion) fadeOut(tween(100)) else shrinkVertically(tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(140)),
    ) {
      if (reactionTitle != null) {
        CostReactionBanner(
          roundTitle = reactionTitle,
          sensoryProfile = state.sensoryProfile,
          onSelect = { onAction(HouseholdAction.RecordCostReaction(it)) },
          onDismiss = { onAction(HouseholdAction.DismissCostReaction) },
        )
      }
    }

    if (state.householdPaused) {
      CalmStateBlock(
        title = stringResource(R.string.now_paused_title),
        body = stringResource(R.string.now_paused_body),
      )
    } else if (state.currentMember.capacity == CapacityLevel.PAUSED) {
      CalmStateBlock(
        title = stringResource(R.string.now_all_quiet_title),
        body = stringResource(R.string.capacity_paused_desc),
      )
    } else {
      val heroRound = state.nextUpRound
      if (heroRound == null) {
        CalmStateBlock(
          title = stringResource(R.string.now_all_quiet_title),
          body = stringResource(R.string.now_all_quiet_body),
        )
      } else {
        // Smooth shared-axis transition when Passing or completing swaps to the next round
        AnimatedContent(
          targetState = heroRound,
          contentKey = { it.id },
          transitionSpec = {
            if (reduceMotion) {
              EnterTransition.None togetherWith ExitTransition.None
            } else {
              (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 10 } + fadeIn(tween(180))) togetherWith
                (slideOutHorizontally(tween(160, easing = FastOutSlowInEasing)) { -it / 10 } + fadeOut(tween(120)))
            }
          },
          label = "nextUpSwap",
        ) { round ->
          NextUpHero(
            round = round,
            isClaimedByMe = round.status == RoundStatus.CLAIMED && round.claimedByMemberId == state.currentMemberId,
            sensoryProfile = state.sensoryProfile,
            onOpenDetail = { onRoundClick(round) },
            onClaim = { onAction(HouseholdAction.ClaimRound(round.id)) },
            onPass = { onAction(HouseholdAction.PassRound(round.id)) },
            onDone = { onAction(HouseholdAction.CompleteRound(round.id)) },
            onRelease = { onAction(HouseholdAction.ReleaseRound(round.id)) },
          )
        }
      }

      if (state.alsoReadyRounds.isNotEmpty()) {
        SilverDividerBand()

        Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
          state.alsoReadyRounds.forEachIndexed { index, round ->
            val claimerName = state.members.firstOrNull { it.id == round.claimedByMemberId }?.name
            val subtitle = when {
              claimerName != null -> stringResource(R.string.now_claimed_by, claimerName)
              else -> stringResource(R.string.now_minutes, round.chore.estimatedMinutes)
            }
            FlatPictogramRow(
              kind = round.chore.kind,
              pictogram = round.chore.pictogram,
              title = round.chore.name,
              subtitle = subtitle,
              onClick = { onRoundClick(round) },
              trailing = { WeightDots(weight = round.chore.weight) },
              sensoryProfile = state.sensoryProfile,
              showDivider = index < state.alsoReadyRounds.lastIndex,
            )
          }
        }

        if (state.allOpenRoundsCount > 3) {
          TextButton(
            onClick = onOpenAllRounds,
            modifier = Modifier
              .padding(start = 12.dp, end = 84.dp, top = 6.dp, bottom = 6.dp)
              .heightIn(min = 48.dp),
          ) {
            Text(
              text = stringResource(R.string.now_see_all_rounds, state.allOpenRoundsCount),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }
    }

    if (availableUpdateVersion != null && onViewUpdate != null) {
      Spacer(Modifier.height(12.dp))
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp)
          .background(TeilTheme.colors.cognitiveTint, RoundedCornerShape(12.dp))
          .padding(horizontal = 16.dp, vertical = 14.dp),
      ) {
        Text(
          text = stringResource(R.string.update_now_banner_title, availableUpdateVersion),
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TextButton(
            onClick = onViewUpdate,
            modifier = Modifier.heightIn(min = 48.dp),
          ) {
            Text(stringResource(R.string.update_now_banner_view))
          }
          if (onDismissUpdateNotice != null) {
            TextButton(
              onClick = onDismissUpdateNotice,
              modifier = Modifier.heightIn(min = 48.dp),
            ) {
              Text(
                text = stringResource(R.string.update_now_banner_later),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }

    // Generous clearance for the floating Log action button
    Spacer(Modifier.height(104.dp))
  }
}

@Composable
private fun NextUpHero(
  round: Round,
  isClaimedByMe: Boolean,
  sensoryProfile: SensoryProfile,
  onOpenDetail: () -> Unit,
  onClaim: () -> Unit,
  onPass: () -> Unit,
  onDone: () -> Unit,
  onRelease: () -> Unit,
) {
  val scope = rememberCoroutineScope()
  val haptic = LocalHapticFeedback.current
  var sweeping by remember { mutableStateOf(false) }
  val colors = TeilTheme.colors
  val reduceMotion = rememberReduceMotion(sensoryProfile)
  val sweepTint = if (round.chore.kind == ChoreKind.PHYSICAL) colors.physicalTint else colors.cognitiveTint
  val sweepProgress by animateFloatAsState(
    targetValue = if (sweeping) 1f else 0f,
    animationSpec = tween(
      durationMillis = if (reduceMotion) 100 else 280,
      easing = FastOutSlowInEasing,
    ),
    label = "heroCompletionSweep",
  )

  val primaryInteraction = remember { MutableInteractionSource() }
  val secondaryInteraction = remember { MutableInteractionSource() }

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .background(MaterialTheme.colorScheme.background)
      .drawBehind {
        if (sweepProgress > 0.01f) {
          val w = if (reduceMotion) size.width else size.width * sweepProgress
          val alpha = if (reduceMotion) sweepProgress else 1f
          drawRect(
            color = sweepTint.copy(alpha = alpha),
            size = Size(w, size.height),
          )
        }
      }
      .clickable(role = Role.Button, onClick = onOpenDetail),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp, vertical = 26.dp),
    ) {
      PictogramTile(
        kind = round.chore.kind,
        pictogram = round.chore.pictogram,
        size = 120.dp,
      )

      Spacer(Modifier.height(20.dp))

      // Heading speaks directly — zero eyebrow/kicker above it.
      Text(
        text = round.chore.name,
        style = MaterialTheme.typography.displaySmall,
        color = MaterialTheme.colorScheme.onBackground,
      )

      Spacer(Modifier.height(10.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        WeightDots(weight = round.chore.weight)
        val metaText = if (isClaimedByMe) {
          stringResource(R.string.now_claimed_meta, round.chore.estimatedMinutes)
        } else {
          stringResource(R.string.now_ready_meta, round.chore.estimatedMinutes, round.readySinceLabel)
        }
        Text(
          text = metaText,
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      // Visual-first personal cost cue instead of a long sentence
      if (!isClaimedByMe && round.chore.personalCost == CostReaction.EASY) {
        Spacer(Modifier.height(8.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          CostReactionGlyph(
            reaction = CostReaction.EASY,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            size = 16.dp,
          )
          Text(
            text = stringResource(R.string.now_cost_easy_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Spacer(Modifier.height(22.dp))

      AnimatedContent(
        targetState = isClaimedByMe,
        transitionSpec = {
          if (reduceMotion) {
            EnterTransition.None togetherWith ExitTransition.None
          } else {
            fadeIn(tween(150)) togetherWith fadeOut(tween(110))
          }
        },
        label = "heroActions",
      ) { claimed ->
        Row(
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (claimed) {
            Button(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                scope.launch {
                  sweeping = true
                  delay(if (reduceMotion) 110 else 290)
                  sweeping = false
                  onDone()
                }
              },
              interactionSource = primaryInteraction,
              modifier = Modifier
                .heightIn(min = 52.dp)
                .pressScale(primaryInteraction, reduceMotion),
              shape = RoundedCornerShape(26.dp),
              contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
            ) {
              Text(stringResource(R.string.now_done), style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
              onClick = if (round.steps.isNotEmpty()) onOpenDetail else onRelease,
              interactionSource = secondaryInteraction,
              modifier = Modifier
                .heightIn(min = 52.dp)
                .pressScale(secondaryInteraction, reduceMotion),
              shape = RoundedCornerShape(26.dp),
              border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
              contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
            ) {
              Text(
                text = if (round.steps.isNotEmpty()) stringResource(R.string.now_steps) else stringResource(R.string.now_release),
                style = MaterialTheme.typography.labelLarge,
              )
            }
          } else {
            Button(
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClaim()
              },
              interactionSource = primaryInteraction,
              modifier = Modifier
                .heightIn(min = 52.dp)
                .pressScale(primaryInteraction, reduceMotion),
              shape = RoundedCornerShape(26.dp),
              contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
            ) {
              Text(stringResource(R.string.now_claim), style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
              onClick = onPass,
              interactionSource = secondaryInteraction,
              modifier = Modifier
                .heightIn(min = 52.dp)
                .pressScale(secondaryInteraction, reduceMotion),
              shape = RoundedCornerShape(26.dp),
              border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
              contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
            ) {
              Text(stringResource(R.string.now_pass), style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CalmStateBlock(title: String, body: String) {
  val colors = TeilTheme.colors
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp, vertical = 40.dp),
  ) {
    QuietLevelGlyph(
      firstColor = colors.memberOrange,
      secondColor = colors.memberLilac,
      inkColor = MaterialTheme.colorScheme.onBackground,
    )
    Spacer(Modifier.height(16.dp))
    Text(
      text = title,
      style = MaterialTheme.typography.headlineLarge,
      color = MaterialTheme.colorScheme.onBackground,
    )
    Spacer(Modifier.height(6.dp))
    Text(
      text = body,
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Preview(name = "Now Light", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
fun NowScreenLightPreview() {
  TeilTheme(darkTheme = false) {
    NowScreen(
      state = SampleHousehold.initial,
      onCapacityClick = {},
      onRoundClick = {},
      onOpenAllRounds = {},
      onAction = {},
    )
  }
}

@Preview(name = "Now Dark", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
fun NowScreenDarkPreview() {
  TeilTheme(darkTheme = true) {
    NowScreen(
      state = SampleHousehold.initial,
      onCapacityClick = {},
      onRoundClick = {},
      onOpenAllRounds = {},
      onAction = {},
    )
  }
}
