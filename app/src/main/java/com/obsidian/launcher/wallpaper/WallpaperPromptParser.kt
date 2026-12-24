package com.obsidian.launcher.wallpaper

object WallpaperPromptParser {
    private val HEX_REGEX = Regex("#[0-9A-Fa-f]{6}")

    fun parse(prompt: String): WallpaperSpec {
        val p = prompt.lowercase().trim()
        val style = when {
            "stealth" in p || "zero" in p -> WallpaperStyle.STEALTH_ZERO_BLACK
            "grain" in p || "matte" in p || "film" in p -> WallpaperStyle.STUDIO_GRAIN
            "arcs" in p || "concentric" in p || "circles" in p -> WallpaperStyle.CONCENTRIC_ARCS
            "ticks" in p || "radial" in p || "dial" in p -> WallpaperStyle.RADIAL_TICKS
            "grid" in p || "architectural" in p || "lines" in p -> WallpaperStyle.ARCHITECTURAL_GRID
            "dot" in p || "matrix" in p -> WallpaperStyle.DOT_MATRIX_FIELD
            "eclipse" in p || "halo" in p || "moon" in p || "lunar" in p -> WallpaperStyle.ECLIPSE_HALO
            "ribbon" in p || "wave" in p || "silk" in p || "liquid" in p -> WallpaperStyle.LIQUID_RIBBONS
            "horizon" in p || "top glow" in p -> WallpaperStyle.TOP_HORIZON_GLOW
            "vignette" in p || "corner" in p -> WallpaperStyle.CORNER_VIGNETTE
            "diagonal" in p || "hatch" in p -> WallpaperStyle.DIAGONAL_HAIRLINES
            "orbit" in p || "planet" in p || "ellipse" in p -> WallpaperStyle.ORBITAL_ELLIPSES
            "crosshair" in p || "plus" in p || "coord" in p -> WallpaperStyle.MICRO_CROSSHAIR
            "topo" in p || "contour" in p || "map" in p -> WallpaperStyle.TOPOGRAPHIC_RINGS
            "pillar" in p || "vertical" in p || "shaft" in p -> WallpaperStyle.VERTICAL_PILLARS
            else -> WallpaperStyle.OBSIDIAN_PURE
        }

        val hex = HEX_REGEX.find(prompt)?.value
        val accentHex = hex ?: when {
            "white" in p -> "#F5F5F7"
            "ice blue" in p -> "#A7C7E7"
            "warm white" in p -> "#F3EFE6"
            "amber" in p -> "#E6B86A"
            "emerald" in p -> "#7EC8A0"
            "violet" in p -> "#B4A7E7"
            else -> "#8E8E93"
        }

        val intensity = when {
            "subtle" in p || "faint" in p || "minimal" in p -> 0.22f
            "strong" in p || "bold" in p -> 0.68f
            else -> 0.42f
        }

        return WallpaperSpec(
            id = "wp_${System.currentTimeMillis()}_${p.hashCode()}",
            name = prompt.trim().take(28).ifEmpty { "Custom OLED" },
            promptText = prompt.trim(),
            isBuiltIn = false,
            style = style,
            accentColorHex = accentHex,
            intensity = intensity,
            dimAmount = if ("dim" in p || "dark" in p) 0.45f else 0.18f,
            grainAmount = if ("grainy" in p || "textured" in p) 0.25f else 0.05f,
            glowAlpha = if ("glow" in p) 0.28f else 0.0f,
            seed = p.hashCode().toLong()
        )
    }
}
