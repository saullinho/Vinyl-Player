package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.companion.ExternalMediaState
import com.example.model.AudioFolderOption
import com.example.model.AudioTrackItem
import com.example.model.PlayerMode
import com.example.model.StageVisibilityMode
import com.example.model.TurntableTheme
import com.example.model.UserPreferences
import com.example.model.VinylDiscStyle
import com.example.ui.VinylPlayerUiState
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.TurntableScreen
import com.example.ui.theme.VinylPlayerTheme
import java.io.File
import java.time.Duration
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Gera as imagens de docs/screenshots usadas no README, renderizando as telas reais do app com
 * faixas fictícias. Só roda quando a variável de ambiente SCREENSHOTS_DIR está definida.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = PORTRAIT)
class ReadmeScreenshotsTest {

  @get:Rule val composeTestRule = createComposeRule()

  private val outputDir = System.getenv("SCREENSHOTS_DIR")

  @Before
  fun onlyWhenRequested() {
    assumeTrue("SCREENSHOTS_DIR não definida", !outputDir.isNullOrBlank())
  }

  private val tracks =
    listOf(
        Triple("Noite de Agosto", "Trio Aurora", "Lado A"),
        Triple("Café na Varanda", "Trio Aurora", "Lado A"),
        Triple("Maré Baixa", "Os Navegantes", "Litoral"),
        Triple("Farol", "Os Navegantes", "Litoral"),
        Triple("Trem das Sete", "Lia Campos", "Estação"),
        Triple("Janela Aberta", "Lia Campos", "Estação"),
        Triple("Poeira e Sol", "Banda Cerrado", "Estrada"),
        Triple("Última Faixa", "Banda Cerrado", "Estrada"),
      )
      .mapIndexed { index, (title, artist, album) ->
        AudioTrackItem(
          id = index + 1L,
          uri = Uri.parse("content://demo/$index"),
          title = title,
          artist = artist,
          album = album,
          albumId = index / 2L,
          durationMs = 185_000L + index * 17_000L,
          folderPath = if (index < 5) "/Music" else "/Download",
          folderName = if (index < 5) "Music" else "Download",
          albumArtUri = Uri.EMPTY,
        )
      }

  private fun localState(preferences: UserPreferences = UserPreferences()) =
    VinylPlayerUiState(
      hasAudioPermission = true,
      allTracks = tracks,
      filteredTracks = tracks,
      folders =
        listOf(AudioFolderOption("/Music", "Music", 5), AudioFolderOption("/Download", "Download", 3)),
      currentTrack = tracks[0],
      visualLocalTrackKey = "local:1",
      visualLocalTitle = tracks[0].title,
      visualLocalArtist = tracks[0].artist,
      isPlaying = true,
      positionMs = 72_000L,
      durationMs = tracks[0].durationMs,
      preferences = preferences,
    )

  private fun theme(theme: TurntableTheme, disc: VinylDiscStyle = VinylDiscStyle.CLASSIC_BLACK) =
    localState(UserPreferences(turntableTheme = theme, discStyle = disc))

