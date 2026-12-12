package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NiamkeLightColorScheme = lightColorScheme(
  primary = TerracottaPrimary,
  onPrimary = OnTerracotta,
  primaryContainer = TerracottaContainer,
  onPrimaryContainer = OnTerracottaContainer,
  secondary = EmeraldSecondary,
  onSecondary = OnEmerald,
  secondaryContainer = EmeraldContainer,
  onSecondaryContainer = OnEmeraldContainer,
  tertiary = OchreTertiary,
  onTertiary = OnOchre,
  tertiaryContainer = OchreContainer,
  onTertiaryContainer = OnOchreContainer,
  background = WarmBackgroundLight,
  onBackground = WarmOnBackgroundLight,
  surface = WarmSurfaceLight,
  onSurface = WarmOnBackgroundLight,
  surfaceVariant = WarmSurfaceContainerLight,
  onSurfaceVariant = WarmOnSurfaceVariantLight,
  surfaceContainerLow = WarmSurfaceContainerLowLight,
  surfaceContainer = WarmSurfaceContainerLight,
  surfaceContainerHigh = WarmSurfaceContainerHighLight,
  outline = WarmOutlineLight,
  outlineVariant = WarmOutlineVariantLight,
  error = ErrorRed,
  onError = Color.White,
  errorContainer = ErrorContainerLight,
  onErrorContainer = OnErrorContainerLight,
)

private val NiamkeDarkColorScheme = darkColorScheme(
  primary = TerracottaDark,
  onPrimary = OnTerracottaDark,
  primaryContainer = TerracottaContainerDark,
  onPrimaryContainer = OnTerracottaContainerDark,
  secondary = EmeraldSecondaryDark,
  onSecondary = OnEmeraldDark,
  secondaryContainer = EmeraldContainerDark,
  onSecondaryContainer = OnEmeraldContainerDark,
  tertiary = OchreTertiaryDark,
  onTertiary = OnOchreDark,
  tertiaryContainer = OchreContainerDark,
  onTertiaryContainer = OnOchreContainerDark,
  background = WarmBackgroundDark,
  onBackground = WarmOnBackgroundDark,
  surface = WarmSurfaceDark,
  onSurface = WarmOnBackgroundDark,
  surfaceVariant = WarmSurfaceContainerDark,
  onSurfaceVariant = WarmOnSurfaceVariantDark,
  surfaceContainerLow = WarmSurfaceContainerLowDark,
  surfaceContainer = WarmSurfaceContainerDark,
  surfaceContainerHigh = WarmSurfaceContainerHighDark,
  outline = WarmOutlineDark,
  outlineVariant = WarmOutlineVariantDark,
)

val NiamkeShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun NiamkeMarketTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) NiamkeDarkColorScheme else NiamkeLightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = NiamkeTypography,
    shapes = NiamkeShapes,
    content = content,
  )
}
