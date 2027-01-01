package com.obsidian.launcher.osbuilder

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.clock.ClockPresetStore
import com.obsidian.launcher.clock.CustomClockRenderer
import com.obsidian.launcher.compass.CompassPresetStore
import com.obsidian.launcher.compass.CompassRenderer
import com.obsidian.launcher.offline.OfflineSmartTools
import com.obsidian.launcher.services.ActiveNotificationItem
import com.obsidian.launcher.services.ClipboardNotesRepository
import com.obsidian.launcher.services.MediaState
import com.obsidian.launcher.services.TimerRepository
import com.obsidian.launcher.ui.components.DynamicIslandPill
import com.obsidian.launcher.ui.theme.ObsidianColors

@Composable
fun OsRealModuleRenderer(
    node: OsModuleNode,
    notifications: List<ActiveNotificationItem> = emptyList(),
    mediaState: MediaState = MediaState(),
    isBuilderPreview: Boolean = false,
    onOpenDrawer: () -> Unit = {},
    onOpenVoice: () -> Unit = {},
    onOpenCompass: () -> Unit = {},
    onOpenFocus: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clockSpec by ClockPresetStore.activeHomeClockId.collectAsState()
    val activeClock = remember(clockSpec) { ClockPresetStore.getHomeClock() }
    val compassSpec by CompassPresetStore.activeSpec.collectAsState()
    val timerState by TimerRepository.state.collectAsState()
    val noteText by ClipboardNotesRepository.note.collectAsState()

    val batteryInfo = remember {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 85
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        pct to charging
    }

    Box(
        modifier = modifier.graphicsLayer {
            scaleX = node.scale
            scaleY = node.scale
        }
    ) {
        when (node.type) {
            OsModuleType.CLOCK -> {
                CustomClockRenderer(spec = activeClock, batteryPct = batteryInfo.first)
            }
            OsModuleType.COMPASS -> {
                CompassRenderer(
                    spec = compassSpec.copy(enabled = true),
                    onClick = if (isBuilderPreview) null else onOpenCompass
                )
            }
            OsModuleType.DYNAMIC_ISLAND -> {
                if (notifications.isNotEmpty()) {
                    DynamicIslandPill(notifications = notifications)
                } else if (isBuilderPreview) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF141418))
                            .border(0.6.dp, Color(0xFF2E2E36), CircleShape)
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text("Dynamic Island", color = Color(0xFFF5F5F7), fontSize = 11.sp)
                    }
                }
            }
            OsModuleType.DAILY_QUOTE -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    OfflineSmartTools.todayHolidayOrNull()?.let { holiday ->
                        Text(holiday, color = Color(0xFF8E8E93), fontSize = 10.sp)
                    }
                    Text(
                        text = OfflineSmartTools.todayQuote(),
                        color = ObsidianColors.HairlineSilver,
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            OsModuleType.SEARCH_BAR -> {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFF121215).copy(alpha = 0.88f))
                        .border(0.6.dp, Color(0xFF2C2C32), CircleShape)
                        .clickable(enabled = !isBuilderPreview, onClick = onOpenDrawer)
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = Color(0xFF8E8E93), modifier = Modifier.size(16.dp))
                    Text("Search apps & tools", color = Color(0xFF8E8E93), fontSize = 13.sp)
                }
            }
            OsModuleType.VOICE_ORB -> {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF16161B))
                        .border(0.8.dp, Color(0xFFF5F5F7).copy(alpha = 0.6f), CircleShape)
                        .clickable(enabled = !isBuilderPreview, onClick = onOpenVoice),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = "Voice", tint = Color(0xFFF5F5F7), modifier = Modifier.size(20.dp))
                }
            }
            OsModuleType.APP_DOCK -> {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFF121215).copy(alpha = 0.86f))
                        .border(0.6.dp, Color(0xFF26262C), CircleShape)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("Phone", "Msgs", "Cam", "Apps").forEach { label ->
                        Text(
                            text = label,
                            color = Color(0xFFF5F5F7),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.clickable(enabled = !isBuilderPreview) {
                                when (label) {
                                    "Phone" -> runCatching {
                                        context.startActivity(Intent(Intent.ACTION_DIAL).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
                                    }
                                    "Msgs" -> runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("sms:")).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
                                    }.onFailure {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_MAIN).apply {
                                                addCategory(Intent.CATEGORY_APP_MESSAGING)
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            })
                                        }
                                    }
                                    "Cam" -> runCatching {
                                        context.startActivity(Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
                                    }
                                    else -> onOpenDrawer()
                                }
                            }
                        )
                    }
                }
            }
            OsModuleType.BATTERY_STATUS -> {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFF121215))
                        .border(0.6.dp, Color(0xFF26262C), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (batteryInfo.second) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                        contentDescription = null,
                        tint = Color(0xFFF5F5F7),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${batteryInfo.first}%${if (batteryInfo.second) " ⚡" else ""}",
                        color = Color(0xFFF5F5F7),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            OsModuleType.QUICK_TOGGLES -> {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF121215))
                        .border(0.6.dp, Color(0xFF26262C), RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Wifi, contentDescription = "Wi-Fi", tint = Color(0xFFF5F5F7), modifier = Modifier.size(17.dp))
                    Icon(Icons.Rounded.FlashlightOn, contentDescription = "Torch", tint = Color(0xFF8E8E93), modifier = Modifier.size(17.dp))
                    Icon(Icons.Rounded.VolumeOff, contentDescription = "Mute", tint = Color(0xFF8E8E93), modifier = Modifier.size(17.dp))
                }
            }
            OsModuleType.FOCUS_TIMER -> {
                val remainingSec = (timerState.remainingMs / 1000L).toInt().coerceAtLeast(0)
                val mins = remainingSec / 60
                val secs = remainingSec % 60
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFF121215))
                        .border(0.6.dp, Color(0xFF26262C), CircleShape)
                        .clickable(enabled = !isBuilderPreview, onClick = onOpenFocus)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = Color(0xFFF5F5F7), modifier = Modifier.size(15.dp))
                    Text(
                        text = String.format("%02d:%02d", mins, secs),
                        color = Color(0xFFF5F5F7),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            OsModuleType.MEDIA_CARD -> {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFF121215))
                        .border(0.6.dp, Color(0xFF26262C), CircleShape)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color(0xFFF5F5F7), modifier = Modifier.size(15.dp))
                    Text(
                        text = mediaState.title.ifBlank { "No Media" },
                        color = Color(0xFFF5F5F7),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            OsModuleType.NOTE_PIN -> {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF121215))
                        .border(0.6.dp, Color(0xFF26262C), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = noteText.ifBlank { "Pinned Note (Empty)" },
                        color = Color(0xFFAEAEB2),
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
