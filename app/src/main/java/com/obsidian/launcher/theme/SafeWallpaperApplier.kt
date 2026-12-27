package com.obsidian.launcher.theme

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.math.max

sealed class WallpaperApplyResult {
    data class Success(val wallpaperId: Int, val palette: ExtractedWallpaperPalette) : WallpaperApplyResult()
    data class Failure(val reason: String) : WallpaperApplyResult()
}

enum class WallpaperTarget { HOME, LOCK, BOTH }

object SafeWallpaperApplier {

    /**
     * Decodes a WebP/JPG/PNG asset off the main thread, applies it safely via WallpaperManager,
     * and extracts the Palette from the same in-memory Bitmap for instant live theme switching.
     */
    suspend fun applyFromAsset(
        context: Context,
        assetPath: String,
        target: WallpaperTarget = WallpaperTarget.HOME,
        themeController: ObsidianThemeController? = null
    ): WallpaperApplyResult = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val wm = try {
            WallpaperManager.getInstance(appContext)
        } catch (e: Exception) {
            return@withContext WallpaperApplyResult.Failure("Wallpaper service unavailable")
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && !wm.isSetWallpaperAllowed) {
            return@withContext WallpaperApplyResult.Failure("Wallpaper change blocked by device policy")
        }

        val metrics = appContext.resources.displayMetrics
        val targetW = max(720, metrics.widthPixels)
        val targetH = max(1280, metrics.heightPixels)

        val decodedBitmap = try {
            decodeSampledAssetBitmap(appContext, assetPath, targetW, targetH)
        } catch (oom: OutOfMemoryError) {
            return@withContext WallpaperApplyResult.Failure("Not enough memory to decode wallpaper")
        } catch (e: Exception) {
            return@withContext WallpaperApplyResult.Failure("Could not read wallpaper file")
        } ?: return@withContext WallpaperApplyResult.Failure("Wallpaper asset missing")

        try {
            // 1. Apply wallpaper off main thread
            val resultId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val flags = when (target) {
                    WallpaperTarget.HOME -> WallpaperManager.FLAG_SYSTEM
                    WallpaperTarget.LOCK -> WallpaperManager.FLAG_LOCK
                    WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                }
                wm.setBitmap(decodedBitmap, null, true, flags)
            } else {
                @Suppress("DEPRECATION")
                wm.setBitmap(decodedBitmap)
                1
            }

            if (resultId <= 0) {
                return@withContext WallpaperApplyResult.Failure("System rejected wallpaper")
            }

            // 2. Instant live theme update directly from decoded bitmap (no race condition)
            val palette = WallpaperPaletteExtractor.extractFromBitmap(decodedBitmap)
            themeController?.applyExtractedPalette(palette)

            WallpaperApplyResult.Success(resultId, palette)
        } catch (se: SecurityException) {
            WallpaperApplyResult.Failure("Permission denied by system")
        } catch (io: IOException) {
            WallpaperApplyResult.Failure("Failed to save wallpaper")
        } catch (e: Exception) {
            WallpaperApplyResult.Failure("Unexpected wallpaper error")
        } finally {
            if (!decodedBitmap.isRecycled) {
                decodedBitmap.recycle()
            }
        }
    }

    private fun decodeSampledAssetBitmap(
        context: Context,
        assetPath: String,
        reqW: Int,
        reqH: Int
    ): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.assets.open(assetPath).use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val sampleOpts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds, reqW, reqH)
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inScaled = false
        }
        return context.assets.open(assetPath).use { input ->
            BitmapFactory.decodeStream(input, null, sampleOpts)
        }
    }

    private fun calculateInSampleSize(options: BitmapFactory.Options, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        val (height, width) = options.outHeight to options.outWidth
        if (height > reqH || width > reqW) {
            val halfH = height / 2
            val halfW = width / 2
            while (halfH / inSampleSize >= reqH && halfW / inSampleSize >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}
