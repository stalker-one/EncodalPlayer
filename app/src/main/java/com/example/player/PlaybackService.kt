package com.example.player

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.EncodalApplication
import com.example.MainActivity
import com.example.data.local.DecoderMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

object PlayerSessionBridge {
  private val _audioSessionId = MutableStateFlow(0)
  val audioSessionId: StateFlow<Int> = _audioSessionId.asStateFlow()

  private val _videoDecoderName = MutableStateFlow("HW")
  val videoDecoderName: StateFlow<String> = _videoDecoderName.asStateFlow()

  private val _audioDecoderName = MutableStateFlow("")
  val audioDecoderName: StateFlow<String> = _audioDecoderName.asStateFlow()

  internal fun updateAudioSessionId(id: Int) {
    _audioSessionId.value = id
  }

  internal fun updateVideoDecoder(name: String) {
    _videoDecoderName.value = name
  }

  internal fun updateAudioDecoder(name: String) {
    _audioDecoderName.value = name
  }
}

class PlaybackService : MediaSessionService() {
  private var mediaSession: MediaSession? = null

  @OptIn(UnstableApi::class)
  override fun onCreate() {
    super.onCreate()
    // Decoder preference is read once when the playback service starts (cheap DataStore read).
    val startupSettings =
      runCatching {
          runBlocking {
            (application as EncodalApplication).container.playerPreferences.settingsFlow.first()
          }
        }
        .getOrNull()
    val decoderMode = startupSettings?.decoderMode ?: DecoderMode.HW_PLUS

    val codecSelector =
      MediaCodecSelector { mimeType, requiresSecureDecoder, requiresTunnelingDecoder ->
        val all =
          MediaCodecSelector.DEFAULT.getDecoderInfos(
            mimeType,
            requiresSecureDecoder,
            requiresTunnelingDecoder,
          )
        when (decoderMode) {
          DecoderMode.HW -> all.filter { !it.softwareOnly }.ifEmpty { all }
          DecoderMode.SW -> all.sortedBy { if (it.softwareOnly) 0 else 1 }
          DecoderMode.HW_PLUS -> all
        }
      }

    val renderersFactory =
      DefaultRenderersFactory(this)
        .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
        .setMediaCodecSelector(codecSelector)
        .setEnableDecoderFallback(true)
        // Async MediaCodec queueing keeps the playback thread free: smoother high-bitrate video.
        .forceEnableMediaCodecAsynchronousQueueing()

    // Faster start and quicker recovery after seeks, with enough buffer for network streams.
    val loadControl =
      DefaultLoadControl.Builder()
        .setBufferDurationsMs(
          /* minBufferMs = */ 15_000,
          /* maxBufferMs = */ 50_000,
          /* bufferForPlaybackMs = */ 250,
          /* bufferForPlaybackAfterRebufferMs = */ 1_000,
        )
        .setPrioritizeTimeOverSizeThresholds(true)
        .build()

    val audioAttributes =
      AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
        .build()

    val player =
      ExoPlayer.Builder(this, renderersFactory)
        .setLoadControl(loadControl)
        .setAudioAttributes(audioAttributes, true)
        .setHandleAudioBecomingNoisy(true)
        .build()
        // Snap seeks to the nearest keyframe: scrubbing and double-tap seeks respond instantly.
        .also {
          it.setSeekParameters(SeekParameters.CLOSEST_SYNC)
          it.skipSilenceEnabled = startupSettings?.skipSilence == true
        }

    PlayerSessionBridge.updateAudioSessionId(player.audioSessionId)

    player.addAnalyticsListener(
      object : AnalyticsListener {
        override fun onAudioSessionIdChanged(
          eventTime: AnalyticsListener.EventTime,
          audioSessionId: Int,
        ) {
          PlayerSessionBridge.updateAudioSessionId(audioSessionId)
        }

        override fun onVideoDecoderInitialized(
          eventTime: AnalyticsListener.EventTime,
          decoderName: String,
          initializedTimestampMs: Long,
          initializationDurationMs: Long,
        ) {
          val badge =
            if (decoderName.contains("c2.android", ignoreCase = true) ||
                decoderName.contains("OMX.google", ignoreCase = true)) {
              "SW"
            } else {
              "HW+"
            }
          PlayerSessionBridge.updateVideoDecoder(badge)
        }

        override fun onAudioDecoderInitialized(
          eventTime: AnalyticsListener.EventTime,
          decoderName: String,
          initializedTimestampMs: Long,
          initializationDurationMs: Long,
        ) {
          PlayerSessionBridge.updateAudioDecoder(decoderName)
        }
      }
    )

    val sessionActivityPendingIntent =
      PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
      )

    mediaSession =
      MediaSession.Builder(this, player)
        .setSessionActivity(sessionActivityPendingIntent)
        .build()
  }

  override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
    mediaSession

  override fun onTaskRemoved(rootIntent: Intent?) {
    val player = mediaSession?.player
    if (player == null || !player.playWhenReady || player.playbackState == Player.STATE_ENDED) {
      stopSelf()
    }
  }

  override fun onDestroy() {
    mediaSession?.run {
      player.release()
      release()
      mediaSession = null
    }
    super.onDestroy()
  }
}
