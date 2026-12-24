package com.obsidian.launcher.compass

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.studio.LiquidGlassCard
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlin.math.roundToInt

@Composable
fun CompassStudioScreen(
    onDismiss: () -> Unit
) {
    val spec by CompassPresetStore.activeSpec.collectAsState()
    val reading by rememberCompassReading(enabled = true)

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
                Text("Compass Studio", color = ObsidianColors.LuminousWhite, fontSize = 20.sp, fontWeight = FontWeight.Light)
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
                // Live Hardware Preview
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CompassRenderer(spec = spec.copy(sizeDp = spec.sizeDp.coerceAtLeast(72), enabled = true))
                        Text(
                            text = if (reading.hasCompassSensor) "${reading.azimuthDeg.roundToInt() % 360}° ${reading.directionLabel}" else "No Magnetometer",
                            color = ObsidianColors.LuminousWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                        Text(
                            text = "Calibration tip: Move phone in a figure-8 if heading drifts",
                            color = ObsidianColors.HairlineSilver,
                            fontSize = 11.sp
                        )
                    }
                }

                // Master Toggle
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Show Compass on Home", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                            Text("Registers sensor only while Home is visible", color = ObsidianColors.HairlineSilver, fontSize = 11.sp)
                        }
                        Switch(
                            checked = spec.enabled,
                            onCheckedChange = { v -> CompassPresetStore.update { it.copy(enabled = v) } }
                        )
                    }
                }

                // 8 Templates
                Text("8 Monochrome Templates", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompassTemplates.all.forEach { tpl ->
                        val selected = spec.id == tpl.id
                        LiquidGlassCard(
                            shape = RoundedCornerShape(14.dp),
                            isSelected = selected,
                            onClick = { CompassPresetStore.applyTemplate(tpl) }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = tpl.name,
                                    color = if (selected) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Tweaks
                Text("Dial Tweaks", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Dial Size (34dp ≈ 0.5 cm)", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                            Text(
                                text = "${spec.sizeDp} dp",
                                color = ObsidianColors.HairlineSilver,
                                fontSize = 12.sp,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                        Slider(
                            value = spec.sizeDp.toFloat(),
                            onValueChange = { v -> CompassPresetStore.update { it.copy(sizeDp = v.roundToInt().coerceIn(24, 140)) } },
                            valueRange = 24f..140f,
                            colors = SliderDefaults.colors(thumbColor = ObsidianColors.LuminousWhite, activeTrackColor = ObsidianColors.LuminousWhite)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Direction Beside Dial", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                            Switch(
                                checked = spec.showDirectionBeside,
                                onCheckedChange = { v -> CompassPresetStore.update { it.copy(showDirectionBeside = v) } }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Show Degrees (0–359°)", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                            Switch(
                                checked = spec.showDegrees,
                                onCheckedChange = { v -> CompassPresetStore.update { it.copy(showDegrees = v) } }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("North Tip Accent", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("#F5F5F7" to "White", "#E07A7A" to "Muted Red").forEach { (hex, lbl) ->
                                    LiquidGlassCard(
                                        shape = RoundedCornerShape(10.dp),
                                        isSelected = spec.needleAccentHex == hex,
                                        onClick = { CompassPresetStore.update { it.copy(needleAccentHex = hex) } }
                                    ) {
                                        Text(
                                            text = lbl,
                                            color = ObsidianColors.LuminousWhite,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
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
