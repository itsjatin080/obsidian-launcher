package com.obsidian.launcher.ui.screens

import android.app.AlarmManager
import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun StandbyClockScreen(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var shiftX by remember { mutableIntStateOf(0) }
    var shiftY by remember { mutableIntStateOf(0) }
    var dimAlpha by remember { mutableFloatStateOf(1f) }

    val batteryPct = remember(nowMs) {
        val bm = context.getSystemService(BatteryManager::class.java)
        bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.coerceIn(0, 100) ?: 100
    }

    val nextAlarmText = remember(nowMs) {
        val am = context.getSystemService(AlarmManager::class.java)
        val trigger = am?.nextAlarmClock?.triggerTime ?: 0L
        if (trigger > 0L) {
            SimpleDateFormat("EEE HH:mm", Locale.getDefault()).format(Date(trigger))
        } else {
            null
        }
    }

    // Anti-burn-in pixel shift every 60s
    LaunchedEffect(Unit) {
        var tick = 0
        while (true) {
            nowMs = System.currentTimeMillis()
            tick++
            shiftX = ((tick % 5) - 2) * 2
            shiftY = (((tick / 2) % 5) - 2) * 2
            delay(60_000L)
        }
    }

    val is24h = DateFormat.is24HourFormat(context)
    val timeText = remember(nowMs, is24h) {
        SimpleDateFormat(if (is24h) "HH:mm" else "h:mm", Locale.getDefault()).format(Date(nowMs))
    }
    val dateText = remember(nowMs) {
        SimpleDateFormat("EEE, MMM dd", Locale.getDefault()).format(Date(nowMs)).uppercase(Locale.getDefault())
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianColors.PitchBlack)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onDismiss() })
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    dimAlpha = (dimAlpha - dragAmount / 600f).coerceIn(0.2f, 1f)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .offset { IntOffset(shiftX, shiftY) }
                .graphicsLayer { alpha = dimAlpha },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = timeText,
                color = ObsidianColors.LuminousWhite,
                fontSize = 82.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = (-1).sp,
                style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "$dateText • $batteryPct%",
                color = ObsidianColors.HairlineSilver,
                fontSize = 14.sp,
                letterSpacing = 1.6.sp
            )
            if (nextAlarmText != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "ALARM • $nextAlarmText",
                    color = ObsidianColors.HairlineSilver.copy(alpha = 0.7f),
                    fontSize = 11.sp,
                    letterSpacing = 1.4.sp
                )
            }
        }
    }
}
