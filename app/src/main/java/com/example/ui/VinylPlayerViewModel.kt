package com.example.ui

import android.Manifest
import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.AudioManager
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.example.companion.ExternalMediaMonitor
import com.example.companion.ExternalMediaState
import com.example.data.AudioLibraryRepository
import com.example.data.PreferencesRepository
import com.example.model.AudioFolderOption
import com.example.model.AudioTrackItem
import com.example.model.DiscTransitionStyle
import com.example.model.PlayerMode
import com.example.model.RepeatModeOption
import com.example.model.StageVisibilityMode
import com.example.model.TurntableTheme
import com.example.model.UserPreferences
import com.example.model.VinylDiscStyle
import com.example.model.VinylLabelStyle
import com.example.playback.CompanionCrackleService
import com.example.playback.PlaybackConstants
import com.example.playback.VinylPlaybackService
import com.google.common.util.concurrent.ListenableFuture
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class VinylPlayerUiState(
  val hasAudioPermission: Boolean = false,
  val isLoadingLibrary: Boolean = false,
  val allTracks: List<AudioTrackItem> = emptyList(),
  val folders: List<AudioFolderOption> = emptyList(),
  val searchQuery: String = "",
  val selectedFolderPath: String? = null,
  val filteredTracks: List<AudioTrackItem> = emptyList(),
  val currentTrack: AudioTrackItem? = null,
  val currentAlbumArt: Bitmap? = null,
  val visualLocalTrackKey: String = "local:empty",
  val visualLocalAlbumArt: Bitmap? = null,
  val visualLocalTitle: String? = null,
  val visualLocalArtist: String? = null,
  val transitionDirection: Int = 1,
  val isPlaying: Boolean = false,
  val isScrubbing: Boolean = false,
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
  val externalMedia: ExternalMediaState = ExternalMediaState(),
  val externalPositionMs: Long = 0L,
  val customLabelBitmap: Bitmap? = null,
  val preferences: UserPreferences = UserPreferences(),
) {
  val isCompanionMode: Boolean
    get() = preferences.playerMode == PlayerMode.EXTERNAL_COMPANION

  val activeHasTrack: Boolean
    get() = if (isCompanionMode) externalMedia.hasActiveSession else currentTrack != null

  val activeIsPlaying: Boolean
    get() = if (isCompanionMode) externalMedia.isPlaying else isPlaying

  val activeTitle: String?
    get() = if (isCompanionMode) externalMedia.title else currentTrack?.title

  val activeArtist: String?
    get() = if (isCompanionMode) externalMedia.artist else currentTrack?.artist

  val activeAlbum: String?
    get() = if (isCompanionMode) externalMedia.album else currentTrack?.album

  val activeAlbumArt: Bitmap?
    get() = if (isCompanionMode) externalMedia.albumArt else currentAlbumArt

  val stageTrackKey: String
    get() =
      if (isCompanionMode) externalMedia.trackKey ?: "ext:empty"
      else visualLocalTrackKey

  val stageTitle: String?
    get() = if (isCompanionMode) externalMedia.title else visualLocalTitle

  val stageArtist: String?
    get() = if (isCompanionMode) externalMedia.artist else visualLocalArtist

  val stageAlbumArt: Bitmap?
    get() = if (isCompanionMode) externalMedia.albumArt else visualLocalAlbumArt

  val activePositionMs: Long
    get() = if (isCompanionMode) externalPositionMs else positionMs

  val activeDurationMs: Long
    get() = if (isCompanionMode) externalMedia.durationMs else durationMs

  val activeFavoriteKey: String?
    get() =
      if (isCompanionMode) {
        if (externalMedia.hasActiveSession) {
          "ext:${externalMedia.title.orEmpty()}|${externalMedia.artist.orEmpty()}"
        } else {
          null
        }
      } else {
        currentTrack?.let { "local:${it.id}" }
      }

  val isCurrentFavorite: Boolean
    get() = activeFavoriteKey?.let { preferences.favoriteTrackKeys.contains(it) } == true

  val progressFraction: Float
    get() =
      if (activeDurationMs > 0L) {
        (activePositionMs.toFloat() / activeDurationMs.toFloat()).coerceIn(0f, 1f)
      } else {
        0f
      }
}

class VinylPlayerViewModel(application: Application) : AndroidViewModel(application) {

