package com.obsidian.launcher.theme

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

/**
 * Offline-first wallpaper analyzer using AndroidX Palette + fast HSV pixel sampling.
 *
 * Safely handles:
 * - Missing storage/wallpaper permissions (`SecurityException` on Android 13-16 / ColorOS)
 * - Live wallpapers (`wallpaperInfo != null`)
 * - Hardware-backed bitmaps (copied to `ARGB_8888` before Palette reads pixels)
 */
object WallpaperPaletteExtractor {

    private const val SAMPLE_SIZE = 128

    /**
     * Reads the current system wallpaper and classifies its visual mood.
     * Always returns a safe [ExtractedWallpaperPalette] and never crashes.
     */
    suspend fun extract(context: Context): ExtractedWallpaperPalette = withContext(Dispatchers.IO) {
        val manager = try {
            WallpaperManager.getInstance(context.applicationContext)
        } catch (_: Exception) {
            return@withContext fallbackPalette()
        }

        // Skip pixel extraction cleanly when a live wallpaper is active.
        val isLiveWallpaper = try {
            manager.wallpaperInfo != null
        } catch (_: Exception) {
            false
        }
        if (isLiveWallpaper) {
            return@withContext fallbackPalette(detectedMood = WallpaperMood.WATER_GLASS)
        }

        val rawDrawable: Drawable? = try {
            manager.drawable
        } catch (_: SecurityException) {
            null
        } catch (_: Exception) {
            null
        }

        if (rawDrawable == null) {
            return@withContext fallbackPalette()
        }

        val sampleBitmap = drawableToSampleBitmap(rawDrawable, SAMPLE_SIZE)
            ?: return@withContext fallbackPalette()

        try {
            val palette = Palette.from(sampleBitmap)
                .maximumColorCount(16)
                .clearFilters()
                .generate()

            val defaultDominant = android.graphics.Color.parseColor("#111318")
            val defaultVibrant = android.graphics.Color.parseColor("#C1121F")
            val defaultDarkMuted = android.graphics.Color.parseColor("#0A0A0D")
            val defaultLightVibrant = android.graphics.Color.parseColor("#E5E7EB")

            val dominant = Color(palette.getDominantColor(defaultDominant))
            val vibrant = Color(palette.getVibrantColor(palette.getMutedColor(defaultVibrant)))
            val darkMuted = Color(palette.getDarkMutedColor(defaultDarkMuted))
            val lightVibrant = Color(palette.getLightVibrantColor(palette.getLightMutedColor(defaultLightVibrant)))

            val stats = computeAverageHsvLuminance(sampleBitmap)
            val mood = classifyMood(
                hue = stats.avgHue,
                saturation = stats.avgSaturation,
                luminance = stats.avgLuminance
            )

            ExtractedWallpaperPalette(
                dominant = dominant,
                vibrant = vibrant,
                darkMuted = darkMuted,
                lightVibrant = lightVibrant,
                avgHue = stats.avgHue,
                avgSaturation = stats.avgSaturation,
                avgLuminance = stats.avgLuminance,
                detectedMood = mood,
                isFallback = false
            )
        } catch (_: Exception) {
            fallbackPalette()
        } finally {
            if (!sampleBitmap.isRecycled) {
                sampleBitmap.recycle()
            }
        }
    }

