package com.obsidian.launcher.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.services.FocusRepository
import com.obsidian.launcher.services.ScreenTimeRepository
import com.obsidian.launcher.services.ScreenTimeSummary
import com.obsidian.launcher.ui.components.SmokedGlassSurface
import com.obsidian.launcher.ui.theme.ObsidianColors

@Composable
fun ScreenTimeScreen(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var summary by remember { mutableStateOf(ScreenTimeSummary(false, 0L, emptyList())) }
    val focusState by FocusRepository.state.collectAsState()

    LaunchedEffect(Unit) {
        summary = ScreenTimeRepository.loadTodayUsage(context)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianColors.PitchBlack.copy(alpha = 0.96f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Screen Time Pulse",
                color = ObsidianColors.LuminousWhite,
                fontSize = 22.sp,
                fontWeight = FontWeight.Light
            )
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = ObsidianColors.HairlineSilver)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (!summary.hasPermission) {
            SmokedGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Grant Usage Access", color = ObsidianColors.LuminousWhite, fontSize = 15.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Tap to enable UsageStatsManager for offline screen time tracking.",
                        color = ObsidianColors.HairlineSilver,
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            val totalMins = (summary.totalMs / 60_000L).toInt()
            val hrs = totalMins / 60
            val mins = totalMins % 60
            SmokedGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("TODAY", color = ObsidianColors.HairlineSilver, fontSize = 11.sp, letterSpacing = 1.5.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${hrs}h ${mins}m",
                        color = ObsidianColors.LuminousWhite,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Light
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val maxMs = summary.topApps.firstOrNull()?.totalTimeMs?.coerceAtLeast(1L) ?: 1L
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(summary.topApps, key = { it.packageName }) { app ->
                    val appMins = (app.totalTimeMs / 60_000L).toInt()
                    val inFocus = app.packageName in focusState.blockedPackages
                    SmokedGlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(app.label, color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("${appMins}m", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                                    SmokedGlassSurface(
                                        shape = CircleShape,
                                        onClick = { FocusRepository.toggleBlockedApp(app.packageName) }
                                    ) {
                                        Text(
                                            text = if (inFocus) "In Focus" else "Add to Focus",
                                            color = ObsidianColors.LuminousWhite,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { (app.totalTimeMs.toFloat() / maxMs.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(CircleShape),
                                color = ObsidianColors.LuminousWhite,
                                trackColor = ObsidianColors.PitchBlack.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        }
    }
}
