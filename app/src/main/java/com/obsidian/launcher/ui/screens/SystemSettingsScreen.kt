package com.obsidian.launcher.ui.screens

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.border
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.obsidian.launcher.apps.AppNavSettingsStore
import com.obsidian.launcher.apps.AppsNavStudioScreen
import com.obsidian.launcher.apps.MotionMode
import com.obsidian.launcher.compass.CompassPresetStore
import com.obsidian.launcher.link.ObsidianLinkScreen
import com.obsidian.launcher.notifications.NotificationSettingsStore
import com.obsidian.launcher.studio.ObsidianStudioHub
import com.obsidian.launcher.welcome.WelcomeSettingsStore
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.LauncherLockActivity
import com.obsidian.launcher.link.ObsidianLinkStore
import com.obsidian.launcher.services.AppLockRepository
import com.obsidian.launcher.services.ClockStyle
import com.obsidian.launcher.services.DialSide
import com.obsidian.launcher.services.DoubleTapAction
import com.obsidian.launcher.services.EyeDistanceGuard
import com.obsidian.launcher.services.FaceProfileManager
import com.obsidian.launcher.services.LauncherLockStore
import com.obsidian.launcher.services.ObsidianCameraHub
import com.obsidian.launcher.services.ObsidianKeepAliveService
import com.obsidian.launcher.services.ObsidianSettingsRepository
import com.obsidian.launcher.services.ObsidianVolumeAccessibilityService
import com.obsidian.launcher.services.PrivacySettingsRepository
import com.obsidian.launcher.services.SensorGuardManager
import com.obsidian.launcher.services.TimerRepository
import com.obsidian.launcher.studio.LiquidGlassCard
import com.obsidian.launcher.ui.components.SmokedGlassSurface
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlinx.coroutines.launch

private enum class SettingsCategory(val title: String, val keywords: List<String>) {
    STUDIO("Obsidian Studio", listOf("studio", "layout", "clock", "wallpaper", "glass", "compass", "welcome")),
    AUDIO_ISLAND("Volume & Dynamic Island", listOf("volume", "dial", "mixer", "island", "notification")),
    SECURITY("Security & Privacy", listOf("lock", "pin", "biometric", "owner", "notes", "aes", "theft")),
    GUARDS("Sensors & Screen Guards", listOf("pocket", "eye", "peek", "tint", "night", "guard", "sensor")),
    APPS_MOTION("Apps, Navigation & Motion", listOf("apps", "swipe", "motion", "animation", "text", "scale")),
    LINK("Obsidian Link P2P", listOf("link", "p2p", "call", "chat", "id", "qr")),
    SYSTEM("System, Keep-Alive & Safety", listOf("accessibility", "game", "free fire", "keep", "boot", "diagnostics", "safe", "reset", "update"))
}

