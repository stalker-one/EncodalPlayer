package com.example.player

import android.app.PendingIntent
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.ts.DefaultTsPayloadReaderFactory
import androidx.media3.extractor.ts.TsExtractor
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.EncodalApplication
import com.example.MainActivity
import com.example.data.local.DecoderMode
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.NextRenderersFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

object PlayerSessionBridge {
  private val _audioSessionId = MutableStateFlow(0)
  val audioSessionId: StateFlow<Int> = _audioSessionId.asStateFlow()

  private val _videoDecoderName = MutableStateFlow("HW+")
  val videoDecoderName: StateFlow<String> = _videoDecoderName.asStateFlow()

  private val _audioDecoderName = MutableStateFlow("")
  val audioDecoderName: StateFlow<String> = _audioDecoderName.asStateFlow()

  private val _activeDecoderMode = MutableStateFlow(DecoderMode.HW_PLUS)
  val activeDecoderMode: StateFlow<DecoderMode> = _activeDecoderMode.asStateFlow()

  @Volatile
  private var onSwitchDecoderMode: ((DecoderMode, Boolean) -> Unit)? = null

  @Volatile
  private var onSetScrubbingMode: ((Boolean, Double?) -> Unit)? = null

  internal fun registerServiceCallbacks(
    switchDecoder: (DecoderMode, Boolean) -> Unit,
    setScrubbing: (Boolean, Double?) -> Unit,
  ) {
    onSwitchDecoderMode = switchDecoder
    onSetScrubbingMode = setScrubbing
  }

  internal fun unregisterServiceCallbacks() {
    onSwitchDecoderMode = null
    onSetScrubbingMode = null
  }

  fun switchDecoderMode(mode: DecoderMode, resumePlay: Boolean = true) {
    _activeDecoderMode.value = mode
    onSwitchDecoderMode?.invoke(mode, resumePlay)
  }

  fun setScrubbingMode(enabled: Boolean, fractionalTolerance: Double? = null) {
    onSetScrubbingMode?.invoke(enabled, fractionalTolerance)
  }

  internal fun updateAudioSessionId(id: Int) {
    _audioSessionId.value = id
  }

  internal fun updateVideoDecoder(name: String) {
    _videoDecoderName.value = name
  }

  internal fun updateAudioDecoder(name: String) {
    _audioDecoderName.value = name
  }

