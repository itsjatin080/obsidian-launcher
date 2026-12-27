package com.obsidian.launcher.theme

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Coordinates wallpaper scanning, DataStore persistence, and reactive [LauncherTheme] emission.
 * Instantiate once at app/activity scope and wrap your root UI with [ObsidianThemeProvider].
 */
class ObsidianThemeController(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val preferencesRepo = ThemePreferences(appContext)

    private val _lastPalette = MutableStateFlow<ExtractedWallpaperPalette?>(null)
    val lastPalette: StateFlow<ExtractedWallpaperPalette?> = _lastPalette.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    val preferences: StateFlow<ThemePreferencesState> = preferencesRepo.stateFlow.stateIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ThemePreferencesState()
    )

    val activeTheme: StateFlow<LauncherTheme> = combine(
        preferences,
        _lastPalette
    ) { prefs, palette ->
        ThemePresets.resolve(
            autoMatch = prefs.autoMatchWallpaper,
            selectedPreset = prefs.selectedPresetId,
            extractedPalette = palette,
            shapeOverride = prefs.iconShapeOverride,
            glassAlphaOverride = prefs.glassAlphaOverride,
            blurEnabled = prefs.blurEnabled,
            blurRadiusOverride = prefs.blurRadiusOverride
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ThemePresets.crimsonOled
    )

    init {
        rescanWallpaper()
    }

    /** Re-extracts colors from the system wallpaper and updates theme state immediately. */
    fun rescanWallpaper() {
        if (_isScanning.value) return
        scope.launch {
            _isScanning.value = true
            try {
                _lastPalette.value = WallpaperPaletteExtractor.extract(appContext)
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun applyExtractedPalette(palette: ExtractedWallpaperPalette) {
        _extractedPalette.value = palette
    }

    fun setAutoMatch(enabled: Boolean) {
        scope.launch {
            preferencesRepo.setAutoMatch(enabled)
            if (enabled) rescanWallpaper()
        }
    }

    fun selectPreset(presetId: ThemePresetId) {
        scope.launch { preferencesRepo.setSelectedPreset(presetId) }
    }

    fun setIconShape(shape: TileShapeOption) {
        scope.launch { preferencesRepo.setIconShape(shape) }
    }

    fun setGlassAlpha(alpha: Float) {
        scope.launch { preferencesRepo.setGlassAlpha(alpha) }
    }

    fun setBlurEnabled(enabled: Boolean) {
        scope.launch { preferencesRepo.setBlurEnabled(enabled) }
    }

    fun setBlurRadius(radiusDp: Float) {
        scope.launch { preferencesRepo.setBlurRadius(radiusDp) }
    }
}

/**
 * Provides the active adaptive [LauncherTheme] to the entire Compose hierarchy.
 */
@Composable
fun ObsidianThemeProvider(
    controller: ObsidianThemeController,
    content: @Composable () -> Unit
) {
    val theme by controller.activeTheme.collectAsState()
    CompositionLocalProvider(LocalLauncherTheme provides theme) {
        content()
    }
}
