package com.obsidian.launcher.osbuilder

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

@Composable
fun OsTemplateDragGhost(
    title: String,
    subtitle: String,
    pointerPos: Offset,
    isOverDropZone: Boolean
) {
    Box(
        modifier = Modifier
            .offset { IntOffset((pointerPos.x - 110f).roundToInt(), (pointerPos.y - 44f).roundToInt()) }
            .graphicsLayer {
                scaleX = 1.05f
                scaleY = 1.05f
                alpha = 0.92f
            }
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF141418))
            .border(
                width = 1.dp,
                color = if (isOverDropZone) Color(0xFF64D2FF) else Color(0xFFF5F5F7).copy(alpha = 0.5f),
                shape = RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Column {
            Text(title, color = Color(0xFFF5F5F7), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(
                text = if (isOverDropZone) "DROP TO APPLY" else subtitle,
                color = if (isOverDropZone) Color(0xFF64D2FF) else Color(0xFF8E8E93),
                fontSize = 10.sp
            )
        }
    }
}
