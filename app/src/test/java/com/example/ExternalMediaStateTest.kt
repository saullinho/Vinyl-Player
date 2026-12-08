package com.example

import com.example.companion.ExternalMediaState
import com.example.model.PlayerMode
import com.example.model.VinylLabelStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExternalMediaStateTest {

  @Test
  fun `computeCurrentPositionMs extrapolates position while playing`() {
    val state =
      ExternalMediaState(
        hasNotificationAccess = true,
        packageName = "com.spotify.music",
        title = "Let It Happen",
        isPlaying = true,
        durationMs = 180_000L,
        basePositionMs = 10_000L,
        playbackSpeed = 1.0f,
        lastPositionUpdateTimeMs = 1_000L,
      )

    val computed = state.computeCurrentPositionMs(elapsedRealtimeMs = 6_000L)
    assertEquals(15_000L, computed)
  }

  @Test
  fun `computeCurrentPositionMs clamps at duration and stays fixed when paused`() {
    val paused =
      ExternalMediaState(
        hasNotificationAccess = true,
        packageName = "com.spotify.music",
        title = "Track",
        isPlaying = false,
        durationMs = 100_000L,
        basePositionMs = 42_000L,
        playbackSpeed = 1.0f,
        lastPositionUpdateTimeMs = 1_000L,
      )
    assertEquals(42_000L, paused.computeCurrentPositionMs(elapsedRealtimeMs = 50_000L))

    val playingPastEnd =
      paused.copy(isPlaying = true, basePositionMs = 95_000L, lastPositionUpdateTimeMs = 1_000L)
    assertEquals(100_000L, playingPastEnd.computeCurrentPositionMs(elapsedRealtimeMs = 20_000L))
  }

  @Test
  fun `hasActiveSession and enum fromId behave predictably`() {
    val empty = ExternalMediaState(hasNotificationAccess = true)
    assertFalse(empty.hasActiveSession)

    val active = empty.copy(packageName = "com.google.android.apps.youtube.music", title = "Song")
    assertTrue(active.hasActiveSession)

    assertEquals(PlayerMode.LOCAL_PLAYER, PlayerMode.fromId(null))
    assertEquals(PlayerMode.LOCAL_PLAYER, PlayerMode.fromId("unknown"))
    assertEquals(PlayerMode.EXTERNAL_COMPANION, PlayerMode.fromId("external_companion"))

    assertEquals(VinylLabelStyle.ALBUM_ART, VinylLabelStyle.fromId(null))
    assertEquals(VinylLabelStyle.ALBUM_ART, VinylLabelStyle.fromId("invalid"))
    assertEquals(VinylLabelStyle.CLASSIC_PAPER, VinylLabelStyle.fromId("classic_paper"))
  }
}
