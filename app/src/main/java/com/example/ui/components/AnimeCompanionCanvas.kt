package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import com.example.model.AnimeCompanion
import com.example.model.CompanionAccessory
import com.example.model.CompanionAnimStyle
import com.example.model.CompanionExpression
import com.example.model.HairStyle
import com.example.model.OutfitStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AnimeCompanionCanvas(
  companion: AnimeCompanion,
  expression: CompanionExpression,
  voiceAmplitude: Float = 0f,
  animationsEnabled: Boolean = true,
  scaleMultiplier: Float = 1.0f,
  backgroundEffect: String = "Sakura Glow",
  animStyleOverride: String = "Default",
  modifier: Modifier = Modifier
) {
  val transition = rememberInfiniteTransition(label = "companion_anim")

  val effectiveAnimStyle = when (animStyleOverride) {
    "Bouncy" -> CompanionAnimStyle.BOUNCY
    "Floaty" -> CompanionAnimStyle.FLOATY
    "Cyber Pulse" -> CompanionAnimStyle.CYBER_PULSE
    "Orbital" -> CompanionAnimStyle.ORBITAL
    "Serene" -> CompanionAnimStyle.SERENE
    else -> companion.animStyle
  }

  val breathCycle by transition.animateFloat(
    initialValue = 0f,
    targetValue = (2f * PI).toFloat(),
    animationSpec = infiniteRepeatable(
      animation = tween(
        durationMillis = when (expression) {
          CompanionExpression.TALKING -> 900
          CompanionExpression.SLEEP -> 3600
          CompanionExpression.HAPPY -> 1300
          else -> when (effectiveAnimStyle) {
            CompanionAnimStyle.BOUNCY -> 1600
            CompanionAnimStyle.CYBER_PULSE -> 1400
            CompanionAnimStyle.FLOATY -> 2600
            CompanionAnimStyle.ORBITAL -> 2200
            CompanionAnimStyle.SERENE -> 3000
          }
        },
        easing = LinearEasing
      ),
      repeatMode = RepeatMode.Restart
    ),
    label = "breath_cycle"
  )

  val blinkProgress by transition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 3600, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "blink"
  )

  val mouthCycle by transition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 260, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "mouth"
  )

  val phase = if (animationsEnabled) breathCycle else 0.5f
  val isBlinking = animationsEnabled && (blinkProgress > 0.94f)
  val mouthOpen = when (expression) {
    CompanionExpression.TALKING -> (0.35f + 0.65f * mouthCycle + voiceAmplitude * 0.35f).coerceIn(0.15f, 1f)
    CompanionExpression.SURPRISED -> 0.85f
    CompanionExpression.HAPPY -> 0.35f
    else -> 0f
  }

  Canvas(modifier = modifier.fillMaxSize()) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f

    val hairCol = Color(companion.hairColorHex)
    val hairHigh = Color(companion.hairHighlightHex)
    val eyeCol = Color(companion.eyeColorHex)
    val skinCol = Color(companion.skinColorHex)
    val outfitCol = Color(companion.outfitPrimaryHex)
    val accentCol = Color(companion.outfitAccentHex)
    val auraCol = Color(companion.auraColorHex)
    val alphaMult = if (companion.isHolographic) 0.88f else 1f

    // Background Aura Effect
    drawCompanionAura(
      cx = cx,
      cy = cy,
      radius = size.minDimension * 0.48f,
      auraCol = auraCol,
      accentCol = accentCol,
      phase = phase,
      backgroundEffect = backgroundEffect,
      expression = expression
    )

    val bobOffsetY = when (effectiveAnimStyle) {
      CompanionAnimStyle.BOUNCY -> sin(phase * 2f) * size.minDimension * 0.025f
      CompanionAnimStyle.FLOATY -> sin(phase) * size.minDimension * 0.032f
      CompanionAnimStyle.ORBITAL -> sin(phase) * size.minDimension * 0.02f
      CompanionAnimStyle.CYBER_PULSE -> sin(phase * 2f) * size.minDimension * 0.014f
      CompanionAnimStyle.SERENE -> sin(phase) * size.minDimension * 0.012f
    }

    val headTiltDeg = when (expression) {
      CompanionExpression.THINKING -> 7f + sin(phase) * 2f
      CompanionExpression.LISTENING -> -5f + sin(phase) * 1.5f
      CompanionExpression.HAPPY -> sin(phase * 2f) * 4f
      else -> sin(phase) * 1.8f
    }

    val totalScale = scaleMultiplier.coerceIn(0.75f, 1.2f) * (if (companion.isChibiProportions) 1.04f else 1.0f)

    scale(scale = totalScale, pivot = Offset(cx, cy)) {
      val unit = size.minDimension * 0.34f
      val headCy = cy - unit * 0.14f + bobOffsetY

      if (companion.isMinimalist) {
        drawMinimalistCompanion(
          cx = cx,
          cy = headCy,
          unit = unit,
          primary = hairCol,
          accent = accentCol,
          eyeCol = eyeCol,
          auraCol = auraCol,
          expression = expression,
          isBlinking = isBlinking,
          mouthOpen = mouthOpen,
          phase = phase
        )
        return@scale
      }

      rotate(degrees = headTiltDeg, pivot = Offset(cx, headCy + unit * 0.55f)) {
        // Accessory behind head (Wings / Halo)
        if (companion.accessory == CompanionAccessory.HOLO_WINGS) {
          drawHoloWings(cx, headCy + unit * 0.45f, unit, auraCol, accentCol, phase)
        }
        if (companion.accessory == CompanionAccessory.HALO_RING) {
          drawOvalHalo(cx, headCy - unit * 1.08f, unit, auraCol, phase)
        }

        // Back Hair Layer
        if (!companion.isRoboticChassis) {
          drawBackHair(cx, headCy, unit, companion.hairStyle, hairCol, hairHigh, phase, alphaMult)
        }

        // Outfit Torso & Neck
        drawOutfitTorso(
          cx = cx,
          topY = headCy + unit * 0.58f,
          unit = unit,
          outfitStyle = companion.outfitStyle,
          outfitCol = outfitCol,
          accentCol = accentCol,
          skinCol = skinCol,
          alphaMult = alphaMult
        )

        // Elf Ears or Cat/Fox Ears behind/top of head
        when (companion.accessory) {
          CompanionAccessory.CAT_EARS -> drawAnimalEars(cx, headCy, unit, hairCol, accentCol, isFox = false, phase = phase)
          CompanionAccessory.FOX_CHARM -> drawAnimalEars(cx, headCy, unit, hairCol, accentCol, isFox = true, phase = phase)
          CompanionAccessory.ELF_EARS -> drawElfEars(cx, headCy, unit, skinCol)
          CompanionAccessory.ANTENNA -> drawRobotAntenna(cx, headCy, unit, accentCol, auraCol, phase)
          else -> Unit
        }

        // Head / Face Base
        val headWidth = unit * (if (companion.isChibiProportions) 1.24f else 1.08f)
        val headHeight = unit * (if (companion.isChibiProportions) 1.12f else 1.14f)

        drawOval(
          brush = Brush.verticalGradient(
            colors = listOf(skinCol, skinCol.copy(alpha = 0.94f * alphaMult)),
            startY = headCy - headHeight * 0.55f,
            endY = headCy + headHeight * 0.55f
          ),
          topLeft = Offset(cx - headWidth * 0.5f, headCy - headHeight * 0.52f),
          size = Size(headWidth, headHeight)
        )

        if (companion.isRoboticChassis) {
          // Sleek dark visor face panel for Robot Assistants
          drawRoundRect(
            color = Color(0xFF090D16),
            topLeft = Offset(cx - headWidth * 0.40f, headCy - headHeight * 0.18f),
            size = Size(headWidth * 0.80f, headHeight * 0.44f),
            cornerRadius = CornerRadius(unit * 0.22f, unit * 0.22f)
          )
          drawRoundRect(
            color = accentCol.copy(alpha = 0.7f),
            topLeft = Offset(cx - headWidth * 0.40f, headCy - headHeight * 0.18f),
            size = Size(headWidth * 0.80f, headHeight * 0.44f),
            cornerRadius = CornerRadius(unit * 0.22f, unit * 0.22f),
            style = Stroke(width = unit * 0.045f)
          )
        } else {
          // Soft blush cheeks
          val blushAlpha = if (expression == CompanionExpression.HAPPY) 0.55f else 0.28f
          drawOval(
            color = Color(0xFFFF6B8B).copy(alpha = blushAlpha),
            topLeft = Offset(cx - headWidth * 0.34f, headCy + headHeight * 0.07f),
            size = Size(unit * 0.22f, unit * 0.11f)
          )
          drawOval(
            color = Color(0xFFFF6B8B).copy(alpha = blushAlpha),
            topLeft = Offset(cx + headWidth * 0.12f, headCy + headHeight * 0.07f),
            size = Size(unit * 0.22f, unit * 0.11f)
          )
        }

        // Expressive Anime Eyes (or LED Visor Eyes)
        drawExpressiveEyes(
          cx = cx,
          eyeY = headCy + headHeight * 0.01f,
          unit = unit,
          eyeCol = eyeCol,
          expression = expression,
          isBlinking = isBlinking,
          isRobotic = companion.isRoboticChassis,
          isChibi = companion.isChibiProportions,
          phase = phase
        )

        // Mouth
        drawExpressiveMouth(
          cx = cx,
          mouthY = headCy + headHeight * 0.25f,
          unit = unit,
          expression = expression,
          mouthOpen = mouthOpen,
          isRobotic = companion.isRoboticChassis,
          accentCol = accentCol
        )

        // Front Hair Bangs / Mecha Helmet Crest
        drawFrontHair(
          cx = cx,
          headCy = headCy,
          headWidth = headWidth,
          headHeight = headHeight,
          unit = unit,
          hairStyle = companion.hairStyle,
          hairCol = hairCol,
          hairHigh = hairHigh,
          accentCol = accentCol,
          alphaMult = alphaMult
        )

        // Front Accessories (Headset, Ribbon Bow, Star Hairpin)
        when (companion.accessory) {
          CompanionAccessory.CYBER_HEADSET -> drawCyberHeadset(cx, headCy, headWidth, unit, accentCol, auraCol)
          CompanionAccessory.RIBBON_BOW -> drawRibbonBow(cx - headWidth * 0.32f, headCy - headHeight * 0.42f, unit, accentCol)
          CompanionAccessory.STAR_HAIRPIN -> drawStarPin(cx + headWidth * 0.26f, headCy - headHeight * 0.28f, unit, accentCol)
          else -> Unit
        }
      }

      // Expression Floating Indicators (Sleep Zzz, Thinking sparks, Happy hearts, Listening ripples)
      drawExpressionParticles(
        cx = cx,
        headCy = headCy,
        unit = unit,
        expression = expression,
        auraCol = auraCol,
        accentCol = accentCol,
        phase = phase
      )
    }
  }
}

