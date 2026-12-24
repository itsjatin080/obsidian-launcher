package com.obsidian.launcher.wallpaper

import android.content.Context
import android.content.SharedPreferences
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.obsidian.launcher.studio.ObsidianStateBus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.io.File

object WallpaperPresetStore {
    private const val PREFS_NAME = "obsidian_wallpapers"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var prefs: SharedPreferences? = null

    private val _customWallpapers = MutableStateFlow<List<WallpaperSpec>>(emptyList())
    val customWallpapers: StateFlow<List<WallpaperSpec>> = _customWallpapers.asStateFlow()

    private val _activeWallpaperId = MutableStateFlow("wp_obsidian_pure")
    val activeWallpaperId: StateFlow<String> = _activeWallpaperId.asStateFlow()

    private val _activeWallpaperBitmap = MutableStateFlow<ImageBitmap?>(null)
    val activeWallpaperBitmap: StateFlow<ImageBitmap?> = _activeWallpaperBitmap.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val appCtx = context.applicationContext
        val sp = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        _activeWallpaperId.value = sp.getString("active_wallpaper_id", "wp_obsidian_pure") ?: "wp_obsidian_pure"

        val raw = sp.getString("custom_wallpapers_json", null)
        if (raw != null) {
            runCatching {
                val arr = JSONArray(raw)
                _customWallpapers.value = (0 until arr.length()).mapNotNull { i ->
                    WallpaperSpec.fromJson(arr.getString(i))
                }
            }
        }

        scope.launch {
            val file = File(appCtx.filesDir, "obsidian_active_wallpaper.png")
            if (file.exists()) {
                runCatching {
                    BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                }.getOrNull()?.let { _activeWallpaperBitmap.value = it }
            }
        }
    }

    fun saveCustomWallpaper(spec: WallpaperSpec) {
        val clean = spec.copy(isBuiltIn = false)
        val next = _customWallpapers.value.filterNot { it.id == clean.id } + clean
        _customWallpapers.value = next
        persist(next)
    }

    fun deleteCustomWallpaper(id: String) {
        if (WallpaperTemplates.ALL.any { it.id == id }) return
        val next = _customWallpapers.value.filterNot { it.id == id }
        _customWallpapers.value = next
        persist(next)
    }

    fun applyToHome(context: Context, spec: WallpaperSpec) {
        if (!spec.isBuiltIn) saveCustomWallpaper(spec)
        _activeWallpaperId.value = spec.id
        prefs?.edit()?.putString("active_wallpaper_id", spec.id)?.apply()
        ObsidianStateBus.bumpRevision("Wallpaper Applied \u2713")
        scope.launch {
            val file = WallpaperGenerator.saveActiveWallpaper(context, spec)
            if (file != null && file.exists()) {
                runCatching {
                    BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                }.getOrNull()?.let { _activeWallpaperBitmap.value = it }
            }
        }
    }

    fun applyToPhoneSystem(context: Context, spec: WallpaperSpec) {
        scope.launch {
            WallpaperGenerator.applyToSystemWallpaper(context, spec)
        }
    }

    private fun persist(list: List<WallpaperSpec>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs?.edit()?.putString("custom_wallpapers_json", arr.toString())?.apply()
    }
}
