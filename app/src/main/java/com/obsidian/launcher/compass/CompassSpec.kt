package com.obsidian.launcher.compass

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

enum class CompassStyle(val label: String) {
    MICRO_CORNER_NEEDLE("Micro Corner"),
    DEGREE_RING("Degree Ring"),
    TACTICAL_CROSSHAIR("Crosshair"),
    CARDINAL_STRIP("Cardinal Strip"),
    MINIMAL_ARROW("Minimal Arrow"),
    GLASS_DIAL("Glass Dial"),
    RADAR_TICK("Radar Tick"),
    FULL_COMPASS_CARD("Full Dial")
}

data class CompassSpec(
    val id: String = "cmp_micro_corner",
    val name: String = "Micro Corner Needle",
    val style: CompassStyle = CompassStyle.MICRO_CORNER_NEEDLE,
    val sizeDp: Int = 34,
    val showDirectionBeside: Boolean = true,
    val showDegrees: Boolean = false,
    val showCardinalLabels: Boolean = true,
    val showTicks: Boolean = true,
    val showGlassRing: Boolean = true,
    val smoothNeedle: Boolean = true,
    val needleAccentHex: String = "#F5F5F7",
    val enabled: Boolean = true
) {
    fun toJson(): String = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("style", style.name)
        put("sizeDp", sizeDp)
        put("showDirectionBeside", showDirectionBeside)
        put("showDegrees", showDegrees)
        put("showCardinalLabels", showCardinalLabels)
        put("showTicks", showTicks)
        put("showGlassRing", showGlassRing)
        put("smoothNeedle", smoothNeedle)
        put("needleAccentHex", needleAccentHex)
        put("enabled", enabled)
    }.toString()

    companion object {
        fun fromJson(raw: String?): CompassSpec {
            if (raw.isNullOrBlank()) return CompassSpec()
            return runCatching {
                val obj = JSONObject(raw)
                CompassSpec(
                    id = obj.optString("id", "cmp_micro_corner"),
                    name = obj.optString("name", "Micro Corner Needle"),
                    style = runCatching { CompassStyle.valueOf(obj.optString("style")) }
                        .getOrDefault(CompassStyle.MICRO_CORNER_NEEDLE),
                    sizeDp = obj.optInt("sizeDp", 34).coerceIn(24, 140),
                    showDirectionBeside = obj.optBoolean("showDirectionBeside", true),
                    showDegrees = obj.optBoolean("showDegrees", false),
                    showCardinalLabels = obj.optBoolean("showCardinalLabels", true),
                    showTicks = obj.optBoolean("showTicks", true),
                    showGlassRing = obj.optBoolean("showGlassRing", true),
                    smoothNeedle = obj.optBoolean("smoothNeedle", true),
                    needleAccentHex = obj.optString("needleAccentHex", "#F5F5F7"),
                    enabled = obj.optBoolean("enabled", true)
                )
            }.getOrElse { CompassSpec() }
        }
    }
}

object CompassPresetStore {
    private const val PREFS_NAME = "obsidian_compass_prefs"
    private const val KEY_SPEC = "active_compass_spec"

    private var prefs: SharedPreferences? = null
    private val _activeSpec = MutableStateFlow(CompassSpec())
    val activeSpec: StateFlow<CompassSpec> = _activeSpec.asStateFlow()

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
        _activeSpec.value = CompassSpec.fromJson(prefs?.getString(KEY_SPEC, null))
    }

    fun update(transform: (CompassSpec) -> CompassSpec) {
        val next = transform(_activeSpec.value)
        _activeSpec.value = next
        prefs?.edit()?.putString(KEY_SPEC, next.toJson())?.apply()
    }

    fun applyTemplate(template: CompassSpec) {
        val next = template.copy(enabled = _activeSpec.value.enabled)
        _activeSpec.value = next
        prefs?.edit()?.putString(KEY_SPEC, next.toJson())?.apply()
    }
}
