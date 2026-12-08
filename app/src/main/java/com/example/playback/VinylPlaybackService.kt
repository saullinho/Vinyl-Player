package com.example.playback

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.MainActivity
import com.example.data.PreferencesRepository
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class VinylPlaybackService : MediaSessionService() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private lateinit var player: ExoPlayer
  private lateinit var preferencesRepository: PreferencesRepository
  private val crackleEngine = VinylCrackleEngine()
  private var mediaSession: MediaSession? = null

  private var crackleEnabled = true
  private var crackleIntensity = 0.45f
  private var currentVolume = 0.85f

  @OptIn(UnstableApi::class)
  override fun onCreate() {
    super.onCreate()
    preferencesRepository = PreferencesRepository(applicationContext)

    val audioAttributes =
      AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
        .build()

    player =
      ExoPlayer.Builder(this)
        .setAudioAttributes(audioAttributes, true)
        .setHandleAudioBecomingNoisy(true)
        .setWakeMode(C.WAKE_MODE_LOCAL)
        .build()

    player.addListener(
      object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
          crackleEngine.updateSettings(
            enabled = crackleEnabled,
            intensity = crackleIntensity,
            volume = currentVolume,
            isPlaying = isPlaying,
          )
        }

        override fun onVolumeChanged(volume: Float) {
          currentVolume = volume
          crackleEngine.updateSettings(
            enabled = crackleEnabled,
            intensity = crackleIntensity,
            volume = currentVolume,
            isPlaying = player.isPlaying,
          )
        }
      }
    )

    val sessionActivityIntent =
      PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val setCrackleCommand = SessionCommand(PlaybackConstants.CUSTOM_COMMAND_SET_CRACKLE, Bundle.EMPTY)

    mediaSession =
      MediaSession.Builder(this, player)
        .setSessionActivity(sessionActivityIntent)
        .setCallback(
          object : MediaSession.Callback {
            override fun onConnect(
              session: MediaSession,
              controller: MediaSession.ControllerInfo,
            ): MediaSession.ConnectionResult {
              val sessionCommands =
                MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                  .buildUpon()
                  .add(setCrackleCommand)
                  .build()
              return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(sessionCommands)
                .build()
            }

            override fun onCustomCommand(
              session: MediaSession,
              controller: MediaSession.ControllerInfo,
              customCommand: SessionCommand,
              args: Bundle,
            ): ListenableFuture<SessionResult> {
              if (customCommand.customAction == PlaybackConstants.CUSTOM_COMMAND_SET_CRACKLE) {
                crackleEnabled =
                  args.getBoolean(PlaybackConstants.EXTRA_CRACKLE_ENABLED, crackleEnabled)
                crackleIntensity =
                  args.getFloat(PlaybackConstants.EXTRA_CRACKLE_INTENSITY, crackleIntensity)
                if (args.containsKey(PlaybackConstants.EXTRA_VOLUME)) {
                  currentVolume = args.getFloat(PlaybackConstants.EXTRA_VOLUME, currentVolume)
                  player.volume = currentVolume
                }
                crackleEngine.updateSettings(
                  enabled = crackleEnabled,
                  intensity = crackleIntensity,
                  volume = currentVolume,
                  isPlaying = player.isPlaying,
                )
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
              }
              return super.onCustomCommand(session, controller, customCommand, args)
            }
          }
        )
        .build()

    serviceScope.launch {
      preferencesRepository.preferencesFlow.collectLatest { prefs ->
        crackleEnabled = prefs.crackleEnabled
        crackleIntensity = prefs.crackleIntensity
        currentVolume = prefs.volume
        if (player.volume != prefs.volume) {
          player.volume = prefs.volume
        }
        crackleEngine.updateSettings(
          enabled = crackleEnabled,
          intensity = crackleIntensity,
          volume = currentVolume,
          isPlaying = player.isPlaying,
        )
      }
    }
  }

  override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
    mediaSession

  override fun onTaskRemoved(rootIntent: Intent?) {
    val currentPlayer = mediaSession?.player
    if (currentPlayer == null || !currentPlayer.playWhenReady || currentPlayer.mediaItemCount == 0) {
      stopSelf()
    }
  }

  override fun onDestroy() {
    serviceScope.cancel()
    crackleEngine.release()
    mediaSession?.run {
      player.release()
      release()
      mediaSession = null
    }
    super.onDestroy()
  }
}
