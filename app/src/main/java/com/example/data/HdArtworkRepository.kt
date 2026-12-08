package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.text.Normalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Pure matching & URL upgrade helpers for public iTunes Search and Deezer Search APIs.
 */
object ArtworkQueryMatcher {

  private val parenTagRegex = Regex("""\([^)]*\)|\[[^]]*]""")
  private val nonAlphaNumRegex = Regex("""[^a-z0-9\s]""")
  private val multiSpaceRegex = Regex("""\s+""")
  private val itunesSizeRegex = Regex("""/\d+x\d+(bb)?\.""")

  fun ensureHttps(url: String): String {
    val trimmed = url.trim()
    return if (trimmed.startsWith("http://", ignoreCase = true)) {
      "https://" + trimmed.substring(7)
    } else {
      trimmed
    }
  }

  fun upgradeItunesArtworkUrl(url: String): String {
    val trimmed = ensureHttps(url)
    if (trimmed.isEmpty()) return trimmed
    return if (trimmed.contains("100x100")) {
      trimmed.replace("100x100", "1000x1000")
    } else if (itunesSizeRegex.containsMatchIn(trimmed)) {
      itunesSizeRegex.replace(trimmed, "/1000x1000bb.")
    } else {
      trimmed
    }
  }

  fun normalizeForMatch(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    val noParens = parenTagRegex.replace(raw, " ")
    val normalized = Normalizer.normalize(noParens, Normalizer.Form.NFD)
    val ascii =
      buildString(normalized.length) {
        for (ch in normalized) {
          if (Character.getType(ch) != Character.NON_SPACING_MARK.toInt()) {
            append(ch)
          }
        }
      }
    val lower = ascii.lowercase()
    val cleaned = nonAlphaNumRegex.replace(lower, " ")
    return multiSpaceRegex.replace(cleaned, " ").trim()
  }

  fun similarityScore(expected: String, candidate: String): Float {
    val normExp = normalizeForMatch(expected)
    val normCand = normalizeForMatch(candidate)
    if (normExp.isEmpty() || normCand.isEmpty()) return 0f
    if (normExp == normCand) return 1.0f
    if (normCand.contains(normExp) || normExp.contains(normCand)) {
      val shorter = minOf(normExp.length, normCand.length).toFloat()
      val longer = maxOf(normExp.length, normCand.length).toFloat()
      return (0.75f + 0.25f * (shorter / longer)).coerceIn(0f, 1f)
    }
    val expTokens = normExp.split(' ').filter { it.length > 1 }.toSet()
    val candTokens = normCand.split(' ').filter { it.length > 1 }.toSet()
    if (expTokens.isEmpty() || candTokens.isEmpty()) return 0f
    val intersection = expTokens.intersect(candTokens).size.toFloat()
    val union = expTokens.union(candTokens).size.toFloat()
    return (intersection / union).coerceIn(0f, 1f)
  }

  fun scoreCandidate(
    targetArtist: String,
    targetRelease: String,
    candidateArtist: String,
    candidateRelease: String,
  ): Float {
    val artistScore = similarityScore(targetArtist, candidateArtist)
    if (artistScore < 0.45f) return 0f

    if (targetRelease.isBlank()) {
      return artistScore * 0.70f
    }
    val releaseScore = similarityScore(targetRelease, candidateRelease)
    if (releaseScore < 0.35f) return 0f
    return artistScore * 0.48f + releaseScore * 0.52f
  }

  fun selectBestItunesArtwork(
    jsonString: String,
    artist: String,
    album: String?,
    title: String?,
  ): String? {
    val results =
      runCatching { Json.parseToJsonElement(jsonString).jsonObject["results"]?.jsonArray }
        .getOrNull() ?: return null
    val targetRelease = album?.takeIf { it.isNotBlank() } ?: title.orEmpty()

    var bestScore = 0f
    var bestUrl: String? = null

    for (element in results) {
      val item = runCatching { element.jsonObject }.getOrNull() ?: continue
      val candArtist = item.optString("artistName")
      val candCollection = item.optString("collectionName")
      val candTrack = item.optString("trackName")
      val rawUrl = item.optString("artworkUrl100").ifBlank { item.optString("artworkUrl60") }
      if (rawUrl.isBlank()) continue

      val releaseCandidate =
        if (!album.isNullOrBlank()) candCollection.ifBlank { candTrack }
        else candTrack.ifBlank { candCollection }

      val score =
        scoreCandidate(
          targetArtist = artist,
          targetRelease = targetRelease,
          candidateArtist = candArtist,
          candidateRelease = releaseCandidate,
        )
      if (score >= 0.52f && score > bestScore) {
        bestScore = score
        bestUrl = upgradeItunesArtworkUrl(rawUrl)
      }
    }

    return bestUrl
  }

