package com.example.playback

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.companion.ExternalMediaMonitor
import com.example.companion.ExternalMediaState
import com.example.data.PreferencesRepository
import com.example.model.PlayerMode
import com.example.model.UserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Foreground mediaPlayback service for "Acompanhar outro player" mode.
 * Runs VinylCrackleEngine (AudioTrack) WITHOUT requesting Android Audio Focus so Spotify,
 * YouTube Music, and other players are never paused, while remaining active with the screen off.
 */
class CompanionCrackleService : Service() {

  companion object {
    private const val CHANNEL_ID = "vinyl_companion_channel"
    private const val NOTIFICATION_ID = 4202
    private const val ACTION_START = "com.example.companion.START"
    private const val ACTION_STOP = "com.example.companion.STOP"

    fun start(context: Context) {
      val intent = Intent(context, CompanionCrackleService::class.java).setAction(ACTION_START)
      ContextCompat.startForegroundService(context, intent)
    }

    fun stop(context: Context) {
      context.stopService(Intent(context, CompanionCrackleService::class.java))
    }
  }

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private lateinit var preferencesRepository: PreferencesRepository
  private lateinit var externalMonitor: ExternalMediaMonitor
  private val crackleEngine = VinylCrackleEngine()

  private var wakeLock: PowerManager.WakeLock? = null
  private var lastNotificationContent: String = ""

  override fun onCreate() {
    super.onCreate()
    preferencesRepository = PreferencesRepository(applicationContext)
    externalMonitor = ExternalMediaMonitor.getInstance(applicationContext)
    createNotificationChannel()
    promoteToForeground(getString(R.string.companion_notif_waiting))

    externalMonitor.startMonitoring()

    serviceScope.launch {
      combine(preferencesRepository.preferencesFlow, externalMonitor.state) { prefs, extState ->
        prefs to extState
      }.collect { (prefs, extState) ->
        handleStateUpdate(prefs, extState)
      }
    }
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (intent?.action == ACTION_STOP) {
      stopSelf()
      return START_NOT_STICKY
    }
    promoteToForeground(lastNotificationContent.ifBlank { getString(R.string.companion_notif_waiting) })
    externalMonitor.startMonitoring()
    return START_STICKY
  }

  override fun onBind(intent: Intent?): IBinder? = null

  private fun handleStateUpdate(prefs: UserPreferences, extState: ExternalMediaState) {
    if (prefs.playerMode != PlayerMode.EXTERNAL_COMPANION) {
      crackleEngine.stop()
      releaseWakeLock()
      stopSelf()
      return
    }

    val shouldPlayCrackle = prefs.crackleEnabled && extState.isPlaying
    if (shouldPlayCrackle) {
      acquireWakeLock()
    } else {
      releaseWakeLock()
    }

    crackleEngine.updateSettings(
      enabled = prefs.crackleEnabled,
      intensity = prefs.crackleIntensity,
      volume = prefs.volume,
      isPlaying = extState.isPlaying,
    )

    val contentText =
      if (!extState.title.isNullOrBlank()) {
        val artist = extState.artist?.takeIf { it.isNotBlank() } ?: extState.appName.orEmpty()
        if (artist.isNotBlank()) {
          getString(R.string.companion_notif_playing, extState.title, artist)
        } else {
          extState.title
        }
      } else {
        getString(R.string.companion_notif_waiting)
      }

    if (contentText != lastNotificationContent) {
      lastNotificationContent = contentText
      val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      nm.notify(NOTIFICATION_ID, buildNotification(contentText))
    }
  }

  private fun promoteToForeground(contentText: String) {
    lastNotificationContent = contentText
    val notification = buildNotification(contentText)
    val serviceType =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
      } else {
        0
      }
    ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceType)
  }

  private fun buildNotification(contentText: String): Notification {
    val openAppIntent =
      PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.mipmap.ic_launcher)
      .setContentTitle(getString(R.string.companion_notif_title))
      .setContentText(contentText)
      .setContentIntent(openAppIntent)
      .setOngoing(true)
      .setSilent(true)
      .setOnlyAlertOnce(true)
      .setCategory(NotificationCompat.CATEGORY_SERVICE)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .build()
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      val existing = manager.getNotificationChannel(CHANNEL_ID)
      if (existing == null) {
        val channel =
          NotificationChannel(
            CHANNEL_ID,
            getString(R.string.companion_channel_name),
            NotificationManager.IMPORTANCE_LOW,
          ).apply {
            description = getString(R.string.companion_channel_desc)
            setShowBadge(false)
          }
        manager.createNotificationChannel(channel)
      }
    }
  }

  private fun acquireWakeLock() {
    if (wakeLock?.isHeld == true) return
    val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
    wakeLock =
      pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "VinylPlayer::CompanionCrackleWakeLock")
        .apply {
          setReferenceCounted(false)
          acquire(4 * 60 * 60 * 1000L) // safety timeout 4h, released immediately on pause/stop
        }
  }

  private fun releaseWakeLock() {
    runCatching {
      if (wakeLock?.isHeld == true) {
        wakeLock?.release()
      }
    }
  }

  override fun onDestroy() {
    serviceScope.cancel()
    crackleEngine.release()
    releaseWakeLock()
    super.onDestroy()
  }
}
