package com.obsidian.launcher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.services.DialSide
import com.obsidian.launcher.services.ObsidianSettingsRepository
import com.obsidian.launcher.services.VolumeSyncRepository
import com.obsidian.launcher.volume.TransportLeverStyle
import com.obsidian.launcher.volume.TransportSoundEngine
import com.obsidian.launcher.volume.TransportVolumeLever
import com.obsidian.launcher.studio.LiquidGlassCard
import com.obsidian.launcher.ui.components.ObsidianPillChip
import com.obsidian.launcher.ui.components.ObsidianScreenScaffold
import com.obsidian.launcher.ui.components.ObsidianSlider
import com.obsidian.launcher.ui.components.VolumeBarTemplate
import com.obsidian.launcher.ui.components.ObsidianSwitch
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlin.math.roundToInt

@Composable
fun VolumeToolsScreen(
    onOpenFocusMode: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val settings by ObsidianSettingsRepository.settings.collectAsState()

    ObsidianScreenScaffold(
        title = "Volume & Tools",
        onBack = onBack,
        onClose = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                val lvContext = androidx.compose.ui.platform.LocalContext.current
                val selectedLever by VolumeSyncRepository.activeLeverStyle.collectAsState()
                val sfxOn by VolumeSyncRepository.transportSfxEnabled.collectAsState()
                val liveVolPct by VolumeSyncRepository.musicPercent.collectAsState()

                var a11yEnabled by remember {
                    mutableStateOf(
                        android.provider.Settings.Secure.getString(
                            lvContext.contentResolver,
                            android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
                        )?.contains(lvContext.packageName) == true
                    )
                }
                val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
                androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
                    val obs = androidx.lifecycle.LifecycleEventObserver { _, ev ->
                        if (ev == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                            a11yEnabled = android.provider.Settings.Secure.getString(
                                lvContext.contentResolver,
                                android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
                            )?.contains(lvContext.packageName) == true
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(obs)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
                }

                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (a11yEnabled) Color(0xFF30D158).copy(alpha = 0.14f) else Color(0xFFFF9F0A).copy(alpha = 0.14f))
                            .border(0.6.dp, if (a11yEnabled) Color(0xFF30D158) else Color(0xFFFF9F0A), RoundedCornerShape(12.dp))
                            .clickable {
                                runCatching {
                                    lvContext.startActivity(android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = if (a11yEnabled) "Volume Key / Overlay Service: ENABLED" else "Volume Key / Overlay Service: DISABLED — Tap to enable",
                            color = if (a11yEnabled) Color(0xFF30D158) else Color(0xFFFF9F0A),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text("Tactile Transport Volume Lever", color = ObsidianColors.LuminousWhite, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TransportVolumeLever(
                            style = selectedLever,
                            volumePercent = liveVolPct,
                            leverHeight = 200.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(selectedLever.displayName, color = Color(0xFFF5F5F7), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("Drag lever to test real phone volume & mechanical detents.", color = Color(0xFF8E8E93), fontSize = 11.sp)
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text("Mechanical Lever Sound", color = Color(0xFFF5F5F7), fontSize = 12.sp)
                                ObsidianSwitch(
                                    checked = sfxOn,
                                    onCheckedChange = {
                                        VolumeSyncRepository.setTransportSfxEnabled(lvContext, it)
                                        if (it) TransportSoundEngine.playDetent(lvContext, selectedLever, liveVolPct / 100f)
                                    }
                                )
                            }
                        }
                    }
                    TransportLeverStyle.entries.chunked(4).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { st ->
                                val sel = selectedLever == st
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (sel) Color(0xFFF5F5F7) else Color(0xFF1A1A1F))
                                        .border(0.6.dp, if (sel) Color(0xFFF5F5F7) else Color(0xFF2C2C32), RoundedCornerShape(10.dp))
                                        .clickable {
                                            VolumeSyncRepository.setLeverStyle(lvContext, st)
                                            TransportSoundEngine.playDetent(lvContext, st, liveVolPct / 100f)
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(st.shortLabel, color = if (sel) Color(0xFF050505) else Color(0xFFAEAEB2), fontSize = 11.sp, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal)
                                }
                            }
                        }
                    }
                }
            }

            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text("Volume Dial Side", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DialSide.entries.forEach { side ->
                                ObsidianPillChip(side.name, settings.dialSide == side, {
                                    ObsidianSettingsRepository.setDialSide(side)
                                })
                            }
                        }
                    }

                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text("Hold Duration", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(3, 5, 8).forEach { sec ->
                                ObsidianPillChip("${sec}s", settings.dialHoldSeconds == sec, {
                                    ObsidianSettingsRepository.setDialHoldSeconds(sec)
                                })
                            }
                        }
                    }

                    Text("Edge Trigger Position (${(settings.edgeTriggerFraction * 100).roundToInt()}%)", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                    ObsidianSlider(
                        value = settings.edgeTriggerFraction,
                        onValueChange = { ObsidianSettingsRepository.setEdgeTriggerFraction(it) },
                        valueRange = 0.2f..0.9f
                    )

                    val ftContext = androidx.compose.ui.platform.LocalContext.current
                    val ftPrefs = remember { ftContext.getSharedPreferences("obsidian_edge_dock", android.content.Context.MODE_PRIVATE) }
                    var floatingTaskbarOn by remember { mutableStateOf(ftPrefs.getBoolean("floating_taskbar_enabled", false)) }
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Floating Edge Taskbar (All Apps)", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                            Text("Live notifications & quick controls", color = ObsidianColors.HairlineSilver, fontSize = 11.sp)
                        }
                        ObsidianSwitch(
                            checked = floatingTaskbarOn,
                            onCheckedChange = { enabled ->
                                floatingTaskbarOn = enabled
                                ftPrefs.edit().putBoolean("floating_taskbar_enabled", enabled).apply()
                            }
                        )
                    }
                }
            }

            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                val lvContext = androidx.compose.ui.platform.LocalContext.current
                val selectedLever by VolumeSyncRepository.activeLeverStyle.collectAsState()
                val sfxOn by VolumeSyncRepository.transportSfxEnabled.collectAsState()
                val liveVolPct by VolumeSyncRepository.musicPercent.collectAsState()

                var a11yEnabled by remember {
                    mutableStateOf(
                        android.provider.Settings.Secure.getString(
                            lvContext.contentResolver,
                            android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
                        )?.contains(lvContext.packageName) == true
                    )
                }
                val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
                androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
                    val obs = androidx.lifecycle.LifecycleEventObserver { _, ev ->
                        if (ev == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                            a11yEnabled = android.provider.Settings.Secure.getString(
                                lvContext.contentResolver,
                                android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
                            )?.contains(lvContext.packageName) == true
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(obs)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
                }

                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (a11yEnabled) Color(0xFF30D158).copy(alpha = 0.14f) else Color(0xFFFF9F0A).copy(alpha = 0.14f))
                            .border(0.6.dp, if (a11yEnabled) Color(0xFF30D158) else Color(0xFFFF9F0A), RoundedCornerShape(12.dp))
                            .clickable {
                                runCatching {
                                    lvContext.startActivity(android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = if (a11yEnabled) "Volume Key / Overlay Service: ENABLED" else "Volume Key / Overlay Service: DISABLED — Tap to enable",
                            color = if (a11yEnabled) Color(0xFF30D158) else Color(0xFFFF9F0A),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text("Tactile Transport Volume Lever", color = ObsidianColors.LuminousWhite, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TransportVolumeLever(
                            style = selectedLever,
                            volumePercent = liveVolPct,
                            leverHeight = 200.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(selectedLever.displayName, color = Color(0xFFF5F5F7), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("Drag lever to test real phone volume & mechanical detents.", color = Color(0xFF8E8E93), fontSize = 11.sp)
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text("Mechanical Lever Sound", color = Color(0xFFF5F5F7), fontSize = 12.sp)
                                ObsidianSwitch(
                                    checked = sfxOn,
                                    onCheckedChange = {
                                        VolumeSyncRepository.setTransportSfxEnabled(lvContext, it)
                                        if (it) TransportSoundEngine.playDetent(lvContext, selectedLever, liveVolPct / 100f)
                                    }
                                )
                            }
                        }
                    }
                    TransportLeverStyle.entries.chunked(4).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { st ->
                                val sel = selectedLever == st
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (sel) Color(0xFFF5F5F7) else Color(0xFF1A1A1F))
                                        .border(0.6.dp, if (sel) Color(0xFFF5F5F7) else Color(0xFF2C2C32), RoundedCornerShape(10.dp))
                                        .clickable {
                                            VolumeSyncRepository.setLeverStyle(lvContext, st)
                                            TransportSoundEngine.playDetent(lvContext, st, liveVolPct / 100f)
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(st.shortLabel, color = if (sel) Color(0xFF050505) else Color(0xFFAEAEB2), fontSize = 11.sp, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal)
                                }
                            }
                        }
                    }
                }
            }

            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                val context = androidx.compose.ui.platform.LocalContext.current
                val dockPrefs = remember { context.getSharedPreferences("obsidian_edge_dock", android.content.Context.MODE_PRIVATE) }
                var selectedVolTemplate by remember {
                    mutableStateOf(
                        runCatching {
                            VolumeBarTemplate.valueOf(
                                dockPrefs.getString("vol_template", VolumeBarTemplate.GLASS_PILL.name)
                                    ?: VolumeBarTemplate.GLASS_PILL.name
                            )
                        }.getOrDefault(VolumeBarTemplate.GLASS_PILL)
                    )
                }
                var testVol by remember { mutableFloatStateOf(0.65f) }
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Volume Bar Template", color = ObsidianColors.LuminousWhite, fontSize = 14.sp, fontWeight = FontWeight.Medium)

                    // Live Volume Bar Preview
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0A0A0D))
                            .border(0.6.dp, Color(0xFF26262C), RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text(selectedVolTemplate.label, color = Color(0xFFF5F5F7), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text("${(testVol * 100).roundToInt()}%", color = Color(0xFF8E8E93), fontSize = 12.sp)
                            }
                            when (selectedVolTemplate) {
                                VolumeBarTemplate.MINIMAL_LINE -> {
                                    Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(Color(0xFF26262C))) {
                                        Box(Modifier.fillMaxWidth(testVol).height(4.dp).clip(CircleShape).background(Color(0xFFF5F5F7)))
                                    }
                                }
                                VolumeBarTemplate.EQUALIZER_WAVE -> {
                                    Row(Modifier.fillMaxWidth().height(22.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
                                        val bars = 14
                                        repeat(bars) { idx ->
                                            val active = idx < (testVol * bars).roundToInt()
                                            val h = (8 + ((idx % 4) * 4)).dp
                                            Box(Modifier.weight(1f).height(h).clip(RoundedCornerShape(2.dp)).background(if (active) Color(0xFFF5F5F7) else Color(0xFF26262C)))
                                        }
                                    }
                                }
                                VolumeBarTemplate.DOT_MATRIX_LED -> {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        val dots = 12
                                        repeat(dots) { idx ->
                                            val active = idx < (testVol * dots).roundToInt()
                                            Box(Modifier.weight(1f).height(8.dp).clip(CircleShape).background(if (active) Color(0xFFF5F5F7) else Color(0xFF26262C)))
                                        }
                                    }
                                }
                                VolumeBarTemplate.VERTICAL_BLADE -> {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.width(10.dp).height(34.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF26262C)), contentAlignment = Alignment.BottomCenter) {
                                            Box(Modifier.fillMaxWidth().height((34f * testVol).dp).background(Color(0xFFF5F5F7)))
                                        }
                                        Text("Edge Blade Preview", color = Color(0xFF8E8E93), fontSize = 11.sp)
                                    }
                                }
                                else -> {
                                    Box(Modifier.fillMaxWidth().height(16.dp).clip(CircleShape).background(Color(0xFF222228))) {
                                        Box(Modifier.fillMaxWidth(testVol).height(16.dp).clip(CircleShape).background(Color(0xFFF5F5F7)))
                                    }
                                }
                            }
                            ObsidianSlider(
                                value = testVol,
                                onValueChange = { testVol = it },
                                valueRange = 0f..1f
                            )
                        }
                    }

                    // 2-Column Grid (3 rows of 2 pills)
                    VolumeBarTemplate.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { tpl ->
                                val isSelected = selectedVolTemplate == tpl
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) Color(0xFFF5F5F7) else Color(0xFF1A1A1F))
                                        .border(
                                            0.6.dp,
                                            if (isSelected) Color(0xFFF5F5F7) else Color(0xFF2C2C32),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            selectedVolTemplate = tpl
                                            dockPrefs.edit().putString("vol_template", tpl.name).apply()
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = tpl.label,
                                        color = if (isSelected) Color(0xFF050505) else Color(0xFFAEAEB2),
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                onClick = onOpenFocusMode
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Focus / Detox Mode", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                    Text("Configure", color = ObsidianColors.HairlineSilver, fontSize = 13.sp)
                }
            }
        }
    }
}