    fun extractFromBitmap(source: Bitmap): ExtractedWallpaperPalette {
        val safe = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && source.config == Bitmap.Config.HARDWARE) {
            source.copy(Bitmap.Config.ARGB_8888, false)
        } else source
        val scaled = Bitmap.createScaledBitmap(safe, 128, 128, true)
        return try {
            val palette = Palette.from(scaled).maximumColorCount(16).clearFilters().generate()
            val dominant = Color(palette.getDominantColor(android.graphics.Color.parseColor("#111318")))
            val vibrant = Color(palette.getVibrantColor(palette.getMutedColor(android.graphics.Color.parseColor("#C1121F"))))
            val darkMuted = Color(palette.getDarkMutedColor(android.graphics.Color.parseColor("#0A0A0D")))
            val lightVibrant = Color(palette.getLightVibrantColor(palette.getLightMutedColor(android.graphics.Color.parseColor("#E5E7EB"))))
            val stats = computeAverageHsvLuminance(scaled)
            ExtractedWallpaperPalette(
                dominant = dominant,
                vibrant = vibrant,
                darkMuted = darkMuted,
                lightVibrant = lightVibrant,
                avgHue = stats.avgHue,
                avgSaturation = stats.avgSaturation,
                avgLuminance = stats.avgLuminance,
                detectedMood = classifyMood(stats.avgHue, stats.avgSaturation, stats.avgLuminance),
                isFallback = false
            )
        } catch (_: Exception) {
            fallbackPalette()
        } finally {
            if (!scaled.isRecycled && scaled !== source) scaled.recycle()
            if (safe !== source && !safe.isRecycled) safe.recycle()
        }
    }

    /**
     * Classifies wallpaper mood according to hue, saturation, and brightness thresholds.
     */
    fun classifyMood(hue: Float, saturation: Float, luminance: Float): WallpaperMood {
        return when {
            // Green / Earthy / Yellow-Brown -> Farming / Nature
            saturation >= 0.18f && hue in 45f..165f -> WallpaperMood.NATURE_EARTHY
            saturation >= 0.22f && hue in 22f..45f && luminance in 0.18f..0.62f -> WallpaperMood.NATURE_EARTHY

            // Light Cyan / White / Silver / Low Saturation -> Water / Liquid Glass
            saturation < 0.22f && luminance >= 0.35f -> WallpaperMood.WATER_GLASS
            hue in 165f..225f && luminance >= 0.38f -> WallpaperMood.WATER_GLASS

            // Dark / Red / Black -> Crimson Dark OLED
            luminance < 0.22f -> WallpaperMood.CRIMSON_DARK
            (hue <= 20f || hue >= 340f) && luminance < 0.48f -> WallpaperMood.CRIMSON_DARK

            // Soft Pink / Lavender / High Brightness -> Pastel Dream
            luminance >= 0.58f && (hue in 260f..345f || saturation in 0.18f..0.55f) -> WallpaperMood.PASTEL_BRIGHT

            // Anything else -> Dynamic Palette theme
            else -> WallpaperMood.DYNAMIC
        }
    }

    private data class ColorStats(
        val avgHue: Float,
        val avgSaturation: Float,
        val avgLuminance: Float
    )

    private fun computeAverageHsvLuminance(bitmap: Bitmap): ColorStats {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        val hsv = FloatArray(3)
        var sinSum = 0.0
        var cosSum = 0.0
        var satSum = 0.0
        var lumSum = 0.0
        var count = 0

        for (px in pixels) {
            val alpha = android.graphics.Color.alpha(px)
            if (alpha < 128) continue

            android.graphics.Color.colorToHSV(px, hsv)
            val rad = Math.toRadians(hsv[0].toDouble())
            val weight = max(0.05, hsv[1].toDouble())
            sinSum += kotlin.math.sin(rad) * weight
            cosSum += kotlin.math.cos(rad) * weight

            val r = android.graphics.Color.red(px) / 255.0
            val g = android.graphics.Color.green(px) / 255.0
            val b = android.graphics.Color.blue(px) / 255.0
            val lum = 0.2126 * r + 0.7152 * g + 0.0722 * b

            satSum += hsv[1]
            lumSum += lum
            count++
        }

        if (count == 0) {
            return ColorStats(avgHue = 0f, avgSaturation = 0f, avgLuminance = 0.1f)
        }

        var avgHueDeg = Math.toDegrees(kotlin.math.atan2(sinSum, cosSum)).toFloat()
        if (avgHueDeg < 0f) avgHueDeg += 360f

        return ColorStats(
            avgHue = avgHueDeg,
            avgSaturation = (satSum / count).toFloat().coerceIn(0f, 1f),
            avgLuminance = (lumSum / count).toFloat().coerceIn(0f, 1f)
        )
    }

    private fun drawableToSampleBitmap(drawable: Drawable, maxSide: Int): Bitmap? {
        return try {
            if (drawable is BitmapDrawable) {
                val src = drawable.bitmap
                if (src != null && !src.isRecycled && src.width > 0 && src.height > 0) {
                    val soft = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && src.config == Bitmap.Config.HARDWARE) {
                        src.copy(Bitmap.Config.ARGB_8888, false)
                    } else {
                        src
                    } ?: return null

                    val scale = min(1f, maxSide.toFloat() / max(soft.width, soft.height))
                    val tw = max(1, (soft.width * scale).toInt())
                    val th = max(1, (soft.height * scale).toInt())
                    val scaled = Bitmap.createScaledBitmap(soft, tw, th, true)
                    if (soft !== src && soft !== scaled && !soft.isRecycled) {
                        soft.recycle()
                    }
                    return if (scaled.config == Bitmap.Config.ARGB_8888) {
                        scaled
                    } else {
                        scaled.copy(Bitmap.Config.ARGB_8888, false).also {
                            if (it !== scaled) scaled.recycle()
                        }
                    }
                }
            }

            val targetW = max(1, drawable.intrinsicWidth.coerceIn(1, maxSide))
            val targetH = max(1, drawable.intrinsicHeight.coerceIn(1, maxSide))
            val out = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            out
        } catch (_: Exception) {
            null
        }
    }

    fun fallbackPalette(detectedMood: WallpaperMood = WallpaperMood.CRIMSON_DARK): ExtractedWallpaperPalette {
        return ExtractedWallpaperPalette(
            dominant = Color(0xFF0A0A0D),
            vibrant = Color(0xFFC1121F),
            darkMuted = Color(0xFF050505),
            lightVibrant = Color(0xFFE5E7EB),
            avgHue = 0f,
            avgSaturation = 0.25f,
            avgLuminance = 0.08f,
            detectedMood = detectedMood,
            isFallback = true
        )
    }
}
