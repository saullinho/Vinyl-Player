package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.VinylDiscStyle
import com.example.model.VinylLabelStyle
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTurntablePalette
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TurntablePalette
import com.example.ui.theme.toEinkGrayscale
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private const val RPM_33_DEG_PER_SEC = 200f // 33.333 RPM * 360 / 60

@Composable
fun VinylTurntableDeck(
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
  onBackgroundTap: (() -> Unit)? = null,
  onBackgroundDoubleTap: (() -> Unit)? = null,
  onSwipeNext: (() -> Unit)? = null,
  onSwipePrevious: (() -> Unit)? = null,
) {
  val palette = LocalTurntablePalette.current
  val haptics = LocalHapticFeedback.current

  val currentIsPlaying by rememberUpdatedState(isPlaying)
  val currentHasTrack by rememberUpdatedState(hasTrack)
  val currentProgress by rememberUpdatedState(progressFraction.coerceIn(0f, 1f))
  val currentOnSeek by rememberUpdatedState(onSeekFraction)
  val currentOnScrubChanged by rememberUpdatedState(onScrubStateChanged)
  val currentOnToggle by rememberUpdatedState(onTogglePlayPause)
  val currentOnBackgroundTap by rememberUpdatedState(onBackgroundTap)
  val currentOnBackgroundDoubleTap by rememberUpdatedState(onBackgroundDoubleTap)
  val currentOnSwipeNext by rememberUpdatedState(onSwipeNext)
  val currentOnSwipePrevious by rememberUpdatedState(onSwipePrevious)

  var discRotationDeg by remember { mutableFloatStateOf(0f) }
  var angularVelocityDegPerSec by remember {
    mutableFloatStateOf(if (isPlaying) RPM_33_DEG_PER_SEC else 0f)
  }
  var isDraggingDisc by remember { mutableStateOf(false) }
  var isDraggingArm by remember { mutableStateOf(false) }
  var dragProgressPreview by remember { mutableFloatStateOf(progressFraction.coerceIn(0f, 1f)) }

  // Physics loop: 33⅓ RPM while playing, smooth inertia spin-down when paused
  LaunchedEffect(Unit) {
    var lastNanos = 0L
    while (true) {
      withFrameNanos { frameNanos ->
        if (lastNanos != 0L) {
          val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
          if (!isDraggingDisc) {
            val targetVelocity = if (currentIsPlaying) RPM_33_DEG_PER_SEC else 0f
            angularVelocityDegPerSec =
              if (currentIsPlaying) {
                angularVelocityDegPerSec +
                  (targetVelocity - angularVelocityDegPerSec) * (dt * 4.5f).coerceAtMost(1f)
              } else {
                val decayed = angularVelocityDegPerSec * exp(-dt * 2.9f)
                if (decayed < 0.8f) 0f else decayed
              }
            if (angularVelocityDegPerSec > 0f) {
              discRotationDeg = (discRotationDeg + angularVelocityDegPerSec * dt) % 360f
            }
          }
        }
        lastNanos = frameNanos
      }
    }
  }

  val displayedProgress = if (isDraggingArm || isDraggingDisc) dragProgressPreview else currentProgress
  val turntableDescription =
    "${stringResource(R.string.cd_vinyl_disc)}. ${stringResource(R.string.cd_tonearm)}"

  BoxWithConstraints(
    modifier =
      modifier
        .aspectRatio(1.04f)
        .semantics { contentDescription = turntableDescription }
  ) {
    val density = LocalDensity.current
    val widthPx = with(density) { maxWidth.toPx() }
    val heightPx = with(density) { maxHeight.toPx() }

    // Large minimalist black disc + straight tonearm on the upper-right
    val platterCenter = Offset(widthPx * 0.455f, heightPx * 0.50f)
    val vinylRadius = minOf(widthPx, heightPx) * 0.46f
    val labelRadius = vinylRadius * 0.40f

    val armPivot = Offset(widthPx * 0.90f, heightPx * 0.17f)
    val armLength = hypot((platterCenter.x - armPivot.x), (platterCenter.y - armPivot.y)) * 0.96f

    val outerGrooveAngle =
      remember(platterCenter, vinylRadius, armPivot, armLength) {
        computeTonearmAngleForGrooveRadius(
          pivot = armPivot,
          platterCenter = platterCenter,
          armLength = armLength,
          grooveRadius = vinylRadius * 0.84f,
        )
      }
    val innerGrooveAngle =
      remember(platterCenter, vinylRadius, armPivot, armLength) {
        computeTonearmAngleForGrooveRadius(
          pivot = armPivot,
          platterCenter = platterCenter,
          armLength = armLength,
          grooveRadius = vinylRadius * 0.45f,
        )
      }

    // Rest position: parked straight down along the right side of the disc
    val restAngle = outerGrooveAngle - 14f

    val targetArmAngle =
      when {
        isDraggingArm -> lerpFloat(outerGrooveAngle, innerGrooveAngle, dragProgressPreview)
        currentIsPlaying && currentHasTrack ->
          lerpFloat(outerGrooveAngle, innerGrooveAngle, displayedProgress)
        else -> restAngle
      }

    val animatedArmAngle by
      animateFloatAsState(
        targetValue = targetArmAngle,
        animationSpec =
          if (isDraggingArm) {
            spring(stiffness = Spring.StiffnessHigh, dampingRatio = Spring.DampingRatioNoBouncy)
          } else {
            spring(stiffness = Spring.StiffnessLow, dampingRatio = 0.84f)
          },
        label = "tonearm_angle",
      )

    val swipeThresholdPx = with(density) { 48.dp.toPx() }

    val gestureModifier =
      Modifier.fillMaxSize()
        .pointerInput(widthPx, heightPx) {
          var prevTouchAngle = 0f
          var swipeDragX = 0f
          var mode = DragMode.NONE

          detectDragGestures(
            onDragStart = { startOffset ->
              swipeDragX = 0f
              val tipRad = Math.toRadians(animatedArmAngle.toDouble())
              val currentTip =
                Offset(
                  x = armPivot.x + (cos(tipRad) * armLength).toFloat(),
                  y = armPivot.y + (sin(tipRad) * armLength).toFloat(),
                )
              val distToTip = hypot(startOffset.x - currentTip.x, startOffset.y - currentTip.y)
              val distToArmPivot = hypot(startOffset.x - armPivot.x, startOffset.y - armPivot.y)
              val distToPlatter = hypot(startOffset.x - platterCenter.x, startOffset.y - platterCenter.y)

              val canSwipe = currentOnSwipeNext != null || currentOnSwipePrevious != null
              mode =
                when {
                  currentHasTrack &&
                    (distToTip < vinylRadius * 0.34f ||
                      (startOffset.x > platterCenter.x + vinylRadius * 0.42f &&
                        distToArmPivot < armLength * 1.15f)) -> DragMode.TONEARM
                  canSwipe && distToPlatter <= labelRadius -> DragMode.SWIPE_BG
                  currentHasTrack && distToPlatter <= vinylRadius * 1.04f -> DragMode.DISC
                  else -> DragMode.SWIPE_BG
                }

              when (mode) {
                DragMode.TONEARM -> {
                  isDraggingArm = true
                  dragProgressPreview = currentProgress
                  currentOnScrubChanged(true)
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                DragMode.DISC -> {
                  isDraggingDisc = true
                  dragProgressPreview = currentProgress
                  prevTouchAngle =
                    Math.toDegrees(
                      atan2(
                        (startOffset.y - platterCenter.y).toDouble(),
                        (startOffset.x - platterCenter.x).toDouble(),
                      )
                    ).toFloat()
                  currentOnScrubChanged(true)
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                DragMode.SWIPE_BG, DragMode.NONE -> Unit
              }
            },
            onDrag = { change, dragAmount ->
              when (mode) {
                DragMode.TONEARM -> {
                  change.consume()
                  val rawAngle =
                    Math.toDegrees(
                      atan2(
                        (change.position.y - armPivot.y).toDouble(),
                        (change.position.x - armPivot.x).toDouble(),
                      )
                    ).toFloat()
                  val normalizedAngle =
                    normalizeAngleNear(rawAngle, (outerGrooveAngle + innerGrooveAngle) / 2f)
                  val fraction =
                    ((normalizedAngle - outerGrooveAngle) / (innerGrooveAngle - outerGrooveAngle))
                      .coerceIn(0f, 1f)
                  dragProgressPreview = fraction
                }
                DragMode.DISC -> {
                  change.consume()
                  val newAngle =
                    Math.toDegrees(
                      atan2(
                        (change.position.y - platterCenter.y).toDouble(),
                        (change.position.x - platterCenter.x).toDouble(),
                      )
                    ).toFloat()
                  var delta = newAngle - prevTouchAngle
                  if (delta > 180f) delta -= 360f
                  if (delta < -180f) delta += 360f
                  prevTouchAngle = newAngle
                  discRotationDeg = (discRotationDeg + delta + 360f) % 360f
                  val progressDelta = delta / (360f * 6f)
                  dragProgressPreview = (dragProgressPreview + progressDelta).coerceIn(0f, 1f)
                }
                DragMode.SWIPE_BG -> {
                  change.consume()
                  swipeDragX += dragAmount.x
                }
                DragMode.NONE -> Unit
              }
            },
            onDragEnd = {
              when (mode) {
                DragMode.TONEARM, DragMode.DISC -> {
                  currentOnSeek(dragProgressPreview)
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                DragMode.SWIPE_BG -> {
                  if (swipeDragX < -swipeThresholdPx) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    currentOnSwipeNext?.invoke()
                  } else if (swipeDragX > swipeThresholdPx) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    currentOnSwipePrevious?.invoke()
                  }
                }
                DragMode.NONE -> Unit
              }
              isDraggingArm = false
              isDraggingDisc = false
              currentOnScrubChanged(false)
              swipeDragX = 0f
              mode = DragMode.NONE
            },
            onDragCancel = {
              isDraggingArm = false
              isDraggingDisc = false
              currentOnScrubChanged(false)
              swipeDragX = 0f
              mode = DragMode.NONE
            },
          )
        }
        .pointerInput(Unit) {
          detectTapGestures(
            onTap = { tapOffset ->
              val distToPlatter = hypot(tapOffset.x - platterCenter.x, tapOffset.y - platterCenter.y)
              if (currentHasTrack && distToPlatter <= labelRadius * 1.15f) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                currentOnToggle()
              } else {
                currentOnBackgroundTap?.invoke()
              }
            },
            onDoubleTap = {
              currentOnBackgroundDoubleTap?.invoke()
            },
          )
        }

    val effectiveLabelStyle =
      if (discStyle == VinylDiscStyle.BLACK_LIGHT_LABEL) VinylLabelStyle.CLASSIC_PAPER
      else labelStyle
    val centerArtBitmap = customLabelBitmap ?: albumArtBitmap

    Box(modifier = gestureModifier) {
      // Layer 1a: Drop shadow + base vinyl body (for Picture Disc, base shadow only; art layer sits above)
      Canvas(modifier = Modifier.fillMaxSize()) {
        drawVinylDropShadow(
          palette = palette,
          center = platterCenter,
          vinylRadius = vinylRadius,
        )
        if (discStyle != VinylDiscStyle.PICTURE_DISC) {
          drawVinylDiscSurface(
            discStyle = discStyle,
            palette = palette,
            center = platterCenter,
            vinylRadius = vinylRadius,
            labelRadius = labelRadius,
          )
        }
      }

      // Layer 1b: Picture Disc full-disc rotating album artwork + grooves/sheen overlay
      if (discStyle == VinylDiscStyle.PICTURE_DISC) {
        val discDiameterDp = with(density) { (vinylRadius * 2f).toDp() }
        val discTopLeftX = (platterCenter.x - vinylRadius).roundToInt()
        val discTopLeftY = (platterCenter.y - vinylRadius).roundToInt()

        Box(
          modifier =
            Modifier
              .offset { IntOffset(discTopLeftX, discTopLeftY) }
              .size(discDiameterDp)
              .graphicsLayer { rotationZ = discRotationDeg }
              .clip(CircleShape)
              .background(Color(0xFF141418)),
          contentAlignment = Alignment.Center,
        ) {
          HdAlbumArtImage(
            bitmap = albumArtBitmap,
            contentDescription = stringResource(R.string.cd_album_cover),
            modifier = Modifier.fillMaxSize(),
          )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
          drawVinylGroovesAndSheen(
            discStyle = discStyle,
            palette = palette,
            center = platterCenter,
            vinylRadius = vinylRadius,
            labelRadius = labelRadius,
          )
        }
      }

      // Layer 2: Rotating circular center label (skipped if Picture Disc uses seamless album cover & no custom override)
      val showDistinctCenterLabel =
        discStyle != VinylDiscStyle.PICTURE_DISC ||
          customLabelBitmap != null ||
          effectiveLabelStyle == VinylLabelStyle.CLASSIC_PAPER

      val labelDiameterDp = with(density) { (labelRadius * 2f).toDp() }
      val labelTopLeftX = (platterCenter.x - labelRadius).roundToInt()
      val labelTopLeftY = (platterCenter.y - labelRadius).roundToInt()

      if (showDistinctCenterLabel) {
        Box(
          modifier =
            Modifier
              .offset { IntOffset(labelTopLeftX, labelTopLeftY) }
              .size(labelDiameterDp)
              .graphicsLayer { rotationZ = discRotationDeg }
              .then(
                if (palette.isEink) Modifier
                else Modifier.shadow(4.dp, CircleShape)
              )
              .clip(CircleShape)
              .background(if (palette.isEink) palette.paperLabelBg else Color(0xFF141416))
              .then(
                if (palette.isEink) Modifier.border(1.5.dp, palette.cardBorder, CircleShape)
                else Modifier
              ),
          contentAlignment = Alignment.Center,
        ) {
          val labelTextKey =
            if (effectiveLabelStyle == VinylLabelStyle.CLASSIC_PAPER) "$trackTitle|$trackArtist"
            else ""

          AnimatedContent(
            targetState = effectiveLabelStyle to labelTextKey,
            transitionSpec = { fadeIn(tween(320)) togetherWith fadeOut(tween(240)) },
            label = "vinyl_label_transition",
          ) { (style, _) ->
            when (style) {
              VinylLabelStyle.ALBUM_ART -> {
                HdAlbumArtImage(
                  bitmap = centerArtBitmap,
                  contentDescription = stringResource(R.string.cd_album_cover),
                  modifier = Modifier.fillMaxSize(),
                )
              }

              VinylLabelStyle.CLASSIC_PAPER -> {
                ClassicPaperVinylLabel(
                  title = trackTitle,
                  artist = trackArtist,
                  palette = palette,
                  modifier = Modifier.fillMaxSize(),
                )
              }
            }
          }
        }
      }

      // Layer 3: Center label border, spindle hole/pin, and straight sleek silver tonearm
      Canvas(modifier = Modifier.fillMaxSize()) {
        drawMinimalSpindleAndLabelRing(
          discStyle = discStyle,
          palette = palette,
          center = platterCenter,
          labelRadius = labelRadius,
          isClassicPaper = effectiveLabelStyle == VinylLabelStyle.CLASSIC_PAPER,
        )
        drawStraightMinimalTonearm(
          palette = palette,
          pivot = armPivot,
          armLength = armLength,
          angleDeg = animatedArmAngle,
          isDragging = isDraggingArm,
        )
      }
    }
  }
}

