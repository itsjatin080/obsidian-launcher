package com.obsidian.launcher.services

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PrivacySensorSettings(
    val notificationMasking: Boolean = false,
    val clipboardAutoClear: Boolean = false,
    val pocketGuard: Boolean = false,
    val flipToDnd: Boolean = false,
    val chargingLimitPct: Int = 0, // 0 = off, 80, 100
    val fineVolumeStep: Int = 5    // 1 or 5
)

object PrivacySettingsRepository {
    private const val PREFS_NAME = "obsidian_privacy_sensor"
    private var prefs: SharedPreferences? = null

    private val _state = MutableStateFlow(PrivacySensorSettings())
    val state: StateFlow<PrivacySensorSettings> = _state.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        _state.value = PrivacySensorSettings(
            notificationMasking = sp.getBoolean("notif_mask", false),
            clipboardAutoClear = sp.getBoolean("clip_clear", false),
            pocketGuard = sp.getBoolean("pocket_guard", false),
            flipToDnd = sp.getBoolean("flip_dnd", false),
            chargingLimitPct = sp.getInt("charge_limit", 0),
            fineVolumeStep = sp.getInt("fine_vol", 5)
        )
    }

    fun setNotificationMasking(enabled: Boolean) {
        _state.value = _state.value.copy(notificationMasking = enabled)
        prefs?.edit()?.putBoolean("notif_mask", enabled)?.apply()
    }

    fun setClipboardAutoClear(enabled: Boolean) {
        _state.value = _state.value.copy(clipboardAutoClear = enabled)
        prefs?.edit()?.putBoolean("clip_clear", enabled)?.apply()
    }

    fun setPocketGuard(enabled: Boolean) {
        _state.value = _state.value.copy(pocketGuard = enabled)
        prefs?.edit()?.putBoolean("pocket_guard", enabled)?.apply()
    }

    fun setFlipToDnd(enabled: Boolean) {
        _state.value = _state.value.copy(flipToDnd = enabled)
        prefs?.edit()?.putBoolean("flip_dnd", enabled)?.apply()
    }

    fun cycleChargingLimit() {
        val next = when (_state.value.chargingLimitPct) {
            0 -> 80
            80 -> 100
            else -> 0
        }
        _state.value = _state.value.copy(chargingLimitPct = next)
        prefs?.edit()?.putInt("charge_limit", next)?.apply()
    }

    fun toggleFineVolumeStep() {
        val next = if (_state.value.fineVolumeStep == 5) 1 else 5
        _state.value = _state.value.copy(fineVolumeStep = next)
        prefs?.edit()?.putInt("fine_vol", next)?.apply()
    }
}
