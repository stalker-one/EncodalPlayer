package com.example.ui.viewmodel

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import android.provider.OpenableColumns
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.local.AspectMode
import com.example.data.local.DecoderMode
import com.example.data.local.MediaEntryEntity
import com.example.data.local.PlayerPreferences
import com.example.data.local.PlayerSettings
import com.example.data.repository.MediaRepository
import com.example.player.EqualizerManager
import com.example.player.EqualizerUiState
import com.example.player.PlaybackService
import com.example.player.PlayerSessionBridge
import com.example.util.MediaFormatHelper
import com.example.util.formatDuration
import com.google.common.util.concurrent.ListenableFuture
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TrackOption(
  val groupIndex: Int,
  val trackIndex: Int,
  val label: String,
  val language: String?,
  val isSelected: Boolean,
  val tracksGroup: Tracks.Group,
)

data class PlaybackProgress(
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
  val bufferedPositionMs: Long = 0L,
)

data class PlayerUiState(
  val currentEntry: MediaEntryEntity? = null,
  val queue: List<MediaEntryEntity> = emptyList(),
  val currentIndex: Int = 0,
  val isPlaying: Boolean = false,
  val isBuffering: Boolean = false,
  val durationMs: Long = 0L,
  val playbackSpeed: Float = 1.0f,
  val repeatMode: Int = Player.REPEAT_MODE_OFF,
  val aspectMode: AspectMode = AspectMode.FIT,
  val isLocked: Boolean = false,
  val isLandscape: Boolean = false,
  val showControls: Boolean = true,
  val showRemainingTime: Boolean = false,
  val backgroundPlayEnabled: Boolean = false,
  val subtitleTexts: List<String> = emptyList(),
  val subtitlesEnabled: Boolean = true,
  val audioTracks: List<TrackOption> = emptyList(),
  val subtitleTracks: List<TrackOption> = emptyList(),
  val decoderBadge: String = "HW+",
  val activeDecoderMode: DecoderMode = DecoderMode.HW_PLUS,
  val videoResolution: String = "",
  val videoCodec: String = "",
  val audioCodec: String = "",
  val frameRate: Float = 0f,
  val sleepTimerMinutes: Int? = null,
  val sleepTimerSecondsLeft: Int = 0,
  val sleepAtEndOfMedia: Boolean = false,
  val equalizerState: EqualizerUiState = EqualizerUiState(),
  val settings: PlayerSettings = PlayerSettings.Default,
  val errorMessage: String? = null,
  val rawErrorDetails: String? = null,
  val isDecoderError: Boolean = false,
  val statusToast: String? = null,
)

