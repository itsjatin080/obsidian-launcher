package com.obsidian.launcher.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ObsidianBootSplash(
    modifier: Modifier = Modifier,
    fastMode: Boolean = true,
    onFinished: () -> Unit = {}
) {
    val outerSweep = remember { Animatable(0f) }
    val innerSweep = remember { Animatable(0f) }
    val shockProgress = remember { Animatable(0f) }
    val lockPulse = remember { Animatable(0f) }
    val exitProgress = remember { Animatable(0f) }

    val expoOut = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    val smoothInOut = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)

    LaunchedEffect(fastMode) {
        val scaleTime = if (fastMode) 0.58f else 1.0f
        coroutineScope {
            launch {
                shockProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween((620 * scaleTime).toInt(), easing = expoOut)
                )
            }
            launch {
                delay((90 * scaleTime).toLong())
                outerSweep.animateTo(
                    targetValue = 1f,
                    animationSpec = tween((820 * scaleTime).toInt(), easing = smoothInOut)
                )
            }
            launch {
                delay((180 * scaleTime).toLong())
                innerSweep.animateTo(
                    targetValue = 1f,
                    animationSpec = tween((760 * scaleTime).toInt(), easing = expoOut)
                )
            }
        }

        lockPulse.animateTo(
            targetValue = 1f,
            animationSpec = tween((260 * scaleTime).toInt(), easing = FastOutSlowInEasing)
        )
        lockPulse.animateTo(
            targetValue = 0f,
            animationSpec = tween((220 * scaleTime).toInt(), easing = FastOutSlowInEasing)
        )
        exitProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween((300 * scaleTime).toInt(), easing = CubicBezierEasing(0.7f, 0f, 0.84f, 0f))
        )
        onFinished()
    }

    val exit = exitProgress.value
    val pulse = lockPulse.value
    val contentScale = (1f + pulse * 0.045f) * (1f + exit * 0.36f)
    val contentAlpha = (1f - exit).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .graphicsLayer { alpha = contentAlpha },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(220.dp)
                .graphicsLayer {
                    scaleX = contentScale
                    scaleY = contentScale
                }
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = size.minDimension * 0.34f
            val outerStroke = outerRadius * 0.195f
            val innerRadius = outerRadius * 0.72f
            val innerStroke = (outerRadius * 0.032f).coerceAtLeast(3f)

            val glowRadius = outerRadius * (2.0f + pulse * 0.3f)
            val glowAlpha = 0.08f + pulse * 0.08f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = glowAlpha),
                        Color.White.copy(alpha = glowAlpha * 0.3f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = glowRadius
                ),
                radius = glowRadius,
                center = center
            )

            val sp = shockProgress.value
            if (sp > 0f && sp < 1f) {
                drawCircle(
                    color = Color.White.copy(alpha = (1f - sp) * 0.25f),
                    radius = outerRadius * (0.28f + sp * 1.45f),
                    center = center,
                    style = Stroke(width = ((1f - sp) * 4f).coerceAtLeast(1f))
                )
            }

            val iSweep = innerSweep.value
            if (iSweep > 0.005f) {
                val innerStart = -90f - (1f - iSweep) * 180f
                drawArc(
                    color = Color(0xFFB0B2B8).copy(alpha = 0.92f * iSweep),
                    startAngle = innerStart,
                    sweepAngle = -360f * iSweep,
                    useCenter = false,
                    topLeft = Offset(center.x - innerRadius, center.y - innerRadius),
                    size = Size(innerRadius * 2f, innerRadius * 2f),
                    style = Stroke(width = innerStroke, cap = StrokeCap.Round)
                )
            }

            val oSweep = outerSweep.value
            if (oSweep > 0.005f) {
                val startAngle = -90f + (1f - oSweep) * 28f
                val sweepAngle = 360f * oSweep
                drawArc(
                    color = Color.White,
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                    size = Size(outerRadius * 2f, outerRadius * 2f),
                    style = Stroke(
                        width = outerStroke,
                        cap = if (oSweep > 0.985f) StrokeCap.Butt else StrokeCap.Round
                    )
                )

                if (oSweep in 0.02f..0.98f) {
                    val endRad = (startAngle + sweepAngle) * PI / 180.0
                    val head = Offset(
                        x = center.x + (cos(endRad) * outerRadius).toFloat(),
                        y = center.y + (sin(endRad) * outerRadius).toFloat()
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, Color.White.copy(alpha = 0f)),
                            center = head,
                            radius = outerStroke * 1.4f
                        ),
                        radius = outerStroke * 1.4f,
                        center = head
                    )
                }
            }

            if (pulse > 0.05f) {
                rotate(degrees = pulse * 140f, pivot = center) {
                    drawArc(
                        color = Color.White.copy(alpha = pulse * 0.45f),
                        startAngle = -110f,
                        sweepAngle = 55f,
                        useCenter = false,
                        topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                        size = Size(outerRadius * 2f, outerRadius * 2f),
                        style = Stroke(width = outerStroke + 2f, cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}
