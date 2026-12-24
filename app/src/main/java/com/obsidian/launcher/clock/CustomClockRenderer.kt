package com.obsidian.launcher.clock

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.ui.components.SmokedGlassSurface
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CustomClockRenderer(
    spec: ClockSpec,
    batteryPct: Int = 100,
    modifier: Modifier = Modifier
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(spec.showSeconds, spec.smoothSweep) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(if (spec.smoothSweep) 50L else if (spec.showSeconds) 1000L else 15_000L)
        }
    }

    val primaryColor = remember(spec.primaryColorHex) {
        runCatching { Color(android.graphics.Color.parseColor(spec.primaryColorHex)) }.getOrDefault(Color(0xFFF5F5F7))
    }
    val secondaryColor = remember(spec.secondaryColorHex) {
        runCatching { Color(android.graphics.Color.parseColor(spec.secondaryColorHex)) }.getOrDefault(Color(0xFF8E8E93))
    }

    val cal = remember(nowMs) { Calendar.getInstance().apply { timeInMillis = nowMs } }
    val pattern = remember(spec.is24Hour, spec.showSeconds) {
        when {
            spec.is24Hour && spec.showSeconds -> "HH:mm:ss"
            spec.is24Hour -> "HH:mm"
            spec.showSeconds -> "h:mm:ss"
            else -> "h:mm"
        }
    }
    val timeText = remember(nowMs, pattern) { SimpleDateFormat(pattern, Locale.getDefault()).format(Date(nowMs)) }
    val dateText = remember(nowMs) { SimpleDateFormat("EEE, MMM dd", Locale.getDefault()).format(Date(nowMs)).uppercase(Locale.getDefault()) }

    val content: @Composable () -> Unit = {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            when (spec.style) {
                ClockStyle.ANALOG_MINIMAL, ClockStyle.ANALOG_ROMAN -> {
                    val dialSize = (156f * spec.sizeScale).dp
                    Canvas(modifier = Modifier.size(dialSize)) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension / 2f - 4.dp.toPx()
                        drawCircle(color = secondaryColor.copy(alpha = 0.4f), radius = r, center = c, style = Stroke(1.2.dp.toPx()))
                        if (spec.showTicks) {
                            for (i in 0 until 12) {
                                val a = (i * 30.0 - 90.0) * PI / 180.0
                                drawLine(
                                    color = secondaryColor,
                                    start = Offset(c.x + (r * 0.86f) * cos(a).toFloat(), c.y + (r * 0.86f) * sin(a).toFloat()),
                                    end = Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat()),
                                    strokeWidth = 1.5.dp.toPx()
                                )
                            }
                        }
                        val hr = ((cal.get(Calendar.HOUR) + cal.get(Calendar.MINUTE) / 60f) * 30.0 - 90.0) * PI / 180.0
                        val min = (cal.get(Calendar.MINUTE) * 6.0 - 90.0) * PI / 180.0
                        drawLine(primaryColor, c, Offset(c.x + r * 0.5f * cos(hr).toFloat(), c.y + r * 0.5f * sin(hr).toFloat()), 3.dp.toPx(), StrokeCap.Round)
                        drawLine(primaryColor, c, Offset(c.x + r * 0.78f * cos(min).toFloat(), c.y + r * 0.78f * sin(min).toFloat()), 2.dp.toPx(), StrokeCap.Round)
                    }
                }

                ClockStyle.ORBIT_RING -> {
                    val ringSize = (164f * spec.sizeScale).dp
                    Box(modifier = Modifier.size(ringSize), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.size(ringSize)) {
                            val stroke = 2.5.dp.toPx()
                            drawCircle(color = secondaryColor.copy(alpha = 0.25f), style = Stroke(stroke))
                            drawArc(
                                color = primaryColor,
                                startAngle = -90f,
                                sweepAngle = 360f * (batteryPct.coerceIn(0, 100) / 100f),
                                useCenter = false,
                                topLeft = Offset(stroke, stroke),
                                size = Size(size.width - stroke * 2, size.height - stroke * 2),
                                style = Stroke(stroke, cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = timeText,
                            color = primaryColor,
                            fontSize = (36f * spec.sizeScale).sp,
                            fontWeight = FontWeight(spec.fontWeight),
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                }

                ClockStyle.DIGITAL_STACKED -> {
                    val parts = timeText.split(":")
                    Text(
                        text = parts.getOrElse(0) { "00" },
                        color = primaryColor,
                        fontSize = (64f * spec.sizeScale).sp,
                        fontWeight = FontWeight(spec.fontWeight),
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                    Text(
                        text = parts.getOrElse(1) { "00" },
                        color = secondaryColor,
                        fontSize = (64f * spec.sizeScale).sp,
                        fontWeight = FontWeight(spec.fontWeight),
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }

                else -> {
                    Text(
                        text = timeText,
                        color = primaryColor,
                        fontSize = (64f * spec.sizeScale).sp,
                        fontWeight = FontWeight(spec.fontWeight),
                        letterSpacing = spec.letterSpacingSp.sp,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }

            if (spec.showDate) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (spec.showBatteryRing) "$dateText • $batteryPct%" else dateText,
                        color = secondaryColor,
                        fontSize = 12.sp,
                        letterSpacing = 1.4.sp,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }
        }
    }

    if (spec.showGlassCard) {
        SmokedGlassSurface(
            modifier = modifier,
            shape = RoundedCornerShape(spec.cardCornerDp.dp)
        ) {
            Box(modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp)) {
                content()
            }
        }
    } else {
        Box(modifier = modifier) {
            content()
        }
    }
}