  internal fun updateActiveDecoderMode(mode: DecoderMode) {
    _activeDecoderMode.value = mode
  }
}

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
  private val mainHandler = Handler(Looper.getMainLooper())
  private var mediaSession: MediaSession? = null
  private var currentPlayer: ExoPlayer? = null
  private var currentDecoderMode: DecoderMode = DecoderMode.HW_PLUS

  override fun onCreate() {
    super.onCreate()
    val savedMode =
      runCatching {
          runBlocking {
            (application as EncodalApplication)
              .container
              .playerPreferences
              .settingsFlow
              .first()
              .decoderMode
          }
        }
        .getOrDefault(DecoderMode.HW_PLUS)

    currentDecoderMode = savedMode
    PlayerSessionBridge.updateActiveDecoderMode(savedMode)

    val player = createConfiguredPlayer(savedMode)
    currentPlayer = player
    PlayerSessionBridge.updateAudioSessionId(player.audioSessionId)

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

    PlayerSessionBridge.registerServiceCallbacks(
      switchDecoder = { mode, resumePlay ->
        mainHandler.post { hotSwapDecoderMode(mode, resumePlay) }
      },
      setScrubbing = { enabled, fractionalTolerance ->
        mainHandler.post {
          val exo = currentPlayer ?: return@post
          if (fractionalTolerance != null) {
            exo.scrubbingModeParameters =
              exo.scrubbingModeParameters
                .buildUpon()
                .setFractionalSeekTolerance(fractionalTolerance, fractionalTolerance)
                .build()
          }
          if (exo.isScrubbingModeEnabled != enabled) {
            exo.isScrubbingModeEnabled = enabled
          }
        }
      },
    )
  }

  private fun hotSwapDecoderMode(targetMode: DecoderMode, resumePlay: Boolean) {
    val session = mediaSession ?: return
    val oldPlayer = currentPlayer
    if (oldPlayer != null && currentDecoderMode == targetMode && oldPlayer.playerError == null) {
      return
    }

    currentDecoderMode = targetMode
    PlayerSessionBridge.updateActiveDecoderMode(targetMode)
    PlayerSessionBridge.updateVideoDecoder(defaultBadgeForMode(targetMode))

    val itemCount = oldPlayer?.mediaItemCount ?: 0
    val items =
      if (itemCount > 0 && oldPlayer != null) {
        (0 until itemCount).map { oldPlayer.getMediaItemAt(it) }
      } else {
        emptyList()
      }
    val currentIndex = oldPlayer?.currentMediaItemIndex?.coerceAtLeast(0) ?: 0
    val currentPos = oldPlayer?.currentPosition?.coerceAtLeast(0L) ?: 0L
    val playbackParams = oldPlayer?.playbackParameters
    val repeatMode = oldPlayer?.repeatMode ?: Player.REPEAT_MODE_OFF
    val trackParams = oldPlayer?.trackSelectionParameters
    val shouldPlay = resumePlay || (oldPlayer?.playWhenReady == true)

    val newPlayer = createConfiguredPlayer(targetMode)
    if (playbackParams != null) {
      newPlayer.playbackParameters = playbackParams
    }
    newPlayer.repeatMode = repeatMode
    if (trackParams is DefaultTrackSelector.Parameters) {
      newPlayer.trackSelectionParameters =
        trackParams
          .buildUpon()
          .setExceedVideoConstraintsIfNecessary(true)
          .setExceedAudioConstraintsIfNecessary(true)
          .setExceedRendererCapabilitiesIfNecessary(true)
          .setTunnelingEnabled(false)
          .build()
    } else if (trackParams != null) {
      newPlayer.trackSelectionParameters = trackParams
    }

    currentPlayer = newPlayer
    session.player = newPlayer
    oldPlayer?.release()

    if (items.isNotEmpty()) {
      newPlayer.setMediaItems(items, currentIndex.coerceIn(0, items.lastIndex), currentPos)
      newPlayer.playWhenReady = shouldPlay
      newPlayer.prepare()
    }
    PlayerSessionBridge.updateAudioSessionId(newPlayer.audioSessionId)
  }

  private fun createConfiguredPlayer(decoderMode: DecoderMode): ExoPlayer {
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
          DecoderMode.HW_PLUS -> all.sortedBy { if (it.softwareOnly) 1 else 0 }
        }
      }

    val extensionMode =
      when (decoderMode) {
        DecoderMode.HW -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF
        DecoderMode.HW_PLUS -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
        DecoderMode.SW -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
      }

    val renderersFactory =
      NextRenderersFactory(this)
        .setExtensionRendererMode(extensionMode)
        .setMediaCodecSelector(codecSelector)
        .setEnableDecoderFallback(true)
        .setAllowedVideoJoiningTimeMs(5_000L)
        .forceEnableMediaCodecAsynchronousQueueing()

    val trackSelector = DefaultTrackSelector(this)
    trackSelector.parameters =
      trackSelector
        .buildUponParameters()
        .setExceedVideoConstraintsIfNecessary(true)
        .setExceedAudioConstraintsIfNecessary(true)
        .setExceedRendererCapabilitiesIfNecessary(true)
        .setAllowVideoNonSeamlessAdaptiveness(true)
        .setAllowVideoMixedMimeTypeAdaptiveness(true)
        .setAllowAudioMixedMimeTypeAdaptiveness(true)
        .setAllowAudioMixedChannelCountAdaptiveness(true)
        .setAllowAudioMixedSampleRateAdaptiveness(true)
        .setAllowAudioMixedDecoderSupportAdaptiveness(true)
        .setAllowInvalidateSelectionsOnRendererCapabilitiesChange(true)
        .setTunnelingEnabled(false)
        .build()

    val httpDataSourceFactory =
      DefaultHttpDataSource.Factory()
        .setAllowCrossProtocolRedirects(true)
        .setConnectTimeoutMs(15_000)
        .setReadTimeoutMs(15_000)
        .setUserAgent("Mozilla/5.0 (Linux; Android 14) EncodalPlayer/1.0")

    val dataSourceFactory = DefaultDataSource.Factory(this, httpDataSourceFactory)

    val extractorsFactory =
      DefaultExtractorsFactory()
        .setConstantBitrateSeekingEnabled(true)
        .setTsExtractorFlags(
          DefaultTsPayloadReaderFactory.FLAG_ALLOW_NON_IDR_KEYFRAMES or
            DefaultTsPayloadReaderFactory.FLAG_DETECT_ACCESS_UNITS
        )
        .setTsExtractorTimestampSearchBytes(TsExtractor.DEFAULT_TIMESTAMP_SEARCH_BYTES * 4)

    val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory, extractorsFactory)

    val loadControl =
      DefaultLoadControl.Builder()
        .setBufferDurationsMs(
          /* minBufferMs = */ 15_000,
          /* maxBufferMs = */ 60_000,
          /* bufferForPlaybackMs = */ 250,
          /* bufferForPlaybackAfterRebufferMs = */ 1_000,
        )
        .setBackBuffer(/* backBufferDurationMs = */ 10_000, /* retainBackBufferFromKeyframe = */ false)
        .setPrioritizeTimeOverSizeThresholds(true)
        .build()

    val audioAttributes =
      AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
        .build()

    val player =
      ExoPlayer.Builder(this, renderersFactory)
        .setTrackSelector(trackSelector)
        .setMediaSourceFactory(mediaSourceFactory)
        .setLoadControl(loadControl)
        .setAudioAttributes(audioAttributes, true)
        .setHandleAudioBecomingNoisy(true)
        .setWakeMode(C.WAKE_MODE_NETWORK)
        .build()

    PlayerSessionBridge.updateVideoDecoder(defaultBadgeForMode(decoderMode))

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
            when {
              decoderName.contains("ffmpeg", ignoreCase = true) ||
                decoderName.contains("dav1d", ignoreCase = true) ||
                decoderName.contains("libvpx", ignoreCase = true) -> "SW+"
              decoderName.contains("c2.android", ignoreCase = true) ||
                decoderName.contains("OMX.google", ignoreCase = true) -> "SW"
              decoderMode == DecoderMode.HW -> "HW"
              else -> "HW+"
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

    return player
  }

  private fun defaultBadgeForMode(mode: DecoderMode): String =
    when (mode) {
      DecoderMode.HW -> "HW"
      DecoderMode.HW_PLUS -> "HW+"
      DecoderMode.SW -> "SW+"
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
    PlayerSessionBridge.unregisterServiceCallbacks()
    mediaSession?.run {
      player.release()
      release()
      mediaSession = null
    }
    currentPlayer = null
    super.onDestroy()
  }
}
