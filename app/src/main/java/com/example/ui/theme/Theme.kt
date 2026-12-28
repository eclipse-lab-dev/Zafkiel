package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

val LocalReduceMotion = staticCompositionLocalOf { false }

private val ZafkielColorScheme =
  darkColorScheme(
    primary = PureWhite,
    onPrimary = DeepWineInk,
    primaryContainer = GlassFillTop,
    onPrimaryContainer = PureWhite,
    secondary = GlowCoralRose,
    onSecondary = DeepWineInk,
    secondaryContainer = RoseCanvasTop,
    onSecondaryContainer = SoftRoseWhite,
    tertiary = GlowPeachBlush,
    onTertiary = DeepWineInk,
    background = RoseCanvasMid,
    onBackground = PureWhite,
    surface = OpaqueSheetMid,
    onSurface = PureWhite,
    surfaceVariant = RoseCanvasTop,
    onSurfaceVariant = MutedRoseText,
    outline = GlassBorder,
    outlineVariant = GlassBorderSubtle,
    error = GlowSoftRuby,
    onError = PureWhite,
  )

private val ZafkielShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
  )

@Composable
fun ZafkielTheme(
  reduceMotion: Boolean = false,
  content: @Composable () -> Unit,
) {
  CompositionLocalProvider(LocalReduceMotion provides reduceMotion) {
    MaterialTheme(
      colorScheme = ZafkielColorScheme,
      typography = Typography,
      shapes = ZafkielShapes,
      content = content,
    )
  }
}

@Composable
fun MyApplicationTheme(
  content: @Composable () -> Unit,
) {
  ZafkielTheme(content = content)
}
