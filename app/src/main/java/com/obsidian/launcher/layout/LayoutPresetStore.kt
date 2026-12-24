package com.obsidian.launcher.layout

import android.content.Context
import android.content.SharedPreferences
import com.obsidian.launcher.clock.ClockPresetStore
import com.obsidian.launcher.wallpaper.WallpaperPresetStore
import com.obsidian.launcher.wallpaper.WallpaperTemplates
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

object LayoutPresetStore {
    private const val PREFS_NAME = "obsidian_layouts"
    private var prefs: SharedPreferences? = null

    private val _customLayouts = MutableStateFlow<List<LayoutSpec>>(emptyList())
    val customLayouts: StateFlow<List<LayoutSpec>> = _customLayouts.asStateFlow()

    private val _activeLayoutId = MutableStateFlow("lay_classic_glass")
    val activeLayoutId: StateFlow<String> = _activeLayoutId.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        _activeLayoutId.value = sp.getString("active_layout_id", "lay_classic_glass") ?: "lay_classic_glass"
        val raw = sp.getString("custom_layouts_json", null)
        if (raw != null) {
            runCatching {
                val arr = JSONArray(raw)
                _customLayouts.value = (0 until arr.length()).mapNotNull { i ->
                    LayoutSpec.fromJson(arr.getString(i))
                }
            }
        }
    }

    fun allLayouts(): List<LayoutSpec> = LayoutTemplates.ALL + _customLayouts.value

    fun getActiveLayout(): LayoutSpec =
        allLayouts().firstOrNull { it.id == _activeLayoutId.value } ?: LayoutTemplates.ALL[3]

    fun saveCustomLayout(spec: LayoutSpec) {
        val clean = spec.copy(isBuiltIn = false)
        val next = _customLayouts.value.filterNot { it.id == clean.id } + clean
        _customLayouts.value = next
        persist(next)
    }

    fun deleteCustomLayout(id: String) {
        if (LayoutTemplates.ALL.any { it.id == id }) return
        val next = _customLayouts.value.filterNot { it.id == id }
        _customLayouts.value = next
        persist(next)
    }

    fun applyLayout(context: Context, spec: LayoutSpec, autoMatchAssets: Boolean) {
        if (!spec.isBuiltIn) saveCustomLayout(spec)
        _activeLayoutId.value = spec.id
        prefs?.edit()?.putString("active_layout_id", spec.id)?.apply()
        if (autoMatchAssets) {
            ClockPresetStore.setHomeClock(spec.linkedClockId)
            val wp = WallpaperTemplates.ALL.firstOrNull { it.id == spec.linkedWallpaperId }
            if (wp != null) {
                WallpaperPresetStore.applyToHome(context, wp)
            }
        }
    }

    private fun persist(list: List<LayoutSpec>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs?.edit()?.putString("custom_layouts_json", arr.toString())?.apply()
    }
}
