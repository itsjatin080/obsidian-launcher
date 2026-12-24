package com.obsidian.launcher.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.ui.components.SmokedGlassSurface
import com.obsidian.launcher.ui.theme.ObsidianColors

@Composable
fun LayoutStudioScreen(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val customLayouts by LayoutPresetStore.customLayouts.collectAsState()
    val categories = remember {
        listOf("All", "Minimal OLED", "One-Hand Speed", "Focus & Study", "Media & Special", "My Setups")
    }

    var selectedCat by remember { mutableStateOf("All") }
    var autoMatch by remember { mutableStateOf(true) }
    var previewSpec by remember { mutableStateOf(LayoutPresetStore.getActiveLayout()) }
    var selectedBlock by remember { mutableStateOf<BlockType?>(null) }

    val filtered = remember(selectedCat, customLayouts) {
        when (selectedCat) {
            "All" -> LayoutTemplates.ALL
            "My Setups" -> customLayouts
            else -> LayoutTemplates.ALL.filter { it.category == selectedCat }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianColors.PitchBlack.copy(alpha = 0.96f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Layout Studio", color = ObsidianColors.LuminousWhite, fontSize = 20.sp, fontWeight = FontWeight.Light)
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = ObsidianColors.HairlineSilver)
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(categories) { cat ->
                SmokedGlassSurface(
                    shape = CircleShape,
                    alpha = if (selectedCat == cat) 0.95f else 0.55f,
                    onClick = { selectedCat = cat }
                ) {
                    Text(
                        text = cat,
                        color = if (selectedCat == cat) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { it.id }) { tpl ->
                SmokedGlassSurface(
                    shape = RoundedCornerShape(14.dp),
                    alpha = if (previewSpec.id == tpl.id) 0.95f else 0.6f,
                    onClick = {
                        previewSpec = tpl
                        selectedBlock = null
                    }
                ) {
                    Text(
                        text = tpl.name,
                        color = ObsidianColors.LuminousWhite,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Auto-Match Clock & Wallpaper", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
            Switch(checked = autoMatch, onCheckedChange = { autoMatch = it })
        }

        // Interactive Drag-and-Drop Canvas
        SmokedGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(22.dp)
        ) {
            LayoutCanvasRenderer(
                spec = previewSpec,
                editMode = true,
                selectedBlock = selectedBlock,
                onSelectBlock = { selectedBlock = it },
                onMoveBlock = { type, nx, ny ->
                    previewSpec = previewSpec.copy(
                        blocks = previewSpec.blocks.map {
                            if (it.type == type) it.copy(xFrac = nx, yFrac = ny) else it
                        }
                    )
                }
            )
        }

        val activeBlock = previewSpec.blocks.firstOrNull { it.type == selectedBlock }
        if (activeBlock != null) {
            SmokedGlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Text("${activeBlock.type.name} Scale", color = ObsidianColors.HairlineSilver, fontSize = 11.sp)
                    Slider(
                        value = activeBlock.scale,
                        onValueChange = { s ->
                            previewSpec = previewSpec.copy(
                                blocks = previewSpec.blocks.map {
                                    if (it.type == activeBlock.type) it.copy(scale = s) else it
                                }
                            )
                        },
                        valueRange = 0.6f..1.6f,
                        colors = SliderDefaults.colors(thumbColor = ObsidianColors.LuminousWhite, activeTrackColor = ObsidianColors.LuminousWhite)
                    )
                }
            }
        }

        SmokedGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = CircleShape,
            alpha = 0.92f,
            onClick = {
                LayoutPresetStore.applyLayout(context, previewSpec, autoMatch)
                onDismiss()
            }
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Apply Layout", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
            }
        }
    }
}
