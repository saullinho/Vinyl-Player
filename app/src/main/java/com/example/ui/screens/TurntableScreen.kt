package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.R
import com.example.model.DiscTransitionStyle
import com.example.model.PlayerMode
import com.example.model.StageVisibilityMode
import com.example.model.TurntableTheme
import com.example.model.VinylDiscStyle
import com.example.model.VinylLabelStyle
import com.example.ui.VinylPlayerUiState
import com.example.ui.components.DiscPageTurnContainer
import com.example.ui.components.DiscStageSnapshot
import com.example.ui.components.EinkPaperTextureOverlay
import com.example.ui.components.FreeDraggableResizableLedClock
import com.example.ui.components.LED_COLOR_PRESETS
import com.example.ui.components.LandscapeAlbumAndVinylStage
import com.example.ui.components.SettingsAndAudioSheet
import com.example.ui.components.ThemePickerSheet
import com.example.ui.components.VinylTurntableDeck
import com.example.ui.formatDuration
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTurntablePalette
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.VinylPlayerTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun TurntableScreen(
  uiState: VinylPlayerUiState,
  onOpenLibrary: () -> Unit,
  onRequestAudioPermission: () -> Unit,
  onOpenNotificationAccessSettings: () -> Unit,
  onSelectPlayerMode: (PlayerMode) -> Unit,
  onTogglePlayPause: () -> Unit,
  onNext: () -> Unit,
  onPrevious: () -> Unit,
  onSeekFraction: (Float) -> Unit,
  onPreviewScrubFraction: (Float) -> Unit,
  onScrubStateChanged: (Boolean) -> Unit,
  onVolumeChange: (Float) -> Unit,
  onToggleShuffle: () -> Unit,
  onCycleRepeat: () -> Unit,
  onToggleCrackle: () -> Unit,
  onCrackleIntensityChange: (Float) -> Unit,
  onSelectTheme: (TurntableTheme) -> Unit,
  onSelectDiscStyle: (VinylDiscStyle) -> Unit,
  onSelectLabelStyle: (VinylLabelStyle) -> Unit,
  onPickCustomLabelImage: () -> Unit,
  onClearCustomLabel: () -> Unit,
  onSelectDiscTransitionStyle: (DiscTransitionStyle) -> Unit,
  onCycleStageVisibility: () -> Unit,
  onToggleFavorite: () -> Unit,
  onSetFullscreen: (Boolean) -> Unit,
  onToggleClock: () -> Unit,
  onSetClockShowSeconds: (Boolean) -> Unit,
  onSetClockShowDate: (Boolean) -> Unit,
  onSetClockBlinkColon: (Boolean) -> Unit,
  onSetClockUse24Hour: (Boolean) -> Unit,
  onSetClockPlacement: (isLandscape: Boolean, xFraction: Float, yFraction: Float, scale: Float) -> Unit,
  onSetClockScale: (isLandscape: Boolean, scale: Float) -> Unit,
  onCenterClock: (isLandscape: Boolean) -> Unit,
  onResetClockPlacement: (isLandscape: Boolean) -> Unit,
  onSetClockColorArgb: (Long) -> Unit,
) {
  val palette = LocalTurntablePalette.current
  val prefs = uiState.preferences
  val view = LocalView.current
  val density = LocalDensity.current
  val haptics = LocalHapticFeedback.current

  var showThemeSheet by remember { mutableStateOf(false) }
  var showSettingsSheet by remember { mutableStateOf(false) }
  var visibilityFeedbackMode by remember { mutableStateOf<StageVisibilityMode?>(null) }
  var visibilityFeedbackTick by remember { mutableIntStateOf(0) }

  LaunchedEffect(visibilityFeedbackTick) {
    if (visibilityFeedbackTick > 0) {
      delay(1500L)
      visibilityFeedbackMode = null
    }
  }

  val isStageVisible = prefs.stageVisibilityMode != StageVisibilityMode.CLOCK_ONLY
  val isClockVisible =
    prefs.clockEnabled && prefs.stageVisibilityMode != StageVisibilityMode.DISC_ONLY

  val needsNotificationAccess =
    uiState.isCompanionMode && !uiState.externalMedia.hasNotificationAccess
  val isImmersiveFullscreen = prefs.isFullscreen

  var fullscreenControlsVisible by remember { mutableStateOf(false) }
  var overlayInteractionTick by remember { mutableIntStateOf(0) }

  // Auto-hide fullscreen overlay controls after 3 seconds of inactivity
  LaunchedEffect(isImmersiveFullscreen, fullscreenControlsVisible, overlayInteractionTick) {
    if (isImmersiveFullscreen && fullscreenControlsVisible) {
      delay(3000L)
      fullscreenControlsVisible = false
    } else if (!isImmersiveFullscreen) {
      fullscreenControlsVisible = false
    }
  }

  // Handle Android system bars (WindowInsetsControllerCompat) & Keep Screen On in Fullscreen mode
  DisposableEffect(isImmersiveFullscreen, prefs.turntableTheme, view) {
    val window = (view.context as? Activity)?.window
    val controller = window?.let { WindowCompat.getInsetsController(it, view) }

    if (isImmersiveFullscreen) {
      view.keepScreenOn = true
      controller?.systemBarsBehavior =
        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
      controller?.hide(WindowInsetsCompat.Type.systemBars())
    } else {
      view.keepScreenOn = false
      controller?.show(WindowInsetsCompat.Type.systemBars())
    }

    onDispose {
      view.keepScreenOn = false
      controller?.show(WindowInsetsCompat.Type.systemBars())
    }
  }

  BackHandler(enabled = isImmersiveFullscreen) {
    onSetFullscreen(false)
  }

  val displayTitle =
    uiState.activeTitle?.takeIf { it.isNotBlank() } ?: stringResource(R.string.unknown_title)
  val displayArtist =
    uiState.activeArtist?.takeIf { it.isNotBlank() } ?: stringResource(R.string.unknown_artist)
  val stageTitle =
    uiState.stageTitle?.takeIf { it.isNotBlank() } ?: displayTitle
  val stageArtist =
    uiState.stageArtist?.takeIf { it.isNotBlank() } ?: displayArtist
  val stageSnapshot =
    DiscStageSnapshot(
      trackKey = uiState.stageTrackKey,
      title = stageTitle,
      artist = stageArtist,
      albumArt = uiState.stageAlbumArt,
    )
  val hasAnyTrack =
    if (uiState.isCompanionMode) uiState.activeHasTrack
    else uiState.currentTrack != null || uiState.allTracks.isNotEmpty()
  val swipeThresholdPx = with(density) { 52.dp.toPx() }

  val revealFocusOverlay: () -> Unit = {
    fullscreenControlsVisible = true
    overlayInteractionTick++
  }

  val toggleFocusOverlay: () -> Unit = {
    fullscreenControlsVisible = !fullscreenControlsVisible
    if (fullscreenControlsVisible) overlayInteractionTick++
  }

  val triggerCycleStageVisibility: () -> Unit = {
    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    visibilityFeedbackMode = prefs.stageVisibilityMode.next()
    visibilityFeedbackTick++
    onCycleStageVisibility()
  }

  val handleFocusDoubleTap: () -> Unit = {
    triggerCycleStageVisibility()
    revealFocusOverlay()
  }

  val effectiveClockColorArgb = prefs.effectiveClockColorArgb()

  val rootBgModifier =
    if (palette.isEink) {
      Modifier.fillMaxSize().background(palette.studioBackground)
    } else {
      Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(palette.studioBackground, palette.studioBackgroundBottom)
          )
        )
    }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isLandscape = maxWidth > maxHeight

    if (isImmersiveFullscreen) {
      // IMMERSIVE FOCUS MODE: enlarged centered vinyl (+ sleeve in landscape) and optional free LED clock
      Box(
        modifier =
          rootBgModifier
          .pointerInput(Unit) {
            detectTapGestures(
              onTap = { toggleFocusOverlay() },
              onDoubleTap = { handleFocusDoubleTap() },
            )
          }
          .pointerInput(swipeThresholdPx, hasAnyTrack) {
            var totalDragX = 0f
            detectHorizontalDragGestures(
              onDragStart = { totalDragX = 0f },
              onHorizontalDrag = { _, dragAmount -> totalDragX += dragAmount },
              onDragEnd = {
                if (hasAnyTrack) {
                  if (totalDragX < -swipeThresholdPx) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onNext()
                  } else if (totalDragX > swipeThresholdPx) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onPrevious()
                  }
                }
                totalDragX = 0f
              },
            )
          }
    ) {
      if (palette.isEink) {
        EinkPaperTextureOverlay(
          isDark = !palette.isLightTheme,
          modifier = Modifier.fillMaxSize(),
        )
      }
      if (isStageVisible) {
        BoxWithConstraints(
          modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 12.dp),
          contentAlignment = Alignment.Center,
        ) {
          val isWide = maxWidth >= 600.dp || maxWidth > maxHeight * 1.15f
          DiscPageTurnContainer(
            snapshot = stageSnapshot,
            direction = uiState.transitionDirection,
            transitionStyle = prefs.discTransitionStyle,
            modifier = Modifier.fillMaxSize(),
          ) { slotSnapshot, isOutgoing ->
            if (isWide) {
              LandscapeAlbumAndVinylStage(
                albumArtBitmap = slotSnapshot.albumArt,
                trackTitle = slotSnapshot.title,
                trackArtist = slotSnapshot.artist,
                labelStyle = prefs.labelStyle,
                discStyle = prefs.discStyle,
                customLabelBitmap = uiState.customLabelBitmap,
                isPlaying = uiState.activeIsPlaying,
                hasTrack = uiState.activeHasTrack,
                progressFraction = uiState.progressFraction,
                onSeekFraction = if (isOutgoing) ({}) else onSeekFraction,
                onScrubStateChanged = if (isOutgoing) ({}) else onScrubStateChanged,
                onTogglePlayPause = if (isOutgoing) ({}) else onTogglePlayPause,
                isFullscreen = true,
                onBackgroundTap = toggleFocusOverlay,
                onBackgroundDoubleTap = if (isOutgoing) null else handleFocusDoubleTap,
                onSwipeNext = if (isOutgoing || !hasAnyTrack) null else onNext,
                onSwipePrevious = if (isOutgoing || !hasAnyTrack) null else onPrevious,
                modifier = Modifier.fillMaxSize(),
              )
            } else {
              val discSide = minOf(maxWidth, maxHeight * 0.90f).coerceAtLeast(260.dp)
              Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                VinylTurntableDeck(
                  albumArtBitmap = slotSnapshot.albumArt,
                  trackTitle = slotSnapshot.title,
                  trackArtist = slotSnapshot.artist,
                  labelStyle = prefs.labelStyle,
                  discStyle = prefs.discStyle,
                  customLabelBitmap = uiState.customLabelBitmap,
                  isPlaying = uiState.activeIsPlaying,
                  hasTrack = uiState.activeHasTrack,
                  progressFraction = uiState.progressFraction,
                  onSeekFraction = if (isOutgoing) ({}) else onSeekFraction,
                  onScrubStateChanged = if (isOutgoing) ({}) else onScrubStateChanged,
                  onTogglePlayPause = if (isOutgoing) ({}) else onTogglePlayPause,
                  onBackgroundTap = toggleFocusOverlay,
                  onBackgroundDoubleTap = if (isOutgoing) null else handleFocusDoubleTap,
                  onSwipeNext = if (isOutgoing || !hasAnyTrack) null else onNext,
                  onSwipePrevious = if (isOutgoing || !hasAnyTrack) null else onPrevious,
                  modifier = Modifier.size(discSide),
                )
              }
            }
          }
        }
      }

      // Free-floating draggable/pinch-resizable LED clock above stage (clamped to cutout-safe bounds)
      if (isClockVisible) {
        FreeDraggableResizableLedClock(
          showSeconds = prefs.clockShowSeconds,
          showDate = prefs.clockShowDate,
          blinkColon = prefs.clockBlinkColon,
          use24Hour = prefs.clockUse24Hour,
          isLandscape = isLandscape,
          xFraction = prefs.clockX(isLandscape),
          yFraction = prefs.clockY(isLandscape),
          scale = prefs.clockScale(isLandscape),
          colorArgb = effectiveClockColorArgb,
          onCommitPlacement = { x, y, s -> onSetClockPlacement(isLandscape, x, y, s) },
          modifier =
            Modifier
              .fillMaxSize()
              .displayCutoutPadding()
              .padding(horizontal = 12.dp, vertical = 12.dp),
        )
      }

      // Auto-hiding (3s) temporary Focus Mode overlay controls
      AnimatedVisibility(
        visible = fullscreenControlsVisible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.fillMaxSize(),
      ) {
        Box(
          modifier =
            Modifier
              .fillMaxSize()
              .displayCutoutPadding()
              .padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
          // Top-right: Stage visibility toggle + Clock quick toggle + Exit Focus + quick color dots
          val focusControlShape =
            if (palette.isEink) RoundedCornerShape(2.dp) else RoundedCornerShape(50)
          val focusControlBorderColor =
            if (palette.isEink) palette.cardBorder else palette.cardBorder.copy(alpha = 0.7f)
          val focusBorderWidth = if (palette.isEink) 1.5.dp else 1.dp

          Column(
            modifier = Modifier.align(Alignment.TopEnd),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              val visSelected = prefs.stageVisibilityMode != StageVisibilityMode.BOTH
              Surface(
                onClick = {
                  overlayInteractionTick++
                  triggerCycleStageVisibility()
                },
                shape = focusControlShape,
                color =
                  when {
                    palette.isEink && visSelected -> palette.accent
                    palette.isEink -> palette.cardSurface
                    else -> palette.controlPillContainer.copy(alpha = 0.90f)
                  },
                border =
                  BorderStroke(
                    focusBorderWidth,
                    if (!palette.isEink && visSelected) palette.accent else focusControlBorderColor,
                  ),
                modifier = Modifier.heightIn(min = 48.dp).testTag("fullscreen_visibility_button"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  val visContentTint =
                    when {
                      palette.isEink && visSelected -> palette.onAccent
                      palette.isEink -> palette.primaryText
                      visSelected -> palette.accent
                      else -> palette.controlPillContent
                    }
                  Icon(
                    imageVector = Icons.Default.Layers,
                    contentDescription = stringResource(R.string.cd_cycle_stage_visibility),
                    tint = visContentTint,
                    modifier = Modifier.size(20.dp),
                  )
                  Text(
                    text = stringResource(R.string.action_visibility_short),
                    style = MaterialTheme.typography.labelLarge,
                    color = visContentTint,
                  )
                }
              }

              Surface(
                onClick = {
                  overlayInteractionTick++
                  onToggleClock()
                },
                shape = focusControlShape,
                color =
                  when {
                    palette.isEink && isClockVisible -> palette.accent
                    palette.isEink -> palette.cardSurface
                    else -> palette.controlPillContainer.copy(alpha = 0.90f)
                  },
                border = BorderStroke(focusBorderWidth, focusControlBorderColor),
                modifier = Modifier.heightIn(min = 48.dp).testTag("fullscreen_clock_button"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  val clockBtnTint =
                    when {
                      palette.isEink && isClockVisible -> palette.onAccent
                      palette.isEink -> palette.primaryText
                      isClockVisible -> Color(effectiveClockColorArgb.toInt())
                      else -> palette.controlPillContent
                    }
                  Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = stringResource(R.string.cd_toggle_clock),
                    tint = clockBtnTint,
                    modifier = Modifier.size(20.dp),
                  )
                  Text(
                    text = stringResource(R.string.action_clock_toggle_short),
                    style = MaterialTheme.typography.labelLarge,
                    color = clockBtnTint,
                  )
                }
              }

              Surface(
                onClick = { onSetFullscreen(false) },
                shape = focusControlShape,
                color =
                  if (palette.isEink) palette.cardSurface
                  else palette.controlPillContainer.copy(alpha = 0.90f),
                border = BorderStroke(focusBorderWidth, focusControlBorderColor),
                modifier = Modifier.heightIn(min = 48.dp).testTag("exit_fullscreen_button"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.FullscreenExit,
                    contentDescription = stringResource(R.string.cd_exit_fullscreen),
                    tint = palette.controlPillContent,
                    modifier = Modifier.size(20.dp),
                  )
                  Text(
                    text = stringResource(R.string.action_exit_focus),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.controlPillContent,
                  )
                }
              }
            }

            if (isClockVisible) {
              Surface(
                shape = focusControlShape,
                color =
                  if (palette.isEink) palette.cardSurface
                  else palette.controlPillContainer.copy(alpha = 0.88f),
                border = BorderStroke(focusBorderWidth, focusControlBorderColor),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  LED_COLOR_PRESETS.forEach { (_, presetArgb) ->
                    val selected =
                      (effectiveClockColorArgb and 0xFFFFFFL) == (presetArgb and 0xFFFFFFL)
                    Box(
                      modifier =
                        Modifier
                          .size(22.dp)
                          .clip(CircleShape)
                          .background(Color(presetArgb.toInt()))
                          .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) palette.primaryText else palette.cardBorder,
                            shape = CircleShape,
                          )
                          .clickable {
                            overlayInteractionTick++
                            onSetClockColorArgb(presetArgb)
                          }
                    )
                  }
                }
              }
            }
          }

          // Bottom-center: floating transport pill
          TransportControlPill(
            isPlaying = uiState.activeIsPlaying,
            hasTrack = hasAnyTrack,
            onTogglePlayPause = {
              overlayInteractionTick++
              onTogglePlayPause()
            },
            onNext = {
              overlayInteractionTick++
              onNext()
            },
            onPrevious = {
              overlayInteractionTick++
              onPrevious()
            },
            modifier = Modifier.align(Alignment.BottomCenter),
          )
        }
      }
    }
  } else {
    // NORMAL MODE
    Box(modifier = rootBgModifier) {
      if (palette.isEink) {
        EinkPaperTextureOverlay(
          isDark = !palette.isLightTheme,
          modifier = Modifier.fillMaxSize(),
        )
      }
      Box(
        modifier =
          Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
      ) {
      Column(modifier = Modifier.fillMaxSize()) {
        MinimalTopBar(
          selectedMode = prefs.playerMode,
          crackleEnabled = prefs.crackleEnabled,
          clockVisible = isClockVisible,
          clockColorArgb = effectiveClockColorArgb,
          stageVisibilityMode = prefs.stageVisibilityMode,
          onSelectMode = onSelectPlayerMode,
          onCycleStageVisibility = triggerCycleStageVisibility,
          onToggleClock = onToggleClock,
          onEnterFullscreen = { onSetFullscreen(true) },
          onOpenSettings = { showSettingsSheet = true },
          onOpenThemes = { showThemeSheet = true },
          onOpenLibrary = onOpenLibrary,
        )

        if (needsNotificationAccess) {
          Box(
            modifier =
              Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center,
          ) {
            CompanionPermissionOnboarding(
              onGrantAccess = onOpenNotificationAccessSettings,
              onSwitchToLocal = { onSelectPlayerMode(PlayerMode.LOCAL_PLAYER) },
              modifier = Modifier.widthIn(max = 500.dp).fillMaxWidth(),
            )
          }
        } else {
          // Stage container where the corner LED clock sits discretely without touching top bar or footer controls
          Box(
            modifier =
              Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(Unit) {
                  detectTapGestures(onDoubleTap = { triggerCycleStageVisibility() })
                }
                .pointerInput(swipeThresholdPx, hasAnyTrack) {
                  var totalDragX = 0f
                  detectHorizontalDragGestures(
                    onDragStart = { totalDragX = 0f },
                    onHorizontalDrag = { _, dragAmount -> totalDragX += dragAmount },
                    onDragEnd = {
                      if (hasAnyTrack) {
                        if (totalDragX < -swipeThresholdPx) {
                          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                          onNext()
                        } else if (totalDragX > swipeThresholdPx) {
                          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                          onPrevious()
                        }
                      }
                      totalDragX = 0f
                    },
                  )
                }
          ) {
            BoxWithConstraints(
              modifier = Modifier.fillMaxSize(),
              contentAlignment = Alignment.Center,
            ) {
              val isWide = maxWidth >= 600.dp || maxWidth > maxHeight * 1.15f

              if (isWide) {
                Column(
                  modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (isStageVisible) {
                      DiscPageTurnContainer(
                        snapshot = stageSnapshot,
                        direction = uiState.transitionDirection,
                        transitionStyle = prefs.discTransitionStyle,
                        modifier = Modifier.fillMaxSize(),
                      ) { slotSnapshot, isOutgoing ->
                        LandscapeAlbumAndVinylStage(
                          albumArtBitmap = slotSnapshot.albumArt,
                          trackTitle = slotSnapshot.title,
                          trackArtist = slotSnapshot.artist,
                          labelStyle = prefs.labelStyle,
                          discStyle = prefs.discStyle,
                          customLabelBitmap = uiState.customLabelBitmap,
                          isPlaying = uiState.activeIsPlaying,
                          hasTrack = uiState.activeHasTrack,
                          progressFraction = uiState.progressFraction,
                          onSeekFraction = if (isOutgoing) ({}) else onSeekFraction,
                          onScrubStateChanged = if (isOutgoing) ({}) else onScrubStateChanged,
                          onTogglePlayPause = if (isOutgoing) ({}) else onTogglePlayPause,
                          isFullscreen = false,
                          onBackgroundDoubleTap =
                            if (isOutgoing) null else triggerCycleStageVisibility,
                          onSwipeNext = if (isOutgoing || !hasAnyTrack) null else onNext,
                          onSwipePrevious = if (isOutgoing || !hasAnyTrack) null else onPrevious,
                          modifier = Modifier.fillMaxSize(),
                        )
                      }
                    }
                  }

                  LandscapeFooterMetadataStrip(
                    uiState = uiState,
                    displayTitle = displayTitle,
                    displayArtist = displayArtist,
                    onOpenLibrary = onOpenLibrary,
                    onRequestAudioPermission = onRequestAudioPermission,
                    onSeekFraction = onSeekFraction,
                    onPreviewScrubFraction = onPreviewScrubFraction,
                    onScrubStateChanged = onScrubStateChanged,
                    modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(),
                  )
                }
              } else {
                // Portrait Phone layout: stage fills remaining height above metadata/progress card
                val useScrollFallback = maxHeight < 360.dp

                Column(
                  modifier =
                    Modifier
                      .fillMaxSize()
                      .then(
                        if (useScrollFallback) Modifier.verticalScroll(rememberScrollState())
                        else Modifier
                      )
                      .padding(bottom = 4.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  val stageModifier =
                    if (useScrollFallback) {
                      Modifier.fillMaxWidth().height(260.dp)
                    } else {
                      Modifier.fillMaxWidth().weight(1f)
                    }

                  BoxWithConstraints(
                    modifier = stageModifier,
                    contentAlignment = Alignment.Center,
                  ) {
                    val stageDiscSide =
                      minOf(this.maxWidth + 8.dp, this.maxHeight).coerceAtLeast(220.dp)
                    if (isStageVisible) {
                      DiscPageTurnContainer(
                        snapshot = stageSnapshot,
                        direction = uiState.transitionDirection,
                        transitionStyle = prefs.discTransitionStyle,
                        modifier = Modifier.size(stageDiscSide),
                      ) { slotSnapshot, isOutgoing ->
                        VinylTurntableDeck(
                          albumArtBitmap = slotSnapshot.albumArt,
                          trackTitle = slotSnapshot.title,
                          trackArtist = slotSnapshot.artist,
                          labelStyle = prefs.labelStyle,
                          discStyle = prefs.discStyle,
                          customLabelBitmap = uiState.customLabelBitmap,
                          isPlaying = uiState.activeIsPlaying,
                          hasTrack = uiState.activeHasTrack,
                          progressFraction = uiState.progressFraction,
                          onSeekFraction = if (isOutgoing) ({}) else onSeekFraction,
                          onScrubStateChanged = if (isOutgoing) ({}) else onScrubStateChanged,
                          onTogglePlayPause = if (isOutgoing) ({}) else onTogglePlayPause,
                          onBackgroundDoubleTap =
                            if (isOutgoing) null else triggerCycleStageVisibility,
                          onSwipeNext = if (isOutgoing || !hasAnyTrack) null else onNext,
                          onSwipePrevious = if (isOutgoing || !hasAnyTrack) null else onPrevious,
                          modifier = Modifier.size(stageDiscSide),
                        )
                      }
                    }
                  }

                  PortraitMetadataAndProgress(
                    uiState = uiState,
                    displayTitle = displayTitle,
                    displayArtist = displayArtist,
                    onOpenLibrary = onOpenLibrary,
                    onRequestAudioPermission = onRequestAudioPermission,
                    onSeekFraction = onSeekFraction,
                    onPreviewScrubFraction = onPreviewScrubFraction,
                    onScrubStateChanged = onScrubStateChanged,
                    modifier =
                      Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 4.dp),
                  )
                }
              }
            }
          }

          MinimalBottomControlBar(
            isPlaying = uiState.activeIsPlaying,
            hasTrack = hasAnyTrack,
            canFavorite = uiState.activeFavoriteKey != null,
            isFavorite = uiState.isCurrentFavorite,
            onTogglePlayPause = onTogglePlayPause,
            onNext = onNext,
            onPrevious = onPrevious,
            onOpenThemes = { showThemeSheet = true },
            onToggleFavorite = onToggleFavorite,
          )
        }
      }

      // Free-floating draggable/pinch-resizable LED clock on top of disc, cover & controls (inside safe bars)
      if (isClockVisible) {
        FreeDraggableResizableLedClock(
          showSeconds = prefs.clockShowSeconds,
          showDate = prefs.clockShowDate,
          blinkColon = prefs.clockBlinkColon,
          use24Hour = prefs.clockUse24Hour,
          isLandscape = isLandscape,
          xFraction = prefs.clockX(isLandscape),
          yFraction = prefs.clockY(isLandscape),
          scale = prefs.clockScale(isLandscape),
          colorArgb = effectiveClockColorArgb,
          onCommitPlacement = { x, y, s -> onSetClockPlacement(isLandscape, x, y, s) },
          modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 6.dp),
        )
      }
      }
    }
  }

  // Short feedback pill for 3-state visibility toggle (works identically in Normal & Focus mode)
  AnimatedVisibility(
    visible = visibilityFeedbackMode != null,
    enter = fadeIn(),
    exit = fadeOut(),
    modifier =
      Modifier
        .align(Alignment.BottomCenter)
        .navigationBarsPadding()
        .padding(bottom = if (isImmersiveFullscreen) 92.dp else 82.dp),
  ) {
    visibilityFeedbackMode?.let { mode ->
      Surface(
        shape = if (palette.isEink) RoundedCornerShape(2.dp) else RoundedCornerShape(50),
        color =
          if (palette.isEink) palette.cardSurface
          else palette.controlPillContainer.copy(alpha = 0.94f),
        border =
          BorderStroke(
            if (palette.isEink) 1.5.dp else 1.dp,
            if (palette.isEink) palette.cardBorder else palette.accent.copy(alpha = 0.55f),
          ),
        shadowElevation = if (palette.isEink) 0.dp else 6.dp,
        modifier = Modifier.testTag("stage_visibility_toast"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Layers,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = stringResource(mode.labelRes),
            style = MaterialTheme.typography.labelLarge,
            color = palette.primaryText,
          )
        }
      }
    }
  }

  if (showThemeSheet) {
    ThemePickerSheet(
      selectedTheme = prefs.turntableTheme,
      onSelectTheme = onSelectTheme,
      onDismiss = { showThemeSheet = false },
    )
  }

  if (showSettingsSheet) {
    SettingsAndAudioSheet(
      uiState = uiState,
      isLandscape = isLandscape,
      onSelectDiscStyle = onSelectDiscStyle,
      onSelectLabelStyle = onSelectLabelStyle,
      onPickCustomLabelImage = onPickCustomLabelImage,
      onClearCustomLabel = onClearCustomLabel,
      onSelectDiscTransitionStyle = onSelectDiscTransitionStyle,
      onOpenNotificationAccessSettings = onOpenNotificationAccessSettings,
      onVolumeChange = onVolumeChange,
      onToggleCrackle = onToggleCrackle,
      onCrackleIntensityChange = onCrackleIntensityChange,
      onToggleShuffle = onToggleShuffle,
      onCycleRepeat = onCycleRepeat,
      onToggleClock = onToggleClock,
      onSetClockShowSeconds = onSetClockShowSeconds,
      onSetClockShowDate = onSetClockShowDate,
      onSetClockBlinkColon = onSetClockBlinkColon,
      onSetClockUse24Hour = onSetClockUse24Hour,
      onSetClockScale = onSetClockScale,
      onCenterClock = onCenterClock,
      onResetClockPlacement = onResetClockPlacement,
      onSetClockColorArgb = onSetClockColorArgb,
      onDismiss = { showSettingsSheet = false },
    )
  }
  }
}

