package com.example.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Replay10
import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ElectricCyan
import com.example.util.formatDuration
import com.example.util.formatSignedDelta
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class PlayerGestureMode {
  NONE,
  BRIGHTNESS,
  VOLUME,
  SEEK,
}

object PlayerGestureMath {
  fun classifyDragGesture(
    totalDragX: Float,
    totalDragY: Float,
    startX: Float,
    containerWidthPx: Float,
    brightnessEnabled: Boolean,
    volumeEnabled: Boolean,
    seekEnabled: Boolean,
    touchSlopPx: Float = 8f,
  ): PlayerGestureMode {
    if (abs(totalDragX) < touchSlopPx && abs(totalDragY) < touchSlopPx) {
      return PlayerGestureMode.NONE
    }
    return if (abs(totalDragX) > abs(totalDragY) * 1.15f) {
      if (seekEnabled) PlayerGestureMode.SEEK else PlayerGestureMode.NONE
    } else {
      val isLeftSide = startX < (containerWidthPx * 0.5f)
      if (isLeftSide) {
        if (brightnessEnabled) PlayerGestureMode.BRIGHTNESS else PlayerGestureMode.NONE
      } else {
        if (volumeEnabled) PlayerGestureMode.VOLUME else PlayerGestureMode.NONE
      }
    }
  }

  fun computeUpdatedBrightness(
    currentBrightness: Float,
    dragDeltaY: Float,
    containerHeightPx: Float,
  ): Float {
    val sensitivity = (containerHeightPx * 0.65f).coerceAtLeast(1f)
    val delta = -dragDeltaY / sensitivity
    return (currentBrightness + delta).coerceIn(0.02f, 1.0f)
  }

  fun computeUpdatedVolume(
    currentRatio: Float,
    dragDeltaY: Float,
    containerHeightPx: Float,
    maxVolume: Int,
  ): Pair<Float, Int> {
    val safeMax = maxVolume.coerceAtLeast(1)
    val sensitivity = (containerHeightPx * 0.65f).coerceAtLeast(1f)
    val nextRatio = (currentRatio + (-dragDeltaY / sensitivity)).coerceIn(0f, 1f)
    val step = (nextRatio * safeMax).roundToInt().coerceIn(0, safeMax)
    return nextRatio to step
  }

  fun computeSeekTarget(
    initialPosMs: Long,
    totalDragX: Float,
    durationMs: Long,
    msPerPx: Float = 90f,
  ): Pair<Long, Long> {
    val deltaMs = (totalDragX * msPerPx).toLong()
    val safeDur = durationMs.coerceAtLeast(0L)
    val target =
      if (safeDur > 0L) (initialPosMs + deltaMs).coerceIn(0L, safeDur)
      else (initialPosMs + deltaMs).coerceAtLeast(0L)
    return target to deltaMs
  }
}

