package com.obsidian.launcher.layout

object LayoutTemplates {
    private fun b(type: BlockType, x: Float, y: Float, scale: Float = 1f) =
        BlockPlacement(type = type, xFrac = x, yFrac = y, scale = scale, visible = true)

    val ALL: List<LayoutSpec> = listOf(
        LayoutSpec("lay_obsidian_pure", "Obsidian Pure", "Minimal OLED", true, 0L, "tpl_obsidian_tabular", "wp_obsidian_pure", GlassStyle.SMOKED_GLASS, listOf(b(BlockType.CLOCK, 0.5f, 0.36f), b(BlockType.DATE, 0.5f, 0.45f), b(BlockType.SEARCH_BAR, 0.5f, 0.88f))),
        LayoutSpec("lay_ghost_zero", "Ghost Zero", "Minimal OLED", true, 0L, "tpl_corner_micro", "wp_stealth_zero", GlassStyle.OLED_FLAT, listOf(b(BlockType.CLOCK, 0.20f, 0.12f), b(BlockType.BATTERY, 0.85f, 0.12f))),
        LayoutSpec("lay_editorial_split", "Editorial Split", "Minimal OLED", true, 0L, "tpl_stacked_vertical", "wp_architectural_grid", GlassStyle.CRYSTAL_CLEAR, listOf(b(BlockType.CLOCK, 0.28f, 0.30f), b(BlockType.DATE, 0.28f, 0.46f), b(BlockType.QUICK_APPS, 0.78f, 0.56f), b(BlockType.SEARCH_BAR, 0.5f, 0.90f))),
        LayoutSpec("lay_classic_glass", "Classic Glass", "Minimal OLED", true, 0L, "tpl_obsidian_tabular", "wp_liquid_ribbons", GlassStyle.CRYSTAL_CLEAR, listOf(b(BlockType.BATTERY, 0.82f, 0.10f), b(BlockType.CLOCK, 0.5f, 0.30f), b(BlockType.DATE, 0.5f, 0.39f), b(BlockType.MEDIA_PILL, 0.5f, 0.62f), b(BlockType.SEARCH_BAR, 0.5f, 0.88f))),
        LayoutSpec("lay_thumb_bottom", "Thumb Bottom", "One-Hand Speed", true, 0L, "tpl_stacked_vertical", "wp_corner_vignette", GlassStyle.CRYSTAL_CLEAR, listOf(b(BlockType.CLOCK, 0.5f, 0.24f), b(BlockType.MINI_TOGGLES, 0.5f, 0.62f), b(BlockType.MEDIA_PILL, 0.5f, 0.72f), b(BlockType.QUICK_APPS, 0.5f, 0.81f), b(BlockType.SEARCH_BAR, 0.5f, 0.90f))),
        LayoutSpec("lay_command_center", "Command Center", "One-Hand Speed", true, 0L, "tpl_editorial_divider", "wp_architectural_grid", GlassStyle.SMOKED_GLASS, listOf(b(BlockType.CLOCK, 0.30f, 0.14f), b(BlockType.BATTERY, 0.82f, 0.14f), b(BlockType.SEARCH_BAR, 0.5f, 0.26f), b(BlockType.MINI_TOGGLES, 0.5f, 0.44f), b(BlockType.QUICK_APPS, 0.5f, 0.72f))),
        LayoutSpec("lay_left_hand_reach", "Left-Hand Reach", "One-Hand Speed", true, 0L, "tpl_corner_micro", "wp_corner_vignette", GlassStyle.CRYSTAL_CLEAR, listOf(b(BlockType.CLOCK, 0.76f, 0.14f), b(BlockType.MEDIA_PILL, 0.36f, 0.48f), b(BlockType.QUICK_APPS, 0.34f, 0.66f), b(BlockType.SEARCH_BAR, 0.38f, 0.86f))),
        LayoutSpec("lay_quick_launcher", "Quick Launcher", "One-Hand Speed", true, 0L, "tpl_glass_pill", "wp_studio_grain", GlassStyle.CRYSTAL_CLEAR, listOf(b(BlockType.CLOCK, 0.5f, 0.14f), b(BlockType.DATE, 0.5f, 0.21f), b(BlockType.QUICK_APPS, 0.5f, 0.54f, 1.15f), b(BlockType.SEARCH_BAR, 0.5f, 0.88f))),
        LayoutSpec("lay_exam_lockdown", "Exam Lockdown", "Focus & Study", true, 0L, "tpl_corner_micro", "wp_dot_matrix_field", GlassStyle.SMOKED_GLASS, listOf(b(BlockType.CLOCK, 0.24f, 0.12f), b(BlockType.FOCUS_TIMER, 0.5f, 0.40f, 1.25f), b(BlockType.QUICK_APPS, 0.5f, 0.74f))),
        LayoutSpec("lay_pomodoro_desk", "Pomodoro Desk", "Focus & Study", true, 0L, "tpl_horizon_line", "wp_dot_matrix_field", GlassStyle.SMOKED_GLASS, listOf(b(BlockType.CLOCK, 0.5f, 0.28f), b(BlockType.DATE, 0.5f, 0.37f), b(BlockType.BATTERY, 0.5f, 0.44f), b(BlockType.FOCUS_TIMER, 0.5f, 0.66f))),
        LayoutSpec("lay_reader_calm", "Reader Calm", "Focus & Study", true, 0L, "tpl_word_clock", "wp_top_horizon_glow", GlassStyle.OLED_FLAT, listOf(b(BlockType.CLOCK, 0.28f, 0.26f), b(BlockType.DATE, 0.28f, 0.38f), b(BlockType.QUICK_APPS, 0.5f, 0.76f))),
        LayoutSpec("lay_deep_work_night", "Deep Work Night", "Focus & Study", true, 0L, "tpl_orbit_ring", "wp_eclipse_halo", GlassStyle.OLED_FLAT, listOf(b(BlockType.CLOCK, 0.5f, 0.34f), b(BlockType.FOCUS_TIMER, 0.5f, 0.64f), b(BlockType.MINI_TOGGLES, 0.5f, 0.82f))),
        LayoutSpec("lay_media_cockpit", "Media Cockpit", "Media & Special", true, 0L, "tpl_glass_pill", "wp_liquid_ribbons", GlassStyle.CRYSTAL_CLEAR, listOf(b(BlockType.CLOCK, 0.5f, 0.16f), b(BlockType.MEDIA_PILL, 0.5f, 0.46f, 1.2f), b(BlockType.MINI_TOGGLES, 0.5f, 0.68f), b(BlockType.SEARCH_BAR, 0.5f, 0.88f))),
        LayoutSpec("lay_analog_luxury", "Analog Luxury", "Media & Special", true, 0L, "tpl_roman_luxury", "wp_concentric_arcs", GlassStyle.CRYSTAL_CLEAR, listOf(b(BlockType.CLOCK, 0.5f, 0.38f), b(BlockType.DATE, 0.5f, 0.56f), b(BlockType.SEARCH_BAR, 0.5f, 0.88f))),
        LayoutSpec("lay_gaming_clean", "Gaming Clean", "Media & Special", true, 0L, "tpl_corner_micro", "wp_stealth_zero", GlassStyle.OLED_FLAT, listOf(b(BlockType.CLOCK, 0.20f, 0.10f), b(BlockType.BATTERY, 0.82f, 0.10f), b(BlockType.MINI_TOGGLES, 0.5f, 0.88f))),
        LayoutSpec("lay_stealth_vault", "Stealth Vault", "Media & Special", true, 0L, "tpl_word_clock", "wp_stealth_zero", GlassStyle.SMOKED_GLASS, listOf(b(BlockType.CLOCK, 0.5f, 0.26f), b(BlockType.QUICK_APPS, 0.5f, 0.58f), b(BlockType.SEARCH_BAR, 0.5f, 0.84f)))
    )
}
