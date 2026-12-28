package com.obsidian.launcher.studio

import android.content.Context
import com.obsidian.launcher.wallpaper.WallpaperTemplates

import com.obsidian.launcher.apps.AppNavSettings
import com.obsidian.launcher.apps.AppNavSettingsStore
import com.obsidian.launcher.clock.ClockPresetStore
import com.obsidian.launcher.colors.ColorSettings
import com.obsidian.launcher.colors.ColorSettingsStore
import com.obsidian.launcher.compass.CompassPresetStore
import com.obsidian.launcher.compass.CompassSpec
import com.obsidian.launcher.fonts.FontSettings
import com.obsidian.launcher.fonts.FontSettingsStore
import com.obsidian.launcher.layout.LayoutPresetStore
import com.obsidian.launcher.motion.MotionPresetStore
import com.obsidian.launcher.motion.MotionSettings
import com.obsidian.launcher.notifications.NotificationSettings
import com.obsidian.launcher.notifications.NotificationSettingsStore
import com.obsidian.launcher.wallpaper.WallpaperPresetStore
import com.obsidian.launcher.welcome.WelcomeSettingsStore
import com.obsidian.launcher.welcome.WelcomeSpec
import org.json.JSONObject

object ObsidianBackupManager {
    private const val SCHEMA_VERSION = 1

    fun exportBackupJson(): String = JSONObject().apply {
        put("schemaVersion", SCHEMA_VERSION)
        put("exportedAt", System.currentTimeMillis())
        put("font", FontSettingsStore.settings.value.toJson())
        put("color", ColorSettingsStore.settings.value.toJson())
        put("glass", GlassSettingsStore.settings.value.toJson())
        put("motion", MotionPresetStore.settings.value.toJson())
        put("appNav", AppNavSettingsStore.settings.value.toJson())
        put("notif", NotificationSettingsStore.settings.value.toJson())
        put("compass", CompassPresetStore.activeSpec.value.toJson())
        put("welcome", WelcomeSettingsStore.spec.value.toJson())
        put("activeHomeClockId", ClockPresetStore.activeHomeClockId.value)
        put("activeWallpaperId", WallpaperPresetStore.activeWallpaperId.value)
        put("activeLayoutId", LayoutPresetStore.activeLayoutId.value)
    }.toString(2)

    fun importBackupJson(context: Context, raw: String): Boolean = runCatching {
        val root = JSONObject(raw)
        if (root.optInt("schemaVersion", 0) < 1) return false
        root.optString("font").takeIf { it.isNotBlank() }?.let { j ->
            FontSettingsStore.update { FontSettings.fromJson(j) }
        }
        root.optString("color").takeIf { it.isNotBlank() }?.let { j ->
            ColorSettingsStore.update { ColorSettings.fromJson(j) }
        }
        root.optString("glass").takeIf { it.isNotBlank() }?.let { j ->
            GlassSettings.fromJson(j)?.let { gs -> GlassSettingsStore.update { gs } }
        }
        root.optString("motion").takeIf { it.isNotBlank() }?.let { j ->
            MotionPresetStore.update { MotionSettings.fromJson(j) }
        }
        root.optString("appNav").takeIf { it.isNotBlank() }?.let { j ->
            AppNavSettingsStore.update { AppNavSettings.fromJson(j) }
        }
        root.optString("notif").takeIf { it.isNotBlank() }?.let { j ->
            NotificationSettingsStore.update { NotificationSettings.fromJson(j) }
        }
        root.optString("compass").takeIf { it.isNotBlank() }?.let { j ->
            CompassPresetStore.update { CompassSpec.fromJson(j) }
        }
        root.optString("welcome").takeIf { it.isNotBlank() }?.let { j ->
            WelcomeSettingsStore.update { WelcomeSpec.fromJson(j) }
        }
        root.optString("activeHomeClockId").takeIf { it.isNotBlank() }?.let { id ->
            ClockPresetStore.setHomeClock(id)
        }
        root.optString("activeWallpaperId").takeIf { it.isNotBlank() }?.let { id ->
            val wp = WallpaperTemplates.ALL.firstOrNull { it.id == id }
                ?: WallpaperPresetStore.customWallpapers.value.firstOrNull { it.id == id }
            if (wp != null) {
                WallpaperPresetStore.applyToHome(context, wp)
            }
        }
        root.optString("activeLayoutId").takeIf { it.isNotBlank() }?.let { id ->
            val layout = LayoutPresetStore.allLayouts().firstOrNull { it.id == id }
            if (layout != null) {
                LayoutPresetStore.applyLayout(context, layout, autoMatchAssets = false)
            }
        }
        ObsidianStateBus.bumpRevision("Backup Restored \u2713")
        true
    }.getOrDefault(false)

    fun resetAllToDefaults() {
        FontSettingsStore.update { FontSettings() }
        ColorSettingsStore.resetToMonochrome()
        GlassSettingsStore.update { GlassSettings() }
        MotionPresetStore.update { MotionSettings() }
        AppNavSettingsStore.reset()
        NotificationSettingsStore.update { NotificationSettings() }
        CompassPresetStore.update { CompassSpec() }
        WelcomeSettingsStore.update { WelcomeSpec() }
        ObsidianStateBus.bumpRevision("Reset to Defaults \u2713")
    }
}