@Composable
fun PlayerGestureLayer(
  containerWidthPx: Float,
  containerHeightPx: Float,
  isLocked: Boolean,
  doubleTapSeekSeconds: Int,
  brightnessGestureEnabled: Boolean,
  volumeGestureEnabled: Boolean,
  seekGestureEnabled: Boolean,
  currentPositionProvider: () -> Long,
  durationMs: Long,
  onSingleTap: () -> Unit,
  onSeekBy: (Long) -> Unit,
  onSeekTo: (Long) -> Unit,
  onTogglePlayPause: () -> Unit,
  onGestureActiveChanged: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  onHoldSpeedChanged: (Boolean) -> Unit = {},
) {
  val holdScope = androidx.compose.runtime.rememberCoroutineScope()
  var holdingFast by remember { mutableStateOf(false) }
  val context = LocalContext.current
  val activity = context as? Activity
  val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

  var gestureMode by remember { mutableStateOf(PlayerGestureMode.NONE) }
  var gestureBrightness by remember { mutableFloatStateOf(0.5f) }
  var gestureVolumePercent by remember { mutableFloatStateOf(0.5f) }
  var gestureSeekTargetMs by remember { mutableLongStateOf(0L) }
  var gestureSeekDeltaMs by remember { mutableLongStateOf(0L) }
  var doubleTapOverlayText by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(gestureMode) {
    onGestureActiveChanged(gestureMode != PlayerGestureMode.NONE)
  }

  LaunchedEffect(doubleTapOverlayText) {
    if (doubleTapOverlayText != null) {
      delay(750L)
      doubleTapOverlayText = null
    }
  }

  Box(modifier = modifier.fillMaxSize()) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .testTag("player_gesture_surface")
          .pointerInput(isLocked, doubleTapSeekSeconds, containerWidthPx) {
            detectTapGestures(
              onPress = {
                if (isLocked) return@detectTapGestures
                val job =
                  holdScope.launch {
                    delay(450L)
                    holdingFast = true
                    onHoldSpeedChanged(true)
                  }
                tryAwaitRelease()
                job.cancel()
                if (holdingFast) {
                  holdingFast = false
                  onHoldSpeedChanged(false)
                }
              },
              onTap = { onSingleTap() },
              onDoubleTap = { offset ->
                if (isLocked) return@detectTapGestures
                if (offset.x < containerWidthPx * 0.42f) {
                  onSeekBy(-doubleTapSeekSeconds * 1000L)
                  doubleTapOverlayText = "-${doubleTapSeekSeconds}s"
                } else if (offset.x > containerWidthPx * 0.58f) {
                  onSeekBy(doubleTapSeekSeconds * 1000L)
                  doubleTapOverlayText = "+${doubleTapSeekSeconds}s"
                } else {
                  onTogglePlayPause()
                }
              },
            )
          }
          .pointerInput(
            isLocked,
            brightnessGestureEnabled,
            volumeGestureEnabled,
            seekGestureEnabled,
            durationMs,
            containerWidthPx,
            containerHeightPx,
          ) {
            var activeMode = PlayerGestureMode.NONE
            var startX = 0f
            var accumulatedDx = 0f
            var accumulatedDy = 0f
            var brightnessRatio = 0.5f
            var volumeRatio = 0.5f
            var maxVolume = 15
            var lastAppliedVolume = -1
            var initialSeekPos = 0L

            detectDragGestures(
              onDragStart = { startOffset ->
                if (isLocked) return@detectDragGestures
                activeMode = PlayerGestureMode.NONE
                gestureMode = PlayerGestureMode.NONE
                startX = startOffset.x
                accumulatedDx = 0f
                accumulatedDy = 0f

                brightnessRatio = resolveInitialWindowBrightness(activity, context)
                gestureBrightness = brightnessRatio

                maxVolume =
                  audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                val currentVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                lastAppliedVolume = currentVol
                volumeRatio = (currentVol.toFloat() / maxVolume.toFloat()).coerceIn(0f, 1f)
                gestureVolumePercent = volumeRatio

                initialSeekPos = currentPositionProvider()
                gestureSeekTargetMs = initialSeekPos
                gestureSeekDeltaMs = 0L
              },
              onDrag = { change, dragAmount ->
                if (isLocked) return@detectDragGestures
                change.consume()
                accumulatedDx += dragAmount.x
                accumulatedDy += dragAmount.y

                if (activeMode == PlayerGestureMode.NONE) {
                  activeMode =
                    PlayerGestureMath.classifyDragGesture(
                      totalDragX = accumulatedDx,
                      totalDragY = accumulatedDy,
                      startX = startX,
                      containerWidthPx = containerWidthPx,
                      brightnessEnabled = brightnessGestureEnabled,
                      volumeEnabled = volumeGestureEnabled,
                      seekEnabled = seekGestureEnabled,
                    )
                  gestureMode = activeMode
                }

                when (activeMode) {
                  PlayerGestureMode.BRIGHTNESS -> {
                    brightnessRatio =
                      PlayerGestureMath.computeUpdatedBrightness(
                        currentBrightness = brightnessRatio,
                        dragDeltaY = dragAmount.y,
                        containerHeightPx = containerHeightPx,
                      )
                    gestureBrightness = brightnessRatio
                    activity?.window?.let { win ->
                      val attrs = win.attributes
                      attrs.screenBrightness = brightnessRatio
                      win.attributes = attrs
                    }
                  }
                  PlayerGestureMode.VOLUME -> {
                    val (nextRatio, targetVol) =
                      PlayerGestureMath.computeUpdatedVolume(
                        currentRatio = volumeRatio,
                        dragDeltaY = dragAmount.y,
                        containerHeightPx = containerHeightPx,
                        maxVolume = maxVolume,
                      )
                    volumeRatio = nextRatio
                    gestureVolumePercent = nextRatio
                    if (targetVol != lastAppliedVolume) {
                      lastAppliedVolume = targetVol
                      audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                    }
                  }
                  PlayerGestureMode.SEEK -> {
                    val (target, deltaMs) =
                      PlayerGestureMath.computeSeekTarget(
                        initialPosMs = initialSeekPos,
                        totalDragX = accumulatedDx,
                        durationMs = durationMs,
                      )
                    gestureSeekTargetMs = target
                    gestureSeekDeltaMs = deltaMs
                  }
                  PlayerGestureMode.NONE -> {}
                }
              },
              onDragEnd = {
                if (activeMode == PlayerGestureMode.SEEK && durationMs > 0L) {
                  onSeekTo(gestureSeekTargetMs)
                }
                activeMode = PlayerGestureMode.NONE
                gestureMode = PlayerGestureMode.NONE
              },
              onDragCancel = {
                activeMode = PlayerGestureMode.NONE
                gestureMode = PlayerGestureMode.NONE
              },
            )
          }
    )

    // Gesture HUD Feedback: vertical level bars (volume left, brightness right)
    if (gestureMode == PlayerGestureMode.BRIGHTNESS || gestureMode == PlayerGestureMode.VOLUME) {
      val isVolume = gestureMode == PlayerGestureMode.VOLUME
      val level = if (isVolume) gestureVolumePercent else gestureBrightness
      val icon =
        if (isVolume) {
          if (level <= 0.01f) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp
        } else {
          Icons.Default.BrightnessHigh
        }
      Column(
        modifier =
          Modifier.align(if (isVolume) Alignment.CenterStart else Alignment.CenterEnd)
            .padding(horizontal = 22.dp)
            .testTag("player_gesture_hud"),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(Modifier.width(6.dp).height(140.dp), contentAlignment = Alignment.BottomCenter) {
          Box(Modifier.fillMaxSize().clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.3f)))
          Box(
            Modifier.fillMaxWidth().fillMaxHeight(level.coerceIn(0.02f, 1f))
              .clip(RoundedCornerShape(3.dp)).background(ElectricCyan)
          )
        }
        Spacer(Modifier.height(8.dp))
        Icon(icon, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(24.dp))
      }
    } else if (gestureMode == PlayerGestureMode.SEEK) {
      Surface(
        color = Color.Black.copy(alpha = 0.80f),
        shape = RoundedCornerShape(18.dp),
        modifier =
          Modifier.align(Alignment.Center)
            .border(1.dp, ElectricCyan.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .testTag("player_gesture_hud"),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(
            text = formatDuration(gestureSeekTargetMs),
            style = MaterialTheme.typography.headlineSmall,
            color = ElectricCyan,
          )
          Text(
            text = formatSignedDelta(gestureSeekDeltaMs),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
          )
        }
      }
    }

    if (holdingFast) {
      Surface(
        color = Color.Black.copy(alpha = 0.75f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.align(Alignment.TopCenter).padding(top = 72.dp),
      ) {
        Text(
          "▶▶  2x",
          color = Color.White,
          style = MaterialTheme.typography.titleMedium,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
      }
    }

    // Double-tap feedback: ring with "10s back" / "10s forward" on the tapped side
    AnimatedVisibility(
      visible = doubleTapOverlayText != null,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier =
        Modifier.align(
          if (doubleTapOverlayText?.startsWith("+") == true) Alignment.CenterEnd else Alignment.CenterStart
        ).padding(horizontal = 36.dp),
    ) {
      val isForward = doubleTapOverlayText?.startsWith("+") == true
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
          Modifier.size(68.dp)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .background(Color.Black.copy(alpha = 0.45f))
            .border(
              2.dp,
              androidx.compose.ui.graphics.Brush.sweepGradient(
                listOf(ElectricCyan, Color(0xFF8B5CF6), ElectricCyan)
              ),
              androidx.compose.foundation.shape.CircleShape,
            ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (isForward) Icons.Default.Forward10 else Icons.Default.Replay10,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(36.dp),
          )
        }
        Text(
          text = if (isForward) "${doubleTapSeekSeconds}s forward" else "${doubleTapSeekSeconds}s back",
          style = MaterialTheme.typography.labelMedium,
          color = Color.White,
          modifier = Modifier.padding(top = 4.dp),
        )
      }
    }
  }
}

private fun resolveInitialWindowBrightness(activity: Activity?, context: Context): Float {
  val windowBrightness = activity?.window?.attributes?.screenBrightness ?: -1f
  if (windowBrightness >= 0f) return windowBrightness.coerceIn(0.02f, 1.0f)
  return try {
    val systemVal =
      Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
    (systemVal / 255f).coerceIn(0.05f, 1.0f)
  } catch (_: Exception) {
    0.5f
  }
}

@Composable
private fun GestureMeterContent(
  icon: ImageVector,
  label: String,
  progress: Float,
) {
  Column(
    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp).width(148.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(icon, contentDescription = label, tint = ElectricCyan, modifier = Modifier.size(28.dp))
    Text(label, style = MaterialTheme.typography.titleSmall, color = Color.White)
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(6.dp)
          .clip(RoundedCornerShape(3.dp))
          .background(Color.White.copy(alpha = 0.22f)),
    ) {
      Box(
        modifier =
          Modifier.fillMaxWidth(progress.coerceIn(0f, 1f))
            .fillMaxHeight()
            .background(ElectricCyan),
      )
    }
  }
}
