package com.obsidian.launcher.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Drop-in "Theme & Icons" settings panel for System Settings inside Obsidian Launcher.
 */
@Composable
fun ThemeSettingsSection(
    controller: ObsidianThemeController,
    modifier: Modifier = Modifier
) {
    val activeTheme by controller.activeTheme.collectAsState()
    val prefs by controller.preferences.collectAsState()
    val lastPalette by controller.lastPalette.collectAsState()
    val isScanning by controller.isScanning.collectAsState()

    val presets = buildList {
        add(
            lastPalette?.let { ThemePresets.fromExtracted(it) }
                ?: ThemePresets.crimsonOled.copy(id = ThemePresetId.AUTO_DYNAMIC, name = "Auto-Dynamic")
        )
        addAll(ThemePresets.allBuiltIn)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Theme & Icons",
                    color = activeTheme.textColor,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
                val moodText = lastPalette?.let {
                    if (it.isFallback) "Fallback palette active"
                    else "Detected mood: ${it.detectedMood.label}"
                } ?: "Waiting for wallpaper scan"
                Text(
                    text = moodText,
                    color = activeTheme.textColor.copy(alpha = 0.64f),
                    fontSize = 12.sp
                )
            }
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = activeTheme.secondaryTint,
                modifier = Modifier.size(20.dp)
            )
        }

        // Toggle: Auto-match theme from wallpaper
        SettingCard(theme = activeTheme) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto-match theme from wallpaper",
                        color = activeTheme.textColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Adapts tiles, dock & icons offline via Palette",
                        color = activeTheme.textColor.copy(alpha = 0.6f),
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = prefs.autoMatchWallpaper,
                    onCheckedChange = controller::setAutoMatch,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = activeTheme.iconColor,
                        checkedTrackColor = activeTheme.primaryTint
                    )
                )
            }
        }

        // Horizontal live-preview preset picker
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Presets",
                color = activeTheme.textColor.copy(alpha = 0.85f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(end = 8.dp)
            ) {
                items(presets, key = { it.id.name }) { preset ->
                    val selected = if (prefs.autoMatchWallpaper) {
                        preset.id == ThemePresetId.AUTO_DYNAMIC
                    } else {
                        preset.id == prefs.selectedPresetId
                    }
                    PresetPreviewCard(
                        preset = preset,
                        selected = selected,
                        onClick = { controller.selectPreset(preset.id) }
                    )
                }
            }
        }

        // Icon Shape Selector
        SettingCard(theme = activeTheme) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Icon & Tile Shape",
                    color = activeTheme.textColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TileShapeOption.entries.forEach { option ->
                        val isSelected = activeTheme.shapeOption == option
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) activeTheme.primaryTint.copy(alpha = 0.6f)
                                    else Color.White.copy(alpha = 0.06f)
                                )
                                .border(
                                    width = if (isSelected) 1.2.dp else 0.75.dp,
                                    color = if (isSelected) activeTheme.secondaryTint else Color.White.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { controller.setIconShape(option) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = option.label,
                                color = activeTheme.textColor,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        // Glass Transparency + Blur Controls
        SettingCard(theme = activeTheme) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val alphaValue = prefs.glassAlphaOverride ?: activeTheme.glassAlpha
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Glass Transparency", color = activeTheme.textColor, fontSize = 13.sp)
                        Text(
                            "${(alphaValue * 100).toInt()}%",
                            color = activeTheme.textColor.copy(alpha = 0.7f),
                            fontSize = 12.sp
                        )
                    }
                    Slider(
                        value = alphaValue,
                        onValueChange = controller::setGlassAlpha,
                        valueRange = 0.06f..0.45f,
                        colors = SliderDefaults.colors(
                            thumbColor = activeTheme.secondaryTint,
                            activeTrackColor = activeTheme.primaryTint
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Backdrop Blur (Android 12+)", color = activeTheme.textColor, fontSize = 13.sp)
                    Switch(
                        checked = prefs.blurEnabled,
                        onCheckedChange = controller::setBlurEnabled,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = activeTheme.iconColor,
                            checkedTrackColor = activeTheme.primaryTint
                        )
                    )
                }

                if (prefs.blurEnabled) {
                    val blurVal = prefs.blurRadiusOverride ?: activeTheme.blurRadiusDp
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Blur Intensity", color = activeTheme.textColor.copy(alpha = 0.85f), fontSize = 12.sp)
                            Text("${blurVal.toInt()} dp", color = activeTheme.textColor.copy(alpha = 0.65f), fontSize = 12.sp)
                        }
                        Slider(
                            value = blurVal,
                            onValueChange = controller::setBlurRadius,
                            valueRange = 0f..32f,
                            colors = SliderDefaults.colors(
                                thumbColor = activeTheme.secondaryTint,
                                activeTrackColor = activeTheme.primaryTint
                            )
                        )
                    }
                }
            }
        }

        // Re-scan wallpaper button
        Button(
            onClick = controller::rescanWallpaper,
            enabled = !isScanning,
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = activeTheme.primaryTint.copy(alpha = 0.85f),
                contentColor = activeTheme.iconColor
            )
        ) {
            if (isScanning) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = activeTheme.iconColor,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isScanning) "Scanning wallpaper..." else "Re-scan wallpaper",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun PresetPreviewCard(
    preset: LauncherTheme,
    selected: Boolean,
    onClick: () -> Unit
) {
    val cardShape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .width(106.dp)
            .clip(cardShape)
            .background(preset.surfaceBase)
            .border(
                width = if (selected) 1.8.dp else 0.9.dp,
                brush = preset.borderBrush,
                shape = cardShape
            )
            .clickable(onClick = onClick)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(preset.tileShape)
                    .background(preset.primaryTint.copy(alpha = 0.72f))
                    .border(0.8.dp, preset.borderBrush, preset.tileShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Wifi,
                    contentDescription = null,
                    tint = preset.iconColor,
                    modifier = Modifier.size(15.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(preset.secondaryTint)
            )
        }
        Text(
            text = preset.name,
            color = preset.textColor,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

@Composable
private fun SettingCard(
    theme: LauncherTheme,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(theme.surfaceBase.copy(alpha = 0.72f))
            .border(0.9.dp, theme.borderBrush, shape)
            .padding(14.dp)
    ) {
        content()
    }
}
