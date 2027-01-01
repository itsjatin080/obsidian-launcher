package com.obsidian.launcher.osbuilder

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.obsidian.launcher.ui.components.ParticleDissolveBox
import com.obsidian.launcher.ui.components.rememberDissolveController
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ObsidianOsBuilderScreen(
    onBack: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val activeSurface by OsBlueprintStore.activeSurface.collectAsState()
    val blueprint by OsBlueprintStore.activeBlueprint.collectAsState()
    val savedBlueprints by OsBlueprintStore.savedBlueprints.collectAsState()
    val sfxEnabled by CockpitSoundEngine.enabled.collectAsState()

    LaunchedEffect(Unit) {
        CockpitSoundEngine.init(context)
    }

    var selectedPageIdx by remember(activeSurface) { mutableIntStateOf(0) }
    val safePageIdx = selectedPageIdx.coerceIn(0, (blueprint.pages.size - 1).coerceAtLeast(0))
    val activePage = blueprint.pages.getOrNull(safePageIdx)

    var selectedNodeId by remember(activeSurface) { mutableStateOf<String?>(null) }
    val selectedNode = activePage?.modules?.firstOrNull { it.id == selectedNodeId }

    var controlTab by remember { mutableIntStateOf(0) }
    var trayExpanded by remember { mutableStateOf(true) }
    val mouseState = remember { VirtualMouseState() }
    LaunchedEffect(controlTab) {
        mouseState.isMouseModeEnabled = (controlTab == 3)
        if (controlTab != 3) {
            mouseState.grabbedNodeId = null
            mouseState.showContextMenu = false
        }
    }
    var showSaveDialog by remember { mutableStateOf(false) }
    var saveName by remember(blueprint.name) { mutableStateOf(blueprint.name) }

    val pageDissolve = rememberDissolveController()
    val nodeDissolve = rememberDissolveController()

    var previewBoundsInRoot by remember { mutableStateOf(Rect.Zero) }
    var draggedTemplate by remember { mutableStateOf<OsScreenTemplate?>(null) }
    var dragPointerInRoot by remember { mutableStateOf(Offset.Zero) }
    var isOverDropZone by remember { mutableStateOf(false) }
    var wasOverDropZone by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF050505))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // 1. Header (56.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = Color(0xFFF5F5F7), modifier = Modifier.size(20.dp))
                }
                Text(
                    text = blueprint.name,
                    color = Color(0xFFF5F5F7),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable { showSaveDialog = true }
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(
                    onClick = {
                        val next = !sfxEnabled
                        CockpitSoundEngine.setEnabled(context, next)
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (next) CockpitSoundEngine.playLeverToggle(true)
                    },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = if (sfxEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                        contentDescription = "Cockpit Sound",
                        tint = if (sfxEnabled) Color(0xFFF5F5F7) else Color(0xFF636368),
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = { OsBlueprintStore.undo() }, enabled = OsBlueprintStore.canUndo(), modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.Undo, contentDescription = "Undo", tint = if (OsBlueprintStore.canUndo()) Color(0xFFF5F5F7) else Color(0xFF48484E), modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { OsBlueprintStore.redo() }, enabled = OsBlueprintStore.canRedo(), modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.Redo, contentDescription = "Redo", tint = if (OsBlueprintStore.canRedo()) Color(0xFFF5F5F7) else Color(0xFF48484E), modifier = Modifier.size(18.dp))
                }
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF5F5F7))
                        .clickable {
                            CockpitSoundEngine.playApplyChime()
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            OsBlueprintStore.applyToHome(context)
                            Toast.makeText(context, "OS Applied", Toast.LENGTH_SHORT).show()
                        }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("APPLY OS", color = Color(0xFF050505), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // 2. Surface Bar (36.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OsSurfaceType.entries.filter { it != OsSurfaceType.COMPASS_VIEW }.forEach { surf ->
                val sel = surf == activeSurface
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (sel) Color(0xFFF5F5F7) else Color(0xFF121215))
                        .border(0.5.dp, Color(0xFF26262C), CircleShape)
                        .clickable {
                            CockpitSoundEngine.playGearShift()
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            OsBlueprintStore.setSurface(surf)
                        }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = surf.label,
                        color = if (sel) Color(0xFF050505) else Color(0xFFAEAEB2),
                        fontSize = 11.sp,
                        fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }

        // 3. Multi-Screen Deck Strip (56.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(Color(0xFF08080A))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            blueprint.pages.forEachIndexed { idx, page ->
                val isSel = idx == safePageIdx
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSel) Color(0xFFF5F5F7) else Color(0xFF121215))
                        .border(0.5.dp, Color(0xFF26262C), RoundedCornerShape(10.dp))
                        .clickable {
                            selectedPageIdx = idx
                            selectedNodeId = null
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isSel && idx > 0) {
                        Icon(
                            Icons.Rounded.ChevronLeft,
                            contentDescription = "Move Left",
                            tint = Color(0xFF050505),
                            modifier = Modifier.size(15.dp).clickable {
                                CockpitSoundEngine.playGearShift()
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                OsBlueprintStore.reorderPage(idx, idx - 1)
                                selectedPageIdx = idx - 1
                            }
                        )
                    }
                    Text(
                        text = "${idx + 1}. ${page.title}",
                        color = if (isSel) Color(0xFF050505) else Color(0xFFAEAEB2),
                        fontSize = 11.sp,
                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal
                    )
                    if (isSel && idx < blueprint.pages.lastIndex) {
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = "Move Right",
                            tint = Color(0xFF050505),
                            modifier = Modifier.size(15.dp).clickable {
                                CockpitSoundEngine.playGearShift()
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                OsBlueprintStore.reorderPage(idx, idx + 1)
                                selectedPageIdx = idx + 1
                            }
                        )
                    }
                }
            }
            Text(
                text = "+ Screen",
                color = Color(0xFFF5F5F7),
                fontSize = 11.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1A1A1F))
                    .border(0.5.dp, Color(0xFF2C2C32), RoundedCornerShape(10.dp))
                    .clickable {
                        OsBlueprintStore.addPage()
                        selectedPageIdx = blueprint.pages.size
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
            if (blueprint.pages.size > 1 && activePage != null) {
                IconButton(
                    onClick = {
                        val pid = activePage.id
                        CockpitSoundEngine.playDustWhoosh()
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        pageDissolve.trigger {
                            OsBlueprintStore.removePage(pid)
                            selectedPageIdx = (safePageIdx - 1).coerceAtLeast(0)
                        }
                    },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete Screen", tint = Color(0xFFFF453A), modifier = Modifier.size(16.dp))
                }
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = Color(0xFF232329))

        // 4. Live Preview Canvas (weight 1f)
        ParticleDissolveBox(
            dissolving = pageDissolve.isDissolving,
            onFinished = { pageDissolve.complete() },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .aspectRatio(9f / 16f, matchHeightConstraintsFirst = true)
                    .onGloballyPositioned { previewBoundsInRoot = it.boundsInRoot() }
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF08080A))
                    .border(
                        width = if (isOverDropZone) 1.6.dp else 0.8.dp,
                        color = if (isOverDropZone) Color(0xFF64D2FF) else Color(0xFF26262C),
                        shape = RoundedCornerShape(20.dp)
                    )
            ) {
                if (isOverDropZone) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                            .zIndex(90f)
                            .clip(CircleShape)
                            .background(Color(0xFF64D2FF))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("DROP TO APPLY", color = Color(0xFF050505), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
                val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
                val heightPx = with(LocalDensity.current) { maxHeight.toPx() }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = blueprint.gridSnapStep
                    if (step > 0f) {
                        var f = step
                        while (f < 1f) {
                            drawLine(Color(0xFF1A1A20), Offset(size.width * f, 0f), Offset(size.width * f, size.height), strokeWidth = 1f)
                            drawLine(Color(0xFF1A1A20), Offset(0f, size.height * f), Offset(size.width, size.height * f), strokeWidth = 1f)
                            f += step
                        }
                    }
                    if (selectedNode != null) {
                        if (abs(selectedNode.slotX - 0.5f) < 0.015f) {
                            drawLine(Color(0xFFF5F5F7).copy(alpha = 0.7f), Offset(size.width * 0.5f, 0f), Offset(size.width * 0.5f, size.height), strokeWidth = 1.5f)
                        }
                        if (abs(selectedNode.slotY - 0.5f) < 0.015f) {
                            drawLine(Color(0xFFF5F5F7).copy(alpha = 0.7f), Offset(0f, size.height * 0.5f), Offset(size.width, size.height * 0.5f), strokeWidth = 1.5f)
                        }
                    }
                }

                // Micro HUD Pill
                if (selectedNode != null) {
                    Text(
                        text = "X ${(selectedNode.slotX * 100).roundToInt()}%  Y ${(selectedNode.slotY * 100).roundToInt()}%  S ${String.format("%.2f", selectedNode.scale)}  Z ${selectedNode.zIndex}",
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        color = Color(0xFFF5F5F7),
                        fontSize = 10.sp,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF121215).copy(alpha = 0.9f))
                            .border(0.5.dp, Color(0xFF2C2C32), CircleShape)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                activePage?.modules?.filter { it.visible }?.sortedBy { it.zIndex }?.forEach { node ->
                    val isSelected = node.id == selectedNodeId
                    val posX = (node.slotX * widthPx).roundToInt()
                    val posY = (node.slotY * heightPx).roundToInt()

                    val modBox: @Composable () -> Unit = {
                        Box(
                            modifier = Modifier
                                .border(
                                    width = if (isSelected) 1.dp else 0.dp,
                                    color = if (isSelected) Color(0xFFF5F5F7) else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .pointerInput(node.id, node.locked, blueprint.gridSnapStep, mouseState.isMouseModeEnabled) {
                                    if (mouseState.isMouseModeEnabled) return@pointerInput
                                    detectDragGestures(
                                        onDragStart = { selectedNodeId = node.id },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            if (node.locked || widthPx <= 0f || heightPx <= 0f) return@detectDragGestures
                                            val rawX = (node.slotX + dragAmount.x / widthPx).coerceIn(0.08f, 0.92f)
                                            val rawY = (node.slotY + dragAmount.y / heightPx).coerceIn(0.05f, 0.95f)
                                            val sx = OsBlueprintStore.snap(rawX, blueprint.gridSnapStep)
                                            val sy = OsBlueprintStore.snap(rawY, blueprint.gridSnapStep)
                                            if (sx != node.slotX || sy != node.slotY) {
                                                val wasCX = abs(node.slotX - 0.5f) < 0.015f
                                                val wasCY = abs(node.slotY - 0.5f) < 0.015f
                                                val isCX = abs(sx - 0.5f) < 0.015f
                                                val isCY = abs(sy - 0.5f) < 0.015f
                                                if ((!wasCX && isCX) || (!wasCY && isCY)) {
                                                    CockpitSoundEngine.playCenterSnap()
                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                } else {
                                                    CockpitSoundEngine.playGridTick()
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                OsBlueprintStore.updateNode(activePage.id, node.copy(slotX = sx, slotY = sy))
                                            }
                                        }
                                    )
                                }
                                .clickable { selectedNodeId = node.id }
                        ) {
                            OsRealModuleRenderer(node = node, isBuilderPreview = true)
                            if (node.locked) {
                                Icon(
                                    Icons.Rounded.Lock,
                                    contentDescription = "Locked",
                                    tint = Color(0xFFF5F5F7),
                                    modifier = Modifier.align(Alignment.TopEnd).size(12.dp)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .zIndex(node.zIndex.toFloat())
                            .offset { IntOffset((posX - 70).coerceAtLeast(0), (posY - 24).coerceAtLeast(0)) }
                    ) {
                        if (isSelected) {
                            ParticleDissolveBox(
                                dissolving = nodeDissolve.isDissolving,
                                onFinished = { nodeDissolve.complete() }
                            ) { modBox() }
                        } else {
                            modBox()
                        }
                    }
                }

                // Vector Crosshair Cursor Overlay (Mouse Mode)
                if (mouseState.isMouseModeEnabled) {
                    val cx = mouseState.cursorX * widthPx
                    val cy = mouseState.cursorY * heightPx
                    Canvas(modifier = Modifier.fillMaxSize().zIndex(99f)) {
                        val arm = 7.dp.toPx()
                        drawLine(Color.Black, Offset(cx - arm, cy), Offset(cx + arm, cy), 3.dp.toPx())
                        drawLine(Color.Black, Offset(cx, cy - arm), Offset(cx, cy + arm), 3.dp.toPx())
                        drawLine(Color.White, Offset(cx - arm, cy), Offset(cx + arm, cy), 1.2.dp.toPx())
                        drawLine(Color.White, Offset(cx, cy - arm), Offset(cx, cy + arm), 1.2.dp.toPx())
                        val dotColor = when {
                            mouseState.grabbedNodeId != null -> Color(0xFF64D2FF)
                            mouseState.hoveredNodeId != null -> Color(0xFFF5F5F7)
                            else -> Color.White
                        }
                        drawCircle(dotColor, radius = 3.dp.toPx(), center = Offset(cx, cy))
                    }
                }
            }
        }

        // 5. Collapsible Bottom Precision Console (232.dp)
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(vertical = 4.dp)
                .clip(CircleShape)
                .background(Color(0xFF1A1A20))
                .border(0.6.dp, Color(0xFF3A3A44), CircleShape)
                .clickable { trayExpanded = !trayExpanded }
                .padding(horizontal = 16.dp, vertical = 5.dp)
        ) {
            Text(
                text = if (trayExpanded) "Hide Tools • 9:16 Preview" else "Show Tools",
                color = Color(0xFFF5F5F7),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
        AnimatedVisibility(visible = trayExpanded) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(232.dp)
                .background(Color(0xFF0B0B0E))
                .border(0.5.dp, Color(0xFF26262C))
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().height(34.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                listOf("TEMPLATES", "MODULES", "LEVERS", "MOUSE", "MY OS").forEachIndexed { idx, label ->
                    val sel = controlTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (sel) Color(0xFFF5F5F7) else Color(0xFF18181D))
                            .clickable { controlTab = idx }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (sel) Color(0xFF050505) else Color(0xFFAEAEB2),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            when (controlTab) {
                0 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OsTemplateCatalog.TEMPLATES.filter { it.surface == activeSurface }.forEach { tpl ->
                                var cardOrigin by remember { mutableStateOf(Offset.Zero) }
                                Column(
                                    modifier = Modifier
                                        .onGloballyPositioned { cardOrigin = it.boundsInRoot().topLeft }
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF141418))
                                        .border(0.6.dp, Color(0xFF2C2C32), RoundedCornerShape(12.dp))
                                        .pointerInput(tpl.id) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = { localOffset ->
                                                    draggedTemplate = tpl
                                                    dragPointerInRoot = cardOrigin + localOffset
                                                    val inside = previewBoundsInRoot.contains(dragPointerInRoot)
                                                    isOverDropZone = inside
                                                    wasOverDropZone = inside
                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    CockpitSoundEngine.playLeverToggle(true)
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragPointerInRoot += dragAmount
                                                    val inside = previewBoundsInRoot.contains(dragPointerInRoot)
                                                    isOverDropZone = inside
                                                    if (inside && !wasOverDropZone) {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        CockpitSoundEngine.playGridTick()
                                                    }
                                                    wasOverDropZone = inside
                                                },
                                                onDragEnd = {
                                                    val dropped = draggedTemplate
                                                    if (dropped != null && isOverDropZone) {
                                                        activePage?.let {
                                                            CockpitSoundEngine.playApplyChime()
                                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            OsBlueprintStore.applyTemplateToPage(it.id, dropped.modules)
                                                            Toast.makeText(context, "Template Applied: ${dropped.name}", Toast.LENGTH_SHORT).show()
                                                        }
                                                    }
                                                    draggedTemplate = null
                                                    isOverDropZone = false
                                                    wasOverDropZone = false
                                                },
                                                onDragCancel = {
                                                    draggedTemplate = null
                                                    isOverDropZone = false
                                                    wasOverDropZone = false
                                                }
                                            )
                                        }
                                        .clickable {
                                            activePage?.let {
                                                CockpitSoundEngine.playApplyChime()
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                OsBlueprintStore.applyTemplateToPage(it.id, tpl.modules)
                                                Toast.makeText(context, "Template Applied: ${tpl.name}", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(tpl.name, color = Color(0xFFF5F5F7), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    Text("${tpl.mood} • ${tpl.modules.size} widgets", color = Color(0xFF8E8E93), fontSize = 10.sp)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OsTemplateCatalog.COMBO_BLOCKS.forEach { combo ->
                                Text(
                                    text = "+ ${combo.name}",
                                    color = Color(0xFF64D2FF),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color(0xFF141418))
                                        .border(0.5.dp, Color(0xFF2C2C32), CircleShape)
                                        .clickable {
                                            activePage?.let {
                                                CockpitSoundEngine.playGearShift()
                                                OsBlueprintStore.addComboToPage(it.id, combo.modules)
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
                1 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OsModuleType.entries.chunked(4).forEach { rowItems ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                rowItems.forEach { type ->
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF18181D))
                                            .border(0.5.dp, Color(0xFF2C2C32), RoundedCornerShape(10.dp))
                                            .clickable {
                                                activePage?.let { OsBlueprintStore.addModule(it.id, type) }
                                            }
                                            .padding(horizontal = 6.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Text(type.label, color = Color(0xFFF5F5F7), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    if (selectedNode == null || activePage == null) {
                        Text("Tap any module on the canvas to use X/Y Levers, Scale Throttle & Joystick.", color = Color(0xFF8E8E93), fontSize = 12.sp)
                    } else {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                HorizontalAxisLever(
                                    label = "X-AXIS",
                                    value = selectedNode.slotX,
                                    readout = "${(selectedNode.slotX * 100).roundToInt()}%",
                                    enabled = !selectedNode.locked,
                                    onValueChange = { nx ->
                                        val sx = OsBlueprintStore.snap(nx, blueprint.gridSnapStep)
                                        if (sx != selectedNode.slotX) {
                                            CockpitSoundEngine.playGridTick()
                                            OsBlueprintStore.updateNode(activePage.id, selectedNode.copy(slotX = sx))
                                        }
                                    }
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = if (selectedNode.locked) "Unlock" else "Lock",
                                        color = Color(0xFFF5F5F7),
                                        fontSize = 10.sp,
                                        modifier = Modifier.clip(CircleShape).background(Color(0xFF1E1E24)).clickable {
                                            CockpitSoundEngine.playLeverToggle(!selectedNode.locked)
                                            OsBlueprintStore.toggleLock(activePage.id, selectedNode.id)
                                        }.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                    Text(
                                        text = "Delete",
                                        color = Color(0xFFFF453A),
                                        fontSize = 10.sp,
                                        modifier = Modifier.clip(CircleShape).background(Color(0xFF1E1E24)).clickable {
                                            val nid = selectedNode.id
                                            CockpitSoundEngine.playDustWhoosh()
                                            nodeDissolve.trigger {
                                                OsBlueprintStore.removeModule(activePage.id, nid)
                                                selectedNodeId = null
                                            }
                                        }.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            VerticalAxisLever(
                                label = "Y",
                                value = selectedNode.slotY,
                                valueRange = 0.07f..0.93f,
                                readout = "${(selectedNode.slotY * 100).roundToInt()}%",
                                enabled = !selectedNode.locked,
                                onValueChange = { ny ->
                                    val sy = OsBlueprintStore.snap(ny, blueprint.gridSnapStep)
                                    if (sy != selectedNode.slotY) {
                                        CockpitSoundEngine.playGridTick()
                                        OsBlueprintStore.updateNode(activePage.id, selectedNode.copy(slotY = sy))
                                    }
                                }
                            )
                            VerticalAxisLever(
                                label = "SCALE",
                                value = selectedNode.scale,
                                valueRange = 0.70f..1.35f,
                                readout = "${String.format("%.2f", selectedNode.scale)}x",
                                enabled = !selectedNode.locked,
                                onValueChange = { ns ->
                                    OsBlueprintStore.updateNode(activePage.id, selectedNode.copy(scale = ns.coerceIn(0.70f, 1.35f)))
                                }
                            )
                            CockpitJoystick(
                                enabled = !selectedNode.locked,
                                onStep = { dx, dy ->
                                    OsBlueprintStore.updateNode(
                                        activePage.id,
                                        selectedNode.copy(
                                            slotX = (selectedNode.slotX + dx).coerceIn(0.08f, 0.92f),
                                            slotY = (selectedNode.slotY + dy).coerceIn(0.05f, 0.95f)
                                        )
                                    )
                                }
                            )
                        }
                    }
                }
                3 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth().height(34.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(if (mouseState.grabbedNodeId != null) Color(0xFF64D2FF) else Color(0xFF18181D))
                                    .clickable {
                                        val grabbed = mouseState.toggleGrab(activePage?.modules ?: emptyList())
                                        CockpitSoundEngine.playLeverToggle(grabbed)
                                        if (grabbed) selectedNodeId = mouseState.grabbedNodeId
                                    }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (mouseState.grabbedNodeId != null) "DROP" else "GRAB",
                                    color = if (mouseState.grabbedNodeId != null) Color(0xFF050505) else Color(0xFFF5F5F7),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(Color(0xFF18181D))
                                    .clickable {
                                        val next = when (mouseState.sensitivity) {
                                            0.8f -> 1.35f
                                            1.35f -> 2.0f
                                            else -> 0.8f
                                        }
                                        mouseState.sensitivity = next
                                    }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("${mouseState.sensitivity}x SPD", color = Color(0xFFF5F5F7), fontSize = 11.sp)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF121216))
                                .border(0.8.dp, Color(0xFF2C2C34), RoundedCornerShape(14.dp))
                                .pointerInput(activePage?.id, blueprint.gridSnapStep) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        val nodes = activePage?.modules ?: emptyList()
                                        mouseState.moveByDelta(
                                            dxNorm = dragAmount.x / size.width.toFloat().coerceAtLeast(1f),
                                            dyNorm = dragAmount.y / size.height.toFloat().coerceAtLeast(1f),
                                            nodes = nodes,
                                            gridSnapStep = blueprint.gridSnapStep
                                        ) { nodeId, nx, ny, detent, centered ->
                                            if (centered) CockpitSoundEngine.playCenterSnap()
                                            else if (detent) CockpitSoundEngine.playGridTick()
                                            activePage?.let { pg ->
                                                pg.modules.firstOrNull { it.id == nodeId }?.let { n ->
                                                    OsBlueprintStore.updateNode(pg.id, n.copy(slotX = nx, slotY = ny))
                                                }
                                            }
                                        }
                                    }
                                }
                                .clickable {
                                    val grabbed = mouseState.toggleGrab(activePage?.modules ?: emptyList())
                                    CockpitSoundEngine.playLeverToggle(grabbed)
                                    if (grabbed) selectedNodeId = mouseState.grabbedNodeId
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "OLED PRECISION TRACKPAD\nSlide to move cursor • Tap to Grab/Drop",
                                color = Color(0xFF6E6E73),
                                fontSize = 11.sp
                            )
                        }
                    }
                }
                else -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Reset Default",
                            color = Color(0xFFFF453A),
                            fontSize = 11.sp,
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFF18181D)).clickable { OsBlueprintStore.resetToFactoryDefault() }.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                        savedBlueprints.forEach { bp ->
                            Text(
                                bp.name,
                                color = Color(0xFFF5F5F7),
                                fontSize = 11.sp,
                                modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFF18181D)).clickable { OsBlueprintStore.loadBlueprint(bp.id) }.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save OS Blueprint") },
            text = {
                OutlinedTextField(
                    value = saveName,
                    onValueChange = { saveName = it },
                    label = { Text("OS Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    OsBlueprintStore.renameBlueprint(saveName)
                    OsBlueprintStore.saveBlueprint(saveName)
                    showSaveDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") }
            }
        )
    }
    val activeGhost = draggedTemplate
    if (activeGhost != null) {
        OsTemplateDragGhost(
            title = activeGhost.name,
            subtitle = "${activeGhost.modules.size} modules",
            pointerPos = dragPointerInRoot,
            isOverDropZone = isOverDropZone
        )
    }
    }
}
