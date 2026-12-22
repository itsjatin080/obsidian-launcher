package com.obsidian.launcher.ui.screens

import android.Manifest
import android.app.ActivityManager
import android.app.role.RoleManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.obsidian.launcher.services.ObsidianVolumeAccessibilityService
import com.obsidian.launcher.services.ScreenTimeRepository
import com.obsidian.launcher.ui.components.SmokedGlassSurface
import com.obsidian.launcher.ui.theme.ObsidianColors

@Composable
fun DiagnosticsScreen(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val crashPrefs = remember { context.getSharedPreferences("obsidian_crash", Context.MODE_PRIVATE) }
    var lastCrash by remember { mutableStateOf(crashPrefs.getString("last_crash", "") ?: "") }

    val refreshHz = remember {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.display?.refreshRate?.toInt() ?: 60
            } else {
                60
            }
        }.getOrDefault(60)
    }

    val memText = remember {
        val am = context.getSystemService(ActivityManager::class.java)
        val info = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(info)
        val freeMb = info.availMem / (1024 * 1024)
        val totalMb = info.totalMem / (1024 * 1024)
        "${freeMb} MB / ${totalMb} MB"
    }

    val batteryTelemetry = remember {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val tempC = (intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
        val voltMv = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val bm = context.getSystemService(BatteryManager::class.java)
        val currentMa = (bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: 0) / 1000
        "Temp: ${tempC}°C • ${voltMv}mV • ${currentMa}mA"
    }

    val checks = remember {
        listOf(
            "Default Home" to isDefaultHome(context),
            "Accessibility" to ObsidianVolumeAccessibilityService.isEnabled(),
            "Notification Access" to (Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")?.contains(context.packageName) == true),
            "Battery Unrestricted" to (context.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(context.packageName) == true),
            "Usage Stats" to ScreenTimeRepository.hasUsageAccess(context),
            "Camera" to (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED),
            "Write Settings" to Settings.System.canWrite(context),
            "Heads-up Silenced" to (runCatching { Settings.Global.getInt(context.contentResolver, "heads_up_notifications_enabled", 1) == 0 }.getOrDefault(false))
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianColors.PitchBlack.copy(alpha = 0.96f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Diagnostics & Vault", color = ObsidianColors.LuminousWhite, fontSize = 22.sp, fontWeight = FontWeight.Light)
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = ObsidianColors.HairlineSilver)
            }
        }

        SmokedGlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Refresh Rate: $refreshHz Hz", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                Text("RAM Free / Total: $memText", color = ObsidianColors.HairlineSilver, fontSize = 13.sp)
                Text(batteryTelemetry, color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
            }
        }

        SmokedGlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                checks.forEach { (name, ok) ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(name, color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                        Text(if (ok) "OK" else "OFF", color = if (ok) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver, fontSize = 12.sp)
                    }
                }
            }
        }

        SmokedGlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Last Crash Log", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (lastCrash.isNotEmpty()) {
                            SmokedGlassSurface(shape = CircleShape, onClick = {
                                val cm = context.getSystemService(ClipboardManager::class.java)
                                cm?.setPrimaryClip(ClipData.newPlainText("ObsidianCrash", lastCrash))
                            }) {
                                Text("Copy", color = ObsidianColors.LuminousWhite, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                            SmokedGlassSurface(shape = CircleShape, onClick = {
                                crashPrefs.edit().remove("last_crash").apply()
                                lastCrash = ""
                            }) {
                                Text("Clear", color = ObsidianColors.HairlineSilver, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                        }
                    }
                }
                Text(
                    text = lastCrash.ifEmpty { "No crashes recorded." },
                    color = ObsidianColors.HairlineSilver,
                    fontSize = 11.sp
                )
            }
        }
    }
}

private fun isDefaultHome(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val rm = context.getSystemService(RoleManager::class.java)
        if (rm != null) return rm.isRoleHeld(RoleManager.ROLE_HOME)
    }
    return false
}
