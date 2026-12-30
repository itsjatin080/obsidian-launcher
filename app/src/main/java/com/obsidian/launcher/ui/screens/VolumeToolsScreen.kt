package com.obsidian.launcher.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.services.DialSide
import com.obsidian.launcher.services.ObsidianSettingsRepository
import com.obsidian.launcher.studio.LiquidGlassCard
import com.obsidian.launcher.ui.components.ObsidianPillChip
import com.obsidian.launcher.ui.components.ObsidianScreenScaffold
import com.obsidian.launcher.ui.components.ObsidianSlider
import com.obsidian.launcher.ui.components.VolumeBarTemplate
import com.obsidian.launcher.ui.components.ObsidianSwitch
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlin.math.roundToInt

@Composable
fun VolumeToolsScreen(
    onOpenFocusMode: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val settings by ObsidianSettingsRepository.settings.collectAsState()

    ObsidianScreenScaffold(
        title = "Volume & Tools",
        onBack = onBack,
        onClose = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text("Volume Dial Side", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DialSide.entries.forEach { side ->
                                ObsidianPillChip(side.name, settings.dialSide == side, {
                                    ObsidianSettingsRepository.setDialSide(side)
                                })
                            }
                        }
                    }

                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text("Hold Duration", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(3, 5, 8).forEach { sec ->
                                ObsidianPillChip("${sec}s", settings.dialHoldSeconds == sec, {
                                    ObsidianSettingsRepository.setDialHoldSeconds(sec)
                                })
                            }
                        }
                    }

                    Text("Edge Trigger Position (${(settings.edgeTriggerFraction * 100).roundToInt()}%)", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                    ObsidianSlider(
                        value = settings.edgeTriggerFraction,
                        onValueChange = { ObsidianSettingsRepository.setEdgeTriggerFraction(it) },
                        valueRange = 0.2f..0.9f
                    )
                }
            }

            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                val context = androidx.compose.ui.platform.LocalContext.current
                val dockPrefs = remember { context.getSharedPreferences("obsidian_edge_dock", android.content.Context.MODE_PRIVATE) }
                var selectedVolTemplate by remember {
                    mutableStateOf(
                        runCatching {
                            VolumeBarTemplate.valueOf(
                                dockPrefs.getString("vol_template", VolumeBarTemplate.GLASS_PILL.name)
                                    ?: VolumeBarTemplate.GLASS_PILL.name
                            )
                        }.getOrDefault(VolumeBarTemplate.GLASS_PILL)
                    )
                }
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Volume Bar Template", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VolumeBarTemplate.entries.forEach { tpl ->
                            ObsidianPillChip(
                                label = tpl.label,
                                selected = selectedVolTemplate == tpl,
                                onClick = {
                                    selectedVolTemplate = tpl
                                    dockPrefs.edit().putString("vol_template", tpl.name).apply()
                                }
                            )
                        }
                    }
                }
            }

            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                onClick = onOpenFocusMode
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Focus / Detox Mode", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                    Text("Configure", color = ObsidianColors.HairlineSilver, fontSize = 13.sp)
                }
            }
        }
    }
}
