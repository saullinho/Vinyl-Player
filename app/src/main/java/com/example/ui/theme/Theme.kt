package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import com.example.model.TurntableTheme

val LocalTurntablePalette = staticCompositionLocalOf { paletteFor(TurntableTheme.MODERN_BLACK) }

private val VinylShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
  )

private val EinkShapes =
  Shapes(
    small = RoundedCornerShape(2.dp),
    medium = RoundedCornerShape(3.dp),
    large = RoundedCornerShape(4.dp),
  )

@Composable
fun VinylPlayerTheme(
  turntableTheme: TurntableTheme = TurntableTheme.MODERN_BLACK,
  content: @Composable () -> Unit,
) {
  val palette = paletteFor(turntableTheme)
  val colorScheme =
    if (palette.isLightTheme) {
      lightColorScheme(
        primary = palette.accent,
        onPrimary = palette.onAccent,
        secondary = palette.secondaryAccent,
        onSecondary = palette.onAccent,
        background = palette.studioBackground,
        onBackground = palette.primaryText,
        surface = palette.cardSurface,
        onSurface = palette.primaryText,
        surfaceVariant = palette.cardSurfaceElevated,
        onSurfaceVariant = palette.secondaryText,
        outline = palette.cardBorder,
      )
    } else {
      darkColorScheme(
        primary = palette.accent,
        onPrimary = palette.onAccent,
        secondary = palette.secondaryAccent,
        onSecondary = palette.onAccent,
        background = palette.studioBackground,
        onBackground = palette.primaryText,
        surface = palette.cardSurface,
        onSurface = palette.primaryText,
        surfaceVariant = palette.cardSurfaceElevated,
        onSurfaceVariant = palette.secondaryText,
        outline = palette.cardBorder,
      )
    }

  CompositionLocalProvider(LocalTurntablePalette provides palette) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = if (palette.isEink) EinkTypography else VinylTypography,
      shapes = if (palette.isEink) EinkShapes else VinylShapes,
      content = content,
    )
  }
}
