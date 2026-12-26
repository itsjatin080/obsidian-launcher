package com.obsidian.launcher.wallpaper

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.obsidian.launcher.studio.ObsidianStateBus
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray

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

    fun applyAssetWallpaper(context: Context, assetPath: String, onDone: () -> Unit = {}) {
        _activeWallpaperId.value = assetPath
        prefs?.edit()?.putString("active_wallpaper_id", assetPath)?.apply()
        scope.launch {
            runCatching {
                val bmp = context.assets.open(assetPath).use { BitmapFactory.decodeStream(it) }
                if (bmp != null) {
                    val outFile = File(context.filesDir, "obsidian_user_wallpaper.jpg")
                    FileOutputStream(outFile).use { fos ->
                        bmp.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                    }
                    _activeWallpaperBitmap.value = bmp.asImageBitmap()
                    ObsidianStateBus.bumpRevision("Wallpaper Applied \u2713")
                    onDone()
                }
            }
        }
    }

    fun applyGalleryPhoto(context: Context, uri: Uri) {
        _activeWallpaperId.value = "wp_user_photo"
        prefs?.edit()?.putString("active_wallpaper_id", "wp_user_photo")?.apply()
        scope.launch {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while ((bounds.outWidth / sample) > 1080 || (bounds.outHeight / sample) > 2400) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                val decoded = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                }
                if (decoded != null) {
                    val orientation = context.contentResolver.openInputStream(uri)?.use {
                        ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                    } ?: ExifInterface.ORIENTATION_NORMAL
                    val deg = when (orientation) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                    val bmp = if (deg != 0f) {
                        val m = Matrix().apply { postRotate(deg) }
                        Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, m, true).also {
                            if (it !== decoded && !decoded.isRecycled) decoded.recycle()
                        }
                    } else decoded
                    val outFile = File(context.filesDir, "obsidian_user_wallpaper.jpg")
                    FileOutputStream(outFile).use { fos ->
                        bmp.compress(Bitmap.CompressFormat.JPEG, 90, fos)
                    }
                    _activeWallpaperBitmap.value = bmp.asImageBitmap()
                    ObsidianStateBus.bumpRevision("Gallery Wallpaper Applied \u2713")
                }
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
