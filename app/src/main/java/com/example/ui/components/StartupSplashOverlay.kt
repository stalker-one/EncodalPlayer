package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CobaltBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun StartupSplashOverlay(
  visible: Boolean,
  onFinished: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val logoScale = remember { Animatable(0.72f) }
  val logoAlpha = remember { Animatable(0f) }
  val ringProgress = remember { Animatable(0f) }
  val textAlpha = remember { Animatable(0f) }
  val textOffsetY = remember { Animatable(18f) }

  LaunchedEffect(visible) {
    if (!visible) return@LaunchedEffect
    launch {
      logoAlpha.animateTo(1f, animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
    }
    launch {
      logoScale.animateTo(
        targetValue = 1f,
        animationSpec = spring(
          dampingRatio = 0.68f,
          stiffness = Spring.StiffnessMediumLow,
        ),
      )
    }
    launch {
      ringProgress.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
      )
    }
    launch {
      delay(120L)
      launch { textAlpha.animateTo(1f, animationSpec = tween(durationMillis = 240)) }
      launch {
        textOffsetY.animateTo(
          targetValue = 0f,
          animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
        )
      }
    }
    delay(820L)
    onFinished()
  }

  AnimatedVisibility(
    visible = visible,
    exit =
      fadeOut(animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)) +
        scaleOut(targetScale = 1.06f, animationSpec = tween(durationMillis = 240)),
    modifier = modifier,
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(ObsidianBg)
          .drawBehind {
            drawCircle(
              brush =
                Brush.radialGradient(
                  colors =
                    listOf(
                      ElectricCyan.copy(alpha = 0.20f),
                      CobaltBlue.copy(alpha = 0.12f),
                      Color.Transparent,
                    ),
                  center = Offset(size.width / 2f, size.height * 0.44f),
                  radius = size.minDimension * 0.65f,
                ),
              center = Offset(size.width / 2f, size.height * 0.44f),
              radius = size.minDimension * 0.65f,
            )
          }
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .testTag("startup_splash_overlay"),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(horizontal = 32.dp),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.size(144.dp)
              .scale(logoScale.value)
              .alpha(logoAlpha.value)
              .drawBehind {
                val strokeWidth = 4.dp.toPx()
                drawArc(
                  color = ElectricCyan.copy(alpha = 0.22f),
                  startAngle = 0f,
                  sweepAngle = 360f,
                  useCenter = false,
                  style = Stroke(width = strokeWidth),
                )
                drawArc(
                  brush =
                    Brush.sweepGradient(
                      colors = listOf(CobaltBlue, ElectricCyan, Color.White, ElectricCyan)
                    ),
                  startAngle = -90f,
                  sweepAngle = 360f * ringProgress.value,
                  useCenter = false,
                  style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
              },
        ) {
          Image(
            painter = painterResource(id = R.drawable.encodal_play_icon_1796204861732),
            contentDescription = "Encodal Player Logo",
            contentScale = ContentScale.Crop,
            modifier =
              Modifier.size(114.dp)
                .clip(RoundedCornerShape(28.dp))
                .border(1.5.dp, ElectricCyan.copy(alpha = 0.6f), RoundedCornerShape(28.dp)),
          )
        }

        Spacer(modifier = Modifier.height(26.dp))

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier =
            Modifier.alpha(textAlpha.value)
              .padding(top = textOffsetY.value.coerceAtLeast(0f).dp),
        ) {
          Text(
            text = "ENCODAL PLAYER",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
            color = Color.White,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "HD Hardware Media Hub",
            style = MaterialTheme.typography.bodyMedium,
            color = ElectricCyan.copy(alpha = 0.9f),
          )
          Spacer(modifier = Modifier.height(22.dp))
          Box(
            modifier =
              Modifier.width(120.dp)
                .height(3.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f)),
          ) {
            Box(
              modifier =
                Modifier.width((120f * ringProgress.value).dp)
                  .height(3.dp)
                  .clip(CircleShape)
                  .background(Brush.horizontalGradient(listOf(CobaltBlue, ElectricCyan))),
            )
          }
        }
      }
    }
  }
}
