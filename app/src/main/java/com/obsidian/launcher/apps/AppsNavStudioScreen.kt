package com.obsidian.launcher.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.studio.LiquidGlassCard
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlin.math.roundToInt

@Composable
fun AppsNavStudioScreen() {
    val s by AppNavSettingsStore.settings.collectAsState()
    var newFolderName by remember { mutableStateOf("") }
    val folders = remember(s.foldersJson) { s.parsedFolders() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Navigation Mode (No-Slide friendly)
        Text("Navigation Mode", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)

        val modes = AppOpenMode.entries
        for (rowIdx in 0 until 3) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (colIdx in 0 until 2) {
                    val mode = modes[rowIdx * 2 + colIdx]
                    val selected = s.appOpenMode == mode
                    LiquidGlassCard(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        isSelected = selected,
                        onClick = { AppNavSettingsStore.update { it.copy(appOpenMode = mode) } }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = mode.label,
                                color = ObsidianColors.LuminousWhite,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = mode.subtitle,
                                color = ObsidianColors.HairlineSilver,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ToggleRow(
                    title = "Disable All Swipes",
                    subtitle = "No-slide mode: tap buttons only",
                    checked = s.disableAllSwipes,
                    onCheckedChange = { v -> AppNavSettingsStore.update { it.copy(disableAllSwipes = v) } }
                )
                ToggleRow(
                    title = "Show Apps Pill on Home",
                    subtitle = "Dedicated crystal-glass button",
                    checked = s.showDedicatedAppsButtonOnHome,
                    onCheckedChange = { v -> AppNavSettingsStore.update { it.copy(showDedicatedAppsButtonOnHome = v) } }
                )
            }
        }

        // 2. Icons & Grid
        Text("Icons & Grid", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Icon Style", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconStyle.entries.forEach { style ->
                        ChipPill(
                            label = style.label,
                            selected = s.iconStyle == style,
                            onClick = { AppNavSettingsStore.update { it.copy(iconStyle = style) } }
                        )
                    }
                }

                Text("Icon Shape", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconShape.entries.forEach { shape ->
                        ChipPill(
                            label = shape.label,
                            selected = s.iconShape == shape,
                            onClick = { AppNavSettingsStore.update { it.copy(iconShape = shape) } }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Columns", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(3, 4, 5).forEach { cols ->
                            ChipPill(
                                label = "$cols",
                                selected = s.gridColumns == cols,
                                onClick = { AppNavSettingsStore.update { it.copy(gridColumns = cols) } }
                            )
                        }
                    }
                }

                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Icon Size", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                        Text(
                            text = "${s.iconSizeDp} dp",
                            color = ObsidianColors.HairlineSilver,
                            fontSize = 12.sp,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                    Slider(
                        value = s.iconSizeDp.toFloat(),
                        onValueChange = { v -> AppNavSettingsStore.update { it.copy(iconSizeDp = v.roundToInt().coerceIn(36, 60)) } },
                        valueRange = 36f..60f,
                        colors = SliderDefaults.colors(
                            thumbColor = ObsidianColors.LuminousWhite,
                            activeTrackColor = ObsidianColors.LuminousWhite,
                            inactiveTrackColor = ObsidianColors.HairlineSilver.copy(alpha = 0.3f)
                        )
                    )
                }

                ToggleRow(
                    title = "App Labels",
                    subtitle = "Show names under icons",
                    checked = s.showAppLabels,
                    onCheckedChange = { v -> AppNavSettingsStore.update { it.copy(showAppLabels = v) } }
                )
                ToggleRow(
                    title = "A–Z Scrub Wheel",
                    subtitle = "Right-edge quick index",
                    checked = s.showAzScrubWheel,
                    onCheckedChange = { v -> AppNavSettingsStore.update { it.copy(showAzScrubWheel = v) } }
                )

                Text("Sort Mode", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AppSortMode.entries.forEach { sort ->
                        ChipPill(
                            label = sort.label,
                            selected = s.appSortMode == sort,
                            onClick = { AppNavSettingsStore.update { it.copy(appSortMode = sort) } }
                        )
                    }
                }
            }
        }

        // 3. Custom Folders
        Text("Custom Folders", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0A0A0C))
                            .border(0.8.dp, ObsidianColors.HairlineSilver.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        if (newFolderName.isEmpty()) {
                            Text("New folder (e.g. Study, Games)", color = ObsidianColors.HairlineSilver, fontSize = 13.sp)
                        }
                        BasicTextField(
                            value = newFolderName,
                            onValueChange = { newFolderName = it },
                            textStyle = TextStyle(color = ObsidianColors.LuminousWhite, fontSize = 13.sp),
                            cursorBrush = SolidColor(ObsidianColors.LuminousWhite),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    ChipPill(
                        label = "Add",
                        selected = true,
                        onClick = {
                            val trimmed = newFolderName.trim()
                            if (trimmed.isNotEmpty()) {
                                val updated = folders + AppFolder(
                                    id = "fld_${System.currentTimeMillis()}",
                                    name = trimmed
                                )
                                AppNavSettingsStore.update {
                                    it.copy(foldersJson = AppNavSettings.encodeFolders(updated))
                                }
                                newFolderName = ""
                            }
                        }
                    )
                }

                if (folders.isEmpty()) {
                    Text("No custom folders yet", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                } else {
                    folders.forEach { folder ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0A0A0C))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(folder.name, color = ObsidianColors.LuminousWhite, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${folder.packageNames.size} apps",
                                    color = ObsidianColors.HairlineSilver,
                                    fontSize = 11.sp,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                            Text(
                                text = "Delete",
                                color = ObsidianColors.HairlineSilver,
                                fontSize = 12.sp,
                                modifier = Modifier.clickable {
                                    val updated = folders.filterNot { it.id == folder.id }
                                    AppNavSettingsStore.update {
                                        it.copy(foldersJson = AppNavSettings.encodeFolders(updated))
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // 4. Gestures & Remap
        Text("Gestures & Remap", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GesturePickerRow("Swipe Up", s.swipeUpAction) { act ->
                    AppNavSettingsStore.update { it.copy(swipeUpAction = act) }
                }
                GesturePickerRow("Swipe Down", s.swipeDownAction) { act ->
                    AppNavSettingsStore.update { it.copy(swipeDownAction = act) }
                }
                GesturePickerRow("Double Tap", s.doubleTapAction) { act ->
                    AppNavSettingsStore.update { it.copy(doubleTapAction = act) }
                }
            }
        }

        // 5. Motion & Typography
        Text("Motion & Typography", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Motion & Animations", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MotionMode.entries.forEach { mode ->
                        Box(modifier = Modifier.weight(1f)) {
                            ChipPill(
                                label = mode.label,
                                selected = s.motionMode == mode,
                                onClick = { AppNavSettingsStore.update { it.copy(motionMode = mode) } }
                            )
                        }
                    }
                }
                ToggleRow(
                    title = "Follow Android Reduce Motion",
                    subtitle = "Auto-instant if system animations are off",
                    checked = s.respectSystemReduceMotion,
                    onCheckedChange = { v -> AppNavSettingsStore.update { it.copy(respectSystemReduceMotion = v) } }
                )

                Text("Transition Style", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TransitionStyle.entries.forEach { tr ->
                        ChipPill(
                            label = tr.label,
                            selected = s.transitionStyle == tr,
                            onClick = { AppNavSettingsStore.update { it.copy(transitionStyle = tr) } }
                        )
                    }
                }

                Text("Animation Speed", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0.0f to "Off", 0.5f to "Fast", 1.0f to "Normal", 1.5f to "Smooth").forEach { (spd, lbl) ->
                        ChipPill(
                            label = lbl,
                            selected = s.animationSpeed == spd,
                            onClick = { AppNavSettingsStore.update { it.copy(animationSpeed = spd) } }
                        )
                    }
                }

                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("UI Text Scale", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                        Text(
                            text = "${(s.uiTextScale * 100).roundToInt()}%",
                            color = ObsidianColors.HairlineSilver,
                            fontSize = 12.sp,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                    Slider(
                        value = s.uiTextScale,
                        onValueChange = { v -> AppNavSettingsStore.update { it.copy(uiTextScale = v.coerceIn(0.85f, 1.20f)) } },
                        valueRange = 0.85f..1.20f,
                        colors = SliderDefaults.colors(
                            thumbColor = ObsidianColors.LuminousWhite,
                            activeTrackColor = ObsidianColors.LuminousWhite,
                            inactiveTrackColor = ObsidianColors.HairlineSilver.copy(alpha = 0.3f)
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(72.dp))
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = ObsidianColors.LuminousWhite, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = ObsidianColors.HairlineSilver, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    LiquidGlassCard(
        shape = RoundedCornerShape(12.dp),
        isSelected = selected,
        onClick = onClick
    ) {
        Text(
            text = label,
            color = if (selected) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun GesturePickerRow(
    label: String,
    current: GestureAction,
    onSelect: (GestureAction) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
        Box {
            ChipPill(label = current.label, selected = current != GestureAction.NONE, onClick = { expanded = true })
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                GestureAction.entries.forEach { action ->
                    DropdownMenuItem(
                        text = { Text(action.label) },
                        onClick = {
                            onSelect(action)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}
