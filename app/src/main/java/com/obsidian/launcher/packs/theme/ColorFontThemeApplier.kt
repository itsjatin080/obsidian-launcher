package com.obsidian.launcher.packs.theme

import com.obsidian.launcher.colors.ColorSettingsStore
import com.obsidian.launcher.fonts.FontSettingsStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object ColorFontThemeApplier {
    private val _activeThemeId = MutableStateFlow<String?>(null)
    val activeThemeId: StateFlow<String?> = _activeThemeId.asStateFlow()

    fun apply(theme: ColorFontMixTheme) {
        ColorSettingsStore.update { current ->
            current.copy(
                backgroundHex = theme.backgroundHex,
                surfaceCardHex = theme.surfaceCardHex,
                primaryTextHex = theme.primaryTextHex,
                secondaryTextHex = theme.secondaryTextHex,
                accentHex = theme.accentHex,
                clockColorHex = theme.clockColorHex,
                dateColorHex = theme.dateColorHex,
                glassBorderHex = theme.glassBorderHex,
                buttonFillHex = theme.buttonFillHex,
                compassNeedleHex = theme.compassNeedleHex,
                activeSwitchHex = theme.activeSwitchHex,
                notifAccentHex = theme.notifAccentHex,
                iconTintHex = theme.iconTintHex,
                monochromeLock = theme.monochromeLock
            )
        }
        ColorSettingsStore.applyAndNotify()

        FontSettingsStore.update { current ->
            current.copy(
                activeFontId = theme.fontId,
                clockFontId = theme.clockFontId,
                appLabelFontId = theme.fontId,
                headerFontId = theme.clockFontId,
                letterSpacingSp = theme.letterSpacingSp.coerceIn(-1.5f, 6.0f),
                globalWeightBias = theme.globalWeightBias.coerceIn(100, 900),
                textCaseMode = theme.textCaseMode
            )
        }
        FontSettingsStore.applyAndNotify()
        _activeThemeId.value = theme.id
    }
}
