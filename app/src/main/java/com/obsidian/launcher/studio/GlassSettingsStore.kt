package com.obsidian.launcher.studio

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import com.obsidian.launcher.layout.GlassStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

@Immutable
data class GlassSettings(
    val glassStyle: GlassStyle = GlassStyle.CRYSTAL_CLEAR,
    val surfaceAlpha: Float = 0.12f,
    val borderAlpha: Float = 0.55f,
    val cornerRadiusDp: Float = 22f,
    val shimmerEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true
) {
    fun toJson(): String = JSONObject().apply {
        put("glassStyle", glassStyle.name)
        put("surfaceAlpha", surfaceAlpha.toDouble())
        put("borderAlpha", borderAlpha.toDouble())
        put("cornerRadiusDp", cornerRadiusDp.toDouble())
        put("shimmerEnabled", shimmerEnabled)
        put("hapticsEnabled", hapticsEnabled)
    }.toString()

    companion object {
        fun fromJson(raw: String): GlassSettings? = runCatching {
            val obj = JSONObject(raw)
            GlassSettings(
                glassStyle = runCatching { GlassStyle.valueOf(obj.optString("glassStyle")) }.getOrDefault(GlassStyle.CRYSTAL_CLEAR),
                surfaceAlpha = obj.optDouble("surfaceAlpha", 0.12).toFloat().coerceIn(0.06f, 0.28f),
                borderAlpha = obj.optDouble("borderAlpha", 0.55).toFloat().coerceIn(0.20f, 0.90f),
                cornerRadiusDp = obj.optDouble("cornerRadiusDp", 22.0).toFloat().coerceIn(12f, 32f),
                shimmerEnabled = obj.optBoolean("shimmerEnabled", true),
                hapticsEnabled = obj.optBoolean("hapticsEnabled", true)
            )
        }.getOrNull()
    }
}

object GlassSettingsStore {
    private const val PREFS_NAME = "obsidian_glass_settings"
    private var prefs: SharedPreferences? = null

    private val _settings = MutableStateFlow(GlassSettings())
    val settings: StateFlow<GlassSettings> = _settings.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        sp.getString("glass_json", null)?.let { raw ->
            GlassSettings.fromJson(raw)?.let { _settings.value = it }
        }
    }

    fun update(transform: (GlassSettings) -> GlassSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs?.edit()?.putString("glass_json", next.toJson())?.apply()
    }
}
