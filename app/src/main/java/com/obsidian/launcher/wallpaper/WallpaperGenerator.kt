package com.obsidian.launcher.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

object WallpaperGenerator {

    fun generateBitmap(spec: WallpaperSpec, width: Int, height: Int): Bitmap {
        val w = width.coerceAtLeast(180)
        val h = height.coerceAtLeast(320)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val baseColor = runCatching { Color.parseColor(spec.baseColorHex) }.getOrDefault(0xFF050505.toInt())
        val accentColor = runCatching { Color.parseColor(spec.accentColorHex) }.getOrDefault(0xFF8E8E93.toInt())
        canvas.drawColor(baseColor)

        val rnd = Random(spec.seed)
        val lineAlpha = (spec.intensity * 110).toInt().coerceIn(8, 130)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            alpha = lineAlpha
            style = Paint.Style.STROKE
            strokeWidth = (w / 720f).coerceAtLeast(0.8f) * 1.4f
        }

        val cx = w / 2f
        val cy = h / 2f
        val minDim = min(w, h).toFloat()

        when (spec.style) {
            WallpaperStyle.OBSIDIAN_PURE, WallpaperStyle.STEALTH_ZERO_BLACK -> Unit

            WallpaperStyle.STUDIO_GRAIN -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    alpha = 28
                    strokeWidth = 1.2f
                }
                for (i in 0 until 8000) {
                    canvas.drawPoint(rnd.nextFloat() * w, rnd.nextFloat() * h, p)
                }
            }

            WallpaperStyle.CONCENTRIC_ARCS -> {
                for (i in 1..9) {
                    val r = minDim * (0.14f + i * 0.085f)
                    canvas.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), 200f + i * 12f, 160f, false, paint)
                }
            }

            WallpaperStyle.RADIAL_TICKS -> {
                val rOuter = minDim * 0.44f
                val rInner = minDim * 0.38f
                for (i in 0 until 60) {
                    val a = (i * 6.0) * PI / 180.0
                    val inner = if (i % 5 == 0) rInner * 0.92f else rInner
                    canvas.drawLine(
                        cx + inner * cos(a).toFloat(), cy + inner * sin(a).toFloat(),
                        cx + rOuter * cos(a).toFloat(), cy + rOuter * sin(a).toFloat(),
                        paint
                    )
                }
            }

            WallpaperStyle.ARCHITECTURAL_GRID -> {
                val step = w / 8f
                var x = step
                while (x < w) {
                    canvas.drawLine(x, 0f, x, h.toFloat(), paint)
                    x += step
                }
                var y = step
                while (y < h) {
                    canvas.drawLine(0f, y, w.toFloat(), y, paint)
                    y += step
                }
            }

            WallpaperStyle.DOT_MATRIX_FIELD -> {
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    alpha = lineAlpha
                    style = Paint.Style.FILL
                }
                val step = w / 16f
                var y = step
                while (y < h) {
                    var x = step
                    while (x < w) {
                        canvas.drawCircle(x, y, 1.4f, dotPaint)
                        x += step
                    }
                    y += step
                }
            }

            WallpaperStyle.ECLIPSE_HALO -> {
                val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        cx, cy * 0.85f, minDim * 0.45f,
                        intArrayOf(Color.argb((spec.glowAlpha * 255).toInt(), 245, 245, 247), Color.TRANSPARENT),
                        null, Shader.TileMode.CLAMP
                    )
                }
                canvas.drawCircle(cx, cy * 0.85f, minDim * 0.45f, glow)
                val core = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = baseColor; style = Paint.Style.FILL }
                canvas.drawCircle(cx, cy * 0.85f, minDim * 0.24f, core)
            }

            WallpaperStyle.LIQUID_RIBBONS -> {
                for (i in 0..5) {
                    val path = Path()
                    val baseY = h * (0.3f + i * 0.08f)
                    path.moveTo(0f, baseY)
                    path.cubicTo(w * 0.3f, baseY - 120f, w * 0.7f, baseY + 120f, w.toFloat(), baseY - 40f)
                    canvas.drawPath(path, paint)
                }
            }

            WallpaperStyle.TOP_HORIZON_GLOW -> {
                val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        cx, 0f, h * 0.45f,
                        intArrayOf(Color.argb((spec.glowAlpha * 255).toInt(), 245, 245, 247), Color.TRANSPARENT),
                        null, Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h * 0.5f, glow)
            }

            WallpaperStyle.CORNER_VIGNETTE -> {
                val vig = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        cx, cy, h * 0.65f,
                        intArrayOf(Color.TRANSPARENT, Color.argb(180, 0, 0, 0)),
                        null, Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), vig)
            }

            WallpaperStyle.DIAGONAL_HAIRLINES -> {
                val step = w / 6f
                var offset = -h.toFloat()
                while (offset < w + h) {
                    canvas.drawLine(offset, 0f, offset + h * 0.6f, h.toFloat(), paint)
                    offset += step
                }
            }

            WallpaperStyle.ORBITAL_ELLIPSES -> {
                for (i in 1..4) {
                    val rx = minDim * (0.2f + i * 0.12f)
                    val ry = rx * 0.45f
                    canvas.save()
                    canvas.rotate(25f * i, cx, cy)
                    canvas.drawOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), paint)
                    canvas.restore()
                }
            }

            WallpaperStyle.MICRO_CROSSHAIR -> {
                val step = w / 5f
                var y = step
                while (y < h) {
                    var x = step
                    while (x < w) {
                        canvas.drawLine(x - 6f, y, x + 6f, y, paint)
                        canvas.drawLine(x, y - 6f, x, y + 6f, paint)
                        x += step
                    }
                    y += step
                }
            }

            WallpaperStyle.TOPOGRAPHIC_RINGS -> {
                for (i in 1..8) {
                    val r = minDim * (0.08f + i * 0.09f)
                    canvas.drawCircle(cx + (i % 2) * 18f, cy + (i % 3) * 12f, r, paint)
                }
            }

            WallpaperStyle.VERTICAL_PILLARS -> {
                val step = w / 9f
                var x = step
                while (x < w) {
                    canvas.drawLine(x, h * 0.15f, x, h * 0.85f, paint)
                    x += step
                }
            }
        }

        if (spec.grainAmount > 0.01f && spec.style != WallpaperStyle.STUDIO_GRAIN) {
            val count = (spec.grainAmount * 12000).toInt().coerceAtMost(12000)
            val gp = Paint().apply { color = accentColor; alpha = 22 }
            for (i in 0 until count) {
                canvas.drawPoint(rnd.nextFloat() * w, rnd.nextFloat() * h, gp)
            }
        }

        if (spec.dimAmount > 0.01f) {
            canvas.drawColor(Color.argb((spec.dimAmount * 255).toInt().coerceIn(0, 240), 0, 0, 0))
        }

        return bmp
    }

    suspend fun saveActiveWallpaper(context: Context, spec: WallpaperSpec): File? = withContext(Dispatchers.IO) {
        runCatching {
            val metrics = context.resources.displayMetrics
            val bmp = generateBitmap(spec, metrics.widthPixels.coerceAtLeast(720), metrics.heightPixels.coerceAtLeast(1604))
            val outFile = File(context.filesDir, "obsidian_active_wallpaper.png")
            FileOutputStream(outFile).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            bmp.recycle()
            outFile
        }.getOrNull()
    }

    suspend fun applyToSystemWallpaper(context: Context, spec: WallpaperSpec): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val metrics = context.resources.displayMetrics
            val bmp = generateBitmap(spec, metrics.widthPixels.coerceAtLeast(720), metrics.heightPixels.coerceAtLeast(1604))
            WallpaperManager.getInstance(context).setBitmap(bmp, null, true, WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
            bmp.recycle()
            true
        }.getOrDefault(false)
    }
}
