package com.obsidian.launcher.services

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class FocusState(
    val isActive: Boolean = false,
    val endTimeMs: Long = 0L,
    val blockedPackages: Set<String> = emptySet()
)

object FocusRepository {
    private const val PREFS_NAME = "obsidian_focus"
    private var prefs: SharedPreferences? = null

    private val _state = MutableStateFlow(FocusState())
    val state: StateFlow<FocusState> = _state.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        val blocked = sp.getStringSet("blocked_pkgs", emptySet())?.toSet() ?: emptySet()
        val endMs = sp.getLong("end_ms", 0L)
        val active = endMs > System.currentTimeMillis()
        _state.value = FocusState(isActive = active, endTimeMs = endMs, blockedPackages = blocked)
    }

    fun toggleBlockedApp(packageName: String) {
        val next = _state.value.blockedPackages.toMutableSet()
        if (!next.add(packageName)) next.remove(packageName)
        _state.value = _state.value.copy(blockedPackages = next)
        prefs?.edit()?.putStringSet("blocked_pkgs", next)?.apply()
    }

    fun startFocus(minutes: Int) {
        val endMs = System.currentTimeMillis() + minutes * 60_000L
        _state.value = _state.value.copy(isActive = true, endTimeMs = endMs)
        prefs?.edit()?.putLong("end_ms", endMs)?.apply()
    }

    fun stopFocus() {
        _state.value = _state.value.copy(isActive = false, endTimeMs = 0L)
        prefs?.edit()?.putLong("end_ms", 0L)?.apply()
    }

    fun isAppBlocked(packageName: String): Boolean {
        val s = _state.value
        if (!s.isActive) return false
        if (System.currentTimeMillis() >= s.endTimeMs) {
            stopFocus()
            return false
        }
        return packageName in s.blockedPackages
    }
}
