package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.example.R
import com.example.data.local.AspectMode
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.viewmodel.PlaybackProgress
import com.example.ui.viewmodel.PlayerUiState
import com.example.util.formatDuration
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.StateFlow

@Composable
fun PlayerControlsOverlay(
  uiState: PlayerUiState,
  progressFlow: StateFlow<PlaybackProgress>,
  hasPipSupport: Boolean,
  zoomScale: Float,
  onResetZoom: () -> Unit,
  onBack: () -> Unit,
  onCycleDecoderMode: () -> Unit,
  onOpenAudioTracks: () -> Unit,
  onOpenSubtitles: () -> Unit,
  onOpenQueue: () -> Unit,
  onOpenEqualizer: () -> Unit,
  onOpenSleepTimer: () -> Unit,
  onOpenCodecInfo: () -> Unit,
  onEnterPip: () -> Unit,
  onPlayPrevious: () -> Unit,
  onSeekBy: (Long) -> Unit,
  onSeekTo: (Long) -> Unit,
  onScrubStateChanged: (isScrubbing: Boolean, fractionalTolerance: Double?) -> Unit,
  onTogglePlayPause: () -> Unit,
  onPlayNext: () -> Unit,
  onToggleRemainingTime: () -> Unit,
  onToggleLock: () -> Unit,
  onOpenSpeedSheet: () -> Unit,
  onCycleAspectMode: () -> Unit,
  onToggleOrientation: () -> Unit,
  onCycleRepeatMode: () -> Unit,
  onToggleBackgroundPlay: () -> Unit,
) {
  var overflowMenuOpen by remember { mutableStateOf(false) }

  Box(modifier = Modifier.fillMaxSize()) {
    // Top Cinema Gradient & Glass Controls Bar
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .align(Alignment.TopCenter)
          .background(
            Brush.verticalGradient(
              colors = listOf(Color.Black.copy(alpha = 0.88f), Color.Black.copy(alpha = 0.40f), Color.Transparent)
            )
          )
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.size(48.dp).testTag("player_back_btn"),
        ) {
          Icon(
            Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.cd_back),
            tint = Color.White,
          )
        }

        Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
          Text(
            text = uiState.currentEntry?.title ?: "Encodal Player",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          val metaParts = buildList {
            uiState.currentEntry?.formatBadge?.let { add(it) }
            if (uiState.videoResolution.isNotBlank()) add(uiState.videoResolution)
            if (uiState.videoCodec.isNotBlank()) add(uiState.videoCodec)
            if (uiState.frameRate >= 23f) {
              add(String.format(Locale.US, "%.0ffps", uiState.frameRate))
            }
            if (uiState.sleepTimerSecondsLeft > 0) {
              add("Sleep ${formatDuration(uiState.sleepTimerSecondsLeft * 1000L)}")
            }
          }
          if (metaParts.isNotEmpty()) {
            Text(
              text = metaParts.joinToString(" • "),
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.72f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        // Interactive Live Decoder Pill (HW+ / SW+ / HW)
        Box(
          modifier =
            Modifier.heightIn(min = 48.dp)
              .clip(RoundedCornerShape(14.dp))
              .clickable(onClick = onCycleDecoderMode)
              .padding(horizontal = 4.dp)
              .testTag("player_decoder_pill"),
          contentAlignment = Alignment.Center,
        ) {
          Surface(
            color = ElectricCyan.copy(alpha = 0.18f),
            shape = RoundedCornerShape(10.dp),
            modifier =
              Modifier.border(
                1.dp,
                ElectricCyan.copy(alpha = 0.55f),
                RoundedCornerShape(10.dp),
              ),
          ) {
            Text(
              text = uiState.decoderBadge,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = ElectricCyan,
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            )
          }
        }

        IconButton(
          onClick = onOpenAudioTracks,
          modifier = Modifier.size(48.dp).testTag("player_audio_btn"),
        ) {
          Icon(
            Icons.Default.Audiotrack,
            contentDescription = stringResource(R.string.cd_audio_tracks),
            tint = Color.White,
          )
        }
        IconButton(
          onClick = onOpenSubtitles,
          modifier = Modifier.size(48.dp).testTag("player_subtitles_btn"),
        ) {
          Icon(
            Icons.Default.ClosedCaption,
            contentDescription = stringResource(R.string.cd_subtitles),
            tint = if (uiState.subtitlesEnabled) ElectricCyan else Color.White,
          )
        }
        IconButton(
          onClick = onOpenQueue,
          modifier = Modifier.size(48.dp).testTag("player_queue_btn"),
        ) {
          Icon(
            Icons.AutoMirrored.Filled.QueueMusic,
            contentDescription = "Playback queue",
            tint = Color.White,
          )
        }

        Box {
          IconButton(
            onClick = { overflowMenuOpen = true },
            modifier = Modifier.size(48.dp).testTag("player_more_btn"),
          ) {
            Icon(Icons.Default.MoreVert, contentDescription = "More player tools", tint = Color.White)
          }
          DropdownMenu(
            expanded = overflowMenuOpen,
            onDismissRequest = { overflowMenuOpen = false },
          ) {
            DropdownMenuItem(
              text = { Text("Audio Equalizer") },
              leadingIcon = { Icon(Icons.Default.GraphicEq, null) },
              onClick = {
                overflowMenuOpen = false
                onOpenEqualizer()
              },
            )
            DropdownMenuItem(
              text = { Text("Sleep Timer") },
              leadingIcon = { Icon(Icons.Default.Timer, null) },
              onClick = {
                overflowMenuOpen = false
                onOpenSleepTimer()
              },
            )
            DropdownMenuItem(
              text = { Text("Stream & Codec Info") },
              leadingIcon = { Icon(Icons.Default.Info, null) },
              onClick = {
                overflowMenuOpen = false
                onOpenCodecInfo()
              },
            )
            if (hasPipSupport) {
              DropdownMenuItem(
                text = { Text("Picture-in-Picture") },
                leadingIcon = { Icon(Icons.Default.PictureInPictureAlt, null) },
                onClick = {
                  overflowMenuOpen = false
                  onEnterPip()
                },
              )
            }
          }
        }
      }
    }

    // Center Transport Cluster
    val playScale by animateFloatAsState(
      targetValue = if (uiState.isPlaying) 1.0f else 1.04f,
      animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
      label = "playButtonScale",
    )

    Row(
      modifier = Modifier.align(Alignment.Center),
      horizontalArrangement = Arrangement.spacedBy(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      TransportCircleIcon(
        icon = Icons.Default.SkipPrevious,
        contentDescription = stringResource(R.string.cd_previous),
        sizeDp = 48,
        iconSizeDp = 28,
        onClick = onPlayPrevious,
        tag = "player_prev_btn",
      )
      TransportCircleIcon(
        icon = Icons.Default.Replay10,
        contentDescription = stringResource(R.string.cd_rewind),
        sizeDp = 48,
        iconSizeDp = 26,
        onClick = { onSeekBy(-uiState.settings.doubleTapSeekSeconds * 1000L) },
        tag = "player_rewind_btn",
      )

      // Hero Play / Pause Glass Ring
      Box(
        modifier =
          Modifier.size(78.dp)
            .graphicsLayer {
              scaleX = playScale
              scaleY = playScale
            }
            .clip(CircleShape)
            .background(ElectricCyan.copy(alpha = 0.16f))
            .clickable(onClick = onTogglePlayPause)
            .testTag("player_play_pause_btn"),
        contentAlignment = Alignment.Center,
      ) {
        Surface(
          color = ElectricCyan,
          shape = CircleShape,
          modifier = Modifier.size(64.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = if (uiState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
              contentDescription = stringResource(R.string.cd_play_pause),
              tint = ObsidianBg,
              modifier = Modifier.size(36.dp),
            )
          }
        }
      }

      TransportCircleIcon(
        icon = Icons.Default.Forward10,
        contentDescription = stringResource(R.string.cd_forward),
        sizeDp = 48,
        iconSizeDp = 26,
        onClick = { onSeekBy(uiState.settings.doubleTapSeekSeconds * 1000L) },
        tag = "player_forward_btn",
      )
      TransportCircleIcon(
        icon = Icons.Default.SkipNext,
        contentDescription = stringResource(R.string.cd_next),
        sizeDp = 48,
        iconSizeDp = 28,
        onClick = onPlayNext,
        tag = "player_next_btn",
      )
    }

    // Bottom Scrubber & Quick-Action Dock
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .align(Alignment.BottomCenter)
          .background(
            Brush.verticalGradient(
              colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f), Color.Black.copy(alpha = 0.94f))
            )
          )
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(horizontal = 14.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      PlayerScrubberBar(
        progressFlow = progressFlow,
        fallbackDurationMs = uiState.durationMs,
        showRemainingTime = uiState.showRemainingTime,
        onToggleRemainingTime = onToggleRemainingTime,
        onSeekTo = onSeekTo,
        onScrubStateChanged = onScrubStateChanged,
      )

      Surface(
        color = ObsidianSurface.copy(alpha = 0.72f),
        shape = RoundedCornerShape(18.dp),
        modifier =
          Modifier.fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp)),
      ) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .padding(horizontal = 8.dp, vertical = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          CinemaQuickPill(
            icon = Icons.Default.LockOpen,
            label = "Lock",
            onClick = onToggleLock,
            tag = "mx_lock_btn",
          )
          CinemaQuickPill(
            icon = Icons.Default.Speed,
            label = String.format(Locale.US, "%.2gx", uiState.playbackSpeed),
            active = abs(uiState.playbackSpeed - 1.0f) > 0.02f,
            onClick = onOpenSpeedSheet,
            tag = "mx_speed_btn",
          )
          CinemaQuickPill(
            icon = Icons.Default.AspectRatio,
            label = uiState.aspectMode.label,
            active = uiState.aspectMode != AspectMode.FIT,
            onClick = onCycleAspectMode,
            tag = "mx_aspect_btn",
          )
          if (zoomScale > 1.03f) {
            CinemaQuickPill(
              icon = Icons.Default.ZoomOutMap,
              label = String.format(Locale.US, "%.1fx", zoomScale),
              active = true,
              onClick = onResetZoom,
              tag = "mx_reset_zoom_btn",
            )
          }
          CinemaQuickPill(
            icon = Icons.Default.ScreenRotation,
            label = if (uiState.isLandscape) "Portrait" else "Rotate",
            active = uiState.isLandscape,
            onClick = onToggleOrientation,
            tag = "mx_rotate_btn",
          )
          CinemaQuickPill(
            icon =
              if (uiState.repeatMode == Player.REPEAT_MODE_ONE) Icons.Default.RepeatOne
              else Icons.Default.Repeat,
            label =
              when (uiState.repeatMode) {
                Player.REPEAT_MODE_ONE -> "Loop 1"
                Player.REPEAT_MODE_ALL -> "Loop All"
                else -> "Loop"
              },
            active = uiState.repeatMode != Player.REPEAT_MODE_OFF,
            onClick = onCycleRepeatMode,
            tag = "mx_repeat_btn",
          )
          CinemaQuickPill(
            icon = Icons.Default.Headphones,
            label = if (uiState.backgroundPlayEnabled) "BG On" else "BG Audio",
            active = uiState.backgroundPlayEnabled,
            onClick = onToggleBackgroundPlay,
            tag = "mx_bg_audio_btn",
          )
          if (hasPipSupport) {
            CinemaQuickPill(
              icon = Icons.Default.PictureInPictureAlt,
              label = "PiP",
              onClick = onEnterPip,
              tag = "mx_pip_btn",
            )
          }
        }
      }
    }
  }
}

