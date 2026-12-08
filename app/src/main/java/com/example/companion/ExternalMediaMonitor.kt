package com.example.companion

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.core.app.NotificationManagerCompat
import com.example.data.HdArtworkRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

data class ExternalMediaState(
  val hasNotificationAccess: Boolean = false,
  val packageName: String? = null,
  val appName: String? = null,
  val trackKey: String? = null,
  val title: String? = null,
  val artist: String? = null,
  val album: String? = null,
  val albumArt: Bitmap? = null,
  val isPlaying: Boolean = false,
  val durationMs: Long = 0L,
  val basePositionMs: Long = 0L,
  val playbackSpeed: Float = 1f,
  val lastPositionUpdateTimeMs: Long = 0L,
) {
  val hasActiveSession: Boolean
    get() = packageName != null && (!title.isNullOrBlank() || durationMs > 0L || isPlaying)

  fun computeCurrentPositionMs(elapsedRealtimeMs: Long = SystemClock.elapsedRealtime()): Long {
    if (durationMs <= 0L) return basePositionMs.coerceAtLeast(0L)
    if (!isPlaying || lastPositionUpdateTimeMs <= 0L) {
      return basePositionMs.coerceIn(0L, durationMs)
    }
    val delta = ((elapsedRealtimeMs - lastPositionUpdateTimeMs) * playbackSpeed.coerceAtLeast(0f)).toLong()
    return (basePositionMs + delta).coerceIn(0L, durationMs)
  }
}

class ExternalMediaMonitor private constructor(private val context: Context) {

  companion object {
    @Volatile private var instance: ExternalMediaMonitor? = null

    fun getInstance(context: Context): ExternalMediaMonitor {
      return instance
        ?: synchronized(this) {
          instance ?: ExternalMediaMonitor(context.applicationContext).also { instance = it }
        }
    }

    fun hasNotificationAccess(context: Context): Boolean {
      return NotificationManagerCompat.getEnabledListenerPackages(context)
        .contains(context.packageName)
    }
  }

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val mainHandler = Handler(Looper.getMainLooper())
  private val listenerComponent = ComponentName(context, VinylNotificationListenerService::class.java)
  private val mediaSessionManager =
    context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
  private val hdArtworkRepository = HdArtworkRepository(context)

  private val _state =
    MutableStateFlow(ExternalMediaState(hasNotificationAccess = hasNotificationAccess(context)))
  val state: StateFlow<ExternalMediaState> = _state.asStateFlow()

  private var isRegistered = false
  private var activeController: MediaController? = null
  private var artLoadJob: Job? = null
  private var lastTrackKey: String? = null

