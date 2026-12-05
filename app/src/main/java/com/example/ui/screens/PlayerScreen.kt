package com.example.ui.screens

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.pm.ActivityInfo
import android.os.Build
import android.util.Rational
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.ContentFrame
import androidx.media3.ui.compose.SURFACE_TYPE_SURFACE_VIEW
import com.example.R
import com.example.data.local.AspectMode
import com.example.data.local.DecoderMode
import com.example.ui.components.AudioTracksBottomSheet
import com.example.ui.components.EqualizerBottomSheet
import com.example.ui.components.PlayerControlsOverlay
import com.example.ui.components.PlayerGestureLayer
import com.example.ui.components.QueueBottomSheet
import com.example.ui.components.SleepTimerBottomSheet
import com.example.ui.components.SpeedBottomSheet
import com.example.ui.components.SubtitlesBottomSheet
import com.example.ui.components.VideoSpecsBottomSheet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.RoseDanger
import com.example.ui.viewmodel.PlayerViewModel
import kotlinx.coroutines.delay

private enum class ActiveSheet {
  NONE,
  SPEED,
  AUDIO,
  SUBTITLES,
  EQUALIZER,
  SLEEP,
  QUEUE,
  INFO,
}

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
  viewModel: PlayerViewModel,
  onPickExternalSubtitle: () -> Unit,
  onSubtitleSizeChange: (Float) -> Unit,
  onBack: () -> Unit,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val player by viewModel.playerFlow.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val view = LocalView.current
  val activity = context as? Activity

  var activeSheet by remember { mutableStateOf(ActiveSheet.NONE) }
  var isGestureActive by remember { mutableStateOf(false) }

  // Multi-touch Pinch-to-Zoom & Pan state
  var zoomScale by remember { mutableFloatStateOf(1f) }
  var panOffset by remember { mutableStateOf(Offset.Zero) }

  // Reset zoom when switching files or aspect mode
  LaunchedEffect(uiState.currentEntry?.uri, uiState.aspectMode) {
    zoomScale = 1f
    panOffset = Offset.Zero
  }

  // Keep screen on + immersive bars + orientation handling
  DisposableEffect(activity) {
    activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    if (activity != null) {
      val controller = WindowCompat.getInsetsController(activity.window, view)
      controller.systemBarsBehavior =
        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
      controller.hide(WindowInsetsCompat.Type.systemBars())
    }
    onDispose {
      viewModel.onExitPlayerScreen()
      activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
      if (activity != null) {
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        val controller = WindowCompat.getInsetsController(activity.window, view)
        controller.show(WindowInsetsCompat.Type.systemBars())
      }
    }
  }

  LaunchedEffect(uiState.isLandscape) {
    activity?.requestedOrientation =
      if (uiState.isLandscape) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
      else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
  }

  // Auto-hide HUD after 3.5s while playing
  LaunchedEffect(uiState.showControls, uiState.isPlaying, activeSheet, isGestureActive) {
    if (uiState.showControls && uiState.isPlaying && activeSheet == ActiveSheet.NONE && !isGestureActive) {
      delay(3500L)
      viewModel.setControlsVisible(false)
    }
  }

  BackHandler {
    if (uiState.isLocked) {
      viewModel.showToast(context.getString(R.string.player_locked_hint))
    } else {
      onBack()
    }
  }

  BoxWithConstraints(
    modifier = Modifier.fillMaxSize().background(Color.Black),
  ) {
    val containerWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
    val containerHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

    // Video Surface with Aspect Ratio Modes & Smooth Pinch-to-Zoom
    val videoFrameModifier =
      when (uiState.aspectMode) {
        AspectMode.FIT,
        AspectMode.FILL,
        AspectMode.STRETCH -> Modifier.fillMaxSize()
        AspectMode.RATIO_16_9 -> Modifier.fillMaxWidth().aspectRatio(16f / 9f).align(Alignment.Center)
        AspectMode.RATIO_4_3 -> Modifier.fillMaxWidth().aspectRatio(4f / 3f).align(Alignment.Center)
      }
    val contentScale =
      when (uiState.aspectMode) {
        AspectMode.FIT -> ContentScale.Fit
        AspectMode.FILL -> ContentScale.Crop
        AspectMode.STRETCH,
        AspectMode.RATIO_16_9,
        AspectMode.RATIO_4_3 -> ContentScale.FillBounds
      }

    Box(
      modifier =
        Modifier.fillMaxSize()
          .graphicsLayer {
            scaleX = zoomScale
            scaleY = zoomScale
            translationX = panOffset.x
            translationY = panOffset.y
          },
      contentAlignment = Alignment.Center,
    ) {
      ContentFrame(
        player = player,
        modifier = videoFrameModifier,
        surfaceType = SURFACE_TYPE_SURFACE_VIEW,
        contentScale = contentScale,
        keepContentOnReset = false,
      )
    }

    // Cinema Audio-Only Stage
    if (uiState.currentEntry?.isAudioOnly == true) {
      CinemaAudioStage(
        title = uiState.currentEntry?.title ?: "",
        subtitle = listOfNotNull(
          uiState.currentEntry?.formatBadge,
          uiState.audioCodec.takeIf { it.isNotBlank() },
          uiState.currentEntry?.folderName,
        ).joinToString(" • "),
        isPlaying = uiState.isPlaying,
        modifier = Modifier.align(Alignment.Center),
      )
    }

    // Multi-touch Pinch-to-Zoom overlay (only consumes events when >= 2 fingers touch)
    Box(
      modifier =
        Modifier.fillMaxSize()
          .pointerInput(uiState.isLocked, containerWidthPx, containerHeightPx) {
            awaitEachGesture {
              awaitFirstDown(requireUnconsumed = false)
              do {
                val event = awaitPointerEvent()
                val pressedCount = event.changes.count { it.pressed }
                if (!uiState.isLocked && pressedCount >= 2) {
                  val zoomChange = event.calculateZoom()
                  val panChange = event.calculatePan()
                  if (zoomChange != 1f || panChange != Offset.Zero) {
                    val nextScale = (zoomScale * zoomChange).coerceIn(1f, 4f)
                    zoomScale = nextScale
                    if (nextScale <= 1.01f) {
                      panOffset = Offset.Zero
                    } else {
                      val maxX = (containerWidthPx * (nextScale - 1f)) * 0.5f
                      val maxY = (containerHeightPx * (nextScale - 1f)) * 0.5f
                      val nextPan = panOffset + panChange
                      panOffset =
                        Offset(
                          nextPan.x.coerceIn(-maxX, maxX),
                          nextPan.y.coerceIn(-maxY, maxY),
                        )
                    }
                    event.changes.forEach { if (it.pressed) it.consume() }
                  }
                }
              } while (event.changes.any { it.pressed })
            }
          }
    )

    // MX Gesture Touch Layer (Left: Brightness, Right: Volume, Horizontal: Seek)
    PlayerGestureLayer(
      containerWidthPx = containerWidthPx,
      containerHeightPx = containerHeightPx,
      isLocked = uiState.isLocked,
      doubleTapSeekSeconds = uiState.settings.doubleTapSeekSeconds,
      brightnessGestureEnabled = uiState.settings.brightnessGestureEnabled,
      volumeGestureEnabled = uiState.settings.volumeGestureEnabled,
      seekGestureEnabled = uiState.settings.seekGestureEnabled,
      getCurrentPositionMs = { viewModel.progressFlow.value.positionMs },
      durationMs = uiState.durationMs,
      onSingleTap = {
        if (uiState.isLocked) {
          viewModel.setControlsVisible(false)
        } else {
          viewModel.toggleControls()
        }
      },
      onSeekBy = { viewModel.seekBy(it) },
      onSeekTo = { viewModel.seekTo(it) },
      onTogglePlayPause = { viewModel.togglePlayPause() },
      onGestureActiveChanged = { isGestureActive = it },
    )

    // Crisp Cinema Subtitle Overlay
    if (uiState.subtitlesEnabled && uiState.subtitleTexts.isNotEmpty()) {
      Box(
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .padding(
              start = 24.dp,
              end = 24.dp,
              bottom = if (uiState.showControls) 156.dp else 36.dp,
            ),
      ) {
        Surface(
          color = Color.Black.copy(alpha = 0.76f),
          shape = RoundedCornerShape(10.dp),
        ) {
          Text(
            text = uiState.subtitleTexts.joinToString("\n"),
            fontSize = uiState.settings.subtitleFontSizeSp.sp,
            lineHeight = (uiState.settings.subtitleFontSizeSp + 6f).sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
          )
        }
      }
    }

    // Status Toast Pill
    AnimatedVisibility(
      visible = uiState.statusToast != null && !isGestureActive,
      enter = fadeIn(tween(150)),
      exit = fadeOut(tween(180)),
      modifier = Modifier.align(Alignment.TopCenter).padding(top = 74.dp),
    ) {
      Surface(
        color = ObsidianBg.copy(alpha = 0.86f),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.border(1.dp, ElectricCyan.copy(alpha = 0.50f), RoundedCornerShape(22.dp)),
      ) {
        Text(
          text = uiState.statusToast ?: "",
          style = MaterialTheme.typography.labelLarge,
          color = Color.White,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
      }
    }

    // Buffering Indicator
    if (uiState.isBuffering) {
      Surface(
        color = ObsidianBg.copy(alpha = 0.65f),
        shape = CircleShape,
        modifier = Modifier.align(Alignment.Center).size(64.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          CircularProgressIndicator(
            color = ElectricCyan,
            strokeWidth = 3.dp,
            modifier = Modifier.size(40.dp),
          )
        }
      }
    }

    // Redesigned Error Recovery Card
    val errMsg = uiState.errorMessage
    if (errMsg != null) {
      PlayerErrorCard(
        message = errMsg,
        rawDetails = uiState.rawErrorDetails,
        showSwFallbackButton = uiState.activeDecoderMode != DecoderMode.SW,
        onSwitchToSw = { viewModel.switchDecoderModeLive(DecoderMode.SW) },
        onRetry = { viewModel.retryCurrentMedia() },
        onBack = onBack,
        modifier = Modifier.align(Alignment.Center),
      )
    }

    // Screen Locked Floating Unlock Button
    if (uiState.isLocked) {
      Surface(
        color = ObsidianBg.copy(alpha = 0.78f),
        shape = RoundedCornerShape(24.dp),
        modifier =
          Modifier.align(Alignment.CenterStart)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
            .heightIn(min = 48.dp)
            .border(1.dp, ElectricCyan.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .clickable { viewModel.toggleLock() }
            .testTag("unlock_screen_btn"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            Icons.Default.Lock,
            contentDescription = stringResource(R.string.cd_unlock_screen),
            tint = ElectricCyan,
            modifier = Modifier.size(20.dp),
          )
          Text("Unlock", style = MaterialTheme.typography.labelLarge, color = Color.White)
        }
      }
    }

    // Cinema HUD Overlay
    AnimatedVisibility(
      visible = uiState.showControls && !uiState.isLocked,
      enter = fadeIn(tween(180)),
      exit = fadeOut(tween(200)),
      modifier = Modifier.fillMaxSize(),
    ) {
      PlayerControlsOverlay(
        uiState = uiState,
        progressFlow = viewModel.progressFlow,
        hasPipSupport = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null,
        zoomScale = zoomScale,
        onResetZoom = {
          zoomScale = 1f
          panOffset = Offset.Zero
        },
        onBack = onBack,
        onCycleDecoderMode = { viewModel.cycleDecoderMode() },
        onOpenAudioTracks = { activeSheet = ActiveSheet.AUDIO },
        onOpenSubtitles = { activeSheet = ActiveSheet.SUBTITLES },
        onOpenQueue = { activeSheet = ActiveSheet.QUEUE },
        onOpenEqualizer = { activeSheet = ActiveSheet.EQUALIZER },
        onOpenSleepTimer = { activeSheet = ActiveSheet.SLEEP },
        onOpenCodecInfo = { activeSheet = ActiveSheet.INFO },
        onEnterPip = { activity?.let { enterPip(it) } },
        onPlayPrevious = { viewModel.playPrevious() },
        onSeekBy = { viewModel.seekBy(it) },
        onSeekTo = { viewModel.seekTo(it) },
        onScrubStateChanged = { scrubbing, tol -> viewModel.setScrubbing(scrubbing, tol) },
        onTogglePlayPause = { viewModel.togglePlayPause() },
        onPlayNext = { viewModel.playNext() },
        onToggleRemainingTime = { viewModel.toggleRemainingTime() },
        onToggleLock = { viewModel.toggleLock() },
        onOpenSpeedSheet = { activeSheet = ActiveSheet.SPEED },
        onCycleAspectMode = { viewModel.cycleAspectMode() },
        onToggleOrientation = { viewModel.toggleOrientationFlag() },
        onCycleRepeatMode = { viewModel.cycleRepeatMode() },
        onToggleBackgroundPlay = { viewModel.toggleBackgroundPlay() },
      )
    }
  }

  // Modal Bottom Sheets
  when (activeSheet) {
    ActiveSheet.SPEED -> {
      SpeedBottomSheet(
        currentSpeed = uiState.playbackSpeed,
        onSelectSpeed = { viewModel.setPlaybackSpeed(it) },
        onDismiss = { activeSheet = ActiveSheet.NONE },
      )
    }
    ActiveSheet.AUDIO -> {
      AudioTracksBottomSheet(
        audioTracks = uiState.audioTracks,
        onSelectTrack = { viewModel.selectAudioTrack(it) },
        onDismiss = { activeSheet = ActiveSheet.NONE },
      )
    }
    ActiveSheet.SUBTITLES -> {
      SubtitlesBottomSheet(
        subtitleTracks = uiState.subtitleTracks,
        subtitlesEnabled = uiState.subtitlesEnabled,
        subtitleFontSizeSp = uiState.settings.subtitleFontSizeSp,
        onSelectTrack = { viewModel.selectSubtitleTrack(it) },
        onPickExternalSubtitle = onPickExternalSubtitle,
        onSubtitleSizeChange = onSubtitleSizeChange,
        onDismiss = { activeSheet = ActiveSheet.NONE },
      )
    }
    ActiveSheet.EQUALIZER -> {
      EqualizerBottomSheet(
        eqState = uiState.equalizerState,
        onToggleEnabled = { viewModel.setEqualizerEnabled(it) },
        onBandChange = { idx, level -> viewModel.setEqualizerBand(idx, level) },
        onSelectPreset = { viewModel.selectEqualizerPreset(it) },
        onDismiss = { activeSheet = ActiveSheet.NONE },
      )
    }
    ActiveSheet.SLEEP -> {
      SleepTimerBottomSheet(
        uiState = uiState,
        onStartTimer = { viewModel.startSleepTimer(it) },
        onEndOfMedia = { viewModel.setSleepAtEndOfMedia() },
        onCancelTimer = { viewModel.cancelSleepTimer() },
        onDismiss = { activeSheet = ActiveSheet.NONE },
      )
    }
    ActiveSheet.QUEUE -> {
      QueueBottomSheet(
        uiState = uiState,
        onSelectIndex = { viewModel.playQueueIndex(it) },
        onDismiss = { activeSheet = ActiveSheet.NONE },
      )
    }
    ActiveSheet.INFO -> {
      VideoSpecsBottomSheet(
        uiState = uiState,
        onDismiss = { activeSheet = ActiveSheet.NONE },
      )
    }
    ActiveSheet.NONE -> {}
  }
}