@Composable
private fun TransportCircleIcon(
  icon: ImageVector,
  contentDescription: String,
  sizeDp: Int,
  iconSizeDp: Int,
  onClick: () -> Unit,
  tag: String,
) {
  Surface(
    color = Color.Black.copy(alpha = 0.45f),
    shape = CircleShape,
    modifier =
      Modifier.size(sizeDp.dp)
        .clip(CircleShape)
        .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
        .clickable(onClick = onClick)
        .testTag(tag),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = Color.White,
        modifier = Modifier.size(iconSizeDp.dp),
      )
    }
  }
}

@Composable
private fun PlayerScrubberBar(
  progressFlow: StateFlow<PlaybackProgress>,
  fallbackDurationMs: Long,
  showRemainingTime: Boolean,
  onToggleRemainingTime: () -> Unit,
  onSeekTo: (Long) -> Unit,
  onScrubStateChanged: (isScrubbing: Boolean, fractionalTolerance: Double?) -> Unit,
) {
  val progress by progressFlow.collectAsStateWithLifecycle()
  val durationMs = progress.durationMs.takeIf { it > 0L } ?: fallbackDurationMs
  val safeTotalMs = durationMs.coerceAtLeast(1L)

  var isScrubbing by remember { mutableStateOf(false) }
  var scrubPositionMs by remember { mutableLongStateOf(0L) }
  var trackWidthPx by remember { mutableIntStateOf(0) }
  var dragFraction by remember { mutableFloatStateOf(0f) }

  val tolerancePx = with(LocalDensity.current) { 2.dp.toPx() }
  val displayedPos = if (isScrubbing) scrubPositionMs else progress.positionMs
  val activeFraction =
    if (isScrubbing) dragFraction
    else (displayedPos.toFloat() / safeTotalMs.toFloat()).coerceIn(0f, 1f)
  val bufferedFraction = (progress.bufferedPositionMs.toFloat() / safeTotalMs.toFloat()).coerceIn(0f, 1f)

  val thumbRadiusDp by animateDpAsState(
    targetValue = if (isScrubbing) 9.dp else 6.dp,
    animationSpec = tween(120),
    label = "thumbRadius",
  )
  val trackHeightDp by animateDpAsState(
    targetValue = if (isScrubbing) 6.dp else 4.dp,
    animationSpec = tween(120),
    label = "trackHeight",
  )

  DisposableEffect(Unit) {
    onDispose {
      if (isScrubbing) {
        onScrubStateChanged(false, null)
      }
    }
  }

  Column(modifier = Modifier.fillMaxWidth()) {
    // Floating timestamp preview bubble while scrubbing
    Box(modifier = Modifier.fillMaxWidth().height(26.dp)) {
      if (isScrubbing && trackWidthPx > 0) {
        val xOffset = ((trackWidthPx - 120) * activeFraction).roundToInt().coerceIn(0, (trackWidthPx - 120).coerceAtLeast(0))
        Surface(
          color = ElectricCyan,
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.offset { IntOffset(xOffset, 0) },
        ) {
          Text(
            text = formatDuration(displayedPos),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = ObsidianBg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }
    }

    // Interactive Scrubber Track
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(34.dp)
          .onSizeChanged { trackWidthPx = it.width }
          .pointerInput(safeTotalMs, tolerancePx) {
            detectTapGestures { offset ->
              val w = size.width.toFloat().coerceAtLeast(1f)
              val fraction = (offset.x / w).coerceIn(0f, 1f)
              val target = (fraction * safeTotalMs).toLong()
              onSeekTo(target)
            }
          }
          .pointerInput(safeTotalMs, tolerancePx) {
            detectHorizontalDragGestures(
              onDragStart = { startOffset ->
                val w = size.width.toFloat().coerceAtLeast(1f)
                val fraction = (startOffset.x / w).coerceIn(0f, 1f)
                isScrubbing = true
                dragFraction = fraction
                scrubPositionMs = (fraction * safeTotalMs).toLong()
                val tol = (tolerancePx.toDouble() / w).coerceIn(0.0, 0.1)
                onScrubStateChanged(true, tol)
              },
              onHorizontalDrag = { change, _ ->
                change.consume()
                val w = size.width.toFloat().coerceAtLeast(1f)
                val fraction = (change.position.x / w).coerceIn(0f, 1f)
                dragFraction = fraction
                scrubPositionMs = (fraction * safeTotalMs).toLong()
                onSeekTo(scrubPositionMs)
              },
              onDragEnd = {
                onSeekTo(scrubPositionMs)
                isScrubbing = false
                onScrubStateChanged(false, null)
              },
              onDragCancel = {
                isScrubbing = false
                onScrubStateChanged(false, null)
              },
            )
          }
          .testTag("player_seekbar"),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxWidth().height(24.dp)) {
        val trackHeightPx = trackHeightDp.toPx()
        val thumbRadiusPx = thumbRadiusDp.toPx()
        val cy = size.height / 2f
        val barWidth = size.width

        // Inactive Track
        drawRoundRect(
          color = Color.White.copy(alpha = 0.20f),
          topLeft = Offset(0f, cy - trackHeightPx / 2f),
          size = Size(barWidth, trackHeightPx),
          cornerRadius = CornerRadius(trackHeightPx / 2f, trackHeightPx / 2f),
        )

        // Buffered Track
        if (bufferedFraction > 0f) {
          drawRoundRect(
            color = Color.White.copy(alpha = 0.36f),
            topLeft = Offset(0f, cy - trackHeightPx / 2f),
            size = Size(barWidth * bufferedFraction, trackHeightPx),
            cornerRadius = CornerRadius(trackHeightPx / 2f, trackHeightPx / 2f),
          )
        }

        // Active Cyan Track
        val activeW = barWidth * activeFraction
        drawRoundRect(
          color = ElectricCyan,
          topLeft = Offset(0f, cy - trackHeightPx / 2f),
          size = Size(activeW, trackHeightPx),
          cornerRadius = CornerRadius(trackHeightPx / 2f, trackHeightPx / 2f),
        )

        // Thumb Glow & Core
        val thumbX = activeW.coerceIn(thumbRadiusPx, (barWidth - thumbRadiusPx).coerceAtLeast(thumbRadiusPx))
        drawCircle(
          color = ElectricCyan.copy(alpha = if (isScrubbing) 0.38f else 0.24f),
          radius = thumbRadiusPx * 1.85f,
          center = Offset(thumbX, cy),
        )
        drawCircle(
          color = Color.White,
          radius = thumbRadiusPx,
          center = Offset(thumbX, cy),
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = formatDuration(displayedPos),
        style = MaterialTheme.typography.labelMedium,
        color = Color.White.copy(alpha = 0.9f),
      )
      Box(
        modifier =
          Modifier.heightIn(min = 36.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onToggleRemainingTime)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text =
            if (showRemainingTime && durationMs > 0L) {
              "-${formatDuration((durationMs - displayedPos).coerceAtLeast(0L))}"
            } else {
              formatDuration(durationMs)
            },
          style = MaterialTheme.typography.labelMedium,
          color = Color.White.copy(alpha = 0.9f),
        )
      }
    }
  }
}

@Composable
private fun CinemaQuickPill(
  icon: ImageVector,
  label: String,
  active: Boolean = false,
  onClick: () -> Unit,
  tag: String,
) {
  Box(
    modifier =
      Modifier.heightIn(min = 48.dp)
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .testTag(tag),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      color = if (active) ElectricCyan.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.10f),
      shape = RoundedCornerShape(12.dp),
      modifier =
        Modifier.height(38.dp)
          .border(
            width = 1.dp,
            color = if (active) ElectricCyan.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.16f),
            shape = RoundedCornerShape(12.dp),
          ),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = if (active) ElectricCyan else Color.White,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          color = if (active) ElectricCyan else Color.White,
        )
      }
    }
  }
}
