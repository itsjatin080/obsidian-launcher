package com.obsidian.launcher.colors

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import com.obsidian.launcher.studio.ObsidianStateBus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.min

enum class ColorZone(val label: String) {
    BACKGROUND("Background"),
    SURFACE_CARD("Glass Card"),
    PRIMARY_TEXT("Primary Text"),
    SECONDARY_TEXT("Secondary Text"),
    ACCENT("Accent"),
    CLOCK("Home Clock"),
    DATE("Home Date"),
    GLASS_BORDER("Glass Border"),
    BUTTON_FILL("Button Fill"),
    COMPASS_NEEDLE("Compass Needle"),
    ACTIVE_SWITCH("Active Switch"),
    NOTIF_ACCENT("Notif Accent"),
    ICON_TINT("Icon Tint")
}

data class ColorSettings(
    val backgroundHex: String = "#050505",
    val surfaceCardHex: String = "#1A1A1D",
    val primaryTextHex: String = "#F5F5F7",
    val secondaryTextHex: String = "#8E8E93",
    val accentHex: String = "#F5F5F7",
    val clockColorHex: String = "#F5F5F7",
    val dateColorHex: String = "#8E8E93",
    val glassBorderHex: String = "#8E8E93",
    val buttonFillHex: String = "#F5F5F7",
    val compassNeedleHex: String = "#F5F5F7",
    val activeSwitchHex: String = "#F5F5F7",
    val notifAccentHex: String = "#F5F5F7",
    val iconTintHex: String = "#F5F5F7",
    val monochromeLock: Boolean = true,
    val autoContrastGuard: Boolean = true,
    val savedCustomPalettesJson: String = "[]"
) {
    fun hexFor(zone: ColorZone): String = when (zone) {
        ColorZone.BACKGROUND -> backgroundHex
        ColorZone.SURFACE_CARD -> surfaceCardHex
        ColorZone.PRIMARY_TEXT -> primaryTextHex
        ColorZone.SECONDARY_TEXT -> secondaryTextHex
        ColorZone.ACCENT -> accentHex
        ColorZone.CLOCK -> clockColorHex
        ColorZone.DATE -> dateColorHex
        ColorZone.GLASS_BORDER -> glassBorderHex
        ColorZone.BUTTON_FILL -> buttonFillHex
        ColorZone.COMPASS_NEEDLE -> compassNeedleHex
        ColorZone.ACTIVE_SWITCH -> activeSwitchHex
        ColorZone.NOTIF_ACCENT -> notifAccentHex
        ColorZone.ICON_TINT -> iconTintHex
    }

    fun withZone(zone: ColorZone, hex: String): ColorSettings = when (zone) {
        ColorZone.BACKGROUND -> copy(backgroundHex = hex)
        ColorZone.SURFACE_CARD -> copy(surfaceCardHex = hex)
        ColorZone.PRIMARY_TEXT -> copy(primaryTextHex = hex)
        ColorZone.SECONDARY_TEXT -> copy(secondaryTextHex = hex)
        ColorZone.ACCENT -> copy(accentHex = hex)
        ColorZone.CLOCK -> copy(clockColorHex = hex)
        ColorZone.DATE -> copy(dateColorHex = hex)
        ColorZone.GLASS_BORDER -> copy(glassBorderHex = hex)
        ColorZone.BUTTON_FILL -> copy(buttonFillHex = hex)
        ColorZone.COMPASS_NEEDLE -> copy(compassNeedleHex = hex)
        ColorZone.ACTIVE_SWITCH -> copy(activeSwitchHex = hex)
        ColorZone.NOTIF_ACCENT -> copy(notifAccentHex = hex)
        ColorZone.ICON_TINT -> copy(iconTintHex = hex)
    }

    fun hasLowContrast(): Boolean {
        if (!autoContrastGuard) return false
        return ColorSettingsStore.contrastRatio(primaryTextHex, backgroundHex) < 3.0f
    }

    fun toJson(): String = JSONObject().apply {
        put("backgroundHex", backgroundHex)
        put("surfaceCardHex", surfaceCardHex)
        put("primaryTextHex", primaryTextHex)
        put("secondaryTextHex", secondaryTextHex)
        put("accentHex", accentHex)
        put("clockColorHex", clockColorHex)
        put("dateColorHex", dateColorHex)
        put("glassBorderHex", glassBorderHex)
        put("buttonFillHex", buttonFillHex)
        put("compassNeedleHex", compassNeedleHex)
        put("activeSwitchHex", activeSwitchHex)
        put("notifAccentHex", notifAccentHex)
        put("iconTintHex", iconTintHex)
        put("monochromeLock", monochromeLock)
        put("autoContrastGuard", autoContrastGuard)
        put("savedCustomPalettesJson", savedCustomPalettesJson)
    }.toString()

    companion object {
        fun fromJson(raw: String?): ColorSettings {
            if (raw.isNullOrBlank()) return ColorSettings()
            return runCatching {
                val obj = JSONObject(raw)
                ColorSettings(
                    backgroundHex = obj.optString("backgroundHex", "#050505"),
                    surfaceCardHex = obj.optString("surfaceCardHex", "#1A1A1D"),
                    primaryTextHex = obj.optString("primaryTextHex", "#F5F5F7"),
                    secondaryTextHex = obj.optString("secondaryTextHex", "#8E8E93"),
                    accentHex = obj.optString("accentHex", "#F5F5F7"),
                    clockColorHex = obj.optString("clockColorHex", "#F5F5F7"),
                    dateColorHex = obj.optString("dateColorHex", "#8E8E93"),
                    glassBorderHex = obj.optString("glassBorderHex", "#8E8E93"),
                    buttonFillHex = obj.optString("buttonFillHex", "#F5F5F7"),
                    compassNeedleHex = obj.optString("compassNeedleHex", "#F5F5F7"),
                    activeSwitchHex = obj.optString("activeSwitchHex", "#F5F5F7"),
                    notifAccentHex = obj.optString("notifAccentHex", "#F5F5F7"),
                    iconTintHex = obj.optString("iconTintHex", "#F5F5F7"),
                    monochromeLock = obj.optBoolean("monochromeLock", true),
                    autoContrastGuard = obj.optBoolean("autoContrastGuard", true),
                    savedCustomPalettesJson = obj.optString("savedCustomPalettesJson", "[]")
                )
            }.getOrElse { ColorSettings() }
        }
    }
}