private fun DrawScope.drawCompanionAura(
  cx: Float,
  cy: Float,
  radius: Float,
  auraCol: Color,
  accentCol: Color,
  phase: Float,
  backgroundEffect: String,
  expression: CompanionExpression
) {
  val glowAlpha = when (expression) {
    CompanionExpression.TALKING, CompanionExpression.LISTENING -> 0.42f
    CompanionExpression.SLEEP -> 0.16f
    else -> 0.28f
  }
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(auraCol.copy(alpha = glowAlpha), accentCol.copy(alpha = glowAlpha * 0.35f), Color.Transparent),
      center = Offset(cx, cy),
      radius = radius
    ),
    center = Offset(cx, cy),
    radius = radius
  )

  if (backgroundEffect.contains("Holo", ignoreCase = true) || backgroundEffect.contains("Cyber", ignoreCase = true)) {
    drawCircle(
      color = auraCol.copy(alpha = 0.28f),
      radius = radius * 0.86f,
      center = Offset(cx, cy),
      style = Stroke(width = 2f)
    )
  }
  for (i in 0..4) {
    val a = phase + i * 1.25f
    val px = cx + cos(a) * radius * 0.78f
    val py = cy + sin(a * 1.3f) * radius * 0.65f
    drawCircle(
      color = (if (i % 2 == 0) auraCol else Color.White).copy(alpha = 0.55f),
      radius = radius * 0.03f,
      center = Offset(px, py)
    )
  }
}

