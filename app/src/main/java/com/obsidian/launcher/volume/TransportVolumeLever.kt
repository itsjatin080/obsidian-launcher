package com.obsidian.launcher.volume

import android.media.AudioManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.services.VolumeSyncRepository
import kotlin.math.roundToInt

@Composable
fun TransportVolumeLever(
    style: TransportLeverStyle,
    volumePercent: Int,
    streamType: Int = AudioManager.STREAM_MUSIC,
    modifier: Modifier = Modifier,
    leverWidth: Dp = 84.dp,
    leverHeight: Dp = 236.dp
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val fraction = (volumePercent / 100f).coerceIn(0f, 1f)
    var trackHeightPx by remember { mutableFloatStateOf(1f) }
    val currentStyle by rememberUpdatedState(style)
    val currentStream by rememberUpdatedState(streamType)

    fun applyTouchY(yPx: Float) {
        val frac = (1f - (yPx / trackHeightPx)).coerceIn(0f, 1f)
        val changed = VolumeSyncRepository.setStreamFraction(context, currentStream, frac)
        if (changed) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            TransportSoundEngine.playDetent(context, currentStyle, frac)
        }
    }

    val activeColor = if (fraction >= 0.85f) style.peakColor else style.accentColor
    val badgeText = when (style) {
        TransportLeverStyle.CAR_GEAR_STICK -> {
            if (volumePercent <= 0) "N" else "G${((fraction * 5f).roundToInt() + 1).coerceIn(1, 6)}"
        }
        TransportLeverStyle.JET_THROTTLE -> if (fraction >= 0.90f) "TOGA" else "$volumePercent%"
        else -> "$volumePercent%"
    }

    Column(
        modifier = modifier
            .width(leverWidth)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF0E0E12))
            .border(0.6.dp, Color(0xFF282830), RoundedCornerShape(22.dp))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = style.topTag,
            color = if (fraction >= 0.85f) style.peakColor else Color(0xFF6E6E73),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            style = TextStyle(fontFeatureSettings = "tnum")
        )

        Box(
            modifier = Modifier
                .width(62.dp)
                .height(leverHeight - 72.dp)
                .onSizeChanged { trackHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                .pointerInput(style, streamType) {
                    detectTapGestures { offset ->
                        VolumeSyncRepository.beginUserDrag()
                        applyTouchY(offset.y)
                        VolumeSyncRepository.endUserDrag(context)
                    }
                }
                .pointerInput(style, streamType) {
                    detectVerticalDragGestures(
                        onDragStart = { start ->
                            VolumeSyncRepository.beginUserDrag()
                            applyTouchY(start.y)
                        },
                        onDragEnd = { VolumeSyncRepository.endUserDrag(context) },
                        onDragCancel = { VolumeSyncRepository.endUserDrag(context) },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            applyTouchY(change.position.y)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cx = w / 2f
                val trackW = if (style == TransportLeverStyle.STUDIO_FADER) 3.dp.toPx() else 12.dp.toPx()

                drawRoundRect(
                    color = Color(0xFF18181E),
                    topLeft = Offset(cx - trackW / 2f, 0f),
                    size = Size(trackW, h),
                    cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
                )

                val steps = style.detentCount.coerceAtLeast(4)
                for (i in 0..steps) {
                    val u = i.toFloat() / steps.toFloat()
                    val y = h * (1f - u)
                    val isMajor = i == 0 || i == steps || i == steps / 2
                    val tickLen = if (isMajor) 14.dp.toPx() else 8.dp.toPx()
                    val tickColor = if (u <= fraction) activeColor.copy(alpha = 0.85f) else Color(0xFF33333B)
                    drawLine(
                        color = tickColor,
                        start = Offset(cx - trackW / 2f - 4.dp.toPx() - tickLen, y),
                        end = Offset(cx - trackW / 2f - 4.dp.toPx(), y),
                        strokeWidth = if (isMajor) 1.6.dp.toPx() else 1.dp.toPx()
                    )
                    drawLine(
                        color = tickColor,
                        start = Offset(cx + trackW / 2f + 4.dp.toPx(), y),
                        end = Offset(cx + trackW / 2f + 4.dp.toPx() + tickLen, y),
                        strokeWidth = if (isMajor) 1.6.dp.toPx() else 1.dp.toPx()
                    )
                }

                val fillTop = h * (1f - fraction)
                val fillHeight = (h - fillTop).coerceAtLeast(0f)
                if (fillHeight > 1f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(activeColor, style.accentColor.copy(alpha = 0.45f)),
                            startY = fillTop,
                            endY = h
                        ),
                        topLeft = Offset(cx - trackW / 2f, fillTop),
                        size = Size(trackW, fillHeight),
                        cornerRadius = CornerRadius(trackW / 2f, trackW / 2f)
                    )
                }

                val handleY = (h * (1f - fraction)).coerceIn(12.dp.toPx(), h - 12.dp.toPx())
                if (style == TransportLeverStyle.CAR_GEAR_STICK) {
                    drawCircle(
                        color = Color(0xFF232329),
                        radius = 18.dp.toPx(),
                        center = Offset(cx, handleY)
                    )
                    drawCircle(
                        color = activeColor,
                        radius = 16.dp.toPx(),
                        center = Offset(cx, handleY),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6.dp.toPx())
                    )
                } else {
                    val handleW = if (style == TransportLeverStyle.JET_THROTTLE) 52.dp.toPx() else 42.dp.toPx()
                    val handleH = 22.dp.toPx()
                    drawRoundRect(
                        color = Color(0xFF25252C),
                        topLeft = Offset(cx - handleW / 2f, handleY - handleH / 2f),
                        size = Size(handleW, handleH),
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                    )
                    drawRoundRect(
                        color = activeColor,
                        topLeft = Offset(cx - handleW * 0.34f, handleY - 1.5.dp.toPx()),
                        size = Size(handleW * 0.68f, 3.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (volumePercent == 0) Color(0xFFFF453A).copy(alpha = 0.22f) else Color(0xFF1A1A20))
                .clickable { VolumeSyncRepository.toggleMuteMusic(context) }
                .padding(horizontal = 10.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = badgeText,
                color = if (volumePercent == 0) Color(0xFFFF453A) else Color(0xFFF5F5F7),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
    }
}