@Composable
private fun MinimalTopBar(
  selectedMode: PlayerMode,
  crackleEnabled: Boolean,
  clockVisible: Boolean,
  clockColorArgb: Long,
  stageVisibilityMode: StageVisibilityMode,
  onSelectMode: (PlayerMode) -> Unit,
  onCycleStageVisibility: () -> Unit,
  onToggleClock: () -> Unit,
  onEnterFullscreen: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenThemes: () -> Unit,
  onOpenLibrary: () -> Unit,
) {
  val palette = LocalTurntablePalette.current

  val modePill: @Composable () -> Unit = {
    Surface(
      shape = if (palette.isEink) RoundedCornerShape(2.dp) else RoundedCornerShape(50),
      color =
        if (palette.isEink) palette.studioBackground
        else palette.controlPillSecondary.copy(alpha = 0.85f),
      border =
        BorderStroke(
          if (palette.isEink) 1.5.dp else 1.dp,
          if (palette.isEink) palette.cardBorder else palette.cardBorder.copy(alpha = 0.65f),
        ),
    ) {
      Row(
        modifier = Modifier.padding(if (palette.isEink) 2.dp else 3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        CompactModeChip(
          label = stringResource(R.string.mode_local_player),
          icon = Icons.Default.LibraryMusic,
          selected = selectedMode == PlayerMode.LOCAL_PLAYER,
          onClick = { onSelectMode(PlayerMode.LOCAL_PLAYER) },
          modifier = Modifier.testTag("mode_local_button"),
        )
        CompactModeChip(
          label = stringResource(R.string.mode_external_companion),
          icon = Icons.Default.Headphones,
          selected = selectedMode == PlayerMode.EXTERNAL_COMPANION,
          onClick = { onSelectMode(PlayerMode.EXTERNAL_COMPANION) },
          modifier = Modifier.testTag("mode_companion_button"),
        )
      }
    }
  }

  @Composable
  fun TopBarActionButton(
    onClick: () -> Unit,
    testTagName: String,
    active: Boolean = false,
    customActiveTint: Color? = null,
    iconContent: @Composable (tint: Color) -> Unit,
  ) {
    if (palette.isEink) {
      val bg = if (active) palette.accent else palette.cardSurface
      val tint = if (active) palette.onAccent else palette.primaryText
      Surface(
        onClick = onClick,
        shape = RoundedCornerShape(2.dp),
        color = bg,
        border = BorderStroke(1.5.dp, palette.cardBorder),
        modifier = Modifier.size(40.dp).testTag(testTagName),
      ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
          iconContent(tint)
        }
      }
    } else {
      val iconTint = palette.primaryText.copy(alpha = 0.88f)
      val tint =
        when {
          active && customActiveTint != null -> customActiveTint
          active -> palette.accent
          else -> iconTint
        }
      IconButton(
        onClick = onClick,
        modifier = Modifier.size(42.dp).testTag(testTagName),
      ) {
        iconContent(tint)
      }
    }
  }

  val actionIcons: @Composable () -> Unit = {
    val visibilityActive = stageVisibilityMode != StageVisibilityMode.BOTH
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(if (palette.isEink) 4.dp else 0.dp),
    ) {
      TopBarActionButton(
        onClick = onCycleStageVisibility,
        testTagName = "stage_visibility_button",
        active = visibilityActive,
      ) { tint ->
        Icon(
          imageVector = Icons.Default.Layers,
          contentDescription = stringResource(R.string.cd_cycle_stage_visibility),
          tint = tint,
          modifier = Modifier.size(20.dp),
        )
      }

      TopBarActionButton(
        onClick = onToggleClock,
        testTagName = "clock_toggle_button",
        active = clockVisible,
        customActiveTint = Color(clockColorArgb.toInt()),
      ) { tint ->
        Icon(
          imageVector = Icons.Default.Schedule,
          contentDescription = stringResource(R.string.cd_toggle_clock),
          tint = tint,
          modifier = Modifier.size(20.dp),
        )
      }

      TopBarActionButton(
        onClick = onEnterFullscreen,
        testTagName = "fullscreen_button",
      ) { tint ->
        Icon(
          imageVector = Icons.Default.Fullscreen,
          contentDescription = stringResource(R.string.cd_enter_fullscreen),
          tint = tint,
          modifier = Modifier.size(21.dp),
        )
      }

      TopBarActionButton(
        onClick = onOpenSettings,
        testTagName = "open_settings_button",
      ) { tint ->
        Box(contentAlignment = Alignment.TopEnd) {
          Icon(
            imageVector = Icons.Default.Tune,
            contentDescription = stringResource(R.string.cd_open_settings),
            tint = tint,
            modifier = Modifier.size(20.dp),
          )
          if (crackleEnabled) {
            Box(
              modifier =
                Modifier
                  .size(if (palette.isEink) 5.dp else 6.dp)
                  .clip(if (palette.isEink) RoundedCornerShape(0.dp) else CircleShape)
                  .background(palette.accent)
            )
          }
        }
      }

      TopBarActionButton(
        onClick = onOpenThemes,
        testTagName = "open_themes_button",
      ) { tint ->
        Icon(
          imageVector = Icons.Default.Palette,
          contentDescription = stringResource(R.string.cd_open_themes),
          tint = tint,
          modifier = Modifier.size(20.dp),
        )
      }

      TopBarActionButton(
        onClick = onOpenLibrary,
        testTagName = "open_library_button",
      ) { tint ->
        Icon(
          imageVector = Icons.AutoMirrored.Filled.QueueMusic,
          contentDescription = stringResource(R.string.cd_open_library),
          tint = tint,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }

  var showOverflowMenu by remember { mutableStateOf(false) }

  val compactActionIcons: @Composable () -> Unit = {
    val visibilityActive = stageVisibilityMode != StageVisibilityMode.BOTH
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(if (palette.isEink) 4.dp else 0.dp),
    ) {
      TopBarActionButton(
        onClick = onCycleStageVisibility,
        testTagName = "stage_visibility_button",
        active = visibilityActive,
      ) { tint ->
        Icon(
          imageVector = Icons.Default.Layers,
          contentDescription = stringResource(R.string.cd_cycle_stage_visibility),
          tint = tint,
          modifier = Modifier.size(20.dp),
        )
      }

      TopBarActionButton(
        onClick = onToggleClock,
        testTagName = "clock_toggle_button",
        active = clockVisible,
        customActiveTint = Color(clockColorArgb.toInt()),
      ) { tint ->
        Icon(
          imageVector = Icons.Default.Schedule,
          contentDescription = stringResource(R.string.cd_toggle_clock),
          tint = tint,
          modifier = Modifier.size(20.dp),
        )
      }

      TopBarActionButton(
        onClick = onEnterFullscreen,
        testTagName = "fullscreen_button",
      ) { tint ->
        Icon(
          imageVector = Icons.Default.Fullscreen,
          contentDescription = stringResource(R.string.cd_enter_fullscreen),
          tint = tint,
          modifier = Modifier.size(21.dp),
        )
      }

      Box {
        TopBarActionButton(
          onClick = { showOverflowMenu = true },
          testTagName = "overflow_menu_button",
        ) { tint ->
          Icon(
            imageVector = Icons.Default.MoreVert,
            contentDescription = stringResource(R.string.cd_more_options),
            tint = tint,
            modifier = Modifier.size(20.dp),
          )
        }
        DropdownMenu(
          expanded = showOverflowMenu,
          onDismissRequest = { showOverflowMenu = false },
        ) {
          DropdownMenuItem(
            text = { Text(stringResource(R.string.settings_sheet_title)) },
            leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null) },
            onClick = {
              showOverflowMenu = false
              onOpenSettings()
            },
          )
          DropdownMenuItem(
            text = { Text(stringResource(R.string.nav_themes)) },
            leadingIcon = { Icon(Icons.Default.Palette, contentDescription = null) },
            onClick = {
              showOverflowMenu = false
              onOpenThemes()
            },
          )
          DropdownMenuItem(
            text = { Text(stringResource(R.string.nav_library)) },
            leadingIcon = {
              Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null)
            },
            onClick = {
              showOverflowMenu = false
              onOpenLibrary()
            },
          )
        }
      }
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)) {
    val useOverflowMenu = maxWidth < 260.dp
    if (maxWidth >= 600.dp) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Box(
          modifier =
            Modifier
              .weight(1f)
              .padding(end = 8.dp)
              .horizontalScroll(rememberScrollState()),
        ) {
          modePill()
        }
        actionIcons()
      }
    } else {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (useOverflowMenu) compactActionIcons() else actionIcons()
        }
        Box(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          contentAlignment = Alignment.Center,
        ) {
          modePill()
        }
      }
    }
  }
}