private fun DrawScope.drawBackHair(
  cx: Float,
  headCy: Float,
  unit: Float,
  hairStyle: HairStyle,
  hairCol: Color,
  hairHigh: Color,
  phase: Float,
  alphaMult: Float
) {
  val sway = sin(phase) * unit * 0.04f
  val c = hairCol.copy(alpha = alphaMult)
  val hi = hairHigh.copy(alpha = 0.45f * alphaMult)

  when (hairStyle) {
    HairStyle.LONG_TWIN_TAILS -> {
      // Twin tails left & right
      for (dir in listOf(-1f, 1f)) {
        val tailPath = Path().apply {
          moveTo(cx + dir * unit * 0.46f, headCy - unit * 0.22f)
          quadraticTo(
            cx + dir * unit * 0.92f + sway, headCy + unit * 0.25f,
            cx + dir * unit * 0.72f + sway * 1.4f, headCy + unit * 1.05f
          )
          quadraticTo(
            cx + dir * unit * 0.46f + sway, headCy + unit * 0.58f,
            cx + dir * unit * 0.36f, headCy + unit * 0.08f
          )
          close()
        }
        drawPath(tailPath, color = c)
      }
    }
    HairStyle.HIGH_PONYTAIL -> {
      val tailPath = Path().apply {
        moveTo(cx + unit * 0.12f, headCy - unit * 0.56f)
        quadraticTo(cx + unit * 0.85f + sway, headCy - unit * 0.35f, cx + unit * 0.64f + sway, headCy + unit * 0.88f)
        quadraticTo(cx + unit * 0.34f, headCy + unit * 0.25f, cx + unit * 0.05f, headCy - unit * 0.38f)
        close()
      }
      drawPath(tailPath, color = c)
    }
    HairStyle.FLOWING_WAVES, HairStyle.ELF_LONG, HairStyle.HOLO_CROWN -> {
      val backPath = Path().apply {
        moveTo(cx - unit * 0.66f, headCy - unit * 0.25f)
        quadraticTo(cx - unit * 0.82f + sway, headCy + unit * 0.62f, cx - unit * 0.52f + sway, headCy + unit * 1.08f)
        lineTo(cx + unit * 0.52f + sway, headCy + unit * 1.08f)
        quadraticTo(cx + unit * 0.82f + sway, headCy + unit * 0.62f, cx + unit * 0.66f, headCy - unit * 0.25f)
        close()
      }
      drawPath(backPath, color = c)
      drawOval(color = hi, topLeft = Offset(cx - unit * 0.5f, headCy - unit * 0.52f), size = Size(unit, unit * 0.4f))
    }
    HairStyle.CHIBI_BUNS -> {
      drawCircle(color = c, radius = unit * 0.28f, center = Offset(cx - unit * 0.56f, headCy - unit * 0.45f))
      drawCircle(color = c, radius = unit * 0.28f, center = Offset(cx + unit * 0.56f, headCy - unit * 0.45f))
    }
    HairStyle.BOB_CUT, HairStyle.CYBER_SIDE_SWEEP, HairStyle.FOX_EARS_HAIR -> {
      drawOval(
        color = c,
        topLeft = Offset(cx - unit * 0.64f, headCy - unit * 0.58f),
        size = Size(unit * 1.28f, unit * 1.24f)
      )
    }
    else -> {
      drawOval(
        color = c,
        topLeft = Offset(cx - unit * 0.58f, headCy - unit * 0.58f),
        size = Size(unit * 1.16f, unit * 1.06f)
      )
    }
  }
}

