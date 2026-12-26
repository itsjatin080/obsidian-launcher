package com.obsidian.launcher.studio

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.clock.ClockPresetStore
import com.obsidian.launcher.colors.ColorSettingsStore
import com.obsidian.launcher.colors.ObsidianColorCatalog
import com.obsidian.launcher.fonts.FontSettingsStore
import com.obsidian.launcher.layout.BlockPlacement
import com.obsidian.launcher.layout.BlockType
import com.obsidian.launcher.layout.GlassStyle
import com.obsidian.launcher.layout.LayoutPresetStore
import com.obsidian.launcher.layout.LayoutTemplates
import com.obsidian.launcher.motion.MotionPack
import com.obsidian.launcher.motion.MotionPresetStore
import com.obsidian.launcher.ui.components.ObsidianPillChip
import com.obsidian.launcher.ui.components.ObsidianScreenScaffold
import com.obsidian.launcher.ui.components.ObsidianSlider
import com.obsidian.launcher.ui.components.ObsidianSwitch
import com.obsidian.launcher.ui.theme.ObsidianColors
import com.obsidian.launcher.wallpaper.WallpaperPresetStore
import com.obsidian.launcher.wallpaper.WallpaperTemplates
import kotlin.math.abs

data class FullSetupPreset(
    val id: String,
    val name: String,
    val tag: String,
    val clockId: String,
    val wallpaperId: String,
    val fontId: String,
    val paletteId: String,
    val glassStyle: GlassStyle,
    val motionPack: MotionPack
)

