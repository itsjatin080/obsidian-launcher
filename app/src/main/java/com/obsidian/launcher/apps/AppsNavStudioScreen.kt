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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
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
fun AppsNavStudioScreen(
    onOpenUiVault: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    onDismiss: () -> Unit = {}
) {
    val s by AppNavSettingsStore.settings.collectAsState()
    var tab by remember { mutableIntStateOf(0) }
    var newFolderName by remember { mutableStateOf("") }
    val folders = remember(s.foldersJson) { s.parsedFolders() }

    ObsidianScreenScaffold(
        title = "Apps & Drawer Studio",
        onBack = onBack,
        onClose = onDismiss
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (onOpenUiVault != null) {
                ObsidianPillChip(
                    label = "105 UI Layouts Vault (Live Apply)",
                    selected = false,
                    onClick = { onOpenUiVault.invoke() },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
            // Sticky Live Mini App Drawer Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0A0A0C))
                    .border(0.8.dp, ObsidianColors.HairlineSilver.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val previewShape = when (s.iconShape) {
                        IconShape.CIRCLE -> CircleShape
                        IconShape.SQUIRCLE -> RoundedCornerShape(12.dp)
                        IconShape.ROUNDED_SQUARE -> RoundedCornerShape(7.dp)
                        IconShape.SHARP_SQUARE -> RoundedCornerShape(2.dp)
                        IconShape.PILL -> RoundedCornerShape(50)
                        IconShape.HEXAGON -> RoundedCornerShape(9.dp)
                        IconShape.DIAMOND_CUT -> RoundedCornerShape(4.dp)
                    }
                    listOf("Phone", "Camera", "Notes", "Music").take(s.gridColumns.coerceIn(3, 4)).forEach { appName ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (s.iconStyle != IconStyle.TEXT_ONLY) {
                                Box(
                                    modifier = Modifier
                                        .size((s.iconSizeDp * 0.65f).dp.coerceIn(22.dp, 40.dp))
                                        .clip(previewShape)
                                        .background(ObsidianColors.SmokedGlass)
                                        .border(0.8.dp, ObsidianColors.HairlineSilver.copy(alpha = 0.5f), previewShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(appName.take(1), color = ObsidianColors.LuminousWhite, fontSize = 11.sp)
                                }
                            }
                            if (s.showAppLabels || s.iconStyle == IconStyle.TEXT_ONLY) {
                                Text(appName, color = ObsidianColors.HairlineSilver, fontSize = 10.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Templates", "Icons & Grid", "No-Slide", "Folders").forEachIndexed { idx, label ->
                    ObsidianPillChip(
                        label = label,
                        selected = tab == idx,
                        onClick = { tab = idx }
                    )
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (tab) {
                    0 -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(DrawerTemplate.entries, key = { it.name }) { tpl ->
                                LiquidGlassCard(
                                    shape = RoundedCornerShape(14.dp),
                                    isSelected = s.drawerTemplate == tpl,
                                    onClick = { AppNavSettingsStore.update { it.copy(drawerTemplate = tpl) } }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(tpl.label, color = ObsidianColors.LuminousWhite, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(tpl.tag, color = ObsidianColors.HairlineSilver, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Icon Style", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        IconStyle.entries.forEach { st ->
                                            ObsidianPillChip(st.label, s.iconStyle == st, { AppNavSettingsStore.update { it.copy(iconStyle = st) } })
                                        }
                                    }

                                    Text("Icon Shape", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        IconShape.entries.forEach { sh ->
                                            ObsidianPillChip(sh.label, s.iconShape == sh, { AppNavSettingsStore.update { it.copy(iconShape = sh) } })
                                        }
                                    }

                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Text("Columns (${s.gridColumns})", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf(3, 4, 5, 6).forEach { cols ->
                                                ObsidianPillChip("$cols", s.gridColumns == cols, { AppNavSettingsStore.update { it.copy(gridColumns = cols) } })
                                            }
                                        }
                                    }

                                    Text("Icon Size (${s.iconSizeDp} dp)", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                    ObsidianSlider(s.iconSizeDp.toFloat(), { v -> AppNavSettingsStore.update { it.copy(iconSizeDp = v.roundToInt().coerceIn(32, 68)) } }, 32f..68f)

                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Text("App Labels", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                        ObsidianSwitch(s.showAppLabels, { v -> AppNavSettingsStore.update { it.copy(showAppLabels = v) } })
                                    }
                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Text("A–Z Scrub Wheel", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                        ObsidianSwitch(s.showAzScrubWheel, { v -> AppNavSettingsStore.update { it.copy(showAzScrubWheel = v) } })
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("App Open Mode", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        AppOpenMode.entries.forEach { m ->
                                            ObsidianPillChip(m.label, s.appOpenMode == m, { AppNavSettingsStore.update { it.copy(appOpenMode = m) } })
                                        }
                                    }
                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Text("Disable All Swipes", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                        ObsidianSwitch(s.disableAllSwipes, { v -> AppNavSettingsStore.update { it.copy(disableAllSwipes = v) } })
                                    }
                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Text("Show Apps Pill on Home", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                        ObsidianSwitch(s.showDedicatedAppsButtonOnHome, { v -> AppNavSettingsStore.update { it.copy(showDedicatedAppsButtonOnHome = v) } })
                                    }
                                    GesturePickerRow("Swipe Up", s.swipeUpAction) { act -> AppNavSettingsStore.update { it.copy(swipeUpAction = act) } }
                                    GesturePickerRow("Swipe Down", s.swipeDownAction) { act -> AppNavSettingsStore.update { it.copy(swipeDownAction = act) } }
                                    GesturePickerRow("Double Tap", s.doubleTapAction) { act -> AppNavSettingsStore.update { it.copy(doubleTapAction = act) } }
                                }
                            }
                        }
                    }

                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Sort Mode", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        AppSortMode.entries.forEach { sm ->
                                            ObsidianPillChip(sm.label, s.appSortMode == sm, { AppNavSettingsStore.update { it.copy(appSortMode = sm) } })
                                        }
                                    }

                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color(0xFF0A0A0C))
                                                .border(0.8.dp, ObsidianColors.HairlineSilver.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                        ) {
                                            if (newFolderName.isEmpty()) Text("New folder...", color = ObsidianColors.HairlineSilver, fontSize = 13.sp)
                                            BasicTextField(
                                                value = newFolderName,
                                                onValueChange = { newFolderName = it },
                                                textStyle = TextStyle(color = ObsidianColors.LuminousWhite, fontSize = 13.sp),
                                                cursorBrush = SolidColor(ObsidianColors.LuminousWhite),
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        ObsidianPillChip("Add", true, {
                                            val t = newFolderName.trim()
                                            if (t.isNotEmpty()) {
                                                val updated = folders + AppFolder("fld_${System.currentTimeMillis()}", t)
                                                AppNavSettingsStore.update { it.copy(foldersJson = AppNavSettings.encodeFolders(updated)) }
                                                newFolderName = ""
                                            }
                                        })
                                    }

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
                                            Text(folder.name, color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                            Text(
                                                text = "Delete",
                                                color = ObsidianColors.HairlineSilver,
                                                fontSize = 12.sp,
                                                modifier = Modifier.clickable {
                                                    val updated = folders.filterNot { it.id == folder.id }
                                                    AppNavSettingsStore.update { it.copy(foldersJson = AppNavSettings.encodeFolders(updated)) }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ObsidianPillChip(
                label = "Apply Apps & Drawer",
                selected = true,
                onClick = {
                    AppNavSettingsStore.applyAndNotify()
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
private fun GesturePickerRow(
    label: String,
    current: GestureAction,
    onSelect: (GestureAction) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(label, color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
        Box {
            ObsidianPillChip(current.label, current != GestureAction.NONE, { expanded = true })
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
