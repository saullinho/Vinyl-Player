package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.LedClockDefaults
import com.example.ui.theme.LocalTurntablePalette
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

val LED_COLOR_PRESETS: List<Pair<String, Long>> =
  listOf(
    "Tinta" to LedClockDefaults.DEFAULT_EINK_INK_ARGB,
    "Papel" to LedClockDefaults.DEFAULT_EINK_DARK_INK_ARGB,
    "Amarelo" to 0xFFF4E842L,
    "Branco" to 0xFFF4F4F5L,
    "Laranja" to 0xFFFF7A1AL,
    "Vermelho" to 0xFFEF4444L,
    "Verde" to 0xFF4ADE80L,
    "Azul" to 0xFF3B82F6L,
    "Ciano" to 0xFF22D3EEL,
    "Rosa" to 0xFFEC4899L,
  )

/**
 * Pure 5x7 dot-matrix LED font matching airport departure boards.
 * Each glyph row is encoded as a 5-bit mask (MSB = col 0, LSB = col 4).
 */
object LedMatrixFont {
  const val COLS = 5
  const val ROWS = 7

  private val glyphs: Map<Char, IntArray> =
    mapOf(
      '0' to intArrayOf(0b01110, 0b10001, 0b10011, 0b10101, 0b11001, 0b10001, 0b01110),
      '1' to intArrayOf(0b00100, 0b01100, 0b00100, 0b00100, 0b00100, 0b00100, 0b01110),
      '2' to intArrayOf(0b01110, 0b10001, 0b00001, 0b00110, 0b01000, 0b10000, 0b11111),
      '3' to intArrayOf(0b11110, 0b00001, 0b00001, 0b01110, 0b00001, 0b00001, 0b11110),
      '4' to intArrayOf(0b00010, 0b00110, 0b01010, 0b10010, 0b11111, 0b00010, 0b00010),
      '5' to intArrayOf(0b11111, 0b10000, 0b11110, 0b00001, 0b00001, 0b10001, 0b01110),
      '6' to intArrayOf(0b00110, 0b01000, 0b10000, 0b11110, 0b10001, 0b10001, 0b01110),
      '7' to intArrayOf(0b11111, 0b00001, 0b00010, 0b00100, 0b01000, 0b01000, 0b01000),
      '8' to intArrayOf(0b01110, 0b10001, 0b10001, 0b01110, 0b10001, 0b10001, 0b01110),
      '9' to intArrayOf(0b01110, 0b10001, 0b10001, 0b01111, 0b00001, 0b00010, 0b01100),
      ':' to intArrayOf(0b00000, 0b00100, 0b00100, 0b00000, 0b00100, 0b00100, 0b00000),
      '/' to intArrayOf(0b00001, 0b00010, 0b00010, 0b00100, 0b01000, 0b01000, 0b10000),
      '-' to intArrayOf(0b00000, 0b00000, 0b00000, 0b11111, 0b00000, 0b00000, 0b00000),
      '.' to intArrayOf(0b00000, 0b00000, 0b00000, 0b00000, 0b00000, 0b01100, 0b01100),
      ' ' to intArrayOf(0b00000, 0b00000, 0b00000, 0b00000, 0b00000, 0b00000, 0b00000),
      'A' to intArrayOf(0b01110, 0b10001, 0b10001, 0b11111, 0b10001, 0b10001, 0b10001),
      'B' to intArrayOf(0b11110, 0b10001, 0b10001, 0b11110, 0b10001, 0b10001, 0b11110),
      'C' to intArrayOf(0b01110, 0b10001, 0b10000, 0b10000, 0b10000, 0b10001, 0b01110),
      'D' to intArrayOf(0b11110, 0b10001, 0b10001, 0b10001, 0b10001, 0b10001, 0b11110),
      'E' to intArrayOf(0b11111, 0b10000, 0b10000, 0b11110, 0b10000, 0b10000, 0b11111),
      'F' to intArrayOf(0b11111, 0b10000, 0b10000, 0b11110, 0b10000, 0b10000, 0b10000),
      'G' to intArrayOf(0b01110, 0b10001, 0b10000, 0b10111, 0b10001, 0b10001, 0b01111),
      'H' to intArrayOf(0b10001, 0b10001, 0b10001, 0b11111, 0b10001, 0b10001, 0b10001),
      'I' to intArrayOf(0b01110, 0b00100, 0b00100, 0b00100, 0b00100, 0b00100, 0b01110),
      'J' to intArrayOf(0b00111, 0b00010, 0b00010, 0b00010, 0b10010, 0b10010, 0b01100),
      'K' to intArrayOf(0b10001, 0b10010, 0b10100, 0b11000, 0b10100, 0b10010, 0b10001),
      'L' to intArrayOf(0b10000, 0b10000, 0b10000, 0b10000, 0b10000, 0b10000, 0b11111),
      'M' to intArrayOf(0b10001, 0b11011, 0b10101, 0b10101, 0b10001, 0b10001, 0b10001),
      'N' to intArrayOf(0b10001, 0b11001, 0b10101, 0b10011, 0b10001, 0b10001, 0b10001),
      'O' to intArrayOf(0b01110, 0b10001, 0b10001, 0b10001, 0b10001, 0b10001, 0b01110),
      'P' to intArrayOf(0b11110, 0b10001, 0b10001, 0b11110, 0b10000, 0b10000, 0b10000),
      'Q' to intArrayOf(0b01110, 0b10001, 0b10001, 0b10001, 0b10101, 0b10010, 0b01101),
      'R' to intArrayOf(0b11110, 0b10001, 0b10001, 0b11110, 0b10100, 0b10010, 0b10001),
      'S' to intArrayOf(0b01111, 0b10000, 0b10000, 0b01110, 0b00001, 0b00001, 0b11110),
      'T' to intArrayOf(0b11111, 0b00100, 0b00100, 0b00100, 0b00100, 0b00100, 0b00100),
      'U' to intArrayOf(0b10001, 0b10001, 0b10001, 0b10001, 0b10001, 0b10001, 0b01110),
      'V' to intArrayOf(0b10001, 0b10001, 0b10001, 0b10001, 0b10001, 0b01010, 0b00100),
      'W' to intArrayOf(0b10001, 0b10001, 0b10001, 0b10101, 0b10101, 0b11011, 0b10001),
      'X' to intArrayOf(0b10001, 0b10001, 0b01010, 0b00100, 0b01010, 0b10001, 0b10001),
      'Y' to intArrayOf(0b10001, 0b10001, 0b01010, 0b00100, 0b00100, 0b00100, 0b00100),
      'Z' to intArrayOf(0b11111, 0b00001, 0b00010, 0b00100, 0b01000, 0b10000, 0b11111),
    )

