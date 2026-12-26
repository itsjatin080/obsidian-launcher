package com.obsidian.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.obsidian.launcher.apps.AppNavSettingsStore
import com.obsidian.launcher.clock.ClockPresetStore
import com.obsidian.launcher.colors.ColorSettingsStore
import com.obsidian.launcher.compass.CompassPresetStore
import com.obsidian.launcher.fonts.FontSettingsStore
import com.obsidian.launcher.layout.LayoutPresetStore
import com.obsidian.launcher.motion.MotionPresetStore
import com.obsidian.launcher.notifications.NotificationSettingsStore
import com.obsidian.launcher.studio.GlassSettingsStore
import com.obsidian.launcher.studio.ObsidianStudioHub
import com.obsidian.launcher.studio.StudioProfileStore
import com.obsidian.launcher.ui.theme.ObsidianTheme
import com.obsidian.launcher.wallpaper.WallpaperPresetStore
import com.obsidian.launcher.welcome.WelcomeSettingsStore

class StudioActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ClockPresetStore.init(this)
        WallpaperPresetStore.init(this)
        LayoutPresetStore.init(this)
        GlassSettingsStore.init(this)
        StudioProfileStore.init(this)
        AppNavSettingsStore.init(this)
        NotificationSettingsStore.init(this)
        CompassPresetStore.init(this)
        WelcomeSettingsStore.init(this)
        FontSettingsStore.init(this)
        ColorSettingsStore.init(this)
        MotionPresetStore.init(this)

        setContent {
            ObsidianTheme {
                ObsidianStudioHub(
                    onDismiss = { finish() }
                )
            }
        }
    }
}
