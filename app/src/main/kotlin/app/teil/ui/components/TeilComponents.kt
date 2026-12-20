package app.teil.ui.components

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.teil.R
import app.teil.domain.CapacityLevel
import app.teil.domain.ChoreKind
import app.teil.domain.ChorePictogram
import app.teil.domain.CostReaction
import app.teil.domain.Member
import app.teil.domain.MemberColorSlot
import app.teil.domain.SensoryProfile
import app.teil.domain.TiltDirection
import app.teil.domain.TiltState
import app.teil.domain.WeightSize
import app.teil.ui.theme.PictogramTileShape
import app.teil.ui.theme.TeilTheme

/**
 * GPU-only press feedback (graphicsLayer scale, zero relayout) respecting reduced motion.
 */
fun Modifier.pressScale(
  interactionSource: MutableInteractionSource,
  reduceMotion: Boolean,
  pressedScale: Float = 0.97f,
): Modifier = composed {
  val pressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (pressed && !reduceMotion) pressedScale else 1f,
    animationSpec = tween(durationMillis = 90, easing = FastOutSlowInEasing),
    label = "pressScale",
  )
  graphicsLayer {
    scaleX = scale
    scaleY = scale
  }
}

@Composable
fun PictogramTile(
  kind: ChoreKind,
  pictogram: ChorePictogram,
  size: Dp,
  modifier: Modifier = Modifier,
) {
  val colors = TeilTheme.colors
  val bg = if (kind == ChoreKind.PHYSICAL) colors.physicalTile else colors.cognitiveTile
  val fg = if (kind == ChoreKind.PHYSICAL) colors.onPhysicalTile else colors.onCognitiveTile

  Box(
    modifier = modifier
      .size(size)
      .clip(PictogramTileShape)
      .background(bg),
    contentAlignment = Alignment.Center,
  ) {
    ChorePictogramGlyph(
      pictogram = pictogram,
      color = fg,
      modifier = Modifier.size(size * 0.72f),
    )
  }
}

/**
 * Muted pictogram plaque with a 45° diagonal slash for Hard Limits (visual "never suggested").
 */
@Composable
fun HardLimitPictogramTile(
  pictogram: ChorePictogram,
  size: Dp = 40.dp,
  modifier: Modifier = Modifier,
) {
  val bg = MaterialTheme.colorScheme.surfaceContainerHigh
  val fg = MaterialTheme.colorScheme.onSurfaceVariant
  val slashColor = MaterialTheme.colorScheme.onSurface

  Box(
    modifier = modifier
      .size(size)
      .clip(PictogramTileShape)
      .background(bg),
    contentAlignment = Alignment.Center,
  ) {
    ChorePictogramGlyph(
      pictogram = pictogram,
      color = fg.copy(alpha = 0.55f),
      modifier = Modifier.size(size * 0.70f),
    )
    Canvas(modifier = Modifier.matchParentSize()) {
      val inset = 5.dp.toPx()
      drawLine(
        color = slashColor,
        start = Offset(inset, this.size.height - inset),
        end = Offset(this.size.width - inset, inset),
        strokeWidth = 2.4.dp.toPx(),
        cap = StrokeCap.Square,
      )
    }
  }
}

@Composable
fun SilverDividerBand(modifier: Modifier = Modifier) {
  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(8.dp)
      .background(TeilTheme.colors.silverBand),
  )
}

