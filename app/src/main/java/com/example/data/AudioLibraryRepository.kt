package com.example.data

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import com.example.R
import com.example.model.AudioFolderOption
import com.example.model.AudioTrackItem
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AudioLibraryRepository(private val context: Context) {

  private val artworkCache = object : LruCache<Long, BitmapWrapper>(80) {}

  private data class BitmapWrapper(val bitmap: Bitmap?)

  suspend fun loadDeviceTracks(): List<AudioTrackItem> =
    withContext(Dispatchers.IO) {
      val tracks = mutableListOf<AudioTrackItem>()
      val collection =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
          MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

      val projectionList =
        mutableListOf(
          MediaStore.Audio.Media._ID,
          MediaStore.Audio.Media.TITLE,
          MediaStore.Audio.Media.ARTIST,
          MediaStore.Audio.Media.ALBUM,
          MediaStore.Audio.Media.ALBUM_ID,
          MediaStore.Audio.Media.DURATION,
          MediaStore.Audio.Media.DATA,
        )
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        projectionList.add(MediaStore.Audio.Media.RELATIVE_PATH)
      }

      val selection =
        "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 1000"
      val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

      val unknownTitle = context.getString(R.string.unknown_title)
      val unknownArtist = context.getString(R.string.unknown_artist)
      val unknownAlbum = context.getString(R.string.unknown_album)

      runCatching {
        context.contentResolver
          .query(collection, projectionList.toTypedArray(), selection, null, sortOrder)
          ?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
            val relPathCol =
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
              } else {
                -1
              }

            while (cursor.moveToNext()) {
              val id = cursor.getLong(idCol)
              val rawTitle = cursor.getString(titleCol)?.trim().orEmpty()
              val rawArtist = cursor.getString(artistCol)?.trim().orEmpty()
              val rawAlbum = cursor.getString(albumCol)?.trim().orEmpty()
              val albumId = cursor.getLong(albumIdCol)
              val durationMs = cursor.getLong(durationCol).coerceAtLeast(0L)
              val filePath = if (dataCol >= 0) cursor.getString(dataCol) else null
              val relPath = if (relPathCol >= 0) cursor.getString(relPathCol) else null

              val (folderPath, folderName) = extractFolderInfo(relPath, filePath)
              val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
              val albumArtUri =
                ContentUris.withAppendedId(
                  Uri.parse("content://media/external/audio/albumart"),
                  albumId,
                )

              val title = rawTitle.ifBlank { unknownTitle }
              val artist =
                if (rawArtist.isBlank() || rawArtist.equals("<unknown>", ignoreCase = true)) {
                  unknownArtist
                } else {
                  rawArtist
                }
              val album =
                if (rawAlbum.isBlank() || rawAlbum.equals("<unknown>", ignoreCase = true)) {
                  unknownAlbum
                } else {
                  rawAlbum
                }

              tracks.add(
                AudioTrackItem(
                  id = id,
                  uri = contentUri,
                  title = title,
                  artist = artist,
                  album = album,
                  albumId = albumId,
                  durationMs = durationMs,
                  folderPath = folderPath,
                  folderName = folderName,
                  albumArtUri = albumArtUri,
                )
              )
            }
          }
      }

      tracks
    }

  fun extractFolders(tracks: List<AudioTrackItem>): List<AudioFolderOption> {
    return tracks
      .groupBy { it.folderPath }
      .map { (path, group) ->
        AudioFolderOption(
          path = path,
          name = group.firstOrNull()?.folderName ?: path,
          trackCount = group.size,
        )
      }
      .sortedBy { it.name.lowercase() }
  }

  fun getCachedAlbumArt(trackId: Long): Bitmap? = artworkCache.get(trackId)?.bitmap

  suspend fun loadAlbumArtBitmap(track: AudioTrackItem): Bitmap? =
    withContext(Dispatchers.IO) {
      artworkCache.get(track.id)?.let { return@withContext it.bitmap }

      var bitmap: Bitmap? = null

      // 1. Highest quality: embedded cover inside the audio file at original resolution
      val retriever = MediaMetadataRetriever()
      bitmap =
        try {
          retriever.setDataSource(context, track.uri)
          val embedded = retriever.embeddedPicture
          if (embedded != null) {
            BitmapFactory.decodeByteArray(
              embedded,
              0,
              embedded.size,
              BitmapFactory.Options().apply {
                inScaled = false
                inPreferredConfig = Bitmap.Config.ARGB_8888
              },
            )
          } else {
            null
          }
        } catch (_: Exception) {
          null
        } finally {
          runCatching { retriever.release() }
        }

      // 2. Original albumArtUri stream without thumbnail downscaling
      if (bitmap == null) {
        bitmap =
          runCatching {
            context.contentResolver.openInputStream(track.albumArtUri)?.use { stream ->
              BitmapFactory.decodeStream(
                stream,
                null,
                BitmapFactory.Options().apply {
                  inScaled = false
                  inPreferredConfig = Bitmap.Config.ARGB_8888
                },
              )
            }
          }.getOrNull()
      }

      // 3. Large MediaStore thumbnail fallback (1024x1024)
      if (bitmap == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        bitmap =
          runCatching {
            context.contentResolver.loadThumbnail(track.uri, Size(1024, 1024), null)
          }.getOrNull()
      }

      artworkCache.put(track.id, BitmapWrapper(bitmap))
      bitmap
    }

  suspend fun loadListThumbnailBitmap(track: AudioTrackItem): Bitmap? =
    withContext(Dispatchers.IO) {
      artworkCache.get(track.id)?.let { return@withContext it.bitmap }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val thumb =
          runCatching {
            context.contentResolver.loadThumbnail(track.uri, Size(256, 256), null)
          }.getOrNull()
        if (thumb != null) return@withContext thumb
      }
      loadAlbumArtBitmap(track)
    }

  private fun extractFolderInfo(relativePath: String?, filePath: String?): Pair<String, String> {
    val cleanRel = relativePath?.trim()?.trimEnd('/')
    if (!cleanRel.isNullOrEmpty()) {
      val name = cleanRel.substringAfterLast('/', cleanRel).ifBlank { cleanRel }
      return cleanRel to name
    }
    if (!filePath.isNullOrBlank()) {
      val parent = File(filePath).parentFile
      if (parent != null) {
        val name = parent.name.ifBlank { parent.absolutePath }
        return parent.absolutePath to name
      }
    }
    return "root" to "Armazenamento"
  }
}
