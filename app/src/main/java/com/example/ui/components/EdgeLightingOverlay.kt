package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.model.AiCoreState
import com.example.ui.theme.CuteCrimson
import com.example.ui.theme.CuteMintGlow
import com.example.ui.theme.CuteRosePink
import kotlin.math.sin

/**
 * Non-blocking dynamic edge lighting overlay around the phone perimeter.
 * Uses pure Canvas drawing without consuming any touch events.
 */
@Composable
fun EdgeLightingOverlay(
  enabled: Boolean,
  coreState: AiCoreState,
  brightness: Float,
  speedMultiplier: Float,
  voiceAmplitude: Float,
  animationsEnabled: Boolean,
  modifier: Modifier = Modifier
) {
  if (!enabled) return

  val effectiveSpeed = speedMultiplier.coerceIn(0.3f, 2.5f)
  val cycleDurationMs = ((when (coreState) {
    AiCoreState.SPEAKING -> 1800
    AiCoreState.LISTENING -> 2200
    AiCoreState.THINKING, AiCoreState.SEARCHING, AiCoreState.PROCESSING -> 1500
    AiCoreState.ERROR -> 1100
    AiCoreState.SLEEPING -> 5500
    else -> 3400
  }) / effectiveSpeed).toInt().coerceAtLeast(600)

  val transition = rememberInfiniteTransition(label = "edge_lighting")
  val rotation by transition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = cycleDurationMs, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "edge_rotation"
  )
  val pulse by transition.animateFloat(
    initialValue = 0.72f,
    targetValue = 1.0f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = (cycleDurationMs / 2).coerceAtLeast(400), easing = LinearEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "edge_pulse"
  )

  val angle = if (animationsEnabled) rotation else 35f
  val pulseFactor = if (animationsEnabled) pulse else 0.85f
  val alpha = (brightness.coerceIn(0.15f, 1.0f) * pulseFactor * (0.75f + voiceAmplitude * 0.25f))
    .coerceIn(0.1f, 1.0f)

  val colors = when (coreState) {
    AiCoreState.LISTENING -> listOf(
      CuteMintGlow.copy(alpha = alpha),
      CuteRosePink.copy(alpha = alpha * 0.88f),
      Color.White.copy(alpha = alpha * 0.6f),
      CuteMintGlow.copy(alpha = alpha),
      CuteCrimson.copy(alpha = alpha * 0.85f),
      CuteMintGlow.copy(alpha = alpha)
    )
    AiCoreState.SPEAKING -> listOf(
      CuteCrimson.copy(alpha = alpha),
      CuteRosePink.copy(alpha = alpha),
      Color.White.copy(alpha = alpha * 0.72f),
      CuteMintGlow.copy(alpha = alpha * 0.82f),
      CuteCrimson.copy(alpha = alpha)
    )
    AiCoreState.SEARCHING, AiCoreState.PROCESSING, AiCoreState.THINKING -> listOf(
      CuteRosePink.copy(alpha = alpha),
      CuteMintGlow.copy(alpha = alpha * 0.9f),
      CuteCrimson.copy(alpha = alpha * 0.9f),
      Color.White.copy(alpha = alpha * 0.65f),
      CuteRosePink.copy(alpha = alpha)
    )
    AiCoreState.ERROR -> listOf(
      Color(0xFFFF1744).copy(alpha = alpha),
      Color(0xFFFF6D00).copy(alpha = alpha * 0.8f),
      Color.White.copy(alpha = alpha * 0.45f),
      Color(0xFFFF1744).copy(alpha = alpha)
    )
    AiCoreState.SLEEPING -> listOf(
      CuteRosePink.copy(alpha = alpha * 0.35f),
      CuteMintGlow.copy(alpha = alpha * 0.28f),
      Color.White.copy(alpha = alpha * 0.2f),
      CuteRosePink.copy(alpha = alpha * 0.35f)
    )
    else -> listOf(
      CuteMintGlow.copy(alpha = alpha * 0.92f),
      CuteRosePink.copy(alpha = alpha * 0.88f),
      CuteCrimson.copy(alpha = alpha * 0.85f),
      Color.White.copy(alpha = alpha * 0.52f),
      CuteMintGlow.copy(alpha = alpha * 0.92f),
      CuteRosePink.copy(alpha = alpha * 0.85f),
      CuteMintGlow.copy(alpha = alpha * 0.92f)
    )
  }

  Canvas(modifier = modifier.fillMaxSize()) {
    val w = size.width
    val h = size.height
    val cornerPx = 34.dp.toPx()
    val strokeOuter = (14.dp.toPx() + voiceAmplitude * 8.dp.toPx())
    val strokeMid = (7.dp.toPx() + voiceAmplitude * 4.dp.toPx())
    val strokeSharp = 2.6.dp.toPx()

    val center = Offset(w / 2f, h / 2f)
    val sweepBrush = Brush.sweepGradient(
      colors = colors,
      center = center
    )

    rotate(degrees = angle, pivot = center) {
      // Soft wide ambient edge glow
      drawRoundRect(
        brush = sweepBrush,
        topLeft = Offset(-2f, -2f),
        size = Size(w + 4f, h + 4f),
        cornerRadius = CornerRadius(cornerPx, cornerPx),
        style = Stroke(width = strokeOuter),
        alpha = 0.26f * alpha
      )
      // Mid luminous edge aura
      drawRoundRect(
        brush = sweepBrush,
        topLeft = Offset(1f, 1f),
        size = Size(w - 2f, h - 2f),
        cornerRadius = CornerRadius(cornerPx, cornerPx),
        style = Stroke(width = strokeMid),
        alpha = 0.55f * alpha
      )
      // Crisp neon edge filament
      drawRoundRect(
        brush = sweepBrush,
        topLeft = Offset(2f, 2f),
        size = Size(w - 4f, h - 4f),
        cornerRadius = CornerRadius(cornerPx, cornerPx),
        style = Stroke(width = strokeSharp),
        alpha = 0.9f * alpha
      )
    }

    // Subtle side vertical breathing highlights matching the green side glow in reference
    val sideWave = (sin(Math.toRadians(angle.toDouble())).toFloat() + 1f) * 0.5f
    drawRect(
      brush = Brush.horizontalGradient(
        colors = listOf(
          CuteMintGlow.copy(alpha = (0.14f + sideWave * 0.08f) * alpha),
          Color.Transparent
        ),
        startX = 0f,
        endX = 28.dp.toPx()
      ),
      size = Size(28.dp.toPx(), h)
    )
    drawRect(
      brush = Brush.horizontalGradient(
        colors = listOf(
          Color.Transparent,
          CuteMintGlow.copy(alpha = (0.14f + (1f - sideWave) * 0.08f) * alpha)
        ),
        startX = w - 28.dp.toPx(),
        endX = w
      ),
      topLeft = Offset(w - 28.dp.toPx(), 0f),
      size = Size(28.dp.toPx(), h)
    )
  }
}