  private val blankGlyph = IntArray(ROWS)

  fun normalizeChar(ch: Char): Char {
    return when (ch.uppercaseChar()) {
      'Á', 'À', 'Â', 'Ã' -> 'A'
      'É', 'Ê' -> 'E'
      'Í' -> 'I'
      'Ó', 'Ô', 'Õ' -> 'O'
      'Ú', 'Ü' -> 'U'
      'Ç' -> 'C'
      else -> ch.uppercaseChar()
    }
  }

  fun glyphFor(ch: Char): IntArray = glyphs[normalizeChar(ch)] ?: blankGlyph

  fun isDotLit(ch: Char, col: Int, row: Int): Boolean {
    if (col !in 0 until COLS || row !in 0 until ROWS) return false
    val mask = glyphFor(ch)[row]
    return ((mask shr (COLS - 1 - col)) and 1) == 1
  }
}

data class FormattedLedClock(
  val timeText: String,
  val colonVisible: Boolean,
  val amPmText: String?,
  val dateText: String,
)

private val WEEKDAYS_PT = arrayOf("DOM", "SEG", "TER", "QUA", "QUI", "SEX", "SAB")
private val MONTHS_PT =
  arrayOf("JAN", "FEV", "MAR", "ABR", "MAI", "JUN", "JUL", "AGO", "SET", "OUT", "NOV", "DEZ")

