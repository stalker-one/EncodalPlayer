package com.example

import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import com.example.data.local.MediaEntryEntity
import com.example.ui.components.PlayerGestureMath
import com.example.ui.components.PlayerGestureMode
import com.example.util.GitHubUpdateChecker
import com.example.util.MediaFormatHelper
import com.example.util.formatDuration
import com.example.util.formatFileSize
import com.example.util.formatSignedDelta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaModelTest {
  @Test
  fun `formatDuration formats minutes and hours properly`() {
    assertEquals("00:00", formatDuration(0L))
    assertEquals("01:05", formatDuration(65_000L))
    assertEquals("1:01:01", formatDuration(3_661_000L))
  }

  @Test
  fun `formatSignedDelta includes sign`() {
    assertEquals("+00:10", formatSignedDelta(10_000L))
    assertEquals("-00:15", formatSignedDelta(-15_000L))
  }

  @Test
  fun `formatFileSize formats MB and GB`() {
    assertEquals("512 B", formatFileSize(512L))
    assertEquals("2.0 MB", formatFileSize(2L * 1024L * 1024L))
  }

  @Test
  fun `media entry infers format and resolution badges including TS and 4K`() {
    val hls = MediaEntryEntity(uri = "https://cdn.example.com/live/master.m3u8", title = "Live", width = 1920, height = 1080)
    assertEquals("HLS", hls.formatBadge)
    assertEquals("1080p", hls.resolutionLabel)

    val mkv4k = MediaEntryEntity(uri = "content://media/video/movie.mkv", title = "Movie", width = 3840, height = 2160)
    assertEquals("MKV", mkv4k.formatBadge)
    assertEquals("4K", mkv4k.resolutionLabel)

    val tsPortrait4k = MediaEntryEntity(uri = "content://media/video/clip.ts", title = "Clip", mimeType = "video/mp2t", width = 2160, height = 3840)
    assertEquals("TS", tsPortrait4k.formatBadge)
    assertEquals("4K", tsPortrait4k.resolutionLabel)
  }

  @Test
  fun `parseBuildNumber extracts trailing build number from release tag`() {
    assertEquals(12, GitHubUpdateChecker.parseBuildNumber("v1.0-build-12"))
    assertEquals(5, GitHubUpdateChecker.parseBuildNumber("v1.0.5"))
    assertEquals(null, GitHubUpdateChecker.parseBuildNumber("latest"))
  }

  @Test
  fun `MediaFormatHelper infers adaptive mime types without breaking progressive sniffing`() {
    assertEquals(MimeTypes.APPLICATION_M3U8, MediaFormatHelper.inferStreamMimeType("https://cdn.example.com/live/master.m3u8?token=1"))
    assertEquals(MimeTypes.APPLICATION_MPD, MediaFormatHelper.inferStreamMimeType("https://cdn.example.com/manifest.mpd"))
    assertEquals(MimeTypes.APPLICATION_SS, MediaFormatHelper.inferStreamMimeType("https://cdn.example.com/video.ism/Manifest"))
    assertEquals(MimeTypes.APPLICATION_RTSP, MediaFormatHelper.inferStreamMimeType("rtsp://cam.example.com:554/stream"))
    assertEquals("", MediaFormatHelper.inferStreamMimeType("https://cdn.example.com/movie.mkv"))
    assertEquals("", MediaFormatHelper.inferStreamMimeType("https://cdn.example.com/video.ts"))

    assertEquals(MimeTypes.APPLICATION_M3U8, MediaFormatHelper.adaptiveMimeTypeOrNull("https://cdn.example.com/live.m3u8", ""))
    assertNull(MediaFormatHelper.adaptiveMimeTypeOrNull("https://cdn.example.com/clip.ts", "video/mp2t"))
    assertNull(MediaFormatHelper.adaptiveMimeTypeOrNull("content://media/external/video/12", "video/mp4"))
  }

  @Test
  fun `MediaFormatHelper detects capability and codec errors for SW fallback`() {
    assertTrue(
      MediaFormatHelper.isDecoderFailure(
        PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
        "MediaCodecVideoRenderer error, format_supported=NO_EXCEEDS_CAPABILITIES",
      )
    )
    assertTrue(
      MediaFormatHelper.isDecoderFailure(
        PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
        null,
      )
    )
    assertFalse(
      MediaFormatHelper.isDecoderFailure(
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
        "SocketTimeoutException",
      )
    )
  }

  @Test
  fun `PlayerGestureMath classifies left brightness right volume and horizontal seek`() {
    assertEquals(
      PlayerGestureMode.BRIGHTNESS,
      PlayerGestureMath.classifyDragGesture(
        totalDragX = 4f,
        totalDragY = -45f,
        startX = 120f,
        containerWidthPx = 1080f,
        brightnessEnabled = true,
        volumeEnabled = true,
        seekEnabled = true,
      ),
    )
    assertEquals(
      PlayerGestureMode.VOLUME,
      PlayerGestureMath.classifyDragGesture(
        totalDragX = 4f,
        totalDragY = -45f,
        startX = 900f,
        containerWidthPx = 1080f,
        brightnessEnabled = true,
        volumeEnabled = true,
        seekEnabled = true,
      ),
    )
    assertEquals(
      PlayerGestureMode.SEEK,
      PlayerGestureMath.classifyDragGesture(
        totalDragX = 60f,
        totalDragY = 10f,
        startX = 500f,
        containerWidthPx = 1080f,
        brightnessEnabled = true,
        volumeEnabled = true,
        seekEnabled = true,
      ),
    )
  }
}
