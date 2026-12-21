package com.obsidian.launcher.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.ui.theme.ObsidianColors

@Composable
fun SplashScreen(
    onFinished: () -> Unit
) {
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1100, easing = FastOutSlowInEasing)
        )
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianColors.PitchBlack),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            MetallicRingEmblem(modifier = Modifier.size(88.dp))

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = "OBSIDIAN",
                color = ObsidianColors.LuminousWhite,
                fontSize = 20.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = 10.sp
            )

            Spacer(modifier = Modifier.height(36.dp))

            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(50))
                    .background(ObsidianColors.SmokedGlass)
            ) {
                Box(
                    modifier = Modifier
                        .width(120.dp * progress.value)
                        .height(2.dp)
                        .background(ObsidianColors.LuminousWhite)
                )
            }
        }
    }
}

@Composable
private fun MetallicRingEmblem(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val outerRadius = size.minDimension * 0.42f
        val innerRadius = size.minDimension * 0.28f

        val metallicBrush = Brush.sweepGradient(
            colors = listOf(
                ObsidianColors.HairlineSilver.copy(alpha = 0.25f),
                ObsidianColors.LuminousWhite,
                ObsidianColors.HairlineSilver.copy(alpha = 0.4f),
                ObsidianColors.LuminousWhite.copy(alpha = 0.85f),
                ObsidianColors.HairlineSilver.copy(alpha = 0.25f)
            ),
            center = center
        )

        drawCircle(
            brush = metallicBrush,
            radius = outerRadius,
            center = center,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        drawCircle(
            color = ObsidianColors.HairlineSilver.copy(alpha = 0.45f),
            radius = innerRadius,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )
    }
}
