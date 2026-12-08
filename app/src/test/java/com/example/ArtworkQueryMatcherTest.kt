package com.example

import com.example.data.ArtworkQueryMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ArtworkQueryMatcherTest {

  @Test
  fun upgradeItunesArtworkUrl_replaces100x100With1000x1000AndEnforcesHttps() {
    val raw = "http://is1-ssl.mzstatic.com/image/thumb/Music125/v4/aa/bb/cc/source/100x100bb.jpg"
    val upgraded = ArtworkQueryMatcher.upgradeItunesArtworkUrl(raw)
    assertEquals(
      "https://is1-ssl.mzstatic.com/image/thumb/Music125/v4/aa/bb/cc/source/1000x1000bb.jpg",
      upgraded,
    )
  }

  @Test
  fun selectBestItunesArtwork_matchesExactArtistAndAlbumAndUpgradesResolution() {
    val json =
      """
      {
        "resultCount": 2,
        "results": [
          {
            "artistName": "Tribute Cover Band",
            "collectionName": "Random Hits",
            "trackName": "Abracadabra",
            "artworkUrl100": "https://example.com/wrong/100x100bb.jpg"
          },
          {
            "artistName": "Lady Gaga",
            "collectionName": "MAYHEM",
            "trackName": "Abracadabra",
            "artworkUrl100": "https://is1-ssl.mzstatic.com/image/thumb/100x100bb.jpg"
          }
        ]
      }
      """.trimIndent()

    val selected =
      ArtworkQueryMatcher.selectBestItunesArtwork(
        jsonString = json,
        artist = "Lady Gaga",
        album = "MAYHEM",
        title = "Abracadabra",
      )

    assertEquals("https://is1-ssl.mzstatic.com/image/thumb/1000x1000bb.jpg", selected)
  }

  @Test
  fun selectBestItunesArtwork_rejectsMismatchedArtistOrAlbum() {
    val json =
      """
      {
        "resultCount": 1,
        "results": [
          {
            "artistName": "Completely Different Artist",
            "collectionName": "Unrelated Album",
            "trackName": "Other Song",
            "artworkUrl100": "https://example.com/unrelated/100x100bb.jpg"
          }
        ]
      }
      """.trimIndent()

    val selected =
      ArtworkQueryMatcher.selectBestItunesArtwork(
        jsonString = json,
        artist = "Daft Punk",
        album = "Random Access Memories",
        title = "Instant Crush",
      )

    assertNull(selected)
  }

  @Test
  fun selectBestDeezerArtwork_extractsCoverXlWhenArtistAndReleaseMatch() {
    val json =
      """
      {
        "data": [
          {
            "title": "Instant Crush",
            "artist": { "name": "Daft Punk" },
            "album": {
              "title": "Random Access Memories (10th Anniversary Edition)",
              "cover_xl": "https://cdn-images.dzcdn.net/images/cover/abc/1000x1000-000000-80-0-0.jpg",
              "cover_big": "https://cdn-images.dzcdn.net/images/cover/abc/500x500-000000-80-0-0.jpg"
            }
          }
        ]
      }
      """.trimIndent()

    val selected =
      ArtworkQueryMatcher.selectBestDeezerArtwork(
        jsonString = json,
        artist = "Daft Punk",
        album = "Random Access Memories",
        title = "Instant Crush",
      )

    assertEquals(
      "https://cdn-images.dzcdn.net/images/cover/abc/1000x1000-000000-80-0-0.jpg",
      selected,
    )
  }
}
