package com.obsidian.launcher.services

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

enum class DialSide { RIGHT, LEFT }

data class ObsidianSettings(
    val dialSide: DialSide = DialSide.RIGHT,
    val dialHoldSeconds: Int = 5,
    val edgeTriggerFraction: Float = 0.78f,
    val oledChargingEnabled: Boolean = true
)

object ObsidianSettingsRepository {
    private const val PREFS_NAME = "obsidian_system_settings"
    private var prefs: SharedPreferences? = null

    private val _settings = MutableStateFlow(ObsidianSettings())
    val settings: StateFlow<ObsidianSettings> = _settings.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        _settings.value = ObsidianSettings(
            dialSide = if (sp.getString("dial_side", "RIGHT") == "LEFT") DialSide.LEFT else DialSide.RIGHT,
            dialHoldSeconds = sp.getInt("dial_hold_sec", 5).coerceIn(3, 8),
            edgeTriggerFraction = sp.getFloat("edge_fraction", 0.78f).coerceIn(0.2f, 0.9f),
            oledChargingEnabled = sp.getBoolean("oled_charging", true)
        )
    }

    fun setDialSide(side: DialSide) {
        _settings.value = _settings.value.copy(dialSide = side)
        prefs?.edit()?.putString("dial_side", side.name)?.apply()
    }

    fun setDialHoldSeconds(seconds: Int) {
        _settings.value = _settings.value.copy(dialHoldSeconds = seconds)
        prefs?.edit()?.putInt("dial_hold_sec", seconds)?.apply()
    }

    fun setEdgeTriggerFraction(fraction: Float) {
        val clamped = fraction.coerceIn(0.2f, 0.9f)
        _settings.value = _settings.value.copy(edgeTriggerFraction = clamped)
        prefs?.edit()?.putFloat("edge_fraction", clamped)?.apply()
    }

    fun setOledChargingEnabled(enabled: Boolean) {
        _settings.value = _settings.value.copy(oledChargingEnabled = enabled)
        prefs?.edit()?.putBoolean("oled_charging", enabled)?.apply()
    }

    fun exportConfigToUri(context: Context, uri: Uri): Boolean = runCatching {
        val s = _settings.value
        val root = JSONObject().apply {
            put("dialSide", s.dialSide.name)
            put("dialHoldSeconds", s.dialHoldSeconds)
            put("edgeTriggerFraction", s.edgeTriggerFraction.toDouble())
            put("oledChargingEnabled", s.oledChargingEnabled)
            put("lockedPackages", JSONArray(AppLockRepository.lockedPackages.value.toList()))
            put("hiddenPackages", JSONArray(AppLockRepository.hiddenPackages.value.toList()))
            put("homeShortcuts", JSONArray(FolderRepository.homeShortcuts.value))
        }
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(root.toString(2).toByteArray())
        }
        true
    }.getOrDefault(false)

    fun importConfigFromUri(context: Context, uri: Uri): Boolean = runCatching {
        val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: return false
        val root = JSONObject(text)
        setDialSide(if (root.optString("dialSide") == "LEFT") DialSide.LEFT else DialSide.RIGHT)
        setDialHoldSeconds(root.optInt("dialHoldSeconds", 5))
        setEdgeTriggerFraction(root.optDouble("edgeTriggerFraction", 0.78).toFloat())
        setOledChargingEnabled(root.optBoolean("oledChargingEnabled", true))
        true
    }.getOrDefault(false)
}
