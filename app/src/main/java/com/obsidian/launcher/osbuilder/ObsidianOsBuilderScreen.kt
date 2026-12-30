package com.obsidian.launcher.osbuilder

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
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
    val blueprint by OsBlueprintStore.activeBlueprint.collectAsState()
    val savedBlueprints by OsBlueprintStore.savedBlueprints.collectAsState()

    var selectedPageIdx by remember { mutableIntStateOf(0) }
    val safePageIdx = selectedPageIdx.coerceIn(0, (blueprint.pages.size - 1).coerceAtLeast(0))
    val activePage = blueprint.pages.getOrNull(safePageIdx)

    var selectedNodeId by remember { mutableStateOf<String?>(null) }
    val selectedNode = activePage?.modules?.firstOrNull { it.id == selectedNodeId }

    var controlTab by remember { mutableIntStateOf(0) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var saveName by remember(blueprint.name) { mutableStateOf(blueprint.name) }

    val pageDissolve = rememberDissolveController()
    val nodeDissolve = rememberDissolveController()

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF050505))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // A. Top Cockpit Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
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
                IconButton(onClick = { OsBlueprintStore.undo() }, enabled = OsBlueprintStore.canUndo(), modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Undo, contentDescription = "Undo", tint = if (OsBlueprintStore.canUndo()) Color(0xFFF5F5F7) else Color(0xFF48484E), modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { OsBlueprintStore.redo() }, enabled = OsBlueprintStore.canRedo(), modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Redo, contentDescription = "Redo", tint = if (OsBlueprintStore.canRedo()) Color(0xFFF5F5F7) else Color(0xFF48484E), modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { showSaveDialog = true }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Save, contentDescription = "Save As", tint = Color(0xFFF5F5F7), modifier = Modifier.size(18.dp))
                }
                Text(
                    text = "APPLY OS",
                    color = Color(0xFF050505),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFFF5F5F7))
                        .clickable {
                            OsBlueprintStore.applyToHome(context)
                            Toast.makeText(context, "OS Applied to Home", Toast.LENGTH_SHORT).show()
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // B. Multi-Screen Deck Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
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
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isSel && idx > 0) {
                        Icon(
                            Icons.Rounded.ChevronLeft,
                            contentDescription = "Move Left",
                            tint = Color(0xFF050505),
                            modifier = Modifier.size(15.dp).clickable {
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
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
            if (blueprint.pages.size > 1 && activePage != null) {
                IconButton(
                    onClick = {
                        val pid = activePage.id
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

        // C. Center Live Engineering Canvas
        ParticleDissolveBox(
            dissolving = pageDissolve.isDissolving,
            onFinished = { pageDissolve.complete() },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF08080A))
                    .border(0.8.dp, Color(0xFF26262C), RoundedCornerShape(20.dp))
            ) {
                val widthPx = with(LocalDensity.current) { maxWidth.toPx() }
                val heightPx = with(LocalDensity.current) { maxHeight.toPx() }

                // Precision Grid + Center Crosshair Guides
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
                            drawLine(Color(0xFFF5F5F7).copy(alpha = 0.5f), Offset(size.width * 0.5f, 0f), Offset(size.width * 0.5f, size.height), strokeWidth = 1.5f)
                        }
                        if (abs(selectedNode.slotY - 0.5f) < 0.015f) {
                            drawLine(Color(0xFFF5F5F7).copy(alpha = 0.5f), Offset(0f, size.height * 0.5f), Offset(size.width, size.height * 0.5f), strokeWidth = 1.5f)
                        }
                    }
                }

                // Real Live Modules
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
                                .pointerInput(node.id, node.locked, blueprint.gridSnapStep) {
                                    detectDragGestures(
                                        onDragStart = { selectedNodeId = node.id },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            if (node.locked || widthPx <= 0f || heightPx <= 0f) return@detectDragGestures
                                            val rawX = (node.slotX + dragAmount.x / widthPx).coerceIn(0.05f, 0.95f)
                                            val rawY = (node.slotY + dragAmount.y / heightPx).coerceIn(0.05f, 0.95f)
                                            val sx = OsBlueprintStore.snap(rawX, blueprint.gridSnapStep)
                                            val sy = OsBlueprintStore.snap(rawY, blueprint.gridSnapStep)
                                            if (sx != node.slotX || sy != node.slotY) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
                            ) {
                                modBox()
                            }
                        } else {
                            modBox()
                        }
                    }
                }
            }
        }

        // D. Bottom Precision Control Panel
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0C0C0F))
                .border(0.5.dp, Color(0xFF26262C), RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("MODULES", "GEAR / ALIGN", "MY OS").forEachIndexed { idx, label ->
                    val sel = controlTab == idx
                    Text(
                        text = label,
                        color = if (sel) Color(0xFF050505) else Color(0xFFAEAEB2),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (sel) Color(0xFFF5F5F7) else Color(0xFF18181D))
                            .clickable { controlTab = idx }
                            .padding(vertical = 7.dp)
                            .wrapContentWidthCenter()
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            when (controlTab) {
                0 -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OsModuleType.entries.forEach { type ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF18181D))
                                    .border(0.5.dp, Color(0xFF2C2C32), RoundedCornerShape(10.dp))
                                    .clickable {
                                        activePage?.let { OsBlueprintStore.addModule(it.id, type) }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = Color(0xFFF5F5F7), modifier = Modifier.size(14.dp))
                                Text(type.label, color = Color(0xFFF5F5F7), fontSize = 11.sp)
                            }
                        }
                    }
                }
                1 -> {
                    if (selectedNode == null || activePage == null) {
                        Text("Tap any module on the canvas to adjust X/Y, scale, layer, or lock.", color = Color(0xFF8E8E93), fontSize = 12.sp)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text("${selectedNode.type.label} (${(selectedNode.slotX * 100).roundToInt()}%, ${(selectedNode.slotY * 100).roundToInt()}%)", color = Color(0xFFF5F5F7), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = if (selectedNode.locked) "Unlock" else "Lock",
                                        color = Color(0xFFF5F5F7),
                                        fontSize = 11.sp,
                                        modifier = Modifier.clip(CircleShape).background(Color(0xFF1E1E24)).clickable { OsBlueprintStore.toggleLock(activePage.id, selectedNode.id) }.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                    Text(
                                        text = "Delete",
                                        color = Color(0xFFFF453A),
                                        fontSize = 11.sp,
                                        modifier = Modifier.clip(CircleShape).background(Color(0xFF1E1E24)).clickable {
                                            val nid = selectedNode.id
                                            nodeDissolve.trigger {
                                                OsBlueprintStore.removeModule(activePage.id, nid)
                                                selectedNodeId = null
                                            }
                                        }.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("-5% X" to (-0.05f to 0f), "+5% X" to (0.05f to 0f), "-5% Y" to (0f to -0.05f), "+5% Y" to (0f to 0.05f)).forEach { (lbl, delta) ->
                                    Text(
                                        lbl,
                                        color = Color(0xFFF5F5F7),
                                        fontSize = 11.sp,
                                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(Color(0xFF18181D)).clickable {
                                            OsBlueprintStore.updateNode(
                                                activePage.id,
                                                selectedNode.copy(
                                                    slotX = (selectedNode.slotX + delta.first).coerceIn(0.05f, 0.95f),
                                                    slotY = (selectedNode.slotY + delta.second).coerceIn(0.05f, 0.95f)
                                                )
                                            )
                                        }.padding(vertical = 6.dp).wrapContentWidthCenter()
                                    )
                                }
                            }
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
}

private fun Modifier.wrapContentWidthCenter(): Modifier = this
