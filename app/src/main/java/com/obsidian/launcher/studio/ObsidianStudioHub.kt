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
import com.obsidian.launcher.osbuilder.ObsidianOsBuilderScreen
import com.obsidian.launcher.packs.motion.MotionPackPickerScreen
import com.obsidian.launcher.packs.theme.ColorFontThemePickerScreen
import com.obsidian.launcher.packs.ui.UiLayoutPickerScreen
import com.obsidian.launcher.services.AppEntry
import com.obsidian.launcher.ui.components.ObsidianPillChip
import com.obsidian.launcher.ui.components.ObsidianScreenScaffold
import com.obsidian.launcher.ui.components.ObsidianSectionCard
import com.obsidian.launcher.ui.components.SettingsGroupCard
import com.obsidian.launcher.ui.components.SettingsHairlineDivider
import com.obsidian.launcher.ui.components.SettingsNavRow
import com.obsidian.launcher.ui.components.SettingsSectionHeader
import com.obsidian.launcher.ui.screens.SystemDiagnosticsHubScreen
import com.obsidian.launcher.vault.EncryptedVaultScreen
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
                title = "Settings",
                onClose = onDismiss
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ObsidianPillChip("Settings", hubTab == 0, { hubTab = 0 }, modifier = Modifier.weight(1f))
                        ObsidianPillChip("Drag & Drop Builder", hubTab == 1, { hubTab = 1 }, modifier = Modifier.weight(1f))
                    }

                    if (hubTab == 1) {
                        FullSetupStudioScreen(onBack = { hubTab = 0 }, onDismiss = onDismiss)
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 24.dp)
                        ) {
                            SettingsSectionHeader("Personalize")
                            SettingsGroupCard {
                                SettingsNavRow(Icons.Rounded.AutoAwesome, "OS Builder", "Multi-screen cockpit & live modules") { route = StudioRoute.OsBuilder }
                                SettingsHairlineDivider()
                                SettingsNavRow(Icons.Rounded.Apps, "Apps & Drawer", "Icons, folders and 105 layouts") { route = StudioRoute.Apps }
                                SettingsHairlineDivider()
                                SettingsNavRow(Icons.Rounded.Schedule, "Clocks", "32 clock templates") { route = StudioRoute.Clocks }
                                SettingsHairlineDivider()
                                SettingsNavRow(Icons.Rounded.Wallpaper, "Wallpapers", "OLED and photo wallpapers") { route = StudioRoute.Wallpapers }
                                SettingsHairlineDivider()
                                SettingsNavRow(Icons.Rounded.Palette, "Colors & Fonts", "Palettes, typography and 60 themes") { route = StudioRoute.Colors }
                                SettingsHairlineDivider()
                                SettingsNavRow(Icons.Rounded.FontDownload, "Fonts", "10 fonts and spacing") { route = StudioRoute.Fonts }
                            }

                            SettingsSectionHeader("Motion & Sound")
                            SettingsGroupCard {
                                SettingsNavRow(Icons.Rounded.Animation, "Animations", "Speeds, physics and 108 presets") { route = StudioRoute.Animations }
                                SettingsHairlineDivider()
                                SettingsNavRow(Icons.Rounded.Notifications, "Notifications", "Dynamic Island and rules") { route = StudioRoute.Notifications }
                                SettingsHairlineDivider()
                                SettingsNavRow(Icons.Rounded.Tune, "Volume & Dock", "Bar styles and edge shortcuts") { route = StudioRoute.VolumeTools }
                            }

                            SettingsSectionHeader("Security & Privacy")
                            SettingsGroupCard {
                                SettingsNavRow(Icons.Rounded.Settings, "Security", "Lock, vault and privacy") { route = StudioRoute.Security }
                            }

                            SettingsSectionHeader("System")
                            SettingsGroupCard {
                                SettingsNavRow(Icons.Rounded.Explore, "Compass", "Dial style and needle") { route = StudioRoute.Compass }
                                SettingsHairlineDivider()
                                SettingsNavRow(Icons.Rounded.WavingHand, "Welcome Greeting", "Startup message and style") { route = StudioRoute.Welcome }
                                SettingsHairlineDivider()
                                SettingsNavRow(Icons.Rounded.Settings, "System & Diagnostics", "Permissions, Link and reset") { route = StudioRoute.SystemDiag }
                            }
                        }
                    }
                }
            }
        }
        StudioRoute.FullSetup -> FullSetupStudioScreen(onBack = { route = StudioRoute.Hub }, onDismiss = onDismiss)
        StudioRoute.Clocks -> ClockStudioScreen(onBack = { route = StudioRoute.Hub }, onDismiss = onDismiss)
        StudioRoute.Wallpapers -> WallpaperStudioScreen(onBack = { route = StudioRoute.Hub }, onDismiss = onDismiss)
        StudioRoute.Apps -> AppsNavStudioScreen(onOpenUiVault = { route = StudioRoute.UiLayouts105 }, onBack = { route = StudioRoute.Hub }, onDismiss = onDismiss)
        StudioRoute.Animations -> MotionShopScreen(onOpenMotionVault = { route = StudioRoute.MotionVault108 }, onBack = { route = StudioRoute.Hub }, onDismiss = onDismiss)
        StudioRoute.Fonts -> FontsStudioScreen(onBack = { route = StudioRoute.Hub }, onDismiss = onDismiss)
        StudioRoute.Colors -> ColorsStudioScreen(onOpenThemeVault = { route = StudioRoute.ColorFontMix60 }, onBack = { route = StudioRoute.Hub }, onDismiss = onDismiss)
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
        StudioRoute.MotionVault108 -> MotionPackPickerScreen(onBack = { route = StudioRoute.Animations })
        StudioRoute.UiLayouts105 -> UiLayoutPickerScreen(onBack = { route = StudioRoute.Apps })
        StudioRoute.ColorFontMix60 -> ColorFontThemePickerScreen(onBack = { route = StudioRoute.Colors })
        StudioRoute.Security -> SecurityHubScreen(
            onOpenNotifications = { route = StudioRoute.Notifications },
            onOpenSystemDiag = { route = StudioRoute.SystemDiag },
            onOpenPrivateVault = { route = StudioRoute.PrivateVault },
            onBack = { route = StudioRoute.Hub }
        )
        StudioRoute.PrivateVault -> EncryptedVaultScreen(onBack = { route = StudioRoute.Security })
        StudioRoute.OsBuilder -> ObsidianOsBuilderScreen(
            onBack = { route = StudioRoute.Hub },
            onDismiss = onDismiss
        )
    }
}
