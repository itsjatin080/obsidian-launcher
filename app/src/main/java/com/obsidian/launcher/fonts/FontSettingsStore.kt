package com.obsidian.launcher.fonts

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Typeface
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.obsidian.launcher.R
import com.obsidian.launcher.studio.ObsidianStateBus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

data class ObsidianFontOption(
    val id: String,
    val name: String,
    val tag: String
)

enum class TextCaseMode(val label: String) {
    NORMAL("Normal"),
    UPPERCASE("UPPER"),
    LOWERCASE("lower"),
    TITLE_CASE("Title")
}

data class FontSettings(
    val activeFontId: String = "inter_clean",
    val clockFontId: String = "inter_clean",
    val appLabelFontId: String = "inter_clean",
    val headerFontId: String = "inter_clean",
    val uiScale: Float = 1.0f,
    val letterSpacingSp: Float = 0.0f,
    val globalWeightBias: Int = 400,
    val tabularNumerals: Boolean = true,
    val textCaseMode: TextCaseMode = TextCaseMode.NORMAL
) {
    fun toJson(): String = JSONObject().apply {
        put("activeFontId", activeFontId)
        put("clockFontId", clockFontId)
        put("appLabelFontId", appLabelFontId)
        put("headerFontId", headerFontId)
        put("uiScale", uiScale.toDouble())
        put("letterSpacingSp", letterSpacingSp.toDouble())
        put("globalWeightBias", globalWeightBias)
        put("tabularNumerals", tabularNumerals)
        put("textCaseMode", textCaseMode.name)
    }.toString()

    companion object {
        fun fromJson(raw: String?): FontSettings {
            if (raw.isNullOrBlank()) return FontSettings()
            return runCatching {
                val obj = JSONObject(raw)
                FontSettings(
                    activeFontId = obj.optString("activeFontId", "inter_clean"),
                    clockFontId = obj.optString("clockFontId", "inter_clean"),
                    appLabelFontId = obj.optString("appLabelFontId", "inter_clean"),
                    headerFontId = obj.optString("headerFontId", "inter_clean"),
                    uiScale = obj.optDouble("uiScale", 1.0).toFloat().coerceIn(0.82f, 1.25f),
                    letterSpacingSp = obj.optDouble("letterSpacingSp", 0.0).toFloat().coerceIn(-1.5f, 6.0f),
                    globalWeightBias = obj.optInt("globalWeightBias", 400).coerceIn(100, 900),
                    tabularNumerals = obj.optBoolean("tabularNumerals", true),
                    textCaseMode = runCatching { TextCaseMode.valueOf(obj.optString("textCaseMode")) }
                        .getOrDefault(TextCaseMode.NORMAL)
                )
            }.getOrElse { FontSettings() }
        }
    }
}

object FontSettingsStore {
    private const val PREFS_NAME = "obsidian_fonts_prefs"
    private const val KEY_SETTINGS = "font_settings_json"

    val catalog: List<ObsidianFontOption> = listOf(
        ObsidianFontOption("inter_clean", "Obsidian Inter", "Default • Geometric"),
        ObsidianFontOption("sans_thin", "Zero Thin", "Ultra Minimal"),
        ObsidianFontOption("sans_light", "Aero Light", "Futuristic Clean"),
        ObsidianFontOption("sans_condensed", "Tactical Condensed", "HUD / Compact"),
        ObsidianFontOption("sans_condensed_light", "Stealth Narrow", "Cyber Tall"),
        ObsidianFontOption("sans_medium", "Studio Medium", "Crisp UI"),
        ObsidianFontOption("sans_black", "Monolith Heavy", "Bold Statement"),
        ObsidianFontOption("mono_terminal", "Terminal Mono", "Code / Matrix"),
        ObsidianFontOption("serif_editorial", "Editorial Serif", "Luxury"),
        ObsidianFontOption("small_caps_hud", "HUD Wide Caps", "Sci-Fi Cockpit")
    )

    private val bundledInter: FontFamily by lazy {
        FontFamily(
            Font(R.font.inter_regular, FontWeight.Thin),
            Font(R.font.inter_regular, FontWeight.Light),
            Font(R.font.inter_regular, FontWeight.Normal),
            Font(R.font.inter_regular, FontWeight.Medium),
            Font(R.font.inter_regular, FontWeight.SemiBold),
            Font(R.font.inter_regular, FontWeight.Bold)
        )
    }

    private var prefs: SharedPreferences? = null
    private val _settings = MutableStateFlow(FontSettings())
    val settings: StateFlow<FontSettings> = _settings.asStateFlow()

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
        _settings.value = FontSettings.fromJson(prefs?.getString(KEY_SETTINGS, null))
    }

    fun update(transform: (FontSettings) -> FontSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs?.edit()?.putString(KEY_SETTINGS, next.toJson())?.apply()
    }

    fun applyAndNotify() {
        prefs?.edit()?.putString(KEY_SETTINGS, _settings.value.toJson())?.apply()
        ObsidianStateBus.bumpRevision("Typography Applied \u2713")
    }

    fun resolveFontFamily(fontId: String): FontFamily = runCatching {
        when (fontId) {
            "inter_clean", "small_caps_hud" -> bundledInter
            "sans_thin" -> FontFamily(Typeface.create("sans-serif-thin", Typeface.NORMAL))
            "sans_light" -> FontFamily(Typeface.create("sans-serif-light", Typeface.NORMAL))
            "sans_condensed" -> FontFamily(Typeface.create("sans-serif-condensed", Typeface.NORMAL))
            "sans_condensed_light" -> FontFamily(Typeface.create("sans-serif-condensed-light", Typeface.NORMAL))
            "sans_medium" -> FontFamily(Typeface.create("sans-serif-medium", Typeface.NORMAL))
            "sans_black" -> FontFamily(Typeface.create("sans-serif-black", Typeface.NORMAL))
            "mono_terminal" -> FontFamily.Monospace
            "serif_editorial" -> FontFamily.Serif
            else -> bundledInter
        }
    }.getOrDefault(bundledInter)
}
