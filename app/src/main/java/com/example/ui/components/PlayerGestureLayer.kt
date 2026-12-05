package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg
import com.example.util.formatDuration
import com.example.util.formatSignedDelta
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

enum class PlayerGestureMode {
  NONE,
  BRIGHTNESS,
  VOLUME,
  SEEK,
}

private enum class DoubleTapSide {
  LEFT,
  CENTER,
  RIGHT,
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
  getCurrentPositionMs: () -> Long,
  durationMs: Long,
  onSingleTap: () -> Unit,
  onSeekBy: (Long) -> Unit,
  onSeekTo: (Long) -> Unit,
  onTogglePlayPause: () -> Unit,
  onGestureActiveChanged: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val activity = context as? Activity
  val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

  var gestureMode by remember { mutableStateOf(PlayerGestureMode.NONE) }
  var gestureBrightness by remember { mutableFloatStateOf(0.5f) }
  var gestureVolumePercent by remember { mutableFloatStateOf(0.5f) }
  var gestureSeekTargetMs by remember { mutableLongStateOf(0L) }
  var gestureSeekDeltaMs by remember { mutableLongStateOf(0L) }
  var doubleTapOverlayText by remember { mutableStateOf<String?>(null) }
  var doubleTapSide by remember { mutableStateOf(DoubleTapSide.CENTER) }

  LaunchedEffect(gestureMode) {
    onGestureActiveChanged(gestureMode != PlayerGestureMode.NONE)
  }

  LaunchedEffect(doubleTapOverlayText) {
    if (doubleTapOverlayText != null) {
      delay(700L)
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
              onTap = { onSingleTap() },
              onDoubleTap = { offset ->
                if (isLocked) return@detectTapGestures
                when {
                  offset.x < containerWidthPx * 0.40f -> {
                    onSeekBy(-doubleTapSeekSeconds * 1000L)
                    doubleTapSide = DoubleTapSide.LEFT
                    doubleTapOverlayText = "-${doubleTapSeekSeconds}s"
                  }
                  offset.x > containerWidthPx * 0.60f -> {
                    onSeekBy(doubleTapSeekSeconds * 1000L)
                    doubleTapSide = DoubleTapSide.RIGHT
                    doubleTapOverlayText = "+${doubleTapSeekSeconds}s"
                  }
                  else -> {
                    doubleTapSide = DoubleTapSide.CENTER
                    onTogglePlayPause()
                  }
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

                initialSeekPos = getCurrentPositionMs()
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

    // Sleek Vertical Edge Rail for Brightness (Left)
    AnimatedVisibility(
      visible = gestureMode == PlayerGestureMode.BRIGHTNESS,
      enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.92f, animationSpec = tween(120)),
      exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.92f, animationSpec = tween(150)),
      modifier = Modifier.align(Alignment.CenterStart).padding(start = 24.dp),
    ) {
      val icon =
        when {
          gestureBrightness < 0.3f -> Icons.Default.BrightnessLow
          gestureBrightness < 0.7f -> Icons.Default.BrightnessMedium
          else -> Icons.Default.BrightnessHigh
        }
      VerticalGestureRail(
        icon = icon,
        percent = (gestureBrightness * 100).roundToInt(),
        progress = gestureBrightness,
        contentDesc = "Brightness ${(gestureBrightness * 100).roundToInt()}%",
      )
    }

    // Sleek Vertical Edge Rail for Volume (Right)
    AnimatedVisibility(
      visible = gestureMode == PlayerGestureMode.VOLUME,
      enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.92f, animationSpec = tween(120)),
      exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.92f, animationSpec = tween(150)),
      modifier = Modifier.align(Alignment.CenterEnd).padding(end = 24.dp),
    ) {
      val icon =
        if (gestureVolumePercent <= 0.01f) Icons.AutoMirrored.Filled.VolumeOff
        else Icons.AutoMirrored.Filled.VolumeUp
      VerticalGestureRail(
        icon = icon,
        percent = (gestureVolumePercent * 100).roundToInt(),
        progress = gestureVolumePercent,
        contentDesc = "Volume ${(gestureVolumePercent * 100).roundToInt()}%",
      )
    }

