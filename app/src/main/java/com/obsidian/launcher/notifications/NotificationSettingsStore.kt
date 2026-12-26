package com.obsidian.launcher.notifications

import android.content.Context
import android.content.SharedPreferences
import com.obsidian.launcher.studio.ObsidianStateBus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

enum class NotifVisualStyle(val label: String) {
    COMPACT_PILL("Compact Pill"),
    GLASS_CARD("Glass Card"),
    SOLID_OLED("Solid OLED"),
    HAIRLINE_OUTLINE("Hairline Outline"),
    EDGE_ACCENT("Edge Accent"),
    DOT_MATRIX("Dot Matrix"),
    STACKED_DECK("Stacked Deck"),
    TEXT_MINIMAL("Text Minimal")
}

enum class NotifAnimStyle(val label: String) {
    SLIDE_DOWN("Slide Down"),
    SPRING_POP("Spring Pop"),
    FADE_EXPAND("Fade Expand"),
    EDGE_WIPE("Edge Wipe"),
    MORPH_DROP("Morph Drop"),
    INSTANT_0MS("Instant 0ms")
}

enum class NotifAppRule(val label: String) {
    ALLOW("Allow"),
    ISLAND_ONLY("Island"),
    DIGEST_BATCH("Digest"),
    MASK_PRIVATE("Mask"),
    MUTE_IGNORE("Mute")
}

enum class NotifPrivacyMode(val label: String) {
    SHOW_ALL("Show All"),
    HIDE_TEXT_ONLY("Hide Message"),
    HIDE_SENDER_AND_TEXT("Hide Sender & Message")
}

data class NotificationSettings(
    val enabled: Boolean = false,
    val visualStyle: NotifVisualStyle = NotifVisualStyle.COMPACT_PILL,
    val animStyle: NotifAnimStyle = NotifAnimStyle.SPRING_POP,
    val privacyMode: NotifPrivacyMode = NotifPrivacyMode.SHOW_ALL,
    val requireOwnerGateToReveal: Boolean = false,
    val islandDurationMs: Long = 3500L,
    val islandTopOffsetDp: Int = 12,
    val showAppIconMonochrome: Boolean = true,
    val digestEnabled: Boolean = false,
    val historyEnabled: Boolean = false,
    val historyRetentionDays: Int = 7,
    val perAppRulesJson: String = "{}",
    val keywordsHighlightJson: String = "[\"OTP\",\"urgent\",\"call\"]"
) {
    fun parsedAppRules(): Map<String, NotifAppRule> = runCatching {
        val obj = JSONObject(perAppRulesJson)
        val map = mutableMapOf<String, NotifAppRule>()
        obj.keys().forEach { pkg ->
            val rule = runCatching { NotifAppRule.valueOf(obj.optString(pkg)) }.getOrNull()
            if (rule != null) map[pkg] = rule
        }
        map
    }.getOrElse { emptyMap() }

    fun ruleFor(packageName: String): NotifAppRule {
        return parsedAppRules()[packageName] ?: NotifAppRule.ALLOW
    }

    fun toJson(): String = JSONObject().apply {
        put("enabled", enabled)
        put("visualStyle", visualStyle.name)
        put("privacyMode", privacyMode.name)
        put("requireOwnerGateToReveal", requireOwnerGateToReveal)
        put("islandDurationMs", islandDurationMs)
        put("islandTopOffsetDp", islandTopOffsetDp)
        put("showAppIconMonochrome", showAppIconMonochrome)
        put("digestEnabled", digestEnabled)
        put("historyEnabled", historyEnabled)
        put("historyRetentionDays", historyRetentionDays)
        put("perAppRulesJson", perAppRulesJson)
        put("keywordsHighlightJson", keywordsHighlightJson)
    }.toString()

    companion object {
        fun fromJson(raw: String?): NotificationSettings {
            if (raw.isNullOrBlank()) return NotificationSettings()
            return runCatching {
                val obj = JSONObject(raw)
                NotificationSettings(
                    enabled = obj.optBoolean("enabled", false),
                    visualStyle = runCatching { NotifVisualStyle.valueOf(obj.optString("visualStyle")) }
                        .getOrDefault(NotifVisualStyle.COMPACT_PILL),
                    privacyMode = runCatching { NotifPrivacyMode.valueOf(obj.optString("privacyMode")) }
                        .getOrDefault(NotifPrivacyMode.SHOW_ALL),
                    requireOwnerGateToReveal = obj.optBoolean("requireOwnerGateToReveal", false),
                    islandDurationMs = obj.optLong("islandDurationMs", 3500L).coerceIn(1500L, 8000L),
                    islandTopOffsetDp = obj.optInt("islandTopOffsetDp", 12).coerceIn(0, 48),
                    showAppIconMonochrome = obj.optBoolean("showAppIconMonochrome", true),
                    digestEnabled = obj.optBoolean("digestEnabled", false),
                    historyEnabled = obj.optBoolean("historyEnabled", false),
                    historyRetentionDays = obj.optInt("historyRetentionDays", 7).coerceIn(1, 30),
                    perAppRulesJson = obj.optString("perAppRulesJson", "{}"),
                    keywordsHighlightJson = obj.optString("keywordsHighlightJson", "[\"OTP\",\"urgent\",\"call\"]")
                )
            }.getOrElse { NotificationSettings() }
        }

        fun encodeAppRules(map: Map<String, NotifAppRule>): String {
            val obj = JSONObject()
            map.forEach { (k, v) -> obj.put(k, v.name) }
            return obj.toString()
        }
    }
}

object NotificationSettingsStore {
    private const val PREFS_NAME = "obsidian_notif_studio_prefs"
    private const val KEY_SETTINGS = "notif_studio_settings_json"

    private var prefs: SharedPreferences? = null
    private val _settings = MutableStateFlow(NotificationSettings())
    val settings: StateFlow<NotificationSettings> = _settings.asStateFlow()

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
        val raw = prefs?.getString(KEY_SETTINGS, null)
        _settings.value = NotificationSettings.fromJson(raw)
    }

    fun update(transform: (NotificationSettings) -> NotificationSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs?.edit()?.putString(KEY_SETTINGS, next.toJson())?.apply()
    }

    fun applyAndNotify() {
        prefs?.edit()?.putString(KEY_SETTINGS, _settings.value.toJson())?.apply()
        ObsidianStateBus.bumpRevision("Notifications Applied \u2713")
    }

    fun setAppRule(packageName: String, rule: NotifAppRule) {
        update { cur ->
            val map = cur.parsedAppRules().toMutableMap()
            if (rule == NotifAppRule.ALLOW) {
                map.remove(packageName)
            } else {
                map[packageName] = rule
            }
            cur.copy(perAppRulesJson = NotificationSettings.encodeAppRules(map))
        }
    }
}
