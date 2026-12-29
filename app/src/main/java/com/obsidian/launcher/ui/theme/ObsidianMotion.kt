package com.obsidian.launcher.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import com.obsidian.launcher.apps.MotionMode
import com.obsidian.launcher.motion.ButtonTapAnim
import com.obsidian.launcher.motion.MotionPresetStore
import com.obsidian.launcher.motion.ObsidianMotionEngine

object ObsidianMotion {
    val CrispSpring = spring<Float>(dampingRatio = 0.82f, stiffness = 420f)
    val SoftSpring = spring<Float>(dampingRatio = 0.88f, stiffness = 260f)
    val QuickTween = tween<Float>(durationMillis = 180, easing = FastOutSlowInEasing)
}

fun Modifier.obsidianPressScale(enabled: Boolean = true): Modifier = composed {
    if (!enabled) return@composed this
    val motion by MotionPresetStore.settings.collectAsState()
    val haptics = LocalHapticFeedback.current
    val isInstant = motion.masterMode == MotionMode.OFF_INSTANT ||
        motion.buttonTap == ButtonTapAnim.INSTANT_FLASH
    val targetPressedScale = when (motion.buttonTap) {
        ButtonTapAnim.MAGNETIC_PRESS -> 0.92f
        ButtonTapAnim.TILT_3D_SHEEN -> 0.94f
        ButtonTapAnim.INSTANT_FLASH -> 1.0f
        else -> 0.96f
    }
    var pressed by remember { mutableStateOf(false) }
    val animSpec = if (isInstant) {
        tween<Float>(durationMillis = 0)
    } else {
        ObsidianMotionEngine.dynamicSpring(
            dampingRatio = motion.springDamping,
            stiffness = motion.springStiffness
        )
    }
    val scale by animateFloatAsState(
        targetValue = if (pressed) targetPressedScale else 1f,
        animationSpec = animSpec,
        label = "pressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            if (motion.buttonTap == ButtonTapAnim.TILT_3D_SHEEN && pressed) {
                rotationX = 3f
            }
        }
        .pointerInput(motion.hapticsOnAnim) {
            detectTapGestures(
                onPress = {
                    pressed = true
                    if (motion.hapticsOnAnim) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    tryAwaitRelease()
                    pressed = false
                }
            )
        }
}
