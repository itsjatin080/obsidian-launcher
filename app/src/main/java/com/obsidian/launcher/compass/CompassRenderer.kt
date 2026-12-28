package com.obsidian.launcher.compass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.apps.AppNavSettingsStore
import com.obsidian.launcher.apps.MotionMode
import com.obsidian.launcher.motion.CompassNeedleAnim
import com.obsidian.launcher.motion.MotionPresetStore
import com.obsidian.launcher.motion.ObsidianMotionEngine
import com.obsidian.launcher.ui.theme.InterFontFamily
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun CompassRenderer(
    spec: CompassSpec,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    if (!spec.enabled) return

    val context = LocalContext.current
    val navSettings by AppNavSettingsStore.settings.collectAsState()
    val motion by MotionPresetStore.settings.collectAsState()
    val isInstant = navSettings.effectiveMotionMode(context) == MotionMode.OFF_INSTANT ||
        motion.compassNeedle == CompassNeedleAnim.RAW_DIRECT

    val reading by rememberCompassReading(enabled = spec.enabled)
    val targetAngle = -reading.azimuthDeg
    val needleSpec: androidx.compose.animation.core.AnimationSpec<Float> = when {
        isInstant -> androidx.compose.animation.core.snap()
        motion.compassNeedle == CompassNeedleAnim.FLUID_DAMPED ->
            ObsidianMotionEngine.dynamicSpring(0.85f, 320f)
        motion.compassNeedle == CompassNeedleAnim.TAUT_LOCK ->
            ObsidianMotionEngine.dynamicSpring(0.92f, 680f)
        motion.compassNeedle == CompassNeedleAnim.MICRO_OVERSHOOT ->
            ObsidianMotionEngine.dynamicSpring(0.52f, 520f)
        motion.compassNeedle == CompassNeedleAnim.STEPPED_TICK ->
            androidx.compose.animation.core.tween(
                ObsidianMotionEngine.scaledDuration(90, motion.speedMultiplier, false),
                easing = ObsidianMotionEngine.CyberSnap
            )
        motion.compassNeedle == CompassNeedleAnim.GYRO_SMOOTH ->
            ObsidianMotionEngine.dynamicSpring(0.78f, 240f)
        else -> androidx.compose.animation.core.snap()
    }
    val animatedAngle by animateFloatAsState(
        targetValue = targetAngle,
        animationSpec = needleSpec,
        label = "compassNeedle"
    )
    val drawAngle = if (isInstant || !spec.smoothNeedle) targetAngle else animatedAngle

    val colorSettings by com.obsidian.launcher.colors.ColorSettingsStore.settings.collectAsState()
    val activeNeedleHex = if (colorSettings.compassNeedleHex != "#F5F5F7") colorSettings.compassNeedleHex else spec.needleAccentHex
    val northColor = remember(activeNeedleHex) {
        com.obsidian.launcher.colors.ColorSettingsStore.parseColor(activeNeedleHex, ObsidianColors.LuminousWhite)
    }
    val southColor = ObsidianColors.HairlineSilver
    val ringColor = ObsidianColors.HairlineSilver.copy(alpha = 0.55f)

    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick
        )
    } else {
        Modifier
    }

    Row(
        modifier = modifier.then(clickMod),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (spec.showDirectionBeside) {
            val degInt = reading.azimuthDeg.roundToInt() % 360
            val labelText = when {
                !reading.hasCompassSensor -> "--"
                spec.showDegrees -> "$degInt° ${reading.directionLabel}"
                else -> reading.directionLabel
            }
            Text(
                text = labelText,
                color = ObsidianColors.LuminousWhite,
                fontSize = (spec.sizeDp * 0.34f).coerceIn(11f, 16f).sp,
                fontWeight = FontWeight.Medium,
                style = TextStyle(fontFamily = InterFontFamily, fontFeatureSettings = "tnum"),
                maxLines = 1,
                softWrap = false
            )
        }

        Canvas(modifier = Modifier.size(spec.sizeDp.dp)) {
            val r = size.minDimension / 2f
            val c = Offset(size.width / 2f, size.height / 2f)
            val strokePx = 0.8.dp.toPx()

            when (spec.style) {
                CompassStyle.MICRO_CORNER_NEEDLE -> {
                    if (spec.showGlassRing) {
                        drawCircle(color = Color.White.copy(alpha = 0.08f), radius = r, center = c)
                        drawCircle(color = ringColor, radius = r - strokePx, center = c, style = Stroke(strokePx))
                    }
                    rotate(degrees = drawAngle, pivot = c) {
                        drawLine(northColor, c, Offset(c.x, c.y - r * 0.72f), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(southColor, c, Offset(c.x, c.y + r * 0.55f), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
                    }
                    drawCircle(color = northColor, radius = 1.6.dp.toPx(), center = c)
                }

                CompassStyle.DEGREE_RING -> {
                    drawCircle(color = ringColor, radius = r - strokePx, center = c, style = Stroke(strokePx))
                    for (deg in 0 until 360 step 30) {
                        val rad = Math.toRadians(deg.toDouble())
                        val inner = r * if (deg % 90 == 0) 0.75f else 0.85f
                        drawLine(
                            color = if (deg == 0) northColor else ringColor,
                            start = Offset(c.x + (inner * sin(rad)).toFloat(), c.y - (inner * cos(rad)).toFloat()),
                            end = Offset(c.x + (r * 0.96f * sin(rad)).toFloat(), c.y - (r * 0.96f * cos(rad)).toFloat()),
                            strokeWidth = strokePx
                        )
                    }
                    rotate(degrees = drawAngle, pivot = c) {
                        drawLine(northColor, c, Offset(c.x, c.y - r * 0.68f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(southColor, c, Offset(c.x, c.y + r * 0.48f), strokeWidth = 1.3.dp.toPx(), cap = StrokeCap.Round)
                    }
                }

                CompassStyle.TACTICAL_CROSSHAIR -> {
                    drawCircle(color = ringColor, radius = r - strokePx, center = c, style = Stroke(strokePx))
                    drawLine(ringColor, Offset(c.x - r * 0.9f, c.y), Offset(c.x + r * 0.9f, c.y), strokeWidth = strokePx * 0.7f)
                    drawLine(ringColor, Offset(c.x, c.y - r * 0.9f), Offset(c.x, c.y + r * 0.9f), strokeWidth = strokePx * 0.7f)
                    rotate(degrees = drawAngle, pivot = c) {
                        drawLine(northColor, c, Offset(c.x, c.y - r * 0.74f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                    }
                }

                CompassStyle.CARDINAL_STRIP -> {
                    drawCircle(color = Color.White.copy(alpha = 0.06f), radius = r, center = c)
                    rotate(degrees = drawAngle, pivot = c) {
                        drawLine(northColor, Offset(c.x, c.y + r * 0.4f), Offset(c.x, c.y - r * 0.78f), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
                    }
                    drawCircle(color = ringColor, radius = r * 0.2f, center = c, style = Stroke(strokePx))
                }

                CompassStyle.MINIMAL_ARROW -> {
                    rotate(degrees = drawAngle, pivot = c) {
                        val tip = Offset(c.x, c.y - r * 0.78f)
                        drawLine(northColor, Offset(c.x, c.y + r * 0.5f), tip, strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(northColor, tip, Offset(c.x - r * 0.24f, c.y - r * 0.35f), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(northColor, tip, Offset(c.x + r * 0.24f, c.y - r * 0.35f), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
                    }
                }

                CompassStyle.GLASS_DIAL -> {
                    drawCircle(color = Color.White.copy(alpha = 0.12f), radius = r, center = c)
                    drawCircle(color = northColor.copy(alpha = 0.45f), radius = r - strokePx, center = c, style = Stroke(strokePx))
                    rotate(degrees = drawAngle, pivot = c) {
                        drawLine(northColor, c, Offset(c.x, c.y - r * 0.7f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(southColor, c, Offset(c.x, c.y + r * 0.5f), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
                    }
                    drawCircle(color = northColor, radius = 2.dp.toPx(), center = c)
                }

                CompassStyle.RADAR_TICK -> {
                    drawCircle(color = ringColor, radius = r - strokePx, center = c, style = Stroke(strokePx))
                    drawCircle(color = ringColor.copy(alpha = 0.3f), radius = r * 0.55f, center = c, style = Stroke(strokePx))
                    rotate(degrees = drawAngle, pivot = c) {
                        drawLine(northColor, c, Offset(c.x, c.y - r * 0.8f), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
                    }
                }

                CompassStyle.FULL_COMPASS_CARD -> {
                    drawCircle(color = Color.White.copy(alpha = 0.08f), radius = r, center = c)
                    drawCircle(color = ringColor, radius = r - strokePx, center = c, style = Stroke(strokePx))
                    for (deg in 0 until 360 step 15) {
                        val rad = Math.toRadians(deg.toDouble())
                        val inner = r * if (deg % 90 == 0) 0.72f else if (deg % 45 == 0) 0.80f else 0.88f
                        drawLine(
                            color = if (deg == 0) northColor else ringColor,
                            start = Offset(c.x + (inner * sin(rad)).toFloat(), c.y - (inner * cos(rad)).toFloat()),
                            end = Offset(c.x + (r * 0.96f * sin(rad)).toFloat(), c.y - (r * 0.96f * cos(rad)).toFloat()),
                            strokeWidth = if (deg % 90 == 0) strokePx * 1.5f else strokePx
                        )
                    }
                    rotate(degrees = drawAngle, pivot = c) {
                        drawLine(northColor, c, Offset(c.x, c.y - r * 0.68f), strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(southColor, c, Offset(c.x, c.y + r * 0.52f), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
                    }
                    drawCircle(color = northColor, radius = 2.5.dp.toPx(), center = c)
                }
            }
        }
    }
}
