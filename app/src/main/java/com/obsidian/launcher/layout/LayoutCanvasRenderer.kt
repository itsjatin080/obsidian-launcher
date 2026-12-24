package com.obsidian.launcher.layout

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.ui.components.SmokedGlassSurface
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlin.math.abs

@Composable
fun LayoutCanvasRenderer(
    spec: LayoutSpec,
    editMode: Boolean,
    selectedBlock: BlockType? = null,
    onSelectBlock: (BlockType) -> Unit = {},
    onMoveBlock: (BlockType, Float, Float) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val hPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        if (editMode) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawLine(
                    color = ObsidianColors.HairlineSilver.copy(alpha = 0.25f),
                    start = Offset(size.width / 2f, 0f),
                    end = Offset(size.width / 2f, size.height),
                    strokeWidth = 0.8.dp.toPx()
                )
                drawLine(
                    color = ObsidianColors.HairlineSilver.copy(alpha = 0.25f),
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 0.8.dp.toPx()
                )
            }
        }

        spec.blocks.filter { it.visible }.forEach { block ->
            val isSelected = editMode && selectedBlock == block.type
            val dragMod = if (editMode && !block.locked) {
                Modifier
                    .pointerInput(block.type) {
                        detectTapGestures { onSelectBlock(block.type) }
                    }
                    .pointerInput(block.type, wPx, hPx) {
                        var curX = block.xFrac
                        var curY = block.yFrac
                        detectDragGestures(
                            onDragStart = {
                                curX = block.xFrac
                                curY = block.yFrac
                                onSelectBlock(block.type)
                            }
                        ) { change, dragAmount ->
                            change.consume()
                            curX = (curX + dragAmount.x / wPx).coerceIn(0.08f, 0.92f)
                            curY = (curY + dragAmount.y / hPx).coerceIn(0.08f, 0.92f)
                            val snappedX = if (abs(curX - 0.5f) < 0.025f) 0.5f else curX
                            val snappedY = if (abs(curY - 0.5f) < 0.025f) 0.5f else curY
                            onMoveBlock(block.type, snappedX, snappedY)
                        }
                    }
            } else {
                Modifier
            }

            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = block.xFrac * wPx - size.width / 2f
                        translationY = block.yFrac * hPx - size.height / 2f
                        scaleX = block.scale
                        scaleY = block.scale
                    }
                    .then(
                        if (isSelected) Modifier.border(1.dp, ObsidianColors.LuminousWhite, RoundedCornerShape(14.dp))
                        else Modifier
                    )
                    .then(dragMod)
            ) {
                SmokedGlassSurface(shape = RoundedCornerShape(14.dp)) {
                    Text(
                        text = block.type.name.replace("_", " "),
                        color = ObsidianColors.LuminousWhite,
                        fontSize = 11.sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