  fun selectBestDeezerArtwork(
    jsonString: String,
    artist: String,
    album: String?,
    title: String?,
  ): String? {
    val data =
      runCatching { Json.parseToJsonElement(jsonString).jsonObject["data"]?.jsonArray }
        .getOrNull() ?: return null
    val targetRelease = album?.takeIf { it.isNotBlank() } ?: title.orEmpty()

    var bestScore = 0f
    var bestUrl: String? = null

    for (element in data) {
      val item = runCatching { element.jsonObject }.getOrNull() ?: continue
      val artistObj = runCatching { item["artist"]?.jsonObject }.getOrNull()
      val candArtist = artistObj?.optString("name").orEmpty()
      val albumObj = runCatching { item["album"]?.jsonObject }.getOrNull()
      val candAlbum = albumObj?.optString("title").orEmpty()
      val candTitle = item.optString("title")

      val rawCoverXl =
        item.optString("cover_xl")
          .ifBlank { albumObj?.optString("cover_xl").orEmpty() }
          .ifBlank { item.optString("cover_big") }
          .ifBlank { albumObj?.optString("cover_big").orEmpty() }
      if (rawCoverXl.isBlank()) continue

      val releaseCandidate =
        if (!album.isNullOrBlank()) candAlbum.ifBlank { candTitle }
        else candTitle.ifBlank { candAlbum }

      val score =
        scoreCandidate(
          targetArtist = artist,
          targetRelease = targetRelease,
          candidateArtist = candArtist,
          candidateRelease = releaseCandidate,
        )
      if (score >= 0.52f && score > bestScore) {
        bestScore = score
        bestUrl = ensureHttps(rawCoverXl)
      }
    }

    return bestUrl
  }

  private fun JsonObject.optString(key: String): String =
    runCatching { this[key]?.jsonPrimitive?.contentOrNull }.getOrNull().orEmpty()
}

class HdArtworkRepository(context: Context) {

  companion object {
    const val MIN_HD_DIMENSION_PX = 600
    private const val MAX_DISK_CACHE_BYTES = 60L * 1024L * 1024L
  }

  private val appContext = context.applicationContext
  private val diskCacheDir = File(appContext.cacheDir, "hd_album_art").apply { mkdirs() }

  private val memoryCache =
    object : LruCache<String, Bitmap>(28 * 1024) {
      override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

  fun isLowResolution(bitmap: Bitmap?): Boolean {
    if (bitmap == null) return true
    return maxOf(bitmap.width, bitmap.height) < MIN_HD_DIMENSION_PX
  }

  fun buildTrackCacheKey(artist: String?, album: String?, title: String?): String? {
    val normArtist = ArtworkQueryMatcher.normalizeForMatch(artist)
    val normRelease =
      ArtworkQueryMatcher.normalizeForMatch(album?.takeIf { it.isNotBlank() } ?: title)
    if (normArtist.isBlank() && normRelease.isBlank()) return null
    return sha256("track|$normArtist|$normRelease")
  }

  fun getCachedTrackBitmap(artist: String?, album: String?, title: String?): Bitmap? {
    val key = buildTrackCacheKey(artist, album, title) ?: return null
    return getFromMemoryOrDisk(key)
  }

  fun getCachedUriBitmap(uriString: String?): Bitmap? {
    if (uriString.isNullOrBlank()) return null
    return getFromMemoryOrDisk(sha256("uri|$uriString"))
  }

  suspend fun loadOriginalUriBitmap(uriString: String): Bitmap? =
    withContext(Dispatchers.IO) {
      val uriCacheKey = sha256("uri|$uriString")
      getFromMemoryOrDisk(uriCacheKey)?.let { return@withContext it }

      val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return@withContext null
      val decoded =
        when (uri.scheme?.lowercase()) {
          "http", "https" -> downloadBitmap(ArtworkQueryMatcher.ensureHttps(uriString))
          else -> decodeContentUriOriginal(uri)
        }

      if (decoded != null) {
        putInMemoryAndDisk(uriCacheKey, decoded)
      }
      decoded
    }

  suspend fun fetchHighDefArtworkOnline(
    artist: String?,
    album: String?,
    title: String?,
  ): Bitmap? =
    withContext(Dispatchers.IO) {
      val cleanArtist = artist?.trim().orEmpty()
      val cleanAlbum = album?.trim().orEmpty()
      val cleanTitle = title?.trim().orEmpty()
      if (cleanArtist.isBlank()) return@withContext null

      val trackKey = buildTrackCacheKey(cleanArtist, cleanAlbum, cleanTitle) ?: return@withContext null
      getFromMemoryOrDisk(trackKey)?.let { return@withContext it }

      val imageUrl =
        searchItunes(cleanArtist, cleanAlbum, cleanTitle)
          ?: searchDeezer(cleanArtist, cleanAlbum, cleanTitle)
          ?: return@withContext null

      val hdBitmap = downloadBitmap(imageUrl) ?: return@withContext null
      putInMemoryAndDisk(trackKey, hdBitmap)
      hdBitmap
    }

