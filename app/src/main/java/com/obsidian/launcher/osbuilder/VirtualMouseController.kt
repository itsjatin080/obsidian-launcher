package com.obsidian.launcher.osbuilder

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import kotlin.math.abs
import kotlin.math.roundToInt

class VirtualMouseState {
    var isMouseModeEnabled by mutableStateOf(false)
    var cursorX by mutableFloatStateOf(0.50f)
    var cursorY by mutableFloatStateOf(0.50f)
    var sensitivity by mutableFloatStateOf(1.35f)

    var hoveredNodeId by mutableStateOf<String?>(null)
    var grabbedNodeId by mutableStateOf<String?>(null)
    var showContextMenu by mutableStateOf(false)

    var lastSnappedX by mutableFloatStateOf(-1f)
    var lastSnappedY by mutableFloatStateOf(-1f)
    var wasCenteredX by mutableStateOf(false)
    var wasCenteredY by mutableStateOf(false)

    val nodeBounds = mutableStateMapOf<String, Rect>()

    fun resetCursor() {
        cursorX = 0.50f
        cursorY = 0.50f
        grabbedNodeId = null
        showContextMenu = false
        updateHover(emptyList())
    }

    fun moveByDelta(
        dxNorm: Float,
        dyNorm: Float,
        nodes: List<OsModuleNode>,
        gridSnapStep: Float,
        onGrabbedMove: (nodeId: String, newX: Float, newY: Float, detentChanged: Boolean, enteredCenter: Boolean) -> Unit
    ) {
        cursorX = (cursorX + dxNorm * sensitivity).coerceIn(0.04f, 0.96f)
        cursorY = (cursorY + dyNorm * sensitivity).coerceIn(0.04f, 0.96f)

        val heldId = grabbedNodeId
        if (heldId != null) {
            val targetNode = nodes.firstOrNull { it.id == heldId }
            if (targetNode != null && !targetNode.locked) {
                val snappedX = snapToGrid(cursorX.coerceIn(0.10f, 0.90f), gridSnapStep)
                val snappedY = snapToGrid(cursorY.coerceIn(0.07f, 0.93f), gridSnapStep)

                val detentChanged = (snappedX != lastSnappedX || snappedY != lastSnappedY)
                val isCenteredX = abs(snappedX - 0.50f) < 0.015f
                val isCenteredY = abs(snappedY - 0.50f) < 0.015f
                val enteredCenter = (isCenteredX && !wasCenteredX) || (isCenteredY && !wasCenteredY)

                lastSnappedX = snappedX
                lastSnappedY = snappedY
                wasCenteredX = isCenteredX
                wasCenteredY = isCenteredY

                onGrabbedMove(heldId, snappedX, snappedY, detentChanged, enteredCenter)
            }
        } else {
            updateHover(nodes)
        }
    }

    fun toggleGrab(nodes: List<OsModuleNode>): Boolean {
        return if (grabbedNodeId != null) {
            grabbedNodeId = null
            lastSnappedX = -1f
            lastSnappedY = -1f
            updateHover(nodes)
            false
        } else {
            val candidate = hoveredNodeId ?: return false
            val node = nodes.firstOrNull { it.id == candidate } ?: return false
            if (node.locked) return false
            grabbedNodeId = candidate
            cursorX = node.slotX
            cursorY = node.slotY
            lastSnappedX = node.slotX
            lastSnappedY = node.slotY
            true
        }
    }

    fun updateHover(nodes: List<OsModuleNode>) {
        val visibleByTopZ = nodes
            .filter { it.visible }
            .sortedByDescending { it.zIndex }
        hoveredNodeId = visibleByTopZ.firstOrNull { node ->
            val r = nodeBounds[node.id]
            if (r != null) {
                cursorX in r.left..r.right && cursorY in r.top..r.bottom
            } else {
                abs(cursorX - node.slotX) < 0.12f && abs(cursorY - node.slotY) < 0.07f
            }
        }?.id
    }

    private fun snapToGrid(value: Float, step: Float): Float {
        if (step <= 0.001f) return value
        val snapped = (value / step).roundToInt() * step
        return if (abs(snapped - 0.50f) < 0.015f) 0.50f else snapped
    }
}
