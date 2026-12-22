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
enum class ClockStyle { STACKED, CENTERED, COMPACT }
enum class DoubleTapAction { LOCK, SEARCH, NONE }

data class ObsidianSettings(
    val dialSide: DialSide = DialSide.RIGHT,
    val dialHoldSeconds: Int = 5,
    val edgeTriggerFraction: Float = 0.78f,
    val oledChargingEnabled: Boolean = true,
    val clockStyle: ClockStyle = ClockStyle.CENTERED,
    val glassAlpha: Float = 0.78f,
    val borderIntensity: Float = 0.55f,
    val dimOverlay: Float = 0f,
    val routineChargerStandby: Boolean = true,
    val routineBluetoothMusic: Boolean = false,
    val routineNightWindDown: Boolean = false,
    val doubleTapAction: DoubleTapAction = DoubleTapAction.LOCK,
    val shakeToTorchEnabled: Boolean = false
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
            oledChargingEnabled = sp.getBoolean("oled_charging", true),
            clockStyle = runCatching {
                ClockStyle.valueOf(sp.getString("clock_style", "CENTERED") ?: "CENTERED")
            }.getOrDefault(ClockStyle.CENTERED),
            glassAlpha = sp.getFloat("glass_alpha", 0.78f).coerceIn(0.4f, 0.95f),
            borderIntensity = sp.getFloat("border_intensity", 0.55f).coerceIn(0.2f, 1.0f),
            dimOverlay = sp.getFloat("dim_overlay", 0f).coerceIn(0f, 0.8f),
            routineChargerStandby = sp.getBoolean("routine_charger", true),
            routineBluetoothMusic = sp.getBoolean("routine_bt", false),
            routineNightWindDown = sp.getBoolean("routine_night", false),
            doubleTapAction = runCatching {
                DoubleTapAction.valueOf(sp.getString("double_tap", "LOCK") ?: "LOCK")
            }.getOrDefault(DoubleTapAction.LOCK),
            shakeToTorchEnabled = sp.getBoolean("shake_torch", false)
        )
    }

    fun setDoubleTapAction(action: DoubleTapAction) {
        _settings.value = _settings.value.copy(doubleTapAction = action)
        prefs?.edit()?.putString("double_tap", action.name)?.apply()
    }

    fun setShakeToTorchEnabled(enabled: Boolean) {
        _settings.value = _settings.value.copy(shakeToTorchEnabled = enabled)
        prefs?.edit()?.putBoolean("shake_torch", enabled)?.apply()
    }

    fun setClockStyle(style: ClockStyle) {
        _settings.value = _settings.value.copy(clockStyle = style)
        prefs?.edit()?.putString("clock_style", style.name)?.apply()
    }

    fun setGlassAlpha(alpha: Float) {
        val v = alpha.coerceIn(0.4f, 0.95f)
        _settings.value = _settings.value.copy(glassAlpha = v)
        prefs?.edit()?.putFloat("glass_alpha", v)?.apply()
    }

    fun setBorderIntensity(intensity: Float) {
        val v = intensity.coerceIn(0.2f, 1.0f)
        _settings.value = _settings.value.copy(borderIntensity = v)
        prefs?.edit()?.putFloat("border_intensity", v)?.apply()
    }

    fun setDimOverlay(dim: Float) {
        val v = dim.coerceIn(0f, 0.8f)
        _settings.value = _settings.value.copy(dimOverlay = v)
        prefs?.edit()?.putFloat("dim_overlay", v)?.apply()
    }

    fun setRoutineChargerStandby(enabled: Boolean) {
        _settings.value = _settings.value.copy(routineChargerStandby = enabled)
        prefs?.edit()?.putBoolean("routine_charger", enabled)?.apply()
    }

    fun setRoutineBluetoothMusic(enabled: Boolean) {
        _settings.value = _settings.value.copy(routineBluetoothMusic = enabled)
        prefs?.edit()?.putBoolean("routine_bt", enabled)?.apply()
    }

    fun setRoutineNightWindDown(enabled: Boolean) {
        _settings.value = _settings.value.copy(routineNightWindDown = enabled)
        prefs?.edit()?.putBoolean("routine_night", enabled)?.apply()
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
