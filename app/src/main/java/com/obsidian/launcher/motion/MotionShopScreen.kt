package com.obsidian.launcher.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.apps.MotionMode
import com.obsidian.launcher.studio.LiquidGlassCard
import com.obsidian.launcher.ui.components.ObsidianPillChip
import com.obsidian.launcher.ui.components.ObsidianScreenScaffold
import com.obsidian.launcher.ui.components.ObsidianSlider
import com.obsidian.launcher.ui.components.ObsidianSwitch
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlin.math.roundToInt

@Composable
fun MotionShopScreen(
    onOpenMotionVault: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val s by MotionPresetStore.settings.collectAsState()
    var tab by remember { mutableIntStateOf(0) }
    var shopCategory by remember { mutableIntStateOf(0) }
    var demoTrigger by remember { mutableIntStateOf(0) }
    val demoAnim = remember { Animatable(0f) }

    LaunchedEffect(
        demoTrigger,
        shopCategory,
        s.buttonTap,
        s.screenTrans,
        s.drawerOpen,
        s.clockSwap,
        s.islandNotif,
        s.volumeCc,
        s.applyWallpaper,
        s.compassNeedle
    ) {
        if (demoTrigger > 0) {
            demoAnim.snapTo(0f)
            val isInstant = s.masterMode == MotionMode.OFF_INSTANT || when (shopCategory) {
                0 -> s.buttonTap == ButtonTapAnim.INSTANT_FLASH
                1 -> s.screenTrans == ScreenTransAnim.INSTANT_SNAP
                2 -> s.drawerOpen == DrawerOpenAnim.INSTANT_POP
                3 -> s.clockSwap == ClockSwapAnim.STATIC_CRISP
                4 -> s.islandNotif == IslandNotifAnim.INSTANT_BADGE
                5 -> s.volumeCc == VolumeCcAnim.INSTANT_PANEL
                6 -> s.applyWallpaper == ApplyWallpaperAnim.INSTANT_APPLY
                else -> s.compassNeedle == CompassNeedleAnim.RAW_DIRECT
            }
            if (isInstant) {
                demoAnim.snapTo(1f)
            } else {
                val dur = ObsidianMotionEngine.scaledDuration(340, s.speedMultiplier, false)
                val animSpec: AnimationSpec<Float> = when (shopCategory) {
                    0 -> when (s.buttonTap) {
                        ButtonTapAnim.MAGNETIC_PRESS, ButtonTapAnim.TILT_3D_SHEEN ->
                            ObsidianMotionEngine.dynamicSpring<Float>(s.springDamping, s.springStiffness)
                        ButtonTapAnim.SHIMMER_SWEEP -> tween<Float>(dur, easing = ObsidianMotionEngine.MercuryWeighted)
                        else -> tween<Float>(dur, easing = ObsidianMotionEngine.CineticCut)
                    }
                    1 -> when (s.screenTrans) {
                        ScreenTransAnim.SLIDE_PARALLAX, ScreenTransAnim.DEPTH_ZOOM ->
                            ObsidianMotionEngine.dynamicSpring<Float>(s.springDamping, s.springStiffness)
                        ScreenTransAnim.SHUTTER_CUT -> tween<Float>(ObsidianMotionEngine.scaledDuration(140, s.speedMultiplier, false), easing = ObsidianMotionEngine.CyberSnap)
                        ScreenTransAnim.VERTICAL_GLIDE -> tween<Float>(dur, easing = ObsidianMotionEngine.GravityFloat)
                        else -> tween<Float>(dur, easing = ObsidianMotionEngine.CineticCut)
                    }
                    2 -> when (s.drawerOpen) {
                        DrawerOpenAnim.ORIGIN_EXPAND, DrawerOpenAnim.FAN_ARC ->
                            ObsidianMotionEngine.dynamicSpring<Float>(s.springDamping, s.springStiffness)
                        DrawerOpenAnim.BLINDS_REVEAL -> tween<Float>(ObsidianMotionEngine.scaledDuration(150, s.speedMultiplier, false), easing = ObsidianMotionEngine.CyberSnap)
                        else -> tween<Float>(dur, easing = ObsidianMotionEngine.GravityFloat)
                    }
                    3 -> when (s.clockSwap) {
                        ClockSwapAnim.BREATH_PULSE -> ObsidianMotionEngine.dynamicSpring<Float>(s.springDamping, s.springStiffness)
                        ClockSwapAnim.MATRIX_FLICKER -> tween<Float>(ObsidianMotionEngine.scaledDuration(130, s.speedMultiplier, false), easing = ObsidianMotionEngine.CyberSnap)
                        else -> tween<Float>(dur, easing = ObsidianMotionEngine.CineticCut)
                    }
                    4 -> when (s.islandNotif) {
                        IslandNotifAnim.MORPH_EXPAND, IslandNotifAnim.MAGNETIC_PEEK ->
                            ObsidianMotionEngine.dynamicSpring<Float>(s.springDamping, s.springStiffness)
                        IslandNotifAnim.CENTER_UNFOLD -> tween<Float>(dur, easing = ObsidianMotionEngine.MercuryWeighted)
                        else -> tween<Float>(dur, easing = ObsidianMotionEngine.CineticCut)
                    }
                    5 -> when (s.volumeCc) {
                        VolumeCcAnim.EDGE_ELASTIC, VolumeCcAnim.ORBIT_POP ->
                            ObsidianMotionEngine.dynamicSpring<Float>(s.springDamping, s.springStiffness)
                        else -> tween<Float>(dur, easing = ObsidianMotionEngine.MercuryWeighted)
                    }
                    6 -> when (s.applyWallpaper) {
                        ApplyWallpaperAnim.IRIS_CIRCLE_REVEAL -> ObsidianMotionEngine.dynamicSpring<Float>(s.springDamping, s.springStiffness)
                        else -> tween<Float>(dur, easing = ObsidianMotionEngine.MercuryWeighted)
                    }
                    else -> when (s.compassNeedle) {
                        CompassNeedleAnim.MICRO_OVERSHOOT -> ObsidianMotionEngine.dynamicSpring<Float>(0.55f, s.springStiffness)
                        CompassNeedleAnim.FLUID_DAMPED, CompassNeedleAnim.GYRO_SMOOTH ->
                            ObsidianMotionEngine.dynamicSpring<Float>(s.springDamping, s.springStiffness)
                        CompassNeedleAnim.STEPPED_TICK -> tween<Float>(ObsidianMotionEngine.scaledDuration(140, s.speedMultiplier, false), easing = ObsidianMotionEngine.CyberSnap)
                        else -> tween<Float>(dur, easing = ObsidianMotionEngine.CineticCut)
                    }
                }
                demoAnim.animateTo(1f, animSpec)
            }
        }
    }

    ObsidianScreenScaffold(
        title = "Motion & Animation Shop",
        onBack = onBack,
        onClose = onDismiss
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Packs (6)", "Shop (48)", "Physics Lab").forEachIndexed { idx, label ->
                    ObsidianPillChip(label, tab == idx, { tab = idx }, modifier = Modifier.weight(1f))
                }
            }

            if (onOpenMotionVault != null) {
                ObsidianPillChip(
                    label = "108 Motion Presets Vault",
                    selected = false,
                    onClick = { onOpenMotionVault.invoke() },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                when (tab) {
                    0 -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(MotionPack.entries, key = { it.name }) { pack ->
                                LiquidGlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    isSelected = s.activePack == pack,
                                    onClick = { MotionPresetStore.applyPack(pack) }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(pack.label, color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                                            Text(pack.tag, color = ObsidianColors.HairlineSilver, fontSize = 11.sp)
                                        }
                                        if (s.activePack == pack) {
                                            Text("ACTIVE", color = ObsidianColors.LuminousWhite, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            // Contextual Mini-Phone Live Preview Stage
                            val playsOn = when (shopCategory) {
                                0 -> "Plays on: All Buttons & Glass Cards"
                                1 -> "Plays on: Screen & Studio Transitions"
                                2 -> "Plays on: App Drawer Open"
                                3 -> "Plays on: Home & Standby Clock"
                                4 -> "Plays on: Top Dynamic Island Pill"
                                5 -> "Plays on: Side Volume Dial & Control Center"
                                6 -> "Plays on: Studio Apply & Wallpaper"
                                else -> "Plays on: Top-Right Micro Compass"
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFF0A0A0C))
                                    .border(0.8.dp, ObsidianColors.HairlineSilver.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                                    .padding(12.dp)
                            ) {
                                Text(playsOn, color = ObsidianColors.HairlineSilver, fontSize = 10.sp, modifier = Modifier.align(Alignment.TopStart))
                                ObsidianPillChip("Replay", false, { demoTrigger++ }, modifier = Modifier.align(Alignment.TopEnd))
                                val p = demoAnim.value
                                Box(modifier = Modifier.align(Alignment.Center)) {
                                    when (shopCategory) {
                                        0 -> Box(
                                            modifier = Modifier
                                                .graphicsLayer {
                                                    when (s.buttonTap) {
                                                        ButtonTapAnim.TILT_3D_SHEEN -> {
                                                            rotationX = (1f - p) * 24f
                                                            rotationY = (1f - p) * -18f
                                                            scaleX = 0.9f + 0.1f * p
                                                            scaleY = 0.9f + 0.1f * p
                                                        }
                                                        ButtonTapAnim.MAGNETIC_PRESS -> {
                                                            val sVal = 0.80f + 0.20f * p
                                                            scaleX = sVal
                                                            scaleY = sVal
                                                        }
                                                        ButtonTapAnim.SHIMMER_SWEEP -> {
                                                            translationX = (1f - p) * -18f
                                                            alpha = 0.4f + 0.6f * p
                                                        }
                                                        ButtonTapAnim.INSTANT_FLASH -> {
                                                            alpha = 1f
                                                        }
                                                        else -> {
                                                            scaleX = 0.85f + 0.15f * p
                                                            scaleY = 0.85f + 0.15f * p
                                                        }
                                                    }
                                                }
                                                .clip(RoundedCornerShape(20.dp))
                                                .background(ObsidianColors.LuminousWhite.copy(alpha = 0.15f))
                                                .border(0.8.dp, ObsidianColors.LuminousWhite, RoundedCornerShape(20.dp))
                                                .padding(horizontal = 18.dp, vertical = 8.dp)
                                        ) { Text("Obsidian Pill", color = ObsidianColors.LuminousWhite, fontSize = 12.sp) }
                                        1 -> Box(
                                            modifier = Modifier
                                                .size(64.dp, 40.dp)
                                                .graphicsLayer {
                                                    when (s.screenTrans) {
                                                        ScreenTransAnim.SLIDE_PARALLAX -> {
                                                            translationX = (1f - p) * 48f
                                                            alpha = 0.3f + 0.7f * p
                                                        }
                                                        ScreenTransAnim.DEPTH_ZOOM -> {
                                                            scaleX = 0.72f + 0.28f * p
                                                            scaleY = 0.72f + 0.28f * p
                                                            alpha = 0.3f + 0.7f * p
                                                        }
                                                        ScreenTransAnim.VERTICAL_GLIDE -> {
                                                            translationY = (1f - p) * 28f
                                                            alpha = 0.3f + 0.7f * p
                                                        }
                                                        ScreenTransAnim.SHUTTER_CUT -> {
                                                            scaleY = 0.2f + 0.8f * p
                                                            alpha = 0.4f + 0.6f * p
                                                        }
                                                        ScreenTransAnim.INSTANT_SNAP -> {
                                                            alpha = 1f
                                                        }
                                                        else -> {
                                                            alpha = 0.2f + 0.8f * p
                                                        }
                                                    }
                                                }
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(ObsidianColors.SmokedGlass)
                                                .border(0.8.dp, ObsidianColors.LuminousWhite, RoundedCornerShape(8.dp))
                                        )
                                        2 -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            repeat(4) { i ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(20.dp)
                                                        .graphicsLayer { translationY = (1f - p) * (12f + i * 6f); alpha = p }
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(ObsidianColors.LuminousWhite.copy(alpha = 0.25f))
                                                )
                                            }
                                        }
                                        3 -> Text(
                                            "16:57",
                                            color = ObsidianColors.LuminousWhite,
                                            fontSize = 26.sp,
                                            modifier = Modifier.graphicsLayer { alpha = 0.3f + 0.7f * p; scaleY = 0.8f + 0.2f * p }
                                        )
                                        4 -> Box(
                                            modifier = Modifier
                                                .size((40 + 80 * p).dp, 24.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(ObsidianColors.SmokedGlass)
                                                .border(0.8.dp, ObsidianColors.LuminousWhite, RoundedCornerShape(12.dp))
                                        )
                                        5 -> Box(
                                            modifier = Modifier
                                                .size(16.dp, (16 + 34 * p).dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(ObsidianColors.LuminousWhite)
                                        )
                                        6 -> Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.5f * p.coerceAtLeast(0.1f))
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(ObsidianColors.LuminousWhite)
                                        )
                                        else -> Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .graphicsLayer { rotationZ = p * 214f }
                                                .clip(RoundedCornerShape(16.dp))
                                                .border(1.dp, ObsidianColors.LuminousWhite, RoundedCornerShape(16.dp)),
                                            contentAlignment = Alignment.TopCenter
                                        ) {
                                            Box(Modifier.size(3.dp, 12.dp).background(ObsidianColors.LuminousWhite))
                                        }
                                    }
                                }
                            }

                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Tap", "Screen", "Drawer", "Clock", "Island", "Volume", "Apply", "Compass").forEachIndexed { i, lbl ->
                                    ObsidianPillChip(lbl, shopCategory == i, { shopCategory = i })
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                when (shopCategory) {
                                    0 -> ButtonTapAnim.entries.forEach { a -> ShopRow(a.label, s.buttonTap == a) { MotionPresetStore.update { it.copy(buttonTap = a) }; demoTrigger++ } }
                                    1 -> ScreenTransAnim.entries.forEach { a -> ShopRow(a.label, s.screenTrans == a) { MotionPresetStore.update { it.copy(screenTrans = a) }; demoTrigger++ } }
                                    2 -> DrawerOpenAnim.entries.forEach { a -> ShopRow(a.label, s.drawerOpen == a) { MotionPresetStore.update { it.copy(drawerOpen = a) }; demoTrigger++ } }
                                    3 -> ClockSwapAnim.entries.forEach { a -> ShopRow(a.label, s.clockSwap == a) { MotionPresetStore.update { it.copy(clockSwap = a) }; demoTrigger++ } }
                                    4 -> IslandNotifAnim.entries.forEach { a -> ShopRow(a.label, s.islandNotif == a) { MotionPresetStore.update { it.copy(islandNotif = a) }; demoTrigger++ } }
                                    5 -> VolumeCcAnim.entries.forEach { a -> ShopRow(a.label, s.volumeCc == a) { MotionPresetStore.update { it.copy(volumeCc = a) }; demoTrigger++ } }
                                    6 -> ApplyWallpaperAnim.entries.forEach { a -> ShopRow(a.label, s.applyWallpaper == a) { MotionPresetStore.update { it.copy(applyWallpaper = a) }; demoTrigger++ } }
                                    else -> CompassNeedleAnim.entries.forEach { a -> ShopRow(a.label, s.compassNeedle == a) { MotionPresetStore.update { it.copy(compassNeedle = a) }; demoTrigger++ } }
                                }
                            }
                        }
                    }

                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Master Motion Mode", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        MotionMode.entries.forEach { m ->
                                            ObsidianPillChip(m.label, s.masterMode == m, { MotionPresetStore.update { it.copy(masterMode = m) } }, modifier = Modifier.weight(1f))
                                        }
                                    }
                                    Text("Speed (${String.format("%.2f", s.speedMultiplier)}x)", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                    ObsidianSlider(s.speedMultiplier, { v -> MotionPresetStore.update { it.copy(speedMultiplier = v) } }, 0.5f..2.0f)

                                    Text("Spring Damping (${String.format("%.2f", s.springDamping)})", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                    ObsidianSlider(s.springDamping, { v -> MotionPresetStore.update { it.copy(springDamping = v) } }, 0.45f..1.0f)

                                    Text("Spring Stiffness (${s.springStiffness.roundToInt()})", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                    ObsidianSlider(s.springStiffness, { v -> MotionPresetStore.update { it.copy(springStiffness = v) } }, 180f..900f)

                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Text("Follow Android Reduce Motion", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                        ObsidianSwitch(s.followAndroidReduceMotion, { v -> MotionPresetStore.update { it.copy(followAndroidReduceMotion = v) } })
                                    }
                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                        Text("Haptics on Animation", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                                        ObsidianSwitch(s.hapticsOnAnim, { v -> MotionPresetStore.update { it.copy(hapticsOnAnim = v) } })
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ObsidianPillChip(
                label = "Apply Motion Pack",
                selected = true,
                onClick = {
                    MotionPresetStore.applyAndNotify()
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun ShopRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        isSelected = selected,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
            if (selected) Text("ACTIVE", color = ObsidianColors.LuminousWhite, fontSize = 11.sp)
        }
    }
}
