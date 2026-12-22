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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.services.AntiPeekMode
import com.obsidian.launcher.services.MediaState
import com.obsidian.launcher.services.ShizukuHelper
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
    var volume by remember {
        val max = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
        val cur = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 7
        mutableFloatStateOf((cur.toFloat() / max.toFloat()).coerceIn(0f, 1f))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianColors.PitchBlack.copy(alpha = 0.94f))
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
                    context.startActivity(intent)
                }
            )
            QuickTile(
                icon = Icons.Rounded.SignalCellularAlt,
                label = "5G",
                active = false,
                modifier = Modifier.weight(1f),
                onClick = { context.startActivity(Intent(Settings.ACTION_NETWORK_OPERATOR_SETTINGS)) }
            )
            QuickTile(
                icon = Icons.Rounded.Bluetooth,
                label = "Bluetooth",
                active = false,
                modifier = Modifier.weight(1f),
                onClick = { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
            )
            QuickTile(
                icon = Icons.Rounded.DoNotDisturbOn,
                label = "DND",
                active = false,
                modifier = Modifier.weight(1f),
                onClick = { context.startActivity(Intent("android.settings.ZEN_MODE_SETTINGS")) }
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
                Slider(
                    value = brightness,
                    onValueChange = { value ->
                        if (Settings.System.canWrite(context)) {
                            brightness = value
                            val intVal = (value * 255).roundToInt().coerceIn(10, 255)
                            Settings.System.putInt(
                                context.contentResolver,
                                Settings.System.SCREEN_BRIGHTNESS,
                                intVal
                            )
                        } else {
                            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            context.startActivity(intent)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(
                        thumbColor = ObsidianColors.LuminousWhite,
                        activeTrackColor = ObsidianColors.LuminousWhite,
                        inactiveTrackColor = ObsidianColors.HairlineSilver.copy(alpha = 0.25f)
                    )
                )
            }
        }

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
                Slider(
                    value = volume,
                    onValueChange = { value ->
                        volume = value
                        val max = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15
                        val target = (value * max).roundToInt().coerceIn(0, max)
                        audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
                    },
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(
                        thumbColor = ObsidianColors.LuminousWhite,
                        activeTrackColor = ObsidianColors.LuminousWhite,
                        inactiveTrackColor = ObsidianColors.HairlineSilver.copy(alpha = 0.25f)
                    )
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