private fun DrawScope.drawFrontHair(
  cx: Float,
  headCy: Float,
  headWidth: Float,
  headHeight: Float,
  unit: Float,
  hairStyle: HairStyle,
  hairCol: Color,
  hairHigh: Color,
  accentCol: Color,
  alphaMult: Float
) {
  val c = hairCol.copy(alpha = alphaMult)
  val hi = hairHigh.copy(alpha = 0.65f * alphaMult)

  if (hairStyle == HairStyle.MECHA_VISOR) {
    // Sleek helmet dome
    drawArc(
      color = c,
      startAngle = 180f,
      sweepAngle = 180f,
      useCenter = true,
      topLeft = Offset(cx - headWidth * 0.54f, headCy - headHeight * 0.62f),
      size = Size(headWidth * 1.08f, headHeight * 0.85f)
    )
    drawLine(
      color = accentCol,
      start = Offset(cx, headCy - headHeight * 0.60f),
      end = Offset(cx, headCy - headHeight * 0.22f),
      strokeWidth = unit * 0.06f,
      cap = StrokeCap.Round
    )
    return
  }

  // Crown dome of hair
  drawArc(
    color = c,
    startAngle = 180f,
    sweepAngle = 180f,
    useCenter = true,
    topLeft = Offset(cx - headWidth * 0.55f, headCy - headHeight * 0.60f),
    size = Size(headWidth * 1.10f, headHeight * 0.72f)
  )

  // Anime bangs strands
  val bangCount = if (hairStyle == HairStyle.CYBER_SIDE_SWEEP) 3 else 5
  val bangSpan = headWidth * 0.94f
  val startX = cx - bangSpan / 2f
  for (i in 0 until bangCount) {
    val bx = startX + (i + 0.5f) * (bangSpan / bangCount)
    val len = unit * (0.28f + (i % 2) * 0.11f)
    val bangPath = Path().apply {
      moveTo(bx - unit * 0.13f, headCy - headHeight * 0.36f)
      lineTo(bx + (if (hairStyle == HairStyle.CYBER_SIDE_SWEEP) unit * 0.08f else 0f), headCy - headHeight * 0.32f + len)
      lineTo(bx + unit * 0.13f, headCy - headHeight * 0.36f)
      close()
    }
    drawPath(bangPath, color = c)
  }

  // Hair shine arc
  drawArc(
    color = hi,
    startAngle = 205f,
    sweepAngle = 130f,
    useCenter = false,
    topLeft = Offset(cx - headWidth * 0.36f, headCy - headHeight * 0.45f),
    size = Size(headWidth * 0.72f, headHeight * 0.32f),
    style = Stroke(width = unit * 0.045f, cap = StrokeCap.Round)
  )

  if (hairStyle == HairStyle.HOLO_CROWN) {
    val crownPath = Path().apply {
      moveTo(cx - unit * 0.28f, headCy - headHeight * 0.54f)
      lineTo(cx - unit * 0.16f, headCy - headHeight * 0.75f)
      lineTo(cx, headCy - headHeight * 0.58f)
      lineTo(cx + unit * 0.16f, headCy - headHeight * 0.75f)
      lineTo(cx + unit * 0.28f, headCy - headHeight * 0.54f)
    }
    drawPath(crownPath, color = accentCol, style = Stroke(width = unit * 0.04f, cap = StrokeCap.Round))
  }
}

