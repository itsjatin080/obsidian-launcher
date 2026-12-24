package com.obsidian.launcher.welcome

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

enum class WelcomeFont(val label: String) {
    INTER_CLEAN("Inter Clean"),
    SERIF_EDITORIAL("Serif Editorial"),
    MONOSPACE_TERMINAL("Monospace"),
    CONDENSED_BOLD("Condensed"),
    ULTRA_THIN_AIRY("Ultra Thin"),
    WIDE_TRACKED("Wide Tracked")
}

enum class WelcomeAnimation(val label: String) {
    TYPEWRITER_REVEAL("Typewriter"),
    RISE_FADE("Rise Fade"),
    LETTER_SPREAD("Letter Spread"),
    LINE_MASK_RISE("Baseline Mask"),
    CINETIC_WORD_CUT("Word Cut")
}

enum class WelcomeTrigger(val label: String) {
    ON_LAUNCHER_OPEN("On Open"),
    ON_EVERY_UNLOCK("On Unlock"),
    BOTH("Both")
}

data class WelcomeSpec(
    val enabled: Boolean = false,
    val welcomeText: String = "Welcome back",
    val subText: String = "",
    val font: WelcomeFont = WelcomeFont.INTER_CLEAN,
    val animation: WelcomeAnimation = WelcomeAnimation.RISE_FADE,
    val trigger: WelcomeTrigger = WelcomeTrigger.ON_LAUNCHER_OPEN,
    val durationMs: Long = 1300L,
    val fontSizeSp: Int = 28,
    val colorHex: String = "#F5F5F7"
) {
    fun toJson(): String = JSONObject().apply {
        put("enabled", enabled)
        put("welcomeText", welcomeText)
        put("subText", subText)
        put("font", font.name)
        put("animation", animation.name)
        put("trigger", trigger.name)
        put("durationMs", durationMs)
        put("fontSizeSp", fontSizeSp)
        put("colorHex", colorHex)
    }.toString()

    companion object {
        fun fromJson(raw: String?): WelcomeSpec {
            if (raw.isNullOrBlank()) return WelcomeSpec()
            return runCatching {
                val obj = JSONObject(raw)
                WelcomeSpec(
                    enabled = obj.optBoolean("enabled", false),
                    welcomeText = obj.optString("welcomeText", "Welcome back").take(40),
                    subText = obj.optString("subText", "").take(40),
                    font = runCatching { WelcomeFont.valueOf(obj.optString("font")) }
                        .getOrDefault(WelcomeFont.INTER_CLEAN),
                    animation = runCatching { WelcomeAnimation.valueOf(obj.optString("animation")) }
                        .getOrDefault(WelcomeAnimation.RISE_FADE),
                    trigger = runCatching { WelcomeTrigger.valueOf(obj.optString("trigger")) }
                        .getOrDefault(WelcomeTrigger.ON_LAUNCHER_OPEN),
                    durationMs = obj.optLong("durationMs", 1300L).coerceIn(800L, 2500L),
                    fontSizeSp = obj.optInt("fontSizeSp", 28).coerceIn(18, 44),
                    colorHex = obj.optString("colorHex", "#F5F5F7")
                )
            }.getOrElse { WelcomeSpec() }
        }
    }
}

object WelcomeSessionGate {
    @Volatile
    var hasShownThisProcess: Boolean = false
}

object WelcomeSettingsStore {
    private const val PREFS_NAME = "obsidian_welcome_prefs"
    private const val KEY_SPEC = "welcome_spec_json"

    private var prefs: SharedPreferences? = null
    private val _spec = MutableStateFlow(WelcomeSpec())
    val spec: StateFlow<WelcomeSpec> = _spec.asStateFlow()

    @Volatile
    private var lastUnlockTriggerMs: Long = 0L

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
        _spec.value = WelcomeSpec.fromJson(prefs?.getString(KEY_SPEC, null))
    }

    fun update(transform: (WelcomeSpec) -> WelcomeSpec) {
        val next = transform(_spec.value)
        _spec.value = next
        prefs?.edit()?.putString(KEY_SPEC, next.toJson())?.apply()
    }

    fun shouldFireUnlockDebounced(): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastUnlockTriggerMs < 1500L) return false
        lastUnlockTriggerMs = now
        return true
    }
}
