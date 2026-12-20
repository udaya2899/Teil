package app.teil.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class TeilExtendedColors(
  val skyBand: Color,
  val onSkyBand: Color,
  val physicalTile: Color,
  val onPhysicalTile: Color,
  val physicalTint: Color,
  val cognitiveTile: Color,
  val onCognitiveTile: Color,
  val cognitiveTint: Color,
  val silverBand: Color,
  val hairline: Color,
  val memberOrange: Color,
  val onMemberOrange: Color,
  val memberLilac: Color,
  val onMemberLilac: Color,
  val navSurface: Color,
  val navIndicator: Color,
  val onNavIndicator: Color,
  val warmNotice: Color,
  val onWarmNotice: Color,
)

private val LightExtendedColors = TeilExtendedColors(
  skyBand = MunichSkyBand,
  onSkyBand = MunichDeepNavy,
  physicalTile = MunichMeadowTile,
  onPhysicalTile = MunichWhite,
  physicalTint = MunichMeadowSoft,
  cognitiveTile = MunichSkyTile,
  onCognitiveTile = MunichWhite,
  cognitiveTint = MunichSkySoft,
  silverBand = MunichSilverBand,
  hairline = MunichHairline,
  memberOrange = MunichOrange,
  onMemberOrange = MunichDeepNavy,
  memberLilac = MunichLilac,
  onMemberLilac = MunichWhite,
  navSurface = MunichNavSurface,
  navIndicator = MunichNavIndicator,
  onNavIndicator = MunichDeepNavy,
  warmNotice = MunichOrangeSoft,
  onWarmNotice = MunichDeepNavy,
)

private val DarkExtendedColors = TeilExtendedColors(
  skyBand = NightSkyBand,
  onSkyBand = NightIceInk,
  physicalTile = NightMeadowTile,
  onPhysicalTile = NightNavyGround,
  physicalTint = NightMeadowSoft,
  cognitiveTile = NightSkyTile,
  onCognitiveTile = NightNavyGround,
  cognitiveTint = NightSkySoft,
  silverBand = NightSilverBand,
  hairline = NightHairline,
  memberOrange = NightOrange,
  onMemberOrange = NightNavyGround,
  memberLilac = NightLilac,
  onMemberLilac = NightNavyGround,
  navSurface = NightNavSurface,
  navIndicator = NightNavIndicator,
  onNavIndicator = NightIceInk,
  warmNotice = NightWarmBand,
  onWarmNotice = NightIceInk,
)

// Error roles deliberately use warm Olympic Amber/Navy — zero red anywhere (ADR-0002).
private val LightColorScheme = lightColorScheme(
  primary = MunichInkNavy,
  onPrimary = MunichWhite,
  primaryContainer = MunichSkySoft,
  onPrimaryContainer = MunichDeepNavy,
  secondary = MunichMeadowTile,
  onSecondary = MunichWhite,
  secondaryContainer = MunichMeadowSoft,
  onSecondaryContainer = MunichDeepNavy,
  tertiary = MunichOrange,
  onTertiary = MunichDeepNavy,
  tertiaryContainer = MunichOrangeSoft,
  onTertiaryContainer = MunichDeepNavy,
  background = MunichWhite,
  onBackground = MunichInkNavy,
  surface = MunichWhite,
  onSurface = MunichInkNavy,
  surfaceVariant = MunichNavSurface,
  onSurfaceVariant = MunichSlateNavy,
  surfaceContainerLowest = MunichWhite,
  surfaceContainerLow = Color(0xFFF6F9FB),
  surfaceContainer = MunichNavSurface,
  surfaceContainerHigh = Color(0xFFE4ECF2),
  surfaceContainerHighest = Color(0xFFD9E3EC),
  outline = MunichInkNavy,
  outlineVariant = MunichHairline,
  error = MunichOrange,
  onError = MunichDeepNavy,
  errorContainer = MunichOrangeSoft,
  onErrorContainer = MunichDeepNavy,
  inverseSurface = MunichDeepNavy,
  inverseOnSurface = MunichWhite,
  inversePrimary = MunichSkyBand,
)

private val DarkColorScheme = darkColorScheme(
  primary = NightPrimary,
  onPrimary = NightNavyGround,
  primaryContainer = NightSkyBand,
  onPrimaryContainer = NightIceInk,
  secondary = NightMeadowTile,
  onSecondary = NightNavyGround,
  secondaryContainer = NightMeadowSoft,
  onSecondaryContainer = NightIceInk,
  tertiary = NightOrange,
  onTertiary = NightNavyGround,
  tertiaryContainer = NightWarmBand,
  onTertiaryContainer = NightIceInk,
  background = NightNavyGround,
  onBackground = NightIceInk,
  surface = NightNavyGround,
  onSurface = NightIceInk,
  surfaceVariant = NightNavySurface,
  onSurfaceVariant = NightMutedIce,
  surfaceContainerLowest = NightNavyGround,
  surfaceContainerLow = Color(0xFF132539),
  surfaceContainer = NightNavySurface,
  surfaceContainerHigh = NightNavySurfaceHigh,
  surfaceContainerHighest = Color(0xFF264463),
  outline = NightMutedIce,
  outlineVariant = NightHairline,
  error = NightOrange,
  onError = NightNavyGround,
  errorContainer = NightWarmBand,
  onErrorContainer = NightIceInk,
  inverseSurface = NightIceInk,
  inverseOnSurface = NightNavyGround,
  inversePrimary = MunichSkyTile,
)

val LocalTeilColors = staticCompositionLocalOf { LightExtendedColors }

object TeilTheme {
  val colors: TeilExtendedColors
    @Composable get() = LocalTeilColors.current
}

@Composable
fun TeilTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val extended = if (darkTheme) DarkExtendedColors else LightExtendedColors

  CompositionLocalProvider(LocalTeilColors provides extended) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = TeilTypography,
      shapes = TeilShapes,
      content = content,
    )
  }
}
