package com.obsidian.launcher.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.obsidian.launcher.apps.AppsNavStudioScreen
import com.obsidian.launcher.clock.ClockStudioScreen
import com.obsidian.launcher.colors.ColorsStudioScreen
import com.obsidian.launcher.compass.CompassStudioScreen
import com.obsidian.launcher.fonts.FontsStudioScreen
import com.obsidian.launcher.motion.MotionShopScreen
import com.obsidian.launcher.notifications.NotificationStudioScreen
import com.obsidian.launcher.packs.motion.MotionPackPickerScreen
import com.obsidian.launcher.packs.theme.ColorFontThemePickerScreen
import com.obsidian.launcher.packs.ui.UiLayoutPickerScreen
import com.obsidian.launcher.services.AppEntry
import com.obsidian.launcher.ui.components.ObsidianPillChip
import com.obsidian.launcher.ui.components.ObsidianScreenScaffold
import com.obsidian.launcher.ui.components.ObsidianSectionCard
import com.obsidian.launcher.ui.screens.SystemDiagnosticsHubScreen
import com.obsidian.launcher.ui.screens.VolumeToolsScreen
import com.obsidian.launcher.wallpaper.WallpaperStudioScreen
import com.obsidian.launcher.welcome.WelcomeStudioScreen

@Composable
fun ObsidianStudioHub(
    apps: List<AppEntry> = emptyList(),
    onOpenFocusMode: () -> Unit = {},
    onOpenDiagnostics: () -> Unit = {},
    onOpenObsidianLink: () -> Unit = {},
    onDismiss: () -> Unit
) {
    var route by remember { mutableStateOf<StudioRoute>(StudioRoute.Hub) }
    var hubTab by remember { mutableIntStateOf(0) }

    when (route) {
        StudioRoute.Hub -> {
            ObsidianScreenScaffold(
                title = "Obsidian Studio",
                onClose = onDismiss,
                statusPill = "v3.0"
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ObsidianPillChip("Templates & Customize", hubTab == 0, { hubTab = 0 }, modifier = Modifier.weight(1f))
                        ObsidianPillChip("Drag & Drop Builder", hubTab == 1, { hubTab = 1 }, modifier = Modifier.weight(1f))
                    }

                    if (hubTab == 1) {
                        FullSetupStudioScreen(onBack = { hubTab = 0 }, onDismiss = onDismiss)
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                    ObsidianSectionCard(Icons.Rounded.AutoAwesome, "Full Setup Studio", "20 Bundles • 10-Block Drag Canvas", { route = StudioRoute.FullSetup })
                    ObsidianSectionCard(Icons.Rounded.Animation, "Motion Vault (108 Presets)", "9 Categories • Live Spring Preview • Apply", { route = StudioRoute.MotionVault108 })
                    ObsidianSectionCard(Icons.Rounded.Apps, "UI Layout Vault (105 Layouts)", "7 Families • Mini Wireframe • Apply", { route = StudioRoute.UiLayouts105 })
                    ObsidianSectionCard(Icons.Rounded.Palette, "Color & Font Studio (60 Themes)", "Color Theory • WCAG AA • Live Mix", { route = StudioRoute.ColorFontMix60 })
                    ObsidianSectionCard(Icons.Rounded.Schedule, "Clock Studio", "32 Templates • Drag Builder", { route = StudioRoute.Clocks })
                    ObsidianSectionCard(Icons.Rounded.Wallpaper, "Wallpaper Studio", "32 Procedural OLED • Layers • Photo", { route = StudioRoute.Wallpapers })
                    ObsidianSectionCard(Icons.Rounded.Apps, "Apps & Drawer Studio", "12 Templates • Icons • No-Slide", { route = StudioRoute.Apps })
                    ObsidianSectionCard(Icons.Rounded.Animation, "Motion & Animation Shop", "6 Packs • 48 Animations • Physics", { route = StudioRoute.Animations })
                    ObsidianSectionCard(Icons.Rounded.FontDownload, "Fonts Studio", "10 Fonts • Per-Slot • Zero Cursive", { route = StudioRoute.Fonts })
                    ObsidianSectionCard(Icons.Rounded.Palette, "Colors A–Z Studio", "18 Palettes • Wheel • 60+ A–Z", { route = StudioRoute.Colors })
                    ObsidianSectionCard(Icons.Rounded.Notifications, "Notifications Studio", "Styles • Privacy • Digest • Rules", { route = StudioRoute.Notifications })
                    ObsidianSectionCard(Icons.Rounded.Explore, "Compass Studio", "Hardware Micro Dial • 8 Templates", { route = StudioRoute.Compass })
                    ObsidianSectionCard(Icons.Rounded.WavingHand, "Welcome Greeting", "Once-Only • 6 Fonts • 5 Animations", { route = StudioRoute.Welcome })
                    ObsidianSectionCard(Icons.Rounded.Tune, "Volume & Tools", "Dial Side • Edge Slider • Focus", { route = StudioRoute.VolumeTools })
                    ObsidianSectionCard(Icons.Rounded.Settings, "System & Diagnostics", "Accessibility • Link P2P • Reset", { route = StudioRoute.SystemDiag })
                        }
                    }
                }
            }
        }
        StudioRoute.FullSetup -> FullSetupStudioScreen(onBack = { route = StudioRoute.Hub }, onDismiss = onDismiss)
        StudioRoute.Clocks -> ClockStudioScreen(onBack = { route = StudioRoute.Hub }, onDismiss = onDismiss)
        StudioRoute.Wallpapers -> WallpaperStudioScreen(onBack = { route = StudioRoute.Hub }, onDismiss = onDismiss)
        StudioRoute.Apps -> AppsNavStudioScreen(onBack = { route = StudioRoute.Hub }, onDismiss = onDismiss)
        StudioRoute.Animations -> MotionShopScreen(onBack = { route = StudioRoute.Hub }, onDismiss = onDismiss)
        StudioRoute.Fonts -> FontsStudioScreen(onBack = { route = StudioRoute.Hub }, onDismiss = onDismiss)
        StudioRoute.Colors -> ColorsStudioScreen(onBack = { route = StudioRoute.Hub }, onDismiss = onDismiss)
        StudioRoute.Notifications -> NotificationStudioScreen(apps = apps, onDismiss = { route = StudioRoute.Hub })
        StudioRoute.Compass -> CompassStudioScreen(onDismiss = { route = StudioRoute.Hub })
        StudioRoute.Welcome -> WelcomeStudioScreen(onDismiss = { route = StudioRoute.Hub })
        StudioRoute.VolumeTools -> VolumeToolsScreen(
            onOpenFocusMode = onOpenFocusMode,
            onBack = { route = StudioRoute.Hub },
            onDismiss = onDismiss
        )
        StudioRoute.SystemDiag -> SystemDiagnosticsHubScreen(
            onOpenDiagnostics = onOpenDiagnostics,
            onOpenObsidianLink = onOpenObsidianLink,
            onBack = { route = StudioRoute.Hub },
            onDismiss = onDismiss
        )
        StudioRoute.MotionVault108 -> MotionPackPickerScreen(onBack = { route = StudioRoute.Hub })
        StudioRoute.UiLayouts105 -> UiLayoutPickerScreen(onBack = { route = StudioRoute.Hub })
        StudioRoute.ColorFontMix60 -> ColorFontThemePickerScreen(onBack = { route = StudioRoute.Hub })
    }
}
