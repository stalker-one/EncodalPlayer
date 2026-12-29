package com.example.ui.screens

import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.roundToInt
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import android.app.Activity
import android.app.PictureInPictureParams
import android.content.pm.ActivityInfo
import kotlinx.coroutines.launch
import android.os.Build
import android.util.Rational
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import com.example.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.ContentFrame
import androidx.media3.ui.compose.SURFACE_TYPE_SURFACE_VIEW
import com.example.R
import com.example.data.local.AspectMode
import com.example.ui.components.AudioTracksBottomSheet
import com.example.ui.components.EqualizerBottomSheet
import com.example.ui.components.PlayerGestureLayer
import com.example.ui.components.QueueBottomSheet
import com.example.ui.components.SleepTimerBottomSheet
import com.example.ui.components.SpeedBottomSheet
import com.example.ui.components.SubtitlesBottomSheet
import com.example.ui.components.VideoSpecsBottomSheet
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.viewmodel.PlayerViewModel
import com.example.util.formatDuration
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.delay

internal enum class ActiveSheet {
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
  onMoreActions: (com.example.data.local.MediaEntryEntity) -> Unit = {},
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val player by viewModel.playerFlow.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val view = LocalView.current
  val activity = context as? Activity

  var activeSheet by remember { mutableStateOf(ActiveSheet.NONE) }
  var inPip by remember { mutableStateOf(false) }
  DisposableEffect(activity) {
    val host = activity as? androidx.activity.ComponentActivity
    val listener = androidx.core.util.Consumer<androidx.core.app.PictureInPictureModeChangedInfo> {
      inPip = it.isInPictureInPictureMode
    }
    host?.addOnPictureInPictureModeChangedListener(listener)
    onDispose { host?.removeOnPictureInPictureModeChangedListener(listener) }
  }
  var overflowMenuOpen by remember { mutableStateOf(false) }
  var isGestureActive by remember { mutableStateOf(false) }

  // Slider scrubbing state
  var isScrubbing by remember { mutableStateOf(false) }
  var scrubPositionMs by remember { mutableLongStateOf(0L) }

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
        // The rest of the app is portrait-only; only the player may rotate.
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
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
  LaunchedEffect(uiState.showControls, uiState.isPlaying, activeSheet, isScrubbing) {
    if (uiState.showControls && uiState.isPlaying && activeSheet == ActiveSheet.NONE && !isScrubbing) {
      delay(3500L)
      viewModel.setControlsVisible(false)
    }
  }

  // Rotate to portrait first, then leave, so the list never appears sideways.
  val leaveScope = androidx.compose.runtime.rememberCoroutineScope()
  val leave: () -> Unit = {
    val isLand = activity?.resources?.configuration?.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    if (isLand && activity != null) {
      activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
      leaveScope.launch {
        kotlinx.coroutines.delay(450L)
        onBack()
      }
    } else {
      onBack()
    }
  }

  BackHandler {
    if (uiState.isLocked) {
      viewModel.showToast(context.getString(R.string.player_locked_hint))
    } else {
      leave()
    }
  }

  BoxWithConstraints(
    modifier = Modifier.fillMaxSize().background(Color.Black),
  ) {
    val containerWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
    val containerHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

    // Video Surface with MX Aspect Ratio Modes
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

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      ContentFrame(
        player = player,
        modifier = videoFrameModifier,
        surfaceType = SURFACE_TYPE_SURFACE_VIEW,
        contentScale = contentScale,
        keepContentOnReset = false,
      )
    }

