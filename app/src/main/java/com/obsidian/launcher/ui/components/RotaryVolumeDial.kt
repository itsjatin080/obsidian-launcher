package com.obsidian.launcher.ui.components

import android.media.AudioManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.services.ObsidianHaptics
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun RotaryVolumeDial(
    visible: Boolean,
    volumePercent: Int,
    interactionTrigger: Long,
    holdSeconds: Int = 5,
    onVolumeChange: (Int) -> Unit,
    onInteraction: () -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val audioManager = remember { context.getSystemService(AudioManager::class.java) }
    val haptics = LocalHapticFeedback.current
    var secondsLeft by remember(holdSeconds) { mutableIntStateOf(holdSeconds) }
    var mixerExpanded by remember { mutableStateOf(false) }
    var fastHideAfterDrag by remember { mutableStateOf(false) }
    val currentVolume by rememberUpdatedState(volumePercent)

    // Auto-hide timer: holdSeconds on hardware press, 1800ms after finger drag release
    LaunchedEffect(visible, interactionTrigger, holdSeconds, fastHideAfterDrag) {
        if (visible) {
            if (fastHideAfterDrag && !mixerExpanded) {
                secondsLeft = 2
                delay(1800L)
                fastHideAfterDrag = false
                onDismiss()
            } else {
                for (sec in holdSeconds downTo 1) {
                    secondsLeft = sec
                    delay(1000L)
                }
                mixerExpanded = false
                onDismiss()
            }
        } else {
            mixerExpanded = false
            fastHideAfterDrag = false
        }
    }

    val slideProgress by animateFloatAsState(
        targetValue = if (visible) 0f else 1f,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "dialSlide"
    )

    val animatedPercent by animateFloatAsState(
        targetValue = volumePercent.coerceIn(0, 100).toFloat(),
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "dialSweep"
    )

    if (!visible && slideProgress > 0.98f) return

    val dialShape = RoundedCornerShape(topStart = 120.dp, bottomStart = 120.dp)
    val topLitBorder = remember {
        Brush.verticalGradient(
            colors = listOf(
                ObsidianColors.HairlineSilver.copy(alpha = 0.6f),
                ObsidianColors.HairlineSilver.copy(alpha = 0.15f)
            )
        )
    }

    Row(
        modifier = modifier.graphicsLayer {
            translationX = slideProgress * 400f
            alpha = (1f - slideProgress).coerceIn(0f, 1f)
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AnimatedVisibility(visible = mixerExpanded) {
            SmokedGlassSurface(
                modifier = Modifier.width(210.dp),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MixerSlider(
                        label = "Media",
                        stream = AudioManager.STREAM_MUSIC,
                        audioManager = audioManager,
                        externalPercent = volumePercent,
                        onExternalChange = onVolumeChange,
                        onInteraction = onInteraction
                    )
                    MixerSlider("Ring", AudioManager.STREAM_RING, audioManager, onInteraction = onInteraction)
                    MixerSlider("Alarm", AudioManager.STREAM_ALARM, audioManager, onInteraction = onInteraction)
                    MixerSlider("Notif", AudioManager.STREAM_NOTIFICATION, audioManager, onInteraction = onInteraction)
                }
            }
        }

        Box(
            modifier = Modifier
                .size(width = 124.dp, height = 240.dp)
            .clip(dialShape)
            .background(ObsidianColors.SmokedGlass.copy(alpha = 0.88f))
            .border(width = 0.8.dp, brush = topLitBorder, shape = dialShape)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onInteraction()
                    val delta = if (offset.y < size.height / 2f) 5 else -5
                    val next = (currentVolume + delta).coerceIn(0, 100)
                    if (next != currentVolume) {
                        ObsidianHaptics.tick(haptics)
                        onVolumeChange(next)
                    }
                }
            }
            .pointerInput(Unit) {
                var accumulatedDelta = 0f
                detectVerticalDragGestures(
                    onDragStart = {
                        accumulatedDelta = 0f
                        fastHideAfterDrag = false
                        onInteraction()
                    },
                    onDragEnd = {
                        fastHideAfterDrag = true
                        onInteraction()
                    }
                ) { change, dragAmount ->
                    change.consume()
                    onInteraction()
                    accumulatedDelta += dragAmount
                    val stepPx = 6f
                    if (abs(accumulatedDelta) >= stepPx) {
                        val steps = (-accumulatedDelta / stepPx).roundToInt()
                        accumulatedDelta = 0f
                        val next = (currentVolume + steps).coerceIn(0, 100)
                        if (next != currentVolume) {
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

            val activeSweep = sweepTotal * (animatedPercent / 100f)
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
                text = "${animatedPercent.roundToInt()}%",
                color = ObsidianColors.LuminousWhite,
                fontSize = 24.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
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
            Spacer(modifier = Modifier.height(6.dp))
            IconButton(
                onClick = {
                    onInteraction()
                    mixerExpanded = !mixerExpanded
                },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Volume Mixer",
                    tint = if (mixerExpanded) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
    }
}

@Composable
private fun MixerSlider(
    label: String,
    stream: Int,
    audioManager: AudioManager?,
    externalPercent: Int? = null,
    onExternalChange: ((Int) -> Unit)? = null,
    onInteraction: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val max = remember(stream) { audioManager?.getStreamMaxVolume(stream)?.coerceAtLeast(1) ?: 15 }
    var localPct by remember(stream) {
        val cur = audioManager?.getStreamVolume(stream) ?: 0
        mutableIntStateOf(((cur.toFloat() / max.toFloat()) * 100f).roundToInt().coerceIn(0, 100))
    }
    val pct = externalPercent ?: localPct

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, color = ObsidianColors.HairlineSilver, fontSize = 11.sp)
            Text(text = "$pct%", color = ObsidianColors.LuminousWhite, fontSize = 11.sp)
        }
        Slider(
            value = pct / 100f,
            onValueChange = { v ->
                onInteraction()
                val nextPct = (v * 100f).roundToInt().coerceIn(0, 100)
                if (nextPct != pct) {
                    ObsidianHaptics.tick(haptics)
                    if (onExternalChange != null) {
                        onExternalChange(nextPct)
                    } else {
                        localPct = nextPct
                        val target = ((nextPct / 100f) * max).roundToInt().coerceIn(0, max)
                        runCatching { audioManager?.setStreamVolume(stream, target, 0) }
                    }
                }
            },
            modifier = Modifier.height(24.dp),
            colors = SliderDefaults.colors(
                thumbColor = ObsidianColors.LuminousWhite,
                activeTrackColor = ObsidianColors.LuminousWhite,
                inactiveTrackColor = ObsidianColors.HairlineSilver.copy(alpha = 0.25f)
            )
        )
    }
}