  private val audioRepository = AudioLibraryRepository(application)
  private val preferencesRepository = PreferencesRepository(application)
  private val externalMonitor = ExternalMediaMonitor.getInstance(application)
  private val audioManager =
    application.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

  private val _uiState =
    MutableStateFlow(VinylPlayerUiState(hasAudioPermission = checkAudioPermission()))
  val uiState: StateFlow<VinylPlayerUiState> = _uiState.asStateFlow()

  private var controllerFuture: ListenableFuture<MediaController>? = null
  private var mediaController: MediaController? = null
  private var positionPollJob: Job? = null
  private var externalPositionPollJob: Job? = null
  private var artworkJob: Job? = null
  private var prefetchJob: Job? = null
  private var pendingTransitionDirection: Int = 1
  private var pendingExternalDirection: Int = 1
  private var lastObservedExternalTrackKey: String? = null

  private val playerListener =
    object : Player.Listener {
      override fun onIsPlayingChanged(isPlaying: Boolean) {
        _uiState.update { it.copy(isPlaying = isPlaying) }
        if (isPlaying) startPositionPolling() else stopPositionPolling()
        syncPositionFromController()
      }

      override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        val trackId = mediaItem?.mediaId?.toLongOrNull()
        val matched = _uiState.value.allTracks.find { it.id == trackId }
        val dir = pendingTransitionDirection
        pendingTransitionDirection = 1
        updateCurrentTrack(matched, dir)
        syncPositionFromController()
      }

      override fun onPlaybackStateChanged(playbackState: Int) {
        syncPositionFromController()
      }