@Composable
private fun CompactModeChip(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTurntablePalette.current
  val targetBg =
    when {
      palette.isEink && selected -> palette.accent
      palette.isEink -> Color.Transparent
      selected -> palette.controlPillContainer
      else -> Color.Transparent
    }
  val targetFg =
    when {
      palette.isEink && selected -> palette.onAccent
      palette.isEink -> palette.primaryText
      selected -> palette.primaryText
      else -> palette.secondaryText
    }
  val bg by animateColorAsState(targetValue = targetBg, label = "compactModeBg")
  val fg by animateColorAsState(targetValue = targetFg, label = "compactModeFg")

  Surface(
    onClick = onClick,
    shape = if (palette.isEink) RoundedCornerShape(1.dp) else RoundedCornerShape(50),
    color = if (palette.isEink) targetBg else bg,
    modifier = modifier.heightIn(min = 36.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (palette.isEink) targetFg else fg,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp),
        color = if (palette.isEink) targetFg else fg,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun PortraitMetadataAndProgress(
  uiState: VinylPlayerUiState,
  displayTitle: String,
  displayArtist: String,
  onOpenLibrary: () -> Unit,
  onRequestAudioPermission: () -> Unit,
  onSeekFraction: (Float) -> Unit,
  onPreviewScrubFraction: (Float) -> Unit,
  onScrubStateChanged: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTurntablePalette.current
  val frameModifier =
    if (palette.isEink) {
      modifier
        .clip(RoundedCornerShape(2.dp))
        .background(palette.cardSurface)
        .border(1.5.dp, palette.cardBorder, RoundedCornerShape(2.dp))
        .padding(horizontal = 14.dp, vertical = 10.dp)
    } else {
      modifier
    }

  Column(
    modifier = frameModifier,
    horizontalAlignment = Alignment.Start,
    verticalArrangement = Arrangement.spacedBy(3.dp),
  ) {
    if (!uiState.activeHasTrack) {
      if (uiState.isCompanionMode) {
        Text(
          text = stringResource(R.string.companion_waiting_title),
          fontFamily = if (palette.isEink) JetBrainsMonoFontFamily else SpaceGroteskFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = if (palette.isEink) 18.sp else 21.sp,
          color = palette.primaryText,
        )
        Text(
          text = stringResource(R.string.companion_waiting_subtitle),
          fontFamily = if (palette.isEink) JetBrainsMonoFontFamily else PlusJakartaSansFontFamily,
          fontSize = if (palette.isEink) 12.5.sp else 13.5.sp,
          color = palette.secondaryText,
        )
      } else {
        Text(
          text = stringResource(R.string.no_track_title),
          fontFamily = if (palette.isEink) JetBrainsMonoFontFamily else SpaceGroteskFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = if (palette.isEink) 18.sp else 21.sp,
          color = palette.primaryText,
        )
        Text(
          text = stringResource(R.string.no_track_subtitle),
          fontFamily = if (palette.isEink) JetBrainsMonoFontFamily else PlusJakartaSansFontFamily,
          fontSize = if (palette.isEink) 12.5.sp else 13.5.sp,
          color = palette.secondaryText,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Button(
          onClick = if (uiState.hasAudioPermission) onOpenLibrary else onRequestAudioPermission,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = if (palette.isEink) palette.accent else palette.controlPillContainer,
              contentColor = if (palette.isEink) palette.onAccent else palette.primaryText,
            ),
          shape = if (palette.isEink) RoundedCornerShape(2.dp) else RoundedCornerShape(50),
          modifier = Modifier.height(46.dp).testTag("empty_turntable_cta_button"),
        ) {
          Icon(
            imageVector = Icons.Default.LibraryMusic,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text =
              stringResource(
                if (uiState.hasAudioPermission) R.string.action_open_library
                else R.string.action_grant_permission
              ),
            style = MaterialTheme.typography.labelLarge,
          )
        }
      }
    } else {
      if (uiState.isCompanionMode && !uiState.externalMedia.appName.isNullOrBlank()) {
        Text(
          text =
            stringResource(
              R.string.companion_connected_to,
              uiState.externalMedia.appName.orEmpty(),
            ),
          style = MaterialTheme.typography.labelSmall,
          color = palette.secondaryText,
        )
      }

      Text(
        text = displayTitle,
        fontFamily = if (palette.isEink) JetBrainsMonoFontFamily else SpaceGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = if (palette.isEink) 21.sp else 24.sp,
        lineHeight = if (palette.isEink) 26.sp else 28.sp,
        color = palette.primaryText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = displayArtist,
        fontFamily = if (palette.isEink) JetBrainsMonoFontFamily else PlusJakartaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = if (palette.isEink) 13.5.sp else 14.5.sp,
        color = palette.secondaryText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )

      MinimalProgressBar(
        uiState = uiState,
        onSeekFraction = onSeekFraction,
        onPreviewScrubFraction = onPreviewScrubFraction,
        onScrubStateChanged = onScrubStateChanged,
      )
    }
  }
}

@Composable
private fun LandscapeFooterMetadataStrip(
  uiState: VinylPlayerUiState,
  displayTitle: String,
  displayArtist: String,
  onOpenLibrary: () -> Unit,
  onRequestAudioPermission: () -> Unit,
  onSeekFraction: (Float) -> Unit,
  onPreviewScrubFraction: (Float) -> Unit,
  onScrubStateChanged: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTurntablePalette.current
  val frameModifier =
    if (palette.isEink) {
      modifier
        .padding(bottom = 2.dp)
        .clip(RoundedCornerShape(2.dp))
        .background(palette.cardSurface)
        .border(1.5.dp, palette.cardBorder, RoundedCornerShape(2.dp))
        .padding(horizontal = 14.dp, vertical = 6.dp)
    } else {
      modifier.padding(bottom = 2.dp)
    }

  Column(
    modifier = frameModifier,
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    if (!uiState.activeHasTrack) {
      if (uiState.isCompanionMode) {
        Text(
          text = stringResource(R.string.companion_waiting_title),
          style = MaterialTheme.typography.titleMedium,
          color = palette.primaryText,
        )
      } else {
        OutlinedButton(
          onClick = if (uiState.hasAudioPermission) onOpenLibrary else onRequestAudioPermission,
          shape = if (palette.isEink) RoundedCornerShape(2.dp) else RoundedCornerShape(50),
          border = BorderStroke(if (palette.isEink) 1.5.dp else 1.dp, palette.cardBorder),
          modifier = Modifier.height(40.dp).testTag("empty_turntable_cta_button"),
        ) {
          Text(
            text =
              stringResource(
                if (uiState.hasAudioPermission) R.string.action_open_library
                else R.string.action_grant_permission
              ),
            style = MaterialTheme.typography.labelLarge,
            color = palette.primaryText,
          )
        }
      }
    } else {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = displayTitle,
          fontFamily = if (palette.isEink) JetBrainsMonoFontFamily else SpaceGroteskFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = if (palette.isEink) 15.5.sp else 17.sp,
          color = palette.primaryText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "•  $displayArtist",
          fontFamily = if (palette.isEink) JetBrainsMonoFontFamily else PlusJakartaSansFontFamily,
          fontSize = if (palette.isEink) 13.sp else 14.sp,
          color = palette.secondaryText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      MinimalProgressBar(
        uiState = uiState,
        onSeekFraction = onSeekFraction,
        onPreviewScrubFraction = onPreviewScrubFraction,
        onScrubStateChanged = onScrubStateChanged,
      )
    }
  }
}

@Composable
private fun MinimalProgressBar(
  uiState: VinylPlayerUiState,
  onSeekFraction: (Float) -> Unit,
  onPreviewScrubFraction: (Float) -> Unit,
  onScrubStateChanged: (Boolean) -> Unit,
) {
  val palette = LocalTurntablePalette.current
  var isDraggingSlider by remember { mutableStateOf(false) }
  var sliderValue by remember { mutableFloatStateOf(uiState.progressFraction) }
  val displayedValue = (if (isDraggingSlider) sliderValue else uiState.progressFraction).coerceIn(0f, 1f)
  val canSeek = uiState.activeHasTrack && uiState.activeDurationMs > 0L

  val currentOnSeek by rememberUpdatedState(onSeekFraction)
  val currentOnPreview by rememberUpdatedState(onPreviewScrubFraction)
  val currentOnScrubChanged by rememberUpdatedState(onScrubStateChanged)

  Column(modifier = Modifier.fillMaxWidth()) {
    if (palette.isEink) {
      // Custom crisp E-ink progress bar: thin line track, thicker solid black fill, square thumb
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(28.dp)
            .progressSemantics(displayedValue, 0f..1f)
            .then(
              if (canSeek) {
                Modifier
                  .pointerInput(Unit) {
                    detectTapGestures { offset ->
                      val f = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                      sliderValue = f
                      currentOnSeek(f)
                    }
                  }
                  .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                      onDragStart = { startOffset ->
                        isDraggingSlider = true
                        currentOnScrubChanged(true)
                        val f =
                          (startOffset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        sliderValue = f
                        currentOnPreview(f)
                      },
                      onHorizontalDrag = { change, _ ->
                        change.consume()
                        val f =
                          (change.position.x / size.width.toFloat().coerceAtLeast(1f))
                            .coerceIn(0f, 1f)
                        sliderValue = f
                        currentOnPreview(f)
                      },
                      onDragEnd = {
                        currentOnSeek(sliderValue)
                        isDraggingSlider = false
                        currentOnScrubChanged(false)
                      },
                      onDragCancel = {
                        isDraggingSlider = false
                        currentOnScrubChanged(false)
                      },
                    )
                  }
              } else {
                Modifier
              }
            )
            .testTag("progress_slider"),
        contentAlignment = Alignment.Center,
      ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          val thumbSizePx = 11.dp.toPx()
          val halfThumb = thumbSizePx / 2f
          val trackStart = halfThumb
          val trackEnd = (size.width - halfThumb).coerceAtLeast(trackStart)
          val trackSpan = (trackEnd - trackStart).coerceAtLeast(1f)
          val centerY = size.height / 2f
          val fillX = trackStart + trackSpan * displayedValue

          // Thin unplayed track line
          val thinHeight = 2.dp.toPx()
          val inactiveTrackColor =
            if (palette.isLightTheme) {
              if (canSeek) Color(0xFF91908A) else Color(0xFFB5B4AC)
            } else {
              if (canSeek) Color(0xFF6B6A64) else Color(0xFF3F3E3A)
            }
          drawRect(
            color = inactiveTrackColor,
            topLeft = Offset(trackStart, centerY - thinHeight / 2f),
            size = Size(trackSpan, thinHeight),
          )

          // Thicker solid matte ink played progress bar
          val activeHeight = 4.5.dp.toPx()
          drawRect(
            color = if (canSeek) palette.primaryText else palette.secondaryText,
            topLeft = Offset(trackStart, centerY - activeHeight / 2f),
            size = Size((fillX - trackStart).coerceAtLeast(0f), activeHeight),
          )

          // Crisp rectangular square marker thumb
          if (canSeek) {
            drawRect(
              color = palette.primaryText,
              topLeft = Offset(fillX - halfThumb, centerY - halfThumb),
              size = Size(thumbSizePx, thumbSizePx),
            )
          }
        }
      }
    } else {
      Slider(
        value = displayedValue,
        enabled = canSeek,
        onValueChange = { value ->
          if (!isDraggingSlider) {
            isDraggingSlider = true
            onScrubStateChanged(true)
          }
          sliderValue = value
          onPreviewScrubFraction(value)
        },
        onValueChangeFinished = {
          onSeekFraction(sliderValue)
          isDraggingSlider = false
          onScrubStateChanged(false)
        },
        colors =
          SliderDefaults.colors(
            thumbColor = palette.primaryText,
            activeTrackColor = palette.primaryText.copy(alpha = 0.85f),
            inactiveTrackColor = palette.secondaryText.copy(alpha = 0.25f),
            disabledThumbColor = palette.cardBorder,
            disabledActiveTrackColor = palette.cardBorder,
            disabledInactiveTrackColor = palette.cardSurface,
          ),
        modifier = Modifier.fillMaxWidth().height(26.dp).testTag("progress_slider"),
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = formatDuration(uiState.activePositionMs),
        style = MaterialTheme.typography.labelSmall,
        color = if (palette.isEink) palette.primaryText else palette.secondaryText,
      )
      Text(
        text = formatDuration(uiState.activeDurationMs),
        style = MaterialTheme.typography.labelSmall,
        color = palette.secondaryText,
      )
    }
  }
}