@Composable
fun CapacityChip(
  level: CapacityLevel,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val label = when (level) {
    CapacityLevel.FULL -> stringResource(R.string.capacity_full)
    CapacityLevel.LOW -> stringResource(R.string.capacity_low)
    CapacityLevel.PAUSED -> stringResource(R.string.capacity_paused)
  }
  Surface(
    onClick = onClick,
    modifier = modifier.heightIn(min = 48.dp),
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      CapacityGlyph(level = level, color = MaterialTheme.colorScheme.onSurface, size = 16.dp)
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

/**
 * Teil's Munich '72 4dp-cornered brand plaque housing the 0°/45° ≈ logo mark.
 */
@Composable
fun TeilLogoPlaque(
  size: Dp = 30.dp,
  containerColor: Color = TeilTheme.colors.onSkyBand,
  glyphColor: Color = MaterialTheme.colorScheme.surface,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .size(size)
      .clip(PictogramTileShape)
      .background(containerColor),
    contentAlignment = Alignment.Center,
  ) {
    TeilLogoGlyph(
      color = glyphColor,
      modifier = Modifier.size(size * 0.78f),
    )
  }
}

/**
 * Edge-to-edge Munich '72 sky-blue header band carrying app title,
 * capacity selector, and the soft, non-numeric household tilt band.
 */
@Composable
fun TeilHeaderBand(
  title: String,
  capacity: CapacityLevel,
  onCapacityClick: () -> Unit,
  members: List<Member>,
  tilt: TiltState,
  sensoryProfile: SensoryProfile,
  showTilt: Boolean = true,
  showBrandMark: Boolean = false,
  onTiltClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val colors = TeilTheme.colors
  Column(
    modifier = modifier
      .fillMaxWidth()
      .background(colors.skyBand)
      .statusBarsPadding()
      .padding(horizontal = 20.dp, vertical = 14.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (showBrandMark) {
          TeilLogoPlaque(size = 30.dp)
        }
        Text(
          text = title,
          style = MaterialTheme.typography.headlineMedium,
          color = colors.onSkyBand,
        )
      }
      CapacityChip(level = capacity, onClick = onCapacityClick)
    }

    if (showTilt && members.size >= 2) {
      Spacer(Modifier.height(14.dp))
      TiltBand(
        firstMember = members[0],
        secondMember = members[1],
        tilt = tilt,
        onSkyBand = true,
        sensoryProfile = sensoryProfile,
        onClick = onTiltClick,
      )
    }
  }
}

@Composable
fun rememberReduceMotion(sensoryProfile: SensoryProfile): Boolean {
  val context = LocalContext.current
  val systemDisabled = remember(context) {
    runCatching {
      Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }.getOrDefault(false)
  }
  return systemDisabled || sensoryProfile == SensoryProfile.CALM
}

/**
 * Two adjoining Munich '72 colour bands showing household tilt softly without numbers.
 * Framed cleanly against the sky header band with an external centre equilibrium tick.
 */
@Composable
fun TiltBand(
  firstMember: Member,
  secondMember: Member,
  tilt: TiltState,
  onSkyBand: Boolean,
  sensoryProfile: SensoryProfile,
  onClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val colors = TeilTheme.colors
  val textColor = if (onSkyBand) colors.onSkyBand else MaterialTheme.colorScheme.onSurface
  val frameColor = MaterialTheme.colorScheme.surface
  val firstColor = memberColor(firstMember.colorSlot)
  val secondColor = memberColor(secondMember.colorSlot)

  val reduceMotion = rememberReduceMotion(sensoryProfile)
  val duration = if (reduceMotion) 0 else 280
  val animatedFirst by animateFloatAsState(
    targetValue = tilt.firstFraction,
    animationSpec = tween(durationMillis = duration, easing = FastOutSlowInEasing),
    label = "tiltBand",
  )

  val statusText = when (tilt.direction) {
    TiltDirection.LEVEL -> stringResource(R.string.tilt_level)
    TiltDirection.TOWARD_FIRST, TiltDirection.TOWARD_SECOND ->
      stringResource(R.string.tilt_leaning, tilt.leaningMemberName.orEmpty())
  }
  val a11yDesc = when (tilt.direction) {
    TiltDirection.LEVEL -> stringResource(R.string.tilt_a11y_level)
    TiltDirection.TOWARD_FIRST, TiltDirection.TOWARD_SECOND ->
      stringResource(R.string.tilt_a11y_leaning, tilt.leaningMemberName.orEmpty())
  }
  val clickLabel = stringResource(R.string.tilt_a11y_help_action)

  Column(
    modifier = modifier
      .fillMaxWidth()
      .then(
        if (onClick != null) {
          Modifier.clickable(role = Role.Button, onClickLabel = clickLabel, onClick = onClick)
        } else {
          Modifier
        },
      )
      .semantics(mergeDescendants = true) { contentDescription = a11yDesc },
  ) {
    // Crisp Munich '72 adjoining colour bands framed cleanly against the sky band
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(16.dp)
        .border(1.5.dp, frameColor)
        .padding(1.5.dp),
    ) {
      Row(modifier = Modifier.matchParentSize()) {
        Box(
          modifier = Modifier
            .weight(animatedFirst.coerceAtLeast(0.15f))
            .height(13.dp)
            .background(firstColor),
        )
        Box(
          modifier = Modifier
            .weight((1f - animatedFirst).coerceAtLeast(0.15f))
            .height(13.dp)
            .background(secondColor),
        )
      }
    }

    // Subtle centre equilibrium notch tucked cleanly beneath the band
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(6.dp),
      contentAlignment = Alignment.TopCenter,
    ) {
      Box(
        modifier = Modifier
          .width(2.dp)
          .height(5.dp)
          .background(textColor.copy(alpha = 0.7f)),
      )
    }

    Spacer(Modifier.height(4.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      MemberTag(name = firstMember.name, color = firstColor, textColor = textColor, frameColor = frameColor)
      Text(
        text = statusText,
        style = MaterialTheme.typography.labelLarge,
        color = textColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
      )
      MemberTag(name = secondMember.name, color = secondColor, textColor = textColor, frameColor = frameColor, dotAfter = true)
    }
  }
}

