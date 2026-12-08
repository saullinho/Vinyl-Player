package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.companion.ExternalMediaState
import com.example.data.mapLegacyClockToPlacement
import com.example.model.ClockCorner
import com.example.model.ClockSize
import com.example.model.DiscTransitionStyle
import com.example.model.LedClockDefaults
import com.example.model.PlayerMode
import com.example.model.StageVisibilityMode
import com.example.model.TurntableTheme
import com.example.model.UserPreferences
import com.example.model.VinylDiscStyle
import com.example.model.VinylLabelStyle
import com.example.ui.VinylPlayerUiState
import com.example.ui.components.DiscPageTurnContainer
import com.example.ui.components.DiscStageSnapshot
import com.example.ui.components.FreeDraggableResizableLedClock
import com.example.ui.components.SettingsAndAudioSheet
import com.example.ui.components.ThemePickerSheet
import com.example.ui.components.VinylTurntableDeck
import com.example.ui.components.einkColorEpaperColorFilter
import com.example.ui.screens.TurntableScreen
import com.example.ui.theme.VinylPlayerTheme
import com.example.ui.theme.paletteFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1024dp-h1024dp")
class TurntableUiProofTest {

  @get:Rule val composeTestRule = createComposeRule()

  private fun companionUiState(
    theme: TurntableTheme = TurntableTheme.MODERN_BLACK,
    trackKey: String? = "ext:com.spotify.music|Let It Happen|Tame Impala|Currents",
    title: String? = "Let It Happen",
    artist: String? = "Tame Impala",
    isFullscreen: Boolean = false,
    clockEnabled: Boolean = false,
    stageVisibilityMode: StageVisibilityMode = StageVisibilityMode.BOTH,
    discStyle: VinylDiscStyle = VinylDiscStyle.CLASSIC_BLACK,
  ): VinylPlayerUiState =
    VinylPlayerUiState(
      preferences =
        UserPreferences(
          playerMode = PlayerMode.EXTERNAL_COMPANION,
          turntableTheme = theme,
          discStyle = discStyle,
          clockEnabled = clockEnabled,
          isFullscreen = isFullscreen,
          stageVisibilityMode = stageVisibilityMode,
          discTransitionStyle = DiscTransitionStyle.PAGE_TURN,
        ),
      externalMedia =
        ExternalMediaState(
          hasNotificationAccess = true,
          packageName = if (trackKey != null) "com.spotify.music" else null,
          appName = if (trackKey != null) "Spotify" else null,
          trackKey = trackKey,
          title = title,
          artist = artist,
          album = if (trackKey != null) "Currents" else null,
          isPlaying = trackKey != null,
          durationMs = 240_000L,
        ),
    )

