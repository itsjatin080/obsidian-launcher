package com.obsidian.launcher.motion

import android.content.Context
import android.provider.Settings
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
import androidx.compose.animation.slideInHorizontally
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

    fun isSystemReduceMotionEnabled(context: Context): Boolean {
        val scale = try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        } catch (_: Settings.SettingNotFoundException) {
            1f
        }
        return scale == 0f
    }

    fun effectiveMode(context: Context, settings: MotionSettings): MotionMode {
        if (settings.followAndroidReduceMotion && isSystemReduceMotionEnabled(context)) {
            return MotionMode.OFF_INSTANT
        }
        return settings.masterMode
    }

    fun overlayTransition(settings: MotionSettings, effectiveMode: MotionMode): ContentTransform {
        if (effectiveMode == MotionMode.OFF_INSTANT || settings.screenTrans == ScreenTransAnim.INSTANT_SNAP) {
            return EnterTransition.None togetherWith ExitTransition.None
        }
        if (effectiveMode == MotionMode.REDUCED) {
            return fadeIn(tween(100)) togetherWith fadeOut(tween(100))
        }
        val spd = settings.speedMultiplier
        val damp = settings.springDamping
        val stiff = settings.springStiffness
        return when (settings.screenTrans) {
            ScreenTransAnim.INSTANT_SNAP -> EnterTransition.None togetherWith ExitTransition.None
            ScreenTransAnim.CINETIC_DISSOLVE ->
                fadeIn(tween(scaledDuration(180, spd, false), easing = CineticCut)) togetherWith
                    fadeOut(tween(scaledDuration(140, spd, false), easing = CineticCut))
            ScreenTransAnim.SLIDE_PARALLAX ->
                (slideInHorizontally(dynamicSpring(damp, stiff)) { it / 5 } +
                    fadeIn(tween(scaledDuration(200, spd, false)))) togetherWith
                    fadeOut(tween(scaledDuration(160, spd, false)))
            ScreenTransAnim.DEPTH_ZOOM ->
                (scaleIn(initialScale = 0.90f, animationSpec = dynamicSpring(damp, stiff)) +
                    fadeIn(tween(scaledDuration(240, spd, false), easing = MercuryWeighted))) togetherWith
                    fadeOut(tween(scaledDuration(180, spd, false)))
            ScreenTransAnim.VERTICAL_GLIDE ->
                (slideInVertically(tween(scaledDuration(280, spd, false), easing = GravityFloat)) { it / 6 } +
                    fadeIn(tween(scaledDuration(240, spd, false)))) togetherWith
                    fadeOut(tween(scaledDuration(180, spd, false)))
            ScreenTransAnim.SHUTTER_CUT ->
                (slideInVertically(tween(scaledDuration(120, spd, false), easing = CyberSnap)) { it / 10 } +
                    fadeIn(tween(scaledDuration(110, spd, false)))) togetherWith
                    fadeOut(tween(scaledDuration(90, spd, false)))
        }
    }
}