@Composable
private fun MemberTag(
  name: String,
  color: Color,
  textColor: Color,
  frameColor: Color,
  dotAfter: Boolean = false,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    if (!dotAfter) {
      Box(Modifier.size(12.dp).background(color).border(1.dp, frameColor))
    }
    Text(
      text = name,
      style = MaterialTheme.typography.labelLarge,
      color = textColor,
      maxLines = 1,
    )
    if (dotAfter) {
      Box(Modifier.size(12.dp).background(color).border(1.dp, frameColor))
    }
  }
}

@Composable
fun memberColor(slot: MemberColorSlot): Color {
  val colors = TeilTheme.colors
  return when (slot) {
    MemberColorSlot.ORANGE -> colors.memberOrange
    MemberColorSlot.LILAC -> colors.memberLilac
  }
}

/**
 * Geometric weight dots (1..3) — conveys household-agreed chore weight
 * without numeric points or scoreboard feel.
 */
@Composable
fun WeightDots(
  weight: WeightSize,
  color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
  modifier: Modifier = Modifier,
) {
  val desc = when (weight) {
    WeightSize.SMALL -> stringResource(R.string.round_weight_small)
    WeightSize.MEDIUM -> stringResource(R.string.round_weight_medium)
    WeightSize.LARGE -> stringResource(R.string.round_weight_large)
  }
  Canvas(
    modifier = modifier
      .size(width = 34.dp, height = 10.dp)
      .semantics { contentDescription = desc },
  ) {
    val r = 3.5.dp.toPx()
    val gap = 12.dp.toPx()
    val cy = size.height / 2f
    for (i in 0 until 3) {
      val cx = r + i * gap
      if (i < weight.units) {
        drawCircle(color = color, radius = r, center = Offset(cx, cy))
      } else {
        drawCircle(color = color, radius = r - 0.75.dp.toPx(), center = Offset(cx, cy), style = Stroke(width = 1.5.dp.toPx()))
      }
    }
  }
}

/**
 * Signature flat Munich '72 row for rounds and contributions — zero cards, crisp hairline rules.
 * Supports sweeping colour band feedback on completion in Balanced/Lively profiles,
 * or calm crossfade in Calm profile.
 */
