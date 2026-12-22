package com.obsidian.launcher.services

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object NotificationFilterRepository {
    private const val PREFS_NAME = "obsidian_notif_filter"
    private var prefs: SharedPreferences? = null

    private val _vipPackages = MutableStateFlow<Set<String>>(emptySet())
    val vipPackages: StateFlow<Set<String>> = _vipPackages.asStateFlow()

    private val _quietPackages = MutableStateFlow<Set<String>>(emptySet())
    val quietPackages: StateFlow<Set<String>> = _quietPackages.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        _vipPackages.value = sp.getStringSet("vip_pkgs", emptySet())?.toSet() ?: emptySet()
        _quietPackages.value = sp.getStringSet("quiet_pkgs", emptySet())?.toSet() ?: emptySet()
    }

    fun isQuiet(packageName: String): Boolean = packageName in _quietPackages.value

    fun toggleQuiet(packageName: String) {
        val next = _quietPackages.value.toMutableSet()
        if (!next.add(packageName)) next.remove(packageName)
        _quietPackages.value = next
        prefs?.edit()?.putStringSet("quiet_pkgs", next)?.apply()
    }

    fun toggleVip(packageName: String) {
        val next = _vipPackages.value.toMutableSet()
        if (!next.add(packageName)) next.remove(packageName)
        _vipPackages.value = next
        prefs?.edit()?.putStringSet("vip_pkgs", next)?.apply()
    }
}