    // Audio-only artwork visualization fallback when playing MP3/AAC/FLAC
    if (uiState.currentEntry?.isAudioOnly == true) {
      Column(
        modifier = Modifier.align(Alignment.Center).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier.size(110.dp)
              .clip(CircleShape)
              .background(ElectricCyan.copy(alpha = 0.14f))
              .border(2.dp, ElectricCyan.copy(alpha = 0.45f), CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.Audiotrack,
            contentDescription = null,
            tint = ElectricCyan,
            modifier = Modifier.size(52.dp),
          )
        }
        Text(
          text = uiState.currentEntry?.title ?: "",
          style = MaterialTheme.typography.titleLarge,
          color = Color.White,
          textAlign = TextAlign.Center,
        )
      }
    }

    // MX Gesture Touch Layer (Left: Brightness, Right: Volume, Horizontal: Seek)
    PlayerGestureLayer(
      containerWidthPx = containerWidthPx,
      containerHeightPx = containerHeightPx,
      isLocked = uiState.isLocked,
      doubleTapSeekSeconds = uiState.settings.doubleTapSeekSeconds,
      brightnessGestureEnabled = uiState.settings.brightnessGestureEnabled,
      volumeGestureEnabled = uiState.settings.volumeGestureEnabled,
      seekGestureEnabled = uiState.settings.seekGestureEnabled,
      currentPositionProvider = { viewModel.positionFlow.value.positionMs },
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
      onHoldSpeedChanged = { viewModel.setHoldSpeed(it) },
    )

    // Custom Compose Subtitle Overlay
    if (uiState.subtitlesEnabled && uiState.subtitleTexts.isNotEmpty()) {
      Box(
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .padding(
              start = 24.dp,
              end = 24.dp,
              bottom = if (uiState.showControls) 140.dp else 32.dp,
            ),
      ) {
        Surface(
          color = Color.Black.copy(alpha = uiState.settings.subtitleBackdropAlpha),
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = uiState.subtitleTexts.joinToString("\n"),
            fontSize = uiState.settings.subtitleFontSizeSp.sp,
            lineHeight = (uiState.settings.subtitleFontSizeSp + 6f).sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(uiState.settings.subtitleTextColor.toInt()),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
      }
    }

    // Status Toast Pill
    AnimatedVisibility(
      visible = uiState.statusToast != null && !isGestureActive,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.TopCenter).padding(top = 72.dp),
    ) {
      Surface(
        color = Color.Black.copy(alpha = 0.8f),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.border(1.dp, ElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(20.dp)),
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
      CircularProgressIndicator(
        color = ElectricCyan,
        modifier = Modifier.align(Alignment.Center).size(52.dp),
      )
    }

    if (uiState.audioBlocked && !uiState.repairing) {
      Surface(
        color = ObsidianBg.copy(alpha = 0.85f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.align(Alignment.TopCenter).padding(top = 96.dp),
      ) {
        Row(
          modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("No sound for this file", style = MaterialTheme.typography.labelMedium, color = Color.White)
          androidx.compose.material3.TextButton(onClick = { viewModel.repairAndPlay() }) {
            Text("Fix sound", color = ElectricCyan)
          }
        }
      }
    }

    // Stalled / repairing card
    if (uiState.repairing) {
      Surface(
        color = ObsidianBg.copy(alpha = 0.94f),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.align(Alignment.Center).padding(24.dp),
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text("Repairing file for playback…", style = MaterialTheme.typography.titleMedium, color = Color.White)
          androidx.compose.material3.LinearProgressIndicator(progress = { uiState.repairProgress })
          Text("${(uiState.repairProgress * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
        }
      }
    } else if (uiState.stalled && uiState.errorMessage == null) {
      Surface(
        color = ObsidianBg.copy(alpha = 0.94f),
        shape = RoundedCornerShape(18.dp),
        modifier =
          Modifier.align(Alignment.Center).padding(24.dp)
            .border(1.dp, ElectricCyan, RoundedCornerShape(18.dp)),
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text("This video is not starting", style = MaterialTheme.typography.titleMedium, color = Color.White)
          Text(
            "The file may have a broken structure. Repair makes a clean copy and plays it.",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
          )
          Text(uiState.stallInfo, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f))
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
              onClick = { viewModel.repairAndPlay() },
              colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
            ) { Text("Repair & play", fontWeight = FontWeight.Bold) }
            androidx.compose.material3.OutlinedButton(
              onClick = { viewModel.switchDecoder(com.example.data.local.DecoderMode.SW) },
            ) { Text("Try SW", color = Color.White) }
          }
        }
      }
    }

    // Error Card
    if (uiState.errorMessage != null) {
      Surface(
        color = ObsidianBg.copy(alpha = 0.94f),
        shape = RoundedCornerShape(18.dp),
        modifier =
          Modifier.align(Alignment.Center)
            .padding(24.dp)
            .border(1.dp, MaterialTheme.colorScheme.error, RoundedCornerShape(18.dp)),
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text("Playback Error", style = MaterialTheme.typography.titleMedium, color = Color.White)
          Text(
            text = uiState.errorMessage ?: "",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
              onClick = { viewModel.retryCurrentMedia() },
              colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
            ) {
              Text("Retry", fontWeight = FontWeight.Bold)
            }
            Button(onClick = onBack) { Text("Back") }
          }
          androidx.compose.material3.OutlinedButton(onClick = { viewModel.repairAndPlay() }) {
            Text("Repair & play", color = Color.White)
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            androidx.compose.material3.OutlinedButton(
              onClick = { viewModel.switchDecoder(com.example.data.local.DecoderMode.SW) },
            ) { Text("Try SW", color = Color.White) }
            androidx.compose.material3.OutlinedButton(
              onClick = { viewModel.switchDecoder(com.example.data.local.DecoderMode.HW) },
            ) { Text("Try HW", color = Color.White) }
          }
        }
      }
    }

    // Screen Locked Floating Unlock Button
    if (uiState.isLocked) {
      Surface(
        color = Color.Black.copy(alpha = 0.65f),
        shape = RoundedCornerShape(24.dp),
        modifier =
          Modifier.align(Alignment.CenterStart)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
            .border(1.dp, ElectricCyan.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .clickable { viewModel.toggleLock() }
            .testTag("unlock_screen_btn"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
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

    // Main HUD overlay (layout follows the reference design)
    AnimatedVisibility(
      visible = uiState.showControls && !uiState.isLocked && !inPip,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.fillMaxSize(),
    ) {
      androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalDensity provides com.example.ui.theme.LocalBaseDensity.current
      ) {
      PlayerHud(
        viewModel = viewModel,
        uiState = uiState,
        activity = activity,
        onBack = leave,
        onMoreActions = { uiState.currentEntry?.let(onMoreActions) },
        isScrubbing = isScrubbing,
        scrubPositionMs = scrubPositionMs,
        onScrub = {
          isScrubbing = true
          scrubPositionMs = it
        },
        onScrubFinished = {
          viewModel.seekTo(scrubPositionMs)
          isScrubbing = false
        },
        onOpenSheet = { activeSheet = it },
      )
      }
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
      LaunchedEffect(Unit) { viewModel.prepareEqualizer() }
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
private fun MxQuickPill(
  icon: ImageVector,
  label: String,
  active: Boolean = false,
  onClick: () -> Unit,
  tag: String,
) {
  Surface(
    color = if (active) ElectricCyan.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.12f),
    shape = RoundedCornerShape(12.dp),
    modifier =
      Modifier.height(40.dp)
        .clip(RoundedCornerShape(12.dp))
        .border(
          width = 1.dp,
          color = if (active) ElectricCyan else Color.White.copy(alpha = 0.18f),
          shape = RoundedCornerShape(12.dp),
        )
        .clickable(onClick = onClick)
        .testTag(tag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp),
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

private fun enterPip(activity: Activity) {
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
    val params =
      PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build()
    activity.enterPictureInPictureMode(params)
  }
}

/** Isolated so the per-tick position updates recompose only this row, not the whole screen. */
@Composable
private fun SeekBarRow(
  positionFlow: kotlinx.coroutines.flow.StateFlow<com.example.ui.viewmodel.PlaybackPosition>,
  fallbackDurationMs: Long,
  showRemaining: Boolean,
  isScrubbing: Boolean,
  scrubPositionMs: Long,
  onScrub: (Long) -> Unit,
  onScrubFinished: () -> Unit,
  onToggleRemaining: () -> Unit,
) {
  val position by positionFlow.collectAsStateWithLifecycle()
  val durationMs = if (position.durationMs > 0L) position.durationMs else fallbackDurationMs
  val totalMs = durationMs.coerceAtLeast(1L)
  val displayedPos = if (isScrubbing) scrubPositionMs else position.positionMs

  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = formatDuration(displayedPos),
      style = MaterialTheme.typography.labelMedium,
      color = Color.White,
    )
    Slider(
      value = displayedPos.toFloat().coerceIn(0f, totalMs.toFloat()),
      onValueChange = { onScrub(it.toLong()) },
      onValueChangeFinished = onScrubFinished,
      valueRange = 0f..totalMs.toFloat(),
      colors =
        SliderDefaults.colors(
          thumbColor = ElectricCyan,
          activeTrackColor = ElectricCyan,
          inactiveTrackColor = Color.White.copy(alpha = 0.25f),
        ),
      modifier = Modifier.weight(1f).padding(horizontal = 10.dp).testTag("player_seekbar"),
    )
    Text(
      text =
        if (showRemaining && durationMs > 0L) {
          "-${formatDuration((durationMs - displayedPos).coerceAtLeast(0L))}"
        } else {
          formatDuration(durationMs)
        },
      style = MaterialTheme.typography.labelMedium,
      color = Color.White,
      modifier =
        Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = onToggleRemaining).padding(4.dp),
    )
  }
}


private val HudCyan = Color(0xFF22D3EE)
private val HudViolet = Color(0xFF8B5CF6)

@kotlin.OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun PlayerHud(
  viewModel: PlayerViewModel,
  uiState: com.example.ui.viewmodel.PlayerUiState,
  activity: Activity?,
  onBack: () -> Unit,
  onMoreActions: () -> Unit,
  isScrubbing: Boolean,
  scrubPositionMs: Long,
  onScrub: (Long) -> Unit,
  onScrubFinished: () -> Unit,
  onOpenSheet: (ActiveSheet) -> Unit,
) {
  val context = LocalContext.current
  var toolsMenu by remember { mutableStateOf(false) }
  var decoderMenu by remember { mutableStateOf(false) }
  val style = uiState.settings.playerStyle
  val accent =
    when (style) {
      "YOUTUBE" -> Color(0xFFFF2D2D)
      "MX" -> Color(0xFF2F8CFF)
      "VLC" -> Color(0xFFFF8A00)
      else -> HudCyan
    }
  val circleBg = if (style == "YOUTUBE") Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)) else Modifier

  Box(Modifier.fillMaxSize()) {
    // Top bar: back | centered title | share + settings
    Row(
      Modifier.fillMaxWidth()
        .align(Alignment.TopCenter)
        .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.75f), Color.Transparent)))
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 4.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBack, modifier = Modifier.size(40.dp).testTag("player_back_btn")) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back), tint = accent)
      }
      Column(Modifier.weight(1f).padding(horizontal = 4.dp).clipToBounds()) {
        Text(
          uiState.currentEntry?.title ?: "Encodal Player",
          style = MaterialTheme.typography.titleMedium,
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Clip,
          modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
        )
        if (uiState.sleepTimerSecondsLeft > 0) {
          Text(
            "Sleep in ${formatDuration(uiState.sleepTimerSecondsLeft * 1000L)}",
            style = MaterialTheme.typography.labelSmall,
            color = accent,
          )
        }
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onOpenSheet(ActiveSheet.SUBTITLES) }, modifier = Modifier.size(36.dp).testTag("player_subtitles_btn")) {
          Icon(Icons.Default.ClosedCaption, "Subtitles", tint = if (uiState.subtitlesEnabled) accent else Color.White)
        }
        Box {
          Text(
            uiState.decoderBadge,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            modifier = Modifier.padding(horizontal = 1.dp)
              .border(1.dp, accent, RoundedCornerShape(4.dp))
              .clip(RoundedCornerShape(4.dp))
              .clickable { decoderMenu = true }
              .padding(horizontal = 6.dp, vertical = 3.dp)
              .testTag("mx_decoder_btn"),
          )
          DropdownMenu(expanded = decoderMenu, onDismissRequest = { decoderMenu = false }) {
            com.example.data.local.DecoderMode.values().forEach { mode ->
              DropdownMenuItem(
                text = { Text(mode.label + if ((when (mode) { com.example.data.local.DecoderMode.HW -> "HW"; com.example.data.local.DecoderMode.SW -> "SW"; else -> "HW+" }) == uiState.decoderBadge) "  \u2713" else "") },
                onClick = { decoderMenu = false; viewModel.switchDecoder(mode) },
              )
            }
          }
        }
        IconButton(onClick = { shareCurrent(context, uiState.currentEntry) }, modifier = Modifier.size(36.dp)) {
          Icon(Icons.Default.Share, "Share", tint = accent)
        }
        Box {
          IconButton(onClick = { toolsMenu = true }, modifier = Modifier.size(36.dp).testTag("player_more_btn")) {
            Icon(Icons.Default.Settings, "Tools", tint = accent)
          }
          DropdownMenu(expanded = toolsMenu, onDismissRequest = { toolsMenu = false }) {
            DropdownMenuItem(
              text = { Text("Audio tracks") },
              leadingIcon = { Icon(Icons.Default.Audiotrack, null) },
              onClick = { toolsMenu = false; onOpenSheet(ActiveSheet.AUDIO) },
            )
            DropdownMenuItem(
              text = { Text("Queue") },
              leadingIcon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, null) },
              onClick = { toolsMenu = false; onOpenSheet(ActiveSheet.QUEUE) },
            )
            DropdownMenuItem(
              text = { Text("Audio Equalizer") },
              leadingIcon = { Icon(Icons.Default.GraphicEq, null) },
              onClick = { toolsMenu = false; onOpenSheet(ActiveSheet.EQUALIZER) },
            )
            DropdownMenuItem(
              text = { Text("Cast to TV") },
              leadingIcon = { Icon(Icons.Default.Cast, null) },
              onClick = {
                toolsMenu = false
                runCatching {
                  context.startActivity(
                    android.content.Intent(android.provider.Settings.ACTION_CAST_SETTINGS)
                      .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                  )
                }
              },
            )
            DropdownMenuItem(
              text = { Text("Stream & Codec Info") },
              leadingIcon = { Icon(Icons.Default.Info, null) },
              onClick = { toolsMenu = false; onOpenSheet(ActiveSheet.INFO) },
            )
            DropdownMenuItem(
              text = { Text("Sleep Timer") },
              leadingIcon = { Icon(Icons.Default.Timer, null) },
              onClick = { toolsMenu = false; onOpenSheet(ActiveSheet.SLEEP) },
            )
            DropdownMenuItem(
              text = { Text(if (uiState.backgroundPlayEnabled) "Background audio: On" else "Background audio: Off") },
              leadingIcon = { Icon(Icons.Default.Headphones, null) },
              onClick = { toolsMenu = false; viewModel.toggleBackgroundPlay() },
            )
          }
        }
        IconButton(onClick = onMoreActions, modifier = Modifier.size(36.dp).testTag("player_actions_btn")) {
          Icon(Icons.Default.MoreVert, "More actions", tint = accent)
        }
      }
    }

    // Left: volume bar, right: brightness bar

    // Center transport: 10s back | prev | play | next | 10s forward
    if (style != "VLC") Row(
      Modifier.align(Alignment.Center),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = { viewModel.playPrevious() }, modifier = circleBg.size(44.dp).testTag("player_prev_btn")) {
        Icon(Icons.Default.SkipPrevious, stringResource(R.string.cd_previous), tint = Color.White, modifier = Modifier.size(32.dp))
      }
      IconButton(
        onClick = { viewModel.togglePlayPause() },
        modifier = circleBg.size(72.dp).testTag("player_play_pause_btn"),
      ) {
        Icon(
          if (uiState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
          stringResource(R.string.cd_play_pause),
          tint = Color.White,
          modifier = Modifier.size(64.dp),
        )
      }
      IconButton(onClick = { viewModel.playNext() }, modifier = circleBg.size(44.dp).testTag("player_next_btn")) {
        Icon(Icons.Default.SkipNext, stringResource(R.string.cd_next), tint = Color.White, modifier = Modifier.size(32.dp))
      }
    }

    // Bottom: seek line, then time (left) and icon row (right)
    Column(
      Modifier.fillMaxWidth()
        .align(Alignment.BottomCenter)
        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))))
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
      val seekLine: @Composable () -> Unit = {
      HudSeekLine(
        positionFlow = viewModel.positionFlow,
        fallbackDurationMs = uiState.durationMs,
        isScrubbing = isScrubbing,
        scrubPositionMs = scrubPositionMs,
        onScrub = onScrub,
        onScrubFinished = onScrubFinished,
        accent = accent,
      )
      }
      val iconRow: @Composable () -> Unit = {
      Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        HudTime(
          positionFlow = viewModel.positionFlow,
          fallbackDurationMs = uiState.durationMs,
          isScrubbing = isScrubbing,
          scrubPositionMs = scrubPositionMs,
          modifier = Modifier.clickable { viewModel.toggleRemainingTime() },
        )
        Row(
          Modifier.weight(1f).horizontalScroll(rememberScrollState(), reverseScrolling = true),
          horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.End),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            String.format(Locale.US, "%.2gx", uiState.playbackSpeed),
            style = MaterialTheme.typography.labelLarge,
            color = if (abs(uiState.playbackSpeed - 1f) > 0.02f) accent else Color.White,
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onOpenSheet(ActiveSheet.SPEED) }
              .padding(horizontal = 8.dp, vertical = 8.dp).testTag("mx_speed_btn"),
          )
          HudIcon(
            if (uiState.repeatMode == Player.REPEAT_MODE_ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
            "Loop",
            if (uiState.repeatMode != Player.REPEAT_MODE_OFF) accent else Color.White,
            "mx_repeat_btn",
          ) { viewModel.cycleRepeatMode() }
          HudIcon(
            Icons.Default.Headphones,
            "Background audio",
            if (uiState.backgroundPlayEnabled) accent else Color.White,
            "mx_bg_audio_btn",
          ) { viewModel.toggleBackgroundPlay() }
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
            Text(
              "PIP",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 4.dp)
                .border(1.dp, HudViolet, RoundedCornerShape(4.dp))
                .clip(RoundedCornerShape(4.dp))
                .clickable { enterPip(activity) }
                .padding(horizontal = 6.dp, vertical = 3.dp)
                .testTag("mx_pip_btn"),
            )
          }
          HudIcon(
            Icons.Default.Fullscreen,
            "Aspect: ${uiState.aspectMode.label}",
            if (uiState.aspectMode != AspectMode.FIT) accent else Color.White,
            "mx_aspect_btn",
          ) { viewModel.cycleAspectMode() }
          HudIcon(Icons.Default.LockOpen, "Lock", Color.White, "mx_lock_btn") { viewModel.toggleLock() }
          HudIcon(
            Icons.Default.ScreenRotation,
            "Rotate",
            if (uiState.isLandscape) accent else Color.White,
            "mx_rotate_btn",
          ) { viewModel.toggleOrientationFlag() }
        }
      }
      }
      val vlcRow: @Composable () -> Unit = {
        Row(
          Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          HudIcon(Icons.Default.LockOpen, "Lock", Color.White, "mx_lock_btn") { viewModel.toggleLock() }
          HudIcon(Icons.Default.Audiotrack, "Audio track", Color.White, "vlc_audio_btn") { onOpenSheet(ActiveSheet.AUDIO) }
          HudIcon(Icons.Default.ClosedCaption, "Subtitles", Color.White, "vlc_subs_btn") { onOpenSheet(ActiveSheet.SUBTITLES) }
          HudIcon(Icons.Default.SkipPrevious, "Previous", Color.White, "player_prev_btn") { viewModel.playPrevious() }
          IconButton(
            onClick = { viewModel.togglePlayPause() },
            modifier = Modifier.size(52.dp).clip(CircleShape).background(accent).testTag("player_play_pause_btn"),
          ) {
            Icon(if (uiState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, "Play/Pause", tint = Color.White, modifier = Modifier.size(32.dp))
          }
          HudIcon(Icons.Default.SkipNext, "Next", Color.White, "player_next_btn") { viewModel.playNext() }
          Text(
            String.format(Locale.US, "%.2gx", uiState.playbackSpeed),
            style = MaterialTheme.typography.labelLarge,
            color = if (abs(uiState.playbackSpeed - 1f) > 0.02f) accent else Color.White,
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onOpenSheet(ActiveSheet.SPEED) }.padding(8.dp).testTag("mx_speed_btn"),
          )
          HudIcon(Icons.Default.Fullscreen, "Aspect", if (uiState.aspectMode != AspectMode.FIT) accent else Color.White, "mx_aspect_btn") { viewModel.cycleAspectMode() }
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
            HudIcon(Icons.Default.PictureInPictureAlt, "Picture in picture", Color.White, "mx_pip_btn") { enterPip(activity) }
          }
        }
      }
      when (style) {
        "YOUTUBE" -> { iconRow(); seekLine() }
        "VLC" -> { seekLine(); vlcRow() }
        else -> { seekLine(); iconRow() }
      }
    }
  }
}

