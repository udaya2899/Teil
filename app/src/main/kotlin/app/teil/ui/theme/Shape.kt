package app.teil.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// Munich '72 geometric shape grammar:
// 4dp crisp tile squares, 16dp Material 3 sheets/FABs, pill buttons.
val TeilShapes = Shapes(
  extraSmall = RoundedCornerShape(4.dp),
  small = RoundedCornerShape(8.dp),
  medium = RoundedCornerShape(12.dp),
  large = RoundedCornerShape(16.dp),
  extraLarge = RoundedCornerShape(24.dp),
)

val PictogramTileShape = RoundedCornerShape(4.dp)