      override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int,
      ) {
        syncPositionFromController()
      }

      override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
        if (_uiState.value.preferences.shuffleEnabled != shuffleModeEnabled) {
          viewModelScope.launch { preferencesRepository.setShuffleEnabled(shuffleModeEnabled) }
        }
      }

      override fun onRepeatModeChanged(repeatMode: Int) {
        val mapped =
          when (repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
            Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
            else -> RepeatModeOption.OFF
          }
        if (_uiState.value.preferences.repeatMode != mapped) {
          viewModelScope.launch { preferencesRepository.setRepeatMode(mapped) }
        }
      }
    }

  init {
    observePreferences()
    observeExternalMedia()
    connectMediaController()
    if (_uiState.value.hasAudioPermission) {
      refreshLibrary()
    }
  }

  private fun checkAudioPermission(): Boolean {
    val context = getApplication<Application>()
    val permission =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
      } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
      }
    return ContextCompat.checkSelfPermission(context, permission) ==
      PackageManager.PERMISSION_GRANTED
  }

  fun onPermissionStateChanged() {
    val granted = checkAudioPermission()
    val wasGranted = _uiState.value.hasAudioPermission
    _uiState.update { it.copy(hasAudioPermission = granted) }
    if (granted && (!wasGranted || _uiState.value.allTracks.isEmpty())) {
      refreshLibrary()
    }
  }

  fun onNotificationAccessChanged() {
    externalMonitor.refreshActiveSession()
    val state = _uiState.value
    if (state.isCompanionMode && ExternalMediaMonitor.hasNotificationAccess(getApplication())) {
      externalMonitor.startMonitoring()
      CompanionCrackleService.start(getApplication())
    }
  }

  fun selectPlayerMode(mode: PlayerMode) {
    if (_uiState.value.preferences.playerMode == mode) return
    val app = getApplication<Application>()

    when (mode) {
      PlayerMode.EXTERNAL_COMPANION -> {
        if (mediaController?.isPlaying == true) {
          mediaController?.pause()
        }
        if (ExternalMediaMonitor.hasNotificationAccess(app)) {
          externalMonitor.startMonitoring()
          CompanionCrackleService.start(app)
        } else {
          externalMonitor.refreshActiveSession()
        }
      }
      PlayerMode.LOCAL_PLAYER -> {
        CompanionCrackleService.stop(app)
        externalMonitor.stopMonitoring()
      }
    }

    viewModelScope.launch { preferencesRepository.setPlayerMode(mode) }
  }

  fun refreshLibrary() {
    if (!checkAudioPermission()) {
      _uiState.update { it.copy(hasAudioPermission = false) }
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(hasAudioPermission = true, isLoadingLibrary = true) }
      val tracks = audioRepository.loadDeviceTracks()
      val folders = audioRepository.extractFolders(tracks)
      _uiState.update { state ->
        val validFolder =
          state.selectedFolderPath?.takeIf { path -> folders.any { it.path == path } }
        val currentMatched =
          state.currentTrack?.let { cur -> tracks.find { it.id == cur.id } }
            ?: mediaController?.currentMediaItem?.mediaId?.toLongOrNull()?.let { id ->
              tracks.find { it.id == id }
            }
        val nextState =
          state.copy(
            isLoadingLibrary = false,
            allTracks = tracks,
            folders = folders,
            selectedFolderPath = validFolder,
            currentTrack = currentMatched ?: state.currentTrack,
          )
        nextState.copy(filteredTracks = applyFilters(nextState))
      }
      _uiState.value.currentTrack?.let { updateCurrentTrack(it, 1) }
    }
  }

  fun updateSearchQuery(query: String) {
    _uiState.update { state ->
      val next = state.copy(searchQuery = query)
      next.copy(filteredTracks = applyFilters(next))
    }
  }

  fun selectFolder(folderPath: String?) {
    _uiState.update { state ->
      val next = state.copy(selectedFolderPath = folderPath)
      next.copy(filteredTracks = applyFilters(next))
    }
  }

  fun playTrack(track: AudioTrackItem, queue: List<AudioTrackItem> = _uiState.value.filteredTracks) {
    // Playing a local library track switches cleanly back to local player mode
    if (_uiState.value.isCompanionMode) {
      selectPlayerMode(PlayerMode.LOCAL_PLAYER)
    }

    val activeQueue = if (queue.any { it.id == track.id }) queue else _uiState.value.allTracks
    val startIndex = activeQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)

    pendingTransitionDirection = 1
    updateCurrentTrack(track, 1)
    _uiState.update { it.copy(positionMs = 0L, durationMs = track.durationMs) }

    viewModelScope.launch {
      val selectedArtBytes = encodeArtworkBytes(audioRepository.loadAlbumArtBitmap(track))
      val mediaItems =
        activeQueue.mapIndexed { index, item ->
          val metadataBuilder =
            MediaMetadata.Builder()
              .setTitle(item.title)
              .setArtist(item.artist)
              .setAlbumTitle(item.album)
              .setArtworkUri(item.albumArtUri)
          if (index == startIndex && selectedArtBytes != null) {
            metadataBuilder.setArtworkData(selectedArtBytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
          }
          MediaItem.Builder()
            .setMediaId(item.id.toString())
            .setUri(item.uri)
            .setMediaMetadata(metadataBuilder.build())
            .build()
        }

      val controller = mediaController ?: return@launch
      controller.setMediaItems(mediaItems, startIndex, 0L)
      controller.prepare()
      controller.play()
    }
  }

  fun togglePlayPause() {
    if (_uiState.value.isCompanionMode) {
      externalMonitor.togglePlayPause()
      return
    }
    val controller = mediaController ?: return
    if (controller.mediaItemCount == 0) {
      val firstTrack =
        _uiState.value.filteredTracks.firstOrNull() ?: _uiState.value.allTracks.firstOrNull()
      if (firstTrack != null) {
        playTrack(firstTrack)
      }
      return
    }
    if (controller.isPlaying) {
      controller.pause()
    } else {
      controller.play()
    }
  }

  fun seekToNext() {
    _uiState.update { it.copy(transitionDirection = 1) }
    if (_uiState.value.isCompanionMode) {
      pendingExternalDirection = 1
      externalMonitor.skipToNext()
      return
    }
    pendingTransitionDirection = 1
    val controller = mediaController ?: return
    if (controller.hasNextMediaItem()) {
      controller.seekToNextMediaItem()
      if (!controller.isPlaying) controller.play()
    } else if (controller.mediaItemCount > 0) {
      controller.seekTo(0, 0L)
      if (!controller.isPlaying) controller.play()
    }
  }

  fun seekToPrevious() {
    if (_uiState.value.isCompanionMode) {
      pendingExternalDirection = -1
      _uiState.update { it.copy(transitionDirection = -1) }
      externalMonitor.skipToPrevious()
      return
    }
    val controller = mediaController ?: return
    if (controller.currentPosition > 3000L) {
      controller.seekTo(0L)
    } else if (controller.hasPreviousMediaItem()) {
      pendingTransitionDirection = -1
      _uiState.update { it.copy(transitionDirection = -1) }
      controller.seekToPreviousMediaItem()
    } else {
      controller.seekTo(0L)
    }
  }

  fun setScrubbing(scrubbing: Boolean) {
    _uiState.update { it.copy(isScrubbing = scrubbing) }
  }

  fun seekToFraction(fraction: Float) {
    val clamped = fraction.coerceIn(0f, 1f)
    if (_uiState.value.isCompanionMode) {
      val duration = _uiState.value.externalMedia.durationMs
      if (duration > 0L) {
        val target = (duration * clamped).toLong()
        externalMonitor.seekTo(target)
        _uiState.update { it.copy(externalPositionMs = target) }
      }
      return
    }
    val controller = mediaController ?: return
    val duration = controller.duration.takeIf { it > 0L } ?: _uiState.value.durationMs
    if (duration > 0L) {
      val target = (duration * clamped).toLong()
      controller.seekTo(target)
      _uiState.update { it.copy(positionMs = target, durationMs = duration) }
    }
  }

  fun previewScrubFraction(fraction: Float) {
    val clamped = fraction.coerceIn(0f, 1f)
    if (_uiState.value.isCompanionMode) {
      val duration = _uiState.value.externalMedia.durationMs
      if (duration > 0L) {
        _uiState.update { it.copy(externalPositionMs = (duration * clamped).toLong()) }
      }
      return
    }
    val duration = _uiState.value.durationMs
    if (duration > 0L) {
      _uiState.update { it.copy(positionMs = (duration * clamped).toLong()) }
    }
  }

  fun setVolume(volume: Float) {
    val clamped = volume.coerceIn(0f, 1f)
    if (_uiState.value.isCompanionMode) {
      audioManager?.let { am ->
        val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        if (maxVol > 0) {
          am.setStreamVolume(AudioManager.STREAM_MUSIC, (clamped * maxVol).roundToInt(), 0)
        }
      }
    } else {
      mediaController?.volume = clamped
      sendCrackleCommand(
        enabled = _uiState.value.preferences.crackleEnabled,
        intensity = _uiState.value.preferences.crackleIntensity,
        volume = clamped,
      )
    }
    viewModelScope.launch { preferencesRepository.setVolume(clamped) }
  }

  fun toggleShuffle() {
    val next = !_uiState.value.preferences.shuffleEnabled
    mediaController?.shuffleModeEnabled = next
    viewModelScope.launch { preferencesRepository.setShuffleEnabled(next) }
  }

  fun cycleRepeatMode() {
    val next = _uiState.value.preferences.repeatMode.next()
    mediaController?.repeatMode = next.toMedia3RepeatMode()
    viewModelScope.launch { preferencesRepository.setRepeatMode(next) }
  }

  fun toggleCrackle() {
    val nextEnabled = !_uiState.value.preferences.crackleEnabled
    sendCrackleCommand(
      enabled = nextEnabled,
      intensity = _uiState.value.preferences.crackleIntensity,
      volume = _uiState.value.preferences.volume,
    )
    viewModelScope.launch { preferencesRepository.setCrackleEnabled(nextEnabled) }
  }

  fun setCrackleIntensity(intensity: Float) {
    val clamped = intensity.coerceIn(0f, 1f)
    sendCrackleCommand(
      enabled = _uiState.value.preferences.crackleEnabled,
      intensity = clamped,
      volume = _uiState.value.preferences.volume,
    )
    viewModelScope.launch { preferencesRepository.setCrackleIntensity(clamped) }
  }

  fun selectTheme(theme: TurntableTheme) {
    viewModelScope.launch { preferencesRepository.setTurntableTheme(theme) }
  }

  fun selectDiscStyle(style: VinylDiscStyle) {
    viewModelScope.launch {
      preferencesRepository.setDiscStyle(style)
      if (style == VinylDiscStyle.BLACK_LIGHT_LABEL) {
        preferencesRepository.setLabelStyle(VinylLabelStyle.CLASSIC_PAPER)
      }
    }
  }

  fun selectLabelStyle(style: VinylLabelStyle) {
    viewModelScope.launch {
      preferencesRepository.setLabelStyle(style)
      if (style == VinylLabelStyle.ALBUM_ART &&
        _uiState.value.preferences.discStyle == VinylDiscStyle.BLACK_LIGHT_LABEL
      ) {
        preferencesRepository.setDiscStyle(VinylDiscStyle.CLASSIC_BLACK)
      }
    }
  }

  fun setCustomLabelFromUri(uri: Uri) {
    val app = getApplication<Application>()
    viewModelScope.launch {
      val result = decodeAndPersistCustomLabel(app, uri)
      if (result != null) {
        val (filePath, bitmap) = result
        _uiState.update { it.copy(customLabelBitmap = bitmap) }
        preferencesRepository.setCustomLabelImagePath(filePath)
        preferencesRepository.setLabelStyle(VinylLabelStyle.ALBUM_ART)
        if (_uiState.value.preferences.discStyle == VinylDiscStyle.BLACK_LIGHT_LABEL) {
          preferencesRepository.setDiscStyle(VinylDiscStyle.CLASSIC_BLACK)
        }
      }
    }
  }

  fun clearCustomLabel() {
    val app = getApplication<Application>()
    viewModelScope.launch {
      val currentPath = _uiState.value.preferences.customLabelImagePath
      _uiState.update { it.copy(customLabelBitmap = null) }
      preferencesRepository.setCustomLabelImagePath(null)
      withContext(Dispatchers.IO) {
        currentPath?.let { runCatching { File(it).delete() } }
        runCatching { File(app.filesDir, CUSTOM_LABEL_FILE_NAME).delete() }
      }
    }
  }

  fun selectDiscTransitionStyle(style: DiscTransitionStyle) {
    viewModelScope.launch { preferencesRepository.setDiscTransitionStyle(style) }
  }

  fun cycleStageVisibilityMode() {
    val prefs = _uiState.value.preferences
    val nextMode = prefs.stageVisibilityMode.next()
    val nextClockEnabled =
      when (nextMode) {
        StageVisibilityMode.BOTH,
        StageVisibilityMode.CLOCK_ONLY -> true
        StageVisibilityMode.DISC_ONLY -> prefs.clockEnabled
      }
    viewModelScope.launch {
      preferencesRepository.setStageVisibility(mode = nextMode, clockEnabled = nextClockEnabled)
    }
  }

  fun toggleFavoriteCurrentTrack() {
    val key = _uiState.value.activeFavoriteKey ?: return
    viewModelScope.launch { preferencesRepository.toggleFavoriteKey(key) }
  }

  fun setFullscreen(fullscreen: Boolean) {
    viewModelScope.launch { preferencesRepository.setFullscreen(fullscreen) }
  }

  fun toggleClockEnabled() {
    val prefs = _uiState.value.preferences
    val currentlyVisible =
      prefs.clockEnabled && prefs.stageVisibilityMode != StageVisibilityMode.DISC_ONLY
    viewModelScope.launch {
      if (!currentlyVisible) {
        val nextMode =
          if (prefs.stageVisibilityMode == StageVisibilityMode.DISC_ONLY) StageVisibilityMode.BOTH
          else prefs.stageVisibilityMode
        preferencesRepository.setStageVisibility(mode = nextMode, clockEnabled = true)
      } else {
        val nextMode =
          if (prefs.stageVisibilityMode == StageVisibilityMode.CLOCK_ONLY) StageVisibilityMode.BOTH
          else prefs.stageVisibilityMode
        preferencesRepository.setStageVisibility(mode = nextMode, clockEnabled = false)
      }
    }
  }

  fun setClockShowSeconds(show: Boolean) {
    viewModelScope.launch { preferencesRepository.setClockShowSeconds(show) }
  }

  fun setClockShowDate(show: Boolean) {
    viewModelScope.launch { preferencesRepository.setClockShowDate(show) }
  }

  fun setClockBlinkColon(blink: Boolean) {
    viewModelScope.launch { preferencesRepository.setClockBlinkColon(blink) }
  }

  fun setClockUse24Hour(use24Hour: Boolean) {
    viewModelScope.launch { preferencesRepository.setClockUse24Hour(use24Hour) }
  }

  fun setClockPlacement(isLandscape: Boolean, xFraction: Float, yFraction: Float, scale: Float) {
    viewModelScope.launch {
      preferencesRepository.setClockPlacement(isLandscape, xFraction, yFraction, scale)
    }
  }

  fun setClockScale(isLandscape: Boolean, scale: Float) {
    viewModelScope.launch { preferencesRepository.setClockScale(isLandscape, scale) }
  }

  fun centerClock(isLandscape: Boolean) {
    viewModelScope.launch { preferencesRepository.centerClock(isLandscape) }
  }

  fun resetClockPlacement(isLandscape: Boolean) {
    viewModelScope.launch { preferencesRepository.resetClockPlacement(isLandscape) }
  }

  fun setClockColorArgb(colorArgb: Long) {
    viewModelScope.launch { preferencesRepository.setClockColorArgb(colorArgb) }
  }

  suspend fun loadTrackArtwork(track: AudioTrackItem): Bitmap? =
    audioRepository.loadListThumbnailBitmap(track)

  private var loadedCustomLabelPath: String? = null

  private fun observePreferences() {
    viewModelScope.launch {
      preferencesRepository.preferencesFlow.collect { prefs ->
        val app = getApplication<Application>()
        val path = prefs.customLabelImagePath
        val cleared = path == null && loadedCustomLabelPath != null
        _uiState.update {
          it.copy(
            preferences = prefs,
            customLabelBitmap = if (cleared) null else it.customLabelBitmap,
          )
        }
        if (path == null) {
          loadedCustomLabelPath = null
        } else if (path != loadedCustomLabelPath) {
          loadedCustomLabelPath = path
          launch {
            val loaded = decodeCustomLabelFromFile(path)
            if (_uiState.value.preferences.customLabelImagePath == path) {
              _uiState.update { it.copy(customLabelBitmap = loaded) }
            }
          }
        }

        if (prefs.playerMode == PlayerMode.EXTERNAL_COMPANION) {
          if (ExternalMediaMonitor.hasNotificationAccess(app)) {
            externalMonitor.startMonitoring()
            CompanionCrackleService.start(app)
          }
        } else {
          CompanionCrackleService.stop(app)
          externalMonitor.stopMonitoring()
        }

        mediaController?.let { controller ->
          controller.volume = prefs.volume
          controller.shuffleModeEnabled = prefs.shuffleEnabled
          controller.repeatMode = prefs.repeatMode.toMedia3RepeatMode()
        }
        sendCrackleCommand(prefs.crackleEnabled, prefs.crackleIntensity, prefs.volume)
      }
    }
  }

  private fun observeExternalMedia() {
    viewModelScope.launch {
      externalMonitor.state.collect { extState ->
        val trackChanged = extState.trackKey != lastObservedExternalTrackKey
        val nextDirection =
          if (trackChanged) {
            lastObservedExternalTrackKey = extState.trackKey
            val dir = pendingExternalDirection
            pendingExternalDirection = 1
            dir
          } else {
            _uiState.value.transitionDirection
          }
        _uiState.update { state ->
          val updatedPos =
            if (state.isScrubbing) state.externalPositionMs
            else extState.computeCurrentPositionMs()
          state.copy(
            externalMedia = extState,
            externalPositionMs = updatedPos,
            transitionDirection = if (state.isCompanionMode) nextDirection else state.transitionDirection,
          )
        }
        if (extState.isPlaying && _uiState.value.isCompanionMode) {
          startExternalPositionPolling()
        } else {
          stopExternalPositionPolling()
        }
      }
    }
  }

  private fun connectMediaController() {
    val app = getApplication<Application>()
    val sessionToken = SessionToken(app, ComponentName(app, VinylPlaybackService::class.java))
    val future = MediaController.Builder(app, sessionToken).buildAsync()
    controllerFuture = future
    future.addListener(
      {
        runCatching {
          val controller = future.get()
          mediaController = controller
          controller.addListener(playerListener)
          val prefs = _uiState.value.preferences
          controller.volume = prefs.volume
          controller.shuffleModeEnabled = prefs.shuffleEnabled
          controller.repeatMode = prefs.repeatMode.toMedia3RepeatMode()

          val currentId = controller.currentMediaItem?.mediaId?.toLongOrNull()
          val matched = _uiState.value.allTracks.find { it.id == currentId }
          if (matched != null) {
            updateCurrentTrack(matched, 1)
          }
          _uiState.update { it.copy(isPlaying = controller.isPlaying) }
          syncPositionFromController()
          if (controller.isPlaying) startPositionPolling()
        }
      },
      ContextCompat.getMainExecutor(app),
    )
  }

  private fun sendCrackleCommand(enabled: Boolean, intensity: Float, volume: Float) {
    val controller = mediaController ?: return
    val args =
      Bundle().apply {
        putBoolean(PlaybackConstants.EXTRA_CRACKLE_ENABLED, enabled)
        putFloat(PlaybackConstants.EXTRA_CRACKLE_INTENSITY, intensity)
        putFloat(PlaybackConstants.EXTRA_VOLUME, volume)
      }
    controller.sendCustomCommand(
      SessionCommand(PlaybackConstants.CUSTOM_COMMAND_SET_CRACKLE, Bundle.EMPTY),
      args,
    )
  }

  private fun updateCurrentTrack(track: AudioTrackItem?, direction: Int = 1) {
    _uiState.update { it.copy(currentTrack = track) }
    artworkJob?.cancel()
    if (track == null) {
      _uiState.update {
        it.copy(
          currentAlbumArt = null,
          visualLocalTrackKey = "local:empty",
          visualLocalAlbumArt = null,
          visualLocalTitle = null,
          visualLocalArtist = null,
          transitionDirection = direction,
        )
      }
      return
    }

    val newTrackKey = "local:${track.id}"
    val cachedBitmap = audioRepository.getCachedAlbumArt(track.id)
    if (cachedBitmap != null) {
      _uiState.update {
        it.copy(
          currentAlbumArt = cachedBitmap,
          visualLocalTrackKey = newTrackKey,
          visualLocalAlbumArt = cachedBitmap,
          visualLocalTitle = track.title,
          visualLocalArtist = track.artist,
          transitionDirection = direction,
        )
      }
      prefetchAdjacentArtwork(track)
      return
    }

    // Preload new track artwork BEFORE committing visualLocalTrackKey so page-turn has zero blank flash
    artworkJob =
      viewModelScope.launch {
        val bitmap = audioRepository.loadAlbumArtBitmap(track)
        _uiState.update { state ->
          if (state.currentTrack?.id == track.id) {
            state.copy(
              currentAlbumArt = bitmap,
              visualLocalTrackKey = newTrackKey,
              visualLocalAlbumArt = bitmap,
              visualLocalTitle = track.title,
              visualLocalArtist = track.artist,
              transitionDirection = direction,
            )
          } else {
            state
          }
        }
        prefetchAdjacentArtwork(track)
      }
  }

  private fun prefetchAdjacentArtwork(current: AudioTrackItem) {
    prefetchJob?.cancel()
    prefetchJob =
      viewModelScope.launch(Dispatchers.IO) {
        val list =
          _uiState.value.filteredTracks.takeIf { it.any { item -> item.id == current.id } }
            ?: _uiState.value.allTracks
        val idx = list.indexOfFirst { it.id == current.id }
        if (idx < 0) return@launch
        list.getOrNull(idx + 1)?.let { audioRepository.loadAlbumArtBitmap(it) }
        list.getOrNull(idx - 1)?.let { audioRepository.loadAlbumArtBitmap(it) }
      }
  }

  private fun syncPositionFromController() {
    val controller = mediaController ?: return
    if (_uiState.value.isScrubbing) return
    val dur =
      controller.duration.takeIf { it > 0L } ?: _uiState.value.currentTrack?.durationMs ?: 0L
    val pos = controller.currentPosition.coerceAtLeast(0L)
    _uiState.update { it.copy(positionMs = pos, durationMs = dur) }
  }

  private fun startPositionPolling() {
    positionPollJob?.cancel()
    positionPollJob =
      viewModelScope.launch {
        while (isActive) {
          syncPositionFromController()
          delay(250L)
        }
      }
  }

  private fun stopPositionPolling() {
    positionPollJob?.cancel()
    positionPollJob = null
  }

  private fun startExternalPositionPolling() {
    if (externalPositionPollJob?.isActive == true) return
    externalPositionPollJob =
      viewModelScope.launch {
        while (isActive) {
          val state = _uiState.value
          if (!state.isCompanionMode || !state.externalMedia.isPlaying) break
          if (!state.isScrubbing) {
            val pos = state.externalMedia.computeCurrentPositionMs()
            _uiState.update { it.copy(externalPositionMs = pos) }
          }
          delay(250L)
        }
      }
  }

  private fun stopExternalPositionPolling() {
    externalPositionPollJob?.cancel()
    externalPositionPollJob = null
  }

  private fun applyFilters(state: VinylPlayerUiState): List<AudioTrackItem> {
    val query = state.searchQuery.trim().lowercase()
    val folder = state.selectedFolderPath
    return state.allTracks.filter { track ->
      val matchesFolder = folder == null || track.folderPath == folder
      val matchesQuery =
        query.isEmpty() ||
          track.title.lowercase().contains(query) ||
          track.artist.lowercase().contains(query) ||
          track.album.lowercase().contains(query)
      matchesFolder && matchesQuery
    }
  }

  private suspend fun encodeArtworkBytes(bitmap: Bitmap?): ByteArray? =
    withContext(Dispatchers.Default) {
      bitmap ?: return@withContext null
      runCatching {
        val maxEdge = maxOf(bitmap.width, bitmap.height)
        val outputBitmap =
          if (maxEdge > 1024) {
            val scale = 1024f / maxEdge.toFloat()
            Bitmap.createScaledBitmap(
              bitmap,
              (bitmap.width * scale).roundToInt().coerceAtLeast(1),
              (bitmap.height * scale).roundToInt().coerceAtLeast(1),
              true,
            )
          } else {
            bitmap
          }
        ByteArrayOutputStream().use { stream ->
          outputBitmap.compress(Bitmap.CompressFormat.JPEG, 92, stream)
          if (outputBitmap !== bitmap) outputBitmap.recycle()
          stream.toByteArray()
        }
      }.getOrNull()
    }

  private fun RepeatModeOption.toMedia3RepeatMode(): Int =
    when (this) {
      RepeatModeOption.OFF -> Player.REPEAT_MODE_OFF
      RepeatModeOption.ALL -> Player.REPEAT_MODE_ALL
      RepeatModeOption.ONE -> Player.REPEAT_MODE_ONE
    }

  private suspend fun decodeCustomLabelFromFile(path: String): Bitmap? =
    withContext(Dispatchers.IO) {
      runCatching {
        val file = File(path)
        if (!file.exists()) return@withContext null
        BitmapFactory.decodeFile(file.absolutePath)
      }.getOrNull()
    }

  private suspend fun decodeAndPersistCustomLabel(
    context: Context,
    uri: Uri,
  ): Pair<String, Bitmap>? =
    withContext(Dispatchers.IO) {
      runCatching {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

        var sampleSize = 1
        while (
          bounds.outWidth / sampleSize > 1024 ||
            bounds.outHeight / sampleSize > 1024
        ) {
          sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val rawBitmap =
          resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
          } ?: return@withContext null

        val orientation =
          runCatching {
            resolver.openInputStream(uri)?.use { stream ->
              ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
              )
            } ?: ExifInterface.ORIENTATION_NORMAL
          }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
          ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
          ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
          ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
          ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
          ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
        }

        val oriented =
          if (!matrix.isIdentity) {
            Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
              .also { if (it !== rawBitmap) rawBitmap.recycle() }
          } else {
            rawBitmap
          }

        val destFile = File(context.filesDir, CUSTOM_LABEL_FILE_NAME)
        FileOutputStream(destFile).use { out ->
          oriented.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        destFile.absolutePath to oriented
      }.getOrNull()
    }

  override fun onCleared() {
    stopPositionPolling()
    stopExternalPositionPolling()
    artworkJob?.cancel()
    prefetchJob?.cancel()
    mediaController?.removeListener(playerListener)
    controllerFuture?.let { MediaController.releaseFuture(it) }
    super.onCleared()
  }

  private companion object {
    const val CUSTOM_LABEL_FILE_NAME = "custom_vinyl_label.jpg"
  }
}

fun formatDuration(ms: Long): String {
  val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
  val hours = totalSeconds / 3600L
  val minutes = (totalSeconds % 3600L) / 60L
  val seconds = totalSeconds % 60L
  return if (hours > 0L) {
    String.format("%d:%02d:%02d", hours, minutes, seconds)
  } else {
    String.format("%02d:%02d", minutes, seconds)
  }
}
