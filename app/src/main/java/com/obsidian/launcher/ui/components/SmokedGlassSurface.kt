package com.obsidian.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.obsidian.launcher.ui.theme.ObsidianColors
import com.obsidian.launcher.ui.theme.obsidianPressScale

@Composable
fun SmokedGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    alpha: Float = 0.78f,
    borderWidth: Dp = 0.8.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val topLitBorder = remember(borderWidth) {
        BorderStroke(
            width = borderWidth,
            brush = Brush.verticalGradient(
                colors = listOf(
                    ObsidianColors.HairlineSilver.copy(alpha = 0.55f),
                    ObsidianColors.HairlineSilver.copy(alpha = 0.14f)
                )
            )
        )
    }

    val clickableModifier = if (onClick != null) {
        Modifier
            .obsidianPressScale(true)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    } else {
        Modifier
    }

    Surface(
        modifier = modifier.then(clickableModifier),
        shape = shape,
        color = ObsidianColors.SmokedGlass.copy(alpha = alpha),
        contentColor = ObsidianColors.LuminousWhite,
        border = topLitBorder,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(content = content)
    }
}
