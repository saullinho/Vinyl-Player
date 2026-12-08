package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.model.DiscTransitionStyle
import com.example.model.LedClockDefaults
import com.example.model.RepeatModeOption
import com.example.model.VinylDiscStyle
import com.example.model.VinylLabelStyle
import com.example.ui.VinylPlayerUiState
import com.example.ui.theme.LocalTurntablePalette
import com.example.ui.theme.toEinkGrayscale
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAndAudioSheet(
  uiState: VinylPlayerUiState,
  isLandscape: Boolean,
  onSelectDiscStyle: (VinylDiscStyle) -> Unit,
  onSelectLabelStyle: (VinylLabelStyle) -> Unit,
  onPickCustomLabelImage: () -> Unit,
  onClearCustomLabel: () -> Unit,
  onSelectDiscTransitionStyle: (DiscTransitionStyle) -> Unit,
  onOpenNotificationAccessSettings: () -> Unit,
  onVolumeChange: (Float) -> Unit,
  onToggleCrackle: () -> Unit,
  onCrackleIntensityChange: (Float) -> Unit,
  onToggleShuffle: () -> Unit,
  onCycleRepeat: () -> Unit,
  onToggleClock: () -> Unit,
  onSetClockShowSeconds: (Boolean) -> Unit,
  onSetClockShowDate: (Boolean) -> Unit,
  onSetClockBlinkColon: (Boolean) -> Unit,
  onSetClockUse24Hour: (Boolean) -> Unit,
  onSetClockScale: (Boolean, Float) -> Unit,
  onCenterClock: (Boolean) -> Unit,
  onResetClockPlacement: (Boolean) -> Unit,
  onSetClockColorArgb: (Long) -> Unit,
  onDismiss: () -> Unit,
) {
  val palette = LocalTurntablePalette.current
  val isEink = palette.isEink
  val prefs = uiState.preferences
  val effectiveClockColorArgb = prefs.effectiveClockColorArgb()
  val cardCorner = if (isEink) 2.dp else 18.dp
  val subCardCorner = if (isEink) 2.dp else 16.dp
  val buttonCorner = if (isEink) 2.dp else 12.dp
  val cardStrokeWidth = if (isEink) 1.5.dp else 1.dp

  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape =
      if (isEink) RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp)
      else BottomSheetDefaults.ExpandedShape,
    tonalElevation = 0.dp,
    containerColor = palette.cardSurface,
    contentColor = palette.primaryText,
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Text(
        text = stringResource(R.string.settings_sheet_title),
        style = MaterialTheme.typography.headlineMedium,
        color = palette.primaryText,
      )

      // 1. Vinyl Disc Style (7 styles with visual previews, independent of color themes)
      SectionHeader(title = stringResource(R.string.settings_disc_style_section))

      LazyRow(
        modifier = Modifier.fillMaxWidth().testTag("disc_style_picker_row"),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(horizontal = 2.dp),
      ) {
        items(VinylDiscStyle.entries, key = { it.id }) { style ->
          DiscStylePreviewCard(
            discStyle = style,
            selected = prefs.discStyle == style,
            onClick = { onSelectDiscStyle(style) },
          )
        }
      }

      Text(
        text = stringResource(prefs.discStyle.descriptionRes),
        style = MaterialTheme.typography.bodySmall,
        color = palette.secondaryText,
      )

      // 1a. Vinyl Center Label Style (Album Art / Classic Light Paper / Custom Gallery Image)
      SectionHeader(title = stringResource(R.string.settings_label_style_section))

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LabelStyleOptionRow(
          title = stringResource(R.string.label_style_album_art),
          subtitle = stringResource(R.string.label_style_album_art_desc),
          icon = Icons.Default.Album,
          selected = prefs.labelStyle == VinylLabelStyle.ALBUM_ART,
          isClassicPreview = false,
          onClick = { onSelectLabelStyle(VinylLabelStyle.ALBUM_ART) },
          modifier = Modifier.testTag("label_style_album_art_option"),
        )
        LabelStyleOptionRow(
          title = stringResource(R.string.label_style_classic_paper),
          subtitle = stringResource(R.string.label_style_classic_paper_desc),
          icon = Icons.Default.RadioButtonChecked,
          selected = prefs.labelStyle == VinylLabelStyle.CLASSIC_PAPER,
          isClassicPreview = true,
          onClick = { onSelectLabelStyle(VinylLabelStyle.CLASSIC_PAPER) },
          modifier = Modifier.testTag("label_style_classic_paper_option"),
        )

        // Custom Center Label Gallery Photo Picker + Reset
        val hasCustomLabel = !prefs.customLabelImagePath.isNullOrBlank() || uiState.customLabelBitmap != null
        Surface(
          shape = RoundedCornerShape(subCardCorner),
          color = palette.studioBackgroundBottom,
          border = BorderStroke(cardStrokeWidth, if (hasCustomLabel) palette.accent else palette.cardBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Box(
                modifier =
                  Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(palette.cardSurfaceElevated)
                    .border(cardStrokeWidth, palette.cardBorder, CircleShape),
                contentAlignment = Alignment.Center,
              ) {
                val customBmp = uiState.customLabelBitmap
                if (customBmp != null) {
                  val imgBmp = remember(customBmp) { customBmp.asImageBitmap() }
                  val einkFilter = remember(isEink) { if (isEink) einkColorEpaperColorFilter() else null }
                  Image(
                    bitmap = imgBmp,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    colorFilter = einkFilter,
                    modifier = Modifier.fillMaxSize(),
                  )
                } else {
                  Icon(
                    imageVector = Icons.Default.PhotoLibrary,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }

              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text =
                    stringResource(
                      if (hasCustomLabel) R.string.label_custom_gallery_change
                      else R.string.label_custom_gallery_pick
                    ),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = palette.primaryText,
                )
                Text(
                  text =
                    stringResource(
                      if (hasCustomLabel) R.string.label_custom_gallery_active
                      else R.string.label_custom_gallery_hint
                    ),
                  style = MaterialTheme.typography.bodySmall,
                  color = palette.secondaryText,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = onPickCustomLabelImage,
                shape = RoundedCornerShape(buttonCorner),
                border = BorderStroke(cardStrokeWidth, palette.accent),
                modifier = Modifier.weight(1f).testTag("pick_custom_label_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.PhotoLibrary,
                  contentDescription = null,
                  tint = palette.accent,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text =
                    stringResource(
                      if (hasCustomLabel) R.string.label_custom_gallery_change
                      else R.string.label_custom_gallery_pick
                    ),
                  style = MaterialTheme.typography.labelLarge,
                  color = palette.accent,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              if (hasCustomLabel) {
                OutlinedButton(
                  onClick = onClearCustomLabel,
                  shape = RoundedCornerShape(buttonCorner),
                  border = BorderStroke(cardStrokeWidth, palette.cardBorder),
                  modifier = Modifier.testTag("reset_custom_label_button"),
                ) {
                  Icon(
                    imageVector = Icons.Default.RestartAlt,
                    contentDescription = null,
                    tint = palette.primaryText,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = stringResource(R.string.label_custom_gallery_reset),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.primaryText,
                    maxLines = 1,
                  )
                }
              }
            }
          }
        }
      }

      // 1b. Disc Track Transition Style (Page Turn vs Slide)
      SectionHeader(title = stringResource(R.string.settings_transition_section))

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TransitionStyleOptionRow(
          title = stringResource(R.string.transition_style_page_turn),
          subtitle = stringResource(R.string.transition_style_page_turn_desc),
          icon = Icons.AutoMirrored.Filled.MenuBook,
          selected = prefs.discTransitionStyle == DiscTransitionStyle.PAGE_TURN,
          onClick = { onSelectDiscTransitionStyle(DiscTransitionStyle.PAGE_TURN) },
          modifier = Modifier.testTag("transition_style_page_turn_option"),
        )
        TransitionStyleOptionRow(
          title = stringResource(R.string.transition_style_slide),
          subtitle = stringResource(R.string.transition_style_slide_desc),
          icon = Icons.Default.SwapHoriz,
          selected = prefs.discTransitionStyle == DiscTransitionStyle.SLIDE,
          onClick = { onSelectDiscTransitionStyle(DiscTransitionStyle.SLIDE) },
          modifier = Modifier.testTag("transition_style_slide_option"),
        )
      }

      // 2. LED Dot-Matrix Corner Clock Settings & Live Preview
      SectionHeader(title = stringResource(R.string.settings_clock_section))

      Surface(
        shape = RoundedCornerShape(cardCorner),
        color = palette.studioBackgroundBottom,
        border = BorderStroke(cardStrokeWidth, palette.cardBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          // Live LED clock preview over compatible dark or paper background
          val previewShape = RoundedCornerShape(if (isEink) 2.dp else 14.dp)
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(previewShape)
                .background(if (isEink) palette.studioBackground else Color(0xFF1A1A1C))
                .then(
                  if (isEink) Modifier.border(1.5.dp, palette.cardBorder, previewShape)
                  else Modifier
                )
                .padding(vertical = 14.dp, horizontal = 16.dp),
            contentAlignment = Alignment.Center,
          ) {
            LiveLedClockContent(
              showSeconds = prefs.clockShowSeconds,
              showDate = prefs.clockShowDate,
              blinkColon = prefs.clockBlinkColon,
              use24Hour = prefs.clockUse24Hour,
              scale = prefs.clockScale(isLandscape).coerceIn(0.6f, 2.2f),
              colorArgb = effectiveClockColorArgb,
            )
          }

          // Clock on/off switch
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Default.Schedule,
                contentDescription = null,
                tint = if (prefs.clockEnabled) Color(effectiveClockColorArgb.toInt()) else palette.secondaryText,
                modifier = Modifier.size(22.dp),
              )
              Column {
                Text(
                  text = stringResource(R.string.clock_enable_title),
                  style = MaterialTheme.typography.titleMedium,
                  color = palette.primaryText,
                )
                Text(
                  text = stringResource(R.string.clock_enable_subtitle),
                  style = MaterialTheme.typography.bodyMedium,
                  color = palette.secondaryText,
                )
              }
            }
            Switch(
              checked = prefs.clockEnabled,
              onCheckedChange = { onToggleClock() },
              colors =
                SwitchDefaults.colors(
                  checkedThumbColor = palette.onAccent,
                  checkedTrackColor = palette.accent,
                  uncheckedThumbColor = palette.secondaryText,
                  uncheckedTrackColor = palette.cardSurfaceElevated,
                  uncheckedBorderColor = palette.cardBorder,
                ),
              modifier = Modifier.testTag("settings_clock_toggle"),
            )
          }

          // Sub-toggles: Seconds, Date, Blinking Colon
          ClockToggleRow(
            label = stringResource(R.string.clock_seconds),
            checked = prefs.clockShowSeconds,
            onCheckedChange = onSetClockShowSeconds,
            tag = "clock_seconds_switch",
          )
          ClockToggleRow(
            label = stringResource(R.string.clock_date),
            checked = prefs.clockShowDate,
            onCheckedChange = onSetClockShowDate,
            tag = "clock_date_switch",
          )
          ClockToggleRow(
            label = stringResource(R.string.clock_blink_colon),
            checked = prefs.clockBlinkColon,
            onCheckedChange = onSetClockBlinkColon,
            tag = "clock_blink_switch",
          )

          // Format: 24h vs 12h
          Text(
            text = stringResource(R.string.clock_format_label),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.secondaryText,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CompactOptionPill(
              label = stringResource(R.string.clock_format_24h),
              selected = prefs.clockUse24Hour,
              onClick = { onSetClockUse24Hour(true) },
              modifier = Modifier.weight(1f).testTag("clock_format_24h"),
            )
            CompactOptionPill(
              label = stringResource(R.string.clock_format_12h),
              selected = !prefs.clockUse24Hour,
              onClick = { onSetClockUse24Hour(false) },
              modifier = Modifier.weight(1f).testTag("clock_format_12h"),
            )
          }

          // Continuous scale slider (0.4x to 6.0x)
          val currentScale = prefs.clockScale(isLandscape)
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = stringResource(R.string.clock_scale_label),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.secondaryText,
              )
              Text(
                text = String.format(Locale.US, "%.1fx", currentScale),
                style = MaterialTheme.typography.labelLarge,
                color = palette.accent,
                modifier = Modifier.testTag("clock_scale_value_text"),
              )
            }
            Slider(
              value = currentScale,
              valueRange = LedClockDefaults.MIN_SCALE..LedClockDefaults.MAX_SCALE,
              onValueChange = { onSetClockScale(isLandscape, it) },
              colors =
                SliderDefaults.colors(
                  thumbColor = palette.accent,
                  activeTrackColor = palette.accent,
                  inactiveTrackColor = palette.cardSurfaceElevated,
                ),
              modifier = Modifier.fillMaxWidth().testTag("clock_scale_slider"),
            )
          }

          // Center shortcut + Reset position & size
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CompactOptionPill(
              label = stringResource(R.string.clock_center_action),
              selected = false,
              onClick = { onCenterClock(isLandscape) },
              modifier = Modifier.weight(1f).testTag("center_clock_button"),
            )
            CompactOptionPill(
              label = stringResource(R.string.clock_reset_action),
              selected = false,
              onClick = { onResetClockPlacement(isLandscape) },
              modifier = Modifier.weight(1f).testTag("reset_clock_button"),
            )
          }

          Text(
            text = stringResource(R.string.clock_free_gesture_hint),
            style = MaterialTheme.typography.bodySmall,
            color = palette.secondaryText.copy(alpha = 0.85f),
          )

          // LED Color presets + free hue + hex
          Text(
            text = stringResource(R.string.clock_color_label),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.secondaryText,
          )
          LedColorPickerControls(
            selectedColorArgb = effectiveClockColorArgb,
            onColorSelected = onSetClockColorArgb,
          )
        }
      }

      // 3. Vinyl Crackle + Volume Audio Console
      SectionHeader(title = stringResource(R.string.settings_audio_section))

      Surface(
        shape = RoundedCornerShape(cardCorner),
        color = palette.studioBackgroundBottom,
        border = BorderStroke(cardStrokeWidth, palette.cardBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          // Crackle On/Off
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Default.GraphicEq,
                contentDescription = null,
                tint = if (prefs.crackleEnabled) palette.accent else palette.secondaryText,
                modifier = Modifier.size(22.dp),
              )
              Column {
                Text(
                  text = stringResource(R.string.crackle_title),
                  style = MaterialTheme.typography.titleMedium,
                  color = palette.primaryText,
                )
                Text(
                  text =
                    stringResource(
                      if (prefs.crackleEnabled) R.string.crackle_on else R.string.crackle_off
                    ),
                  style = MaterialTheme.typography.bodyMedium,
                  color = palette.secondaryText,
                )
              }
            }
            Switch(
              checked = prefs.crackleEnabled,
              onCheckedChange = { onToggleCrackle() },
              colors =
                SwitchDefaults.colors(
                  checkedThumbColor = palette.onAccent,
                  checkedTrackColor = palette.accent,
                  uncheckedThumbColor = palette.secondaryText,
                  uncheckedTrackColor = palette.cardSurfaceElevated,
                  uncheckedBorderColor = palette.cardBorder,
                ),
              modifier = Modifier.testTag("crackle_toggle"),
            )
          }

          // Crackle Intensity Slider
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = stringResource(R.string.crackle_intensity),
              style = MaterialTheme.typography.bodyMedium,
              color =
                if (prefs.crackleEnabled) palette.secondaryText
                else palette.secondaryText.copy(alpha = 0.5f),
              modifier = Modifier.width(84.dp),
            )
            Slider(
              value = prefs.crackleIntensity,
              enabled = prefs.crackleEnabled,
              onValueChange = onCrackleIntensityChange,
              colors =
                SliderDefaults.colors(
                  thumbColor = palette.accent,
                  activeTrackColor = palette.accent,
                  inactiveTrackColor = palette.cardSurfaceElevated,
                ),
              modifier = Modifier.weight(1f).testTag("crackle_intensity_slider"),
            )
            Text(
              text = "${(prefs.crackleIntensity * 100f).roundToInt()}%",
              style = MaterialTheme.typography.labelMedium,
              color = palette.secondaryText,
              modifier = Modifier.width(40.dp),
              textAlign = TextAlign.End,
            )
          }

          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(palette.cardBorder.copy(alpha = 0.6f))
          )

          // Volume Slider
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.VolumeUp,
              contentDescription = stringResource(R.string.cd_volume_icon),
              tint = palette.secondaryText,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = stringResource(R.string.label_volume),
              style = MaterialTheme.typography.bodyMedium,
              color = palette.secondaryText,
              modifier = Modifier.width(60.dp),
            )
            Slider(
              value = prefs.volume,
              onValueChange = onVolumeChange,
              colors =
                SliderDefaults.colors(
                  thumbColor = palette.accent,
                  activeTrackColor = palette.accent,
                  inactiveTrackColor = palette.cardSurfaceElevated,
                ),
              modifier = Modifier.weight(1f).testTag("volume_slider"),
            )
            Text(
              text = "${(prefs.volume * 100f).roundToInt()}%",
              style = MaterialTheme.typography.labelMedium,
              color = palette.secondaryText,
              modifier = Modifier.width(40.dp),
              textAlign = TextAlign.End,
            )
          }
        }
      }

      // 4. Playback Queue / Companion Access Controls
      SectionHeader(title = stringResource(R.string.settings_playback_section))

      if (!uiState.isCompanionMode) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          PlaybackOptionButton(
            label = stringResource(R.string.cd_shuffle),
            icon = Icons.Default.Shuffle,
            active = prefs.shuffleEnabled,
            onClick = onToggleShuffle,
            modifier = Modifier.weight(1f).testTag("shuffle_button"),
          )
          val repeatIcon =
            if (prefs.repeatMode == RepeatModeOption.ONE) Icons.Default.RepeatOne
            else Icons.Default.Repeat
          val repeatLabel =
            when (prefs.repeatMode) {
              RepeatModeOption.OFF -> stringResource(R.string.repeat_off)
              RepeatModeOption.ALL -> stringResource(R.string.repeat_all)
              RepeatModeOption.ONE -> stringResource(R.string.repeat_one)
            }
          PlaybackOptionButton(
            label = repeatLabel,
            icon = repeatIcon,
            active = prefs.repeatMode != RepeatModeOption.OFF,
            onClick = onCycleRepeat,
            modifier = Modifier.weight(1f).testTag("repeat_button"),
          )
        }
      } else {
        Surface(
          onClick = {
            onDismiss()
            onOpenNotificationAccessSettings()
          },
          shape = RoundedCornerShape(subCardCorner),
          color = palette.studioBackgroundBottom,
          border = BorderStroke(cardStrokeWidth, palette.cardBorder),
          modifier = Modifier.fillMaxWidth().testTag("companion_settings_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Default.NotificationsActive,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = stringResource(R.string.settings_notification_access),
                style = MaterialTheme.typography.titleMedium,
                color = palette.primaryText,
              )
            }
            Text(
              text =
                stringResource(
                  if (uiState.externalMedia.hasNotificationAccess) R.string.settings_notification_granted
                  else R.string.settings_notification_needed
                ),
              style = MaterialTheme.typography.labelLarge,
              color = palette.accent,
            )
          }
        }
      }

      Text(
        text =
          "Vinyl Player v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE}) - ${BuildConfig.BUILD_TIMESTAMP}",
        style = MaterialTheme.typography.labelSmall,
        color = palette.secondaryText.copy(alpha = 0.72f),
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp).testTag("version_stamp_text"),
      )
    }
  }
}

