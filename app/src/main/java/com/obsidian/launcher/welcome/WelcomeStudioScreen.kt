package com.obsidian.launcher.welcome

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.studio.LiquidGlassCard
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlin.math.roundToInt

@Composable
fun WelcomeStudioScreen(
    onDismiss: () -> Unit,
    onPreviewFullScreen: () -> Unit = {}
) {
    val s by WelcomeSettingsStore.spec.collectAsState()
    var previewTrigger by remember { mutableIntStateOf(0) }
    val previewProgress = remember { Animatable(1f) }
    val easeOut = remember { CubicBezierEasing(0.19f, 1f, 0.22f, 1f) }

    LaunchedEffect(previewTrigger, s.animation, s.font) {
        if (previewTrigger > 0) {
            previewProgress.snapTo(0f)
            val dur = (s.durationMs * 0.65f).toInt().coerceIn(350, 1400)
            previewProgress.animateTo(1f, tween(dur, easing = easeOut))
        }
    }

    val textColor = remember(s.colorHex) {
        runCatching { Color(android.graphics.Color.parseColor(s.colorHex)) }
            .getOrDefault(ObsidianColors.LuminousWhite)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianColors.PitchBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Welcome Greeting", color = ObsidianColors.LuminousWhite, fontSize = 20.sp, fontWeight = FontWeight.Light)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = ObsidianColors.HairlineSilver)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Master ON/OFF
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable Welcome Greeting", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                            Text("Non-blocking • Tap anywhere to skip", color = ObsidianColors.HairlineSilver, fontSize = 11.sp)
                        }
                        Switch(
                            checked = s.enabled,
                            onCheckedChange = { v -> WelcomeSettingsStore.update { it.copy(enabled = v) } }
                        )
                    }
                }

                // Live Preview Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF050505))
                        .border(0.8.dp, ObsidianColors.HairlineSilver.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    WelcomeAnimatedContent(spec = s, progress = previewProgress.value, textColor = textColor)
                }

                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    onClick = { previewTrigger++ }
                ) {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                        Text("Preview Animation", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                    }
                }

                // Text Input Bars
                Text("Message", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0A0A0C))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            if (s.welcomeText.isEmpty()) {
                                Text("Welcome Message (max 40)", color = ObsidianColors.HairlineSilver, fontSize = 13.sp)
                            }
                            BasicTextField(
                                value = s.welcomeText,
                                onValueChange = { v -> WelcomeSettingsStore.update { it.copy(welcomeText = v.take(40)) } },
                                textStyle = TextStyle(color = ObsidianColors.LuminousWhite, fontSize = 13.sp),
                                cursorBrush = SolidColor(ObsidianColors.LuminousWhite),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0A0A0C))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            if (s.subText.isEmpty()) {
                                Text("Optional Subtitle (e.g. Stay Focused)", color = ObsidianColors.HairlineSilver, fontSize = 13.sp)
                            }
                            BasicTextField(
                                value = s.subText,
                                onValueChange = { v -> WelcomeSettingsStore.update { it.copy(subText = v.take(40)) } },
                                textStyle = TextStyle(color = ObsidianColors.LuminousWhite, fontSize = 13.sp),
                                cursorBrush = SolidColor(ObsidianColors.LuminousWhite),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Font Picker
                Text("Font Style", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WelcomeFont.entries.forEach { wf ->
                        val selected = s.font == wf
                        LiquidGlassCard(
                            shape = RoundedCornerShape(12.dp),
                            isSelected = selected,
                            onClick = { WelcomeSettingsStore.update { it.copy(font = wf) } }
                        ) {
                            Text(
                                text = wf.label,
                                color = if (selected) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver,
                                fontSize = 12.sp,
                                fontFamily = resolveWelcomeFontFamily(wf),
                                fontWeight = resolveWelcomeFontWeight(wf),
                                letterSpacing = resolveWelcomeLetterSpacing(wf),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // Animation Picker
                Text("Text Animation", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WelcomeAnimation.entries.forEach { anim ->
                        val selected = s.animation == anim
                        LiquidGlassCard(
                            shape = RoundedCornerShape(12.dp),
                            isSelected = selected,
                            onClick = {
                                WelcomeSettingsStore.update { it.copy(animation = anim) }
                                previewTrigger++
                            }
                        ) {
                            Text(
                                text = anim.label,
                                color = if (selected) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver,
                                fontSize = 12.sp,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // Trigger Picker
                Text("Trigger", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WelcomeTrigger.entries.forEach { tr ->
                        val selected = s.trigger == tr
                        LiquidGlassCard(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            isSelected = selected,
                            onClick = { WelcomeSettingsStore.update { it.copy(trigger = tr) } }
                        ) {
                            Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = tr.label,
                                    color = if (selected) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver,
                                    fontSize = 12.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Duration, Size & Color
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Duration", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                            Text(
                                text = "${String.format("%.1f", s.durationMs / 1000f)}s",
                                color = ObsidianColors.HairlineSilver,
                                fontSize = 12.sp,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                        Slider(
                            value = s.durationMs.toFloat(),
                            onValueChange = { v -> WelcomeSettingsStore.update { it.copy(durationMs = v.roundToInt().toLong().coerceIn(800L, 2500L)) } },
                            valueRange = 800f..2500f,
                            colors = SliderDefaults.colors(thumbColor = ObsidianColors.LuminousWhite, activeTrackColor = ObsidianColors.LuminousWhite)
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Font Size", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                            Text(
                                text = "${s.fontSizeSp} sp",
                                color = ObsidianColors.HairlineSilver,
                                fontSize = 12.sp,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                        Slider(
                            value = s.fontSizeSp.toFloat(),
                            onValueChange = { v -> WelcomeSettingsStore.update { it.copy(fontSizeSp = v.roundToInt().coerceIn(18, 44)) } },
                            valueRange = 18f..44f,
                            colors = SliderDefaults.colors(thumbColor = ObsidianColors.LuminousWhite, activeTrackColor = ObsidianColors.LuminousWhite)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Color", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                listOf("#F5F5F7", "#8E8E93", "#D8CFC4", "#E07A7A").forEach { hex ->
                                    val c = Color(android.graphics.Color.parseColor(hex))
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(c)
                                            .border(
                                                width = if (s.colorHex == hex) 2.dp else 0.8.dp,
                                                color = if (s.colorHex == hex) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver.copy(alpha = 0.4f),
                                                shape = CircleShape
                                            )
                                            .clickable { WelcomeSettingsStore.update { it.copy(colorHex = hex) } }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .height(50.dp),
                shape = CircleShape,
                onClick = {
                    onPreviewFullScreen()
                    onDismiss()
                }
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Save & Apply", color = ObsidianColors.LuminousWhite, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