@Composable
private fun ClassicPaperVinylLabel(
  title: String,
  artist: String,
  palette: TurntablePalette,
  modifier: Modifier = Modifier,
) {
  val labelBgModifier =
    if (palette.isEink) {
      Modifier.background(palette.paperLabelBg)
    } else {
      Modifier.background(
        Brush.radialGradient(
          colors = listOf(Color(0xFFE3E8EC), palette.paperLabelBg, Color(0xFFC0C8CE))
        )
      )
    }

  BoxWithConstraints(
    modifier = modifier.then(labelBgModifier),
    contentAlignment = Alignment.Center,
  ) {
    val sizeDp = minOf(maxWidth, maxHeight)
    val titleFontSp = (sizeDp.value * 0.088f).coerceIn(9.5f, 16f).sp
    val artistFontSp = (sizeDp.value * 0.068f).coerceIn(8f, 12.5f).sp

    // Outer thin rim & discreet circular micro-caption border
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawCircle(
        color =
          if (palette.isEink) palette.paperLabelText.copy(alpha = 0.65f)
          else palette.paperLabelSecondary.copy(alpha = 0.25f),
        radius = size.minDimension * 0.455f,
        style = Stroke(width = 1.dp.toPx()),
      )
    }

    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = sizeDp * 0.14f, vertical = sizeDp * 0.11f),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Upper half: track title in bold
      Box(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter,
      ) {
        Text(
          text = title,
          fontFamily = if (palette.isEink) JetBrainsMonoFontFamily else SpaceGroteskFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = titleFontSp,
          lineHeight = titleFontSp * 1.15f,
          color = palette.paperLabelText,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(bottom = sizeDp * 0.085f),
        )
      }

      // Space reserved for center spindle hole
      Spacer(modifier = Modifier.height(sizeDp * 0.10f))

      // Lower half: artist + subtle miniature barcode
      Column(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = artist,
          fontFamily = if (palette.isEink) JetBrainsMonoFontFamily else PlusJakartaSansFontFamily,
          fontWeight = FontWeight.Medium,
          fontSize = artistFontSp,
          color = palette.paperLabelSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(top = sizeDp * 0.065f),
        )

        // Discreet miniature barcode at the bottom of the paper label
        Canvas(
          modifier =
            Modifier
              .width(sizeDp * 0.26f)
              .height(sizeDp * 0.075f)
              .padding(bottom = 1.dp)
        ) {
          val pattern = intArrayOf(2, 1, 1, 3, 1, 2, 1, 1, 2, 3, 1, 2, 1, 1, 2, 1, 3, 1)
          val totalUnits = pattern.sum().toFloat()
          val unitWidth = size.width / totalUnits
          var cursorX = 0f
          pattern.forEachIndexed { index, units ->
            val w = units * unitWidth
            if (index % 2 == 0) {
              drawRect(
                color = palette.paperLabelText.copy(alpha = 0.72f),
                topLeft = Offset(cursorX, 0f),
                size = Size((w * 0.88f).coerceAtLeast(1f), size.height),
              )
            }
            cursorX += w
          }
        }
      }
    }
  }
}

