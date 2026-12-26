package com.obsidian.launcher.theme

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.obsidianThemeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "obsidian_theme_preferences"
)

/**
 * Persisted user configuration for the Wallpaper-Adaptive Theme & Icon Engine.
 */
@Immutable
data class ThemePreferencesState(
    val autoMatchWallpaper: Boolean = true,
    val selectedPresetId: ThemePresetId = ThemePresetId.AUTO_DYNAMIC,
    val iconShapeOverride: TileShapeOption? = null,
    val glassAlphaOverride: Float? = null,
    val blurEnabled: Boolean = true,
    val blurRadiusOverride: Float? = null
)

/**
 * Lightweight Preferences DataStore wrapper for instant theme persistence.
 */
class ThemePreferences(private val context: Context) {

    private object Keys {
        val AUTO_MATCH = booleanPreferencesKey("auto_match_wallpaper")
        val SELECTED_PRESET = stringPreferencesKey("selected_preset_id")
        val ICON_SHAPE = stringPreferencesKey("icon_shape_override")
        val GLASS_ALPHA = floatPreferencesKey("glass_alpha_override")
        val BLUR_ENABLED = booleanPreferencesKey("blur_enabled")
        val BLUR_RADIUS = floatPreferencesKey("blur_radius_override")
    }

    val stateFlow: Flow<ThemePreferencesState> = context.obsidianThemeDataStore.data.map { prefs ->
        val presetName = prefs[Keys.SELECTED_PRESET]
        val shapeName = prefs[Keys.ICON_SHAPE]

        ThemePreferencesState(
            autoMatchWallpaper = prefs[Keys.AUTO_MATCH] ?: true,
            selectedPresetId = ThemePresetId.entries.firstOrNull { it.name == presetName }
                ?: ThemePresetId.AUTO_DYNAMIC,
            iconShapeOverride = TileShapeOption.entries.firstOrNull { it.name == shapeName },
            glassAlphaOverride = prefs[Keys.GLASS_ALPHA],
            blurEnabled = prefs[Keys.BLUR_ENABLED] ?: true,
            blurRadiusOverride = prefs[Keys.BLUR_RADIUS]
        )
    }

    suspend fun setAutoMatch(enabled: Boolean) {
        context.obsidianThemeDataStore.edit { it[Keys.AUTO_MATCH] = enabled }
    }

    suspend fun setSelectedPreset(presetId: ThemePresetId) {
        context.obsidianThemeDataStore.edit {
            it[Keys.SELECTED_PRESET] = presetId.name
            it[Keys.AUTO_MATCH] = false
        }
    }

    suspend fun setIconShape(shape: TileShapeOption) {
        context.obsidianThemeDataStore.edit { it[Keys.ICON_SHAPE] = shape.name }
    }

    suspend fun setGlassAlpha(alpha: Float) {
        context.obsidianThemeDataStore.edit { it[Keys.GLASS_ALPHA] = alpha.coerceIn(0.06f, 0.45f) }
    }

    suspend fun setBlurEnabled(enabled: Boolean) {
        context.obsidianThemeDataStore.edit { it[Keys.BLUR_ENABLED] = enabled }
    }

    suspend fun setBlurRadius(radiusDp: Float) {
        context.obsidianThemeDataStore.edit { it[Keys.BLUR_RADIUS] = radiusDp.coerceIn(0f, 32f) }
    }
}
