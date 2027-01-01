package com.obsidian.launcher.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.obsidian.launcher.services.EyeDistanceGuard
import com.obsidian.launcher.services.ObsidianSettingsRepository
import com.obsidian.launcher.services.PrivacySettingsRepository
import com.obsidian.launcher.services.SensorGuardManager
import com.obsidian.launcher.ui.components.ObsidianPillChip
import com.obsidian.launcher.ui.components.ObsidianScreenScaffold
import com.obsidian.launcher.ui.components.ObsidianSlider
import com.obsidian.launcher.ui.components.ObsidianSwitch
import com.obsidian.launcher.ui.components.SettingsGroupCard
import com.obsidian.launcher.ui.components.SettingsHairlineDivider
import com.obsidian.launcher.ui.components.SettingsSectionHeader
import com.obsidian.launcher.ui.theme.ObsidianColors

@Composable
fun SensorsGuardsScreen(
    onBack: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val settings by ObsidianSettingsRepository.settings.collectAsState()
    val privacy by PrivacySettingsRepository.state.collectAsState()
    val eyeState by EyeDistanceGuard.state.collectAsState()
    val ultraDimAlpha by SensorGuardManager.ultraDimAlpha.collectAsState()
    var hasCamera by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val cameraPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCamera = granted
        if (granted) {
            EyeDistanceGuard.setEnabled(true)
        }
    }

    BackHandler(onBack = onBack)

    ObsidianScreenScaffold(
        title = "Sensors & Guards",
        onBack = onBack,
        onClose = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF000000))
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp)
        ) {
            SettingsSectionHeader("Eye Distance Guard")
            SettingsGroupCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Eye Distance Guard",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFF5F5F7)
                        )
                        Text(
                            text = if (hasCamera) "Camera permission granted" else "Requires Camera permission",
                            fontSize = 12.sp,
                            color = Color(0xFF8E8E93)
                        )
                    }
                    ObsidianSwitch(
                        checked = eyeState.enabled,
                        onCheckedChange = { enabled ->
                            if (enabled && !hasCamera) {
                                cameraPermLauncher.launch(Manifest.permission.CAMERA)
                            } else {
                                EyeDistanceGuard.setEnabled(enabled)
                            }
                        }
                    )
                }
                SettingsHairlineDivider()
                val hasDnd = remember { mutableStateOf(SensorGuardManager.hasDndPolicyAccess(context)) }
                val canWrite = remember { mutableStateOf(android.provider.Settings.System.canWrite(context)) }
                if (!hasDnd.value || !canWrite.value) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!hasDnd.value) {
                            ObsidianPillChip(
                                label = "Grant DND Access",
                                selected = false,
                                onClick = {
                                    runCatching {
                                        context.startActivity(android.content.Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                                    }
                                }
                            )
                        }
                        if (!canWrite.value) {
                            ObsidianPillChip(
                                label = "Write Settings",
                                selected = false,
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            android.content.Intent(android.provider.Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                                                data = android.net.Uri.parse("package:${context.packageName}")
                                            }
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Eye Guard Sensitivity",
                        fontSize = 13.sp,
                        color = ObsidianColors.LuminousWhite
                    )
                    ObsidianPillChip(
                        label = eyeState.sensitivity.label,
                        selected = true,
                        onClick = { EyeDistanceGuard.cycleSensitivity() }
                    )
                }
            }

            SettingsSectionHeader("Motion & Pocket Sensors")
            SettingsGroupCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pocket Mistouch Guard", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color(0xFFF5F5F7))
                        Text("Proximity sensor lock", fontSize = 12.sp, color = Color(0xFF8E8E93))
                    }
                    ObsidianSwitch(
                        checked = privacy.pocketGuard,
                        onCheckedChange = {
                            PrivacySettingsRepository.setPocketGuard(it)
                            if (it) SensorGuardManager.start(context) else if (!privacy.flipToDnd) SensorGuardManager.stop()
                        }
                    )
                }
                SettingsHairlineDivider()
                val hasDnd = remember { mutableStateOf(SensorGuardManager.hasDndPolicyAccess(context)) }
                val canWrite = remember { mutableStateOf(android.provider.Settings.System.canWrite(context)) }
                if (!hasDnd.value || !canWrite.value) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!hasDnd.value) {
                            ObsidianPillChip(
                                label = "Grant DND Access",
                                selected = false,
                                onClick = {
                                    runCatching {
                                        context.startActivity(android.content.Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                                    }
                                }
                            )
                        }
                        if (!canWrite.value) {
                            ObsidianPillChip(
                                label = "Write Settings",
                                selected = false,
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            android.content.Intent(android.provider.Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                                                data = android.net.Uri.parse("package:${context.packageName}")
                                            }
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Flip-to-DND", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color(0xFFF5F5F7))
                        Text("Mute when face down", fontSize = 12.sp, color = Color(0xFF8E8E93))
                    }
                    ObsidianSwitch(
                        checked = privacy.flipToDnd,
                        onCheckedChange = {
                            PrivacySettingsRepository.setFlipToDnd(it)
                            if (it) SensorGuardManager.start(context) else if (!privacy.pocketGuard) SensorGuardManager.stop()
                        }
                    )
                }
                SettingsHairlineDivider()
                val hasDnd = remember { mutableStateOf(SensorGuardManager.hasDndPolicyAccess(context)) }
                val canWrite = remember { mutableStateOf(android.provider.Settings.System.canWrite(context)) }
                if (!hasDnd.value || !canWrite.value) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!hasDnd.value) {
                            ObsidianPillChip(
                                label = "Grant DND Access",
                                selected = false,
                                onClick = {
                                    runCatching {
                                        context.startActivity(android.content.Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                                    }
                                }
                            )
                        }
                        if (!canWrite.value) {
                            ObsidianPillChip(
                                label = "Write Settings",
                                selected = false,
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            android.content.Intent(android.provider.Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                                                data = android.net.Uri.parse("package:${context.packageName}")
                                            }
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Shake-to-Torch", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color(0xFFF5F5F7))
                        Text("Quick flashlight gesture", fontSize = 12.sp, color = Color(0xFF8E8E93))
                    }
                    ObsidianSwitch(
                        checked = settings.shakeToTorchEnabled,
                        onCheckedChange = { ObsidianSettingsRepository.setShakeToTorchEnabled(it) }
                    )
                }
            }

            SettingsSectionHeader("Display & Safety")
            SettingsGroupCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("OLED Charging Screen", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color(0xFFF5F5F7))
                        Text("Minimal standby clock", fontSize = 12.sp, color = Color(0xFF8E8E93))
                    }
                    ObsidianSwitch(
                        checked = settings.oledChargingEnabled,
                        onCheckedChange = { ObsidianSettingsRepository.setOledChargingEnabled(it) }
                    )
                }
                SettingsHairlineDivider()
                val hasDnd = remember { mutableStateOf(SensorGuardManager.hasDndPolicyAccess(context)) }
                val canWrite = remember { mutableStateOf(android.provider.Settings.System.canWrite(context)) }
                if (!hasDnd.value || !canWrite.value) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!hasDnd.value) {
                            ObsidianPillChip(
                                label = "Grant DND Access",
                                selected = false,
                                onClick = {
                                    runCatching {
                                        context.startActivity(android.content.Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                                    }
                                }
                            )
                        }
                        if (!canWrite.value) {
                            ObsidianPillChip(
                                label = "Write Settings",
                                selected = false,
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            android.content.Intent(android.provider.Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                                                data = android.net.Uri.parse("package:${context.packageName}")
                                            }
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ultra-Dim Night Tint", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color(0xFFF5F5F7))
                        Text("Extra low-light filter", fontSize = 12.sp, color = Color(0xFF8E8E93))
                    }
                    ObsidianSwitch(
                        checked = ultraDimAlpha > 0f,
                        onCheckedChange = { SensorGuardManager.setUltraDim(if (it) 0.45f else 0f) }
                    )
                }
                SettingsHairlineDivider()
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Text("3x Vol Down Kill Switch", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color(0xFFF5F5F7))
                    Text("Press Volume Down 3x quickly to exit launcher", fontSize = 12.sp, color = Color(0xFF8E8E93))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
