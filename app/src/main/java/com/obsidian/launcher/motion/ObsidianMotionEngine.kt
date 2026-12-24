package com.obsidian.launcher.motion

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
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
}