fun formatLedClock(
  timeMillis: Long,
  use24Hour: Boolean,
  showSeconds: Boolean,
  blinkColon: Boolean,
): FormattedLedClock {
  val cal = Calendar.getInstance().apply { timeInMillis = timeMillis }
  val hour24 = cal.get(Calendar.HOUR_OF_DAY)
  val minute = cal.get(Calendar.MINUTE)
  val second = cal.get(Calendar.SECOND)

  val displayHour =
    if (use24Hour) {
      hour24
    } else {
      val h12 = hour24 % 12
      if (h12 == 0) 12 else h12
    }

  val amPm =
    if (use24Hour) null
    else if (hour24 < 12) "AM" else "PM"

  val colonOn = !blinkColon || (second % 2 == 0)

  val timeText =
    if (showSeconds) {
      String.format(Locale.US, "%02d:%02d:%02d", displayHour, minute, second)
    } else {
      String.format(Locale.US, "%02d:%02d", displayHour, minute)
    }

  val dow = WEEKDAYS_PT[(cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)]
  val dom = cal.get(Calendar.DAY_OF_MONTH)
  val month = MONTHS_PT[cal.get(Calendar.MONTH).coerceIn(0, 11)]
  val dateText = String.format(Locale.US, "%s %02d %s", dow, dom, month)

  return FormattedLedClock(
    timeText = timeText,
    colonVisible = colonOn,
    amPmText = amPm,
    dateText = dateText,
  )
}

private fun measureMatrixWidthDots(text: String): Float {
  if (text.isEmpty()) return 0f
  var sum = 0f
  text.forEachIndexed { idx, ch ->
    val cols = if (ch == ':') 3 else LedMatrixFont.COLS
    sum += cols + (cols - 1) * 0.24f
    if (idx < text.lastIndex) sum += 1.15f
  }
  return sum
}

@Composable
fun LedMatrixText(
  text: String,
  color: Color,
  dotSize: Dp,
  modifier: Modifier = Modifier,
  hideColonDots: Boolean = false,
  offAlpha: Float = 0.12f,
  drawDotShadow: Boolean = true,
  offDotColor: Color? = null,
) {
  val density = LocalDensity.current
  val dotPx = with(density) { dotSize.toPx() }
  val gapPx = dotPx * 0.24f
  val charGapPx = dotPx * 1.15f
  val stepPx = dotPx + gapPx

  val glyphWidthsCols =
    remember(text) {
      text.map { ch ->
        if (ch == ':') 3 else LedMatrixFont.COLS
      }
    }

  val totalWidthPx =
    remember(text, dotPx) {
      if (text.isEmpty()) 0f
      else {
        var sum = 0f
        glyphWidthsCols.forEachIndexed { idx, cols ->
          sum += cols * dotPx + (cols - 1) * gapPx
          if (idx < glyphWidthsCols.lastIndex) sum += charGapPx
        }
        sum
      }
    }
  val totalHeightPx = LedMatrixFont.ROWS * dotPx + (LedMatrixFont.ROWS - 1) * gapPx

  val widthDp = with(density) { totalWidthPx.toDp() }
  val heightDp = with(density) { totalHeightPx.toDp() }

  Canvas(modifier = modifier.size(width = widthDp, height = heightDp)) {
    val corner = CornerRadius(dotPx * 0.24f, dotPx * 0.24f)
    val dimColor = offDotColor ?: color.copy(alpha = offAlpha)
    val shadowColor = Color.Black.copy(alpha = 0.45f)
    val shadowShiftX = dotPx * 0.16f
    val shadowShiftY = dotPx * 0.20f
    var cursorX = 0f

    text.forEachIndexed { charIndex, rawChar ->
      val cols = glyphWidthsCols[charIndex]
      val colOffset = if (rawChar == ':') 1 else 0
      val suppressLit = hideColonDots && rawChar == ':'

      for (row in 0 until LedMatrixFont.ROWS) {
        val y = row * stepPx
        for (localCol in 0 until cols) {
          val x = cursorX + localCol * stepPx
          val fontCol = localCol + colOffset
          val lit = !suppressLit && LedMatrixFont.isDotLit(rawChar, fontCol, row)
          if (lit && drawDotShadow) {
            drawRoundRect(
              color = shadowColor,
              topLeft = Offset(x + shadowShiftX, y + shadowShiftY),
              size = Size(dotPx, dotPx),
              cornerRadius = corner,
            )
          }
          drawRoundRect(
            color = if (lit) color else dimColor,
            topLeft = Offset(x, y),
            size = Size(dotPx, dotPx),
            cornerRadius = corner,
          )
        }
      }

      cursorX += cols * dotPx + (cols - 1) * gapPx + charGapPx
    }
  }
}

private const val BASE_CLOCK_DOT_DP = 2.4f