object FullSetupCatalog {
    val all20: List<FullSetupPreset> = listOf(
        FullSetupPreset("fs_flagship", "Obsidian Flagship", "Classic • Crystal", "tpl_obsidian_tabular", "wp_liquid_ribbons", "inter_clean", "pal_obsidian", GlassStyle.CRYSTAL_CLEAR, MotionPack.CINETIC_CUT),
        FullSetupPreset("fs_stealth", "Pure Stealth Zero", "#000000 • 0ms", "tpl_ghost_micro", "wp_stealth_zero", "sans_thin", "pal_stealth", GlassStyle.OLED_FLAT, MotionPack.OBSIDIAN_ZERO),
        FullSetupPreset("fs_cyber", "Cyber Cyan HUD", "Telemetry • Cyan", "tpl_telemetry_hud", "wp_perspective_tunnel", "sans_condensed", "pal_cyber", GlassStyle.CRYSTAL_CLEAR, MotionPack.CYBER_SNAP),
        FullSetupPreset("fs_swiss", "Swiss Editorial", "Stacked • Serif", "tpl_stacked_monolith", "wp_architectural_grid", "serif_editorial", "pal_paper", GlassStyle.SMOKED_GLASS, MotionPack.LIQUID_MERCURY),
        FullSetupPreset("fs_exam", "Exam Lockdown Pro", "Focus • Emerald", "tpl_dot_matrix", "wp_dot_matrix_field", "mono_terminal", "pal_matrix", GlassStyle.SMOKED_GLASS, MotionPack.OBSIDIAN_ZERO),
        FullSetupPreset("fs_gaming", "Gaming Free Fire", "0ms • Zero Sensors", "tpl_ghost_micro", "wp_stealth_zero", "sans_condensed", "pal_stealth", GlassStyle.OLED_FLAT, MotionPack.OBSIDIAN_ZERO),
        FullSetupPreset("fs_gold", "Analog Luxury Gold", "Roman • Solar", "tpl_roman_chrono", "wp_concentric_arcs", "serif_editorial", "pal_solar", GlassStyle.CRYSTAL_CLEAR, MotionPack.GRAVITY_FLOAT),
        FullSetupPreset("fs_thumb", "Thumb One-Hand", "Bottom • Crystal", "tpl_stacked_monolith", "wp_corner_vignette", "inter_clean", "pal_obsidian", GlassStyle.CRYSTAL_CLEAR, MotionPack.HYPER_120HZ),
        FullSetupPreset("fs_deepwork", "Deep Work Night", "Orbit • Amber", "tpl_orbital_chrono", "wp_eclipse_halo", "sans_light", "pal_amber", GlassStyle.OLED_FLAT, MotionPack.GRAVITY_FLOAT),
        FullSetupPreset("fs_media", "Media Cockpit", "Pill • Soundwave", "tpl_pill_capsule", "wp_soundwave_horizon", "inter_clean", "pal_arctic", GlassStyle.CRYSTAL_CLEAR, MotionPack.LIQUID_MERCURY),
        FullSetupPreset("fs_terminal", "Terminal Hacker", "LED • Krypton", "tpl_dot_matrix", "wp_circuit_traces", "mono_terminal", "pal_matrix", GlassStyle.OLED_FLAT, MotionPack.CYBER_SNAP),
        FullSetupPreset("fs_arctic", "Arctic Glass", "Airy • Frost", "tpl_zero_weight_airy", "wp_top_wash", "sans_thin", "pal_arctic", GlassStyle.CRYSTAL_CLEAR, MotionPack.HYPER_120HZ),
        FullSetupPreset("fs_rose", "Rose Titanium", "Battery • Velvet", "tpl_battery_halo", "wp_velvet_fold", "sans_light", "pal_rose", GlassStyle.CRYSTAL_CLEAR, MotionPack.LIQUID_MERCURY),
        FullSetupPreset("fs_crimson", "Crimson Tactical", "Flip • Hex", "tpl_split_flip", "wp_hex_stealth", "sans_condensed", "pal_crimson", GlassStyle.SMOKED_GLASS, MotionPack.CYBER_SNAP),
        FullSetupPreset("fs_reader", "Reader Calm", "Word • Paper", "tpl_word_clock", "wp_obsidian_pure", "serif_editorial", "pal_paper", GlassStyle.OLED_FLAT, MotionPack.OBSIDIAN_ZERO),
        FullSetupPreset("fs_command", "Command Center", "Divider • Silver", "tpl_swiss_asymmetric", "wp_architectural_grid", "sans_medium", "pal_titanium", GlassStyle.SMOKED_GLASS, MotionPack.CINETIC_CUT),
        FullSetupPreset("fs_lefthand", "Left-Hand Reach", "Micro • Vignette", "tpl_ghost_micro", "wp_corner_vignette", "inter_clean", "pal_obsidian", GlassStyle.CRYSTAL_CLEAR, MotionPack.HYPER_120HZ),
        FullSetupPreset("fs_cosmic", "Cosmic Nebula", "Orbital • UV", "tpl_orbital_chrono", "wp_nebula_mist", "sans_light", "pal_uv", GlassStyle.CRYSTAL_CLEAR, MotionPack.GRAVITY_FLOAT),
        FullSetupPreset("fs_carbon", "Carbon Minimal", "7-Seg • Titanium", "tpl_seven_segment", "wp_carbon_weave", "sans_condensed_light", "pal_titanium", GlassStyle.SMOKED_GLASS, MotionPack.CINETIC_CUT),
        FullSetupPreset("fs_blank", "Blank Studio Canvas", "Empty Starter", "tpl_obsidian_tabular", "wp_stealth_zero", "inter_clean", "pal_obsidian", GlassStyle.OLED_FLAT, MotionPack.OBSIDIAN_ZERO)
    )
}

