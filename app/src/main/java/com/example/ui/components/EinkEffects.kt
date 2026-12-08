package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb

/**
 * Generates a Kaleido / Color E-ink e-paper ColorFilter for album covers:
 * preserves full album artwork hues while giving them a matte printed e-paper pigment look
 * (softened saturation, gentle lifted matte blacks, and warm paper-white highlights).
 */
fun einkColorEpaperColorFilter(): ColorFilter {
  val saturation = ColorMatrix().apply { setToSaturation(0.62f) }
  val printMatrix =
    ColorMatrix(
      floatArrayOf(
        0.90f, 0f, 0f, 0f, 13f,
        0f, 0.895f, 0f, 0f, 13f,
        0f, 0f, 0.855f, 0f, 12f,
        0f, 0f, 0f, 1f, 0f,
      )
    )
  printMatrix.timesAssign(saturation)
  return ColorFilter.colorMatrix(printMatrix)
}

/**
 * Draws an ultra-lightweight cached procedural e-ink paper grain (3–5% opacity fine noise)
 * plus a subtle stipple dot micro-matrix on top of the screen background ONLY.
 * Supports both Light E-ink paper and Dark E-ink charcoal paper with zero per-frame allocations.
 */
@Composable
fun EinkPaperTextureOverlay(
  isDark: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val brush =
    remember(isDark) {
      val tileSize = 128
      val pixels = IntArray(tileSize * tileSize)
      val darkSpeck = if (isDark) Color(0xFF0A0A08) else Color(0xFF1A1A1A)
      val lightSpeck = if (isDark) Color(0xFFD9D8D1) else Color(0xFFF3F2EC)
      var seed = 0x5F3759DF

      for (y in 0 until tileSize) {
        for (x in 0 until tileSize) {
          seed = seed * 1664525 + 1013904223
          val unsigned = (seed ushr 16) and 0xFF
          val idx = y * tileSize + x

          val isStippleDot = (x % 4 == 0) && (y % 4 == 0) && ((x + y) % 8 == 0)
          pixels[idx] =
            when {
              isStippleDot ->
                (if (isDark) lightSpeck else darkSpeck)
                  .copy(alpha = if (isDark) 0.038f else 0.042f)
                  .toArgb()
              unsigned < 58 ->
                darkSpeck.copy(alpha = if (isDark) 0.048f else 0.036f).toArgb()
              unsigned > 218 ->
                lightSpeck.copy(alpha = if (isDark) 0.034f else 0.045f).toArgb()
              else -> Color.Transparent.toArgb()
            }
        }
      }

      val bitmap =
        android.graphics.Bitmap.createBitmap(
          pixels,
          tileSize,
          tileSize,
          android.graphics.Bitmap.Config.ARGB_8888,
        )
      val imageBitmap: ImageBitmap = bitmap.asImageBitmap()
      ShaderBrush(
        ImageShader(
          image = imageBitmap,
          tileModeX = TileMode.Repeated,
          tileModeY = TileMode.Repeated,
        )
      )
    }

  Canvas(modifier = modifier) {
    drawRect(brush = brush)
  }
}