@Composable
fun LiveLedClockContent(
  showSeconds: Boolean,
  showDate: Boolean,
  blinkColon: Boolean,
  use24Hour: Boolean,
  scale: Float,
  colorArgb: Long,
  modifier: Modifier = Modifier,
  maxWidthDp: Dp? = null,
  maxHeightDp: Dp? = null,
) {
  var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

  // Tick precisely once per second so the rotating vinyl animation never recomposes from clock ticks
  LaunchedEffect(Unit) {
    while (true) {
      nowMillis = System.currentTimeMillis()
      val waitMs = (1000L - (nowMillis % 1000L)).coerceIn(50L, 1000L)
      delay(waitMs)
    }
  }

  val formatted =
    remember(nowMillis / 1000L, use24Hour, showSeconds, blinkColon) {
      formatLedClock(
        timeMillis = nowMillis,
        use24Hour = use24Hour,
        showSeconds = showSeconds,
        blinkColon = blinkColon,
      )
    }

  val clampedScale = scale.coerceIn(LedClockDefaults.MIN_SCALE, LedClockDefaults.MAX_SCALE)
  val hPadDp = (8f * clampedScale).coerceIn(4f, 18f).dp
  val vPadDp = (5f * clampedScale).coerceIn(3f, 12f).dp

  val mainDots = measureMatrixWidthDots(formatted.timeText)
  val amPmDots = if (formatted.amPmText != null) measureMatrixWidthDots(formatted.amPmText) * 0.50f + 1.4f else 0f
  val dateDots = if (showDate) measureMatrixWidthDots(formatted.dateText) * 0.50f else 0f
  val requiredDotsWidth = maxOf(mainDots + amPmDots, dateDots).coerceAtLeast(1f)
  val requiredDotsHeight = if (showDate) 14.2f else 8.6f

  val rawDotDp = BASE_CLOCK_DOT_DP * clampedScale
  val maxByWidth =
    if (maxWidthDp != null) {
      val availForDots = (maxWidthDp - hPadDp * 2f).value.coerceAtLeast(12f)
      availForDots / requiredDotsWidth
    } else {
      rawDotDp
    }
  val maxByHeight =
    if (maxHeightDp != null) {
      val availForDots = (maxHeightDp - vPadDp * 2f).value.coerceAtLeast(12f)
      availForDots / requiredDotsHeight
    } else {
      rawDotDp
    }
  val fittedDotDp = minOf(rawDotDp, maxByWidth, maxByHeight).dp

  val palette = LocalTurntablePalette.current
  val isEink = palette.isEink
  val subDotDp = fittedDotDp * 0.50f
  val color = Color(colorArgb.toInt())
  val cornerRadius = if (isEink) 2.dp else (8f * clampedScale).coerceIn(6f, 20f).dp
  val clockShape = RoundedCornerShape(cornerRadius)
  val einkOffDotColor =
    if (isEink) {
      if (palette.isLightTheme) Color(0xFFC3C2BA) else Color(0xFF383834)
    } else null

  val containerModifier =
    if (isEink) {
      modifier
        .clip(clockShape)
        .background(palette.cardSurface.copy(alpha = 0.94f))
        .border(1.5.dp, palette.cardBorder, clockShape)
        .padding(horizontal = hPadDp, vertical = vPadDp)
    } else {
      modifier
        .shadow(
          elevation = (4f * clampedScale.coerceIn(0.6f, 2.2f)).dp,
          shape = clockShape,
          ambientColor = Color.Black.copy(alpha = 0.45f),
          spotColor = Color.Black.copy(alpha = 0.55f),
        )
        .clip(clockShape)
        .background(Color.Black.copy(alpha = 0.26f))
        .padding(horizontal = hPadDp, vertical = vPadDp)
    }

  Column(
    modifier = containerModifier,
    horizontalAlignment = Alignment.Start,
    verticalArrangement = Arrangement.spacedBy(fittedDotDp * 1.35f),
  ) {
    Row(
      verticalAlignment = Alignment.Bottom,
      horizontalArrangement = Arrangement.spacedBy(fittedDotDp * 1.35f),
    ) {
      LedMatrixText(
        text = formatted.timeText,
        color = color,
        dotSize = fittedDotDp,
        hideColonDots = !formatted.colonVisible,
        drawDotShadow = !isEink,
        offDotColor = einkOffDotColor,
      )
      if (formatted.amPmText != null) {
        LedMatrixText(
          text = formatted.amPmText,
          color = color,
          dotSize = subDotDp,
          drawDotShadow = !isEink,
          offDotColor = einkOffDotColor,
          modifier = Modifier.padding(bottom = fittedDotDp * 0.25f),
        )
      }
    }

    if (showDate) {
      LedMatrixText(
        text = formatted.dateText,
        color = color,
        dotSize = subDotDp,
        drawDotShadow = !isEink,
        offDotColor = einkOffDotColor,
      )
    }
  }
}

