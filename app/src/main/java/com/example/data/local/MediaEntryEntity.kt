package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "media_entries",
  indices = [Index(value = ["uri"], unique = true)],
)
data class MediaEntryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val uri: String,
  val title: String,
  val folderName: String = "Device Media",
  val mimeType: String = "video/mp4",
  val durationMs: Long = 0L,
  val lastPositionMs: Long = 0L,
  val fileSizeBytes: Long = 0L,
  val width: Int = 0,
  val height: Int = 0,
  val isStream: Boolean = false,
  val isAudioOnly: Boolean = false,
  val isImage: Boolean = false,
  val isFavorite: Boolean = false,
  val subtitleUri: String? = null,
  val subtitleLabel: String? = null,
  val lastPlayedAt: Long = 0L,
  val addedAt: Long = System.currentTimeMillis(),
) {
  val formatBadge: String
    get() {
      val lowerUri = uri.lowercase()
      val cleanPath = lowerUri.substringBefore('?').substringBefore('#')
      return when {
        lowerUri.contains(".m3u8") || mimeType.contains("mpegurl", ignoreCase = true) -> "HLS"
        lowerUri.contains(".mpd") || mimeType.contains("dash", ignoreCase = true) -> "DASH"
        lowerUri.contains(".ism") || mimeType.contains("ms-sstr", ignoreCase = true) -> "SS"
        lowerUri.startsWith("rtsp://") -> "RTSP"
        cleanPath.endsWith(".ts") || cleanPath.endsWith(".mts") || cleanPath.endsWith(".m2ts") ||
          mimeType.contains("mp2t", ignoreCase = true) -> "TS"
        cleanPath.endsWith(".mkv") || mimeType.contains("matroska", ignoreCase = true) -> "MKV"
        cleanPath.endsWith(".webm") || mimeType.contains("webm", ignoreCase = true) -> "WEBM"
        cleanPath.endsWith(".mov") || mimeType.contains("quicktime", ignoreCase = true) -> "MOV"
        cleanPath.endsWith(".avi") || mimeType.contains("msvideo", ignoreCase = true) -> "AVI"
        cleanPath.endsWith(".flv") || mimeType.contains("flv", ignoreCase = true) -> "FLV"
        cleanPath.endsWith(".wmv") || mimeType.contains("wmv", ignoreCase = true) -> "WMV"
        cleanPath.endsWith(".flac") || mimeType.contains("flac", ignoreCase = true) -> "FLAC"
        cleanPath.endsWith(".opus") || mimeType.contains("opus", ignoreCase = true) -> "OPUS"
        cleanPath.endsWith(".ogg") || mimeType.contains("ogg", ignoreCase = true) -> "OGG"
        cleanPath.endsWith(".wav") || mimeType.contains("wav", ignoreCase = true) -> "WAV"
        cleanPath.endsWith(".ac3") || cleanPath.endsWith(".eac3") -> "AC3"
        cleanPath.endsWith(".dts") -> "DTS"
        cleanPath.endsWith(".mp3") || mimeType.contains("mpeg", ignoreCase = true) -> "MP3"
        cleanPath.endsWith(".aac") || cleanPath.endsWith(".m4a") -> "AAC"
        cleanPath.endsWith(".png") || mimeType.contains("png", ignoreCase = true) -> "PNG"
        cleanPath.endsWith(".webp") || mimeType.contains("webp", ignoreCase = true) -> "WEBP"
        cleanPath.endsWith(".gif") || mimeType.contains("gif", ignoreCase = true) -> "GIF"
        cleanPath.endsWith(".heic") || mimeType.contains("heic", ignoreCase = true) -> "HEIC"
        cleanPath.endsWith(".jpg") || cleanPath.endsWith(".jpeg") || mimeType.contains("jpeg", ignoreCase = true) -> "JPG"
        isImage -> "IMG"
        isAudioOnly -> "AUDIO"
        isStream -> "STREAM"
        else -> "MP4"
      }
    }

  val resolutionLabel: String?
    get() =
      when {
        width >= 3840 || height >= 2160 -> "4K"
        width >= 1920 || height >= 1080 -> "1080p"
        width >= 1280 || height >= 720 -> "720p"
        width > 0 && height > 0 -> "${height}p"
        else -> null
      }
}
