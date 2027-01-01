package com.obsidian.launcher.ui.components

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.offline.OfflineDeviceStats
import com.obsidian.launcher.services.AntiPeekMode
import com.obsidian.launcher.services.MediaState
import com.obsidian.launcher.services.ShizukuHelper
import com.obsidian.launcher.services.VolumeSyncRepository
import com.obsidian.launcher.ui.components.ObsidianSlider
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlin.math.roundToInt

@Composable
fun ControlCenterOverlay(
    mediaState: MediaState,
    antiPeekEnabled: Boolean,
    antiPeekMode: AntiPeekMode,
    onToggleAntiPeek: () -> Unit,
    onToggleAntiPeekMode: () -> Unit,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onOpenMusicPlayer: () -> Unit,
    onOpenSystemSettings: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val shizukuInstalled = remember { ShizukuHelper.isShizukuInstalled(context) }
    val audioManager = remember { context.getSystemService(AudioManager::class.java) }
    val cameraManager = remember { context.getSystemService(CameraManager::class.java) }

    var torchOn by remember { mutableStateOf(false) }
    var brightness by remember {
        val current = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        }.getOrDefault(128)
        mutableFloatStateOf((current / 255f).coerceIn(0.05f, 1f))
    }
    val volumePct by VolumeSyncRepository.musicPercent.collectAsState()
    val ccMotion by com.obsidian.launcher.motion.MotionPresetStore.settings.collectAsState()
    val ccAnim = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(ccMotion.volumeCc, ccMotion.masterMode) {
        val isInstant = ccMotion.masterMode == com.obsidian.launcher.apps.MotionMode.OFF_INSTANT ||
            ccMotion.volumeCc == com.obsidian.launcher.motion.VolumeCcAnim.INSTANT_PANEL
        if (isInstant) {
            ccAnim.snapTo(1f)
        } else {
            ccAnim.snapTo(0f)
            val dur = com.obsidian.launcher.motion.ObsidianMotionEngine.scaledDuration(220, ccMotion.speedMultiplier, false)
            ccAnim.animateTo(
                1f,
                androidx.compose.animation.core.tween(dur, easing = com.obsidian.launcher.motion.ObsidianMotionEngine.CineticCut)
            )
        }
    }
    val cp = ccAnim.value

    Column(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = cp
                translationY = (1f - cp) * -24f
                val sVal = 0.96f + 0.04f * cp
                scaleX = sVal
                scaleY = sVal
            }
            .background(ObsidianColors.PitchBlack.copy(alpha = 0.985f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (shizukuInstalled) "Control Center • Shizuku Ready" else "Control Center",
                color = ObsidianColors.LuminousWhite,
                fontSize = 20.sp,
                fontWeight = FontWeight.Light
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                SmokedGlassSurface(
                    shape = CircleShape,
                    onClick = onOpenSystemSettings
                ) {
                    Text(
                        text = "System",
                        color = ObsidianColors.HairlineSilver,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = ObsidianColors.HairlineSilver
                    )
                }
            }
        }

        // Quick Toggles Row 1: Wi-Fi, 5G, Bluetooth, DND
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickTile(
                icon = Icons.Rounded.Wifi,
                label = "Wi-Fi",
                active = false,
                modifier = Modifier.weight(1f),
                onClick = {
                    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        Intent(Settings.Panel.ACTION_WIFI)
                    } else {
                        Intent(Settings.ACTION_WIFI_SETTINGS)
                    }
                    runCatching { context.startActivity(intent) }
                        .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) } }
                }
            )
            QuickTile(
                icon = Icons.Rounded.SignalCellularAlt,
                label = "5G",
                active = false,
                modifier = Modifier.weight(1f),
                onClick = {
                    runCatching { context.startActivity(Intent(Settings.ACTION_NETWORK_OPERATOR_SETTINGS)) }
                        .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) } }
                }
            )
            QuickTile(
                icon = Icons.Rounded.Bluetooth,
                label = "Bluetooth",
                active = false,
                modifier = Modifier.weight(1f),
                onClick = {
                    runCatching { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
                        .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) } }
                }
            )
            QuickTile(
                icon = Icons.Rounded.DoNotDisturbOn,
                label = "DND",
                active = false,
                modifier = Modifier.weight(1f),
                onClick = {
                    runCatching { context.startActivity(Intent("android.settings.ZEN_MODE_SETTINGS")) }
                        .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) } }
                }
            )
        }

        // Flashlight & Anti-Peek Privacy Shield
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickTile(
                icon = Icons.Rounded.FlashlightOn,
                label = if (torchOn) "Torch ON" else "Torch",
                active = torchOn,
                modifier = Modifier.weight(1f),
                onClick = {
                    val next = !torchOn
                    if (setTorch(cameraManager, next)) {
                        torchOn = next
                    }
                }
            )
            QuickTile(
                icon = Icons.Rounded.Security,
                label = if (antiPeekEnabled) {
                    if (antiPeekMode == AntiPeekMode.OLED_SHIELD) "Shield: OLED" else "Shield: Lock"
                } else {
                    "Anti-Peek OFF"
                },
                active = antiPeekEnabled,
                modifier = Modifier.weight(1.4f),
                onClick = onToggleAntiPeek
            )
            SmokedGlassSurface(
                modifier = Modifier
                    .weight(0.8f)
                    .height(72.dp),
                shape = RoundedCornerShape(18.dp),
                onClick = onToggleAntiPeekMode
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (antiPeekMode == AntiPeekMode.OLED_SHIELD) "Mode:\nOLED" else "Mode:\nLock",
                        color = ObsidianColors.HairlineSilver,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Brightness Slider
        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Brightness6,
                    contentDescription = "Brightness",
                    tint = ObsidianColors.LuminousWhite,
                    modifier = Modifier.size(20.dp)
                )
                val canWriteBrightness = remember { mutableStateOf(Settings.System.canWrite(context)) }
                LaunchedEffect(Unit) {
                    canWriteBrightness.value = Settings.System.canWrite(context)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!canWriteBrightness.value) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFFF9F0A).copy(alpha = 0.14f))
                                .border(0.6.dp, Color(0xFFFF9F0A), RoundedCornerShape(10.dp))
                                .clickable {
                                    val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                    runCatching { context.startActivity(intent) }
                                        .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) } }
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Write Settings OFF — Tap to enable", color = Color(0xFFFFD60A), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            Text("Enable", color = Color(0xFFF5F5F7), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    ObsidianSlider(
                        value = brightness,
                        onValueChange = { value ->
                            brightness = value
                            if (Settings.System.canWrite(context)) {
                                canWriteBrightness.value = true
                                val intVal = (value * 255).roundToInt().coerceIn(10, 255)
                                runCatching {
                                    Settings.System.putInt(
                                        context.contentResolver,
                                        Settings.System.SCREEN_BRIGHTNESS,
                                        intVal
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        val devStats = remember { OfflineDeviceStats.read(context) }
        Text(
            text = "${devStats.ramSummary()} • ${devStats.storageSummary()}",
            color = ObsidianColors.HairlineSilver,
            fontSize = 11.sp,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        // Volume Slider
        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VolumeUp,
                    contentDescription = "Volume",
                    tint = ObsidianColors.LuminousWhite,
                    modifier = Modifier.size(20.dp)
                )
                val activeLeverStyle by VolumeSyncRepository.activeLeverStyle.collectAsState()
                val ccHaptic = androidx.compose.ui.platform.LocalHapticFeedback.current
                LaunchedEffect(Unit) {
                    VolumeSyncRepository.init(context)
                    com.obsidian.launcher.volume.TransportSoundEngine.init(context)
                }
                ObsidianSlider(
                    value = volumePct / 100f,
                    onDragStart = { VolumeSyncRepository.beginUserDrag() },
                    onValueChange = { frac ->
                        val changed = VolumeSyncRepository.setStreamFraction(
                            context = context,
                            streamType = AudioManager.STREAM_MUSIC,
                            fraction = frac
                        )
                        if (changed) {
                            ccHaptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            com.obsidian.launcher.volume.TransportSoundEngine.playDetent(context, activeLeverStyle, frac)
                        }
                    },
                    onDragEnd = { VolumeSyncRepository.endUserDrag(context) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Embedded MediaSession Mini-Player Card
        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            onClick = onOpenMusicPlayer
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (mediaState.isActive) mediaState.title else "No active media",
                        color = ObsidianColors.LuminousWhite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (mediaState.isActive) {
                        Text(
                            text = mediaState.artist,
                            color = ObsidianColors.HairlineSilver,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onPlayPause, enabled = mediaState.isActive) {
                        Icon(
                            imageVector = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = ObsidianColors.LuminousWhite
                        )
                    }
                    IconButton(onClick = onSkipNext, enabled = mediaState.isActive) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = ObsidianColors.HairlineSilver
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    SmokedGlassSurface(
        modifier = modifier.height(72.dp),
        shape = RoundedCornerShape(18.dp),
        alpha = if (active) 0.95f else 0.72f,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                color = if (active) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun setTorch(cameraManager: CameraManager?, enabled: Boolean): Boolean {
    if (cameraManager == null) return false
    return runCatching {
        val backCameraId = cameraManager.cameraIdList.firstOrNull { id ->
            val chars = cameraManager.getCameraCharacteristics(id)
            chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return false
        cameraManager.setTorchMode(backCameraId, enabled)
        true
    }.getOrDefault(false)
}