private fun DrawScope.drawOutfitTorso(
  cx: Float,
  topY: Float,
  unit: Float,
  outfitStyle: OutfitStyle,
  outfitCol: Color,
  accentCol: Color,
  skinCol: Color,
  alphaMult: Float
) {
  // Neck
  drawRect(
    color = skinCol.copy(alpha = alphaMult),
    topLeft = Offset(cx - unit * 0.13f, topY - unit * 0.14f),
    size = Size(unit * 0.26f, unit * 0.24f)
  )

  val bodyPath = Path().apply {
    moveTo(cx - unit * 0.22f, topY)
    lineTo(cx - unit * 0.62f, topY + unit * 0.68f)
    lineTo(cx + unit * 0.62f, topY + unit * 0.68f)
    lineTo(cx + unit * 0.22f, topY)
    close()
  }
  drawPath(bodyPath, color = outfitCol.copy(alpha = alphaMult))

  when (outfitStyle) {
    OutfitStyle.SAILOR_UNIFORM, OutfitStyle.IDOL_STAGE -> {
      // V-collar + ribbon bow at chest
      val collar = Path().apply {
        moveTo(cx - unit * 0.26f, topY + unit * 0.04f)
        lineTo(cx, topY + unit * 0.34f)
        lineTo(cx + unit * 0.26f, topY + unit * 0.04f)
      }
      drawPath(collar, color = Color.White, style = Stroke(width = unit * 0.07f, cap = StrokeCap.Round))
      drawCircle(color = accentCol, radius = unit * 0.09f, center = Offset(cx, topY + unit * 0.32f))
    }
    OutfitStyle.MECHA_ARMOR, OutfitStyle.ANDROID_SUIT, OutfitStyle.CYBER_JACKET -> {
      // Glowing chest core & energy lines
      drawCircle(color = accentCol, radius = unit * 0.11f, center = Offset(cx, topY + unit * 0.32f))
      drawCircle(color = Color.White.copy(alpha = 0.85f), radius = unit * 0.05f, center = Offset(cx, topY + unit * 0.32f))
      drawLine(
        color = accentCol.copy(alpha = 0.7f),
        start = Offset(cx - unit * 0.36f, topY + unit * 0.22f),
        end = Offset(cx + unit * 0.36f, topY + unit * 0.22f),
        strokeWidth = unit * 0.035f
      )
    }
    else -> {
      drawLine(
        color = accentCol,
        start = Offset(cx - unit * 0.16f, topY + unit * 0.06f),
        end = Offset(cx, topY + unit * 0.42f),
        strokeWidth = unit * 0.06f,
        cap = StrokeCap.Round
      )
      drawLine(
        color = accentCol,
        start = Offset(cx + unit * 0.16f, topY + unit * 0.06f),
        end = Offset(cx, topY + unit * 0.42f),
        strokeWidth = unit * 0.06f,
        cap = StrokeCap.Round
      )
    }
  }
}

