package com.obsidian.launcher.motion

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import com.obsidian.launcher.apps.MotionMode
import kotlin.math.roundToInt

object ObsidianMotionEngine {
    val CineticCut = CubicBezierEasing(0.19f, 1.0f, 0.22f, 1.0f)
    val MercuryWeighted = CubicBezierEasing(0.65f, 0.0f, 0.35f, 1.0f)
    val CyberSnap = CubicBezierEasing(0.05f, 0.9f, 0.1f, 1.0f)
    val GravityFloat = CubicBezierEasing(0.25f, 0.8f, 0.25f, 1.0f)

    fun <T> dynamicSpring(
        dampingRatio: Float = 0.72f,
        stiffness: Float = 520f
    ): SpringSpec<T> = spring(
        dampingRatio = dampingRatio.coerceIn(0.45f, 1.0f),
        stiffness = stiffness.coerceIn(180f, 900f)
    )

    fun scaledDuration(baseMs: Int, speedMultiplier: Float, isInstant: Boolean): Int {
        if (isInstant) return 0
        return (baseMs / speedMultiplier.coerceIn(0.5f, 2.0f)).roundToInt().coerceAtLeast(16)
    }

    fun overlayTransition(settings: MotionSettings, effectiveMode: MotionMode): ContentTransform {
        if (effectiveMode == MotionMode.OFF_INSTANT || settings.activePack == MotionPack.OBSIDIAN_ZERO) {
            return EnterTransition.None togetherWith ExitTransition.None
        }
        if (effectiveMode == MotionMode.REDUCED) {
            return fadeIn(tween(100)) togetherWith fadeOut(tween(100))
        }
        val spd = settings.speedMultiplier
        return when (settings.activePack) {
            MotionPack.OBSIDIAN_ZERO -> EnterTransition.None togetherWith ExitTransition.None
            MotionPack.CINETIC_CUT -> fadeIn(tween(scaledDuration(160, spd, false), easing = CineticCut)) togetherWith
                fadeOut(tween(scaledDuration(140, spd, false), easing = CineticCut))
            MotionPack.LIQUID_MERCURY -> (scaleIn(initialScale = 0.95f, animationSpec = tween(scaledDuration(280, spd, false), easing = MercuryWeighted)) +
                fadeIn(tween(scaledDuration(260, spd, false)))) togetherWith fadeOut(tween(scaledDuration(200, spd, false)))
            MotionPack.CYBER_SNAP -> (slideInVertically(tween(scaledDuration(120, spd, false), easing = CyberSnap)) { it / 10 } +
                fadeIn(tween(scaledDuration(120, spd, false)))) togetherWith fadeOut(tween(scaledDuration(100, spd, false)))
            MotionPack.GRAVITY_FLOAT -> (slideInVertically(tween(scaledDuration(340, spd, false), easing = GravityFloat)) { it / 6 } +
                fadeIn(tween(scaledDuration(320, spd, false)))) togetherWith fadeOut(tween(scaledDuration(240, spd, false)))
            MotionPack.HYPER_120HZ -> (scaleIn(initialScale = 0.92f, animationSpec = spring(dampingRatio = 0.68f, stiffness = 560f)) +
                fadeIn(spring(dampingRatio = 0.72f, stiffness = 520f))) togetherWith fadeOut(tween(scaledDuration(160, spd, false)))
        }
    }
}