@Composable
private fun ClockToggleRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  tag: String,
) {
  val palette = LocalTurntablePalette.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyLarge,
      color = palette.primaryText,
    )
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = palette.onAccent,
          checkedTrackColor = palette.accent,
          uncheckedThumbColor = palette.secondaryText,
          uncheckedTrackColor = palette.cardSurfaceElevated,
          uncheckedBorderColor = palette.cardBorder,
        ),
      modifier = Modifier.testTag(tag),
    )
  }
}

@Composable
private fun CompactOptionPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTurntablePalette.current
  val isEink = palette.isEink
  val containerColor =
    when {
      isEink && selected -> palette.accent
      isEink -> palette.cardSurface
      selected -> palette.accent.copy(alpha = 0.18f)
      else -> palette.cardSurface
    }
  val contentColor =
    when {
      isEink && selected -> palette.onAccent
      isEink -> palette.primaryText
      selected -> palette.accent
      else -> palette.primaryText
    }
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(if (isEink) 2.dp else 12.dp),
    color = containerColor,
    border = BorderStroke(if (isEink) 1.5.dp else 1.dp, if (selected) palette.accent else palette.cardBorder),
    modifier = modifier.height(42.dp),
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = contentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun SectionHeader(title: String) {
  val palette = LocalTurntablePalette.current
  Text(
    text = title.uppercase(),
    style = MaterialTheme.typography.labelMedium,
    color = palette.secondaryText,
  )
}

