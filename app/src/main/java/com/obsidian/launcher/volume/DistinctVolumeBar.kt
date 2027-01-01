package com.obsidian.launcher.volume

import android.media.AudioManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.services.VolumeSyncRepository
import kotlin.math.roundToInt

/**
 * Truly distinct visual silhouettes — NOT 1 vertical bar recolored 8 times.
 * Supported mode names match VolumeBarTemplate.name:
 *  - GLASS_PILL
 *  - MINIMAL_LINE
 *  - EQUALIZER_WAVE
 *  - DOT_MATRIX_LED
 */
@Composable
fun DistinctVolumeBar(
    mode: String,
    volumePercent: Int,
    accentColor: Color,
    streamType: Int = AudioManager.STREAM_MUSIC,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var trackHeightPx by remember { mutableFloatStateOf(1f) }
    val fraction = (volumePercent / 100f).coerceIn(0f, 1f)

    fun applyTouchY(yPx: Float) {
        val next = (1f - (yPx / trackHeightPx)).coerceIn(0f, 1f)
        VolumeSyncRepository.setStreamPercent(context, streamType, (next * 100f).roundToInt())
    }

    val gestureMod = Modifier
        .onSizeChanged { trackHeightPx = it.height.toFloat().coerceAtLeast(1f) }
        .pointerInput(mode, streamType) {
            detectTapGestures { offset -> applyTouchY(offset.y) }
        }
        .pointerInput(mode, streamType) {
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
        }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF0A0A0D).copy(alpha = 0.92f))
            .border(0.8.dp, Color(0xFF26262E), RoundedCornerShape(22.dp))
            .padding(horizontal = 10.dp, vertical = 12.dp)
    ) {
        Box(
            modifier = when (mode) {
                "MINIMAL_LINE" -> Modifier.width(36.dp).height(190.dp)
                "GLASS_PILL" -> Modifier.width(56.dp).height(190.dp)
                "EQUALIZER_WAVE" -> Modifier.width(66.dp).height(190.dp)
                else -> Modifier.width(58.dp).height(190.dp)
            }.then(gestureMod),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val fillTop = h * (1f - fraction)

                when (mode) {
                    "MINIMAL_LINE" -> {
                        val cx = w / 2f
                        drawLine(
                            color = Color(0xFF2C2C34),
                            start = Offset(cx, 8f),
                            end = Offset(cx, h - 8f),
                            strokeWidth = 3.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = accentColor,
                            start = Offset(cx, fillTop.coerceIn(8f, h - 8f)),
                            end = Offset(cx, h - 8f),
                            strokeWidth = 4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = Color(0xFFF5F5F7),
                            radius = 7.dp.toPx(),
                            center = Offset(cx, fillTop.coerceIn(10f, h - 10f))
                        )
                    }
                    "GLASS_PILL" -> {
                        drawRoundRect(
                            color = Color(0xFF18181F),
                            size = Size(w, h),
                            cornerRadius = CornerRadius(w / 2f, w / 2f)
                        )
                        if (h - fillTop > 2f) {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(accentColor, accentColor.copy(alpha = 0.55f)),
                                    startY = fillTop,
                                    endY = h
                                ),
                                topLeft = Offset(0f, fillTop),
                                size = Size(w, h - fillTop),
                                cornerRadius = CornerRadius(w / 2f, w / 2f)
                            )
                        }
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.16f),
                            size = Size(w, h),
                            cornerRadius = CornerRadius(w / 2f, w / 2f),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                    "EQUALIZER_WAVE" -> {
                        val bars = 14
                        val gap = 4.dp.toPx()
                        val barH = ((h - gap * (bars - 1)) / bars).coerceAtLeast(3f)
                        for (i in 0 until bars) {
                            val u = (i + 1).toFloat() / bars.toFloat()
                            val active = u <= fraction + 0.01f
                            val y = h - (i + 1) * barH - i * gap
                            val waveW = w * (0.48f + 0.52f * kotlin.math.sin(u * Math.PI).toFloat())
                            drawRoundRect(
                                color = if (active) accentColor else Color(0xFF23232B),
                                topLeft = Offset((w - waveW) / 2f, y),
                                size = Size(waveW, barH),
                                cornerRadius = CornerRadius(barH / 2f, barH / 2f)
                            )
                        }
                    }
                    else -> { // DOT_MATRIX_LED
                        val cols = 5
                        val rows = 16
                        val cellW = w / cols
                        val cellH = h / rows
                        val r = (minOf(cellW, cellH) * 0.30f).coerceAtLeast(2f)
                        for (row in 0 until rows) {
                            val u = (row + 1).toFloat() / rows.toFloat()
                            val lit = u <= fraction + 0.01f
                            val cy = h - (row + 0.5f) * cellH
                            val dotColor = when {
                                !lit -> Color(0xFF1F1F26)
                                u > 0.85f -> Color(0xFFFF453A)
                                u > 0.65f -> Color(0xFFFFD60A)
                                else -> accentColor
                            }
                            for (col in 0 until cols) {
                                val cx = (col + 0.5f) * cellW
                                drawCircle(color = dotColor, radius = r, center = Offset(cx, cy))
                            }
                        }
                    }
                }
            }
        }
        Text(
            text = "$volumePercent%",
            color = Color(0xFFF5F5F7),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}