private fun DrawScope.drawExpressiveEyes(
  cx: Float,
  eyeY: Float,
  unit: Float,
  eyeCol: Color,
  expression: CompanionExpression,
  isBlinking: Boolean,
  isRobotic: Boolean,
  isChibi: Boolean,
  phase: Float
) {
  val eyeOffsetX = unit * (if (isChibi) 0.25f else 0.23f)
  val eyeW = unit * (if (isChibi) 0.22f else 0.19f)
  val eyeH = unit * (if (isChibi) 0.26f else 0.22f)
  val glanceX = if (expression == CompanionExpression.THINKING) sin(phase) * unit * 0.04f else 0f

  for (dir in listOf(-1f, 1f)) {
    val ex = cx + dir * eyeOffsetX
    when {
      expression == CompanionExpression.SLEEP || isBlinking -> {
        drawArc(
          color = if (isRobotic) eyeCol else Color(0xFF231820),
          startAngle = 15f,
          sweepAngle = 150f,
          useCenter = false,
          topLeft = Offset(ex - eyeW * 0.5f, eyeY - eyeH * 0.15f),
          size = Size(eyeW, eyeH * 0.45f),
          style = Stroke(width = unit * 0.045f, cap = StrokeCap.Round)
        )
      }
      expression == CompanionExpression.HAPPY -> {
        // Cheerful upward anime ^ ^ eyes
        drawArc(
          color = if (isRobotic) eyeCol else Color(0xFF231820),
          startAngle = 195f,
          sweepAngle = 150f,
          useCenter = false,
          topLeft = Offset(ex - eyeW * 0.5f, eyeY - eyeH * 0.25f),
          size = Size(eyeW, eyeH * 0.55f),
          style = Stroke(width = unit * 0.055f, cap = StrokeCap.Round)
        )
      }
      isRobotic -> {
        // Luminous LED eyes
        drawCircle(color = eyeCol, radius = eyeW * 0.42f, center = Offset(ex + glanceX, eyeY))
        drawCircle(color = Color.White, radius = eyeW * 0.18f, center = Offset(ex + glanceX - eyeW * 0.1f, eyeY - eyeW * 0.1f))
      }
      else -> {
        // Detailed anime sclera + iris + pupil + double catchlight
        val scaleMod = if (expression == CompanionExpression.SURPRISED || expression == CompanionExpression.LISTENING) 1.12f else 1.0f
        drawOval(
          color = Color.White,
          topLeft = Offset(ex - eyeW * 0.55f * scaleMod, eyeY - eyeH * 0.52f * scaleMod),
          size = Size(eyeW * 1.1f * scaleMod, eyeH * scaleMod)
        )
        drawOval(
          brush = Brush.verticalGradient(colors = listOf(eyeCol.copy(alpha = 0.85f), eyeCol, Color(0xFF1A0913))),
          topLeft = Offset(ex - eyeW * 0.40f + glanceX, eyeY - eyeH * 0.42f * scaleMod),
          size = Size(eyeW * 0.80f, eyeH * 0.84f * scaleMod)
        )
        drawCircle(
          color = Color(0xFF120810),
          radius = eyeW * 0.20f,
          center = Offset(ex + glanceX, eyeY + eyeH * 0.04f)
        )
        // Specular catchlights
        drawCircle(
          color = Color.White,
          radius = eyeW * 0.15f,
          center = Offset(ex - eyeW * 0.14f + glanceX, eyeY - eyeH * 0.18f)
        )
        drawCircle(
          color = Color.White.copy(alpha = 0.85f),
          radius = eyeW * 0.07f,
          center = Offset(ex + eyeW * 0.16f + glanceX, eyeY + eyeH * 0.18f)
        )
        // Upper eyelash
        drawArc(
          color = Color(0xFF1E1118),
          startAngle = 190f,
          sweepAngle = 160f,
          useCenter = false,
          topLeft = Offset(ex - eyeW * 0.58f, eyeY - eyeH * 0.56f),
          size = Size(eyeW * 1.16f, eyeH * 0.72f),
          style = Stroke(width = unit * 0.048f, cap = StrokeCap.Round)
        )
      }
    }
  }
}

private fun DrawScope.drawExpressiveMouth(
  cx: Float,
  mouthY: Float,
  unit: Float,
  expression: CompanionExpression,
  mouthOpen: Float,
  isRobotic: Boolean,
  accentCol: Color
) {
  val strokeCol = if (isRobotic) accentCol else Color(0xFF5A2538)
  when {
    mouthOpen > 0.12f -> {
      drawOval(
        color = if (isRobotic) accentCol else Color(0xFFBE123C),
        topLeft = Offset(cx - unit * 0.11f, mouthY - unit * 0.05f * mouthOpen),
        size = Size(unit * 0.22f, unit * (0.14f * mouthOpen).coerceAtLeast(0.05f))
      )
    }
    expression == CompanionExpression.SLEEP -> {
      drawLine(
        color = strokeCol,
        start = Offset(cx - unit * 0.06f, mouthY),
        end = Offset(cx + unit * 0.06f, mouthY),
        strokeWidth = unit * 0.03f,
        cap = StrokeCap.Round
      )
    }
    expression == CompanionExpression.THINKING -> {
      drawCircle(color = strokeCol, radius = unit * 0.03f, center = Offset(cx + unit * 0.04f, mouthY))
    }
    else -> {
      // Cute anime smile
      drawArc(
        color = strokeCol,
        startAngle = 18f,
        sweepAngle = 144f,
        useCenter = false,
        topLeft = Offset(cx - unit * 0.11f, mouthY - unit * 0.06f),
        size = Size(unit * 0.22f, unit * 0.12f),
        style = Stroke(width = unit * 0.035f, cap = StrokeCap.Round)
      )
    }
  }
}

private fun DrawScope.drawAnimalEars(
  cx: Float,
  headCy: Float,
  unit: Float,
  hairCol: Color,
  accentCol: Color,
  isFox: Boolean,
  phase: Float
) {
  val twitch = sin(phase * 2f) * unit * 0.02f
  val h = if (isFox) unit * 0.56f else unit * 0.42f
  for (dir in listOf(-1f, 1f)) {
    val ear = Path().apply {
      moveTo(cx + dir * unit * 0.22f, headCy - unit * 0.45f)
      lineTo(cx + dir * unit * 0.58f, headCy - unit * 0.48f - h + twitch)
      lineTo(cx + dir * unit * 0.48f, headCy - unit * 0.18f)
      close()
    }
    drawPath(ear, color = hairCol)
    val inner = Path().apply {
      moveTo(cx + dir * unit * 0.28f, headCy - unit * 0.42f)
      lineTo(cx + dir * unit * 0.51f, headCy - unit * 0.44f - h * 0.65f + twitch)
      lineTo(cx + dir * unit * 0.44f, headCy - unit * 0.24f)
      close()
    }
    drawPath(inner, color = accentCol.copy(alpha = 0.75f))
  }
}

