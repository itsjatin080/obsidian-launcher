package com.obsidian.launcher.studio

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.apps.AppNavSettingsStore
import com.obsidian.launcher.apps.AppsNavStudioScreen
import com.obsidian.launcher.apps.MotionMode
import com.obsidian.launcher.clock.ClockStudioScreen
import com.obsidian.launcher.layout.GlassStyle
import com.obsidian.launcher.layout.LayoutStudioScreen
import com.obsidian.launcher.ui.theme.ObsidianColors
import com.obsidian.launcher.wallpaper.WallpaperStudioScreen
import kotlinx.coroutines.launch

@Composable
fun ObsidianStudioHub(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val gs by GlassSettingsStore.settings.collectAsState()
    val bundles by StudioProfileStore.bundles.collectAsState()
    var tabIndex by remember { mutableIntStateOf(0) }
    val sweepAnim = remember { Animatable(0f) }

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
                Text("Obsidian Studio", color = ObsidianColors.LuminousWhite, fontSize = 20.sp, fontWeight = FontWeight.Light)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = ObsidianColors.HairlineSilver)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Layouts", "Clocks", "Wallpapers", "Glass", "Apps").forEachIndexed { idx, label ->
                    LiquidGlassCard(
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                        onClick = { tabIndex = idx }
                    ) {
                        Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                color = if (tabIndex == idx) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (tabIndex) {
                    0 -> LayoutStudioScreen(onDismiss = onDismiss)
                    1 -> ClockStudioScreen(onDismiss = onDismiss)
                    2 -> WallpaperStudioScreen(onDismiss = onDismiss)
                    4 -> AppsNavStudioScreen()
                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GlassStyle.entries.forEach { st ->
                                    LiquidGlassCard(
                                        modifier = Modifier.weight(1f),
                                        shape = CircleShape,
                                        onClick = { GlassSettingsStore.update { it.copy(glassStyle = st) } }
                                    ) {
                                        Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                            Text(st.name.replace("_", " "), color = ObsidianColors.LuminousWhite, fontSize = 10.sp, maxLines = 1)
                                        }
                                    }
                                }
                            }

                            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Clarity / Alpha", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                                    Slider(
                                        value = gs.surfaceAlpha,
                                        onValueChange = { v -> GlassSettingsStore.update { it.copy(surfaceAlpha = v) } },
                                        valueRange = 0.06f..0.28f,
                                        colors = SliderDefaults.colors(thumbColor = ObsidianColors.LuminousWhite, activeTrackColor = ObsidianColors.LuminousWhite)
                                    )
                                    Text("Rim Glow", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                                    Slider(
                                        value = gs.borderAlpha,
                                        onValueChange = { v -> GlassSettingsStore.update { it.copy(borderAlpha = v) } },
                                        valueRange = 0.20f..0.90f,
                                        colors = SliderDefaults.colors(thumbColor = ObsidianColors.LuminousWhite, activeTrackColor = ObsidianColors.LuminousWhite)
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Tap Shimmer", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                        Switch(checked = gs.shimmerEnabled, onCheckedChange = { v -> GlassSettingsStore.update { it.copy(shimmerEnabled = v) } })
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Haptics", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                        Switch(checked = gs.hapticsEnabled, onCheckedChange = { v -> GlassSettingsStore.update { it.copy(hapticsEnabled = v) } })
                                    }
                                }
                            }

                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth().height(44.dp),
                                shape = CircleShape,
                                onClick = { StudioProfileStore.saveCurrentAsSetup("Setup ${bundles.size + 1}") }
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("Save Current Setup (${bundles.size})", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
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
                    ObsidianStateBus.bumpRevision("Applied to Home \u2713")
                    val isInstant = AppNavSettingsStore.settings.value.effectiveMotionMode(context) == MotionMode.OFF_INSTANT
                    if (isInstant) {
                        onDismiss()
                    } else {
                        scope.launch {
                            sweepAnim.snapTo(0.01f)
                            sweepAnim.animateTo(1f, tween(350, easing = FastOutSlowInEasing))
                            sweepAnim.snapTo(0f)
                            onDismiss()
                        }
                    }
                }
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Apply", color = ObsidianColors.LuminousWhite, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
        }

        if (sweepAnim.value > 0f && sweepAnim.value < 1f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.14f * (1f - sweepAnim.value)),
                                Color.Transparent
                            )
                        )
                    )
            )
        }
    }
}