@Composable
private fun LabelStyleOptionRow(
  title: String,
  subtitle: String,
  icon: ImageVector,
  selected: Boolean,
  isClassicPreview: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTurntablePalette.current
  val isEink = palette.isEink
  val rowShape = RoundedCornerShape(if (isEink) 2.dp else 16.dp)
  val borderColor = if (selected) palette.accent else palette.cardBorder

  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(rowShape)
        .background(if (selected) palette.cardSurfaceElevated else palette.studioBackgroundBottom)
        .border(if (selected || isEink) 1.5.dp else 1.dp, borderColor, rowShape)
        .clickable(onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier =
        Modifier
          .size(40.dp)
          .clip(CircleShape)
          .background(
            if (isClassicPreview) palette.paperLabelBg
            else if (isEink) Color(0xFF1A1A1A)
            else Color(0xFF141416)
          )
          .border(if (isEink) 1.5.dp else 1.dp, palette.cardBorder, CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      if (isClassicPreview) {
        Box(
          modifier =
            Modifier
              .size(8.dp)
              .clip(CircleShape)
              .background(if (isEink) Color(0xFF1A1A1A) else palette.studioBackground)
        )
      } else {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = if (isEink) palette.paperLabelBg else Color.White.copy(alpha = 0.85f),
          modifier = Modifier.size(20.dp),
        )
      }
    }

    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = if (isEink) FontWeight.Bold else FontWeight.SemiBold,
        color = palette.primaryText,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = palette.secondaryText,
      )
    }

    if (selected) {
      Icon(
        imageVector = Icons.Default.CheckCircle,
        contentDescription = null,
        tint = palette.accent,
        modifier = Modifier.size(22.dp),
      )
    }
  }
}