object ColorSettingsStore {
    private const val PREFS_NAME = "obsidian_colors_prefs"
    private const val KEY_SETTINGS = "color_settings_json"

    private var prefs: SharedPreferences? = null
    private val _settings = MutableStateFlow(ColorSettings())
    val settings: StateFlow<ColorSettings> = _settings.asStateFlow()

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
        _settings.value = ColorSettings.fromJson(prefs?.getString(KEY_SETTINGS, null))
    }

    fun update(transform: (ColorSettings) -> ColorSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs?.edit()?.putString(KEY_SETTINGS, next.toJson())?.apply()
    }

    fun applyPalette(p: FuturisticPalette) {
        update {
            it.copy(
                backgroundHex = p.backgroundHex,
                surfaceCardHex = p.surfaceCardHex,
                primaryTextHex = p.primaryTextHex,
                secondaryTextHex = p.secondaryTextHex,
                accentHex = p.accentHex,
                clockColorHex = p.primaryTextHex,
                dateColorHex = p.secondaryTextHex,
                glassBorderHex = p.secondaryTextHex,
                buttonFillHex = p.accentHex,
                compassNeedleHex = p.accentHex,
                activeSwitchHex = p.accentHex,
                notifAccentHex = p.accentHex,
                iconTintHex = p.primaryTextHex,
                monochromeLock = p.id == "pal_obsidian" || p.id == "pal_stealth"
            )
        }
    }

    fun resetToMonochrome() {
        val def = ColorSettings()
        _settings.value = def
        prefs?.edit()?.putString(KEY_SETTINGS, def.toJson())?.apply()
        ObsidianStateBus.bumpRevision("Reset to Monochrome OLED \u2713")
    }

    fun applyAndNotify() {
        prefs?.edit()?.putString(KEY_SETTINGS, _settings.value.toJson())?.apply()
        ObsidianStateBus.bumpRevision("Colors Applied \u2713")
    }

    fun parseColor(hex: String, fallback: Color = Color(0xFFF5F5F7)): Color = runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(fallback)

    fun contrastRatio(fgHex: String, bgHex: String): Float {
        val fg = parseColor(fgHex, Color.White)
        val bg = parseColor(bgHex, Color.Black)
        val l1 = 0.2126f * fg.red + 0.7152f * fg.green + 0.0722f * fg.blue + 0.05f
        val l2 = 0.2126f * bg.red + 0.7152f * bg.green + 0.0722f * bg.blue + 0.05f
        return max(l1, l2) / min(l1, l2)
    }
}