/**
 * Free-floating LED clock overlay supporting:
 * - Expanded touch hitbox (+24.dp around all sides, clamped to safe container bounds)
 * - Priority 1-finger drag and 2-finger pinch continuous zoom (0.3x to 8.0x) in one gesture loop
 * - Fixed center-point anchoring during pinch (scales symmetrically around clock center)
 * - Clamped within screen safe bounds so it never exits or hides behind system bars
 * - Zero touch interference outside the expanded clock hitbox
 */
@Composable
fun FreeDraggableResizableLedClock(
  showSeconds: Boolean,
  showDate: Boolean,
  blinkColon: Boolean,
  use24Hour: Boolean,
  isLandscape: Boolean,
  xFraction: Float,
  yFraction: Float,
  scale: Float,
  colorArgb: Long,
  onCommitPlacement: (xFraction: Float, yFraction: Float, scale: Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val haptics = LocalHapticFeedback.current
  val currentOnCommit by rememberUpdatedState(onCommitPlacement)

  var isGestureActive by remember(isLandscape) { mutableStateOf(false) }
  var liveX by remember(isLandscape) { mutableFloatStateOf(xFraction.coerceIn(0f, 1f)) }
  var liveY by remember(isLandscape) { mutableFloatStateOf(yFraction.coerceIn(0f, 1f)) }
  var liveScale by remember(isLandscape) {
    mutableFloatStateOf(scale.coerceIn(LedClockDefaults.MIN_SCALE, LedClockDefaults.MAX_SCALE))
  }
  var liveCenterX by remember(isLandscape) { mutableFloatStateOf(0f) }
  var liveCenterY by remember(isLandscape) { mutableFloatStateOf(0f) }
  var visualSizePx by remember { mutableStateOf(IntSize.Zero) }
  val touchBoxCoordsHolder = remember {
    object {
      var coords: LayoutCoordinates? = null
    }
  }

  LaunchedEffect(xFraction, yFraction, scale, isLandscape) {
    if (!isGestureActive) {
      liveX = xFraction.coerceIn(0f, 1f)
      liveY = yFraction.coerceIn(0f, 1f)
      liveScale = scale.coerceIn(LedClockDefaults.MIN_SCALE, LedClockDefaults.MAX_SCALE)
    }
  }

  val currentLiveX by rememberUpdatedState(liveX)
  val currentLiveY by rememberUpdatedState(liveY)
  val currentLiveScale by rememberUpdatedState(liveScale)

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val containerMaxWidth = maxWidth
    val containerMaxHeight = maxHeight
    val containerWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
    val containerHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
    val touchPadPx = with(density) { 24.dp.toPx() }

    val currentContainerWidth by rememberUpdatedState(containerWidthPx)
    val currentContainerHeight by rememberUpdatedState(containerHeightPx)
    val currentVisualSize by rememberUpdatedState(visualSizePx)

    val visualW = visualSizePx.width.toFloat()
    val visualH = visualSizePx.height.toFloat()
    val maxLeft = (containerWidthPx - visualW).coerceAtLeast(0f)
    val maxTop = (containerHeightPx - visualH).coerceAtLeast(0f)

    val visualLeftPx =
      if (isGestureActive) {
        (liveCenterX - visualW / 2f).coerceIn(0f, maxLeft)
      } else {
        liveX * maxLeft
      }
    val visualTopPx =
      if (isGestureActive) {
        (liveCenterY - visualH / 2f).coerceIn(0f, maxTop)
      } else {
        liveY * maxTop
      }

    // Expanded hitbox >= 24.dp around the clock visual, clamped inside container bounds
    val touchLeftPx = (visualLeftPx - touchPadPx).coerceAtLeast(0f)
    val touchTopPx = (visualTopPx - touchPadPx).coerceAtLeast(0f)
    val touchRightPx = (visualLeftPx + visualW + touchPadPx).coerceAtMost(containerWidthPx)
    val touchBottomPx = (visualTopPx + visualH + touchPadPx).coerceAtMost(containerHeightPx)
    val touchWidthDp = with(density) { (touchRightPx - touchLeftPx).coerceAtLeast(1f).toDp() }
    val touchHeightDp = with(density) { (touchBottomPx - touchTopPx).coerceAtLeast(1f).toDp() }

    Box(
      modifier =
        Modifier
          .offset { IntOffset(touchLeftPx.roundToInt(), touchTopPx.roundToInt()) }
          .size(width = touchWidthDp, height = touchHeightDp)
          .onPlaced { coords ->
            touchBoxCoordsHolder.coords = coords
          }
          .pointerInput(isLandscape) {
            val touchSlop = viewConfiguration.touchSlop
            awaitEachGesture {
              val down = awaitFirstDown(requireUnconsumed = false)
              val downOrigin =
                touchBoxCoordsHolder.coords?.takeIf { it.isAttached }?.positionInParent()
                  ?: Offset.Zero
              val prevParentPositions = mutableMapOf<PointerId, Offset>()
              prevParentPositions[down.id] = downOrigin + down.position

              val w0 = currentVisualSize.width.toFloat()
              val h0 = currentVisualSize.height.toFloat()
              val maxX0 = (currentContainerWidth - w0).coerceAtLeast(0f)
              val maxY0 = (currentContainerHeight - h0).coerceAtLeast(0f)
              liveCenterX = currentLiveX * maxX0 + w0 / 2f
              liveCenterY = currentLiveY * maxY0 + h0 / 2f
              liveScale = currentLiveScale

              var gestureStarted = false
              var accumPreSlopPan = Offset.Zero

              while (true) {
                val event = awaitPointerEvent()
                val pressed = event.changes.filter { it.pressed }
                if (pressed.isEmpty()) break

                val origin =
                  touchBoxCoordsHolder.coords?.takeIf { it.isAttached }?.positionInParent()
                    ?: Offset.Zero
                val currParentPositions = mutableMapOf<PointerId, Offset>()
                pressed.forEach { ch ->
                  currParentPositions[ch.id] = origin + ch.position
                }

                val sharedIds = pressed.map { it.id }.filter { prevParentPositions.containsKey(it) }
                if (!gestureStarted && pressed.size >= 2) {
                  gestureStarted = true
                  isGestureActive = true
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }

                if (sharedIds.isNotEmpty()) {
                  val count = sharedIds.size.toFloat()
                  val prevCentroid =
                    sharedIds.fold(Offset.Zero) { acc, id -> acc + prevParentPositions[id]!! } / count
                  val currCentroid =
                    sharedIds.fold(Offset.Zero) { acc, id -> acc + currParentPositions[id]!! } / count
                  val pan = currCentroid - prevCentroid

                  val zoom =
                    if (sharedIds.size >= 2) {
                      val prevDist =
                        sharedIds.fold(0f) { acc, id ->
                          acc + (prevParentPositions[id]!! - prevCentroid).getDistance()
                        } / count
                      val currDist =
                        sharedIds.fold(0f) { acc, id ->
                          acc + (currParentPositions[id]!! - currCentroid).getDistance()
                        } / count
                      if (prevDist > 1.5f && currDist > 1.5f) {
                        (currDist / prevDist).coerceIn(0.6f, 1.65f)
                      } else {
                        1f
                      }
                    } else {
                      1f
                    }

                  if (!gestureStarted) {
                    accumPreSlopPan += pan
                    if (accumPreSlopPan.getDistance() > touchSlop * 0.4f) {
                      gestureStarted = true
                      isGestureActive = true
                      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                      val w = currentVisualSize.width.toFloat()
                      val h = currentVisualSize.height.toFloat()
                      val minCx = (w / 2f).coerceAtMost(currentContainerWidth / 2f)
                      val maxCx = (currentContainerWidth - w / 2f).coerceAtLeast(currentContainerWidth / 2f)
                      val minCy = (h / 2f).coerceAtMost(currentContainerHeight / 2f)
                      val maxCy = (currentContainerHeight - h / 2f).coerceAtLeast(currentContainerHeight / 2f)
                      liveCenterX = (liveCenterX + accumPreSlopPan.x).coerceIn(minCx, maxCx)
                      liveCenterY = (liveCenterY + accumPreSlopPan.y).coerceIn(minCy, maxCy)
                      pressed.forEach { it.consume() }
                    }
                  } else {
                    liveScale =
                      (liveScale * zoom).coerceIn(
                        LedClockDefaults.MIN_SCALE,
                        LedClockDefaults.MAX_SCALE,
                      )
                    val w = currentVisualSize.width.toFloat()
                    val h = currentVisualSize.height.toFloat()
                    val minCx = (w / 2f).coerceAtMost(currentContainerWidth / 2f)
                    val maxCx = (currentContainerWidth - w / 2f).coerceAtLeast(currentContainerWidth / 2f)
                    val minCy = (h / 2f).coerceAtMost(currentContainerHeight / 2f)
                    val maxCy = (currentContainerHeight - h / 2f).coerceAtLeast(currentContainerHeight / 2f)
                    liveCenterX = (liveCenterX + pan.x).coerceIn(minCx, maxCx)
                    liveCenterY = (liveCenterY + pan.y).coerceIn(minCy, maxCy)
                    pressed.forEach { it.consume() }
                  }
                }

                prevParentPositions.clear()
                prevParentPositions.putAll(currParentPositions)
              }

              if (gestureStarted) {
                val finalW = currentVisualSize.width.toFloat()
                val finalH = currentVisualSize.height.toFloat()
                val finalMaxX = (currentContainerWidth - finalW).coerceAtLeast(0f)
                val finalMaxY = (currentContainerHeight - finalH).coerceAtLeast(0f)
                val committedLeft = (liveCenterX - finalW / 2f).coerceIn(0f, finalMaxX)
                val committedTop = (liveCenterY - finalH / 2f).coerceIn(0f, finalMaxY)
                val committedX =
                  if (finalMaxX > 0.5f) (committedLeft / finalMaxX).coerceIn(0f, 1f)
                  else currentLiveX
                val committedY =
                  if (finalMaxY > 0.5f) (committedTop / finalMaxY).coerceIn(0f, 1f)
                  else currentLiveY
                liveX = committedX
                liveY = committedY
                isGestureActive = false
                currentOnCommit(committedX, committedY, liveScale)
              }
            }
          }
          .testTag("led_corner_clock"),
    ) {
      LiveLedClockContent(
        showSeconds = showSeconds,
        showDate = showDate,
        blinkColon = blinkColon,
        use24Hour = use24Hour,
        scale = liveScale,
        colorArgb = colorArgb,
        maxWidthDp = containerMaxWidth,
        maxHeightDp = containerMaxHeight,
        modifier =
          Modifier
            .offset {
              IntOffset(
                x = (visualLeftPx - touchLeftPx).roundToInt(),
                y = (visualTopPx - touchTopPx).roundToInt(),
              )
            }
            .onSizeChanged { visualSizePx = it }
            .testTag("led_corner_clock_visual"),
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LedColorPickerControls(
  selectedColorArgb: Long,
  onColorSelected: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTurntablePalette.current
  val initialHsv =
    remember(selectedColorArgb) {
      FloatArray(3).also { android.graphics.Color.colorToHSV(selectedColorArgb.toInt(), it) }
    }

  var hue by remember(selectedColorArgb) { mutableFloatStateOf(initialHsv[0]) }
  var sat by remember(selectedColorArgb) { mutableFloatStateOf(initialHsv[1]) }
  var value by remember(selectedColorArgb) { mutableFloatStateOf(initialHsv[2]) }
  var hexText by
    remember(selectedColorArgb) {
      mutableStateOf(String.format(Locale.US, "#%06X", (selectedColorArgb and 0xFFFFFFL).toInt()))
    }

  fun commitHsv(h: Float, s: Float, v: Float) {
    val rgbInt = android.graphics.Color.HSVToColor(floatArrayOf(h, s, v))
    val argbLong = (rgbInt.toLong() and 0x00FFFFFFL) or 0xFF000000L
    hexText = String.format(Locale.US, "#%06X", (argbLong and 0xFFFFFFL).toInt())
    onColorSelected(argbLong)
  }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // 8 LED color presets
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      LED_COLOR_PRESETS.forEach { (name, presetArgb) ->
        val selected = (selectedColorArgb and 0xFFFFFFL) == (presetArgb and 0xFFFFFFL)
        val swatchColor = Color(presetArgb.toInt())
        Box(
          modifier =
            Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(swatchColor)
              .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) palette.primaryText else palette.cardBorder,
                shape = CircleShape,
              )
              .clickable { onColorSelected(presetArgb) }
              .testTag("led_color_preset_$name"),
          contentAlignment = Alignment.Center,
        ) {
          if (selected) {
            val luminance =
              (swatchColor.red * 0.299f + swatchColor.green * 0.587f + swatchColor.blue * 0.114f)
            Icon(
              imageVector = Icons.Default.Check,
              contentDescription = name,
              tint = if (luminance > 0.6f) Color.Black else Color.White,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }

    // Free HSV color selector + hex code input
    val pickerShape = RoundedCornerShape(if (palette.isEink) 2.dp else 14.dp)
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .clip(pickerShape)
          .background(palette.cardSurfaceElevated.copy(alpha = if (palette.isEink) 1f else 0.65f))
          .then(
            if (palette.isEink) Modifier.border(1.5.dp, palette.cardBorder, pickerShape)
            else Modifier
          )
          .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = stringResource(R.string.clock_color_hue_label),
        style = MaterialTheme.typography.labelMedium,
        color = palette.secondaryText,
      )

      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(26.dp)
            .clip(RoundedCornerShape(50))
            .background(
              Brush.horizontalGradient(
                listOf(
                  Color.Red,
                  Color.Yellow,
                  Color.Green,
                  Color.Cyan,
                  Color.Blue,
                  Color.Magenta,
                  Color.Red,
                )
              )
            )
            .pointerInput(Unit) {
              detectTapGestures { offset ->
                val nextHue = ((offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)) * 360f
                hue = nextHue
                commitHsv(nextHue, sat.coerceAtLeast(0.30f), value.coerceAtLeast(0.65f))
              }
            }
            .pointerInput(Unit) {
              detectDragGestures { change, _ ->
                change.consume()
                val nextHue =
                  ((change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)) * 360f
                hue = nextHue
                commitHsv(nextHue, sat.coerceAtLeast(0.30f), value.coerceAtLeast(0.65f))
              }
            }
      )

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "Sat",
          style = MaterialTheme.typography.labelSmall,
          color = palette.secondaryText,
          modifier = Modifier.width(30.dp),
        )
        Slider(
          value = sat,
          onValueChange = {
            sat = it
            commitHsv(hue, sat, value)
          },
          colors =
            SliderDefaults.colors(
              thumbColor = Color(selectedColorArgb.toInt()),
              activeTrackColor = Color(selectedColorArgb.toInt()),
            ),
          modifier = Modifier.weight(1f),
        )
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "Luz",
          style = MaterialTheme.typography.labelSmall,
          color = palette.secondaryText,
          modifier = Modifier.width(30.dp),
        )
        Slider(
          value = value,
          onValueChange = {
            value = it
            commitHsv(hue, sat, value)
          },
          colors =
            SliderDefaults.colors(
              thumbColor = Color(selectedColorArgb.toInt()),
              activeTrackColor = Color(selectedColorArgb.toInt()),
            ),
          modifier = Modifier.weight(1f),
        )
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier =
            Modifier
              .size(32.dp)
              .clip(CircleShape)
              .background(Color(selectedColorArgb.toInt()))
              .border(1.5.dp, palette.primaryText, CircleShape)
        )
        OutlinedTextField(
          value = hexText,
          onValueChange = { raw ->
            val cleaned = raw.uppercase(Locale.US).take(7)
            hexText = cleaned
            val hexDigits = cleaned.removePrefix("#")
            if (hexDigits.length == 6 && hexDigits.all { it in '0'..'9' || it in 'A'..'F' }) {
              val parsedRgb = hexDigits.toLong(16)
              onColorSelected(0xFF000000L or parsedRgb)
            }
          },
          label = { Text(stringResource(R.string.clock_color_hex_hint)) },
          singleLine = true,
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = palette.accent,
              unfocusedBorderColor = palette.cardBorder,
              focusedTextColor = palette.primaryText,
              unfocusedTextColor = palette.primaryText,
            ),
          modifier = Modifier.weight(1f).testTag("led_color_hex_input"),
        )
      }
    }
  }
}