@OptIn(UnstableApi::class)
class PlayerViewModel(
  private val application: Application,
  private val repository: MediaRepository,
  private val preferences: PlayerPreferences,
) : ViewModel() {

  private val _uiState = MutableStateFlow(PlayerUiState())
  val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

  private val _progressFlow = MutableStateFlow(PlaybackProgress())
  val progressFlow: StateFlow<PlaybackProgress> = _progressFlow.asStateFlow()

  private val _playerFlow = MutableStateFlow<Player?>(null)
  val playerFlow: StateFlow<Player?> = _playerFlow.asStateFlow()

  private var controllerFuture: ListenableFuture<MediaController>? = null
  private var controller: MediaController? = null
  private val equalizerManager = EqualizerManager()

  private var pendingLoadRequest: (() -> Unit)? = null
  private var progressJob: Job? = null
  private var sleepTimerJob: Job? = null
  private var statusToastJob: Job? = null

  private var autoSwFallbackAttemptedUri: String? = null
  private var lastPreferenceDecoderMode: DecoderMode? = null

  private val playerListener =
    object : Player.Listener {
      override fun onIsPlayingChanged(isPlaying: Boolean) {
        _uiState.update { it.copy(isPlaying = isPlaying) }
        syncProgressSnapshot()
        if (!isPlaying) persistCurrentProgress()
      }

      override fun onPlaybackStateChanged(playbackState: Int) {
        val dur = controller?.duration?.coerceAtLeast(0L) ?: _uiState.value.durationMs
        _uiState.update {
          it.copy(
            isBuffering = playbackState == Player.STATE_BUFFERING,
            durationMs = dur,
          )
        }
        syncProgressSnapshot()
        if (playbackState == Player.STATE_READY) {
          _uiState.update {
            it.copy(errorMessage = null, rawErrorDetails = null, isDecoderError = false)
          }
        }
        if (playbackState == Player.STATE_ENDED) {
          persistCurrentProgress(resetToStart = true)
          if (_uiState.value.sleepAtEndOfMedia) {
            controller?.pause()
            cancelSleepTimer()
            showToast("Sleep timer paused playback")
          }
        }
      }

      override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        val idx = controller?.currentMediaItemIndex ?: 0
        val queue = _uiState.value.queue
        val entry = queue.getOrNull(idx)
        if (entry?.uri != autoSwFallbackAttemptedUri) {
          autoSwFallbackAttemptedUri = null
        }
        val dur = controller?.duration?.coerceAtLeast(0L) ?: 0L
        _uiState.update {
          it.copy(
            currentIndex = idx,
            currentEntry = entry ?: it.currentEntry,
            durationMs = dur,
            videoResolution = "",
            videoCodec = "",
            audioCodec = "",
            frameRate = 0f,
            errorMessage = null,
            rawErrorDetails = null,
            isDecoderError = false,
          )
        }
        syncProgressSnapshot()
        if (_uiState.value.sleepAtEndOfMedia && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
          controller?.pause()
          cancelSleepTimer()
          showToast("Sleep timer paused playback")
        }
      }

      override fun onTracksChanged(tracks: Tracks) {
        parseTracks(tracks)
      }

      override fun onCues(cueGroup: CueGroup) {
        val texts = cueGroup.cues.mapNotNull { it.text?.toString()?.trim() }.filter { it.isNotEmpty() }
        _uiState.update { it.copy(subtitleTexts = texts) }
      }

      override fun onVideoSizeChanged(videoSize: VideoSize) {
        if (videoSize.width > 0 && videoSize.height > 0) {
          _uiState.update { it.copy(videoResolution = "${videoSize.width} × ${videoSize.height}") }
        }
      }

      override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
        _uiState.update { it.copy(playbackSpeed = playbackParameters.speed) }
      }

      override fun onRepeatModeChanged(repeatMode: Int) {
        _uiState.update { it.copy(repeatMode = repeatMode) }
      }

      override fun onPlayerError(error: PlaybackException) {
        val currentUri = _uiState.value.currentEntry?.uri
        val isDecoderIssue = MediaFormatHelper.isDecoderFailure(error.errorCode, error.message)
        val currentMode = PlayerSessionBridge.activeDecoderMode.value

        if (isDecoderIssue && currentMode != DecoderMode.SW && currentUri != null && autoSwFallbackAttemptedUri != currentUri) {
          autoSwFallbackAttemptedUri = currentUri
          _uiState.update {
            it.copy(
              isBuffering = true,
              errorMessage = null,
              rawErrorDetails = null,
              isDecoderError = false,
            )
          }
          PlayerSessionBridge.switchDecoderMode(DecoderMode.SW, resumePlay = true)
          showToast("Hardware limit reached • Switched to SW+ (FFmpeg)")
          return
        }

        _uiState.update {
          it.copy(
            isBuffering = false,
            errorMessage = MediaFormatHelper.friendlyPlaybackError(error.errorCode, error.message),
            rawErrorDetails = error.cause?.message ?: error.message,
            isDecoderError = isDecoderIssue,
          )
        }
      }
    }

  init {
    observePreferences()
    observeDecoderAndAudioSession()
    startProgressTicker()
  }

  private fun ensureControllerConnected() {
    if (controller != null || controllerFuture != null) return
    val sessionToken =
      SessionToken(application, ComponentName(application, PlaybackService::class.java))
    val future = MediaController.Builder(application, sessionToken).buildAsync()
    controllerFuture = future
    future.addListener(
      {
        try {
          val mc = future.get()
          controller = mc
          _playerFlow.value = mc
          mc.addListener(playerListener)
          pendingLoadRequest?.invoke()
          pendingLoadRequest = null
        } catch (e: Exception) {
          controllerFuture = null
          _uiState.update {
            it.copy(errorMessage = "Playback service unavailable: ${e.localizedMessage}")
          }
        }
      },
      ContextCompat.getMainExecutor(application),
    )
  }

  private fun observePreferences() {
    viewModelScope.launch {
      preferences.settingsFlow.collect { settings ->
        val prevMode = lastPreferenceDecoderMode
        lastPreferenceDecoderMode = settings.decoderMode
        if (prevMode != null && prevMode != settings.decoderMode) {
          PlayerSessionBridge.switchDecoderMode(settings.decoderMode, resumePlay = controller?.isPlaying == true)
        }
        _uiState.update { state ->
          state.copy(
            settings = settings,
            backgroundPlayEnabled = settings.backgroundPlayEnabled,
            aspectMode =
              if (state.currentEntry == null) settings.defaultAspectMode else state.aspectMode,
          )
        }
      }
    }
  }

  private fun observeDecoderAndAudioSession() {
    viewModelScope.launch {
      PlayerSessionBridge.videoDecoderName.collect { badge ->
        _uiState.update { it.copy(decoderBadge = badge) }
      }
    }
    viewModelScope.launch {
      PlayerSessionBridge.activeDecoderMode.collect { mode ->
        _uiState.update { it.copy(activeDecoderMode = mode) }
      }
    }
    viewModelScope.launch {
      PlayerSessionBridge.audioSessionId.collect { sessionId ->
        if (sessionId > 0) {
          val eqState = equalizerManager.attachToAudioSession(sessionId)
          _uiState.update { it.copy(equalizerState = eqState) }
        }
      }
    }
  }

  private fun syncProgressSnapshot() {
    val mc = controller ?: return
    val pos = mc.currentPosition.coerceAtLeast(0L)
    val dur = mc.duration.coerceAtLeast(0L)
    val buf = mc.bufferedPosition.coerceAtLeast(0L)
    val cur = _progressFlow.value
    if (cur.positionMs != pos || cur.durationMs != dur || cur.bufferedPositionMs != buf) {
      _progressFlow.value = PlaybackProgress(pos, dur, buf)
    }
  }

  private fun startProgressTicker() {
    progressJob?.cancel()
    progressJob =
      viewModelScope.launch {
        var tickCount = 0
        while (true) {
          val mc = controller
          if (mc == null || !mc.isPlaying) {
            delay(450L)
            continue
          }
          delay(200L)
          syncProgressSnapshot()
          tickCount++
          if (tickCount % 20 == 0 && mc.isPlaying) {
            persistCurrentProgress()
          }
        }
      }
  }

  fun loadPlayback(
    mediaId: Long,
    directUri: String?,
    titleHint: String?,
    playlistId: Long,
  ) {
    viewModelScope.launch {
      val settings = preferences.settingsFlow.first()
      val allMedia = repository.allMedia.first()
      val targetEntry =
        when {
          mediaId > 0L -> repository.getMediaById(mediaId)
          !directUri.isNullOrBlank() -> repository.ensureDirectUriEntry(directUri, titleHint)
          else -> null
        }

      if (targetEntry == null) {
        _uiState.update { it.copy(errorMessage = "Media item could not be loaded.") }
        return@launch
      }

      autoSwFallbackAttemptedUri = null

      val queueList: List<MediaEntryEntity> =
        if (playlistId > 0L) {
          val playlists = repository.playlistsWithItems.first()
          val playlistItems = playlists.firstOrNull { it.playlist.id == playlistId }?.items
          if (!playlistItems.isNullOrEmpty()) playlistItems else listOf(targetEntry)
        } else {
          val sameGroup =
            if (targetEntry.isStream) allMedia.filter { it.isStream }
            else allMedia.filter { it.folderName == targetEntry.folderName }
          if (sameGroup.any { it.id == targetEntry.id }) sameGroup else listOf(targetEntry)
        }

      val startIndex = queueList.indexOfFirst { it.id == targetEntry.id }.coerceAtLeast(0)

      _uiState.update {
        it.copy(
          queue = queueList,
          currentIndex = startIndex,
          currentEntry = targetEntry,
          aspectMode = settings.defaultAspectMode,
          playbackSpeed = settings.defaultPlaybackSpeed,
          errorMessage = null,
          rawErrorDetails = null,
          isDecoderError = false,
          videoResolution = "",
          videoCodec = "",
          audioCodec = "",
          frameRate = 0f,
          showControls = true,
        )
      }

      val applyToController = {
        val mc = controller
        if (mc != null) {
          val mediaItems = queueList.map { buildMediaItem(it) }
          val resumePos =
            if (settings.resumePlayback && targetEntry.lastPositionMs > 2000L &&
                (targetEntry.durationMs <= 0L || targetEntry.lastPositionMs < targetEntry.durationMs - 4000L)) {
              targetEntry.lastPositionMs
            } else {
              0L
            }
          _progressFlow.value =
            PlaybackProgress(
              positionMs = resumePos,
              durationMs = targetEntry.durationMs.coerceAtLeast(0L),
              bufferedPositionMs = resumePos,
            )
          mc.setMediaItems(mediaItems, startIndex, resumePos)
          mc.setPlaybackSpeed(settings.defaultPlaybackSpeed)
          mc.prepare()
          mc.play()
          if (resumePos > 0L) {
            showToast("Resumed from ${formatDuration(resumePos)}")
          }
        }
      }

      if (controller != null) {
        applyToController()
      } else {
        pendingLoadRequest = applyToController
        ensureControllerConnected()
      }
    }
  }

  private fun buildMediaItem(entry: MediaEntryEntity): MediaItem {
    val builder =
      MediaItem.Builder()
        .setMediaId(entry.id.toString())
        .setUri(Uri.parse(entry.uri))
        .setMediaMetadata(
          MediaMetadata.Builder()
            .setTitle(entry.title)
            .setAlbumTitle(entry.folderName)
            .build()
        )
    MediaFormatHelper.adaptiveMimeTypeOrNull(entry.uri, entry.mimeType)?.let { adaptiveMime ->
      builder.setMimeType(adaptiveMime)
    }
    val subUri = entry.subtitleUri
    if (!subUri.isNullOrBlank()) {
      val subMime = inferSubtitleMime(subUri, entry.subtitleLabel)
      val subConfig =
        MediaItem.SubtitleConfiguration.Builder(Uri.parse(subUri))
          .setMimeType(subMime)
          .setLabel(entry.subtitleLabel ?: "External Subtitle")
          .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
          .build()
      builder.setSubtitleConfigurations(listOf(subConfig))
    }
    return builder.build()
  }

  private fun inferSubtitleMime(uriString: String, label: String?): String {
    val target = (label ?: uriString).lowercase()
    return when {
      target.endsWith(".vtt") -> MimeTypes.TEXT_VTT
      target.endsWith(".ass") || target.endsWith(".ssa") -> MimeTypes.TEXT_SSA
      target.endsWith(".ttml") || target.endsWith(".xml") -> MimeTypes.APPLICATION_TTML
      else -> MimeTypes.APPLICATION_SUBRIP
    }
  }

  fun attachExternalSubtitle(uri: Uri) {
    val entry = _uiState.value.currentEntry ?: return
    val mc = controller ?: return
    val currentPos = mc.currentPosition
    val wasPlaying = mc.isPlaying
    val label =
      try {
        application.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
          if (it.moveToFirst()) it.getString(0) else null
        }
      } catch (_: Exception) {
        null
      } ?: "External Subtitle"

    viewModelScope.launch {
      repository.setExternalSubtitle(entry.id, uri.toString(), label)
      val updatedEntry = entry.copy(subtitleUri = uri.toString(), subtitleLabel = label)
      val updatedQueue =
        _uiState.value.queue.map { if (it.id == updatedEntry.id) updatedEntry else it }
      _uiState.update {
        it.copy(
          currentEntry = updatedEntry,
          queue = updatedQueue,
          subtitlesEnabled = true,
        )
      }
      val idx = mc.currentMediaItemIndex
      mc.replaceMediaItem(idx, buildMediaItem(updatedEntry))
      mc.seekTo(idx, currentPos)
      mc.trackSelectionParameters =
        mc.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false).build()
      if (wasPlaying) mc.play()
      showToast("Loaded subtitle: $label")
    }
  }

  private fun parseTracks(tracks: Tracks) {
    val audio = mutableListOf<TrackOption>()
    val subs = mutableListOf<TrackOption>()
    var vCodec = ""
    var aCodec = ""
    var fps = 0f

    tracks.groups.forEachIndexed { groupIdx, group ->
      when (group.type) {
        C.TRACK_TYPE_VIDEO -> {
          for (i in 0 until group.length) {
            if (group.isTrackSelected(i)) {
              val fmt = group.getTrackFormat(i)
              vCodec = fmt.sampleMimeType?.substringAfter('/')?.uppercase() ?: ""
              if (fmt.frameRate > 0f) fps = fmt.frameRate
            }
          }
        }
        C.TRACK_TYPE_AUDIO -> {
          for (i in 0 until group.length) {
            val fmt = group.getTrackFormat(i)
            val selected = group.isTrackSelected(i)
            if (selected) {
              aCodec = fmt.sampleMimeType?.substringAfter('/')?.uppercase() ?: ""
            }
            val lang = fmt.language?.uppercase()
            val channels = if (fmt.channelCount > 0) "${fmt.channelCount}ch" else ""
            val label =
              listOfNotNull(
                fmt.label ?: "Audio Track ${audio.size + 1}",
                lang,
                channels.ifBlank { null },
              ).joinToString(" • ")
            audio += TrackOption(groupIdx, i, label, fmt.language, selected, group)
          }
        }
        C.TRACK_TYPE_TEXT -> {
          for (i in 0 until group.length) {
            val fmt = group.getTrackFormat(i)
            val selected = group.isTrackSelected(i)
            val label =
              listOfNotNull(
                fmt.label ?: "Subtitle ${subs.size + 1}",
                fmt.language?.uppercase(),
              ).joinToString(" • ")
            subs += TrackOption(groupIdx, i, label, fmt.language, selected, group)
          }
        }
      }
    }

    _uiState.update {
      it.copy(
        audioTracks = audio,
        subtitleTracks = subs,
        videoCodec = vCodec.ifBlank { it.videoCodec },
        audioCodec = aCodec.ifBlank { it.audioCodec },
        frameRate = if (fps > 0f) fps else it.frameRate,
      )
    }
  }

  fun selectAudioTrack(option: TrackOption) {
    val mc = controller ?: return
    val params =
      mc.trackSelectionParameters
        .buildUpon()
        .setOverrideForType(TrackSelectionOverride(option.tracksGroup.mediaTrackGroup, option.trackIndex))
        .build()
    mc.trackSelectionParameters = params
    showToast("Audio: ${option.label}")
  }

  fun selectSubtitleTrack(option: TrackOption?) {
    val mc = controller ?: return
    if (option == null) {
      mc.trackSelectionParameters =
        mc.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build()
      _uiState.update { it.copy(subtitlesEnabled = false, subtitleTexts = emptyList()) }
      showToast("Subtitles Off")
    } else {
      mc.trackSelectionParameters =
        mc.trackSelectionParameters
          .buildUpon()
          .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
          .setOverrideForType(TrackSelectionOverride(option.tracksGroup.mediaTrackGroup, option.trackIndex))
          .build()
      _uiState.update { it.copy(subtitlesEnabled = true) }
      showToast("Subtitles: ${option.label}")
    }
  }

  fun cycleDecoderMode() {
    val current = PlayerSessionBridge.activeDecoderMode.value
    val next =
      when (current) {
        DecoderMode.HW_PLUS -> DecoderMode.SW
        DecoderMode.SW -> DecoderMode.HW
        DecoderMode.HW -> DecoderMode.HW_PLUS
      }
    switchDecoderModeLive(next)
  }

  fun switchDecoderModeLive(mode: DecoderMode) {
    _uiState.update {
      it.copy(
        isBuffering = true,
        errorMessage = null,
        rawErrorDetails = null,
        isDecoderError = false,
      )
    }
    PlayerSessionBridge.switchDecoderMode(mode, resumePlay = true)
    val label =
      when (mode) {
        DecoderMode.HW -> "HW Decoder"
        DecoderMode.HW_PLUS -> "HW+ Hybrid Decoder"
        DecoderMode.SW -> "SW+ (FFmpeg) Decoder"
      }
    showToast("Switched to $label")
  }

  fun setScrubbing(active: Boolean, fractionalTolerance: Double? = null) {
    PlayerSessionBridge.setScrubbingMode(active, fractionalTolerance)
  }

  fun togglePlayPause() {
    val mc = controller ?: return
    if (mc.isPlaying) mc.pause() else mc.play()
  }

  fun seekTo(positionMs: Long) {
    val mc = controller ?: return
    val dur = mc.duration.coerceAtLeast(0L)
    val clamped = if (dur > 0L) positionMs.coerceIn(0L, dur) else positionMs.coerceAtLeast(0L)
    mc.seekTo(clamped)
    _progressFlow.update { it.copy(positionMs = clamped) }
  }

  fun seekBy(deltaMs: Long) {
    val mc = controller ?: return
    val dur = mc.duration.coerceAtLeast(0L)
    val raw = mc.currentPosition + deltaMs
    val target = if (dur > 0L) raw.coerceIn(0L, dur) else raw.coerceAtLeast(0L)
    mc.seekTo(target)
    _progressFlow.update { it.copy(positionMs = target) }
  }

  fun playNext() {
    val mc = controller ?: return
    if (mc.hasNextMediaItem()) {
      persistCurrentProgress()
      mc.seekToNextMediaItem()
      mc.play()
    }
  }

  fun playPrevious() {
    val mc = controller ?: return
    if (mc.currentPosition > 5000L || !mc.hasPreviousMediaItem()) {
      mc.seekTo(0L)
      _progressFlow.update { it.copy(positionMs = 0L) }
    } else {
      persistCurrentProgress()
      mc.seekToPreviousMediaItem()
      mc.play()
    }
  }

  fun playQueueIndex(index: Int) {
    val mc = controller ?: return
    if (index in 0 until mc.mediaItemCount) {
      persistCurrentProgress()
      mc.seekToDefaultPosition(index)
      mc.play()
    }
  }

  fun setPlaybackSpeed(speed: Float) {
    val clamped = speed.coerceIn(0.25f, 4.0f)
    controller?.setPlaybackSpeed(clamped)
    _uiState.update { it.copy(playbackSpeed = clamped) }
    showToast(String.format(Locale.US, "Speed %.2fx", clamped))
  }

  fun cycleAspectMode() {
    val all = AspectMode.entries
    val next = all[(all.indexOf(_uiState.value.aspectMode) + 1) % all.size]
    _uiState.update { it.copy(aspectMode = next) }
    showToast("Aspect: ${next.label}")
  }

  fun cycleRepeatMode() {
    val mc = controller ?: return
    val next =
      when (mc.repeatMode) {
        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ONE
        Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_ALL
        else -> Player.REPEAT_MODE_OFF
      }
    mc.repeatMode = next
    val label =
      when (next) {
        Player.REPEAT_MODE_ONE -> "Repeat One"
        Player.REPEAT_MODE_ALL -> "Repeat All"
        else -> "Repeat Off"
      }
    showToast(label)
  }

  fun toggleLock() {
    _uiState.update {
      val locked = !it.isLocked
      it.copy(isLocked = locked, showControls = !locked)
    }
  }

  fun toggleControls() {
    _uiState.update {
      if (it.isLocked) it else it.copy(showControls = !it.showControls)
    }
  }

  fun setControlsVisible(visible: Boolean) {
    _uiState.update {
      if (it.isLocked) it else it.copy(showControls = visible)
    }
  }

  fun toggleOrientationFlag() {
    _uiState.update { it.copy(isLandscape = !it.isLandscape) }
  }

  fun toggleRemainingTime() {
    _uiState.update { it.copy(showRemainingTime = !it.showRemainingTime) }
  }

  fun toggleBackgroundPlay() {
    val next = !_uiState.value.backgroundPlayEnabled
    viewModelScope.launch { preferences.setBackgroundPlay(next) }
    _uiState.update { it.copy(backgroundPlayEnabled = next) }
    showToast(if (next) "Background Audio On" else "Background Audio Off")
  }

  fun startSleepTimer(minutes: Int) {
    sleepTimerJob?.cancel()
    _uiState.update {
      it.copy(
        sleepTimerMinutes = minutes,
        sleepTimerSecondsLeft = minutes * 60,
        sleepAtEndOfMedia = false,
      )
    }
    showToast("Sleep timer: $minutes min")
    sleepTimerJob =
      viewModelScope.launch {
        while (_uiState.value.sleepTimerSecondsLeft > 0) {
          delay(1000L)
          _uiState.update {
            it.copy(sleepTimerSecondsLeft = (it.sleepTimerSecondsLeft - 1).coerceAtLeast(0))
          }
        }
        controller?.pause()
        _uiState.update { it.copy(sleepTimerMinutes = null, sleepTimerSecondsLeft = 0) }
        showToast("Sleep timer paused playback")
      }
  }

  fun setSleepAtEndOfMedia() {
    sleepTimerJob?.cancel()
    _uiState.update {
      it.copy(sleepTimerMinutes = null, sleepTimerSecondsLeft = 0, sleepAtEndOfMedia = true)
    }
    showToast("Will pause after current video")
  }

  fun cancelSleepTimer() {
    sleepTimerJob?.cancel()
    _uiState.update {
      it.copy(sleepTimerMinutes = null, sleepTimerSecondsLeft = 0, sleepAtEndOfMedia = false)
    }
  }

  fun setEqualizerEnabled(enabled: Boolean) {
    _uiState.update { it.copy(equalizerState = equalizerManager.setEnabled(enabled)) }
  }

  fun setEqualizerBand(bandIndex: Int, levelMb: Int) {
    _uiState.update { it.copy(equalizerState = equalizerManager.setBandLevel(bandIndex, levelMb)) }
  }

  fun selectEqualizerPreset(index: Int) {
    _uiState.update { it.copy(equalizerState = equalizerManager.selectPreset(index)) }
  }

  fun retryCurrentMedia() {
    val mc = controller ?: return
    _uiState.update {
      it.copy(errorMessage = null, rawErrorDetails = null, isDecoderError = false)
    }
    mc.prepare()
    mc.play()
  }

  fun showToast(text: String) {
    statusToastJob?.cancel()
    _uiState.update { it.copy(statusToast = text) }
    statusToastJob =
      viewModelScope.launch {
        delay(1800L)
        _uiState.update { it.copy(statusToast = null) }
      }
  }

  fun persistCurrentProgress(resetToStart: Boolean = false) {
    val entry = _uiState.value.currentEntry ?: return
    val mc = controller ?: return
    val pos = if (resetToStart) 0L else mc.currentPosition.coerceAtLeast(0L)
    val dur = mc.duration.coerceAtLeast(entry.durationMs)
    viewModelScope.launch { repository.updatePlaybackProgress(entry.id, pos, dur) }
  }

  fun onExitPlayerScreen() {
    persistCurrentProgress()
    if (!_uiState.value.backgroundPlayEnabled) {
      controller?.pause()
    }
  }

  override fun onCleared() {
    progressJob?.cancel()
    sleepTimerJob?.cancel()
    statusToastJob?.cancel()
    persistCurrentProgress()
    if (!_uiState.value.backgroundPlayEnabled) {
      controller?.pause()
    }
    controller?.removeListener(playerListener)
    controllerFuture?.let { MediaController.releaseFuture(it) }
    equalizerManager.release()
    super.onCleared()
  }

  class Factory(
    private val application: Application,
    private val repository: MediaRepository,
    private val preferences: PlayerPreferences,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return PlayerViewModel(application, repository, preferences) as T
    }
  }
}
