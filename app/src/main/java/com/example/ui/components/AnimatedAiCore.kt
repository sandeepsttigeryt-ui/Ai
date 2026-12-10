package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AiCoreState
import com.example.model.AnimeCompanion
import com.example.model.CompanionExpression
import com.example.ui.theme.CuteCrimson
import com.example.ui.theme.CuteDeepCrimson
import com.example.ui.theme.CuteMintGlow
import com.example.ui.theme.CuteObsidian
import com.example.ui.theme.CuteRosePink
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AnimatedAiCore(
  coreState: AiCoreState,
  voiceAmplitude: Float,
  animationsEnabled: Boolean,
  showCompanionInside: Boolean,
  companion: AnimeCompanion,
  companionScale: Float,
  onCoreClick: () -> Unit,
  onToggleModeClick: () -> Unit,
  modifier: Modifier = Modifier,
  orbSize: Dp = 204.dp
) {
  val transition = rememberInfiniteTransition(label = "ai_core")

  val wavePhase by transition.animateFloat(
    initialValue = 0f,
    targetValue = (2f * PI).toFloat(),
    animationSpec = infiniteRepeatable(
      animation = tween(
        durationMillis = when (coreState) {
          AiCoreState.SPEAKING -> 1300
          AiCoreState.LISTENING -> 1600
          AiCoreState.THINKING, AiCoreState.SEARCHING, AiCoreState.PROCESSING -> 1100
          AiCoreState.SLEEPING -> 4200
          else -> 2800
        },
        easing = LinearEasing
      ),
      repeatMode = RepeatMode.Restart
    ),
    label = "wave_phase"
  )

  val floatOffset by transition.animateFloat(
    initialValue = -5f,
    targetValue = 5f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "float_offset"
  )

  val orbitAngle by transition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(
        durationMillis = if (coreState == AiCoreState.THINKING || coreState == AiCoreState.SEARCHING) 2200 else 6500,
        easing = LinearEasing
      ),
      repeatMode = RepeatMode.Restart
    ),
    label = "orbit_angle"
  )

  val pulseScale by transition.animateFloat(
    initialValue = 0.96f,
    targetValue = 1.04f,
    animationSpec = infiniteRepeatable(
      animation = tween(
        durationMillis = if (coreState == AiCoreState.SPEAKING || coreState == AiCoreState.LISTENING) 700 else 1900,
        easing = FastOutSlowInEasing
      ),
      repeatMode = RepeatMode.Reverse
    ),
    label = "pulse_scale"
  )

  val phase = if (animationsEnabled) wavePhase else 0.8f
  val dy = if (animationsEnabled) floatOffset else 0f
  val orbRot = if (animationsEnabled) orbitAngle else 0f
  val pulse = if (animationsEnabled) pulseScale + voiceAmplitude * 0.08f else 1f

  val coreDesc = stringResource(R.string.cd_ai_core)
  val switchDesc = stringResource(R.string.cd_switch_companion)

  val activeExpression = when (coreState) {
    AiCoreState.IDLE -> CompanionExpression.IDLE
    AiCoreState.LISTENING -> CompanionExpression.LISTENING
    AiCoreState.THINKING, AiCoreState.PROCESSING, AiCoreState.SEARCHING -> CompanionExpression.THINKING
    AiCoreState.SPEAKING -> CompanionExpression.TALKING
    AiCoreState.PLAYING_MEDIA -> CompanionExpression.HAPPY
    AiCoreState.ERROR -> CompanionExpression.SURPRISED
    AiCoreState.SLEEPING -> CompanionExpression.SLEEP
  }

  Box(
    modifier = modifier
      .size(width = orbSize + 120.dp, height = orbSize + 36.dp),
    contentAlignment = Alignment.Center
  ) {
    // Flowing horizontal rose-pink light waves & outer glowing aura behind the orb
    Canvas(modifier = Modifier.fillMaxSize()) {
      val cx = size.width / 2f
      val cy = size.height / 2f + dy.dp.toPx() * 0.4f
      val r = (orbSize.toPx() / 2f) * pulse

      val waveIntensity = when (coreState) {
        AiCoreState.SPEAKING -> 1.35f + voiceAmplitude * 0.8f
        AiCoreState.LISTENING -> 1.15f + voiceAmplitude * 0.9f
        AiCoreState.SEARCHING, AiCoreState.THINKING, AiCoreState.PROCESSING -> 1.2f
        AiCoreState.SLEEPING -> 0.45f
        else -> 0.9f
      }

      // Soft radial pink/red ambient halo behind core
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            CuteRosePink.copy(alpha = 0.36f * waveIntensity.coerceAtMost(1.3f)),
            CuteCrimson.copy(alpha = 0.16f),
            Color.Transparent
          ),
          center = Offset(cx, cy),
          radius = r * 1.72f
        ),
        center = Offset(cx, cy),
        radius = r * 1.72f
      )

      // Flowing translucent silk ribbon waves sweeping horizontally behind the orb
      for (band in 0..3) {
        val path = Path()
        val amplitude = (16f + band * 9f) * waveIntensity
        val bandOffsetY = (band - 1.5f) * 14f
        val phaseShift = phase + band * 0.95f
        val steps = 48
        for (i in 0..steps) {
          val t = i.toFloat() / steps
          val x = t * size.width
          val envelope = sin(t * PI).toFloat()
          val y = cy + bandOffsetY +
            sin((t * 3.2f * PI + phaseShift).toDouble()).toFloat() * amplitude * envelope
          if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        val waveColor = when {
          coreState == AiCoreState.LISTENING && band % 2 == 1 -> CuteMintGlow
          coreState == AiCoreState.ERROR -> Color(0xFFFF3D00)
          else -> if (band % 2 == 0) CuteRosePink else CuteCrimson
        }
        drawPath(
          path = path,
          brush = Brush.horizontalGradient(
            colors = listOf(
              Color.Transparent,
              waveColor.copy(alpha = 0.24f - band * 0.04f),
              waveColor.copy(alpha = 0.34f - band * 0.05f),
              Color.Transparent
            )
          ),
          style = Stroke(width = (18f - band * 2.5f).dp.toPx(), cap = StrokeCap.Round)
        )
      }

      // Floating energy particles around the orb
      for (p in 0..7) {
        val pAngle = Math.toRadians((orbRot + p * 45f).toDouble())
        val dist = r * (1.16f + 0.12f * sin(phase + p))
        val px = cx + (cos(pAngle) * dist).toFloat()
        val py = cy + (sin(pAngle) * dist * 0.72f).toFloat()
        val dotColor = if (p % 3 == 0) CuteMintGlow else CuteRosePink
        drawCircle(
          color = dotColor.copy(alpha = 0.65f),
          radius = (2.5f + (p % 2) * 1.5f).dp.toPx(),
          center = Offset(px, py)
        )
      }
    }

    // Central Black & Deep-Red Glowing Orb (tappable)
    Box(
      modifier = Modifier
        .offset(y = dy.dp)
        .size(orbSize * pulse.coerceIn(0.94f, 1.08f))
        .clip(CircleShape)
        .testTag("ai_core_orb")
        .semantics { contentDescription = coreDesc }
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onCoreClick
        ),
      contentAlignment = Alignment.Center
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f

        // Outer luminous ring
        drawCircle(
          brush = Brush.sweepGradient(
            colors = listOf(
              CuteRosePink.copy(alpha = 0.9f),
              CuteCrimson.copy(alpha = 0.95f),
              if (coreState == AiCoreState.LISTENING) CuteMintGlow else CuteRosePink.copy(alpha = 0.6f),
              CuteCrimson,
              CuteRosePink.copy(alpha = 0.9f)
            ),
            center = center
          ),
          radius = radius - 3.dp.toPx(),
          style = Stroke(width = 5.dp.toPx())
        )

        // Obsidian + Deep Red Core Sphere
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              CuteObsidian,
              Color(0xFF19060D),
              CuteDeepCrimson,
              CuteCrimson.copy(alpha = 0.85f)
            ),
            center = center,
            radius = radius - 4.dp.toPx()
          ),
          radius = radius - 4.dp.toPx()
        )

        // Rotating futuristic orbital rings inside the sphere
        rotate(degrees = orbRot, pivot = center) {
          drawArc(
            color = CuteRosePink.copy(alpha = 0.45f),
            startAngle = 0f,
            sweepAngle = 110f,
            useCenter = false,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
            topLeft = Offset(radius * 0.16f, radius * 0.16f),
            size = androidx.compose.ui.geometry.Size(radius * 1.68f, radius * 1.68f)
          )
          drawArc(
            color = CuteMintGlow.copy(alpha = if (coreState == AiCoreState.LISTENING) 0.75f else 0.35f),
            startAngle = 180f,
            sweepAngle = 95f,
            useCenter = false,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
            topLeft = Offset(radius * 0.22f, radius * 0.22f),
            size = androidx.compose.ui.geometry.Size(radius * 1.56f, radius * 1.56f)
          )
        }

        if (!showCompanionInside) {
          // Futuristic Stylized "C" Core Emblem + Reactive Pulse Bars
          val emblemRadius = radius * 0.40f
          drawArc(
            brush = Brush.linearGradient(
              colors = listOf(CuteRosePink, CuteCrimson, Color(0xFFFF85A2))
            ),
            startAngle = 42f,
            sweepAngle = 276f,
            useCenter = false,
            style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round),
            topLeft = Offset(center.x - emblemRadius, center.y - emblemRadius),
            size = androidx.compose.ui.geometry.Size(emblemRadius * 2f, emblemRadius * 2f)
          )

          // Audio-reactive core star / pulse waves inside the C emblem
          val barCount = 5
          val barSpacing = 8.dp.toPx()
          val startX = center.x - ((barCount - 1) * barSpacing) / 2f
          for (b in 0 until barCount) {
            val dynamicH = when (coreState) {
              AiCoreState.SPEAKING, AiCoreState.LISTENING ->
                (10f + 22f * ((sin(phase * 2.2f + b * 0.9f) + 1f) * 0.5f) * (0.5f + voiceAmplitude)).dp.toPx()
              AiCoreState.THINKING, AiCoreState.SEARCHING, AiCoreState.PROCESSING ->
                (8f + 14f * ((sin(phase * 3f + b * 1.1f) + 1f) * 0.5f)).dp.toPx()
              AiCoreState.SLEEPING -> 4.dp.toPx()
              else -> (6f + 8f * ((sin(phase + b * 0.8f) + 1f) * 0.5f)).dp.toPx()
            }
            val bx = startX + b * barSpacing
            drawLine(
              color = if (coreState == AiCoreState.LISTENING && b == 2) CuteMintGlow else Color.White.copy(alpha = 0.92f),
              start = Offset(bx, center.y - dynamicH / 2f),
              end = Offset(bx, center.y + dynamicH / 2f),
              strokeWidth = 3.2.dp.toPx(),
              cap = StrokeCap.Round
            )
          }
        }
      }

      if (showCompanionInside) {
        AnimeCompanionCanvas(
          companion = companion,
          expression = activeExpression,
          voiceAmplitude = voiceAmplitude,
          animationsEnabled = animationsEnabled,
          scaleMultiplier = companionScale.coerceIn(0.8f, 1.15f),
          modifier = Modifier.size(orbSize * 0.86f)
        )
      }
    }

    // Floating dark circular quick-switch button at bottom-right of orb (just like reference)
    Surface(
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .offset(x = (-32).dp, y = (-6).dp)
        .size(48.dp)
        .testTag("toggle_core_companion_button"),
      shape = CircleShape,
      color = Color(0xFF1F1C24),
      shadowElevation = 8.dp,
      onClick = onToggleModeClick
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = if (showCompanionInside) Icons.Rounded.AutoAwesome else Icons.Rounded.FaceRetouchingNatural,
          contentDescription = switchDesc,
          tint = Color.White,
          modifier = Modifier.size(22.dp)
        )
      }
    }
  }
}
