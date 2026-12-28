package com.obsidian.launcher.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.obsidian.launcher.studio.LiquidGlassCard
import com.obsidian.launcher.ui.theme.ObsidianColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ObsidianNotificationCenter(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val notifSettings by NotificationSettingsStore.settings.collectAsState()
    val active by ObsidianNotificationListenerService.activeNotifications.collectAsState()
    val digest by ObsidianNotificationListenerService.digestNotifications.collectAsState()
    val history by ObsidianNotificationListenerService.historyNotifications.collectAsState()
    var tab by remember { mutableIntStateOf(0) }

    val itemsToShow = when (tab) {
        0 -> active
        1 -> digest
        else -> history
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
                Text("Notifications", color = ObsidianColors.LuminousWhite, fontSize = 20.sp, fontWeight = FontWeight.Light)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Dismiss All",
                        color = ObsidianColors.HairlineSilver,
                        fontSize = 12.sp,
                        modifier = Modifier.clickable { ObsidianNotificationListenerService.dismissAll() }
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = ObsidianColors.HairlineSilver)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Live (${active.size})", "Digest (${digest.size})", "History (${history.size})").forEachIndexed { idx, label ->
                    LiquidGlassCard(
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                        isSelected = tab == idx,
                        onClick = { tab = idx }
                    ) {
                        Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                color = if (tab == idx) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver,
                                fontSize = 11.sp,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (itemsToShow.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No notifications", color = ObsidianColors.HairlineSilver, fontSize = 13.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(itemsToShow, key = { it.key + "_" + it.timestamp }) { notif ->
                        var replyOpen by remember { mutableStateOf(false) }
                        var replyText by remember { mutableStateOf("") }
                        val timeStr = remember(notif.timestamp) {
                            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(notif.timestamp))
                        }
                        val highlightKeywords = remember(notifSettings.keywordsHighlightJson) {
                            runCatching {
                                val arr = org.json.JSONArray(notifSettings.keywordsHighlightJson)
                                (0 until arr.length()).mapNotNull { idx ->
                                    arr.optString(idx)?.trim()?.takeIf { it.isNotEmpty() }
                                }
                            }.getOrDefault(emptyList())
                        }
                        val isKeywordMatch = remember(notif.title, notif.text, highlightKeywords) {
                            highlightKeywords.any { kw ->
                                notif.title.contains(kw, ignoreCase = true) ||
                                    notif.text.contains(kw, ignoreCase = true)
                            }
                        }

                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            isSelected = isKeywordMatch,
                            onClick = { ObsidianNotificationListenerService.openApp(context, notif) }
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isKeywordMatch) "${notif.appLabel} • PRIORITY" else notif.appLabel,
                                        color = if (isKeywordMatch) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = timeStr,
                                        color = ObsidianColors.HairlineSilver,
                                        fontSize = 11.sp,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                }
                                Text(
                                    text = notif.title,
                                    color = ObsidianColors.LuminousWhite,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (notif.text.isNotEmpty()) {
                                    Text(
                                        text = notif.text,
                                        color = ObsidianColors.HairlineSilver,
                                        fontSize = 13.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    if (notif.remoteInput != null && !notif.isMasked) {
                                        Text(
                                            text = "Reply",
                                            color = ObsidianColors.LuminousWhite,
                                            fontSize = 12.sp,
                                            modifier = Modifier.clickable { replyOpen = !replyOpen }
                                        )
                                    }
                                    if (tab != 2) {
                                        Text(
                                            text = "Dismiss",
                                            color = ObsidianColors.HairlineSilver,
                                            fontSize = 12.sp,
                                            modifier = Modifier.clickable { ObsidianNotificationListenerService.dismiss(notif.key) }
                                        )
                                    }
                                }
                                if (replyOpen) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF0A0A0C))
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        BasicTextField(
                                            value = replyText,
                                            onValueChange = { replyText = it },
                                            textStyle = TextStyle(color = ObsidianColors.LuminousWhite, fontSize = 13.sp),
                                            cursorBrush = SolidColor(ObsidianColors.LuminousWhite),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "Send",
                                            color = ObsidianColors.LuminousWhite,
                                            fontSize = 12.sp,
                                            modifier = Modifier.clickable {
                                                if (replyText.isNotBlank()) {
                                                    ObsidianNotificationListenerService.sendInlineReply(context, notif, replyText.trim())
                                                    replyText = ""
                                                    replyOpen = false
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
