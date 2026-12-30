package com.obsidian.launcher.ui.components

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.provider.MediaStore
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.services.ObsidianVolumeAccessibilityService
import com.obsidian.launcher.services.PrivacySettingsRepository
import com.obsidian.launcher.services.SensorGuardManager
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlinx.coroutines.delay

enum class VolumeBarTemplate(val label: String) {
    GLASS_PILL("Glass Pill"),
    MINIMAL_LINE("Minimal Line"),
    EQUALIZER_WAVE("Equalizer"),
    DOT_MATRIX_LED("Dot LED"),
    VERTICAL_BLADE("Blade"),
    STUDIO_CLASSIC("Classic")
}

enum class EdgeActionItem(val label: String) {
    ANTI_PEEK("Stealth"),
    SCREENSHOT("Shot"),
    LOCK("Lock"),
    TORCH("Torch"),
    CAMERA("Camera"),
    VOL_UP("Vol +"),
    VOL_DOWN("Vol -"),
    MUTE("Mute")
}

private const val EDGE_PREFS = "obsidian_edge_dock"
private const val KEY_ENABLED_ACTIONS = "enabled_actions"
private const val KEY_VOL_TEMPLATE = "vol_template"

private val DEFAULT_ACTIONS = setOf(
    EdgeActionItem.ANTI_PEEK.name,
    EdgeActionItem.SCREENSHOT.name,
    EdgeActionItem.LOCK.name,
    EdgeActionItem.TORCH.name,
    EdgeActionItem.CAMERA.name,
    EdgeActionItem.VOL_UP.name,
    EdgeActionItem.VOL_DOWN.name
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EdgeQuickActionArc(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val cameraManager = remember { context.getSystemService(CameraManager::class.java) }
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }
    val prefs = remember { context.getSharedPreferences(EDGE_PREFS, Context.MODE_PRIVATE) }

    var enabledSet by remember {
        mutableStateOf(prefs.getStringSet(KEY_ENABLED_ACTIONS, DEFAULT_ACTIONS)?.toSet() ?: DEFAULT_ACTIONS)
    }
    var volumeTemplate by remember {
        val saved = prefs.getString(KEY_VOL_TEMPLATE, VolumeBarTemplate.GLASS_PILL.name)
        mutableStateOf(runCatching { VolumeBarTemplate.valueOf(saved ?: "") }.getOrDefault(VolumeBarTemplate.GLASS_PILL))
    }

    var expanded by remember { mutableStateOf(false) }
    var showCustomize by remember { mutableStateOf(false) }
    var showVolumeHud by remember { mutableStateOf(false) }
    var torchOn by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var interactionTrigger by remember { mutableLongStateOf(0L) }
    var volumeTrigger by remember { mutableLongStateOf(0L) }

    val maxVol = remember { (audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1) }
    var currentVol by remember { mutableIntStateOf(audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: (maxVol / 2)) }

    fun bumpTimer() {
        interactionTrigger = System.currentTimeMillis()
    }

    fun updateVolume(action: Int) {
        audioManager?.adjustStreamVolume(AudioManager.STREAM_MUSIC, action, 0)
        currentVol = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: currentVol
        isMuted = currentVol == 0
        showVolumeHud = true
        volumeTrigger = System.currentTimeMillis()
        bumpTimer()
    }

    LaunchedEffect(expanded, showCustomize, interactionTrigger) {
        if (expanded && !showCustomize) {
            delay(5000L)
            expanded = false
            showVolumeHud = false
        }
    }

    LaunchedEffect(volumeTrigger) {
        if (showVolumeHud) {
            delay(2200L)
            showVolumeHud = false
        }
    }

    val slideProgress by animateFloatAsState(
        targetValue = if (expanded) 0f else 1f,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "arcSlide"
    )

    Box(
        modifier = modifier,
        contentAlignment = Alignment.CenterEnd
    ) {
        // Slim edge trigger handle (32.dp touch target, tap or inward swipe)
        if (!expanded) {
            Box(
                modifier = Modifier
                    .width(32.dp)
                    .height(76.dp)
                    .pointerInput(Unit) {
                        detectTapGestures {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            expanded = true
                            bumpTimer()
                        }
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, dragAmount ->
                            change.consume()
                            if (dragAmount < -10f) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                expanded = true
                                bumpTimer()
                            }
                        }
                    },
                contentAlignment = Alignment.CenterEnd
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(ObsidianColors.HairlineSilver.copy(alpha = 0.42f))
                )
            }
        }

        if (expanded || slideProgress < 0.98f) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .graphicsLayer {
                        translationX = slideProgress * (size.width + 40f)
                        alpha = (1f - slideProgress).coerceIn(0f, 1f)
                    }
                    .padding(end = 10.dp)
            ) {
                // Floating Aesthetic Volume Bar HUD (rendered in selected template)
                AnimatedVisibility(visible = showVolumeHud, enter = fadeIn(), exit = fadeOut()) {
                    AestheticVolumeBar(
                        template = volumeTemplate,
                        fraction = (currentVol.toFloat() / maxVol.toFloat()).coerceIn(0f, 1f),
                        percent = ((currentVol.toFloat() / maxVol.toFloat()) * 100f).toInt().coerceIn(0, 100)
                    )
                }

                // Floating Customize Card when "+" is tapped
                AnimatedVisibility(visible = showCustomize, enter = fadeIn(), exit = fadeOut()) {
                    SmokedGlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        alpha = 0.96f,
                        modifier = Modifier.width(216.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Customize Dock", color = ObsidianColors.LuminousWhite, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close",
                                    tint = ObsidianColors.HairlineSilver,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable {
                                            showCustomize = false
                                            bumpTimer()
                                        }
                                )
                            }

                            Text("Quick Buttons", color = ObsidianColors.HairlineSilver, fontSize = 10.sp)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                EdgeActionItem.entries.forEach { item ->
                                    val on = enabledSet.contains(item.name)
                                    Text(
                                        text = item.label,
                                        color = if (on) Color(0xFF050505) else ObsidianColors.LuminousWhite,
                                        fontSize = 10.sp,
                                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (on) ObsidianColors.LuminousWhite else Color(0xFF232328))
                                            .clickable {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                val next = enabledSet.toMutableSet()
                                                if (on && next.size > 1) next.remove(item.name) else next.add(item.name)
                                                enabledSet = next
                                                prefs.edit().putStringSet(KEY_ENABLED_ACTIONS, next).apply()
                                                bumpTimer()
                                            }
                                            .padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.height(2.dp))
                            Text("Volume Bar Template", color = ObsidianColors.HairlineSilver, fontSize = 10.sp)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                VolumeBarTemplate.entries.forEach { tpl ->
                                    val sel = tpl == volumeTemplate
                                    Text(
                                        text = tpl.label,
                                        color = if (sel) Color(0xFF050505) else ObsidianColors.LuminousWhite,
                                        fontSize = 10.sp,
                                        fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (sel) ObsidianColors.LuminousWhite else Color(0xFF232328))
                                            .clickable {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                volumeTemplate = tpl
                                                prefs.edit().putString(KEY_VOL_TEMPLATE, tpl.name).apply()
                                                showVolumeHud = true
                                                volumeTrigger = System.currentTimeMillis()
                                                bumpTimer()
                                            }
                                            .padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Vertical Smoked-Glass Quick Dock
                SmokedGlassSurface(shape = RoundedCornerShape(28.dp)) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (enabledSet.contains(EdgeActionItem.ANTI_PEEK.name)) {
                            IconButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    PrivacySettingsRepository.setNotificationMasking(true)
                                    SensorGuardManager.setUltraDim(0.45f)
                                    expanded = false
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Rounded.VisibilityOff, "Stealth Mode", tint = ObsidianColors.LuminousWhite, modifier = Modifier.size(19.dp))
                            }
                        }

                        if (enabledSet.contains(EdgeActionItem.SCREENSHOT.name)) {
                            IconButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    ObsidianVolumeAccessibilityService.takeScreenshot()
                                    expanded = false
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Rounded.Screenshot, "Screenshot", tint = ObsidianColors.LuminousWhite, modifier = Modifier.size(19.dp))
                            }
                        }

                        if (enabledSet.contains(EdgeActionItem.LOCK.name)) {
                            IconButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    ObsidianVolumeAccessibilityService.lockScreen()
                                    expanded = false
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Rounded.Lock, "Lock Now", tint = ObsidianColors.LuminousWhite, modifier = Modifier.size(19.dp))
                            }
                        }

                        if (enabledSet.contains(EdgeActionItem.TORCH.name)) {
                            IconButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    bumpTimer()
                                    val next = !torchOn
                                    val ok = runCatching {
                                        val id = cameraManager?.cameraIdList?.firstOrNull { cid ->
                                            cameraManager.getCameraCharacteristics(cid)
                                                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                                        }
                                        if (id != null) {
                                            cameraManager.setTorchMode(id, next)
                                            true
                                        } else false
                                    }.getOrDefault(false)
                                    if (ok) torchOn = next
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.FlashlightOn,
                                    "Torch",
                                    tint = if (torchOn) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        if (enabledSet.contains(EdgeActionItem.CAMERA.name)) {
                            IconButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    runCatching {
                                        context.startActivity(
                                            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                        )
                                    }
                                    expanded = false
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Rounded.CameraAlt, "Camera", tint = ObsidianColors.LuminousWhite, modifier = Modifier.size(19.dp))
                            }
                        }

                        if (enabledSet.contains(EdgeActionItem.VOL_UP.name)) {
                            IconButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    updateVolume(AudioManager.ADJUST_RAISE)
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Rounded.VolumeUp, "Volume Up", tint = ObsidianColors.LuminousWhite, modifier = Modifier.size(19.dp))
                            }
                        }

                        if (enabledSet.contains(EdgeActionItem.VOL_DOWN.name)) {
                            IconButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    updateVolume(AudioManager.ADJUST_LOWER)
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Rounded.VolumeDown, "Volume Down", tint = ObsidianColors.LuminousWhite, modifier = Modifier.size(19.dp))
                            }
                        }

                        if (enabledSet.contains(EdgeActionItem.MUTE.name)) {
                            IconButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    updateVolume(AudioManager.ADJUST_TOGGLE_MUTE)
                                },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.VolumeOff,
                                    "Mute",
                                    tint = if (isMuted) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        // "+" Customize Button
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (showCustomize) ObsidianColors.LuminousWhite else Color(0xFF232328))
                                .border(0.8.dp, ObsidianColors.HairlineSilver.copy(alpha = 0.45f), CircleShape)
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showCustomize = !showCustomize
                                    bumpTimer()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Customize Dock",
                                tint = if (showCustomize) Color(0xFF050505) else ObsidianColors.LuminousWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AestheticVolumeBar(
    template: VolumeBarTemplate,
    fraction: Float,
    percent: Int
) {
    val context = LocalContext.current
    val musicPercent by com.obsidian.launcher.services.VolumeSyncRepository.musicPercent.collectAsState()
    val dockPrefs = remember {
        context.getSharedPreferences("obsidian_edge_dock", android.content.Context.MODE_PRIVATE)
    }
    val leverStyle = remember {
        runCatching {
            com.obsidian.launcher.volume.TransportLeverStyle.valueOf(
                dockPrefs.getString("transport_lever_style", com.obsidian.launcher.volume.TransportLeverStyle.JET_THROTTLE.name)
                    ?: com.obsidian.launcher.volume.TransportLeverStyle.JET_THROTTLE.name
            )
        }.getOrDefault(com.obsidian.launcher.volume.TransportLeverStyle.JET_THROTTLE)
    }
    LaunchedEffect(Unit) {
        com.obsidian.launcher.services.VolumeSyncRepository.init(context)
        com.obsidian.launcher.volume.TransportSoundEngine.init(context)
    }
    com.obsidian.launcher.volume.TransportVolumeLever(
        style = leverStyle,
        volumePercent = musicPercent,
        streamType = android.media.AudioManager.STREAM_MUSIC,
        leverWidth = 76.dp,
        leverHeight = 220.dp
    )
    if (false) {
    val animFrac by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 480f),
        label = "volFill"
    )

    SmokedGlassSurface(
        shape = RoundedCornerShape(22.dp),
        alpha = 0.94f
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (template) {
                VolumeBarTemplate.GLASS_PILL -> {
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(140.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF202026)),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(animFrac.coerceAtLeast(0.04f))
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(ObsidianColors.LuminousWhite, Color(0xFF9EA0A8))
                                    )
                                )
                        )
                    }
                }

                VolumeBarTemplate.MINIMAL_LINE -> {
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(140.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .fillMaxHeight()
                                .background(Color(0xFF2F2F36))
                        )
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight(animFrac.coerceAtLeast(0.03f))
                                .clip(CircleShape)
                                .background(ObsidianColors.LuminousWhite)
                        )
                    }
                }

                VolumeBarTemplate.EQUALIZER_WAVE -> {
                    Column(
                        modifier = Modifier.height(140.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.Bottom),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val bars = 10
                        val activeBars = (animFrac * bars).toInt()
                        for (i in bars downTo 1) {
                            val lit = i <= activeBars
                            val barWidth = (12 + (i % 3) * 6).dp
                            Box(
                                modifier = Modifier
                                    .width(barWidth)
                                    .height(7.dp)
                                    .clip(CircleShape)
                                    .background(if (lit) ObsidianColors.LuminousWhite else Color(0xFF292930))
                            )
                        }
                    }
                }

                VolumeBarTemplate.DOT_MATRIX_LED -> {
                    Column(
                        modifier = Modifier.height(140.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.Bottom),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val dots = 10
                        val activeDots = (animFrac * dots).toInt()
                        for (i in dots downTo 1) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(if (i <= activeDots) ObsidianColors.LuminousWhite else Color(0xFF28282E))
                            )
                        }
                    }
                }

                VolumeBarTemplate.VERTICAL_BLADE -> {
                    Box(
                        modifier = Modifier
                            .width(12.dp)
                            .height(140.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF1A1A1F))
                            .border(0.8.dp, Color(0xFF3A3A42), RoundedCornerShape(4.dp)),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(animFrac.coerceAtLeast(0.03f))
                                .background(ObsidianColors.LuminousWhite)
                        )
                    }
                }

                VolumeBarTemplate.STUDIO_CLASSIC -> {
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .height(140.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF1E1E24)),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(animFrac.coerceAtLeast(0.04f))
                                .clip(RoundedCornerShape(10.dp))
                                .background(ObsidianColors.LuminousWhite)
                        )
                    }
                }
            }
            Text(
                text = "$percent%",
                color = ObsidianColors.LuminousWhite,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
    }
}