@Composable
private fun HudIcon(icon: ImageVector, desc: String, tint: Color, tag: String, onClick: () -> Unit) {
  IconButton(onClick = onClick, modifier = Modifier.size(40.dp).testTag(tag)) {
    Icon(icon, desc, tint = tint, modifier = Modifier.size(22.dp))
  }
}

@Composable
private fun SeekRing(forward: Boolean, seconds: Int, tag: String, onClick: () -> Unit) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Box(
      Modifier.size(64.dp)
        .clip(CircleShape)
        .background(Color.Black.copy(alpha = 0.45f))
        .border(2.dp, Brush.sweepGradient(listOf(HudCyan, HudViolet, HudCyan)), CircleShape)
        .clickable(onClick = onClick)
        .testTag(tag),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        if (forward) Icons.Default.Forward10 else Icons.Default.Replay10,
        null,
        tint = Color.White,
        modifier = Modifier.size(34.dp),
      )
    }
    Text(
      if (forward) "${seconds}s forward" else "${seconds}s back",
      style = MaterialTheme.typography.labelSmall,
      color = Color.White,
      modifier = Modifier.padding(top = 2.dp),
    )
  }
}

/** Vertical level bar with an icon underneath: volume (left) or screen brightness (right). */
@Composable
private fun SideLevelBar(isVolume: Boolean, activity: Activity?, modifier: Modifier) {
  val context = LocalContext.current
  val audio = remember { context.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager }
  var level by remember {
    mutableFloatStateOf(
      if (isVolume) {
        audio.getStreamVolume(android.media.AudioManager.STREAM_MUSIC).toFloat() /
          audio.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1)
      } else {
        val w = activity?.window?.attributes?.screenBrightness ?: -1f
        if (w >= 0f) w else 0.5f
      }
    )
  }
  fun apply(v: Float) {
    level = v.coerceIn(0f, 1f)
    if (isVolume) {
      val max = audio.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC)
      audio.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, (level * max).roundToInt(), 0)
    } else {
      activity?.window?.let { w ->
        val a = w.attributes
        a.screenBrightness = level.coerceAtLeast(0.02f)
        w.attributes = a
      }
    }
  }
  Column(
    modifier.windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 14.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      Modifier.width(36.dp).height(130.dp)
        .pointerInput(Unit) {
          detectTapGestures { apply(1f - it.y / size.height) }
        }
        .pointerInput(Unit) {
          detectVerticalDragGestures { change, _ -> apply(1f - change.position.y / size.height) }
        },
      contentAlignment = Alignment.Center,
    ) {
      Box(Modifier.width(5.dp).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.3f)))
      Box(
        Modifier.width(5.dp).fillMaxHeight(level.coerceIn(0.02f, 1f)).align(Alignment.BottomCenter)
          .clip(RoundedCornerShape(3.dp)).background(HudCyan)
      )
    }
    Spacer(Modifier.height(6.dp))
    Icon(
      if (isVolume) Icons.AutoMirrored.Filled.VolumeUp else Icons.Default.BrightnessHigh,
      null,
      tint = HudCyan,
      modifier = Modifier.size(22.dp),
    )
  }
}