  private val sessionsChangedListener =
    MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
      handleActiveSessions(controllers.orEmpty())
    }

  private val controllerCallback =
    object : MediaController.Callback() {
      override fun onPlaybackStateChanged(state: PlaybackState?) {
        applyPlaybackState(state)
      }

      override fun onMetadataChanged(metadata: MediaMetadata?) {
        applyMetadata(metadata)
      }

      override fun onSessionDestroyed() {
        refreshActiveSession()
      }
    }

  fun onListenerConnected() {
    startMonitoring()
    refreshActiveSession()
  }

  fun startMonitoring() {
    val hasAccess = hasNotificationAccess(context)
    _state.update { it.copy(hasNotificationAccess = hasAccess) }
    if (!hasAccess) {
      clearActiveController()
      return
    }
    if (!isRegistered) {
      runCatching {
        mediaSessionManager?.addOnActiveSessionsChangedListener(
          sessionsChangedListener,
          listenerComponent,
          mainHandler,
        )
        isRegistered = true
      }
    }
    refreshActiveSession()
  }

  fun stopMonitoring() {
    if (isRegistered) {
      runCatching { mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener) }
      isRegistered = false
    }
    clearActiveController()
  }

  fun refreshActiveSession() {
    val hasAccess = hasNotificationAccess(context)
    _state.update { it.copy(hasNotificationAccess = hasAccess) }
    if (!hasAccess) {
      clearActiveController()
      return
    }
    val controllers =
      try {
        mediaSessionManager?.getActiveSessions(listenerComponent).orEmpty()
      } catch (_: SecurityException) {
        emptyList()
      }
    handleActiveSessions(controllers)
  }

  fun togglePlayPause() {
    val controller = activeController ?: return
    val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
    if (isPlaying) {
      controller.transportControls.pause()
    } else {
      controller.transportControls.play()
    }
  }

  fun skipToNext() {
    activeController?.transportControls?.skipToNext()
  }

  fun skipToPrevious() {
    val controller = activeController ?: return
    val pos = _state.value.computeCurrentPositionMs()
    if (pos > 3500L) {
      controller.transportControls.seekTo(0L)
    } else {
      controller.transportControls.skipToPrevious()
    }
  }

  fun seekTo(positionMs: Long) {
    activeController?.transportControls?.seekTo(positionMs.coerceAtLeast(0L))
  }

  private fun handleActiveSessions(controllers: List<MediaController>) {
    val externalControllers = controllers.filter { it.packageName != context.packageName }
    val chosen =
      externalControllers.firstOrNull {
        val state = it.playbackState?.state
        state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
      }
        ?: externalControllers.firstOrNull { it.metadata != null }
        ?: externalControllers.firstOrNull()

    if (chosen == null) {
      clearActiveController()
      return
    }

    if (activeController?.sessionToken != chosen.sessionToken) {
      activeController?.unregisterCallback(controllerCallback)
      activeController = chosen
      chosen.registerCallback(controllerCallback, mainHandler)
    }

    val appLabel = resolveAppLabel(chosen.packageName)
    _state.update { it.copy(packageName = chosen.packageName, appName = appLabel) }
    applyMetadata(chosen.metadata)
    applyPlaybackState(chosen.playbackState)
  }

  private fun clearActiveController() {
    activeController?.unregisterCallback(controllerCallback)
    activeController = null
    artLoadJob?.cancel()
    lastTrackKey = null
    _state.update {
      ExternalMediaState(hasNotificationAccess = hasNotificationAccess(context))
    }
  }

  private fun applyPlaybackState(playbackState: PlaybackState?) {
    if (playbackState == null) {
      _state.update {
        it.copy(
          isPlaying = false,
          basePositionMs = 0L,
          playbackSpeed = 1f,
          lastPositionUpdateTimeMs = 0L,
        )
      }
      return
    }
    val playing = playbackState.state == PlaybackState.STATE_PLAYING
    val pos = playbackState.position.coerceAtLeast(0L)
    val speed = if (playbackState.playbackSpeed > 0f) playbackState.playbackSpeed else 1f
    val updateTime =
      if (playbackState.lastPositionUpdateTime > 0L) playbackState.lastPositionUpdateTime
      else SystemClock.elapsedRealtime()

    _state.update {
      it.copy(
        isPlaying = playing,
        basePositionMs = pos,
        playbackSpeed = speed,
        lastPositionUpdateTimeMs = updateTime,
      )
    }
  }

  private fun applyMetadata(metadata: MediaMetadata?) {
    if (metadata == null) {
      artLoadJob?.cancel()
      lastTrackKey = null
      _state.update {
        it.copy(
          trackKey = null,
          title = null,
          artist = null,
          album = null,
          durationMs = 0L,
          albumArt = null,
        )
      }
      return
    }

    val title =
      metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
        ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
    val artist =
      metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
        ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
        ?: metadata.getString(MediaMetadata.METADATA_KEY_AUTHOR)
    val album = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM)
    val duration = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0L)

    // Prioritize original URI artwork over low-res inline bitmaps
    val artUriString =
      metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
        ?: metadata.getString(MediaMetadata.METADATA_KEY_ART_URI)
        ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI)

    val inlineBitmap =
      metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
        ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
        ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

    val pkg = _state.value.packageName.orEmpty()
    val trackKey = "ext:$pkg|${title.orEmpty()}|${artist.orEmpty()}|${album.orEmpty()}"
    val isTrackChanged = trackKey != lastTrackKey || _state.value.trackKey != trackKey

    if (!isTrackChanged) {
      // Metadata refinement on the same track (e.g., player finally sends art URI after title)
      _state.update {
        it.copy(
          title = title,
          artist = artist,
          album = album,
          durationMs = duration,
        )
      }
      val currentBitmap = _state.value.albumArt
      if (currentBitmap == null || hdArtworkRepository.isLowResolution(currentBitmap)) {
        launchBackgroundHdResolution(trackKey, artUriString, inlineBitmap, artist, album, title)
      }
      return
    }

    // Track changed: preload cached HD or fast original URI before committing new trackKey
    // so DiscPageTurnContainer never flips into a blank cover.
    lastTrackKey = trackKey
    artLoadJob?.cancel()
    artLoadJob =
      scope.launch {
        val cachedHd = hdArtworkRepository.getCachedTrackBitmap(artist, album, title)
        val cachedUri = hdArtworkRepository.getCachedUriBitmap(artUriString)

        val preloadedUriBitmap =
          if (cachedHd == null && cachedUri == null && !artUriString.isNullOrBlank()) {
            withTimeoutOrNull(450L) {
              hdArtworkRepository.loadOriginalUriBitmap(artUriString)
            }
          } else {
            null
          }

        val initialBitmap =
          pickBestBitmap(cachedHd, pickBestBitmap(cachedUri ?: preloadedUriBitmap, inlineBitmap))

        if (lastTrackKey != trackKey) return@launch

        _state.update {
          it.copy(
            trackKey = trackKey,
            title = title,
            artist = artist,
            album = album,
            durationMs = duration,
            albumArt = initialBitmap,
          )
        }

        // If we haven't checked the full URI yet or current image < 600px, fetch HD in background
        // preserving the exact same trackKey so Coil crossfades without re-triggering page turn.
        var latestBest = initialBitmap
        if (cachedHd == null && preloadedUriBitmap == null && !artUriString.isNullOrBlank()) {
          val fullUri = hdArtworkRepository.loadOriginalUriBitmap(artUriString)
          if (lastTrackKey == trackKey && isStrictlyBetter(fullUri, latestBest)) {
            latestBest = fullUri
            _state.update { it.copy(albumArt = fullUri) }
          }
        }

        if (lastTrackKey == trackKey && hdArtworkRepository.isLowResolution(latestBest)) {
          val onlineHd = hdArtworkRepository.fetchHighDefArtworkOnline(artist, album, title)
          if (lastTrackKey == trackKey && isStrictlyBetter(onlineHd, latestBest)) {
            _state.update { it.copy(albumArt = onlineHd) }
          }
        }
      }
  }

  private fun launchBackgroundHdResolution(
    trackKey: String,
    artUriString: String?,
    inlineBitmap: Bitmap?,
    artist: String?,
    album: String?,
    title: String?,
  ) {
    artLoadJob?.cancel()
    artLoadJob =
      scope.launch {
        var latestBest = _state.value.albumArt ?: inlineBitmap
        if (!artUriString.isNullOrBlank()) {
          val fullUri = hdArtworkRepository.loadOriginalUriBitmap(artUriString)
          if (lastTrackKey == trackKey && isStrictlyBetter(fullUri, latestBest)) {
            latestBest = fullUri
            _state.update { it.copy(albumArt = fullUri) }
          }
        }
        if (lastTrackKey == trackKey && hdArtworkRepository.isLowResolution(latestBest)) {
          val onlineHd = hdArtworkRepository.fetchHighDefArtworkOnline(artist, album, title)
          if (lastTrackKey == trackKey && isStrictlyBetter(onlineHd, latestBest)) {
            _state.update { it.copy(albumArt = onlineHd) }
          }
        }
      }
  }

  private fun pickBestBitmap(primary: Bitmap?, fallback: Bitmap?): Bitmap? {
    if (primary == null) return fallback
    if (fallback == null) return primary
    val pMax = maxOf(primary.width, primary.height)
    val fMax = maxOf(fallback.width, fallback.height)
    return if (pMax >= fMax) primary else fallback
  }

  private fun isStrictlyBetter(candidate: Bitmap?, current: Bitmap?): Boolean {
    if (candidate == null) return false
    if (current == null) return true
    return maxOf(candidate.width, candidate.height) > maxOf(current.width, current.height)
  }

  private fun resolveAppLabel(packageName: String): String {
    return runCatching {
      val appInfo = context.packageManager.getApplicationInfo(packageName, 0)
      context.packageManager.getApplicationLabel(appInfo).toString()
    }.getOrDefault(packageName)
  }
}
