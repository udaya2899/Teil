package app.teil.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.teil.R
import app.teil.domain.CapacityLevel
import app.teil.domain.ChorePictogram
import app.teil.domain.CostReaction

/**
 * Renders the Munich '72 0°/45° "approximately equal" (≈) brand mark tinted to the active theme.
 */
@Composable
fun TeilLogoGlyph(
  color: Color,
  modifier: Modifier = Modifier,
) {
  Image(
    painter = painterResource(id = R.drawable.teil_logo),
    contentDescription = null,
    colorFilter = ColorFilter.tint(color),
    modifier = modifier,
  )
}

/**
 * Renders any Munich '72 chore pictogram from the single-source VectorDrawable
 * resources shared between Compose and Glance, tinted to the active theme.
 */
@Composable
fun ChorePictogramGlyph(
  pictogram: ChorePictogram,
  color: Color,
  modifier: Modifier = Modifier,
) {
  Image(
    painter = painterResource(id = pictogram.drawableRes()),
    contentDescription = null,
    colorFilter = ColorFilter.tint(color),
    modifier = modifier,
  )
}

/**
 * Geometric cost reaction glyphs (replacing raw system emoji per craft floor).
 */
@Composable
fun CostReactionGlyph(
  reaction: CostReaction,
  color: Color,
  size: Dp = 24.dp,
) {
  Canvas(modifier = Modifier.size(size)) {
    val u = this.size.minDimension / 24f
    val stroke = Stroke(width = 2.2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawCircle(color = color, radius = 10f * u, center = Offset(12f * u, 12f * u), style = stroke)
    drawCircle(color = color, radius = 1.4f * u, center = Offset(8.5f * u, 9.5f * u))
    drawCircle(color = color, radius = 1.4f * u, center = Offset(15.5f * u, 9.5f * u))
    when (reaction) {
      CostReaction.EASY -> {
        val smile = Path().apply {
          moveTo(8f * u, 14.5f * u)
          quadraticTo(12f * u, 18.2f * u, 16f * u, 14.5f * u)
        }
        drawPath(smile, color = color, style = stroke)
      }
      CostReaction.OKAY -> {
        drawLine(
          color = color,
          start = Offset(8.5f * u, 15.5f * u),
          end = Offset(15.5f * u, 15.5f * u),
          strokeWidth = 2.2f * u,
          cap = StrokeCap.Round,
        )
      }
      CostReaction.DRAINING -> {
        val wave = Path().apply {
          moveTo(8f * u, 16.8f * u)
          quadraticTo(12f * u, 13.5f * u, 16f * u, 16.8f * u)
        }
        drawPath(wave, color = color, style = stroke)
      }
    }
  }
}

/**
 * Capacity indicator glyph using shape as well as colour.
 */
@Composable
fun CapacityGlyph(
  level: CapacityLevel,
  color: Color,
  size: Dp = 16.dp,
) {
  Canvas(modifier = Modifier.size(size)) {
    val u = this.size.minDimension / 16f
    when (level) {
      CapacityLevel.FULL -> {
        drawCircle(color = color, radius = 6f * u, center = Offset(8f * u, 8f * u))
      }
      CapacityLevel.LOW -> {
        drawCircle(
          color = color,
          radius = 6f * u,
          center = Offset(8f * u, 8f * u),
          style = Stroke(width = 2f * u),
        )
        drawArc(
          color = color,
          startAngle = 90f,
          sweepAngle = 180f,
          useCenter = true,
          topLeft = Offset(2f * u, 2f * u),
          size = Size(12f * u, 12f * u),
        )
      }
      CapacityLevel.PAUSED -> {
        drawRect(color = color, topLeft = Offset(3.5f * u, 3f * u), size = Size(3.2f * u, 10f * u))
        drawRect(color = color, topLeft = Offset(9.3f * u, 3f * u), size = Size(3.2f * u, 10f * u))
      }
    }
  }
}

enum class TeilNavIcon {
  NOW,
  ROUNDS,
  LEDGER,
  HOUSEHOLD,
}

@Composable
fun NavDestinationGlyph(
  icon: TeilNavIcon,
  color: Color,
  filled: Boolean,
  size: Dp = 24.dp,
) {
  Canvas(modifier = Modifier.size(size)) {
    val u = this.size.minDimension / 24f
    val stroke = Stroke(width = 2.1f * u, cap = StrokeCap.Square, join = StrokeJoin.Miter)
    when (icon) {
      TeilNavIcon.NOW -> {
        if (filled) {
          drawRoundRect(color, Offset(4f * u, 4f * u), Size(16f * u, 16f * u), CornerRadius(3f * u, 3f * u))
        } else {
          drawRoundRect(color, Offset(4f * u, 4f * u), Size(16f * u, 16f * u), CornerRadius(3f * u, 3f * u), style = stroke)
          drawCircle(color, 2.5f * u, Offset(12f * u, 12f * u))
        }
      }
      TeilNavIcon.ROUNDS -> {
        val h = if (filled) 3.4f * u else 2.2f * u
        drawRect(color, Offset(4f * u, 5.5f * u), Size(16f * u, h))
        drawRect(color, Offset(4f * u, 11f * u), Size(16f * u, h))
        drawRect(color, Offset(4f * u, 16.5f * u), Size(11f * u, h))
      }
      TeilNavIcon.LEDGER -> {
        if (filled) {
          drawRect(color, Offset(3f * u, 8f * u), Size(8.5f * u, 8f * u))
          drawRect(color, Offset(13.5f * u, 8f * u), Size(7.5f * u, 8f * u))
        } else {
          drawRect(color, Offset(3.5f * u, 8f * u), Size(17f * u, 8f * u), style = stroke)
          drawLine(color, Offset(12f * u, 5f * u), Offset(12f * u, 19f * u), strokeWidth = 2.1f * u)
        }
      }
      TeilNavIcon.HOUSEHOLD -> {
        if (filled) {
          drawCircle(color, 4.5f * u, Offset(8f * u, 12f * u))
          drawCircle(color, 4.5f * u, Offset(16f * u, 12f * u))
        } else {
          drawCircle(color, 4.2f * u, Offset(8f * u, 12f * u), style = stroke)
          drawCircle(color, 4.2f * u, Offset(16f * u, 12f * u), style = stroke)
        }
      }
    }
  }
}

@Composable
fun PlusGlyph(color: Color, size: Dp = 22.dp) {
  Canvas(modifier = Modifier.size(size)) {
    val u = this.size.minDimension / 24f
    drawLine(color, Offset(12f * u, 4f * u), Offset(12f * u, 20f * u), strokeWidth = 2.8f * u, cap = StrokeCap.Square)
    drawLine(color, Offset(4f * u, 12f * u), Offset(20f * u, 12f * u), strokeWidth = 2.8f * u, cap = StrokeCap.Square)
  }
}

@Composable
fun CheckGlyph(color: Color, size: Dp = 18.dp) {
  Canvas(modifier = Modifier.size(size)) {
    val u = this.size.minDimension / 24f
    val path = Path().apply {
      moveTo(4.5f * u, 12.5f * u)
      lineTo(9.5f * u, 17.5f * u)
      lineTo(19.5f * u, 7.5f * u)
    }
    drawPath(path, color = color, style = Stroke(width = 2.8f * u, cap = StrokeCap.Square, join = StrokeJoin.Miter))
  }
}

@Composable
fun LockGlyph(color: Color, size: Dp = 14.dp) {
  Canvas(modifier = Modifier.size(size)) {
    val u = this.size.minDimension / 24f
    drawRect(color = color, topLeft = Offset(5f * u, 11f * u), size = Size(14f * u, 10f * u))
    val shackle = Path().apply {
      moveTo(8f * u, 11f * u)
      lineTo(8f * u, 7f * u)
      lineTo(16f * u, 7f * u)
      lineTo(16f * u, 11f * u)
    }
    drawPath(shackle, color = color, style = Stroke(width = 2.6f * u, cap = StrokeCap.Square, join = StrokeJoin.Miter))
  }
}

@Composable
fun SharedMembersGlyph(firstColor: Color, secondColor: Color, size: Dp = 18.dp) {
  Canvas(modifier = Modifier.size(size)) {
    val u = this.size.minDimension / 24f
    drawCircle(color = firstColor, radius = 5.5f * u, center = Offset(8f * u, 12f * u))
    drawCircle(color = secondColor, radius = 5.5f * u, center = Offset(16f * u, 12f * u))
  }
}

@Composable
fun CapacityPaceBars(
  level: CapacityLevel,
  activeColor: Color,
  mutedColor: Color,
  size: Dp = 20.dp,
) {
  Canvas(modifier = Modifier.size(width = size * 1.4f, height = size)) {
    val w = this.size.width
    val h = this.size.height
    val barW = w * 0.22f
    val gap = w * 0.14f
    val activeBars = when (level) {
      CapacityLevel.FULL -> 3
      CapacityLevel.LOW -> 1
      CapacityLevel.PAUSED -> 0
    }
    val heights = listOf(0.45f, 0.72f, 1.0f)
    heights.forEachIndexed { idx, frac ->
      val bh = h * frac
      val x = idx * (barW + gap)
      drawRect(
        color = if (idx < activeBars) activeColor else mutedColor,
        topLeft = Offset(x, h - bh),
        size = Size(barW, bh),
      )
    }
  }
}

@Composable
fun QuietLevelGlyph(
  firstColor: Color,
  secondColor: Color,
  inkColor: Color,
  size: Dp = 56.dp,
) {
  Canvas(modifier = Modifier.size(size)) {
    val u = this.size.minDimension / 48f
    drawRect(color = firstColor, topLeft = Offset(4f * u, 18f * u), size = Size(20f * u, 12f * u))
    drawRect(color = secondColor, topLeft = Offset(24f * u, 18f * u), size = Size(20f * u, 12f * u))
    drawLine(
      color = inkColor,
      start = Offset(24f * u, 12f * u),
      end = Offset(24f * u, 36f * u),
      strokeWidth = 2.6f * u,
      cap = StrokeCap.Square,
    )
  }
}