  private fun searchItunes(artist: String, album: String, title: String): String? {
    val releaseTerm = album.ifBlank { title }
    val queries =
      buildList {
        if (album.isNotBlank()) add("$artist $album" to "album")
        if (title.isNotBlank()) add("$artist $title" to "song")
        if (releaseTerm.isBlank()) add(artist to "album")
      }

    for ((term, entity) in queries) {
      val encoded = URLEncoder.encode(term, "UTF-8")
      val url = "https://itunes.apple.com/search?term=$encoded&entity=$entity&limit=8"
      val json = fetchUrlText(url) ?: continue
      val matchedUrl =
        ArtworkQueryMatcher.selectBestItunesArtwork(
          jsonString = json,
          artist = artist,
          album = album.ifBlank { null },
          title = title.ifBlank { null },
        )
      if (!matchedUrl.isNullOrBlank()) return matchedUrl
    }
    return null
  }

  private fun searchDeezer(artist: String, album: String, title: String): String? {
    val queries =
      buildList {
        if (album.isNotBlank()) {
          add("https://api.deezer.com/search/album?q=${URLEncoder.encode("$artist $album", "UTF-8")}&limit=8")
        }
        val songQuery = if (title.isNotBlank()) "$artist $title" else "$artist $album"
        add("https://api.deezer.com/search?q=${URLEncoder.encode(songQuery.trim(), "UTF-8")}&limit=8")
      }

    for (endpoint in queries) {
      val json = fetchUrlText(endpoint) ?: continue
      val matchedUrl =
        ArtworkQueryMatcher.selectBestDeezerArtwork(
          jsonString = json,
          artist = artist,
          album = album.ifBlank { null },
          title = title.ifBlank { null },
        )
      if (!matchedUrl.isNullOrBlank()) return matchedUrl
    }
    return null
  }

  private fun decodeContentUriOriginal(uri: Uri): Bitmap? =
    runCatching {
      appContext.contentResolver.openInputStream(uri)?.use { input ->
        BitmapFactory.decodeStream(input, null, BitmapFactory.Options().apply {
          inScaled = false
          inPreferredConfig = Bitmap.Config.ARGB_8888
        })
      }
    }.getOrNull()

  private fun fetchUrlText(urlString: String): String? =
    runCatching {
      val connection =
        (URL(urlString).openConnection() as HttpURLConnection).apply {
          connectTimeout = 5000
          readTimeout = 5000
          instanceFollowRedirects = true
          setRequestProperty("User-Agent", "VinylPlayer/1.0 (Android)")
        }
      try {
        if (connection.responseCode !in 200..299) return@runCatching null
        connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
      } finally {
        connection.disconnect()
      }
    }.getOrNull()

  private fun downloadBitmap(urlString: String): Bitmap? =
    runCatching {
      val safeUrl = ArtworkQueryMatcher.ensureHttps(urlString)
      val connection =
        (URL(safeUrl).openConnection() as HttpURLConnection).apply {
          connectTimeout = 6000
          readTimeout = 6000
          instanceFollowRedirects = true
          doInput = true
          setRequestProperty("User-Agent", "VinylPlayer/1.0 (Android)")
        }
      try {
        if (connection.responseCode !in 200..299) return@runCatching null
        connection.inputStream.use { stream ->
          BitmapFactory.decodeStream(
            stream,
            null,
            BitmapFactory.Options().apply {
              inScaled = false
              inPreferredConfig = Bitmap.Config.ARGB_8888
            },
          )
        }
      } finally {
        connection.disconnect()
      }
    }.getOrNull()

  private fun getFromMemoryOrDisk(cacheKey: String): Bitmap? {
    memoryCache.get(cacheKey)?.let { if (!it.isRecycled) return it }

    val file = File(diskCacheDir, "$cacheKey.jpg")
    if (!file.exists()) return null

    val decoded =
      runCatching {
        BitmapFactory.decodeFile(
          file.absolutePath,
          BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = Bitmap.Config.ARGB_8888
          },
        )
      }.getOrNull()

    if (decoded != null) {
      runCatching { file.setLastModified(System.currentTimeMillis()) }
      memoryCache.put(cacheKey, decoded)
    } else {
      runCatching { file.delete() }
    }
    return decoded
  }

  private fun putInMemoryAndDisk(cacheKey: String, bitmap: Bitmap) {
    if (bitmap.isRecycled) return
    memoryCache.put(cacheKey, bitmap)

    val file = File(diskCacheDir, "$cacheKey.jpg")
    runCatching {
      file.outputStream().use { out ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, 94, out)
      }
      trimDiskCacheIfNeeded()
    }
  }

  private fun trimDiskCacheIfNeeded() {
    val files = diskCacheDir.listFiles() ?: return
    var totalSize = files.sumOf { it.length() }
    if (totalSize <= MAX_DISK_CACHE_BYTES) return

    val sortedOldestFirst = files.sortedBy { it.lastModified() }
    for (file in sortedOldestFirst) {
      if (totalSize <= MAX_DISK_CACHE_BYTES * 0.8f) break
      val len = file.length()
      if (file.delete()) {
        totalSize -= len
      }
    }
  }

  private fun sha256(input: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return buildString(digest.size * 2) {
      digest.forEach { byte -> append("%02x".format(byte)) }
    }
  }
}