private enum class DragMode {
  NONE,
  DISC,
  TONEARM,
  SWIPE_BG,
}

private fun DrawScope.drawVinylDropShadow(
  palette: TurntablePalette,
  center: Offset,
  vinylRadius: Float,
) {
  if (palette.isEink) return

  val ambientAlpha = if (palette.isLightTheme) 0.34f else 0.52f
  val contactAlpha = if (palette.isLightTheme) 0.44f else 0.62f

  // Wide ambient platter shadow
  drawCircle(
    brush =
      Brush.radialGradient(
        colors = listOf(Color.Black.copy(alpha = ambientAlpha), Color.Transparent),
        center = Offset(center.x + 2.dp.toPx(), center.y + 10.dp.toPx()),
        radius = vinylRadius * 1.095f,
      ),
    radius = vinylRadius * 1.095f,
    center = Offset(center.x + 2.dp.toPx(), center.y + 10.dp.toPx()),
  )

  // Tight crisp contact shadow right under the vinyl rim
  drawCircle(
    brush =
      Brush.radialGradient(
        colors = listOf(Color.Black.copy(alpha = contactAlpha), Color.Transparent),
        center = Offset(center.x + 1.dp.toPx(), center.y + 4.dp.toPx()),
        radius = vinylRadius * 1.028f,
      ),
    radius = vinylRadius * 1.028f,
    center = Offset(center.x + 1.dp.toPx(), center.y + 4.dp.toPx()),
  )
}