@Composable
private fun EinkSquareActionButton(
  onClick: () -> Unit,
  enabled: Boolean,
  invertedDefault: Boolean,
  sizeDp: Dp,
  borderWidth: Dp,
  modifier: Modifier = Modifier,
  content: @Composable (tint: Color) -> Unit,
) {
  val palette = LocalTurntablePalette.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  var isFlashing by remember { mutableStateOf(false) }
  val scope = rememberCoroutineScope()

  val isInverted =
    if (!enabled) invertedDefault
    else (invertedDefault xor (isPressed || isFlashing))

  val bg = if (isInverted) palette.accent else palette.cardSurface
  val fg =
    when {
      !enabled && invertedDefault -> palette.onAccent.copy(alpha = 0.45f)
      !enabled -> palette.primaryText.copy(alpha = 0.35f)
      isInverted -> palette.onAccent
      else -> palette.primaryText
    }

  Box(
    modifier =
      modifier
        .size(sizeDp)
        .clip(RoundedCornerShape(2.dp))
        .background(bg)
        .border(borderWidth, palette.cardBorder, RoundedCornerShape(2.dp))
        .clickable(
          interactionSource = interactionSource,
          indication = null,
          enabled = enabled,
          onClick = {
            scope.launch {
              isFlashing = true
              delay(95L)
              isFlashing = false
            }
            onClick()
          },
        ),
    contentAlignment = Alignment.Center,
  ) {
    content(fg)
  }
}

