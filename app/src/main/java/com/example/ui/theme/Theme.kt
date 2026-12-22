package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.ThemeMode

private val AlcoveLightColorScheme = lightColorScheme(
  primary = AlcoveBlue,
  onPrimary = Color.White,
  primaryContainer = AlcoveBlueTint,
  onPrimaryContainer = AlcoveBluePressed,
  secondary = AlcoveLightInk,
  onSecondary = Color.White,
  secondaryContainer = AlcoveLightSurfaceVariant,
  onSecondaryContainer = AlcoveLightInk,
  tertiary = AlcoveSuccess,
  onTertiary = Color.White,
  background = AlcoveLightBackground,
  onBackground = AlcoveLightInk,
  surface = AlcoveLightSurface,
  onSurface = AlcoveLightInk,
  surfaceVariant = AlcoveLightSurfaceVariant,
  onSurfaceVariant = AlcoveLightSecondaryInk,
  surfaceContainerLowest = AlcoveLightSurface,
  surfaceContainerLow = AlcoveLightSurfaceContainer,
  surfaceContainer = AlcoveLightSurfaceVariant,
  surfaceContainerHigh = Color(0xFFE7E7EC),
  surfaceContainerHighest = Color(0xFFDFDFE5),
  outline = AlcoveLightOutline,
  outlineVariant = AlcoveLightHairline,
  error = AlcoveDestructive,
  onError = Color.White,
)

private val AlcoveDarkColorScheme = darkColorScheme(
  primary = AlcoveBlueDark,
  onPrimary = Color.White,
  primaryContainer = AlcoveBlueDarkTint,
  onPrimaryContainer = Color(0xFF82C4FF),
  secondary = AlcoveDarkInk,
  onSecondary = AlcoveDarkBackground,
  secondaryContainer = AlcoveDarkSurfaceVariant,
  onSecondaryContainer = AlcoveDarkInk,
  tertiary = AlcoveSuccessDark,
  onTertiary = Color.Black,
  background = AlcoveDarkBackground,
  onBackground = AlcoveDarkInk,
  surface = AlcoveDarkSurface,
  onSurface = AlcoveDarkInk,
  surfaceVariant = AlcoveDarkSurfaceVariant,
  onSurfaceVariant = AlcoveDarkSecondaryInk,
  surfaceContainerLowest = AlcoveDarkBackground,
  surfaceContainerLow = AlcoveDarkSurfaceContainer,
  surfaceContainer = AlcoveDarkSurface,
  surfaceContainerHigh = AlcoveDarkSurfaceVariant,
  surfaceContainerHighest = Color(0xFF3A3A3C),
  outline = AlcoveDarkOutline,
  outlineVariant = AlcoveDarkHairline,
  error = AlcoveDestructiveDark,
  onError = Color.White,
)

@Immutable
data class AlcoveExtendedColors(
  val success: Color,
  val warning: Color,
  val destructive: Color,
  val star: Color,
  val hairline: Color,
  val avatarPalette: List<Color>,
  val isDark: Boolean,
)

val LocalAlcoveColors = staticCompositionLocalOf {
  AlcoveExtendedColors(
    success = AlcoveSuccess,
    warning = AlcoveWarning,
    destructive = AlcoveDestructive,
    star = AlcoveStar,
    hairline = AlcoveLightHairline,
    avatarPalette = AvatarPaletteLight,
    isDark = false,
  )
}

private val AlcoveShapes = Shapes(
  extraSmall = RoundedCornerShape(8.dp),
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AlcoveTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  content: @Composable () -> Unit,
) {
  val darkTheme = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
  }

  val colorScheme = if (darkTheme) AlcoveDarkColorScheme else AlcoveLightColorScheme
  val extendedColors = if (darkTheme) {
    AlcoveExtendedColors(
      success = AlcoveSuccessDark,
      warning = AlcoveWarningDark,
      destructive = AlcoveDestructiveDark,
      star = AlcoveStarDark,
      hairline = AlcoveDarkHairline,
      avatarPalette = AvatarPaletteDark,
      isDark = true,
    )
  } else {
    AlcoveExtendedColors(
      success = AlcoveSuccess,
      warning = AlcoveWarning,
      destructive = AlcoveDestructive,
      star = AlcoveStar,
      hairline = AlcoveLightHairline,
      avatarPalette = AvatarPaletteLight,
      isDark = false,
    )
  }

  CompositionLocalProvider(LocalAlcoveColors provides extendedColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = AlcoveTypography,
      shapes = AlcoveShapes,
      content = content,
    )
  }
}

object AlcoveThemeTokens {
  val colors: AlcoveExtendedColors
    @Composable get() = LocalAlcoveColors.current
}
