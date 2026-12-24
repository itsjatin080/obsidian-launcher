package com.obsidian.launcher.wallpaper

object WallpaperTemplates {
    val ALL: List<WallpaperSpec> = listOf(
        // Minimal OLED (1-8)
        WallpaperSpec(id = "wp_stealth_zero", name = "Pure Stealth Zero", isBuiltIn = true, style = WallpaperStyle.STEALTH_ZERO_BLACK, baseColorHex = "#000000", accentColorHex = "#000000", intensity = 0.0f),
        WallpaperSpec(id = "wp_obsidian_pure", name = "Obsidian Matte", isBuiltIn = true, style = WallpaperStyle.OBSIDIAN_PURE, baseColorHex = "#050505", accentColorHex = "#8E8E93", intensity = 0.1f),
        WallpaperSpec(id = "wp_studio_grain", name = "Studio Film Grain", isBuiltIn = true, style = WallpaperStyle.STUDIO_GRAIN, baseColorHex = "#050505", accentColorHex = "#8E8E93", intensity = 0.45f, grainAmount = 0.22f),
        WallpaperSpec(id = "wp_corner_vignette", name = "Corner Vignette", isBuiltIn = true, style = WallpaperStyle.CORNER_VIGNETTE, baseColorHex = "#060608", accentColorHex = "#8E8E93", intensity = 0.5f, grainAmount = 0.1f),
        WallpaperSpec(id = "wp_horizon_split", name = "Horizon Split", isBuiltIn = true, style = WallpaperStyle.TOP_HORIZON_GLOW, baseColorHex = "#050505", accentColorHex = "#F5F5F7", intensity = 0.35f),
        WallpaperSpec(id = "wp_top_wash", name = "Soft Top Wash", isBuiltIn = true, style = WallpaperStyle.TOP_HORIZON_GLOW, baseColorHex = "#050505", accentColorHex = "#F5F5F7", intensity = 0.5f, glowAlpha = 0.25f),
        WallpaperSpec(id = "wp_bottom_dock_glow", name = "Bottom Dock Glow", isBuiltIn = true, style = WallpaperStyle.CORNER_VIGNETTE, baseColorHex = "#050505", accentColorHex = "#D1D1D6", intensity = 0.4f, glowAlpha = 0.2f),
        WallpaperSpec(id = "wp_carbon_weave", name = "Carbon Weave", isBuiltIn = true, style = WallpaperStyle.DIAGONAL_HAIRLINES, baseColorHex = "#050505", accentColorHex = "#8E8E93", intensity = 0.22f, grainAmount = 0.12f),

        // Geometric HUD (9-16)
        WallpaperSpec(id = "wp_architectural_grid", name = "Architectural Grid", isBuiltIn = true, style = WallpaperStyle.ARCHITECTURAL_GRID, baseColorHex = "#050505", accentColorHex = "#8E8E93", intensity = 0.32f),
        WallpaperSpec(id = "wp_dot_matrix_field", name = "Dot Matrix Field", isBuiltIn = true, style = WallpaperStyle.DOT_MATRIX_FIELD, baseColorHex = "#050505", accentColorHex = "#8E8E93", intensity = 0.35f),
        WallpaperSpec(id = "wp_diagonal_hairlines", name = "Diagonal Hairlines", isBuiltIn = true, style = WallpaperStyle.DIAGONAL_HAIRLINES, baseColorHex = "#050505", accentColorHex = "#8E8E93", intensity = 0.28f),
        WallpaperSpec(id = "wp_micro_crosshair", name = "Micro Crosshair", isBuiltIn = true, style = WallpaperStyle.MICRO_CROSSHAIR, baseColorHex = "#050505", accentColorHex = "#8E8E93", intensity = 0.3f),
        WallpaperSpec(id = "wp_isometric_mesh", name = "Isometric Mesh", isBuiltIn = true, style = WallpaperStyle.ARCHITECTURAL_GRID, baseColorHex = "#050505", accentColorHex = "#A0A0A8", intensity = 0.4f),
        WallpaperSpec(id = "wp_hex_stealth", name = "Hex Stealth Cells", isBuiltIn = true, style = WallpaperStyle.DOT_MATRIX_FIELD, baseColorHex = "#050505", accentColorHex = "#8E8E93", intensity = 0.42f),
        WallpaperSpec(id = "wp_perspective_tunnel", name = "Perspective Tunnel", isBuiltIn = true, style = WallpaperStyle.MICRO_CROSSHAIR, baseColorHex = "#050505", accentColorHex = "#D1D1D6", intensity = 0.38f),
        WallpaperSpec(id = "wp_circuit_traces", name = "Circuit Traces", isBuiltIn = true, style = WallpaperStyle.ARCHITECTURAL_GRID, baseColorHex = "#050505", accentColorHex = "#F5F5F7", intensity = 0.28f),

        // Cosmic Orbital (17-24)
        WallpaperSpec(id = "wp_eclipse_halo", name = "Eclipse Halo", isBuiltIn = true, style = WallpaperStyle.ECLIPSE_HALO, baseColorHex = "#030304", accentColorHex = "#F5F5F7", intensity = 0.55f, glowAlpha = 0.28f),
        WallpaperSpec(id = "wp_concentric_arcs", name = "Concentric Arcs", isBuiltIn = true, style = WallpaperStyle.CONCENTRIC_ARCS, baseColorHex = "#050505", accentColorHex = "#F5F5F7", intensity = 0.35f),
        WallpaperSpec(id = "wp_orbital_ellipses", name = "Orbital Ellipses", isBuiltIn = true, style = WallpaperStyle.ORBITAL_ELLIPSES, baseColorHex = "#050505", accentColorHex = "#D1D1D6", intensity = 0.42f),
        WallpaperSpec(id = "wp_starfield_sparse", name = "Starfield Sparse", isBuiltIn = true, style = WallpaperStyle.DOT_MATRIX_FIELD, baseColorHex = "#020203", accentColorHex = "#F5F5F7", intensity = 0.25f),
        WallpaperSpec(id = "wp_solar_corona", name = "Solar Corona", isBuiltIn = true, style = WallpaperStyle.ECLIPSE_HALO, baseColorHex = "#050505", accentColorHex = "#E0C47A", intensity = 0.45f, glowAlpha = 0.25f),
        WallpaperSpec(id = "wp_gravity_well", name = "Gravity Well", isBuiltIn = true, style = WallpaperStyle.CONCENTRIC_ARCS, baseColorHex = "#050505", accentColorHex = "#8E8E93", intensity = 0.48f),
        WallpaperSpec(id = "wp_nebula_mist", name = "Nebula Mist", isBuiltIn = true, style = WallpaperStyle.ECLIPSE_HALO, baseColorHex = "#050505", accentColorHex = "#9B5DE5", intensity = 0.35f, glowAlpha = 0.2f),
        WallpaperSpec(id = "wp_radial_ticks", name = "Radial Clock Ticks", isBuiltIn = true, style = WallpaperStyle.RADIAL_TICKS, baseColorHex = "#050505", accentColorHex = "#8E8E93", intensity = 0.4f),

        // Liquid Topography (25-32)
        WallpaperSpec(id = "wp_liquid_ribbons", name = "Liquid Ribbons", isBuiltIn = true, style = WallpaperStyle.LIQUID_RIBBONS, baseColorHex = "#050505", accentColorHex = "#A0A0A8", intensity = 0.5f),
        WallpaperSpec(id = "wp_topographic_rings", name = "Topographic Rings", isBuiltIn = true, style = WallpaperStyle.TOPOGRAPHIC_RINGS, baseColorHex = "#050505", accentColorHex = "#8E8E93", intensity = 0.45f),
        WallpaperSpec(id = "wp_vertical_pillars", name = "Vertical Glass Pillars", isBuiltIn = true, style = WallpaperStyle.VERTICAL_PILLARS, baseColorHex = "#050505", accentColorHex = "#D1D1D6", intensity = 0.4f),
        WallpaperSpec(id = "wp_soundwave_horizon", name = "Soundwave Horizon", isBuiltIn = true, style = WallpaperStyle.LIQUID_RIBBONS, baseColorHex = "#050505", accentColorHex = "#F5F5F7", intensity = 0.38f),
        WallpaperSpec(id = "wp_obsidian_shards", name = "Obsidian Shards", isBuiltIn = true, style = WallpaperStyle.DIAGONAL_HAIRLINES, baseColorHex = "#050505", accentColorHex = "#D1D1D6", intensity = 0.45f),
        WallpaperSpec(id = "wp_aurora_veil", name = "Aurora Veil", isBuiltIn = true, style = WallpaperStyle.VERTICAL_PILLARS, baseColorHex = "#050505", accentColorHex = "#00BFA5", intensity = 0.32f, glowAlpha = 0.2f),
        WallpaperSpec(id = "wp_ripple_impact", name = "Ripple Impact", isBuiltIn = true, style = WallpaperStyle.TOPOGRAPHIC_RINGS, baseColorHex = "#050505", accentColorHex = "#F5F5F7", intensity = 0.4f),
        WallpaperSpec(id = "wp_velvet_fold", name = "Velvet Fold", isBuiltIn = true, style = WallpaperStyle.LIQUID_RIBBONS, baseColorHex = "#060608", accentColorHex = "#8E8E93", intensity = 0.3f)
    )
}
