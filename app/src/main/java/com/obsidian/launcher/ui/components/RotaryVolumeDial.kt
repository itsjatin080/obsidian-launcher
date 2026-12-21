package com.obsidian.launcher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun RotaryVolumeDial(
    visible: Boolean,
    volumePercent: Int,
    interactionTrigger: Long,
    onVolumeChange: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var secondsLeft by remember { mutableIntStateOf(5) }

    // 5000ms auto-hide timer that resets on every button press or finger drag
    LaunchedEffect(visible, interactionTrigger) {
        if (visible) {
            for (sec in 5 downTo 1) {
                secondsLeft = sec
                delay(1000L)
            }
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = slideInHorizontally(
            initialOffsetX = { fullWidth -> fullWidth },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ) + fadeIn(),
        exit = slideOutHorizontally(
            targetOffsetX = { fullWidth -> fullWidth },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium
            )
        ) + fadeOut()
    ) {
        val dialShape = RoundedCornerShape(topStart = 120.dp, bottomStart = 120.dp)
        val topLitBorder = Brush.verticalGradient(
            colors = listOf(
                ObsidianColors.HairlineSilver.copy(alpha = 0.6f),
                ObsidianColors.HairlineSilver.copy(alpha = 0.15f)
            )
        )

        Box(
            modifier = Modifier
                .size(width = 124.dp, height = 240.dp)
                .clip(dialShape)
                .background(ObsidianColors.SmokedGlass.copy(alpha = 0.86f))
                .border(width = 0.8.dp, brush = topLitBorder, shape = dialShape)
                .pointerInput(volumePercent) {
                    var accumulatedDelta = 0f
                    detectVerticalDragGestures { change, dragAmount ->
                        change.consume()
                        accumulatedDelta += dragAmount
                        val stepPx = 10f
                        if (kotlin.math.abs(accumulatedDelta) >= stepPx) {
                            val steps = (-accumulatedDelta / stepPx).roundToInt()
                            accumulatedDelta = 0f
                            val next = (volumePercent + steps).coerceIn(0, 100)
                            if (next != volumePercent) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onVolumeChange(next)
                            }
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width, size.height / 2f)
                val arcRadius = size.width * 0.78f
                val tickOuter = size.width * 0.90f
                val tickInner = size.width * 0.83f

                // Radial silver ticks along the left-facing semicircle (110 deg to 250 deg)
                val startDeg = 110f
                val sweepTotal = 140f
                val tickCount = 21
                for (i in 0 until tickCount) {
                    val deg = startDeg + (sweepTotal * i / (tickCount - 1))
                    val rad = deg * (PI / 180.0)
                    val cosA = cos(rad).toFloat()
                    val sinA = sin(rad).toFloat()
                    drawLine(
                        color = ObsidianColors.HairlineSilver.copy(alpha = 0.55f),
                        start = Offset(center.x + tickInner * cosA, center.y + tickInner * sinA),
                        end = Offset(center.x + tickOuter * cosA, center.y + tickOuter * sinA),
                        strokeWidth = 1.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Active white arc
                val activeSweep = sweepTotal * (volumePercent.coerceIn(0, 100) / 100f)
                drawArc(
                    color = ObsidianColors.LuminousWhite,
                    startAngle = startDeg,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                    size = Size(arcRadius * 2f, arcRadius * 2f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 16.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "${volumePercent}%",
                    color = ObsidianColors.LuminousWhite,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "VOL",
                    color = ObsidianColors.HairlineSilver,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 1.5.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ObsidianColors.PitchBlack.copy(alpha = 0.6f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${secondsLeft}s",
                        color = ObsidianColors.HairlineSilver,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        }
    }
}
