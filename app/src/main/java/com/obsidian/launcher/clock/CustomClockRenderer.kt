package com.obsidian.launcher.clock

import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.obsidian.launcher.apps.AppNavSettingsStore
import com.obsidian.launcher.apps.MotionMode
import com.obsidian.launcher.ui.components.SmokedGlassSurface
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val DOT_DIGITS = mapOf(
    '0' to intArrayOf(0x1F, 0x11, 0x11, 0x11, 0x1F),
    '1' to intArrayOf(0x04, 0x0C, 0x04, 0x04, 0x0E),
    '2' to intArrayOf(0x1F, 0x01, 0x1F, 0x10, 0x1F),
    '3' to intArrayOf(0x1F, 0x01, 0x0F, 0x01, 0x1F),
    '4' to intArrayOf(0x11, 0x11, 0x1F, 0x01, 0x01),
    '5' to intArrayOf(0x1F, 0x10, 0x1F, 0x01, 0x1F),
    '6' to intArrayOf(0x1F, 0x10, 0x1F, 0x11, 0x1F),
    '7' to intArrayOf(0x1F, 0x01, 0x02, 0x04, 0x04),
    '8' to intArrayOf(0x1F, 0x11, 0x1F, 0x11, 0x1F),
    '9' to intArrayOf(0x1F, 0x11, 0x1F, 0x01, 0x1F),
    ':' to intArrayOf(0x00, 0x04, 0x00, 0x04, 0x00)
)