internal fun DrawScope.drawVinylDiscSurface(
  discStyle: VinylDiscStyle,
  palette: TurntablePalette,
  center: Offset,
  vinylRadius: Float,
  labelRadius: Float,
  grooveCount: Int = 40,
) {
  fun einkColor(color: Color): Color = if (palette.isEink) color.toEinkGrayscale() else color

  when (discStyle) {
    VinylDiscStyle.CLASSIC_BLACK,
    VinylDiscStyle.BLACK_LIGHT_LABEL -> {
      if (palette.isEink) {
        // Solid matte black engraving disc, zero gradients
        drawCircle(
          color = if (palette.isLightTheme) Color(0xFF1A1A1A) else Color(0xFF0E0E0D),
          radius = vinylRadius,
          center = center,
        )
      } else {
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(Color(0xFF19191E), Color(0xFF09090B), Color(0xFF141418)),
              center = center,
              radius = vinylRadius,
            ),
          radius = vinylRadius,
          center = center,
        )
      }
    }

    VinylDiscStyle.TRANSLUCENT_RED -> {
      drawCircle(
        color = palette.studioBackground.copy(alpha = 0.25f),
        radius = vinylRadius,
        center = center,
      )
      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                einkColor(Color(0xDFB81828)),
                einkColor(Color(0xCC7B0B16)),
                einkColor(Color(0xDDA31221)),
              ),
            center = center,
            radius = vinylRadius,
          ),
        radius = vinylRadius,
        center = center,
      )
    }

    VinylDiscStyle.TRANSLUCENT_BLUE -> {
      drawCircle(
        color = palette.studioBackground.copy(alpha = 0.25f),
        radius = vinylRadius,
        center = center,
      )
      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                einkColor(Color(0xDF1F65C0)),
                einkColor(Color(0xCC0D3570)),
                einkColor(Color(0xDD1A57A8)),
              ),
            center = center,
            radius = vinylRadius,
          ),
        radius = vinylRadius,
        center = center,
      )
    }

    VinylDiscStyle.PICTURE_DISC -> {
      drawCircle(
        brush =
          Brush.sweepGradient(
            0.0f to einkColor(Color(0xFF3E4C63)),
            0.25f to einkColor(Color(0xFFD9725B)),
            0.5f to einkColor(Color(0xFF282B36)),
            0.75f to einkColor(Color(0xFFE7BA73)),
            1.0f to einkColor(Color(0xFF3E4C63)),
            center = center,
          ),
        radius = vinylRadius,
        center = center,
      )
    }

    VinylDiscStyle.IVORY_WHITE -> {
      if (palette.isEink) {
        drawCircle(
          color = Color(0xFFEAE9E2),
          radius = vinylRadius,
          center = center,
        )
      } else {
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(Color(0xFFF6F2E9), Color(0xFFE7E0D3), Color(0xFFEEE8DC)),
              center = center,
              radius = vinylRadius,
            ),
          radius = vinylRadius,
          center = center,
        )
      }
    }

    VinylDiscStyle.GOLD_METALLIC -> {
      if (palette.isEink) {
        // Luminance-grayscale metallic sheen for Gold edition while Painel E-ink is active
        drawCircle(
          color = Color(0xFFC2C1BA),
          radius = vinylRadius,
          center = center,
        )
      } else {
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(Color(0xFFEED37E), Color(0xFFB88C28), Color(0xFFD6B14C)),
              center = center,
              radius = vinylRadius,
            ),
          radius = vinylRadius,
          center = center,
        )
        drawCircle(
          brush =
            Brush.sweepGradient(
              0.00f to Color(0x33FFF7D6),
              0.14f to Color(0x77FFF4C2),
              0.30f to Color(0x22684A0A),
              0.50f to Color(0x33FFF7D6),
              0.64f to Color(0x77FFF4C2),
              0.82f to Color(0x22684A0A),
              1.00f to Color(0x33FFF7D6),
              center = center,
            ),
          radius = vinylRadius,
          center = center,
        )
      }
    }
  }

  drawVinylGroovesAndSheen(
    discStyle = discStyle,
    palette = palette,
    center = center,
    vinylRadius = vinylRadius,
    labelRadius = labelRadius,
    grooveCount = grooveCount,
  )
}

