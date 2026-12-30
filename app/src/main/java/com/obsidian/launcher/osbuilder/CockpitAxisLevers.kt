package com.obsidian.launcher.osbuilder

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot

@Composable
fun HorizontalAxisLever(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0.10f..0.90f,
    readout: String,
    enabled: Boolean = true,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var widthPx by remember { mutableFloatStateOf(1f) }
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)
    val frac = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val currentOnChange by rememberUpdatedState(onValueChange)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF141418))
            .border(0.5.dp, Color(0xFF282830), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Text(label, color = Color(0xFF6E6E73), fontSize = 9.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.CenterStart))
            Text(
                readout,
                color = if (enabled) Color(0xFFF5F5F7) else Color(0xFF55555C),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = Modifier.align(Alignment.CenterEnd)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(enabled, valueRange) {
                    if (!enabled) return@pointerInput
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val f = (change.position.x / widthPx).coerceIn(0f, 1f)
                        currentOnChange(valueRange.start + f * span)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(34.dp)) {
                val h = size.height
                val w = size.width
                val cy = h / 2f
                drawRoundRect(
                    color = Color(0xFF1E1E24),
                    topLeft = Offset(0f, cy - 3.dp.toPx()),
                    size = Size(w, 6.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                for (i in 0..8) {
                    val u = i / 8f
                    val tx = u * w
                    val isCenter = i == 4
                    drawLine(
                        color = if (isCenter) Color(0xFFF5F5F7).copy(alpha = 0.65f) else Color(0xFF33333B),
                        start = Offset(tx, cy - if (isCenter) 10.dp.toPx() else 6.dp.toPx()),
                        end = Offset(tx, cy + if (isCenter) 10.dp.toPx() else 6.dp.toPx()),
                        strokeWidth = if (isCenter) 1.5.dp.toPx() else 1.dp.toPx()
                    )
                }
                val hx = (frac * w).coerceIn(9.dp.toPx(), w - 9.dp.toPx())
                drawRoundRect(
                    color = if (enabled) Color(0xFF282830) else Color(0xFF1A1A20),
                    topLeft = Offset(hx - 9.dp.toPx(), cy - 11.dp.toPx()),
                    size = Size(18.dp.toPx(), 22.dp.toPx()),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                )
                drawLine(
                    color = if (enabled) Color(0xFF64D2FF) else Color(0xFF484850),
                    start = Offset(hx, cy - 7.dp.toPx()),
                    end = Offset(hx, cy + 7.dp.toPx()),
                    strokeWidth = 2.dp.toPx()
                )
            }
        }
    }
}

@Composable
fun VerticalAxisLever(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    readout: String,
    enabled: Boolean = true,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var heightPx by remember { mutableFloatStateOf(1f) }
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)
    val frac = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val currentOnChange by rememberUpdatedState(onValueChange)

    Column(
        modifier = modifier
            .width(56.dp)
            .height(148.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF141418))
            .border(0.5.dp, Color(0xFF282830), RoundedCornerShape(12.dp))
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(label, color = Color(0xFF6E6E73), fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
        Box(
            modifier = Modifier
                .weight(1f)
                .width(36.dp)
                .onSizeChanged { heightPx = it.height.toFloat().coerceAtLeast(1f) }
                .pointerInput(enabled, valueRange) {
                    if (!enabled) return@pointerInput
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val f = (1f - change.position.y / heightPx).coerceIn(0f, 1f)
                        currentOnChange(valueRange.start + f * span)
                    }
                }
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val cx = size.width / 2f
                val h = size.height
                drawRoundRect(
                    color = Color(0xFF1E1E24),
                    topLeft = Offset(cx - 3.dp.toPx(), 0f),
                    size = Size(6.dp.toPx(), h),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                val hy = (h * (1f - frac)).coerceIn(9.dp.toPx(), h - 9.dp.toPx())
                drawRoundRect(
                    color = if (enabled) Color(0xFF282830) else Color(0xFF1A1A20),
                    topLeft = Offset(cx - 12.dp.toPx(), hy - 8.dp.toPx()),
                    size = Size(24.dp.toPx(), 16.dp.toPx()),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                )
                drawLine(
                    color = if (enabled) Color(0xFF64D2FF) else Color(0xFF484850),
                    start = Offset(cx - 7.dp.toPx(), hy),
                    end = Offset(cx + 7.dp.toPx(), hy),
                    strokeWidth = 2.dp.toPx()
                )
            }
        }
        Text(
            readout,
            color = if (enabled) Color(0xFFF5F5F7) else Color(0xFF55555C),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
    }
}

@Composable
fun CockpitJoystick(
    enabled: Boolean,
    onStep: (dx: Float, dy: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val puckOffset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val currentOnStep by rememberUpdatedState(onStep)
    val maxRadiusPx = 32f

    LaunchedEffect(puckOffset.value, enabled) {
        if (!enabled) return@LaunchedEffect
        val mag = hypot(puckOffset.value.x, puckOffset.value.y)
        if (mag > 6f) {
            while (true) {
                val dx = (puckOffset.value.x / maxRadiusPx) * 0.006f
                val dy = (puckOffset.value.y / maxRadiusPx) * 0.006f
                currentOnStep(dx, dy)
                delay(28L)
            }
        }
    }

    Box(
        modifier = modifier
            .size(104.dp)
            .clip(CircleShape)
            .background(Color(0xFF141418))
            .border(0.8.dp, Color(0xFF2C2C34), CircleShape)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectDragGestures(
                    onDragEnd = {
                        scope.launch {
                            puckOffset.animateTo(
                                Offset.Zero,
                                spring(dampingRatio = 0.55f, stiffness = 420f)
                            )
                        }
                    },
                    onDragCancel = {
                        scope.launch { puckOffset.animateTo(Offset.Zero, spring()) }
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val raw = puckOffset.value + dragAmount
                        val dist = hypot(raw.x, raw.y)
                        val clamped = if (dist > maxRadiusPx) {
                            Offset(raw.x / dist * maxRadiusPx, raw.y / dist * maxRadiusPx)
                        } else raw
                        scope.launch { puckOffset.snapTo(clamped) }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(104.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            drawLine(Color(0xFF26262C), Offset(c.x - 36.dp.toPx(), c.y), Offset(c.x + 36.dp.toPx(), c.y), 0.8.dp.toPx())
            drawLine(Color(0xFF26262C), Offset(c.x, c.y - 36.dp.toPx()), Offset(c.x, c.y + 36.dp.toPx()), 0.8.dp.toPx())
            val p = c + puckOffset.value
            drawCircle(color = Color(0xFF26262E), radius = 16.dp.toPx(), center = p)
            drawCircle(
                color = if (enabled) Color(0xFFF5F5F7) else Color(0xFF484850),
                radius = 16.dp.toPx(),
                center = p,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2.dp.toPx())
            )
            drawCircle(color = if (enabled) Color(0xFF64D2FF) else Color(0xFF484850), radius = 3.dp.toPx(), center = p)
        }
    }
}