private fun DrawScope.drawElfEars(cx: Float, headCy: Float, unit: Float, skinCol: Color) {
  for (dir in listOf(-1f, 1f)) {
    val ear = Path().apply {
      moveTo(cx + dir * unit * 0.48f, headCy - unit * 0.08f)
      lineTo(cx + dir * unit * 0.88f, headCy - unit * 0.24f)
      lineTo(cx + dir * unit * 0.50f, headCy + unit * 0.10f)
      close()
    }
    drawPath(ear, color = skinCol)
  }
}

private fun DrawScope.drawRobotAntenna(
  cx: Float,
  headCy: Float,
  unit: Float,
  accentCol: Color,
  auraCol: Color,
  phase: Float
) {
  val tipY = headCy - unit * 0.92f + sin(phase * 2f) * unit * 0.03f
  drawLine(
    color = accentCol,
    start = Offset(cx, headCy - unit * 0.55f),
    end = Offset(cx, tipY),
    strokeWidth = unit * 0.045f,
    cap = StrokeCap.Round
  )
  drawCircle(color = auraCol, radius = unit * 0.09f, center = Offset(cx, tipY))
  drawCircle(color = Color.White, radius = unit * 0.04f, center = Offset(cx, tipY))
}

private fun DrawScope.drawCyberHeadset(
  cx: Float,
  headCy: Float,
  headWidth: Float,
  unit: Float,
  accentCol: Color,
  auraCol: Color
) {
  drawArc(
    color = Color(0xFF1F2937),
    startAngle = 190f,
    sweepAngle = 160f,
    useCenter = false,
    topLeft = Offset(cx - headWidth * 0.58f, headCy - unit * 0.68f),
    size = Size(headWidth * 1.16f, unit * 0.95f),
    style = Stroke(width = unit * 0.07f, cap = StrokeCap.Round)
  )
  for (dir in listOf(-1f, 1f)) {
    drawRoundRect(
      color = Color(0xFF111827),
      topLeft = Offset(cx + dir * headWidth * 0.50f - unit * 0.08f, headCy - unit * 0.14f),
      size = Size(unit * 0.16f, unit * 0.34f),
      cornerRadius = CornerRadius(unit * 0.07f, unit * 0.07f)
    )
    drawCircle(
      color = auraCol,
      radius = unit * 0.045f,
      center = Offset(cx + dir * headWidth * 0.50f, headCy + unit * 0.03f)
    )
  }
}

private fun DrawScope.drawRibbonBow(x: Float, y: Float, unit: Float, color: Color) {
  val left = Path().apply {
    moveTo(x, y)
    lineTo(x - unit * 0.22f, y - unit * 0.12f)
    lineTo(x - unit * 0.16f, y + unit * 0.12f)
    close()
  }
  val right = Path().apply {
    moveTo(x, y)
    lineTo(x + unit * 0.22f, y - unit * 0.12f)
    lineTo(x + unit * 0.16f, y + unit * 0.12f)
    close()
  }
  drawPath(left, color = color)
  drawPath(right, color = color)
  drawCircle(color = Color.White, radius = unit * 0.055f, center = Offset(x, y))
}

private fun DrawScope.drawStarPin(x: Float, y: Float, unit: Float, color: Color) {
  val rOuter = unit * 0.13f
  val rInner = unit * 0.055f
  val path = Path()
  for (i in 0 until 10) {
    val r = if (i % 2 == 0) rOuter else rInner
    val angle = Math.toRadians((i * 36 - 90).toDouble())
    val px = x + (cos(angle) * r).toFloat()
    val py = y + (sin(angle) * r).toFloat()
    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
  }
  path.close()
  drawPath(path, color = color)
}

private fun DrawScope.drawHoloWings(
  cx: Float,
  cy: Float,
  unit: Float,
  auraCol: Color,
  accentCol: Color,
  phase: Float
) {
  val flap = sin(phase * 1.5f) * unit * 0.08f
  for (dir in listOf(-1f, 1f)) {
    val wing = Path().apply {
      moveTo(cx + dir * unit * 0.24f, cy)
      lineTo(cx + dir * unit * 1.15f, cy - unit * 0.48f + flap)
      lineTo(cx + dir * unit * 0.92f, cy + unit * 0.22f + flap * 0.5f)
      close()
    }
    drawPath(wing, color = auraCol.copy(alpha = 0.28f))
    drawPath(wing, color = accentCol.copy(alpha = 0.65f), style = Stroke(width = 2.5f))
  }
}

private fun DrawScope.drawOvalHalo(cx: Float, y: Float, unit: Float, auraCol: Color, phase: Float) {
  val floatY = y + sin(phase) * unit * 0.03f
  drawOval(
    color = auraCol.copy(alpha = 0.85f),
    topLeft = Offset(cx - unit * 0.42f, floatY),
    size = Size(unit * 0.84f, unit * 0.20f),
    style = Stroke(width = unit * 0.045f)
  )
}