@Composable
fun CustomClockRenderer(
    spec: ClockSpec,
    batteryPct: Int? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val navSettings by AppNavSettingsStore.settings.collectAsState()
    val isInstant = navSettings.effectiveMotionMode(context) == MotionMode.OFF_INSTANT
    val spec = if (isInstant) spec.copy(smoothSweep = false, pulseColon = false) else spec
    val lifecycleOwner = LocalLifecycleOwner.current
    var isVisible by remember { mutableStateOf(true) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var liveBattery by remember { mutableIntStateOf(batteryPct ?: 100) }

    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) isVisible = true
            else if (event == Lifecycle.Event.ON_STOP) isVisible = false
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    LaunchedEffect(isVisible, spec.showSeconds, spec.smoothSweep) {
        while (isVisible) {
            nowMs = System.currentTimeMillis()
            if (batteryPct == null && (spec.showBatteryRing || spec.style == ClockStyle.BATTERY_RING_DUAL)) {
                val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val lvl = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
                if (lvl >= 0 && scale > 0) liveBattery = (lvl * 100) / scale
            }
            delay(if (spec.smoothSweep) 33L else 1000L)
        }
    }

    val colorSettings by com.obsidian.launcher.colors.ColorSettingsStore.settings.collectAsState()
    val primaryHex = if (colorSettings.clockColorHex != "#F5F5F7") colorSettings.clockColorHex else spec.primaryColorHex
    val secondaryHex = if (colorSettings.dateColorHex != "#8E8E93") colorSettings.dateColorHex else spec.secondaryColorHex
    val primaryColor = remember(primaryHex) {
        com.obsidian.launcher.colors.ColorSettingsStore.parseColor(primaryHex, ObsidianColors.LuminousWhite)
    }
    val secondaryColor = remember(secondaryHex) {
        com.obsidian.launcher.colors.ColorSettingsStore.parseColor(secondaryHex, ObsidianColors.HairlineSilver)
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
            modifier = Modifier.graphicsLayer { alpha = if (spec.nightDim) 0.7f else 1f },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            when (spec.style) {
                ClockStyle.ANALOG_MINIMAL, ClockStyle.ANALOG_ROMAN, ClockStyle.RADAR_SWEEP_ANALOG -> {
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
                        val sec = ((cal.get(Calendar.SECOND) + cal.get(Calendar.MILLISECOND) / 1000f) * 6.0 - 90.0) * PI / 180.0
                        drawLine(primaryColor, c, Offset(c.x + r * 0.5f * cos(hr).toFloat(), c.y + r * 0.5f * sin(hr).toFloat()), 3.dp.toPx(), StrokeCap.Round)
                        drawLine(primaryColor, c, Offset(c.x + r * 0.78f * cos(min).toFloat(), c.y + r * 0.78f * sin(min).toFloat()), 2.dp.toPx(), StrokeCap.Round)
                        if (spec.showSeconds || spec.style == ClockStyle.RADAR_SWEEP_ANALOG) {
                            drawLine(secondaryColor, c, Offset(c.x + r * 0.88f * cos(sec).toFloat(), c.y + r * 0.88f * sin(sec).toFloat()), 1.2.dp.toPx(), StrokeCap.Round)
                        }
                    }
                }

                ClockStyle.ORBIT_RING, ClockStyle.BATTERY_RING_DUAL -> {
                    val ringSize = (164f * spec.sizeScale).dp
                    Box(modifier = Modifier.size(ringSize), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.size(ringSize)) {
                            val stroke = 2.5.dp.toPx()
                            drawCircle(color = secondaryColor.copy(alpha = 0.25f), style = Stroke(stroke))
                            drawArc(
                                color = primaryColor,
                                startAngle = -90f,
                                sweepAngle = 360f * (liveBattery.coerceIn(0, 100) / 100f),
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

                ClockStyle.STACKED_VERTICAL -> {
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

                ClockStyle.DOT_MATRIX -> {
                    val chars = timeText.take(5)
                    Canvas(modifier = Modifier.size(width = (180f * spec.sizeScale).dp, height = (44f * spec.sizeScale).dp)) {
                        val dotR = 2.2.dp.toPx() * spec.sizeScale
                        val step = dotR * 3.1f
                        chars.forEachIndexed { ci, ch ->
                            val rows = DOT_DIGITS[ch] ?: return@forEachIndexed
                            val baseX = ci * step * 5.8f
                            rows.forEachIndexed { rIdx, mask ->
                                for (col in 0 until 5) {
                                    if ((mask shr (4 - col)) and 1 == 1) {
                                        drawCircle(
                                            color = primaryColor,
                                            radius = dotR,
                                            center = Offset(baseX + col * step + dotR, rIdx * step + dotR)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                ClockStyle.SPLIT_FLIP_CARD -> {
                    val parts = timeText.split(":")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        parts.take(2).forEach { part ->
                            SmokedGlassSurface(shape = RoundedCornerShape(14.dp)) {
                                Text(
                                    text = part,
                                    color = primaryColor,
                                    fontSize = (42f * spec.sizeScale).sp,
                                    fontWeight = FontWeight(spec.fontWeight),
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }

                ClockStyle.WORD_CLOCK -> {
                    val h = cal.get(Calendar.HOUR).let { if (it == 0) 12 else it }
                    val m = cal.get(Calendar.MINUTE)
                    Text(
                        text = "${numberToWord(h)}\n${if (m == 0) "O'Clock" else numberToWord(m)}",
                        color = primaryColor,
                        fontSize = (28f * spec.sizeScale).sp,
                        fontWeight = FontWeight(spec.fontWeight),
                        lineHeight = (34f * spec.sizeScale).sp
                    )
                }

                ClockStyle.OUTLINE_WIREFRAME -> {
                    Text(
                        text = timeText,
                        color = primaryColor.copy(alpha = 0.85f),
                        fontSize = (64f * spec.sizeScale).sp,
                        fontWeight = FontWeight(spec.fontWeight),
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }

                ClockStyle.EDITORIAL_DIVIDER, ClockStyle.HORIZON_LINE -> {
                    Text(
                        text = timeText,
                        color = primaryColor,
                        fontSize = (56f * spec.sizeScale).sp,
                        fontWeight = FontWeight(spec.fontWeight),
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .width(110.dp)
                            .height(1.dp)
                            .background(secondaryColor.copy(alpha = 0.6f))
                    )
                }

                ClockStyle.GLASS_PILL -> {
                    SmokedGlassSurface(shape = CircleShape) {
                        Text(
                            text = timeText,
                            color = primaryColor,
                            fontSize = (32f * spec.sizeScale).sp,
                            fontWeight = FontWeight(spec.fontWeight),
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp)
                        )
                    }
                }

                ClockStyle.TABULAR_HORIZONTAL, ClockStyle.CORNER_MICRO, ClockStyle.DESK_STANDBY_THIN -> {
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
                Text(
                    text = if (spec.showBatteryRing) "$dateText • $liveBattery%" else dateText,
                    color = secondaryColor,
                    fontSize = 12.sp,
                    letterSpacing = 1.4.sp,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }
    }

    if (spec.showGlassCard && spec.style != ClockStyle.GLASS_PILL && spec.style != ClockStyle.SPLIT_FLIP_CARD) {
        SmokedGlassSurface(modifier = modifier, shape = RoundedCornerShape(22.dp)) {
            Box(modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp)) { content() }
        }
    } else {
        Box(modifier = modifier) { content() }
    }
}

private fun numberToWord(n: Int): String {
    val ones = arrayOf("Zero", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten",
        "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen", "Seventeen", "Eighteen", "Nineteen")
    val tens = arrayOf("", "", "Twenty", "Thirty", "Forty", "Fifty")
    return when {
        n < 20 -> ones[n.coerceIn(0, 19)]
        else -> tens[(n / 10).coerceIn(2, 5)] + if (n % 10 != 0) " ${ones[n % 10]}" else ""
    }
}
