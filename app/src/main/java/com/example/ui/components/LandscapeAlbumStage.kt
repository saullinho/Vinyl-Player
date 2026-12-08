package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.VinylDiscStyle
import com.example.model.VinylLabelStyle
import com.example.ui.theme.LocalTurntablePalette

/**
 * Horizontal / tablet composition inspired by vinyl sleeve + sliding record:
 * Large square album cover on the left, slightly overlapping the spinning vinyl disc & vertical
 * tonearm on the right. Enlarged ~16-20% for strong stage presence in both normal and Focus modes.
 */
@Composable
fun LandscapeAlbumAndVinylStage(
  albumArtBitmap: Bitmap?,
  trackTitle: String,
  trackArtist: String,
  labelStyle: VinylLabelStyle,
  isPlaying: Boolean,
  hasTrack: Boolean,
  progressFraction: Float,
  onSeekFraction: (Float) -> Unit,
  onScrubStateChanged: (Boolean) -> Unit,
  onTogglePlayPause: () -> Unit,
  modifier: Modifier = Modifier,
  discStyle: VinylDiscStyle = VinylDiscStyle.CLASSIC_BLACK,
  customLabelBitmap: Bitmap? = null,
  isFullscreen: Boolean = false,
  onBackgroundTap: (() -> Unit)? = null,
  onBackgroundDoubleTap: (() -> Unit)? = null,
  onSwipeNext: (() -> Unit)? = null,
  onSwipePrevious: (() -> Unit)? = null,
) {
  val density = LocalDensity.current
  val haptics = LocalHapticFeedback.current
  val currentOnBackgroundTap by rememberUpdatedState(onBackgroundTap)
  val currentOnBackgroundDoubleTap by rememberUpdatedState(onBackgroundDoubleTap)
  val currentOnSwipeNext by rememberUpdatedState(onSwipeNext)
  val currentOnSwipePrevious by rememberUpdatedState(onSwipePrevious)

  BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
    val widthFactor = if (isFullscreen) 0.55f else 0.54f
    val heightFactor = if (isFullscreen) 0.99f else 0.97f
    val stageSize = minOf(maxWidth * widthFactor, maxHeight * heightFactor)
    val sleeveSize = stageSize * 0.90f
    val deckWidth = stageSize * 1.05f

    // Vinyl disc + straight tonearm on the right, partially tucked behind the tilted cover sleeve
    val discOffsetX = stageSize * 0.39f
    val sleeveOffsetX = -stageSize * 0.40f
    val swipeThresholdPx = with(density) { 48.dp.toPx() }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      // Right layer: vinyl disc & tonearm (slightly behind sleeve edge)
      Box(
        modifier =
          Modifier
            .offset { IntOffset(x = discOffsetX.roundToPx(), y = 0) }
            .size(width = deckWidth, height = stageSize)
      ) {
        VinylTurntableDeck(
          albumArtBitmap = albumArtBitmap,
          trackTitle = trackTitle,
          trackArtist = trackArtist,
          labelStyle = labelStyle,
          discStyle = discStyle,
          customLabelBitmap = customLabelBitmap,
          isPlaying = isPlaying,
          hasTrack = hasTrack,
          progressFraction = progressFraction,
          onSeekFraction = onSeekFraction,
          onScrubStateChanged = onScrubStateChanged,
          onTogglePlayPause = onTogglePlayPause,
          onBackgroundTap = onBackgroundTap,
          onBackgroundDoubleTap = onBackgroundDoubleTap,
          onSwipeNext = onSwipeNext,
          onSwipePrevious = onSwipePrevious,
          modifier = Modifier.fillMaxSize(),
        )
      }

      // Left layer: large square album cover sleeve slightly tilted and overlapping the vinyl edge
      val palette = LocalTurntablePalette.current
      val sleeveShape = RoundedCornerShape(if (palette.isEink) 2.dp else 8.dp)
      Box(
        modifier =
          Modifier
            .offset { IntOffset(x = sleeveOffsetX.roundToPx(), y = 0) }
            .size(sleeveSize)
            .aspectRatio(1f)
            .graphicsLayer { rotationZ = -2.2f }
            .then(
              if (palette.isEink) Modifier
              else Modifier.shadow(18.dp, sleeveShape)
            )
            .clip(sleeveShape)
            .background(if (palette.isEink) palette.cardSurface else Color(0xFF18181A))
            .then(
              if (palette.isEink) Modifier.border(1.5.dp, palette.cardBorder, sleeveShape)
              else Modifier
            )
            .pointerInput(swipeThresholdPx) {
              var totalDragX = 0f
              detectHorizontalDragGestures(
                onDragStart = { totalDragX = 0f },
                onHorizontalDrag = { change, dragAmount ->
                  change.consume()
                  totalDragX += dragAmount
                },
                onDragEnd = {
                  if (totalDragX < -swipeThresholdPx) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    currentOnSwipeNext?.invoke()
                  } else if (totalDragX > swipeThresholdPx) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    currentOnSwipePrevious?.invoke()
                  }
                  totalDragX = 0f
                },
                onDragCancel = { totalDragX = 0f },
              )
            }
            .pointerInput(Unit) {
              detectTapGestures(
                onTap = { currentOnBackgroundTap?.invoke() },
                onDoubleTap = { currentOnBackgroundDoubleTap?.invoke() },
              )
            },
        contentAlignment = Alignment.Center,
      ) {
        HdAlbumArtImage(
          bitmap = albumArtBitmap,
          contentDescription = stringResource(R.string.cd_album_cover),
          modifier = Modifier.fillMaxSize(),
        )
      }
    }
  }
}