    // Crisp Horizontal Seek Preview Pill (Center)
    AnimatedVisibility(
      visible = gestureMode == PlayerGestureMode.SEEK,
      enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.94f, animationSpec = tween(120)),
      exit = fadeOut(tween(140)),
      modifier = Modifier.align(Alignment.Center),
    ) {
      Surface(
        color = ObsidianBg.copy(alpha = 0.86f),
        shape = RoundedCornerShape(20.dp),
        modifier =
          Modifier.border(1.dp, ElectricCyan.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
            .testTag("player_gesture_hud"),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp).width(196.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = formatDuration(gestureSeekTargetMs),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
          Text(
            text = formatSignedDelta(gestureSeekDeltaMs),
            style = MaterialTheme.typography.labelLarge,
            color = ElectricCyan,
          )
          if (durationMs > 0L) {
            val ratio = (gestureSeekTargetMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .height(4.dp)
                  .clip(RoundedCornerShape(2.dp))
                  .background(Color.White.copy(alpha = 0.2f)),
            ) {
              Box(
                modifier =
                  Modifier.fillMaxWidth(ratio)
                    .fillMaxHeight()
                    .background(ElectricCyan),
              )
            }
          }
        }
      }
    }

    // Directional Double-Tap Burst Feedback
    val burstAlign =
      when (doubleTapSide) {
        DoubleTapSide.LEFT -> Alignment.CenterStart
        DoubleTapSide.RIGHT -> Alignment.CenterEnd
        DoubleTapSide.CENTER -> Alignment.Center
      }
    AnimatedVisibility(
      visible = doubleTapOverlayText != null,
      enter = fadeIn(tween(100)) + scaleIn(initialScale = 0.85f, animationSpec = tween(140)),
      exit = fadeOut(tween(180)),
      modifier = Modifier.align(burstAlign).padding(horizontal = 42.dp),
    ) {
      Surface(
        color = ObsidianBg.copy(alpha = 0.82f),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.border(1.dp, ElectricCyan.copy(alpha = 0.65f), RoundedCornerShape(24.dp)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val isForward = doubleTapOverlayText?.startsWith("+") == true
          Box(
            modifier =
              Modifier.size(32.dp)
                .clip(CircleShape)
                .background(ElectricCyan.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = if (isForward) Icons.Default.FastForward else Icons.Default.FastRewind,
              contentDescription = null,
              tint = ElectricCyan,
              modifier = Modifier.size(18.dp),
            )
          }
          Text(
            text = doubleTapOverlayText ?: "",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
        }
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
private fun VerticalGestureRail(
  icon: ImageVector,
  percent: Int,
  progress: Float,
  contentDesc: String,
) {
  Surface(
    color = ObsidianBg.copy(alpha = 0.84f),
    shape = RoundedCornerShape(26.dp),
    modifier =
      Modifier.border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(26.dp))
        .testTag("player_gesture_hud"),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = "$percent%",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = Color.White,
      )
      Box(
        modifier =
          Modifier.width(8.dp)
            .height(126.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color.White.copy(alpha = 0.18f)),
        contentAlignment = Alignment.BottomCenter,
      ) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .fillMaxHeight(progress.coerceIn(0.04f, 1f))
              .clip(RoundedCornerShape(4.dp))
              .background(
                Brush.verticalGradient(
                  colors = listOf(Color(0xFF38BDF8), ElectricCyan),
                )
              ),
        )
      }
      Icon(
        imageVector = icon,
        contentDescription = contentDesc,
        tint = ElectricCyan,
        modifier = Modifier.size(22.dp),
      )
    }
  }
}
