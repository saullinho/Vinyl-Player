package com.example.companion

import android.service.notification.NotificationListenerService

/**
 * Required by Android's MediaSessionManager so Vinyl Player can observe active external
 * media sessions (Spotify, YouTube Music, etc.) once the user grants Notification Access.
 */
class VinylNotificationListenerService : NotificationListenerService() {

  override fun onListenerConnected() {
    super.onListenerConnected()
    ExternalMediaMonitor.getInstance(applicationContext).onListenerConnected()
  }

  override fun onListenerDisconnected() {
    super.onListenerDisconnected()
    ExternalMediaMonitor.getInstance(applicationContext).refreshActiveSession()
  }
}