internal fun DrawScope.drawVinylGroovesAndSheen(
  discStyle: VinylDiscStyle,
  palette: TurntablePalette,
  center: Offset,
  vinylRadius: Float,
  labelRadius: Float,
  grooveCount: Int = 40,
) {
  val isLightDisc =
    discStyle == VinylDiscStyle.IVORY_WHITE || discStyle == VinylDiscStyle.GOLD_METALLIC

  if (palette.isEink) {
    // Crisp engraving-style contours, fine concentric grooves, and 2 sharp highlight arcs
    drawCircle(
      color = palette.cardBorder,
      radius = vinylRadius,
      center = center,
      style = Stroke(width = 1.6.dp.toPx()),
    )

    drawCircle(
      color = if (palette.isLightTheme) Color(0xFF4A4A46) else Color(0xFF7D7C76),
      radius = (vinylRadius - 1.5.dp.toPx()).coerceAtLeast(1f),
      center = center,
      style = Stroke(width = 0.8.dp.toPx()),
    )

    val grooveStart = labelRadius * 1.13f
    val grooveEnd = vinylRadius * 0.968f
    val darkGroove = Color(0xFF3E3E3B)
    val midGroove = Color(0xFF63635E)
    val lightDiscGroove = Color(0xFF4A4A46)
    val lightDiscBreak = Color(0xFF1A1A1A)

    for (i in 0 until grooveCount) {
      val t = i / grooveCount.toFloat()
      val r = grooveStart + (grooveEnd - grooveStart) * t
      val isTrackBreak = i == 9 || i == 19 || i == 29
      val ringColor =
        when {
          discStyle == VinylDiscStyle.PICTURE_DISC ->
            if (isTrackBreak) Color(0xFF1A1A1A).copy(alpha = 0.45f)
            else Color(0xFF1A1A1A).copy(alpha = 0.20f)
          isLightDisc ->
            if (isTrackBreak) lightDiscBreak.copy(alpha = 0.42f)
            else lightDiscGroove.copy(alpha = if (i % 2 == 0) 0.24f else 0.14f)
          else ->
            when {
              isTrackBreak -> Color(0xFF7B7B75)
              i % 2 == 0 -> midGroove
              else -> darkGroove
            }
        }
      drawCircle(
        color = ringColor,
        radius = r,
        center = center,
        style = Stroke(width = if (isTrackBreak) 1.35f else 0.75f),
      )
    }

    // Dead-wax run-out ring just outside label
    drawCircle(
      color = if (isLightDisc) Color(0xFF1A1A1A).copy(alpha = 0.45f) else Color(0xFF6B6B65),
      radius = labelRadius * 1.10f,
      center = center,
      style = Stroke(width = 1.dp.toPx()),
    )

    // Crisp 2-arc specular engraving highlight (no soft gradient/glow)
    val primaryArcColor =
      when {
        discStyle == VinylDiscStyle.PICTURE_DISC -> Color.White.copy(alpha = 0.35f)
        isLightDisc -> Color(0xFFF5F4EE)
        else -> Color(0xFFA2A19A)
      }
    val secondaryArcColor =
      when {
        discStyle == VinylDiscStyle.PICTURE_DISC -> Color.White.copy(alpha = 0.22f)
        isLightDisc -> Color(0xFFFFFFFF)
        else -> Color(0xFF7E7D77)
      }

    val outerArcR = vinylRadius * 0.79f
    val innerArcR = vinylRadius * 0.62f
    val outerArcTopLeft = Offset(center.x - outerArcR, center.y - outerArcR)
    val outerArcSize = Size(outerArcR * 2f, outerArcR * 2f)
    val innerArcTopLeft = Offset(center.x - innerArcR, center.y - innerArcR)
    val innerArcSize = Size(innerArcR * 2f, innerArcR * 2f)

    // Upper-left reflection arc pair
    drawArc(
      color = primaryArcColor,
      startAngle = -148f,
      sweepAngle = 42f,
      useCenter = false,
      topLeft = outerArcTopLeft,
      size = outerArcSize,
      style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round),
    )
    drawArc(
      color = secondaryArcColor,
      startAngle = -142f,
      sweepAngle = 30f,
      useCenter = false,
      topLeft = innerArcTopLeft,
      size = innerArcSize,
      style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round),
    )

    // Lower-right opposite reflection arc pair
    drawArc(
      color = primaryArcColor,
      startAngle = 32f,
      sweepAngle = 42f,
      useCenter = false,
      topLeft = outerArcTopLeft,
      size = outerArcSize,
      style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round),
    )
    drawArc(
      color = secondaryArcColor,
      startAngle = 38f,
      sweepAngle = 30f,
      useCenter = false,
      topLeft = innerArcTopLeft,
      size = innerArcSize,
      style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round),
    )
    return
  }

  // Crisp outer contour border so disc never looks soft or washed out on white/dark themes
  val outerContourColor =
    when (discStyle) {
      VinylDiscStyle.IVORY_WHITE -> Color(0xFF2B2823).copy(alpha = 0.65f)
      VinylDiscStyle.GOLD_METALLIC -> Color(0xFF5A4008).copy(alpha = 0.72f)
      VinylDiscStyle.TRANSLUCENT_RED -> Color(0xFF42040A).copy(alpha = 0.85f)
      VinylDiscStyle.TRANSLUCENT_BLUE -> Color(0xFF061B3D).copy(alpha = 0.85f)
      else ->
        if (palette.isLightTheme) Color(0xFF040406).copy(alpha = 0.92f)
        else Color.Black.copy(alpha = 0.85f)
    }
  drawCircle(
    color = outerContourColor,
    radius = vinylRadius,
    center = center,
    style = Stroke(width = 1.6.dp.toPx()),
  )

  // Sharp inner bevel ring just inside the vinyl lip
  val bevelColor =
    when (discStyle) {
      VinylDiscStyle.IVORY_WHITE -> Color(0xFF1F1D19).copy(alpha = 0.16f)
      VinylDiscStyle.GOLD_METALLIC -> Color(0xFFFFF4C7).copy(alpha = 0.55f)
      VinylDiscStyle.TRANSLUCENT_RED -> Color(0xFFFFB8C0).copy(alpha = 0.34f)
      VinylDiscStyle.TRANSLUCENT_BLUE -> Color(0xFFB3D9FF).copy(alpha = 0.34f)
      else -> Color.White.copy(alpha = if (palette.isLightTheme) 0.18f else 0.24f)
    }
  drawCircle(
    color = bevelColor,
    radius = (vinylRadius - 1.3.dp.toPx()).coerceAtLeast(1f),
    center = center,
    style = Stroke(width = 0.9.dp.toPx()),
  )

  // Sharp concentric grooves with distinct track-separator bands
  val grooveStart = labelRadius * 1.13f
  val grooveEnd = vinylRadius * 0.968f
  val primaryGrooveColor =
    when (discStyle) {
      VinylDiscStyle.IVORY_WHITE -> Color(0xFF2B2823)
      VinylDiscStyle.GOLD_METALLIC -> Color(0xFF543A06)
      VinylDiscStyle.TRANSLUCENT_RED -> Color(0xFFFFD0D6)
      VinylDiscStyle.TRANSLUCENT_BLUE -> Color(0xFFD0E7FF)
      VinylDiscStyle.PICTURE_DISC -> Color.Black
      else -> Color.White
    }

  for (i in 0 until grooveCount) {
    val t = i / grooveCount.toFloat()
    val r = grooveStart + (grooveEnd - grooveStart) * t
    val isTrackBreak = i == 9 || i == 19 || i == 29
    val grooveAlpha =
      when {
        discStyle == VinylDiscStyle.IVORY_WHITE -> if (isTrackBreak) 0.24f else 0.11f
        discStyle == VinylDiscStyle.GOLD_METALLIC -> if (isTrackBreak) 0.26f else 0.11f
        discStyle == VinylDiscStyle.PICTURE_DISC -> if (isTrackBreak) 0.28f else 0.14f
        else -> if (isTrackBreak) 0.14f else 0.055f
      }
    drawCircle(
      color = primaryGrooveColor.copy(alpha = grooveAlpha),
      radius = r,
      center = center,
      style = Stroke(width = if (isTrackBreak) 1.3f else 0.8f),
    )
    if (discStyle == VinylDiscStyle.PICTURE_DISC && !isTrackBreak && i % 2 == 0) {
      drawCircle(
        color = Color.White.copy(alpha = 0.08f),
        radius = r + 0.8f,
        center = center,
        style = Stroke(width = 0.6f),
      )
    }
  }

  // Distinct dead-wax run-out ring just outside the label
  drawCircle(
    color = primaryGrooveColor.copy(alpha = if (isLightDisc) 0.20f else 0.13f),
    radius = labelRadius * 1.10f,
    center = center,
    style = Stroke(width = 1.dp.toPx()),
  )

  // Clearer dual diagonal studio specular sheen across grooves
  val sheenPeakAlpha =
    when (discStyle) {
      VinylDiscStyle.IVORY_WHITE -> 0.40f
      VinylDiscStyle.GOLD_METALLIC -> 0.32f
      VinylDiscStyle.PICTURE_DISC -> 0.15f
      VinylDiscStyle.TRANSLUCENT_RED,
      VinylDiscStyle.TRANSLUCENT_BLUE -> 0.19f
      else -> 0.14f
    }
  val sheenColor = Color.White
  drawCircle(
    brush =
      Brush.sweepGradient(
        0.00f to Color.Transparent,
        0.05f to sheenColor.copy(alpha = sheenPeakAlpha * 0.45f),
        0.10f to sheenColor.copy(alpha = sheenPeakAlpha),
        0.15f to sheenColor.copy(alpha = sheenPeakAlpha * 0.40f),
        0.21f to Color.Transparent,
        0.50f to Color.Transparent,
        0.55f to sheenColor.copy(alpha = sheenPeakAlpha * 0.40f),
        0.60f to sheenColor.copy(alpha = sheenPeakAlpha * 0.90f),
        0.65f to sheenColor.copy(alpha = sheenPeakAlpha * 0.35f),
        0.71f to Color.Transparent,
        1.00f to Color.Transparent,
        center = center,
      ),
    radius = vinylRadius * 0.975f,
    center = center,
  )
}