@Composable
private fun TransitionStyleOptionRow(
  title: String,
  subtitle: String,
  icon: ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTurntablePalette.current
  val isEink = palette.isEink
  val rowShape = RoundedCornerShape(if (isEink) 2.dp else 16.dp)
  val borderColor = if (selected) palette.accent else palette.cardBorder

  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(rowShape)
        .background(if (selected) palette.cardSurfaceElevated else palette.studioBackgroundBottom)
        .border(if (selected || isEink) 1.5.dp else 1.dp, borderColor, rowShape)
        .clickable(onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    val iconShape = if (isEink) RoundedCornerShape(2.dp) else CircleShape
    Box(
      modifier =
        Modifier
          .size(40.dp)
          .clip(iconShape)
          .background(
            when {
              isEink && selected -> palette.accent
              isEink -> palette.cardSurface
              selected -> palette.accent.copy(alpha = 0.16f)
              else -> palette.cardSurface
            }
          )
          .border(if (isEink) 1.5.dp else 1.dp, borderColor, iconShape),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint =
          when {
            isEink && selected -> palette.onAccent
            isEink -> palette.primaryText
            selected -> palette.accent
            else -> palette.primaryText
          },
        modifier = Modifier.size(20.dp),
      )
    }

    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = if (isEink) FontWeight.Bold else FontWeight.SemiBold,
        color = palette.primaryText,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = palette.secondaryText,
      )
    }

    if (selected) {
      Icon(
        imageVector = Icons.Default.CheckCircle,
        contentDescription = null,
        tint = palette.accent,
        modifier = Modifier.size(22.dp),
      )
    }
  }
}

