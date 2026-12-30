package com.obsidian.launcher.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.obsidian.launcher.apps.MotionMode
import com.obsidian.launcher.motion.MotionPresetStore
import com.obsidian.launcher.motion.ObsidianMotionEngine
import kotlin.math.sin
import kotlin.random.Random

data class DustParticle(
    val startX: Float,
    val startY: Float,
    val vx: Float,
    val vy: Float,
    val size: Float,
    val delay: Float,
    val alpha: Float,
    val spin: Float,
    val tint: Color
)

class DissolveController {
    var isDissolving by mutableStateOf(false)
        internal set
    private var pendingDone: (() -> Unit)? = null

    fun trigger(onDone: () -> Unit) {
        if (isDissolving) return
        pendingDone = onDone
        isDissolving = true
    }

    internal fun complete() {
        val cb = pendingDone
        pendingDone = null
        isDissolving = false
        cb?.invoke()
    }
}

@Composable
fun rememberDissolveController(): DissolveController = remember { DissolveController() }

@Composable
fun ParticleDissolveBox(
    dissolving: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    particleColor: Color = Color(0xFFF5F5F7),
    accentColor: Color = Color(0xFF8E8E93),
    durationMs: Int = 620,
    particleCount: Int = 90,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val motionSettings by MotionPresetStore.settings.collectAsState()
    val effectiveMode = ObsidianMotionEngine.effectiveMode(context, motionSettings)

    var size by remember { mutableStateOf(IntSize.Zero) }
    val progress = remember { Animatable(0f) }

    val particles = remember(size, dissolving) {
        if (!dissolving || size.width <= 0 || size.height <= 0) {
            emptyList()
        } else {
            val rnd = Random(size.width * 31 + size.height * 17)
            List(particleCount) { idx ->
                val tint = when {
                    idx % 10 < 6 -> particleColor
                    idx % 10 < 9 -> accentColor
                    else -> Color(0xFFD1D1D6)
                }
                DustParticle(
                    startX = rnd.nextFloat() * size.width,
                    startY = rnd.nextFloat() * size.height,
                    vx = (rnd.nextFloat() - 0.35f) * 90f,
                    vy = -20f - rnd.nextFloat() * 75f,
                    size = 2.2f + rnd.nextFloat() * 3.8f,
                    delay = rnd.nextFloat() * 0.28f,
                    alpha = 0.65f + rnd.nextFloat() * 0.35f,
                    spin = rnd.nextFloat() * 6.28f,
                    tint = tint
                )
            }
        }
    }

    LaunchedEffect(dissolving) {
        if (!dissolving) {
            progress.snapTo(0f)
            return@LaunchedEffect
        }
        when (effectiveMode) {
            MotionMode.OFF_INSTANT -> {
                onFinished()
            }
            MotionMode.REDUCED -> {
                progress.snapTo(0f)
                progress.animateTo(1f, tween(200, easing = FastOutSlowInEasing))
                onFinished()
            }
            MotionMode.FULL_120HZ -> {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                progress.snapTo(0f)
                progress.animateTo(1f, tween(durationMs, easing = FastOutSlowInEasing))
                onFinished()
            }
        }
    }

    val p = progress.value

    Box(
        modifier = modifier.onSizeChanged { size = it }
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                if (dissolving) {
                    alpha = (1f - p * 1.45f).coerceIn(0f, 1f)
                    val s = 1f - p * 0.04f
                    scaleX = s
                    scaleY = s
                    translationX = p * 12.dp.toPx()
                }
            }
        ) {
            content()
        }

        if (dissolving && effectiveMode == MotionMode.FULL_120HZ && particles.isNotEmpty()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                for (pt in particles) {
                    val localT = ((p - pt.delay) / (1f - pt.delay)).coerceIn(0f, 1f)
                    if (localT <= 0f || localT >= 1f) continue
                    val x = pt.startX + pt.vx * localT + sin(localT * 6f + pt.spin) * 14f
                    val y = pt.startY + pt.vy * localT - localT * localT * 48f
                    val r = pt.size * (1f - localT * 0.45f)
                    val a = pt.alpha * (1f - localT)
                    drawCircle(
                        color = pt.tint.copy(alpha = a.coerceIn(0f, 1f)),
                        radius = r,
                        center = Offset(x, y)
                    )
                }
            }
        }
    }
}
