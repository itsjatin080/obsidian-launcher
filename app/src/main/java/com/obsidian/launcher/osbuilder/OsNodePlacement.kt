package com.obsidian.launcher.osbuilder

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import kotlin.math.roundToInt

fun Modifier.osNodePlacement(node: OsModuleNode): Modifier = this.layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    val w = constraints.maxWidth
    val h = constraints.maxHeight
    layout(w, h) {
        val x = (node.slotX * w - placeable.width / 2f).roundToInt()
            .coerceIn(0, (w - placeable.width).coerceAtLeast(0))
        val y = (node.slotY * h - placeable.height / 2f).roundToInt()
            .coerceIn(0, (h - placeable.height).coerceAtLeast(0))
        placeable.placeRelative(x, y, zIndex = node.zIndex.toFloat())
    }
}
