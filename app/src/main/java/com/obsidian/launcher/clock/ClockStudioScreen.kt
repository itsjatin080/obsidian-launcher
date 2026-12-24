package com.obsidian.launcher.clock

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.studio.LiquidGlassCard
import com.obsidian.launcher.ui.components.ObsidianPillChip
import com.obsidian.launcher.ui.components.ObsidianScreenScaffold
import com.obsidian.launcher.ui.components.ObsidianSlider
import com.obsidian.launcher.ui.components.ObsidianSwitch
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlin.math.abs

@Composable
fun ClockStudioScreen(
    onBack: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val activeHomeId by ClockPresetStore.activeHomeClockId.collectAsState()
    val customClocks by ClockPresetStore.customClocks.collectAsState()
    var previewSpec by remember { mutableStateOf(ClockPresetStore.getHomeClock()) }
    var tabIndex by remember { mutableIntStateOf(0) }
    var filterIndex by remember { mutableIntStateOf(0) }

    // Drag Builder state
    var canvasSpec by remember { mutableStateOf(ClockCustomCanvasSpec()) }
    var selectedElement by remember { mutableStateOf(ClockElementType.HOUR) }
    var boxSize by remember { mutableStateOf(IntSize(1, 1)) }
    var isDragging by remember { mutableStateOf(false) }

    ObsidianScreenScaffold(
        title = "Clock Studio",
        onBack = onBack,
        onClose = onDismiss
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Live Preview Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF0A0A0C))
                    .border(0.8.dp, ObsidianColors.HairlineSilver.copy(alpha = 0.25f), RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                CustomClockRenderer(spec = previewSpec)
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 4 Sub-tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Templates", "Drag Builder", "Customize", "Saved (${customClocks.size})").forEachIndexed { idx, label ->
                    ObsidianPillChip(
                        label = label,
                        selected = tabIndex == idx,
                        onClick = { tabIndex = idx }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box(modifier = Modifier.weight(1f)) {
                when (tabIndex) {
                    0 -> {
                        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("All (32)", "Minimal", "Sci-Fi", "Analog", "Glass").forEachIndexed { idx, lbl ->
                                    ObsidianPillChip(
                                        label = lbl,
                                        selected = filterIndex == idx,
                                        onClick = { filterIndex = idx }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            val list = when (filterIndex) {
                                1 -> ClockTemplates.ALL.subList(0, 8)
                                2 -> ClockTemplates.ALL.subList(8, 16)
                                3 -> ClockTemplates.ALL.subList(16, 24)
                                4 -> ClockTemplates.ALL.subList(24, 32)
                                else -> ClockTemplates.ALL
                            }
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(list, key = { it.id }) { tpl ->
                                    LiquidGlassCard(
                                        shape = RoundedCornerShape(14.dp),
                                        isSelected = previewSpec.id == tpl.id,
                                        onClick = { previewSpec = tpl }
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(tpl.name, color = ObsidianColors.LuminousWhite, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(tpl.style.name.replace("_", " "), color = ObsidianColors.HairlineSilver, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFF0A0A0C))
                                    .border(0.8.dp, ObsidianColors.HairlineSilver.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                                    .onSizeChanged { boxSize = it }
                            ) {
                                if (isDragging) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawLine(ObsidianColors.HairlineSilver.copy(alpha = 0.35f), Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), 0.8.dp.toPx())
                                        drawLine(ObsidianColors.HairlineSilver.copy(alpha = 0.35f), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 0.8.dp.toPx())
                                    }
                                }

                                canvasSpec.elements.filter { it.visible }.forEach { el ->
                                    val isSel = selectedElement == el.type
                                    val text = when (el.type) {
                                        ClockElementType.HOUR -> "12"
                                        ClockElementType.MINUTE -> "02"
                                        ClockElementType.SECONDS -> "45"
                                        ClockElementType.DATE -> el.dateFormat
                                        ClockElementType.WEEKDAY -> "THU"
                                        ClockElementType.AM_PM -> "PM"
                                        ClockElementType.BATTERY_RING -> "88%"
                                        ClockElementType.DECOR_LINE -> "────"
                                    }
                                    Box(
                                        modifier = Modifier
                                            .graphicsLayer {
                                                translationX = (el.xFrac * boxSize.width) - (boxSize.width * 0.08f)
                                                translationY = (el.yFrac * boxSize.height) - (boxSize.height * 0.08f)
                                                scaleX = el.scale
                                                scaleY = el.scale
                                            }
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(
                                                width = if (isSel) 1.dp else 0.dp,
                                                color = if (isSel) ObsidianColors.LuminousWhite else Color.Transparent,
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .pointerInput(el.type, boxSize) {
                                                detectTapGestures { selectedElement = el.type }
                                            }
                                            .pointerInput(el.type, boxSize) {
                                                detectDragGestures(
                                                    onDragStart = {
                                                        selectedElement = el.type
                                                        isDragging = true
                                                    },
                                                    onDragEnd = { isDragging = false },
                                                    onDragCancel = { isDragging = false },
                                                    onDrag = { change, drag ->
                                                        change.consume()
                                                        val dx = drag.x / boxSize.width.coerceAtLeast(1)
                                                        val dy = drag.y / boxSize.height.coerceAtLeast(1)
                                                        canvasSpec = canvasSpec.copy(
                                                            elements = canvasSpec.elements.map { item ->
                                                                if (item.type == el.type) {
                                                                    var nx = (item.xFrac + dx).coerceIn(0.08f, 0.92f)
                                                                    var ny = (item.yFrac + dy).coerceIn(0.08f, 0.92f)
                                                                    if (abs(nx - 0.5f) < 0.02f) nx = 0.5f
                                                                    if (abs(ny - 0.5f) < 0.02f) ny = 0.5f
                                                                    item.copy(xFrac = nx, yFrac = ny)
                                                                } else item
                                                            }
                                                        )
                                                    }
                                                )
                                            }
                                            .padding(6.dp)
                                    ) {
                                        Text(text, color = ObsidianColors.LuminousWhite, fontSize = 18.sp, fontWeight = FontWeight(el.weight))
                                    }
                                }
                            }

                            val activeEl = canvasSpec.elements.firstOrNull { it.type == selectedElement }
                            if (activeEl != null) {
                                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                            Text("Selected: ${activeEl.type.label}", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                            ObsidianSwitch(
                                                checked = activeEl.visible,
                                                onCheckedChange = { v ->
                                                    canvasSpec = canvasSpec.copy(
                                                        elements = canvasSpec.elements.map { if (it.type == activeEl.type) it.copy(visible = v) else it }
                                                    )
                                                }
                                            )
                                        }
                                        ObsidianSlider(
                                            value = activeEl.scale,
                                            onValueChange = { sc ->
                                                canvasSpec = canvasSpec.copy(
                                                    elements = canvasSpec.elements.map { if (it.type == activeEl.type) it.copy(scale = sc) else it }
                                                )
                                            },
                                            valueRange = 0.5f..2.2f
                                        )
                                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                                            ObsidianPillChip(
                                                label = "Reset",
                                                selected = false,
                                                onClick = { canvasSpec = ClockCustomCanvasSpec() },
                                                modifier = Modifier.weight(1f)
                                            )
                                            ObsidianPillChip(
                                                label = "Save Custom",
                                                selected = true,
                                                onClick = {
                                                    val custom = previewSpec.copy(
                                                        id = "clk_${System.currentTimeMillis()}",
                                                        name = "Custom Canvas",
                                                        isBuiltIn = false
                                                    )
                                                    ClockPresetStore.saveCustomClock(custom)
                                                    previewSpec = custom
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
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
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Size (${String.format("%.2f", previewSpec.sizeScale)}x)", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                    ObsidianSlider(
                                        value = previewSpec.sizeScale,
                                        onValueChange = { previewSpec = previewSpec.copy(sizeScale = it) },
                                        valueRange = 0.6f..1.8f
                                    )
                                    Text("Weight (${previewSpec.fontWeight})", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                    ObsidianSlider(
                                        value = previewSpec.fontWeight.toFloat(),
                                        onValueChange = { previewSpec = previewSpec.copy(fontWeight = it.toInt()) },
                                        valueRange = 100f..700f
                                    )
                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Text("24-Hour Format", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                        ObsidianSwitch(previewSpec.is24Hour, { previewSpec = previewSpec.copy(is24Hour = it) })
                                    }
                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Text("Show Seconds", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                        ObsidianSwitch(previewSpec.showSeconds, { previewSpec = previewSpec.copy(showSeconds = it) })
                                    }
                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Text("Show Date", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                        ObsidianSwitch(previewSpec.showDate, { previewSpec = previewSpec.copy(showDate = it) })
                                    }
                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Text("Smooth Sweep", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                        ObsidianSwitch(previewSpec.smoothSweep, { previewSpec = previewSpec.copy(smoothSweep = it) })
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(customClocks, key = { it.id }) { clk ->
                                LiquidGlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    isSelected = activeHomeId == clk.id,
                                    onClick = { previewSpec = clk }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(clk.name, color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            ObsidianPillChip("Dup", false, { ClockPresetStore.duplicateClock(clk.id) })
                                            ObsidianPillChip("Del", false, { ClockPresetStore.deleteClock(clk.id) })
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Fixed Bottom Apply Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ObsidianPillChip(
                    label = "Apply to Home",
                    selected = true,
                    onClick = {
                        if (!previewSpec.isBuiltIn) ClockPresetStore.saveCustomClock(previewSpec)
                        ClockPresetStore.setHomeClock(previewSpec.id)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
                ObsidianPillChip(
                    label = "Apply to Standby",
                    selected = false,
                    onClick = {
                        if (!previewSpec.isBuiltIn) ClockPresetStore.saveCustomClock(previewSpec)
                        ClockPresetStore.setStandbyClock(previewSpec.id)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
