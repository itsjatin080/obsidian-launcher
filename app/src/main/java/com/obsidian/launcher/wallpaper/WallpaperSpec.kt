package com.obsidian.launcher.wallpaper

import androidx.compose.runtime.Immutable
import org.json.JSONObject

enum class WallpaperStyle {
    OBSIDIAN_PURE,
    STUDIO_GRAIN,
    CONCENTRIC_ARCS,
    RADIAL_TICKS,
    ARCHITECTURAL_GRID,
    DOT_MATRIX_FIELD,
    ECLIPSE_HALO,
    LIQUID_RIBBONS,
    TOP_HORIZON_GLOW,
    CORNER_VIGNETTE,
    DIAGONAL_HAIRLINES,
    ORBITAL_ELLIPSES,
    MICRO_CROSSHAIR,
    TOPOGRAPHIC_RINGS,
    VERTICAL_PILLARS,
    STEALTH_ZERO_BLACK
}

@Immutable
data class WallpaperSpec(
    val id: String,
    val name: String,
    val promptText: String = "",
    val isBuiltIn: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val style: WallpaperStyle = WallpaperStyle.OBSIDIAN_PURE,
    val baseColorHex: String = "#050505",
    val accentColorHex: String = "#8E8E93",
    val intensity: Float = 0.35f,
    val dimAmount: Float = 0.2f,
    val grainAmount: Float = 0.05f,
    val glowAlpha: Float = 0.0f,
    val seed: Long = 0L
) {
    fun toJson(): String = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("promptText", promptText)
        put("isBuiltIn", isBuiltIn)
        put("createdAt", createdAt)
        put("style", style.name)
        put("baseColorHex", baseColorHex)
        put("accentColorHex", accentColorHex)
        put("intensity", intensity.toDouble())
        put("dimAmount", dimAmount.toDouble())
        put("grainAmount", grainAmount.toDouble())
        put("glowAlpha", glowAlpha.toDouble())
        put("seed", seed)
    }.toString()

    companion object {
        fun fromJson(raw: String): WallpaperSpec? = runCatching {
            val obj = JSONObject(raw)
            WallpaperSpec(
                id = obj.getString("id"),
                name = obj.optString("name", "Custom Wallpaper"),
                promptText = obj.optString("promptText", ""),
                isBuiltIn = obj.optBoolean("isBuiltIn", false),
                createdAt = obj.optLong("createdAt", 0L),
                style = runCatching { WallpaperStyle.valueOf(obj.optString("style")) }.getOrDefault(WallpaperStyle.OBSIDIAN_PURE),
                baseColorHex = obj.optString("baseColorHex", "#050505"),
                accentColorHex = obj.optString("accentColorHex", "#8E8E93"),
                intensity = obj.optDouble("intensity", 0.35).toFloat().coerceIn(0f, 1f),
                dimAmount = obj.optDouble("dimAmount", 0.2).toFloat().coerceIn(0f, 0.95f),
                grainAmount = obj.optDouble("grainAmount", 0.05).toFloat().coerceIn(0f, 0.5f),
                glowAlpha = obj.optDouble("glowAlpha", 0.0).toFloat().coerceIn(0f, 0.45f),
                seed = obj.optLong("seed", 0L)
            )
        }.getOrNull()
    }
}
