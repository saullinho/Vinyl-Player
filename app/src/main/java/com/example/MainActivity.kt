package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.model.TurntableTheme
import com.example.ui.VinylPlayerViewModel
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.TurntableScreen
import com.example.ui.theme.VinylPlayerTheme
import com.example.ui.theme.paletteFor
import kotlinx.serialization.Serializable

@Serializable object TurntableRoute

@Serializable object LibraryRoute

class MainActivity : ComponentActivity() {

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )

    setContent {
      val viewModel: VinylPlayerViewModel = viewModel()
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      val navController = rememberNavController()
      var permissionDeniedBefore by remember { mutableStateOf(false) }

      val permissionLauncher =
        rememberLauncherForActivityResult(
          contract = ActivityResultContracts.RequestMultiplePermissions()
        ) { results ->
          val audioGranted =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              results[Manifest.permission.READ_MEDIA_AUDIO] == true
            } else {
              results[Manifest.permission.READ_EXTERNAL_STORAGE] == true
            }
          if (!audioGranted) {
            permissionDeniedBefore = true
          }
          viewModel.onPermissionStateChanged()
        }

      val labelPhotoPickerLauncher =
        rememberLauncherForActivityResult(
          contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
          if (uri != null) {
            viewModel.setCustomLabelFromUri(uri)
          }
        }

      fun requestAudioAndNotificationPermissions() {
        val perms = buildList {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.READ_MEDIA_AUDIO)
            if (
              ContextCompat.checkSelfPermission(
                this@MainActivity,
                Manifest.permission.POST_NOTIFICATIONS,
              ) != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
              add(Manifest.permission.POST_NOTIFICATIONS)
            }
          } else {
            add(Manifest.permission.READ_EXTERNAL_STORAGE)
          }
        }
        permissionLauncher.launch(perms.toTypedArray())
      }

      // Request audio permission cleanly after initial frame renders
      LaunchedEffect(Unit) {
        if (!uiState.hasAudioPermission) {
          kotlinx.coroutines.delay(350L)
          requestAudioAndNotificationPermissions()
        }
      }

      // Re-check permissions and notification access when returning from Android Settings
      LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onPermissionStateChanged()
        viewModel.onNotificationAccessChanged()
      }

      // Sync status & navigation bar icon contrast when switching between light & dark themes
      val isLightTheme = paletteFor(uiState.preferences.turntableTheme).isLightTheme
      LaunchedEffect(isLightTheme) {
        val barStyle =
          if (isLightTheme) {
            SystemBarStyle.light(
              android.graphics.Color.TRANSPARENT,
              android.graphics.Color.TRANSPARENT,
            )
          } else {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
          }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
      }

      VinylPlayerTheme(turntableTheme = uiState.preferences.turntableTheme) {
        NavHost(navController = navController, startDestination = TurntableRoute) {
          composable<TurntableRoute> {
            TurntableScreen(
              uiState = uiState,
              onOpenLibrary = { navController.navigate(LibraryRoute) },
              onRequestAudioPermission = { requestAudioAndNotificationPermissions() },
              onOpenNotificationAccessSettings = {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
              },
              onSelectPlayerMode = viewModel::selectPlayerMode,
              onTogglePlayPause = viewModel::togglePlayPause,
              onNext = viewModel::seekToNext,
              onPrevious = viewModel::seekToPrevious,
              onSeekFraction = viewModel::seekToFraction,
              onPreviewScrubFraction = viewModel::previewScrubFraction,
              onScrubStateChanged = viewModel::setScrubbing,
              onVolumeChange = viewModel::setVolume,
              onToggleShuffle = viewModel::toggleShuffle,
              onCycleRepeat = viewModel::cycleRepeatMode,
              onToggleCrackle = viewModel::toggleCrackle,
              onCrackleIntensityChange = viewModel::setCrackleIntensity,
              onSelectTheme = viewModel::selectTheme,
              onSelectDiscStyle = viewModel::selectDiscStyle,
              onSelectLabelStyle = viewModel::selectLabelStyle,
              onPickCustomLabelImage = {
                labelPhotoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
              onClearCustomLabel = viewModel::clearCustomLabel,
              onSelectDiscTransitionStyle = viewModel::selectDiscTransitionStyle,
              onCycleStageVisibility = viewModel::cycleStageVisibilityMode,
              onToggleFavorite = viewModel::toggleFavoriteCurrentTrack,
              onSetFullscreen = viewModel::setFullscreen,
              onToggleClock = viewModel::toggleClockEnabled,
              onSetClockShowSeconds = viewModel::setClockShowSeconds,
              onSetClockShowDate = viewModel::setClockShowDate,
              onSetClockBlinkColon = viewModel::setClockBlinkColon,
              onSetClockUse24Hour = viewModel::setClockUse24Hour,
              onSetClockPlacement = viewModel::setClockPlacement,
              onSetClockScale = viewModel::setClockScale,
              onCenterClock = viewModel::centerClock,
              onResetClockPlacement = viewModel::resetClockPlacement,
              onSetClockColorArgb = viewModel::setClockColorArgb,
            )
          }

          composable<LibraryRoute> {
            LibraryScreen(
              uiState = uiState,
              permissionDeniedBefore = permissionDeniedBefore,
              onBack = { navController.popBackStack() },
              onRequestPermission = { requestAudioAndNotificationPermissions() },
              onOpenSettings = {
                val intent =
                  Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", packageName, null),
                  )
                startActivity(intent)
              },
              onRefresh = viewModel::refreshLibrary,
              onSearchQueryChange = viewModel::updateSearchQuery,
              onSelectFolder = viewModel::selectFolder,
              onTrackClick = { track ->
                viewModel.playTrack(track)
                navController.popBackStack()
              },
              onTogglePlayPause = viewModel::togglePlayPause,
              loadTrackArtwork = viewModel::loadTrackArtwork,
            )
          }
        }
      }
    }
  }
}