@Composable
private fun CinemaAudioStage(
  title: String,
  subtitle: String,
  isPlaying: Boolean,
  modifier: Modifier = Modifier,
) {
  val pulseTransition = rememberInfiniteTransition(label = "audioPulse")
  val pulseScale by pulseTransition.animateFloat(
    initialValue = 1.0f,
    targetValue = if (isPlaying) 1.12f else 1.0f,
    animationSpec =
      infiniteRepeatable(
        animation = tween(1400, easing = LinearEasing),
        repeatMode = RepeatMode.Reverse,
      ),
    label = "audioRingScale",
  )

  Column(
    modifier = modifier.padding(32.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Box(
        modifier =
          Modifier.size(144.dp)
            .graphicsLayer {
              scaleX = pulseScale
              scaleY = pulseScale
            }
            .clip(CircleShape)
            .background(
              Brush.radialGradient(
                colors = listOf(ElectricCyan.copy(alpha = 0.28f), Color.Transparent)
              )
            ),
      )
      Box(
        modifier =
          Modifier.size(106.dp)
            .clip(CircleShape)
            .background(ObsidianSurface)
            .border(2.dp, ElectricCyan.copy(alpha = 0.65f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Default.Audiotrack,
          contentDescription = null,
          tint = ElectricCyan,
          modifier = Modifier.size(48.dp),
        )
      }
    }
    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
      color = Color.White,
      textAlign = TextAlign.Center,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis,
    )
    if (subtitle.isNotBlank()) {
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelMedium,
        color = ElectricCyan,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun PlayerErrorCard(
  message: String,
  rawDetails: String?,
  showSwFallbackButton: Boolean,
  onSwitchToSw: () -> Unit,
  onRetry: () -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showDetails by remember { mutableStateOf(false) }

  Surface(
    color = ObsidianBg.copy(alpha = 0.94f),
    shape = RoundedCornerShape(22.dp),
    modifier =
      modifier
        .widthIn(max = 420.dp)
        .padding(24.dp)
        .border(1.dp, RoseDanger.copy(alpha = 0.7f), RoundedCornerShape(22.dp)),
  ) {
    Column(
      modifier = Modifier.padding(22.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = Icons.Default.ErrorOutline,
        contentDescription = "Playback error",
        tint = RoseDanger,
        modifier = Modifier.size(34.dp),
      )
      Text(
        text = "Playback Issue",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = Color.White,
      )
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = Color.White.copy(alpha = 0.86f),
        textAlign = TextAlign.Center,
      )

      if (!rawDetails.isNullOrBlank()) {
        TextButton(onClick = { showDetails = !showDetails }) {
          Text(
            text = if (showDetails) "Hide Technical Details" else "Technical Details",
            color = ElectricCyan,
          )
        }
        if (showDetails) {
          Text(
            text = rawDetails,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.65f),
            textAlign = TextAlign.Center,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      if (showSwFallbackButton) {
        Button(
          onClick = onSwitchToSw,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = ElectricCyan,
              contentColor = ObsidianBg,
            ),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("player_error_sw_btn"),
        ) {
          Text("Switch to SW+ (FFmpeg)", fontWeight = FontWeight.Bold)
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onRetry,
          modifier = Modifier.weight(1f).height(48.dp).testTag("player_error_retry_btn"),
        ) {
          Text("Retry", color = Color.White)
        }
        OutlinedButton(
          onClick = onBack,
          modifier = Modifier.weight(1f).height(48.dp).testTag("player_error_back_btn"),
        ) {
          Text("Back", color = Color.White)
        }
      }
    }
  }
}

private fun enterPip(activity: Activity) {
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
    val params = PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build()
    activity.enterPictureInPictureMode(params)
  }
}
