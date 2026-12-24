package com.obsidian.launcher.fonts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.studio.LiquidGlassCard
import com.obsidian.launcher.ui.components.ObsidianPillChip
import com.obsidian.launcher.ui.components.ObsidianScreenScaffold
import com.obsidian.launcher.ui.components.ObsidianSlider
import com.obsidian.launcher.ui.components.ObsidianSwitch
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlin.math.roundToInt

@Composable
fun FontsStudioScreen(
    onBack: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val s by FontSettingsStore.settings.collectAsState()
    var tab by remember { mutableIntStateOf(0) }

    ObsidianScreenScaffold(
        title = "Fonts Studio",
        onBack = onBack,
        onClose = onDismiss
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Presets", "Tune", "Per-Slot").forEachIndexed { idx, label ->
                    ObsidianPillChip(
                        label = label,
                        selected = tab == idx,
                        onClick = { tab = idx },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (tab) {
                    0 -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(FontSettingsStore.catalog, key = { it.id }) { opt ->
                                val selected = s.activeFontId == opt.id
                                LiquidGlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    isSelected = selected,
                                    onClick = { FontSettingsStore.update { it.copy(activeFontId = opt.id) } }
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "09:41 • ${opt.name}",
                                            color = ObsidianColors.LuminousWhite,
                                            fontSize = 18.sp,
                                            fontFamily = FontSettingsStore.resolveFontFamily(opt.id)
                                        )
                                        Text(opt.tag, color = ObsidianColors.HairlineSilver, fontSize = 11.sp)
                                    }
                                }
                            }
                            item { Spacer(modifier = Modifier.height(16.dp)) }
                        }
                    }

                    1 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                                        Text("Size Scale", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                        Text("${(s.uiScale * 100).roundToInt()}%", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                                    }
                                    ObsidianSlider(
                                        value = s.uiScale,
                                        onValueChange = { v -> FontSettingsStore.update { it.copy(uiScale = v.coerceIn(0.82f, 1.25f)) } },
                                        valueRange = 0.82f..1.25f
                                    )

                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                                        Text("Letter Spacing", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                        Text("${String.format("%.1f", s.letterSpacingSp)} sp", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                                    }
                                    ObsidianSlider(
                                        value = s.letterSpacingSp,
                                        onValueChange = { v -> FontSettingsStore.update { it.copy(letterSpacingSp = v.coerceIn(-1.5f, 6.0f)) } },
                                        valueRange = -1.5f..6.0f
                                    )

                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                                        Text("Weight Bias", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                        Text("${s.globalWeightBias}", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                                    }
                                    ObsidianSlider(
                                        value = s.globalWeightBias.toFloat(),
                                        onValueChange = { v -> FontSettingsStore.update { it.copy(globalWeightBias = v.roundToInt().coerceIn(100, 900)) } },
                                        valueRange = 100f..900f
                                    )

                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Text("Tabular Numerals (tnum)", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                        ObsidianSwitch(
                                            checked = s.tabularNumerals,
                                            onCheckedChange = { v -> FontSettingsStore.update { it.copy(tabularNumerals = v) } }
                                        )
                                    }

                                    Text("Text Case", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                                        TextCaseMode.entries.forEach { m ->
                                            ObsidianPillChip(
                                                label = m.label,
                                                selected = s.textCaseMode == m,
                                                onClick = { FontSettingsStore.update { it.copy(textCaseMode = m) } },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SlotFontRow("Global UI", s.activeFontId) { id ->
                                FontSettingsStore.update { it.copy(activeFontId = id) }
                            }
                            SlotFontRow("Home Clock", s.clockFontId) { id ->
                                FontSettingsStore.update { it.copy(clockFontId = id) }
                            }
                            SlotFontRow("App Labels", s.appLabelFontId) { id ->
                                FontSettingsStore.update { it.copy(appLabelFontId = id) }
                            }
                            SlotFontRow("Settings Headers", s.headerFontId) { id ->
                                FontSettingsStore.update { it.copy(headerFontId = id) }
                            }
                        }
                    }
                }
            }

            ObsidianPillChip(
                label = "Apply Typography",
                selected = true,
                onClick = {
                    FontSettingsStore.applyAndNotify()
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun SlotFontRow(
    slotName: String,
    currentId: String,
    onSelect: (String) -> Unit
) {
    val currentName = FontSettingsStore.catalog.firstOrNull { it.id == currentId }?.name ?: "Obsidian Inter"
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        onClick = {
            val idx = FontSettingsStore.catalog.indexOfFirst { it.id == currentId }
            val next = FontSettingsStore.catalog[(idx + 1) % FontSettingsStore.catalog.size]
            onSelect(next.id)
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(slotName, color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
            Text(
                text = currentName,
                color = ObsidianColors.HairlineSilver,
                fontSize = 13.sp,
                style = TextStyle(fontFamily = FontSettingsStore.resolveFontFamily(currentId))
            )
        }
    }
}
