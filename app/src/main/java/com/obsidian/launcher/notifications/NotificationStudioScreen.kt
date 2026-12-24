package com.obsidian.launcher.notifications

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.services.AppEntry
import com.obsidian.launcher.studio.LiquidGlassCard
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlin.math.roundToInt

@Composable
fun NotificationStudioScreen(
    apps: List<AppEntry>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val s by NotificationSettingsStore.settings.collectAsState()
    val listenerGranted = remember(s.enabled) { ObsidianNotificationListenerService.isListenerEnabled(context) }
    var appQuery by remember { mutableStateOf("") }
    val filteredApps by remember(apps) {
        derivedStateOf {
            val q = appQuery.trim().lowercase()
            if (q.isEmpty()) apps.take(25)
            else apps.filter { it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }.take(25)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianColors.PitchBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Notification Studio", color = ObsidianColors.LuminousWhite, fontSize = 20.sp, fontWeight = FontWeight.Light)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = ObsidianColors.HairlineSilver)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Top Status Card
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Notification Access", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                            Text(
                                text = if (listenerGranted) "GRANTED" else "NOT ENABLED — Tap to grant",
                                color = if (listenerGranted) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver,
                                fontSize = 12.sp
                            )
                        }
                        Text("Open", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                    }
                }

                // Master ON/OFF
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Obsidian Notification Island", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                            Text("Default OFF • Non-blocking", color = ObsidianColors.HairlineSilver, fontSize = 11.sp)
                        }
                        Switch(
                            checked = s.enabled,
                            onCheckedChange = { v -> NotificationSettingsStore.update { it.copy(enabled = v) } }
                        )
                    }
                }

                // Live Preview Card
                Text("Live Preview", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF050505))
                        .border(0.8.dp, ObsidianColors.HairlineSilver.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val previewTitle = if (s.privacyMode == NotifPrivacyMode.HIDE_SENDER_AND_TEXT) "Messages" else "Aarav"
                    val previewText = if (s.privacyMode == NotifPrivacyMode.SHOW_ALL) "On my way in 5 min" else "New Notification"
                    when (s.visualStyle) {
                        NotifVisualStyle.COMPACT_PILL -> {
                            LiquidGlassCard(shape = CircleShape) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(ObsidianColors.LuminousWhite))
                                    Text("$previewTitle • $previewText", color = ObsidianColors.LuminousWhite, fontSize = 12.sp, maxLines = 1)
                                }
                            }
                        }
                        NotifVisualStyle.MINIMAL_LINE -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(0.8.dp, ObsidianColors.HairlineSilver.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(previewTitle, color = ObsidianColors.LuminousWhite, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                Text(previewText, color = ObsidianColors.HairlineSilver, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        NotifVisualStyle.EXPANDED_GLASS_CARD -> {
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(previewTitle, color = ObsidianColors.LuminousWhite, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    Text(previewText, color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                                }
                            }
                        }
                        NotifVisualStyle.BADGE_DOT_ONLY -> {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(ObsidianColors.LuminousWhite)
                            )
                        }
                    }
                }

                // 4 Style Chips
                Text("Visual Style", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NotifVisualStyle.entries.forEach { st ->
                        NotifChip(
                            label = st.label,
                            selected = s.visualStyle == st,
                            onClick = { NotificationSettingsStore.update { it.copy(visualStyle = st) } }
                        )
                    }
                }

                // Privacy Section
                Text("Privacy Masking", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            NotifPrivacyMode.entries.forEach { pm ->
                                NotifChip(
                                    label = pm.label,
                                    selected = s.privacyMode == pm,
                                    onClick = { NotificationSettingsStore.update { it.copy(privacyMode = pm) } }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Owner Gate to Reveal", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                            Switch(
                                checked = s.requireOwnerGateToReveal,
                                onCheckedChange = { v -> NotificationSettingsStore.update { it.copy(requireOwnerGateToReveal = v) } }
                            )
                        }
                    }
                }

                // Island Tweaks
                Text("Island Tweaks", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Duration", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                            Text(
                                text = "${String.format("%.1f", s.islandDurationMs / 1000f)}s",
                                color = ObsidianColors.HairlineSilver,
                                fontSize = 12.sp,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                        Slider(
                            value = s.islandDurationMs.toFloat(),
                            onValueChange = { v -> NotificationSettingsStore.update { it.copy(islandDurationMs = v.roundToInt().toLong().coerceIn(1500L, 8000L)) } },
                            valueRange = 1500f..8000f,
                            colors = SliderDefaults.colors(thumbColor = ObsidianColors.LuminousWhite, activeTrackColor = ObsidianColors.LuminousWhite)
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Top Position Offset", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                            Text(
                                text = "${s.islandTopOffsetDp} dp",
                                color = ObsidianColors.HairlineSilver,
                                fontSize = 12.sp,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                        Slider(
                            value = s.islandTopOffsetDp.toFloat(),
                            onValueChange = { v -> NotificationSettingsStore.update { it.copy(islandTopOffsetDp = v.roundToInt().coerceIn(0, 48)) } },
                            valueRange = 0f..48f,
                            colors = SliderDefaults.colors(thumbColor = ObsidianColors.LuminousWhite, activeTrackColor = ObsidianColors.LuminousWhite)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Monochrome App Icon", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                            Switch(
                                checked = s.showAppIconMonochrome,
                                onCheckedChange = { v -> NotificationSettingsStore.update { it.copy(showAppIconMonochrome = v) } }
                            )
                        }
                    }
                }

                // Smart Digest & History
                Text("Smart Digest & History", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Batch Non-Urgent into Digest", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                            Switch(
                                checked = s.digestEnabled,
                                onCheckedChange = { v -> NotificationSettingsStore.update { it.copy(digestEnabled = v) } }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Save Local History (7 Days)", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                            Switch(
                                checked = s.historyEnabled,
                                onCheckedChange = { v -> NotificationSettingsStore.update { it.copy(historyEnabled = v) } }
                            )
                        }
                        NotifChip(
                            label = "Clear History",
                            selected = false,
                            onClick = { ObsidianNotificationListenerService.clearHistory() }
                        )
                    }
                }

                // Per-App Rules
                Text("Per-App Rules", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0A0A0C))
                        .border(0.8.dp, ObsidianColors.HairlineSilver.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    if (appQuery.isEmpty()) {
                        Text("Search apps...", color = ObsidianColors.HairlineSilver, fontSize = 13.sp)
                    }
                    BasicTextField(
                        value = appQuery,
                        onValueChange = { appQuery = it },
                        textStyle = TextStyle(color = ObsidianColors.LuminousWhite, fontSize = 13.sp),
                        cursorBrush = SolidColor(ObsidianColors.LuminousWhite),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                val rulesMap = remember(s.perAppRulesJson) { s.parsedAppRules() }
                filteredApps.forEach { app ->
                    val currentRule = rulesMap[app.packageName] ?: NotifAppRule.ALLOW
                    var expanded by remember { mutableStateOf(false) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF1A1A1D))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = app.label,
                            color = ObsidianColors.LuminousWhite,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Box {
                            NotifChip(
                                label = currentRule.label,
                                selected = currentRule != NotifAppRule.ALLOW,
                                onClick = { expanded = true }
                            )
                            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                NotifAppRule.entries.forEach { r ->
                                    DropdownMenuItem(
                                        text = { Text(r.label) },
                                        onClick = {
                                            NotificationSettingsStore.setAppRule(app.packageName, r)
                                            expanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun NotifChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    LiquidGlassCard(
        shape = RoundedCornerShape(12.dp),
        isSelected = selected,
        onClick = onClick
    ) {
        Text(
            text = label,
            color = if (selected) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}
