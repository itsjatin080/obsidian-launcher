package com.obsidian.launcher.welcome

import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.R
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlinx.coroutines.delay

fun resolveWelcomeFontFamily(font: WelcomeFont): FontFamily = when (font) {
    WelcomeFont.INTER_CLEAN -> FontFamily(Font(R.font.inter_regular))
    WelcomeFont.SERIF_EDITORIAL -> FontFamily.Serif
    WelcomeFont.MONOSPACE_TERMINAL -> FontFamily.Monospace
    WelcomeFont.CONDENSED_BOLD -> FontFamily(Typeface.create("sans-serif-condensed", Typeface.BOLD))
    WelcomeFont.ULTRA_THIN_AIRY -> FontFamily(Font(R.font.inter_regular))
    WelcomeFont.WIDE_TRACKED -> FontFamily(Font(R.font.inter_regular))
}

fun resolveWelcomeFontWeight(font: WelcomeFont): FontWeight = when (font) {
    WelcomeFont.INTER_CLEAN -> FontWeight.Light
    WelcomeFont.SERIF_EDITORIAL -> FontWeight.Normal
    WelcomeFont.MONOSPACE_TERMINAL -> FontWeight.Normal
    WelcomeFont.CONDENSED_BOLD -> FontWeight.Bold
    WelcomeFont.ULTRA_THIN_AIRY -> FontWeight.Thin
    WelcomeFont.WIDE_TRACKED -> FontWeight.Light
}

fun resolveWelcomeLetterSpacing(font: WelcomeFont): TextUnit = when (font) {
    WelcomeFont.WIDE_TRACKED -> 4.sp
    WelcomeFont.MONOSPACE_TERMINAL -> 1.sp
    else -> 0.5.sp
}

@Composable
fun WelcomeGreetingOverlay(
    spec: WelcomeSpec,
    onDismiss: () -> Unit
) {
    val progress = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }
    val easeOut = remember { CubicBezierEasing(0.19f, 1f, 0.22f, 1f) }

    LaunchedEffect(spec) {
        progress.snapTo(0f)
        exitAlpha.snapTo(1f)
        val animDur = (spec.durationMs * 0.65f).toInt().coerceIn(350, 1400)
        progress.animateTo(1f, tween(animDur, easing = easeOut))
        val holdMs = (spec.durationMs - animDur).coerceAtLeast(250L)
        delay(holdMs)
        exitAlpha.animateTo(0f, tween(220))
        onDismiss()
    }

    val textColor = remember(spec.colorHex) {
        runCatching { Color(android.graphics.Color.parseColor(spec.colorHex)) }
            .getOrDefault(ObsidianColors.LuminousWhite)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = exitAlpha.value }
            .background(ObsidianColors.PitchBlack)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        WelcomeAnimatedContent(spec = spec, progress = progress.value, textColor = textColor)
    }
}

@Composable
fun WelcomeAnimatedContent(
    spec: WelcomeSpec,
    progress: Float,
    textColor: Color
) {
    val fontFamily = remember(spec.font) { resolveWelcomeFontFamily(spec.font) }
    val fontWeight = remember(spec.font) { resolveWelcomeFontWeight(spec.font) }
    val baseSpacing = remember(spec.font) { resolveWelcomeLetterSpacing(spec.font) }
    val message = spec.welcomeText.ifBlank { "Welcome back" }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        when (spec.animation) {
            WelcomeAnimation.TYPEWRITER_REVEAL -> {
                val count = (message.length * progress).toInt().coerceIn(0, message.length)
                val cursor = if (progress < 0.98f) "|" else ""
                Text(
                    text = message.take(count) + cursor,
                    color = textColor,
                    fontSize = spec.fontSizeSp.sp,
                    fontFamily = fontFamily,
                    fontWeight = fontWeight,
                    letterSpacing = baseSpacing,
                    textAlign = TextAlign.Center
                )
            }

            WelcomeAnimation.RISE_FADE -> {
                Text(
                    text = message,
                    color = textColor,
                    fontSize = spec.fontSizeSp.sp,
                    fontFamily = fontFamily,
                    fontWeight = fontWeight,
                    letterSpacing = baseSpacing,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer {
                        alpha = progress
                        translationY = (1f - progress) * 18.dp.toPx()
                    }
                )
            }

            WelcomeAnimation.LETTER_SPREAD -> {
                val animatedSpacing = (baseSpacing.value + (1f - progress) * 12f).sp
                Text(
                    text = message,
                    color = textColor,
                    fontSize = spec.fontSizeSp.sp,
                    fontFamily = fontFamily,
                    fontWeight = fontWeight,
                    letterSpacing = animatedSpacing,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer { alpha = progress }
                )
            }

            WelcomeAnimation.LINE_MASK_RISE -> {
                Box(modifier = Modifier.clipToBounds()) {
                    Text(
                        text = message,
                        color = textColor,
                        fontSize = spec.fontSizeSp.sp,
                        fontFamily = fontFamily,
                        fontWeight = fontWeight,
                        letterSpacing = baseSpacing,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.graphicsLayer {
                            translationY = (1f - progress) * 44.dp.toPx()
                        }
                    )
                }
            }

            WelcomeAnimation.CINETIC_WORD_CUT -> {
                val words = remember(message) { message.split(" ").filter { it.isNotEmpty() } }
                val visibleCount = (words.size * progress).toInt().coerceIn(0, words.size)
                Text(
                    text = words.take(visibleCount).joinToString(" "),
                    color = textColor,
                    fontSize = spec.fontSizeSp.sp,
                    fontFamily = fontFamily,
                    fontWeight = fontWeight,
                    letterSpacing = baseSpacing,
                    textAlign = TextAlign.Center
                )
            }
        }

        if (spec.subText.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = spec.subText,
                color = ObsidianColors.HairlineSilver,
                fontSize = 13.sp,
                fontFamily = fontFamily,
                style = TextStyle(fontFeatureSettings = "tnum"),
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer { alpha = progress }
            )
        }
    }
}
