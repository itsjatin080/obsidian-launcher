package com.obsidian.launcher.clock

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.ui.components.SmokedGlassSurface
import com.obsidian.launcher.ui.theme.ObsidianColors

@Composable
fun ClockStudioScreen(
    onDismiss: () -> Unit
) {
    val customClocks by ClockPresetStore.customClocks.collectAsState()
    val activeHomeId by ClockPresetStore.activeHomeClockId.collectAsState()
    val activeStandbyId by ClockPresetStore.activeStandbyClockId.collectAsState()

    var tabIndex by remember { mutableIntStateOf(0) }
    var prompt by remember { mutableStateOf("") }
    var previewSpec by remember { mutableStateOf(ClockPresetStore.getHomeClock()) }

    val examplePrompts = remember {
        listOf(
            "Huge ultra thin desk clock",
            "Minimal analog dial with ticks",
            "Dot matrix retro 24h seconds",
            "Word clock top left"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianColors.PitchBlack.copy(alpha = 0.96f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Clock Studio", color = ObsidianColors.LuminousWhite, fontSize = 20.sp, fontWeight = FontWeight.Light)
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = ObsidianColors.HairlineSilver)
            }
        }

        // Top Live Preview Box
        SmokedGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(164.dp),
            shape = RoundedCornerShape(22.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianColors.PitchBlack),
                contentAlignment = Alignment.Center
            ) {
                CustomClockRenderer(spec = previewSpec.copy(sizeScale = previewSpec.sizeScale.coerceAtMost(1.0f)), batteryPct = 84)
            }
        }

        // 3 Segmented Tabs
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("16 Templates", "Prompt Builder", "My Clocks").forEachIndexed { idx, label ->
                SmokedGlassSurface(
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                    alpha = if (tabIndex == idx) 0.95f else 0.55f,
                    onClick = { tabIndex = idx }
                ) {
                    Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            color = if (tabIndex == idx) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (tabIndex) {
                0 -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(ClockTemplates.ALL, key = { it.id }) { tpl ->
                            val isSelected = previewSpec.id == tpl.id
                            SmokedGlassSurface(
                                shape = RoundedCornerShape(16.dp),
                                alpha = if (isSelected) 0.95f else 0.65f,
                                onClick = { previewSpec = tpl }
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = tpl.name,
                                        color = ObsidianColors.LuminousWhite,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tpl.style.name.replace("_", " "),
                                        color = ObsidianColors.HairlineSilver,
                                        fontSize = 9.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SmokedGlassSurface(modifier = Modifier.weight(1f).height(44.dp), shape = CircleShape) {
                                Box(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp), contentAlignment = Alignment.CenterStart) {
                                    if (prompt.isEmpty()) Text("Describe any clock...", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                                    BasicTextField(
                                        value = prompt,
                                        onValueChange = { prompt = it },
                                        singleLine = true,
                                        textStyle = TextStyle(color = ObsidianColors.LuminousWhite, fontSize = 13.sp),
                                        cursorBrush = SolidColor(ObsidianColors.LuminousWhite),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            SmokedGlassSurface(
                                modifier = Modifier.height(44.dp),
                                shape = CircleShape,
                                alpha = 0.92f,
                                onClick = { previewSpec = ClockPromptParser.parse(prompt) }
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                    Text("Generate", color = ObsidianColors.LuminousWhite, fontSize = 12.sp)
                                }
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(examplePrompts) { ex ->
                                SmokedGlassSurface(shape = CircleShape, onClick = {
                                    prompt = ex
                                    previewSpec = ClockPromptParser.parse(ex)
                                }) {
                                    Text(ex, color = ObsidianColors.HairlineSilver, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "24h" to { previewSpec = previewSpec.copy(is24Hour = !previewSpec.is24Hour) },
                                "Sec" to { previewSpec = previewSpec.copy(showSeconds = !previewSpec.showSeconds) },
                                "Date" to { previewSpec = previewSpec.copy(showDate = !previewSpec.showDate) },
                                "Ring" to { previewSpec = previewSpec.copy(showBatteryRing = !previewSpec.showBatteryRing) }
                            ).forEach { (label, act) ->
                                SmokedGlassSurface(modifier = Modifier.weight(1f), shape = CircleShape, onClick = act) {
                                    Box(modifier = Modifier.padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                                        Text(label, color = ObsidianColors.LuminousWhite, fontSize = 11.sp)
                                    }
                                }
                            }
                        }

                        Text("Size", color = ObsidianColors.HairlineSilver, fontSize = 11.sp)
                        Slider(
                            value = previewSpec.sizeScale,
                            onValueChange = { previewSpec = previewSpec.copy(sizeScale = it) },
                            valueRange = 0.6f..1.6f,
                            colors = SliderDefaults.colors(thumbColor = ObsidianColors.LuminousWhite, activeTrackColor = ObsidianColors.LuminousWhite)
                        )

                        SmokedGlassSurface(
                            modifier = Modifier.fillMaxWidth().height(40.dp),
                            shape = CircleShape,
                            onClick = { ClockPresetStore.saveCustomClock(previewSpec) }
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("Save to My Clocks", color = ObsidianColors.LuminousWhite, fontSize = 12.sp)
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(customClocks, key = { it.id }) { clk ->
                            SmokedGlassSurface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                onClick = { previewSpec = clk }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(clk.name, color = ObsidianColors.LuminousWhite, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        val tag = buildList {
                                            if (clk.id == activeHomeId) add("HOME")
                                            if (clk.id == activeStandbyId) add("STANDBY")
                                        }.joinToString(" • ")
                                        if (tag.isNotEmpty()) Text(tag, color = ObsidianColors.HairlineSilver, fontSize = 10.sp)
                                    }
                                    IconButton(onClick = { ClockPresetStore.deleteClock(clk.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = ObsidianColors.HairlineSilver)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Fixed Bottom Crystal-Glass Action Bar
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SmokedGlassSurface(
                modifier = Modifier.weight(1f).height(46.dp),
                shape = CircleShape,
                onClick = {
                    if (!previewSpec.isBuiltIn) ClockPresetStore.saveCustomClock(previewSpec)
                    ClockPresetStore.setHomeClock(previewSpec.id)
                }
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Apply to Home", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                }
            }
            SmokedGlassSurface(
                modifier = Modifier.weight(1f).height(46.dp),
                shape = CircleShape,
                onClick = {
                    if (!previewSpec.isBuiltIn) ClockPresetStore.saveCustomClock(previewSpec)
                    ClockPresetStore.setStandbyClock(previewSpec.id)
                }
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Apply to Standby", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                }
            }
        }
    }
}
