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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.obsidian.launcher.colors.ColorSettingsStore
import com.obsidian.launcher.ui.theme.ObsidianColors
import com.obsidian.launcher.ui.theme.obsidianPressScale

@Composable
fun SmokedGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    alpha: Float = 0.78f,
    borderWidth: Dp = 0.8.dp,
    borderColorOverride: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colorSettings by ColorSettingsStore.settings.collectAsState()
    val borderBase = remember(colorSettings.glassBorderHex) {
        ColorSettingsStore.parseColor(colorSettings.glassBorderHex, ObsidianColors.HairlineSilver)
    }
    val surfaceBase = remember(colorSettings.surfaceCardHex) {
        ColorSettingsStore.parseColor(colorSettings.surfaceCardHex, ObsidianColors.SmokedGlass)
    }
    val effectiveBorder = borderColorOverride ?: borderBase
    val topLitBorder = remember(borderWidth, effectiveBorder) {
        BorderStroke(
            width = borderWidth,
            brush = Brush.verticalGradient(
                colors = listOf(
                    effectiveBorder.copy(alpha = 0.55f),
                    effectiveBorder.copy(alpha = 0.14f)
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
        color = surfaceBase.copy(alpha = alpha),
        contentColor = ObsidianColors.LuminousWhite,
        border = topLitBorder,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(content = content)
    }
}