@Composable
private fun TransportControlPill(
  isPlaying: Boolean,
  hasTrack: Boolean,
  onTogglePlayPause: () -> Unit,
  onNext: () -> Unit,
  onPrevious: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTurntablePalette.current

  if (palette.isEink) {
    Row(
      modifier = modifier,
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      EinkSquareActionButton(
        onClick = onPrevious,
        enabled = hasTrack,
        invertedDefault = false,
        sizeDp = 48.dp,
        borderWidth = 1.5.dp,
        modifier = Modifier.testTag("previous_button"),
      ) { tint ->
        Icon(
          imageVector = Icons.Default.SkipPrevious,
          contentDescription = stringResource(R.string.cd_previous),
          tint = tint,
          modifier = Modifier.size(24.dp),
        )
      }

      EinkSquareActionButton(
        onClick = onTogglePlayPause,
        enabled = hasTrack,
        invertedDefault = true,
        sizeDp = 58.dp,
        borderWidth = 2.dp,
        modifier = Modifier.testTag("play_pause_button"),
      ) { tint ->
        Icon(
          imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
          contentDescription =
            stringResource(if (isPlaying) R.string.cd_pause else R.string.cd_play),
          tint = tint,
          modifier = Modifier.size(30.dp),
        )
      }

      EinkSquareActionButton(
        onClick = onNext,
        enabled = hasTrack,
        invertedDefault = false,
        sizeDp = 48.dp,
        borderWidth = 1.5.dp,
        modifier = Modifier.testTag("next_button"),
      ) { tint ->
        Icon(
          imageVector = Icons.Default.SkipNext,
          contentDescription = stringResource(R.string.cd_next),
          tint = tint,
          modifier = Modifier.size(24.dp),
        )
      }
    }
    return
  }

  Surface(
    shape = RoundedCornerShape(50),
    color = palette.controlPillContainer,
    border = BorderStroke(1.dp, palette.cardBorder.copy(alpha = 0.7f)),
    shadowElevation = 6.dp,
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      IconButton(
        onClick = onPrevious,
        enabled = hasTrack,
        modifier = Modifier.size(48.dp).testTag("previous_button"),
      ) {
        Icon(
          imageVector = Icons.Default.SkipPrevious,
          contentDescription = stringResource(R.string.cd_previous),
          tint =
            if (hasTrack) palette.controlPillContent
            else palette.controlPillContent.copy(alpha = 0.35f),
          modifier = Modifier.size(26.dp),
        )
      }

      Box(
        modifier =
          Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(
              if (hasTrack) palette.controlPillContent.copy(alpha = 0.10f)
              else Color.Transparent
            )
            .clickable(enabled = hasTrack, onClick = onTogglePlayPause)
            .testTag("play_pause_button"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
          contentDescription =
            stringResource(if (isPlaying) R.string.cd_pause else R.string.cd_play),
          tint =
            if (hasTrack) palette.controlPillContent
            else palette.controlPillContent.copy(alpha = 0.35f),
          modifier = Modifier.size(30.dp),
        )
      }

      IconButton(
        onClick = onNext,
        enabled = hasTrack,
        modifier = Modifier.size(48.dp).testTag("next_button"),
      ) {
        Icon(
          imageVector = Icons.Default.SkipNext,
          contentDescription = stringResource(R.string.cd_next),
          tint =
            if (hasTrack) palette.controlPillContent
            else palette.controlPillContent.copy(alpha = 0.35f),
          modifier = Modifier.size(26.dp),
        )
      }
    }
  }
}