@Composable
fun FlatPictogramRow(
  kind: ChoreKind,
  pictogram: ChorePictogram,
  title: String,
  subtitle: String,
  onClick: (() -> Unit)? = null,
  trailing: (@Composable () -> Unit)? = null,
  sweepCompleted: Boolean = false,
  sensoryProfile: SensoryProfile = SensoryProfile.CALM,
  showDivider: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val colors = TeilTheme.colors
  val reduceMotion = rememberReduceMotion(sensoryProfile)
  val sweepColor = if (kind == ChoreKind.PHYSICAL) colors.physicalTint else colors.cognitiveTint
  val sweepFraction by animateFloatAsState(
    targetValue = if (sweepCompleted) 1f else 0f,
    animationSpec = tween(
      durationMillis = if (reduceMotion) 120 else 320,
      easing = FastOutSlowInEasing,
    ),
    label = "rowSweep",
  )

  Column(modifier = modifier.fillMaxWidth()) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .drawBehind {
          if (sweepFraction > 0.01f) {
            val w = if (reduceMotion) size.width else size.width * sweepFraction
            val alpha = if (reduceMotion) sweepFraction else 1f
            drawRect(
              color = sweepColor.copy(alpha = alpha),
              size = Size(w, size.height),
            )
          }
        }
        .then(
          if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
        ),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 72.dp)
          .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        PictogramTile(kind = kind, pictogram = pictogram, size = 44.dp)
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (trailing != null) {
          trailing()
        }
      }
    }
    if (showDivider) {
      HorizontalDivider(
        modifier = Modifier.padding(horizontal = 20.dp),
        thickness = 1.dp,
        color = colors.hairline,
      )
    }
  }
}

/**
 * Post-completion private cost reaction bar (PRD decision 13, ADR-0001).
 */
@Composable
fun CostReactionBanner(
  roundTitle: String,
  sensoryProfile: SensoryProfile,
  onSelect: (CostReaction) -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = TeilTheme.colors
  val reduceMotion = rememberReduceMotion(sensoryProfile)
  Column(
    modifier = modifier
      .fillMaxWidth()
      .background(colors.cognitiveTint)
      .padding(horizontal = 20.dp, vertical = 16.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = stringResource(R.string.reaction_prompt, roundTitle),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.weight(1f).padding(end = 8.dp),
      )
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
          .clip(RoundedCornerShape(12.dp))
          .background(MaterialTheme.colorScheme.surface)
          .padding(horizontal = 8.dp, vertical = 4.dp),
      ) {
        LockGlyph(color = MaterialTheme.colorScheme.onSurfaceVariant, size = 12.dp)
        Text(
          text = stringResource(R.string.reaction_private),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    Spacer(Modifier.height(4.dp))
    Text(
      text = stringResource(R.string.reaction_hint),
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(12.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      ReactionButton(
        reaction = CostReaction.EASY,
        label = stringResource(R.string.reaction_easy),
        reduceMotion = reduceMotion,
        onClick = { onSelect(CostReaction.EASY) },
        modifier = Modifier.weight(1f),
      )
      ReactionButton(
        reaction = CostReaction.OKAY,
        label = stringResource(R.string.reaction_okay),
        reduceMotion = reduceMotion,
        onClick = { onSelect(CostReaction.OKAY) },
        modifier = Modifier.weight(1f),
      )
      ReactionButton(
        reaction = CostReaction.DRAINING,
        label = stringResource(R.string.reaction_draining),
        reduceMotion = reduceMotion,
        onClick = { onSelect(CostReaction.DRAINING) },
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun ReactionButton(
  reaction: CostReaction,
  label: String,
  reduceMotion: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val interactionSource = remember { MutableInteractionSource() }
  Surface(
    onClick = onClick,
    interactionSource = interactionSource,
    modifier = modifier
      .heightIn(min = 52.dp)
      .pressScale(interactionSource, reduceMotion),
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, TeilTheme.colors.hairline),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      CostReactionGlyph(reaction = reaction, color = MaterialTheme.colorScheme.onSurface, size = 20.dp)
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun CalmAnimatedSwitch(
  targetState: Any?,
  sensoryProfile: SensoryProfile,
  content: @Composable (Any?) -> Unit,
) {
  val reduceMotion = rememberReduceMotion(sensoryProfile)
  val duration = if (reduceMotion) 0 else 200
  AnimatedContent(
    targetState = targetState,
    transitionSpec = {
      fadeIn(tween(duration)) togetherWith fadeOut(tween(duration))
    },
    label = "calmSwitch",
  ) { state ->
    content(state)
  }
}