@kotlin.OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun HudSeekLine(
  positionFlow: kotlinx.coroutines.flow.StateFlow<com.example.ui.viewmodel.PlaybackPosition>,
  fallbackDurationMs: Long,
  isScrubbing: Boolean,
  scrubPositionMs: Long,
  onScrub: (Long) -> Unit,
  onScrubFinished: () -> Unit,
  accent: Color = HudCyan,
) {
  val position by positionFlow.collectAsStateWithLifecycle()
  val total = (if (position.durationMs > 0L) position.durationMs else fallbackDurationMs).coerceAtLeast(1L)
  val shown = if (isScrubbing) scrubPositionMs else position.positionMs
  Slider(
    value = shown.toFloat().coerceIn(0f, total.toFloat()),
    onValueChange = { onScrub(it.toLong()) },
    onValueChangeFinished = onScrubFinished,
    valueRange = 0f..total.toFloat(),
    thumb = {
      Box(Modifier.size(14.dp).clip(CircleShape).background(accent))
    },
    track = { state ->
      val frac =
        if (state.valueRange.endInclusive > 0f) (state.value / state.valueRange.endInclusive).coerceIn(0f, 1f) else 0f
      Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.25f))) {
        Box(Modifier.fillMaxWidth(frac).fillMaxHeight().background(accent))
      }
    },
    modifier = Modifier.fillMaxWidth().height(24.dp).testTag("player_seekbar"),
  )
}