@Composable
private fun MinimalBottomControlBar(
  isPlaying: Boolean,
  hasTrack: Boolean,
  canFavorite: Boolean,
  isFavorite: Boolean,
  onTogglePlayPause: () -> Unit,
  onNext: () -> Unit,
  onPrevious: () -> Unit,
  onOpenThemes: () -> Unit,
  onToggleFavorite: () -> Unit,
) {
  val palette = LocalTurntablePalette.current

  Box(
    modifier =
      Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 10.dp),
  ) {
    // Bottom-left: subtle small circle (or crisp ink square in E-ink) to open theme selector
    if (palette.isEink) {
      EinkSquareActionButton(
        onClick = onOpenThemes,
        enabled = true,
        invertedDefault = false,
        sizeDp = 48.dp,
        borderWidth = 1.5.dp,
        modifier = Modifier.align(Alignment.CenterStart).testTag("bottom_theme_dot_button"),
      ) { tint ->
        Icon(
          imageVector = Icons.Default.Palette,
          contentDescription = stringResource(R.string.cd_open_themes),
          tint = tint,
          modifier = Modifier.size(20.dp),
        )
      }
    } else {
      Box(
        modifier =
          Modifier
            .align(Alignment.CenterStart)
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onOpenThemes)
            .testTag("bottom_theme_dot_button"),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier =
            Modifier
              .size(26.dp)
              .shadow(4.dp, CircleShape)
              .clip(CircleShape)
              .background(palette.themeDotColor)
              .border(1.5.dp, palette.cardBorder, CircleShape)
        )
      }
    }

    TransportControlPill(
      isPlaying = isPlaying,
      hasTrack = hasTrack,
      onTogglePlayPause = onTogglePlayPause,
      onNext = onNext,
      onPrevious = onPrevious,
      modifier = Modifier.align(Alignment.Center),
    )

    // Bottom-right: Heart button to favorite the current track
    if (palette.isEink) {
      EinkSquareActionButton(
        onClick = onToggleFavorite,
        enabled = canFavorite,
        invertedDefault = isFavorite,
        sizeDp = 48.dp,
        borderWidth = 1.5.dp,
        modifier = Modifier.align(Alignment.CenterEnd).testTag("favorite_button"),
      ) { tint ->
        Icon(
          imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
          contentDescription =
            stringResource(
              if (isFavorite) R.string.cd_favorite_remove else R.string.cd_favorite_add
            ),
          tint = tint,
          modifier = Modifier.size(22.dp),
        )
      }
    } else {
      IconButton(
        onClick = onToggleFavorite,
        enabled = canFavorite,
        modifier = Modifier.align(Alignment.CenterEnd).size(48.dp).testTag("favorite_button"),
      ) {
        Icon(
          imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
          contentDescription =
            stringResource(
              if (isFavorite) R.string.cd_favorite_remove else R.string.cd_favorite_add
            ),
          tint =
            when {
              !canFavorite -> palette.secondaryText.copy(alpha = 0.35f)
              isFavorite -> palette.heartFavoriteColor
              else -> palette.secondaryText
            },
          modifier = Modifier.size(24.dp),
        )
      }
    }
  }
}