@Composable
private fun PlaybackOptionButton(
  label: String,
  icon: ImageVector,
  active: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTurntablePalette.current
  val isEink = palette.isEink
  val containerColor =
    when {
      isEink && active -> palette.accent
      isEink -> palette.cardSurface
      active -> palette.accent.copy(alpha = 0.18f)
      else -> palette.studioBackgroundBottom
    }
  val contentColor =
    when {
      isEink && active -> palette.onAccent
      isEink -> palette.primaryText
      active -> palette.accent
      else -> palette.primaryText
    }
  val iconTint =
    when {
      isEink && active -> palette.onAccent
      isEink -> palette.primaryText
      active -> palette.accent
      else -> palette.secondaryText
    }
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(if (isEink) 2.dp else 14.dp),
    color = containerColor,
    border = BorderStroke(if (isEink) 1.5.dp else 1.dp, if (active) palette.accent else palette.cardBorder),
    modifier = modifier.height(48.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = contentColor,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun DiscStylePreviewCard(
  discStyle: VinylDiscStyle,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val palette = LocalTurntablePalette.current
  val isEink = palette.isEink
  val borderColor = if (selected) palette.accent else palette.cardBorder

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(if (isEink) 2.dp else 16.dp),
    color = if (selected) palette.cardSurfaceElevated else palette.studioBackgroundBottom,
    border = BorderStroke(if (selected) 2.dp else if (isEink) 1.5.dp else 1.dp, borderColor),
    modifier = Modifier.width(106.dp).testTag("disc_style_${discStyle.id}"),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Canvas(modifier = Modifier.size(56.dp)) {
        val radius = size.minDimension * 0.48f
        val labelR = radius * 0.40f
        drawVinylDiscSurface(
          discStyle = discStyle,
          palette = palette,
          center = center,
          vinylRadius = radius,
          labelRadius = labelR,
          grooveCount = 12,
        )
        val rawCenterColor =
          when (discStyle) {
            VinylDiscStyle.BLACK_LIGHT_LABEL -> palette.paperLabelBg
            VinylDiscStyle.IVORY_WHITE -> Color(0xFF2B2823)
            VinylDiscStyle.GOLD_METALLIC -> Color(0xFF3E2B06)
            VinylDiscStyle.PICTURE_DISC -> Color(0xFFD9725B)
            else -> Color(0xFF1F2024)
          }
        val centerColor = if (isEink) rawCenterColor.toEinkGrayscale() else rawCenterColor
        if (discStyle != VinylDiscStyle.PICTURE_DISC) {
          drawCircle(color = centerColor, radius = labelR, center = center)
        }
        drawCircle(
          color = if (isEink) palette.cardBorder else Color.White.copy(alpha = 0.35f),
          radius = labelR,
          center = center,
          style = Stroke(width = 1.dp.toPx()),
        )
        drawCircle(color = palette.studioBackground, radius = 3.dp.toPx(), center = center)
      }

      Text(
        text = stringResource(discStyle.titleRes),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (selected || isEink) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) palette.accent else palette.primaryText,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.height(32.dp),
      )
    }
  }
}
