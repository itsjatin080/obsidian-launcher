package com.obsidian.launcher.studio

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.obsidian.launcher.apps.AppNavSettingsStore
import com.obsidian.launcher.apps.MotionMode
import com.obsidian.launcher.layout.GlassStyle
import com.obsidian.launcher.motion.MotionPresetStore
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlinx.coroutines.launch

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    isSelected: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val gs by GlassSettingsStore.settings.collectAsState()
    val cardShape = shape ?: RoundedCornerShape(gs.cornerRadiusDp.dp)

    val bgColor = when (gs.glassStyle) {
        GlassStyle.CRYSTAL_CLEAR -> Color.White.copy(alpha = gs.surfaceAlpha)
        GlassStyle.SMOKED_GLASS -> ObsidianColors.SmokedGlass.copy(alpha = 0.62f)
        GlassStyle.OLED_FLAT -> Color(0xFF0E0E10)
    }

    val borderStroke = when {
        isSelected -> BorderStroke(1.2.dp, ObsidianColors.LuminousWhite)
        gs.glassStyle == GlassStyle.CRYSTAL_CLEAR -> BorderStroke(
            0.8.dp,
            Brush.verticalGradient(
                listOf(
                    ObsidianColors.LuminousWhite.copy(alpha = gs.borderAlpha),
                    ObsidianColors.HairlineSilver.copy(alpha = 0.18f),
                    Color.White.copy(alpha = 0.12f)
                )
            )
        )
        gs.glassStyle == GlassStyle.SMOKED_GLASS -> BorderStroke(0.8.dp, ObsidianColors.HairlineSilver.copy(alpha = 0.45f))
        else -> BorderStroke(0.5.dp, ObsidianColors.HairlineSilver.copy(alpha = 0.2f))
    }

    val clickMod = if (onClick != null) {
        Modifier
            .liquidGlassTap(gs.shimmerEnabled, gs.hapticsEnabled)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    } else {
        Modifier
    }

    Surface(
        modifier = modifier.then(clickMod),
        shape = cardShape,
        color = bgColor,
        contentColor = ObsidianColors.LuminousWhite,
        border = borderStroke,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(content = content)
    }
}

fun Modifier.liquidGlassTap(
    shimmerEnabled: Boolean = true,
    hapticsEnabled: Boolean = true
): Modifier = composed {
    val context = LocalContext.current
    val navSettings by AppNavSettingsStore.settings.collectAsState()
    val motionSettings by MotionPresetStore.settings.collectAsState()
    val motionMode = if (motionSettings.masterMode == MotionMode.OFF_INSTANT) {
        MotionMode.OFF_INSTANT
    } else {
        navSettings.effectiveMotionMode(context)
    }
    val isInstant = motionMode == MotionMode.OFF_INSTANT
    val allowShimmer = shimmerEnabled && motionMode == MotionMode.FULL_120HZ

    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var pressed by remember { mutableStateOf(false) }
    var tapOffset by remember { mutableStateOf(Offset.Zero) }
    val shimmerAnim = remember { Animatable(0f) }

    val scale by animateFloatAsState(
        targetValue = if (pressed && !isInstant) 0.96f else 1.0f,
        animationSpec = if (isInstant) tween(0) else spring(dampingRatio = motionSettings.springDamping, stiffness = motionSettings.springStiffness),
        label = "liquidScale"
    )

    this
        .graphicsLayer {
            if (!isInstant) {
                scaleX = scale
                scaleY = scale
            }
        }
        .drawWithContent {
            drawContent()
            if (allowShimmer && shimmerAnim.value > 0f && shimmerAnim.value < 1f) {
                val r = size.maxDimension * shimmerAnim.value * 1.1f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.22f * (1f - shimmerAnim.value)), Color.Transparent),
                        center = tapOffset,
                        radius = r.coerceAtLeast(1f)
                    ),
                    radius = r,
                    center = tapOffset
                )
            }
        }
        .pointerInput(allowShimmer, hapticsEnabled, isInstant) {
            detectTapGestures(
                onPress = { offset ->
                    pressed = true
                    tapOffset = offset
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (allowShimmer) {
                        scope.launch {
                            shimmerAnim.snapTo(0.01f)
                            shimmerAnim.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
                            shimmerAnim.snapTo(0f)
                        }
                    }
                    tryAwaitRelease()
                    pressed = false
                }
            )
        }
}