  @Composable
  private fun Turntable(uiState: VinylPlayerUiState) {
    VinylPlayerTheme(turntableTheme = uiState.preferences.turntableTheme) {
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

  /** Captura a tela inteira, compondo também janelas sobrepostas (painéis e diálogos). */
  private fun capture(name: String) {
    val windows =
      composeTestRule.onAllNodes(isRoot()).fetchSemanticsNodes().map {
        (it.root as ViewRootForTest).view.rootView
      }
    val result =
      composeTestRule.runOnUiThread {
        val bitmap =
          Bitmap.createBitmap(windows[0].width, windows[0].height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        windows.forEach { it.draw(canvas) }
        bitmap
      }
    val file = File(outputDir!!, "$name.png").apply { parentFile?.mkdirs() }
    file.outputStream().use { result.compress(Bitmap.CompressFormat.PNG, 100, it) }
  }

  private fun shoot(name: String, uiState: VinylPlayerUiState, openWithTag: String? = null) {
    composeTestRule.mainClock.autoAdvance = false
    composeTestRule.setContent { Turntable(uiState) }
    composeTestRule.mainClock.advanceTimeBy(2_500)
    if (openWithTag != null) {
      composeTestRule.onNodeWithTag(openWithTag).performClick()
      // O painel abre em outra janela: alterna quadros do Compose com o looper do Android.
      repeat(90) {
        composeTestRule.mainClock.advanceTimeByFrame()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(16))
      }
    }
    capture(name)
  }

  @Test fun modernBlack() = shoot("tema-preto-moderno", theme(TurntableTheme.MODERN_BLACK))

  @Test fun classicWood() = shoot("tema-madeira", theme(TurntableTheme.CLASSIC_WOOD))

  @Test
  fun retro70s() =
    shoot("tema-retro-70", theme(TurntableTheme.RETRO_70S, VinylDiscStyle.GOLD_METALLIC))

  @Test
  fun minimalWhite() =
    shoot("tema-branco", theme(TurntableTheme.MINIMAL_WHITE, VinylDiscStyle.TRANSLUCENT_RED))

  @Test fun einkLight() = shoot("tema-eink-claro", theme(TurntableTheme.EINK_PANEL))

  @Test fun einkDark() = shoot("tema-eink-escuro", theme(TurntableTheme.EINK_DARK))

  @Test
  fun themes() =
    shoot("seletor-temas", theme(TurntableTheme.MODERN_BLACK), openWithTag = "open_themes_button")

  @Test
  fun settings() =
    shoot("configuracoes", theme(TurntableTheme.MODERN_BLACK), openWithTag = "open_settings_button")

  @Test
  fun companion() =
    shoot(
      "modo-acompanhar",
      VinylPlayerUiState(
        preferences =
          UserPreferences(
            playerMode = PlayerMode.EXTERNAL_COMPANION,
            discStyle = VinylDiscStyle.TRANSLUCENT_BLUE,
          ),
        externalMedia =
          ExternalMediaState(
            hasNotificationAccess = true,
            packageName = "demo.player",
            appName = "Outro player",
            trackKey = "ext:demo",
            title = "Maré Baixa",
            artist = "Os Navegantes",
            album = "Litoral",
            isPlaying = true,
            durationMs = 219_000L,
          ),
        externalPositionMs = 95_000L,
      ),
    )

  @Test
  @Config(qualifiers = LANDSCAPE)
  fun landscape() = shoot("paisagem", theme(TurntableTheme.MODERN_BLACK))

  @Test
  @Config(qualifiers = LANDSCAPE)
  fun clockOnly() =
    shoot(
      "relogio-led",
      localState(
        UserPreferences(
          isFullscreen = true,
          clockEnabled = true,
          clockBlinkColon = false,
          stageVisibilityMode = StageVisibilityMode.CLOCK_ONLY,
          clockLandscapeX = 0.5f,
          clockLandscapeY = 0.5f,
          clockLandscapeScale = 3.5f,
        )
      ),
    )

  @Test
  fun library() {
    composeTestRule.mainClock.autoAdvance = false
    composeTestRule.setContent {
      VinylPlayerTheme(turntableTheme = TurntableTheme.MODERN_BLACK) {
        LibraryScreen(
          uiState = localState(),
          permissionDeniedBefore = false,
          onBack = {},
          onRequestPermission = {},
          onOpenSettings = {},
          onRefresh = {},
          onSearchQueryChange = {},
          onSelectFolder = {},
          onTrackClick = {},
          onTogglePlayPause = {},
          loadTrackArtwork = { null },
        )
      }
    }
    composeTestRule.mainClock.advanceTimeBy(1_000)
    capture("biblioteca")
  }
}

private const val PORTRAIT = "w412dp-h892dp-port-xhdpi"
private const val LANDSCAPE = "w892dp-h412dp-land-xhdpi"
