package com.obsidian.launcher.colors

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.studio.LiquidGlassCard
import com.obsidian.launcher.ui.components.ObsidianPillChip
import com.obsidian.launcher.ui.components.ObsidianScreenScaffold
import com.obsidian.launcher.ui.components.ObsidianSlider
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlin.math.atan2
import kotlin.math.roundToInt

@Composable
fun ColorsStudioScreen(
    onOpenThemeVault: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val s by ColorSettingsStore.settings.collectAsState()
    var tab by remember { mutableIntStateOf(0) }
    var selectedZone by remember { mutableStateOf(ColorZone.ACCENT) }
    var azQuery by remember { mutableStateOf("") }
    var hexInput by remember(selectedZone, s) { mutableStateOf(s.hexFor(selectedZone)) }

    val filteredColors by remember(azQuery) {
        derivedStateOf {
            val q = azQuery.trim().lowercase()
            if (q.isEmpty()) ObsidianColorCatalog.aToZColors
            else ObsidianColorCatalog.aToZColors.filter { it.name.lowercase().contains(q) || it.hex.lowercase().contains(q) }
        }
    }

    ObsidianScreenScaffold(
        title = "Colors A–Z Studio",
        onBack = onBack,
        onClose = onDismiss,
        statusPill = if (s.hasLowContrast()) "Low Contrast!" else null
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (onOpenThemeVault != null) {
                ObsidianPillChip(
                    label = "60 Color + Font Themes (WCAG AA)",
                    selected = false,
                    onClick = { onOpenThemeVault.invoke() },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Palettes", "Zones", "Wheel", "A–Z").forEachIndexed { idx, label ->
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
                            items(ObsidianColorCatalog.palettes18, key = { it.id }) { pal ->
                                LiquidGlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    onClick = { ColorSettingsStore.applyPalette(pal) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(pal.name, color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf(pal.backgroundHex, pal.surfaceCardHex, pal.primaryTextHex, pal.accentHex).forEach { hx ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(18.dp)
                                                        .clip(CircleShape)
                                                        .background(ColorSettingsStore.parseColor(hx))
                                                        .border(0.6.dp, ObsidianColors.HairlineSilver.copy(alpha = 0.5f), CircleShape)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            item { Spacer(modifier = Modifier.height(16.dp)) }
                        }
                    }

                    1 -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(ColorZone.entries, key = { it.name }) { zone ->
                                val hex = s.hexFor(zone)
                                LiquidGlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    isSelected = selectedZone == zone,
                                    onClick = {
                                        selectedZone = zone
                                        tab = 2
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(zone.label, color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(hex, color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(ColorSettingsStore.parseColor(hex))
                                                    .border(0.8.dp, ObsidianColors.HairlineSilver, CircleShape)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        var hue by remember { mutableFloatStateOf(0f) }
                        var sat by remember { mutableFloatStateOf(0.8f) }
                        var value by remember { mutableFloatStateOf(1.0f) }
                        val currentColor = Color.hsv(hue, sat, value)
                        val rInt = (currentColor.red * 255).roundToInt()
                        val gInt = (currentColor.green * 255).roundToInt()
                        val bInt = (currentColor.blue * 255).roundToInt()
                        val computedHex = String.format("#%02X%02X%02X", rInt, gInt, bInt)

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Editing: ${selectedZone.label}", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)

                            Canvas(
                                modifier = Modifier
                                    .size(180.dp)
                                    .pointerInput(Unit) {
                                        detectTapGestures { pos ->
                                            val dx = pos.x - size.width / 2f
                                            val dy = pos.y - size.height / 2f
                                            hue = (((Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()) + 360f) % 360f)
                                        }
                                    }
                                    .pointerInput(Unit) {
                                        detectDragGestures { change, _ ->
                                            change.consume()
                                            val dx = change.position.x - size.width / 2f
                                            val dy = change.position.y - size.height / 2f
                                            hue = (((Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()) + 360f) % 360f)
                                        }
                                    }
                            ) {
                                val sweep = Brush.sweepGradient(
                                    listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
                                )
                                drawCircle(brush = sweep, style = Stroke(width = 22.dp.toPx()))
                                drawCircle(color = currentColor, radius = size.minDimension * 0.25f)
                            }

                            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Saturation", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                                    ObsidianSlider(value = sat, onValueChange = { sat = it }, valueRange = 0f..1f)
                                    Text("Brightness", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                                    ObsidianSlider(value = value, onValueChange = { value = it }, valueRange = 0f..1f)

                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        BasicTextField(
                                            value = hexInput,
                                            onValueChange = { hexInput = it.take(7) },
                                            textStyle = TextStyle(color = ObsidianColors.LuminousWhite, fontSize = 14.sp),
                                            cursorBrush = SolidColor(ObsidianColors.LuminousWhite),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        ObsidianPillChip(
                                            label = "Set $computedHex",
                                            selected = true,
                                            onClick = {
                                                hexInput = computedHex
                                                ColorSettingsStore.update { it.withZone(selectedZone, computedHex) }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF0A0A0C))
                                    .border(0.8.dp, ObsidianColors.HairlineSilver.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                if (azQuery.isEmpty()) Text("Search A–Z colors...", color = ObsidianColors.HairlineSilver, fontSize = 13.sp)
                                BasicTextField(
                                    value = azQuery,
                                    onValueChange = { azQuery = it },
                                    textStyle = TextStyle(color = ObsidianColors.LuminousWhite, fontSize = 13.sp),
                                    cursorBrush = SolidColor(ObsidianColors.LuminousWhite),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                items(filteredColors, key = { it.name }) { nc ->
                                    LiquidGlassCard(
                                        shape = RoundedCornerShape(12.dp),
                                        onClick = { ColorSettingsStore.update { it.withZone(selectedZone, nc.hex) } }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(ColorSettingsStore.parseColor(nc.hex))
                                            )
                                            Column {
                                                Text(nc.name, color = ObsidianColors.LuminousWhite, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(nc.hex, color = ObsidianColors.HairlineSilver, fontSize = 10.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ObsidianPillChip(
                    label = "Reset Mono",
                    selected = false,
                    onClick = { ColorSettingsStore.resetToMonochrome() },
                    modifier = Modifier.weight(1f)
                )
                ObsidianPillChip(
                    label = "Apply Colors",
                    selected = true,
                    onClick = {
                        ColorSettingsStore.applyAndNotify()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
