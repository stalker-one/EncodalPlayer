package com.example.util

import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException

object MediaFormatHelper {
  fun inferStreamMimeType(uri: String): String {
    val cleanPath = uri.trim().substringBefore('?').substringBefore('#').lowercase()
    val fullLower = uri.trim().lowercase()
    return when {
      fullLower.startsWith("rtsp://") -> MimeTypes.APPLICATION_RTSP
      cleanPath.endsWith(".m3u8") || fullLower.contains(".m3u8") -> MimeTypes.APPLICATION_M3U8
      cleanPath.endsWith(".mpd") || fullLower.contains(".mpd") -> MimeTypes.APPLICATION_MPD
      cleanPath.endsWith(".ism") ||
        cleanPath.endsWith(".isml") ||
        cleanPath.contains(".ism/manifest") -> MimeTypes.APPLICATION_SS
      cleanPath.endsWith(".mp3") -> MimeTypes.AUDIO_MPEG
      cleanPath.endsWith(".aac") -> MimeTypes.AUDIO_AAC
      cleanPath.endsWith(".flac") -> MimeTypes.AUDIO_FLAC
      cleanPath.endsWith(".ogg") || cleanPath.endsWith(".oga") -> MimeTypes.AUDIO_OGG
      cleanPath.endsWith(".opus") -> MimeTypes.AUDIO_OPUS
      cleanPath.endsWith(".wav") -> MimeTypes.AUDIO_WAV
      cleanPath.endsWith(".m4a") -> MimeTypes.AUDIO_MP4
      else -> ""
    }
  }

  /**
   * Only returns an explicit MIME type for adaptive/streaming manifests and RTSP.
   * For progressive files and arbitrary stream URLs (MP4, MKV, TS, WebM, AVI, FLV, MOV, etc.),
   * returning null allows Media3's DefaultExtractorsFactory to sniff container headers accurately.
   */
  fun adaptiveMimeTypeOrNull(uri: String, storedMimeType: String): String? {
    val cleanPath = uri.trim().substringBefore('?').substringBefore('#').lowercase()
    val fullLower = uri.trim().lowercase()
    val storedLower = storedMimeType.trim().lowercase()
    return when {
      fullLower.startsWith("rtsp://") || storedLower == MimeTypes.APPLICATION_RTSP ->
        MimeTypes.APPLICATION_RTSP
      cleanPath.endsWith(".m3u8") ||
        fullLower.contains(".m3u8") ||
        storedLower.contains("mpegurl") -> MimeTypes.APPLICATION_M3U8
      cleanPath.endsWith(".mpd") ||
        fullLower.contains(".mpd") ||
        storedLower.contains("dash+xml") -> MimeTypes.APPLICATION_MPD
      cleanPath.endsWith(".ism") ||
        cleanPath.endsWith(".isml") ||
        cleanPath.contains(".ism/manifest") ||
        storedLower.contains("ms-sstr") -> MimeTypes.APPLICATION_SS
      else -> null
    }
  }

  fun isDecoderFailure(errorCode: Int, message: String?): Boolean {
    if (
      errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ||
        errorCode == PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED ||
        errorCode == PlaybackException.ERROR_CODE_DECODING_FAILED ||
        errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES ||
        errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED
    ) {
      return true
    }
    val upper = message?.uppercase().orEmpty()
    return upper.contains("EXCEEDS_CAPABILITIES") ||
      upper.contains("MEDIACODEC") ||
      upper.contains("NO_UNSUPPORTED_TYPE") ||
      upper.contains("DECODER")
  }

  fun friendlyPlaybackError(errorCode: Int, rawMessage: String?): String {
    val upper = rawMessage?.uppercase().orEmpty()
    return when {
      errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES ||
        upper.contains("EXCEEDS_CAPABILITIES") ->
        "This video's resolution or codec profile exceeds hardware decoder limits. Try switching to SW / FFmpeg decoding."
      errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ||
        errorCode == PlaybackException.ERROR_CODE_DECODING_FAILED ||
        errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED ->
        "Hardware decoder could not decode this format. Switching to SW / FFmpeg decoder may resolve it."
      errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
        errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
        "Network connection interrupted or timed out. Check your connection and retry."
      errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ->
        "Stream server rejected the request or link expired."
      errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
        "File or stream could not be found at this location."
      errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED ||
        errorCode == PlaybackException.ERROR_CODE_PARSING_MANIFEST_UNSUPPORTED ->
        "Unsupported container or streaming manifest format."
      !rawMessage.isNullOrBlank() -> rawMessage
      else -> "Unable to play this media stream or file."
    }
  }
}