@Composable
private fun CompanionPermissionOnboarding(
  onGrantAccess: () -> Unit,
  onSwitchToLocal: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTurntablePalette.current

  Surface(
    shape = RoundedCornerShape(24.dp),
    color = palette.cardSurface,
    border = BorderStroke(1.dp, palette.cardBorder),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Box(
        modifier =
          Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(palette.accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Default.NotificationsActive,
          contentDescription = null,
          tint = palette.accent,
          modifier = Modifier.size(32.dp),
        )
      }

      Text(
        text = stringResource(R.string.companion_permission_title),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = palette.primaryText,
        textAlign = TextAlign.Center,
      )

      Text(
        text = stringResource(R.string.companion_permission_body),
        style = MaterialTheme.typography.bodyMedium,
        color = palette.secondaryText,
        textAlign = TextAlign.Center,
      )

      Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.studioBackgroundBottom,
        border = BorderStroke(1.dp, palette.cardBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = stringResource(R.string.companion_permission_hint),
          style = MaterialTheme.typography.labelLarge,
          color = palette.primaryText,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        )
      }

      Button(
        onClick = onGrantAccess,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = palette.accent,
            contentColor = palette.onAccent,
          ),
        shape = RoundedCornerShape(50),
        modifier =
          Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag("grant_notification_access_button"),
      ) {
        Icon(
          imageVector = Icons.Default.NotificationsActive,
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.companion_permission_cta),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
      }

      OutlinedButton(
        onClick = onSwitchToLocal,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, palette.cardBorder),
        modifier =
          Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("switch_to_local_from_onboarding_button"),
      ) {
        Text(
          text = stringResource(R.string.mode_local_player),
          style = MaterialTheme.typography.labelLarge,
          color = palette.primaryText,
        )
      }
    }
  }
}

