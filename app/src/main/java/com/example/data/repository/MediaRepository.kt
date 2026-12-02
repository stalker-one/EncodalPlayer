package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.example.data.local.MediaDao
import com.example.data.local.MediaEntryEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistMediaCrossRef
import com.example.data.local.PlaylistWithItems
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class MediaRepository(
  private val context: Context,
  private val mediaDao: MediaDao,
) {
  val allMedia: Flow<List<MediaEntryEntity>> = mediaDao.observeAllMedia()
  val streams: Flow<List<MediaEntryEntity>> = mediaDao.observeStreams()
  val recentlyPlayed: Flow<List<MediaEntryEntity>> = mediaDao.observeRecentlyPlayed()
  val lastPlayed: Flow<MediaEntryEntity?> = mediaDao.observeLastPlayed()
  val playlistsWithItems: Flow<List<PlaylistWithItems>> = mediaDao.observePlaylistsWithItems()

  suspend fun getMediaById(id: Long): MediaEntryEntity? = mediaDao.getMediaById(id)

  suspend fun getMediaByUri(uri: String): MediaEntryEntity? = mediaDao.getMediaByUri(uri)

  suspend fun importPickedUris(uris: List<Uri>, folderName: String = "Device Media"): List<MediaEntryEntity> =
    withContext(Dispatchers.IO) {
      val imported = mutableListOf<MediaEntryEntity>()
      for (uri in uris) {
        try {
          context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
          )
        } catch (_: SecurityException) {
          // Photo Picker URIs may not support persistable permissions on older API levels
        } catch (_: IllegalArgumentException) {}

        val entry = extractEntryFromUri(uri, folderName)
        if (entry != null) {
          val existing = mediaDao.getMediaByUri(entry.uri)
          if (existing == null) {
            val newId = mediaDao.insertMediaIgnore(entry)
            if (newId > 0) imported += entry.copy(id = newId)
          } else {
            imported += existing
          }
        }
      }
      imported
    }

  suspend fun rescanLinkedFolders(folderUris: Set<String>): Int =
    withContext(Dispatchers.IO) {
      var totalAdded = 0
      for (uriStr in folderUris) {
        val treeUri = Uri.parse(uriStr)
        val hasPermission =
          context.contentResolver.persistedUriPermissions.any {
            it.uri == treeUri && it.isReadPermission
          }
        if (hasPermission) {
          totalAdded += importFolderTree(treeUri)
        }
      }
      totalAdded
    }

  suspend fun importFolderTree(treeUri: Uri): Int =
    withContext(Dispatchers.IO) {
      try {
        context.contentResolver.takePersistableUriPermission(
          treeUri,
          Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
      } catch (_: Exception) {}

      val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
      val folderTitle =
        queryDocumentDisplayName(treeUri, rootDocId)
          ?: rootDocId.substringAfterLast(':').substringAfterLast('/').ifBlank { "Folder" }

      val foundUris = mutableListOf<Uri>()
      scanDocumentDirectory(treeUri, rootDocId, foundUris, depth = 0)
      var count = 0
      for (uri in foundUris) {
        val entry = extractEntryFromUri(uri, folderTitle) ?: continue
        val existing = mediaDao.getMediaByUri(entry.uri)
        if (existing == null) {
          val id = mediaDao.insertMediaIgnore(entry)
          if (id > 0) count++
        }
      }
      count
    }

  private fun scanDocumentDirectory(
    treeUri: Uri,
    parentDocId: String,
    outUris: MutableList<Uri>,
    depth: Int,
  ) {
    if (depth > 4 || outUris.size >= 500) return
    val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
    val projection =
      arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
      )
    try {
      context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
        val idCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
        val mimeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
        val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        while (cursor.moveToNext() && outUris.size < 500) {
          val docId = cursor.getString(idCol)
          val mime = cursor.getString(mimeCol) ?: ""
          val displayName = if (nameCol >= 0) cursor.getString(nameCol) ?: "" else ""
          if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
            scanDocumentDirectory(treeUri, docId, outUris, depth + 1)
          } else if (isSupportedMediaFile(mime, displayName)) {
            outUris += DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
          }
        }
      }
    } catch (_: Exception) {}
  }

  private fun isSupportedMediaFile(mime: String, displayName: String): Boolean {
    if (mime.startsWith("video/") || mime.startsWith("audio/")) return true
    val lower = displayName.lowercase()
    return SUPPORTED_MEDIA_EXTENSIONS.any { lower.endsWith(it) }
  }

  private fun queryDocumentDisplayName(treeUri: Uri, docId: String): String? {
    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
    return try {
      context.contentResolver
        .query(docUri, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
          if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    } catch (_: Exception) {
      null
    }
  }

  private fun extractEntryFromUri(uri: Uri, folderName: String): MediaEntryEntity? {
    val resolver = context.contentResolver
    var displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "Media File"
    var sizeBytes = 0L
    var mimeType = resolver.getType(uri) ?: "video/mp4"

    try {
      resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use {
        cursor ->
        if (cursor.moveToFirst()) {
          val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
          if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
            displayName = cursor.getString(nameIdx)
          }
          if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
            sizeBytes = cursor.getLong(sizeIdx)
          }
        }
      }
    } catch (_: Exception) {}

    val cleanTitle = displayName.substringBeforeLast('.').ifBlank { displayName }
    val isAudio = mimeType.startsWith("audio/") ||
      displayName.endsWith(".mp3", true) ||
      displayName.endsWith(".flac", true) ||
      displayName.endsWith(".aac", true) ||
      displayName.endsWith(".m4a", true) ||
      displayName.endsWith(".ogg", true)

    var durationMs = 0L
    var width = 0
    var height = 0
    val retriever = MediaMetadataRetriever()
    try {
      retriever.setDataSource(context, uri)
      durationMs =
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
      width =
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull()
          ?: 0
      height =
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull()
          ?: 0
    } catch (_: Exception) {} finally {
      try {
        retriever.release()
      } catch (_: Exception) {}
    }

    return MediaEntryEntity(
      uri = uri.toString(),
      title = cleanTitle,
      folderName = folderName,
      mimeType = mimeType,
      durationMs = durationMs,
      fileSizeBytes = sizeBytes,
      width = width,
      height = height,
      isStream = false,
      isAudioOnly = isAudio,
    )
  }

  suspend fun addStream(url: String, customTitle: String? = null): MediaEntryEntity =
    withContext(Dispatchers.IO) {
      val trimmed = url.trim()
      val existing = mediaDao.getMediaByUri(trimmed)
      if (existing != null) return@withContext existing

      val parsedUri = Uri.parse(trimmed)
      val inferredName =
        parsedUri.lastPathSegment?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
          ?: parsedUri.host
          ?: "Network Stream"
      val title = customTitle?.trim()?.takeIf { it.isNotBlank() } ?: inferredName
      val lower = trimmed.lowercase()
      val mimeType =
        when {
          lower.contains(".m3u8") -> "application/x-mpegURL"
          lower.contains(".mpd") -> "application/dash+xml"
          lower.contains(".mp3") -> "audio/mpeg"
          else -> "video/mp4"
        }
      val entry =
        MediaEntryEntity(
          uri = trimmed,
          title = title,
          folderName = "Network Streams",
          mimeType = mimeType,
          isStream = true,
          isAudioOnly = mimeType.startsWith("audio/"),
        )
      val id = mediaDao.upsertMedia(entry)
      entry.copy(id = id)
    }

  suspend fun loadPublicSampleStreams() {
    val samples =
      listOf(
        "Big Buck Bunny (1080p MP4)" to
          "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
        "Elephant Dream (HD MP4)" to
          "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
        "Tears of Steel (HLS Adaptive)" to
          "https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8",
      )
    samples.forEach { (title, url) -> addStream(url, title) }
  }

  suspend fun ensureDirectUriEntry(uriString: String, titleHint: String?): MediaEntryEntity {
    val existing = mediaDao.getMediaByUri(uriString)
    if (existing != null) return existing
    val parsed = Uri.parse(uriString)
    val isStream =
      parsed.scheme.equals("http", true) ||
        parsed.scheme.equals("https", true) ||
        parsed.scheme.equals("rtsp", true)
    return if (isStream) {
      addStream(uriString, titleHint)
    } else {
      val imported = importPickedUris(listOf(parsed), "Opened Files")
      imported.firstOrNull()
        ?: MediaEntryEntity(
          uri = uriString,
          title = titleHint ?: parsed.lastPathSegment ?: "Media",
          isStream = false,
        )
    }
  }

  suspend fun updatePlaybackProgress(id: Long, positionMs: Long, durationMs: Long) {
    if (id <= 0L) return
    mediaDao.updatePlaybackProgress(id, positionMs.coerceAtLeast(0L), durationMs.coerceAtLeast(0L))
  }

  suspend fun toggleFavorite(id: Long, current: Boolean) {
    mediaDao.setFavorite(id, !current)
  }

  suspend fun setExternalSubtitle(id: Long, subtitleUri: String?, label: String?) {
    if (id <= 0L) return
    mediaDao.setExternalSubtitle(id, subtitleUri, label)
  }

  suspend fun deleteMedia(id: Long) {
    mediaDao.deleteMediaById(id)
  }

  suspend fun createPlaylist(name: String): Long {
    return mediaDao.insertPlaylist(PlaylistEntity(name = name.trim()))
  }

  suspend fun deletePlaylist(playlistId: Long) {
    mediaDao.deletePlaylistById(playlistId)
  }

  suspend fun addMediaToPlaylist(playlistId: Long, mediaId: Long) {
    mediaDao.addMediaToPlaylist(PlaylistMediaCrossRef(playlistId = playlistId, mediaId = mediaId))
  }

  suspend fun removeMediaFromPlaylist(playlistId: Long, mediaId: Long) {
    mediaDao.removeMediaFromPlaylist(playlistId = playlistId, mediaId = mediaId)
  }

  companion object {
    private val SUPPORTED_MEDIA_EXTENSIONS =
      listOf(
        ".mp4",
        ".mkv",
        ".webm",
        ".avi",
        ".mov",
        ".m4v",
        ".3gp",
        ".ts",
        ".mts",
        ".m2ts",
        ".flv",
        ".wmv",
        ".mp3",
        ".m4a",
        ".aac",
        ".flac",
        ".wav",
        ".ogg",
        ".opus",
      )
  }
}
