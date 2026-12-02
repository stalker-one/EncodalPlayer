package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ThumbnailHelper {
  suspend fun getOrCreateVideoThumbnail(
    context: Context,
    uriString: String,
    isStream: Boolean,
    isAudioOnly: Boolean,
  ): Bitmap? =
    withContext(Dispatchers.IO) {
      if (isStream || isAudioOnly) return@withContext null
      val thumbDir = File(context.cacheDir, "video_thumbs").apply { mkdirs() }
      val key = sha256(uriString)
      val thumbFile = File(thumbDir, "$key.jpg")
      if (thumbFile.exists() && thumbFile.length() > 0L) {
        return@withContext BitmapFactory.decodeFile(thumbFile.absolutePath)
      }

      val retriever = MediaMetadataRetriever()
      try {
        retriever.setDataSource(context, Uri.parse(uriString))
        val durationStr =
          retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
        val durationMs = durationStr?.toLongOrNull() ?: 0L
        val targetUs = if (durationMs > 4000L) 2_000_000L else (durationMs * 1000L) / 3L
        val bitmap =
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            retriever.getScaledFrameAtTime(
              targetUs,
              MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
              480,
              270,
            )
          } else {
            @Suppress("DEPRECATION")
            retriever.getFrameAtTime(targetUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
          }
        if (bitmap != null) {
          FileOutputStream(thumbFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
          }
        }
        bitmap
      } catch (_: Exception) {
        null
      } finally {
        try {
          retriever.release()
        } catch (_: Exception) {}
      }
    }

  private fun sha256(input: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
    return digest.joinToString("") { "%02x".format(it) }
  }
}