@Preview(showBackground = true, backgroundColor = 0xFF2B2B2D, widthDp = 412, heightDp = 892)
@Composable
private fun TurntableScreenPreview() {
  VinylPlayerTheme(turntableTheme = TurntableTheme.MODERN_BLACK) {
    TurntableScreen(
      uiState = VinylPlayerUiState(hasAudioPermission = true),
      onOpenLibrary = {},
      onRequestAudioPermission = {},
      onOpenNotificationAccessSettings = {},
      onSelectPlayerMode = {},
      onTogglePlayPause = {},
      onNext = {},
      onPrevious = {},
      onSeekFraction = {},
      onPreviewScrubFraction = {},
      onScrubStateChanged = {},
      onVolumeChange = {},
      onToggleShuffle = {},
      onCycleRepeat = {},
      onToggleCrackle = {},
      onCrackleIntensityChange = {},
      onSelectTheme = {},
      onSelectDiscStyle = {},
      onSelectLabelStyle = {},
      onPickCustomLabelImage = {},
      onClearCustomLabel = {},
      onSelectDiscTransitionStyle = {},
      onCycleStageVisibility = {},
      onToggleFavorite = {},
      onSetFullscreen = {},
      onToggleClock = {},
      onSetClockShowSeconds = {},
      onSetClockShowDate = {},
      onSetClockBlinkColon = {},
      onSetClockUse24Hour = {},
      onSetClockPlacement = { _, _, _, _ -> },
      onSetClockScale = { _, _ -> },
      onCenterClock = {},
      onResetClockPlacement = {},
      onSetClockColorArgb = {},
    )
  }
}