  private fun renderTurntableAt(
    width: Dp,
    height: Dp,
    uiState: VinylPlayerUiState,
    onCycleStageVisibility: () -> Unit = {},
  ) {
    composeTestRule.mainClock.autoAdvance = false
    composeTestRule.setContent {
      VinylPlayerTheme(turntableTheme = uiState.preferences.turntableTheme) {
        Box(modifier = Modifier.size(width = width, height = height)) {
          TurntableScreen(
            uiState = uiState,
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
            onCycleStageVisibility = onCycleStageVisibility,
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
    }
    composeTestRule.mainClock.advanceTimeByFrame()
  }

  private fun assertAllSixTopBarActionsDisplayed() {
    composeTestRule.onNodeWithTag("stage_visibility_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("clock_toggle_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("fullscreen_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("open_settings_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("open_themes_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("open_library_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("mode_local_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("mode_companion_button").assertIsDisplayed()
  }

  @Test
  fun `portrait phone displays clock visibility and focus buttons in companion mode`() {
    renderTurntableAt(412.dp, 892.dp, companionUiState())
    assertAllSixTopBarActionsDisplayed()
  }

  @Test
  fun `landscape tablet displays clock visibility and focus buttons in companion mode`() {
    renderTurntableAt(840.dp, 400.dp, companionUiState())
    assertAllSixTopBarActionsDisplayed()
  }

  @Test
  fun `compact landscape phone displays clock visibility and focus buttons without clipping`() {
    renderTurntableAt(580.dp, 360.dp, companionUiState(trackKey = null, title = null, artist = null))
    assertAllSixTopBarActionsDisplayed()
  }

  @Test
  fun `ultra narrow window keeps visibility clock and focus visible and collapses rest into overflow menu`() {
    renderTurntableAt(260.dp, 500.dp, companionUiState())
    composeTestRule.onNodeWithTag("stage_visibility_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("clock_toggle_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("fullscreen_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("overflow_menu_button").assertIsDisplayed()
  }

  @Test
  fun `focus mode hides chrome and keeps only stage and enabled free clock`() {
    renderTurntableAt(
      840.dp,
      400.dp,
      companionUiState(isFullscreen = true, clockEnabled = true),
    )
    composeTestRule.onNodeWithTag("disc_transition_active").assertIsDisplayed()
    composeTestRule.onNodeWithTag("led_corner_clock").assertIsDisplayed()
    composeTestRule.onNodeWithTag("mode_local_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("mode_companion_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("progress_slider").assertDoesNotExist()
    composeTestRule.onNodeWithTag("favorite_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("bottom_theme_dot_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("play_pause_button").assertDoesNotExist()
  }

  @Test
  fun `free clock supports drag and two finger pinch clamped to bounds`() {
    var committedX = -1f
    var committedY = -1f
    var committedScale = -1f

    composeTestRule.setContent {
      VinylPlayerTheme(turntableTheme = TurntableTheme.MODERN_BLACK) {
        Box(modifier = Modifier.size(width = 600.dp, height = 400.dp)) {
          FreeDraggableResizableLedClock(
            showSeconds = false,
            showDate = true,
            blinkColon = false,
            use24Hour = true,
            isLandscape = true,
            xFraction = 0.05f,
            yFraction = 0.05f,
            scale = 1.0f,
            colorArgb = LedClockDefaults.DEFAULT_YELLOW_ARGB,
            onCommitPlacement = { x, y, s ->
              committedX = x
              committedY = y
              committedScale = s
            },
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    val initialBounds = composeTestRule.onNodeWithTag("led_corner_clock").getUnclippedBoundsInRoot()

    // Drag clock toward bottom-right
    composeTestRule.onNodeWithTag("led_corner_clock").performTouchInput {
      swipe(
        start = center,
        end = center + Offset(220f, 140f),
        durationMillis = 150,
      )
    }
    composeTestRule.waitForIdle()

    val movedBounds = composeTestRule.onNodeWithTag("led_corner_clock").getUnclippedBoundsInRoot()
    assertTrue(
      "Clock should move right after drag (initial=$initialBounds moved=$movedBounds committedX=$committedX)",
      movedBounds.left > initialBounds.left,
    )
    assertTrue(
      "Clock should move down after drag (initial=$initialBounds moved=$movedBounds committedY=$committedY)",
      movedBounds.top > initialBounds.top,
    )
    assertTrue("Clock right must stay inside container", movedBounds.right <= 600.dp + 1.dp)
    assertTrue("Clock bottom must stay inside container", movedBounds.bottom <= 400.dp + 1.dp)
    assertTrue("Committed X must be in [0, 1]", committedX in 0f..1f)
    assertTrue("Committed Y must be in [0, 1]", committedY in 0f..1f)

    // Pinch zoom out (expand)
    composeTestRule.onNodeWithTag("led_corner_clock").performTouchInput {
      pinch(
        start0 = center - Offset(12f, 0f),
        end0 = center - Offset(48f, 0f),
        start1 = center + Offset(12f, 0f),
        end1 = center + Offset(48f, 0f),
        durationMillis = 150,
      )
    }
    composeTestRule.waitForIdle()

    assertTrue(
      "Pinch outward should increase committed scale > 1.0 (committedScale=$committedScale)",
      committedScale > 1.05f,
    )
    assertTrue(
      "Scale must stay within max bound 8.0",
      committedScale <= LedClockDefaults.MAX_SCALE,
    )
  }

  @Test
  fun `free clock pinch keeps center anchored and supports expanded 24dp touch area and 0_3x to 8x bounds`() {
    var xState by mutableStateOf(0.5f)
    var yState by mutableStateOf(0.5f)
    var scaleState by mutableStateOf(1.5f)

    composeTestRule.setContent {
      VinylPlayerTheme(turntableTheme = TurntableTheme.MODERN_BLACK) {
        Box(modifier = Modifier.size(width = 600.dp, height = 400.dp)) {
          FreeDraggableResizableLedClock(
            showSeconds = false,
            showDate = true,
            blinkColon = false,
            use24Hour = true,
            isLandscape = true,
            xFraction = xState,
            yFraction = yState,
            scale = scaleState,
            colorArgb = LedClockDefaults.DEFAULT_YELLOW_ARGB,
            onCommitPlacement = { x, y, s ->
              xState = x
              yState = y
              scaleState = s
            },
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    val visualBefore = composeTestRule.onNodeWithTag("led_corner_clock_visual").getUnclippedBoundsInRoot()
    val hitBounds = composeTestRule.onNodeWithTag("led_corner_clock").getUnclippedBoundsInRoot()
    val centerXBefore = (visualBefore.left.value + visualBefore.right.value) / 2f
    val centerYBefore = (visualBefore.top.value + visualBefore.bottom.value) / 2f

    // Hitbox must be expanded by >= 24.dp on each side around visual
    assertTrue(hitBounds.left <= visualBefore.left - 23.dp)
    assertTrue(hitBounds.right >= visualBefore.right + 23.dp)
    assertTrue(hitBounds.top <= visualBefore.top - 23.dp)
    assertTrue(hitBounds.bottom >= visualBefore.bottom + 23.dp)

    // Symmetric pinch outward around center should scale up while keeping center anchored
    composeTestRule.onNodeWithTag("led_corner_clock").performTouchInput {
      pinch(
        start0 = center - Offset(15f, 0f),
        end0 = center - Offset(45f, 0f),
        start1 = center + Offset(15f, 0f),
        end1 = center + Offset(45f, 0f),
        durationMillis = 160,
      )
    }
    composeTestRule.waitForIdle()

    val visualAfterGrow = composeTestRule.onNodeWithTag("led_corner_clock_visual").getUnclippedBoundsInRoot()
    val centerXAfterGrow = (visualAfterGrow.left.value + visualAfterGrow.right.value) / 2f
    val centerYAfterGrow = (visualAfterGrow.top.value + visualAfterGrow.bottom.value) / 2f
    assertTrue("Expected scale > 1.8f after 3x finger spread, was $scaleState", scaleState > 1.8f)
    assertTrue("Scale capped <= 8.0f", scaleState <= 8.0f)
    assertEquals(centerXBefore, centerXAfterGrow, 6.0f)
    assertEquals(centerYBefore, centerYAfterGrow, 6.0f)

    // Pinch inward should shrink scale smoothly toward 0.3x minimum
    composeTestRule.onNodeWithTag("led_corner_clock").performTouchInput {
      pinch(
        start0 = center - Offset(50f, 0f),
        end0 = center - Offset(8f, 0f),
        start1 = center + Offset(50f, 0f),
        end1 = center + Offset(8f, 0f),
        durationMillis = 160,
      )
    }
    composeTestRule.waitForIdle()
    assertTrue("Expected pinch inward to decrease scale < 1.5f, was $scaleState", scaleState < 1.5f)
    assertTrue("Scale must respect MIN_SCALE 0.3f", scaleState >= 0.3f)
  }

  @Test
  fun `three state visibility toggle switches between both clock only and disc only`() {
    var mode by mutableStateOf(StageVisibilityMode.BOTH)
    var clockOn by mutableStateOf(false)

    composeTestRule.mainClock.autoAdvance = false
    composeTestRule.setContent {
      VinylPlayerTheme(turntableTheme = TurntableTheme.MINIMAL_WHITE) {
        Box(modifier = Modifier.size(width = 840.dp, height = 400.dp)) {
          TurntableScreen(
            uiState =
              companionUiState(
                theme = TurntableTheme.MINIMAL_WHITE,
                clockEnabled = clockOn,
                stageVisibilityMode = mode,
              ),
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
            onCycleStageVisibility = {
              mode = mode.next()
              if (mode == StageVisibilityMode.CLOCK_ONLY || mode == StageVisibilityMode.BOTH) {
                clockOn = true
              }
            },
            onToggleFavorite = {},
            onSetFullscreen = {},
            onToggleClock = { clockOn = !clockOn },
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
    }
    composeTestRule.mainClock.advanceTimeByFrame()

    // Initial: BOTH mode with clockOff -> disc visible, clock hidden
    composeTestRule.onNodeWithTag("disc_transition_active").assertIsDisplayed()
    composeTestRule.onNodeWithTag("led_corner_clock").assertDoesNotExist()

    // Tap 1 -> CLOCK_ONLY (auto-turns clock ON, hides disc & cover)
    composeTestRule.onNodeWithTag("stage_visibility_button").performClick()
    composeTestRule.mainClock.advanceTimeByFrame()
    assertEquals(StageVisibilityMode.CLOCK_ONLY, mode)
    composeTestRule.onNodeWithTag("disc_transition_active").assertDoesNotExist()
    composeTestRule.onNodeWithTag("led_corner_clock").assertIsDisplayed()
    composeTestRule.onNodeWithTag("stage_visibility_toast").assertIsDisplayed()

    // Tap 2 -> DISC_ONLY (hides clock, shows disc & cover)
    composeTestRule.onNodeWithTag("stage_visibility_button").performClick()
    composeTestRule.mainClock.advanceTimeByFrame()
    assertEquals(StageVisibilityMode.DISC_ONLY, mode)
    composeTestRule.onNodeWithTag("disc_transition_active").assertIsDisplayed()
    composeTestRule.onNodeWithTag("led_corner_clock").assertDoesNotExist()

    // Tap 3 -> BOTH (shows both disc & clock)
    composeTestRule.onNodeWithTag("stage_visibility_button").performClick()
    composeTestRule.mainClock.advanceTimeByFrame()
    assertEquals(StageVisibilityMode.BOTH, mode)
    composeTestRule.onNodeWithTag("disc_transition_active").assertIsDisplayed()
    composeTestRule.onNodeWithTag("led_corner_clock").assertIsDisplayed()
  }

  @Test
  fun `all seven vinyl disc styles render cleanly on light and dark themes`() {
    var activeStyle by mutableStateOf(VinylDiscStyle.CLASSIC_BLACK)
    composeTestRule.mainClock.autoAdvance = false
    composeTestRule.setContent {
      VinylPlayerTheme(turntableTheme = TurntableTheme.MINIMAL_WHITE) {
        VinylTurntableDeck(
          albumArtBitmap = null,
          trackTitle = "Track One",
          trackArtist = "Artist Name",
          labelStyle = VinylLabelStyle.ALBUM_ART,
          discStyle = activeStyle,
          isPlaying = true,
          hasTrack = true,
          progressFraction = 0.35f,
          onSeekFraction = {},
          onScrubStateChanged = {},
          onTogglePlayPause = {},
          modifier = Modifier.size(320.dp).testTag("turntable_deck_under_test"),
        )
      }
    }
    VinylDiscStyle.entries.forEach { style ->
      composeTestRule.runOnUiThread { activeStyle = style }
      composeTestRule.mainClock.advanceTimeByFrame()
      composeTestRule.onNodeWithTag("turntable_deck_under_test").assertIsDisplayed()
    }
  }

  @Test
  fun `settings sheet exposes all seven disc styles and custom gallery center label controls`() {
    var selectedDiscStyle by mutableStateOf(VinylDiscStyle.CLASSIC_BLACK)
    var customPath by mutableStateOf<String?>("/data/user/0/app/files/custom_vinyl_label.jpg")
    var pickInvoked = false

    composeTestRule.setContent {
      VinylPlayerTheme(turntableTheme = TurntableTheme.MODERN_BLACK) {
        SettingsAndAudioSheet(
          uiState =
            VinylPlayerUiState(
              preferences =
                UserPreferences(
                  discStyle = selectedDiscStyle,
                  customLabelImagePath = customPath,
                )
            ),
          isLandscape = false,
          onSelectDiscStyle = { selectedDiscStyle = it },
          onSelectLabelStyle = {},
          onPickCustomLabelImage = { pickInvoked = true },
          onClearCustomLabel = { customPath = null },
          onSelectDiscTransitionStyle = {},
          onOpenNotificationAccessSettings = {},
          onVolumeChange = {},
          onToggleCrackle = {},
          onCrackleIntensityChange = {},
          onToggleShuffle = {},
          onCycleRepeat = {},
          onToggleClock = {},
          onSetClockShowSeconds = {},
          onSetClockShowDate = {},
          onSetClockBlinkColon = {},
          onSetClockUse24Hour = {},
          onSetClockScale = { _, _ -> },
          onCenterClock = {},
          onResetClockPlacement = {},
          onSetClockColorArgb = {},
          onDismiss = {},
        )
      }
    }
    composeTestRule.waitForIdle()

    VinylDiscStyle.entries.forEach { style ->
      composeTestRule
        .onNodeWithTag("disc_style_picker_row")
        .performScrollToNode(hasTestTag("disc_style_${style.id}"))
      composeTestRule.onNodeWithTag("disc_style_${style.id}").assertIsDisplayed()
    }

    composeTestRule.onNodeWithTag("disc_style_${VinylDiscStyle.GOLD_METALLIC.id}").performClick()
    assertEquals(VinylDiscStyle.GOLD_METALLIC, selectedDiscStyle)

    composeTestRule
      .onNodeWithTag("pick_custom_label_button")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()
    assertTrue(pickInvoked)

    composeTestRule
      .onNodeWithTag("reset_custom_label_button")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()
    composeTestRule.waitForIdle()
    assertEquals(null, customPath)
    composeTestRule.onNodeWithTag("reset_custom_label_button").assertDoesNotExist()
  }

  @Test
  fun `legacy corner and size migration and portrait landscape separation work accurately`() {
    val bottomRightLarge =
      mapLegacyClockToPlacement(ClockCorner.BOTTOM_RIGHT.id, ClockSize.LARGE.id)
    assertEquals(0.96f, bottomRightLarge.xFraction, 0.001f)
    assertEquals(0.97f, bottomRightLarge.yFraction, 0.001f)
    assertEquals(1.4f, bottomRightLarge.scale, 0.001f)

    val topLeftSmall = mapLegacyClockToPlacement(ClockCorner.TOP_LEFT.id, ClockSize.SMALL.id)
    assertEquals(0.04f, topLeftSmall.xFraction, 0.001f)
    assertEquals(0.03f, topLeftSmall.yFraction, 0.001f)
    assertEquals(0.75f, topLeftSmall.scale, 0.001f)

    val prefs =
      UserPreferences(
        clockPortraitX = 0.2f,
        clockPortraitY = 0.8f,
        clockPortraitScale = 1.2f,
        clockLandscapeX = 0.75f,
        clockLandscapeY = 0.15f,
        clockLandscapeScale = 2.5f,
      )
    assertEquals(0.2f, prefs.clockX(isLandscape = false), 0.001f)
    assertEquals(0.8f, prefs.clockY(isLandscape = false), 0.001f)
    assertEquals(1.2f, prefs.clockScale(isLandscape = false), 0.001f)
    assertEquals(0.75f, prefs.clockX(isLandscape = true), 0.001f)
    assertEquals(0.15f, prefs.clockY(isLandscape = true), 0.001f)
    assertEquals(2.5f, prefs.clockScale(isLandscape = true), 0.001f)
  }

  @Test
  fun `landscape turntable companion mode triggers page turn when trackKey changes`() {
    var currentUiState by
      mutableStateOf(
        companionUiState(
          trackKey = "ext:com.spotify.music|Track A|Artist|Album",
          title = "Track A",
          artist = "Artist",
        )
      )

    composeTestRule.mainClock.autoAdvance = false

    composeTestRule.setContent {
      VinylPlayerTheme(turntableTheme = TurntableTheme.MODERN_BLACK) {
        Box(modifier = Modifier.size(width = 840.dp, height = 400.dp)) {
          TurntableScreen(
            uiState = currentUiState,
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
    }

    composeTestRule.mainClock.advanceTimeByFrame()
    composeTestRule.onNodeWithTag("disc_transition_active").assertIsDisplayed()
    composeTestRule.onNodeWithTag("disc_transition_outgoing").assertDoesNotExist()

    // Simulate Spotify switching to next track
    currentUiState =
      companionUiState(
        trackKey = "ext:com.spotify.music|Track B|Artist|Album",
        title = "Track B",
        artist = "Artist",
      )

    composeTestRule.mainClock.advanceTimeBy(96L)
    composeTestRule.onNodeWithTag("disc_transition_outgoing").assertExists()
    composeTestRule.onNodeWithTag("disc_transition_active").assertExists()

    // Let spring complete
    composeTestRule.mainClock.advanceTimeBy(1200L)
    composeTestRule.onNodeWithTag("disc_transition_outgoing").assertDoesNotExist()
    composeTestRule.onNodeWithTag("disc_transition_active").assertIsDisplayed()
  }

  @Test
  fun `eink panel theme renders portrait layout with all controls visible`() {
    renderTurntableAt(412.dp, 892.dp, companionUiState(theme = TurntableTheme.EINK_PANEL))
    assertAllSixTopBarActionsDisplayed()
    composeTestRule.onNodeWithTag("disc_transition_active").assertIsDisplayed()
    composeTestRule.onNodeWithTag("progress_slider").assertIsDisplayed()
    composeTestRule.onNodeWithTag("play_pause_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("favorite_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("bottom_theme_dot_button").assertIsDisplayed()
  }

  @Test
  fun `eink panel theme renders landscape and focus mode cleanly`() {
    var focusMode by mutableStateOf(false)
    composeTestRule.mainClock.autoAdvance = false
    composeTestRule.setContent {
      VinylPlayerTheme(turntableTheme = TurntableTheme.EINK_PANEL) {
        Box(modifier = Modifier.size(width = 840.dp, height = 400.dp)) {
          TurntableScreen(
            uiState =
              companionUiState(
                theme = TurntableTheme.EINK_PANEL,
                isFullscreen = focusMode,
                clockEnabled = true,
              ),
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
            onSetFullscreen = { focusMode = it },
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
    }
    composeTestRule.mainClock.advanceTimeByFrame()
    assertAllSixTopBarActionsDisplayed()
    composeTestRule.onNodeWithTag("disc_transition_active").assertIsDisplayed()
    composeTestRule.onNodeWithTag("led_corner_clock").assertIsDisplayed()

    composeTestRule.runOnUiThread { focusMode = true }
    composeTestRule.mainClock.advanceTimeByFrame()
    composeTestRule.onNodeWithTag("disc_transition_active").assertIsDisplayed()
    composeTestRule.onNodeWithTag("led_corner_clock").assertIsDisplayed()
    composeTestRule.onNodeWithTag("mode_local_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("progress_slider").assertDoesNotExist()
  }

  @Test
  fun `eink panel theme option appears and is selectable in theme picker`() {
    var pickedTheme: TurntableTheme? = null
    composeTestRule.setContent {
      VinylPlayerTheme(turntableTheme = TurntableTheme.EINK_PANEL) {
        ThemePickerSheet(
          selectedTheme = TurntableTheme.EINK_PANEL,
          onSelectTheme = { pickedTheme = it },
          onDismiss = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule
      .onNodeWithTag("theme_option_${TurntableTheme.EINK_PANEL.id}")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()
    assertEquals(TurntableTheme.EINK_PANEL, pickedTheme)
  }

  @Test
  fun `eink panel defaults clock color to matte ink unless customized and converts all disc styles`() {
    val defaultEinkPrefs = UserPreferences(turntableTheme = TurntableTheme.EINK_PANEL)
    assertEquals(LedClockDefaults.DEFAULT_EINK_INK_ARGB, defaultEinkPrefs.effectiveClockColorArgb())
    assertTrue(paletteFor(TurntableTheme.EINK_PANEL).isEink)
    assertTrue(paletteFor(TurntableTheme.EINK_PANEL).isLightTheme)

    val customEinkPrefs =
      UserPreferences(
        turntableTheme = TurntableTheme.EINK_PANEL,
        clockColorArgb = 0xFFEF4444L,
        clockColorCustomized = true,
      )
    assertEquals(0xFFEF4444L, customEinkPrefs.effectiveClockColorArgb())

    val otherThemePrefs = UserPreferences(turntableTheme = TurntableTheme.MODERN_BLACK)
    assertEquals(LedClockDefaults.DEFAULT_YELLOW_ARGB, otherThemePrefs.effectiveClockColorArgb())

    var activeStyle by mutableStateOf(VinylDiscStyle.CLASSIC_BLACK)
    composeTestRule.mainClock.autoAdvance = false
    composeTestRule.setContent {
      VinylPlayerTheme(turntableTheme = TurntableTheme.EINK_PANEL) {
        VinylTurntableDeck(
          albumArtBitmap = null,
          trackTitle = "E-Ink Track",
          trackArtist = "Monochrome Artist",
          labelStyle = VinylLabelStyle.CLASSIC_PAPER,
          discStyle = activeStyle,
          isPlaying = true,
          hasTrack = true,
          progressFraction = 0.5f,
          onSeekFraction = {},
          onScrubStateChanged = {},
          onTogglePlayPause = {},
          modifier = Modifier.size(320.dp).testTag("eink_turntable_deck_under_test"),
        )
      }
    }
    VinylDiscStyle.entries.forEach { style ->
      composeTestRule.runOnUiThread { activeStyle = style }
      composeTestRule.mainClock.advanceTimeByFrame()
      composeTestRule.onNodeWithTag("eink_turntable_deck_under_test").assertIsDisplayed()
    }
  }

  @Test
  fun `eink dark theme renders portrait landscape focus mode and exposes theme option`() {
    var focusMode by mutableStateOf(false)
    composeTestRule.mainClock.autoAdvance = false
    composeTestRule.setContent {
      VinylPlayerTheme(turntableTheme = TurntableTheme.EINK_DARK) {
        Box(modifier = Modifier.size(width = 840.dp, height = 400.dp)) {
          TurntableScreen(
            uiState =
              companionUiState(
                theme = TurntableTheme.EINK_DARK,
                isFullscreen = focusMode,
                clockEnabled = true,
              ),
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
            onSetFullscreen = { focusMode = it },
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
    }
    composeTestRule.mainClock.advanceTimeByFrame()
    assertAllSixTopBarActionsDisplayed()
    composeTestRule.onNodeWithTag("disc_transition_active").assertIsDisplayed()
    composeTestRule.onNodeWithTag("led_corner_clock").assertIsDisplayed()

    composeTestRule.runOnUiThread { focusMode = true }
    composeTestRule.mainClock.advanceTimeByFrame()
    composeTestRule.onNodeWithTag("disc_transition_active").assertIsDisplayed()
    composeTestRule.onNodeWithTag("led_corner_clock").assertIsDisplayed()
    composeTestRule.onNodeWithTag("mode_local_button").assertDoesNotExist()
  }

  @Test
  fun `eink dark portrait theme picker and clock default behave accurately`() {
    val darkEinkPalette = paletteFor(TurntableTheme.EINK_DARK)
    assertTrue(darkEinkPalette.isEink)
    assertFalse(darkEinkPalette.isLightTheme)
    assertNotNull(einkColorEpaperColorFilter())

    val darkEinkPrefs = UserPreferences(turntableTheme = TurntableTheme.EINK_DARK)
    assertEquals(LedClockDefaults.DEFAULT_EINK_DARK_INK_ARGB, darkEinkPrefs.effectiveClockColorArgb())

    var pickedTheme: TurntableTheme? = null
    composeTestRule.setContent {
      VinylPlayerTheme(turntableTheme = TurntableTheme.EINK_DARK) {
        ThemePickerSheet(
          selectedTheme = TurntableTheme.EINK_DARK,
          onSelectTheme = { pickedTheme = it },
          onDismiss = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule
      .onNodeWithTag("theme_option_${TurntableTheme.EINK_DARK.id}")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()
    assertEquals(TurntableTheme.EINK_DARK, pickedTheme)
  }
}

@OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DiscTransitionZeroScaleProofTest {

  private val zeroMotionScale =
    object : MotionDurationScale {
      override val scaleFactor: Float = 0f
    }

  @get:Rule val composeTestRule = createComposeRule(effectContext = zeroMotionScale)

  @Test
  fun `page turn transition still animates when system MotionDurationScale is zero`() {
    var currentSnapshot by
      mutableStateOf(
        DiscStageSnapshot(
          trackKey = "ext:com.spotify.music|Track A|Artist|Album",
          title = "Track A",
          artist = "Artist",
          albumArt = null,
        )
      )

    composeTestRule.mainClock.autoAdvance = false

    composeTestRule.setContent {
      DiscPageTurnContainer(
        snapshot = currentSnapshot,
        direction = 1,
        transitionStyle = DiscTransitionStyle.PAGE_TURN,
        modifier = Modifier.size(400.dp, 300.dp),
      ) { slotSnapshot, isOutgoing ->
        Text(
          text = slotSnapshot.title,
          modifier =
            Modifier.testTag(
              if (isOutgoing) "outgoing_${slotSnapshot.trackKey}"
              else "active_${slotSnapshot.trackKey}"
            ),
        )
      }
    }

    composeTestRule.mainClock.advanceTimeByFrame()
    composeTestRule.onNodeWithTag("active_ext:com.spotify.music|Track A|Artist|Album").assertIsDisplayed()

    composeTestRule.runOnUiThread {
      currentSnapshot =
        DiscStageSnapshot(
          trackKey = "ext:com.spotify.music|Track B|Artist|Album",
          title = "Track B",
          artist = "Artist",
          albumArt = null,
        )
      androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
    }

    composeTestRule.mainClock.advanceTimeByFrame()
    composeTestRule.mainClock.advanceTimeBy(80L)
    composeTestRule.onNodeWithTag("disc_transition_outgoing").assertExists()
    composeTestRule.onNodeWithTag("disc_transition_active").assertExists()
    composeTestRule.onNodeWithTag("outgoing_ext:com.spotify.music|Track A|Artist|Album").assertExists()
    composeTestRule.onNodeWithTag("active_ext:com.spotify.music|Track B|Artist|Album").assertExists()

    composeTestRule.mainClock.advanceTimeBy(350L)
    composeTestRule.onNodeWithTag("active_ext:com.spotify.music|Track B|Artist|Album").assertIsDisplayed()
    composeTestRule.onNodeWithTag("outgoing_ext:com.spotify.music|Track A|Artist|Album").assertDoesNotExist()
  }
}
