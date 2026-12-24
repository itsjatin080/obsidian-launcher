package com.obsidian.launcher.studio

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import com.obsidian.launcher.clock.ClockPresetStore
import com.obsidian.launcher.clock.ClockSpec
import com.obsidian.launcher.layout.LayoutPresetStore
import com.obsidian.launcher.layout.LayoutSpec
import com.obsidian.launcher.wallpaper.WallpaperPresetStore
import com.obsidian.launcher.wallpaper.WallpaperTemplates
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class StudioBundle(
    val id: String,
    val name: String,
    val createdAt: Long,
    val layoutSpecJson: String,
    val clockSpecJson: String,
    val wallpaperSpecJson: String,
    val glassSettingsJson: String
) {
    fun toJson(): String = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("createdAt", createdAt)
        put("layout", layoutSpecJson)
        put("clock", clockSpecJson)
        put("wallpaper", wallpaperSpecJson)
        put("glass", glassSettingsJson)
    }.toString()

    companion object {
        fun fromJson(raw: String): StudioBundle? = runCatching {
            val obj = JSONObject(raw)
            StudioBundle(
                id = obj.getString("id"),
                name = obj.optString("name", "My Setup"),
                createdAt = obj.optLong("createdAt", 0L),
                layoutSpecJson = obj.getString("layout"),
                clockSpecJson = obj.getString("clock"),
                wallpaperSpecJson = obj.getString("wallpaper"),
                glassSettingsJson = obj.getString("glass")
            )
        }.getOrNull()
    }
}

object StudioProfileStore {
    private const val PREFS_NAME = "obsidian_studio_bundles"
    private var prefs: SharedPreferences? = null

    private val _bundles = MutableStateFlow<List<StudioBundle>>(emptyList())
    val bundles: StateFlow<List<StudioBundle>> = _bundles.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        val raw = sp.getString("bundles_json", null) ?: return
        runCatching {
            val arr = JSONArray(raw)
            _bundles.value = (0 until arr.length()).mapNotNull { i ->
                StudioBundle.fromJson(arr.getString(i))
            }
        }
    }

    fun saveCurrentAsSetup(name: String) {
        val wpId = WallpaperPresetStore.activeWallpaperId.value
        val wp = (WallpaperTemplates.ALL + WallpaperPresetStore.customWallpapers.value)
            .firstOrNull { it.id == wpId } ?: WallpaperTemplates.ALL.first()
        val bundle = StudioBundle(
            id = "bnd_${System.currentTimeMillis()}",
            name = name.trim().ifEmpty { "Setup ${_bundles.value.size + 1}" },
            createdAt = System.currentTimeMillis(),
            layoutSpecJson = LayoutPresetStore.getActiveLayout().toJson(),
            clockSpecJson = ClockPresetStore.getHomeClock().toJson(),
            wallpaperSpecJson = wp.toJson(),
            glassSettingsJson = GlassSettingsStore.settings.value.toJson()
        )
        val next = _bundles.value + bundle
        _bundles.value = next
        persist(next)
    }

    fun applySetup(context: Context, id: String) {
        val b = _bundles.value.firstOrNull { it.id == id } ?: return
        LayoutSpec.fromJson(b.layoutSpecJson)?.let { LayoutPresetStore.applyLayout(context, it, false) }
        ClockSpec.fromJson(b.clockSpecJson)?.let {
            ClockPresetStore.saveCustomClock(it)
            ClockPresetStore.setHomeClock(it.id)
        }
        com.obsidian.launcher.wallpaper.WallpaperSpec.fromJson(b.wallpaperSpecJson)?.let {
            WallpaperPresetStore.applyToHome(context, it)
        }
        GlassSettings.fromJson(b.glassSettingsJson)?.let { gs ->
            GlassSettingsStore.update { gs }
        }
    }

    fun deleteSetup(id: String) {
        val next = _bundles.value.filterNot { it.id == id }
        _bundles.value = next
        persist(next)
    }

    private fun persist(list: List<StudioBundle>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs?.edit()?.putString("bundles_json", arr.toString())?.apply()
    }
}