private fun DrawScope.drawMinimalSpindleAndLabelRing(
  discStyle: VinylDiscStyle,
  palette: TurntablePalette,
  center: Offset,
  labelRadius: Float,
  isClassicPaper: Boolean,
) {
  if (palette.isEink) {
    drawCircle(
      color = palette.cardBorder,
      radius = labelRadius + 1.dp.toPx(),
      center = center,
      style = Stroke(width = 1.5.dp.toPx()),
    )
    val holeRadius = 4.5.dp.toPx()
    drawCircle(
      color = palette.studioBackground,
      radius = holeRadius,
      center = center,
    )
    drawCircle(
      color = palette.cardBorder,
      radius = holeRadius,
      center = center,
      style = Stroke(width = 1.4.dp.toPx()),
    )
    return
  }

  val ringColor =
    when (discStyle) {
      VinylDiscStyle.IVORY_WHITE -> Color(0xFF2B2823).copy(alpha = 0.38f)
      VinylDiscStyle.GOLD_METALLIC -> Color(0xFF5A4008).copy(alpha = 0.45f)
      else -> Color.White.copy(alpha = 0.30f)
    }
  // Crisp inner border around the center label
  drawCircle(
    color = ringColor,
    radius = labelRadius + 1.dp.toPx(),
    center = center,
    style = Stroke(width = 1.1.dp.toPx()),
  )

  // Small center spindle hole
  val holeRadius = 4.5.dp.toPx()
  drawCircle(
    color = if (isClassicPaper) palette.studioBackground else Color(0xFF0E0E10),
    radius = holeRadius,
    center = center,
  )
  drawCircle(
    color = Color.White.copy(alpha = 0.45f),
    radius = holeRadius,
    center = center,
    style = Stroke(width = 1.dp.toPx()),
  )
}