@Composable
fun SystemSettingsScreen(
    onOpenFocusMode: () -> Unit,
    onOpenDiagnostics: () -> Unit = {},
    onOpenObsidianLink: () -> Unit = {},
    onOpenLockedNotes: () -> Unit = {},
    onOpenClockStudio: () -> Unit = {},
    onOpenWallpaperStudio: () -> Unit = {},
    onOpenLayoutStudio: () -> Unit = {},
    onOpenObsidianStudio: () -> Unit = {},
    onOpenNotificationStudio: () -> Unit = {},
    onOpenCompassStudio: () -> Unit = {},
    onOpenWelcomeStudio: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val settings by ObsidianSettingsRepository.settings.collectAsState()
    val strictBio by AppLockRepository.strictBiometric.collectAsState()
    val cooldownMin by AppLockRepository.cooldownMinutes.collectAsState()
    val eyeState by EyeDistanceGuard.state.collectAsState()
    val privacyState by PrivacySettingsRepository.state.collectAsState()
    val myLinkId by ObsidianLinkStore.myId.collectAsState()
    val faceProfiles by FaceProfileManager.profiles.collectAsState()
    val ownerSettingsLock by FaceProfileManager.ownerOnlySettingsLock.collectAsState()
    val launcherLockEnabled by LauncherLockStore.lockEnabledFlow.collectAsState()
    val camState by ObsidianCameraHub.state.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    val camPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            EyeDistanceGuard.setEnabled(true)
            ObsidianCameraHub.start(context, lifecycleOwner)
        } else {
            EyeDistanceGuard.setEnabled(false)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) ObsidianSettingsRepository.exportConfigToUri(context, uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) ObsidianSettingsRepository.importConfigFromUri(context, uri)
    }

    var activeCategory by remember { mutableStateOf<SettingsCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    BackHandler(enabled = activeCategory != null) {
        activeCategory = null
    }

    if (activeCategory in listOf(
            SettingsCategory.STUDIO,
            SettingsCategory.AUDIO_ISLAND,
            SettingsCategory.SECURITY,
            SettingsCategory.GUARDS,
            SettingsCategory.APPS_MOTION,
            SettingsCategory.LINK,
            SettingsCategory.SYSTEM
        )
    ) {
        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF000000))) {
            when (activeCategory) {
                SettingsCategory.STUDIO -> ObsidianStudioHub(
                    onOpenFocusMode = onOpenFocusMode,
                    onOpenDiagnostics = onOpenDiagnostics,
                    onOpenObsidianLink = onOpenObsidianLink,
                    onDismiss = { activeCategory = null }
                )
                SettingsCategory.AUDIO_ISLAND -> VolumeToolsScreen(
                    onOpenFocusMode = onOpenFocusMode,
                    onBack = { activeCategory = null },
                    onDismiss = onDismiss
                )
                SettingsCategory.SECURITY -> com.obsidian.launcher.studio.SecurityHubScreen(
                    onOpenNotifications = onOpenNotificationStudio,
                    onOpenSystemDiag = onOpenDiagnostics,
                    onBack = { activeCategory = null }
                )
                SettingsCategory.GUARDS -> SensorsGuardsScreen(
                    onBack = { activeCategory = null },
                    onDismiss = onDismiss
                )
                SettingsCategory.APPS_MOTION -> AppsNavStudioScreen(
                    onBack = { activeCategory = null },
                    onDismiss = onDismiss
                )
                SettingsCategory.LINK -> ObsidianLinkScreen(
                    onDismiss = { activeCategory = null }
                )
                SettingsCategory.SYSTEM -> SystemDiagnosticsHubScreen(
                    onOpenDiagnostics = onOpenDiagnostics,
                    onOpenObsidianLink = onOpenObsidianLink,
                    onBack = { activeCategory = null },
                    onDismiss = onDismiss
                )
                else -> Unit
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF000000))
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (activeCategory != null) {
                    IconButton(onClick = { activeCategory = null }) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = ObsidianColors.LuminousWhite
                        )
                    }
                }
                Text(
                    text = activeCategory?.title ?: "System",
                    color = ObsidianColors.LuminousWhite,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Light
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close System Settings",
                    tint = ObsidianColors.HairlineSilver
                )
            }
        }

        if (activeCategory == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0A0A0C))
                    .border(0.8.dp, ObsidianColors.HairlineSilver.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                if (searchQuery.isEmpty()) {
                    Text("Search settings...", color = ObsidianColors.HairlineSilver, fontSize = 13.sp)
                }
                androidx.compose.foundation.text.BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    textStyle = TextStyle(color = ObsidianColors.LuminousWhite, fontSize = 13.sp),
                    cursorBrush = SolidColor(ObsidianColors.LuminousWhite),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            val q = searchQuery.trim().lowercase()
            fun matches(cat: SettingsCategory): Boolean =
                q.isEmpty() || cat.title.lowercase().contains(q) || cat.keywords.any { it.contains(q) }

            val group1 = listOf(SettingsCategory.STUDIO, SettingsCategory.AUDIO_ISLAND).filter(::matches)
            if (group1.isNotEmpty()) {
                com.obsidian.launcher.ui.components.SettingsSectionHeader("Customization")
                com.obsidian.launcher.ui.components.SettingsGroupCard {
                    group1.forEachIndexed { idx, cat ->
                        if (idx > 0) com.obsidian.launcher.ui.components.SettingsHairlineDivider()
                        com.obsidian.launcher.ui.components.SettingsNavRow(
                            icon = Icons.Rounded.ChevronRight,
                            title = cat.title,
                            subtitle = if (cat == SettingsCategory.STUDIO) "Layouts, clocks and themes" else "Volume bar and Dynamic Island",
                            onClick = { activeCategory = cat }
                        )
                    }
                }
            }

            val group2 = listOf(SettingsCategory.SECURITY, SettingsCategory.GUARDS).filter(::matches)
            if (group2.isNotEmpty()) {
                com.obsidian.launcher.ui.components.SettingsSectionHeader("Privacy & Protection")
                com.obsidian.launcher.ui.components.SettingsGroupCard {
                    group2.forEachIndexed { idx, cat ->
                        if (idx > 0) com.obsidian.launcher.ui.components.SettingsHairlineDivider()
                        com.obsidian.launcher.ui.components.SettingsNavRow(
                            icon = Icons.Rounded.ChevronRight,
                            title = cat.title,
                            subtitle = if (cat == SettingsCategory.SECURITY) "Lock, vault and privacy" else "Eye guard, pocket and sensors",
                            onClick = { activeCategory = cat }
                        )
                    }
                }
            }

            val group3 = listOf(SettingsCategory.APPS_MOTION, SettingsCategory.LINK, SettingsCategory.SYSTEM).filter(::matches)
            if (group3.isNotEmpty()) {
                com.obsidian.launcher.ui.components.SettingsSectionHeader("System & Connectivity")
                com.obsidian.launcher.ui.components.SettingsGroupCard {
                    group3.forEachIndexed { idx, cat ->
                        if (idx > 0) com.obsidian.launcher.ui.components.SettingsHairlineDivider()
                        val sub = when (cat) {
                            SettingsCategory.APPS_MOTION -> "Drawer, gestures and motion"
                            SettingsCategory.LINK -> "ID: $myLinkId"
                            else -> "Keep-alive, backup and reset"
                        }
                        com.obsidian.launcher.ui.components.SettingsNavRow(
                            icon = Icons.Rounded.ChevronRight,
                            title = cat.title,
                            subtitle = sub,
                            onClick = { activeCategory = cat }
                        )
                    }
                }
            }
            return@Column
        }

        // Dial Side
        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            onClick = {
                ObsidianSettingsRepository.setDialSide(
                    if (settings.dialSide == DialSide.RIGHT) DialSide.LEFT else DialSide.RIGHT
                )
            }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Volume Dial Side", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                Text(settings.dialSide.name, color = ObsidianColors.HairlineSilver, fontSize = 14.sp)
            }
        }

        // Dial Hold Duration
        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            onClick = {
                val next = when (settings.dialHoldSeconds) {
                    3 -> 5
                    5 -> 8
                    else -> 3
                }
                ObsidianSettingsRepository.setDialHoldSeconds(next)
            }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Volume Dial Hold Duration", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                Text("${settings.dialHoldSeconds}s", color = ObsidianColors.HairlineSilver, fontSize = 14.sp)
            }
        }

        // Edge Trigger Vertical Position
        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("Edge Trigger Position", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                Slider(
                    value = settings.edgeTriggerFraction,
                    onValueChange = { ObsidianSettingsRepository.setEdgeTriggerFraction(it) },
                    valueRange = 0.25f..0.85f,
                    colors = SliderDefaults.colors(
                        thumbColor = ObsidianColors.LuminousWhite,
                        activeTrackColor = ObsidianColors.LuminousWhite,
                        inactiveTrackColor = ObsidianColors.HairlineSilver.copy(alpha = 0.25f)
                    )
                )
            }
        }

        // OLED Charging Toggle
        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("OLED Charging Screen", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                Switch(
                    checked = settings.oledChargingEnabled,
                    onCheckedChange = { ObsidianSettingsRepository.setOledChargingEnabled(it) }
                )
            }
        }

        // Focus Mode
        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            onClick = onOpenFocusMode
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Focus / Detox Mode", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                Text("Configure", color = ObsidianColors.HairlineSilver, fontSize = 13.sp)
            }
        }

        // Obsidian Studio Hub (Unified)
        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            onClick = onOpenObsidianStudio
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Obsidian Studio",
                        color = ObsidianColors.LuminousWhite,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Templates • Clocks • Wallpapers • Glass",
                        color = ObsidianColors.HairlineSilver,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text("Open", color = ObsidianColors.HairlineSilver, fontSize = 13.sp)
            }
        }

        // Motion & Animations
        val navSettings by AppNavSettingsStore.settings.collectAsState()
        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Motion & Animations", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MotionMode.entries.forEach { mode ->
                        val selected = navSettings.motionMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) ObsidianColors.LuminousWhite.copy(alpha = 0.16f) else Color(0xFF0A0A0C))
                                .border(
                                    0.8.dp,
                                    if (selected) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver.copy(alpha = 0.35f),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { AppNavSettingsStore.update { it.copy(motionMode = mode) } }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                color = if (selected) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Follow Android Reduce Motion", color = ObsidianColors.LuminousWhite, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Auto-instant when system animations are 0x", color = ObsidianColors.HairlineSilver, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Switch(
                        checked = navSettings.respectSystemReduceMotion,
                        onCheckedChange = { v -> AppNavSettingsStore.update { it.copy(respectSystemReduceMotion = v) } }
                    )
                }
            }
        }

        // Notifications Studio
        val notifSettings by NotificationSettingsStore.settings.collectAsState()
        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            onClick = onOpenNotificationStudio
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Notifications Studio", color = ObsidianColors.LuminousWhite, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = "${if (notifSettings.enabled) "ON" else "OFF"} • ${notifSettings.visualStyle.label}",
                        color = ObsidianColors.HairlineSilver,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text("Open", color = ObsidianColors.HairlineSilver, fontSize = 13.sp)
            }
        }

        // Compass Studio
        val compassSpec by CompassPresetStore.activeSpec.collectAsState()
        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            onClick = onOpenCompassStudio
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Compass Studio", color = ObsidianColors.LuminousWhite, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = "${if (compassSpec.enabled) "ON" else "OFF"} • ${compassSpec.name}",
                        color = ObsidianColors.HairlineSilver,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text("Open", color = ObsidianColors.HairlineSilver, fontSize = 13.sp)
            }
        }

        // Welcome Greeting
        val welcomeSpec by WelcomeSettingsStore.spec.collectAsState()
        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            onClick = onOpenWelcomeStudio
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Welcome Greeting", color = ObsidianColors.LuminousWhite, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = if (welcomeSpec.enabled) "ON • '${welcomeSpec.welcomeText}'" else "OFF",
                        color = ObsidianColors.HairlineSilver,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text("Edit", color = ObsidianColors.HairlineSilver, fontSize = 13.sp)
            }
        }

        // Layout Studio
        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            onClick = onOpenLayoutStudio
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Layout Studio", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                    Text("16 Templates • Drag & Drop Editor", color = ObsidianColors.HairlineSilver, fontSize = 11.sp)
                }
                Text("Open", color = ObsidianColors.HairlineSilver, fontSize = 13.sp)
            }
        }

        // Wallpaper Studio
        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            onClick = onOpenWallpaperStudio
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Wallpaper Studio", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                    Text("16 Code-Generated OLED Styles", color = ObsidianColors.HairlineSilver, fontSize = 11.sp)
                }
                Text("Open", color = ObsidianColors.HairlineSilver, fontSize = 13.sp)
            }
        }

        // Theme Engine Calibration
        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            alpha = settings.glassAlpha
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Clock Style", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                    SmokedGlassSurface(shape = CircleShape, onClick = onOpenClockStudio) {
                        Text(
                            text = "Clock Studio",
                            color = ObsidianColors.LuminousWhite,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ClockStyle.entries.forEach { style ->
                        SmokedGlassSurface(
                            modifier = Modifier.weight(1f),
                            shape = CircleShape,
                            alpha = if (settings.clockStyle == style) 0.95f else 0.55f,
                            onClick = { ObsidianSettingsRepository.setClockStyle(style) }
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(style.name, color = ObsidianColors.LuminousWhite, fontSize = 10.sp)
                            }
                        }
                    }
                }
                Text("Glass Opacity", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                Slider(
                    value = settings.glassAlpha,
                    onValueChange = { ObsidianSettingsRepository.setGlassAlpha(it) },
                    valueRange = 0.4f..0.95f,
                    colors = SliderDefaults.colors(
                        thumbColor = ObsidianColors.LuminousWhite,
                        activeTrackColor = ObsidianColors.LuminousWhite
                    )
                )
                Text("Dim Overlay", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                Slider(
                    value = settings.dimOverlay,
                    onValueChange = { ObsidianSettingsRepository.setDimOverlay(it) },
                    valueRange = 0f..0.8f,
                    colors = SliderDefaults.colors(
                        thumbColor = ObsidianColors.LuminousWhite,
                        activeTrackColor = ObsidianColors.LuminousWhite
                    )
                )
            }
        }

        // Smart Offline Routines
        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("On Charger -> Standby", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                        Text("Coming Soon — automation trigger pending", color = ObsidianColors.HairlineSilver, fontSize = 10.sp)
                    }
                    Switch(
                        checked = settings.routineChargerStandby,
                        onCheckedChange = { ObsidianSettingsRepository.setRoutineChargerStandby(it) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("On Bluetooth -> Music Pill", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                        Text("Coming Soon — automation trigger pending", color = ObsidianColors.HairlineSilver, fontSize = 10.sp)
                    }
                    Switch(
                        checked = settings.routineBluetoothMusic,
                        onCheckedChange = { ObsidianSettingsRepository.setRoutineBluetoothMusic(it) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Night Wind-Down", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                        Text("Coming Soon — automation trigger pending", color = ObsidianColors.HairlineSilver, fontSize = 10.sp)
                    }
                    Switch(
                        checked = settings.routineNightWindDown,
                        onCheckedChange = { ObsidianSettingsRepository.setRoutineNightWindDown(it) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Shake-to-Torch", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                    Switch(
                        checked = settings.shakeToTorchEnabled,
                        onCheckedChange = { ObsidianSettingsRepository.setShakeToTorchEnabled(it) }
                    )
                }
            }
        }

        // Double-Tap Home Gesture & Diagnostics
        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            onClick = {
                val next = when (settings.doubleTapAction) {
                    DoubleTapAction.LOCK -> DoubleTapAction.SEARCH
                    DoubleTapAction.SEARCH -> DoubleTapAction.NONE
                    DoubleTapAction.NONE -> DoubleTapAction.LOCK
                }
                ObsidianSettingsRepository.setDoubleTapAction(next)
            }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Double-Tap Home", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                    Text("Coming Soon — gesture hook pending", color = ObsidianColors.HairlineSilver, fontSize = 10.sp)
                }
                Text(settings.doubleTapAction.name, color = ObsidianColors.HairlineSilver, fontSize = 13.sp)
            }
        }

        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            onClick = onOpenDiagnostics
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Diagnostics & Crash Vault", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                    Text("Live permissions, RAM, Hz & crash logs", color = ObsidianColors.HairlineSilver, fontSize = 11.sp)
                }
                Text("Open", color = ObsidianColors.HairlineSilver, fontSize = 13.sp)
            }
        }

        // Obsidian Link & Security & Privacy
        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            onClick = onOpenObsidianLink
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Obsidian Link (P2P Calls & Chat)", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                    Text("ID: $myLinkId", color = ObsidianColors.HairlineSilver, fontSize = 11.sp)
                }
                Text("Open", color = ObsidianColors.HairlineSilver, fontSize = 13.sp)
            }
        }

        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text("Security & Privacy", color = ObsidianColors.HairlineSilver, fontSize = 11.sp, letterSpacing = 1.2.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Post-Unlock Launcher Lock", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                    Switch(
                        checked = launcherLockEnabled,
                        onCheckedChange = { enable ->
                            if (!enable) {
                                LauncherLockStore.disableLock(context)
                            } else if (LauncherLockStore.hasPinSet(context)) {
                                LauncherLockStore.enableLock(context)
                            } else {
                                LauncherLockStore.setPin(context, "0000", true)
                            }
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Strict Biometric Mode", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                    Switch(checked = strictBio, onCheckedChange = { AppLockRepository.setStrictBiometric(it) })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Security Cooldown", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                    SmokedGlassSurface(shape = CircleShape, onClick = { AppLockRepository.cycleCooldownMinutes() }) {
                        Text(
                            text = if (cooldownMin == 0) "Off" else "${cooldownMin}m",
                            color = ObsidianColors.LuminousWhite,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Eye Distance Guard", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                    Switch(
                        checked = eyeState.enabled,
                        onCheckedChange = { enable ->
                            if (!enable) {
                                EyeDistanceGuard.setEnabled(false)
                                ObsidianCameraHub.stop()
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    EyeDistanceGuard.setEnabled(true)
                                    ObsidianCameraHub.start(context, lifecycleOwner)
                                } else {
                                    camPermLauncher.launch(Manifest.permission.CAMERA)
                                }
                            }
                        }
                    )
                }
                Text(
                    text = "Camera: ${if (camState.isCameraActive) "ON" else "OFF"} • Faces: ${camState.faceCount} • Ratio: ${"%.2f".format(camState.maxFaceWidthRatio)} • TFLite: ${if (camState.modelLoaded) "YES" else "NO"}",
                    color = ObsidianColors.HairlineSilver,
                    fontSize = 10.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Eye Guard Sensitivity", color = ObsidianColors.HairlineSilver, fontSize = 12.sp)
                    SmokedGlassSurface(shape = CircleShape, onClick = { EyeDistanceGuard.cycleSensitivity() }) {
                        Text(
                            text = eyeState.sensitivity.label,
                            color = ObsidianColors.LuminousWhite,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Notification Masking", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                    Switch(checked = privacyState.notificationMasking, onCheckedChange = { PrivacySettingsRepository.setNotificationMasking(it) })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pocket Mistouch Guard", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                    Switch(
                        checked = privacyState.pocketGuard,
                        onCheckedChange = { enable ->
                            PrivacySettingsRepository.setPocketGuard(enable)
                            if (enable) SensorGuardManager.start(context)
                            else if (!privacyState.flipToDnd) SensorGuardManager.stop()
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Flip-to-DND", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                    Switch(
                        checked = privacyState.flipToDnd,
                        onCheckedChange = { enable ->
                            if (enable) {
                                val nm = context.getSystemService(NotificationManager::class.java)
                                if (nm?.isNotificationPolicyAccessGranted == true) {
                                    PrivacySettingsRepository.setFlipToDnd(true)
                                    SensorGuardManager.start(context)
                                } else {
                                    Toast.makeText(context, "Grant Do Not Disturb access", Toast.LENGTH_SHORT).show()
                                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                                }
                            } else {
                                PrivacySettingsRepository.setFlipToDnd(false)
                                if (!privacyState.pocketGuard) SensorGuardManager.stop()
                            }
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Charging Limit Alert", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                        Text("Coming Soon — battery alert pending", color = ObsidianColors.HairlineSilver, fontSize = 10.sp)
                    }
                    SmokedGlassSurface(shape = CircleShape, onClick = { PrivacySettingsRepository.cycleChargingLimit() }) {
                        Text(
                            text = if (privacyState.chargingLimitPct == 0) "Off" else "${privacyState.chargingLimitPct}%",
                            color = ObsidianColors.LuminousWhite,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Fine Volume Steps", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                        Text("Coming Soon — step scaling pending", color = ObsidianColors.HairlineSilver, fontSize = 10.sp)
                    }
                    SmokedGlassSurface(shape = CircleShape, onClick = { PrivacySettingsRepository.toggleFineVolumeStep() }) {
                        Text(
                            text = "${privacyState.fineVolumeStep}%",
                            color = ObsidianColors.LuminousWhite,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                SmokedGlassSurface(
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                    shape = CircleShape,
                    onClick = onOpenLockedNotes
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Locked Notes (Keystore)", color = ObsidianColors.LuminousWhite, fontSize = 12.sp)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                SmokedGlassSurface(
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                    shape = CircleShape,
                    onClick = { context.startActivity(Intent(context, LauncherLockActivity::class.java)) }
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Test / Change PIN Lock", color = ObsidianColors.LuminousWhite, fontSize = 12.sp)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                SmokedGlassSurface(
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                    shape = CircleShape,
                    onClick = {
                        if (!ObsidianVolumeAccessibilityService.lockScreen()) {
                            Toast.makeText(context, "Enable Obsidian Accessibility first", Toast.LENGTH_SHORT).show()
                            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        }
                    }
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Instant Screen Lock", color = ObsidianColors.LuminousWhite, fontSize = 12.sp)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                SmokedGlassSurface(
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                    shape = CircleShape,
                    onClick = { TimerRepository.start(30) }
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Music Sleep Timer (30m)", color = ObsidianColors.LuminousWhite, fontSize = 12.sp)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                SmokedGlassSurface(
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                    shape = CircleShape,
                    onClick = { SensorGuardManager.setUltraDim(0.45f) }
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Ultra-Dim Night Tint", color = ObsidianColors.LuminousWhite, fontSize = 12.sp)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Owner-Only Settings Lock", color = ObsidianColors.LuminousWhite, fontSize = 13.sp)
                        Text("Coming Soon — ML Kit anti-peek active only", color = ObsidianColors.HairlineSilver, fontSize = 11.sp)
                    }
                    Switch(checked = ownerSettingsLock, onCheckedChange = { FaceProfileManager.setOwnerOnlySettingsLock(it) })
                }
                Text(
                    text = "Trusted Face Profiles: ${faceProfiles.size} enrolled",
                    color = ObsidianColors.HairlineSilver,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Relay: Ephemeral Only • Server Storage: 0 Bytes • Trackers: 0",
                    color = ObsidianColors.HairlineSilver,
                    fontSize = 10.sp
                )
            }
        }

        // Keep-Alive & Reboot Persistence
        SmokedGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            onClick = {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
                runCatching { context.startActivity(intent) }
            }
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Keep-Alive & Reboot Persistence", color = ObsidianColors.LuminousWhite, fontSize = 14.sp)
                Text(
                    "Accessibility: ${if (ObsidianVolumeAccessibilityService.isEnabled()) "ON" else "OFF"} • ColorOS: Auto-Launch ON & Recents Lock lagayein.",
                    color = ObsidianColors.HairlineSilver,
                    fontSize = 11.sp
                )
            }
        }

        // Restore Phone Defaults
        SmokedGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = CircleShape,
            onClick = {
                ObsidianSettingsRepository.setShakeToTorchEnabled(false)
                ObsidianKeepAliveService.stop(context)
                runCatching { context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
            }
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Restore Phone Defaults", color = ObsidianColors.HairlineSilver, fontSize = 13.sp)
            }
        }

        // Check Update (zero INTERNET permission via ACTION_VIEW)
        SmokedGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = CircleShape,
            onClick = {
                val intent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://github.com/itsjatin080/obsidian-launcher/releases/latest")
                )
                runCatching { context.startActivity(intent) }
            }
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Check Update", color = ObsidianColors.HairlineSilver, fontSize = 13.sp)
            }
        }

        Text(
            text = "Obsidian v2.0 • safe-fix",
            color = ObsidianColors.HairlineSilver.copy(alpha = 0.5f),
            fontSize = 10.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}