@Composable
private fun HudTime(
  positionFlow: kotlinx.coroutines.flow.StateFlow<com.example.ui.viewmodel.PlaybackPosition>,
  fallbackDurationMs: Long,
  isScrubbing: Boolean,
  scrubPositionMs: Long,
  modifier: Modifier = Modifier,
) {
  val position by positionFlow.collectAsStateWithLifecycle()
  val total = if (position.durationMs > 0L) position.durationMs else fallbackDurationMs
  val shown = if (isScrubbing) scrubPositionMs else position.positionMs
  Text(
    "${formatDuration(shown)} / ${formatDuration(total)}",
    style = MaterialTheme.typography.labelLarge,
    color = Color.White,
    modifier = modifier.padding(end = 8.dp),
  )
}

private fun shareCurrent(context: android.content.Context, entry: com.example.data.local.MediaEntryEntity?) {
  entry ?: return
  runCatching {
    val send = android.content.Intent(android.content.Intent.ACTION_SEND)
    if (entry.uri.startsWith("http")) {
      send.type = "text/plain"
      send.putExtra(android.content.Intent.EXTRA_TEXT, entry.uri)
    } else {
      send.type = entry.mimeType.ifBlank { "video/*" }
      send.putExtra(android.content.Intent.EXTRA_STREAM, com.example.util.MediaFileOps.shareableUri(context, entry.uri))
      send.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(android.content.Intent.createChooser(send, entry.title).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
  }
}