private fun DrawScope.drawStraightMinimalTonearm(
  palette: TurntablePalette,
  pivot: Offset,
  armLength: Float,
  angleDeg: Float,
  isDragging: Boolean,
) {
  val rad = Math.toRadians(angleDeg.toDouble())
  val ux = cos(rad).toFloat()
  val uy = sin(rad).toFloat()
  val px = -uy
  val py = ux

  val rodStart = Offset(pivot.x + ux * 8.dp.toPx(), pivot.y + uy * 8.dp.toPx())
  val headshellMount = Offset(pivot.x + ux * (armLength * 0.89f), pivot.y + uy * (armLength * 0.89f))
  val tip = Offset(pivot.x + ux * armLength, pivot.y + uy * armLength)
  val headshellAngleRad = Math.toRadians((angleDeg + 14f).toDouble())
  val hx = cos(headshellAngleRad).toFloat()
  val hy = sin(headshellAngleRad).toFloat()
  val headshellEnd =
    Offset(headshellMount.x + hx * (armLength * 0.115f), headshellMount.y + hy * (armLength * 0.115f))

  if (palette.isEink) {
    // Crisp, flat 2D ink-on-paper tonearm with zero blurred shadows or gradients
    val inkColor = palette.primaryText
    val innerRodColor = if (palette.isLightTheme) Color(0xFF8C8B84) else Color(0xFF3C3C37)
    val mountRadius = 20.dp.toPx()
    drawCircle(
      color = palette.studioBackground,
      radius = mountRadius,
      center = pivot,
    )
    drawCircle(
      color = inkColor,
      radius = mountRadius,
      center = pivot,
      style = Stroke(width = 1.8.dp.toPx()),
    )
    drawCircle(
      color = inkColor,
      radius = 8.dp.toPx(),
      center = pivot,
    )

    // Counterweight rectangle
    val blockW = 20.dp.toPx()
    val blockH = 14.dp.toPx()
    drawRect(
      color = inkColor,
      topLeft = Offset(pivot.x - blockW * 0.5f, pivot.y - blockH * 0.45f),
      size = Size(blockW, blockH),
    )
    drawCircle(
      color = palette.studioBackground,
      radius = 3.5.dp.toPx(),
      center = pivot,
    )

    // Straight matte ink rod with crisp subtle inner contrast line
    drawLine(
      color = inkColor,
      start = rodStart,
      end = headshellMount,
      strokeWidth = 5.dp.toPx(),
      cap = StrokeCap.Butt,
    )
    drawLine(
      color = innerRodColor,
      start = rodStart,
      end = headshellMount,
      strokeWidth = 1.2.dp.toPx(),
      cap = StrokeCap.Butt,
    )

    // Angled crisp ink headshell
    drawLine(
      color = inkColor,
      start = headshellMount,
      end = headshellEnd,
      strokeWidth = 9.dp.toPx(),
      cap = StrokeCap.Square,
    )

    // Crisp stylus ring on active drag (no soft glow)
    if (isDragging) {
      drawCircle(
        color = inkColor,
        radius = 11.dp.toPx(),
        center = tip,
        style = Stroke(width = 1.5.dp.toPx()),
      )
    }
    drawCircle(
      color = palette.studioBackground,
      radius = 2.dp.toPx(),
      center = headshellEnd,
    )
    return
  }

  // Subtle recessed dark circle base under the pivot (no ornate plinth)
  val mountRadius = 21.dp.toPx()
  drawCircle(
    color = Color.Black.copy(alpha = 0.22f),
    radius = mountRadius + 4.dp.toPx(),
    center = pivot,
  )
  drawCircle(
    color = palette.tonearmBase,
    radius = mountRadius,
    center = pivot,
  )
  drawCircle(
    color = Color.White.copy(alpha = 0.06f),
    radius = mountRadius,
    center = pivot,
    style = Stroke(width = 1.dp.toPx()),
  )

  // Minimal dark counterweight block right above the pivot
  val blockW = 22.dp.toPx()
  val blockH = 16.dp.toPx()
  drawRoundRect(
    color = palette.headshellColor,
    topLeft = Offset(pivot.x - blockW * 0.5f, pivot.y - blockH * 0.45f),
    size = Size(blockW, blockH),
    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
  )

  // Soft shadow under the straight rod
  drawLine(
    color = Color.Black.copy(alpha = 0.28f),
    start = rodStart + Offset(2.dp.toPx(), 5.dp.toPx()),
    end = headshellMount + Offset(2.dp.toPx(), 5.dp.toPx()),
    strokeWidth = 5.dp.toPx(),
    cap = StrokeCap.Round,
  )

  // Silver/light-gray metallic tube
  drawLine(
    brush =
      Brush.linearGradient(
        colors = listOf(palette.tonearmMetalLight, palette.tonearmMetalDark, palette.tonearmMetalLight),
        start = rodStart - Offset(px * 3f, py * 3f),
        end = rodStart + Offset(px * 3f, py * 3f),
      ),
    start = rodStart,
    end = headshellMount,
    strokeWidth = 4.6.dp.toPx(),
    cap = StrokeCap.Round,
  )

  drawLine(
    color = Color.Black.copy(alpha = 0.28f),
    start = headshellMount + Offset(2.dp.toPx(), 4.dp.toPx()),
    end = headshellEnd + Offset(2.dp.toPx(), 4.dp.toPx()),
    strokeWidth = 10.dp.toPx(),
    cap = StrokeCap.Round,
  )
  drawLine(
    color = palette.headshellColor,
    start = headshellMount,
    end = headshellEnd,
    strokeWidth = 9.5.dp.toPx(),
    cap = StrokeCap.Round,
  )

  // Subtle stylus pin / glow only when actively dragging for tactile clarity
  if (isDragging) {
    drawCircle(
      color = palette.stylusGlow.copy(alpha = 0.45f),
      radius = 12.dp.toPx(),
      center = tip,
    )
  }
  drawCircle(
    color = palette.tonearmMetalLight.copy(alpha = 0.85f),
    radius = 2.dp.toPx(),
    center = headshellEnd,
  )
}

private fun computeTonearmAngleForGrooveRadius(
  pivot: Offset,
  platterCenter: Offset,
  armLength: Float,
  grooveRadius: Float,
): Float {
  val dx = platterCenter.x - pivot.x
  val dy = platterCenter.y - pivot.y
  val d = hypot(dx, dy).coerceAtLeast(1f)
  val baseAngle = atan2(dy, dx)
  val cosOffset =
    ((d * d + armLength * armLength - grooveRadius * grooveRadius) / (2f * d * armLength))
      .coerceIn(-1f, 1f)
  val offset = acos(cosOffset)
  return Math.toDegrees((baseAngle - offset).toDouble()).toFloat()
}

private fun normalizeAngleNear(angle: Float, reference: Float): Float {
  var result = angle
  while (result - reference > 180f) result -= 360f
  while (result - reference < -180f) result += 360f
  return result
}

private fun lerpFloat(start: Float, end: Float, fraction: Float): Float =
  start + (end - start) * fraction.coerceIn(0f, 1f)