@Composable
fun FullSetupStudioScreen(
    onBack: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val bundles by StudioProfileStore.bundles.collectAsState()
    var tab by remember { mutableIntStateOf(0) }
    var selectedPreset by remember { mutableStateOf(FullSetupCatalog.all20.first()) }

    // 10-Block Drag Canvas state with Undo/Redo (up to 20 snapshots)
    val initialBlocks = remember {
        BlockType.entries.mapIndexed { idx, t ->
            BlockPlacement(
                type = t,
                xFrac = 0.5f,
                yFrac = (0.14f + idx * 0.08f).coerceAtMost(0.88f),
                visible = t in listOf(BlockType.CLOCK, BlockType.DATE, BlockType.SEARCH_BAR, BlockType.COMPASS)
            )
        }
    }
    var blocks by remember { mutableStateOf(initialBlocks) }
    val undoStack = remember { mutableStateListOf<List<BlockPlacement>>() }
    val redoStack = remember { mutableStateListOf<List<BlockPlacement>>() }
    var selectedBlock by remember { mutableStateOf(BlockType.CLOCK) }
    var gridMode by remember { mutableIntStateOf(0) } // 0=Off, 1=4x8, 2=8x16
    var activePage by remember { mutableIntStateOf(0) } // 0=Page 1, 1=Page 2, 2=Dock
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var isDragging by remember { mutableStateOf(false) }

    fun pushUndo(snapshot: List<BlockPlacement>) {
        if (undoStack.size >= 20) undoStack.removeAt(0)
        undoStack.add(snapshot)
        redoStack.clear()
    }

    ObsidianScreenScaffold(
        title = "Full Setup Studio",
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
                listOf("Setups (20)", "Drag Canvas", "My Setups").forEachIndexed { idx, label ->
                    ObsidianPillChip(label, tab == idx, { tab = idx }, modifier = Modifier.weight(1f))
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
                            items(FullSetupCatalog.all20, key = { it.id }) { preset ->
                                LiquidGlassCard(
                                    shape = RoundedCornerShape(14.dp),
                                    isSelected = selectedPreset.id == preset.id,
                                    onClick = { selectedPreset = preset }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(preset.name, color = ObsidianColors.LuminousWhite, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(preset.tag, color = ObsidianColors.HairlineSilver, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Page 1 (Home)", "Page 2 (Apps)", "Dock", "Control Center").forEachIndexed { idx, lbl ->
                                    ObsidianPillChip(lbl, activePage == idx, { activePage = idx })
                                }
                                ObsidianPillChip("Grid: ${listOf("Off", "4x8", "8x16")[gridMode]}", gridMode > 0, { gridMode = (gridMode + 1) % 3 })
                                ObsidianPillChip("Undo (${undoStack.size})", false, {
                                    if (undoStack.isNotEmpty()) {
                                        redoStack.add(blocks)
                                        blocks = undoStack.removeAt(undoStack.lastIndex)
                                    }
                                })
                                ObsidianPillChip("Redo (${redoStack.size})", false, {
                                    if (redoStack.isNotEmpty()) {
                                        undoStack.add(blocks)
                                        blocks = redoStack.removeAt(redoStack.lastIndex)
                                    }
                                })
                                ObsidianPillChip("Blank", false, {
                                    pushUndo(blocks)
                                    blocks = blocks.map { it.copy(visible = false) }
                                })
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFF0A0A0C))
                                    .border(0.8.dp, ObsidianColors.HairlineSilver.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                                    .onSizeChanged { canvasSize = it }
                            ) {
                                if (gridMode > 0 || isDragging) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        if (gridMode > 0) {
                                            val cols = if (gridMode == 1) 4 else 8
                                            val rows = if (gridMode == 1) 8 else 16
                                            val c = ObsidianColors.HairlineSilver.copy(alpha = 0.14f)
                                            for (i in 1 until cols) drawLine(c, Offset(size.width * i / cols, 0f), Offset(size.width * i / cols, size.height), 0.5.dp.toPx())
                                            for (j in 1 until rows) drawLine(c, Offset(0f, size.height * j / rows), Offset(size.width, size.height * j / rows), 0.5.dp.toPx())
                                        }
                                        if (isDragging) {
                                            val snapC = ObsidianColors.HairlineSilver.copy(alpha = 0.45f)
                                            drawLine(snapC, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), 0.8.dp.toPx())
                                            drawLine(snapC, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 0.8.dp.toPx())
                                        }
                                    }
                                }

                                blocks.filter { it.visible }.forEach { blk ->
                                    val isSel = selectedBlock == blk.type
                                    Box(
                                        modifier = Modifier
                                            .graphicsLayer {
                                                translationX = (blk.xFrac * canvasSize.width) - (canvasSize.width * 0.1f)
                                                translationY = (blk.yFrac * canvasSize.height) - (canvasSize.height * 0.04f)
                                                scaleX = blk.scale
                                                scaleY = blk.scale
                                            }
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF1A1A1D))
                                            .border(if (isSel) 1.2.dp else 0.8.dp, if (isSel) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                            .pointerInput(blk.type) { detectTapGestures { selectedBlock = blk.type } }
                                            .pointerInput(blk.type, canvasSize) {
                                                detectDragGestures(
                                                    onDragStart = {
                                                        selectedBlock = blk.type
                                                        pushUndo(blocks)
                                                        isDragging = true
                                                    },
                                                    onDragEnd = { isDragging = false },
                                                    onDragCancel = { isDragging = false },
                                                    onDrag = { change, drag ->
                                                        change.consume()
                                                        val dx = drag.x / canvasSize.width.coerceAtLeast(1)
                                                        val dy = drag.y / canvasSize.height.coerceAtLeast(1)
                                                        blocks = blocks.map { item ->
                                                            if (item.type == blk.type && !item.locked) {
                                                                var nx = (item.xFrac + dx).coerceIn(0.08f, 0.92f)
                                                                var ny = (item.yFrac + dy).coerceIn(0.06f, 0.92f)
                                                                if (abs(nx - 0.5f) < 0.025f) nx = 0.5f
                                                                if (abs(ny - 0.5f) < 0.025f) ny = 0.5f
                                                                item.copy(xFrac = nx, yFrac = ny)
                                                            } else item
                                                        }
                                                    }
                                                )
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(blk.type.name.replace("_", " "), color = ObsidianColors.LuminousWhite, fontSize = 11.sp)
                                    }
                                }
                            }

                            val activeBlk = blocks.firstOrNull { it.type == selectedBlock }
                            if (activeBlk != null) {
                                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                            Text("Block: ${activeBlk.type.name}", color = ObsidianColors.LuminousWhite, fontSize = 12.sp)
                                            ObsidianSwitch(activeBlk.visible, { v ->
                                                pushUndo(blocks)
                                                blocks = blocks.map { if (it.type == activeBlk.type) it.copy(visible = v) else it }
                                            })
                                        }
                                        ObsidianSlider(activeBlk.scale, { sc ->
                                            blocks = blocks.map { if (it.type == activeBlk.type) it.copy(scale = sc) else it }
                                        }, 0.5f..1.8f)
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
                            item {
                                ObsidianPillChip(
                                    label = "Save Current Setup (${bundles.size})",
                                    selected = true,
                                    onClick = { StudioProfileStore.saveCurrentAsSetup("Setup ${bundles.size + 1}") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            items(bundles, key = { it.id }) { b ->
                                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                                    Row(Modifier.fillMaxWidth().padding(14.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Text(b.name, color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                                        Text(GlassSettings.fromJson(b.glassSettingsJson)?.glassStyle?.name ?: "SMOKED_GLASS", color = ObsidianColors.HairlineSilver, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ObsidianPillChip(
                label = "Apply Full Setup",
                selected = true,
                onClick = {
                    ClockPresetStore.setHomeClock(selectedPreset.clockId)
                    WallpaperTemplates.ALL.firstOrNull { it.id == selectedPreset.wallpaperId }?.let {
                        WallpaperPresetStore.applyToHome(context, it)
                    }
                    FontSettingsStore.update { it.copy(activeFontId = selectedPreset.fontId) }
                    ObsidianColorCatalog.palettes18.firstOrNull { it.id == selectedPreset.paletteId }?.let {
                        ColorSettingsStore.applyPalette(it)
                    }
                    GlassSettingsStore.update { it.copy(glassStyle = selectedPreset.glassStyle) }
                    MotionPresetStore.applyPack(selectedPreset.motionPack)
                    LayoutPresetStore.applyLayout(context, LayoutTemplates.ALL.first().copy(blocks = blocks), autoMatchAssets = false)
                    ObsidianStateBus.bumpRevision("Full Setup Applied \u2713")
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    }
}
