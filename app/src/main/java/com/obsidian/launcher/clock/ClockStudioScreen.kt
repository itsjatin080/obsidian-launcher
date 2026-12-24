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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
    val savedClocks by ClockPresetStore.clocks.collectAsState()
    val activeHomeId by ClockPresetStore.activeHomeClockId.collectAsState()
    val activeStandbyId by ClockPresetStore.activeStandbyClockId.collectAsState()

    var prompt by remember { mutableStateOf("") }
    var previewSpec by remember { mutableStateOf(ClockPresetStore.getHomeClock()) }

    val examplePrompts = remember {
        listOf(
            "Huge ultra thin digital clock",
            "Minimal analog dial with ticks",
            "Stacked vertical bold clock",
            "Orbit ring battery clock",
            "Compact glass card 12h seconds"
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
            Text("Prompt-to-Clock Studio", color = ObsidianColors.LuminousWhite, fontSize = 20.sp, fontWeight = FontWeight.Light)
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = ObsidianColors.HairlineSilver)
            }
        }

        // Live Top Preview Box
        SmokedGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp),
            shape = RoundedCornerShape(22.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianColors.PitchBlack),
                contentAlignment = Alignment.Center
            ) {
                CustomClockRenderer(spec = previewSpec, batteryPct = 84)
            }
        }

        // Prompt Input + Generate
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmokedGlassSurface(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
                shape = CircleShape
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (prompt.isEmpty()) {
                        Text("Describe any clock...", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                    }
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
                Box(modifier = Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                    Text("Generate", color = ObsidianColors.LuminousWhite, fontSize = 12.sp)
                }
            }
        }

        // Example Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(examplePrompts) { ex ->
                SmokedGlassSurface(
                    shape = CircleShape,
                    onClick = {
                        prompt = ex
                        previewSpec = ClockPromptParser.parse(ex)
                    }
                ) {
                    Text(
                        text = ex,
                        color = ObsidianColors.HairlineSilver,
                        fontSize = 11.sp,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Fine-tune toggles
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                "24h" to { previewSpec = previewSpec.copy(is24Hour = !previewSpec.is24Hour) },
                "Sec" to { previewSpec = previewSpec.copy(showSeconds = !previewSpec.showSeconds) },
                "Glass" to { previewSpec = previewSpec.copy(showGlassCard = !previewSpec.showGlassCard) },
                "Ring" to { previewSpec = previewSpec.copy(showBatteryRing = !previewSpec.showBatteryRing) }
            ).forEach { (label, act) ->
                SmokedGlassSurface(modifier = Modifier.weight(1f), shape = CircleShape, onClick = act) {
                    Box(modifier = Modifier.padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                        Text(label, color = ObsidianColors.LuminousWhite, fontSize = 11.sp)
                    }
                }
            }
        }

        // Save & Apply Actions
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmokedGlassSurface(
                modifier = Modifier.weight(1f).height(40.dp),
                shape = CircleShape,
                onClick = { ClockPresetStore.saveClock(previewSpec) }
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Save", color = ObsidianColors.LuminousWhite, fontSize = 12.sp)
                }
            }
            SmokedGlassSurface(
                modifier = Modifier.weight(1f).height(40.dp),
                shape = CircleShape,
                onClick = {
                    ClockPresetStore.saveClock(previewSpec)
                    ClockPresetStore.setHomeClock(previewSpec.id)
                }
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Set Home", color = ObsidianColors.LuminousWhite, fontSize = 12.sp)
                }
            }
            SmokedGlassSurface(
                modifier = Modifier.weight(1f).height(40.dp),
                shape = CircleShape,
                onClick = {
                    ClockPresetStore.saveClock(previewSpec)
                    ClockPresetStore.setStandbyClock(previewSpec.id)
                }
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Set Standby", color = ObsidianColors.LuminousWhite, fontSize = 12.sp)
                }
            }
        }

        // Saved Clocks Library
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(savedClocks, key = { it.id }) { clk ->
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
                            Text(
                                text = clk.name,
                                color = ObsidianColors.LuminousWhite,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val tag = buildList {
                                if (clk.id == activeHomeId) add("HOME")
                                if (clk.id == activeStandbyId) add("STANDBY")
                            }.joinToString(" • ")
                            if (tag.isNotEmpty()) {
                                Text(tag, color = ObsidianColors.HairlineSilver, fontSize = 10.sp)
                            }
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