private fun DrawScope.drawMinimalistCompanion(
  cx: Float,
  cy: Float,
  unit: Float,
  primary: Color,
  accent: Color,
  eyeCol: Color,
  auraCol: Color,
  expression: CompanionExpression,
  isBlinking: Boolean,
  mouthOpen: Float,
  phase: Float
) {
  drawCircle(
    brush = Brush.radialGradient(colors = listOf(primary, Color(0xFF060408))),
    radius = unit * 0.88f,
    center = Offset(cx, cy + unit * 0.08f)
  )
  drawCircle(
    color = auraCol,
    radius = unit * 0.88f,
    center = Offset(cx, cy + unit * 0.08f),
    style = Stroke(width = unit * 0.055f)
  )
  val eyeY = cy + unit * 0.02f
  for (dir in listOf(-1f, 1f)) {
    val ex = cx + dir * unit * 0.28f
    if (expression == CompanionExpression.SLEEP || isBlinking) {
      drawLine(
        color = eyeCol,
        start = Offset(ex - unit * 0.12f, eyeY),
        end = Offset(ex + unit * 0.12f, eyeY),
        strokeWidth = unit * 0.05f,
        cap = StrokeCap.Round
      )
    } else if (expression == CompanionExpression.HAPPY) {
      drawArc(
        color = eyeCol,
        startAngle = 195f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(ex - unit * 0.13f, eyeY - unit * 0.06f),
        size = Size(unit * 0.26f, unit * 0.16f),
        style = Stroke(width = unit * 0.055f, cap = StrokeCap.Round)
      )
    } else {
      drawOval(
        color = eyeCol,
        topLeft = Offset(ex - unit * 0.09f, eyeY - unit * 0.14f),
        size = Size(unit * 0.18f, unit * 0.28f)
      )
    }
  }
  if (mouthOpen > 0.15f) {
    drawOval(
      color = accent,
      topLeft = Offset(cx - unit * 0.12f, cy + unit * 0.26f),
      size = Size(unit * 0.24f, unit * 0.16f * mouthOpen)
    )
  }
  // Orbiting dot
  drawCircle(
    color = Color.White,
    radius = unit * 0.06f,
    center = Offset(cx + cos(phase * 2f) * unit * 1.02f, cy + sin(phase * 2f) * unit * 0.35f)
  )
}

private fun DrawScope.drawExpressionParticles(
  cx: Float,
  headCy: Float,
  unit: Float,
  expression: CompanionExpression,
  auraCol: Color,
  accentCol: Color,
  phase: Float
) {
  when (expression) {
    CompanionExpression.HAPPY -> {
      for (i in 0..2) {
        val px = cx + (i - 1) * unit * 0.55f
        val py = headCy - unit * (0.75f + 0.12f * ((sin(phase * 2f + i) + 1f) * 0.5f))
        drawCircle(color = accentCol.copy(alpha = 0.85f), radius = unit * 0.065f, center = Offset(px, py))
      }
    }
    CompanionExpression.THINKING -> {
      for (i in 0..2) {
        val r = unit * (0.04f + i * 0.025f)
        val px = cx + unit * (0.58f + i * 0.16f)
        val py = headCy - unit * (0.35f + i * 0.18f) + sin(phase * 2f + i) * unit * 0.03f
        drawCircle(color = auraCol.copy(alpha = 0.78f), radius = r, center = Offset(px, py))
      }
    }
    CompanionExpression.LISTENING -> {
      for (ring in 1..2) {
        val pulse = ((phase / (2f * PI.toFloat()) + ring * 0.5f) % 1f)
        drawCircle(
          color = auraCol.copy(alpha = (1f - pulse) * 0.55f),
          radius = unit * (0.85f + pulse * 0.45f),
          center = Offset(cx, headCy),
          style = Stroke(width = 2.5f)
        )
      }
    }
    CompanionExpression.SURPRISED -> {
      drawLine(
        color = accentCol,
        start = Offset(cx + unit * 0.65f, headCy - unit * 0.78f),
        end = Offset(cx + unit * 0.65f, headCy - unit * 0.52f),
        strokeWidth = unit * 0.06f,
        cap = StrokeCap.Round
      )
      drawCircle(color = accentCol, radius = unit * 0.035f, center = Offset(cx + unit * 0.65f, headCy - unit * 0.42f))
    }
    CompanionExpression.SLEEP -> {
      for (i in 0..2) {
        val py = headCy - unit * (0.5f + i * 0.22f) - ((phase / 6.28f) * unit * 0.12f)
        val px = cx + unit * (0.52f + i * 0.14f)
        drawCircle(color = Color.White.copy(alpha = 0.75f - i * 0.18f), radius = unit * (0.06f - i * 0.01f), center = Offset(px, py))
      }
    }
    else -> Unit
  }
}
