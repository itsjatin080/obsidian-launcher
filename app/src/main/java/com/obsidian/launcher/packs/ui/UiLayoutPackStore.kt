package com.obsidian.launcher.packs.ui

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object UiLayoutPackStore {
    private const val PREFS_NAME = "obsidian_ui_pack_105"
    private const val KEY_ACTIVE = "active_ui_layout_id"
    private var prefs: SharedPreferences? = null

    private val _activeLayout = MutableStateFlow(UiLayoutCatalog105.ALL.first())
    val activeLayout: StateFlow<UiLayoutPreset> = _activeLayout.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        val savedId = sp.getString(KEY_ACTIVE, null)
        if (savedId != null) {
            UiLayoutCatalog105.ALL.firstOrNull { it.id == savedId }?.let { _activeLayout.value = it }
        }
    }

    fun apply(preset: UiLayoutPreset) {
        _activeLayout.value = preset
        prefs?.edit()?.putString(KEY_ACTIVE, preset.id)?.apply()
    }

    fun reset() {
        apply(UiLayoutCatalog105.ALL.first())
    }
}
