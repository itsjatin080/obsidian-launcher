package com.obsidian.launcher.clock

object ClockTemplates {
    val ALL: List<ClockSpec> = listOf(
        // Minimal OLED (1-8)
        ClockSpec(id = "tpl_obsidian_tabular", name = "Obsidian Tabular", isBuiltIn = true, style = ClockStyle.TABULAR_HORIZONTAL, is24Hour = false, showDate = true, showWeekday = true, sizeScale = 1.25f, fontWeight = 300),
        ClockSpec(id = "tpl_stacked_monolith", name = "Stacked Monolith", isBuiltIn = true, style = ClockStyle.STACKED_VERTICAL, is24Hour = true, showDate = true, sizeScale = 1.4f, fontWeight = 200),
        ClockSpec(id = "tpl_ghost_micro", name = "Ghost Micro", isBuiltIn = true, style = ClockStyle.CORNER_MICRO, alignment = ClockAlignment.TOP_LEFT, is24Hour = true, showDate = true, sizeScale = 0.65f, fontWeight = 400),
        ClockSpec(id = "tpl_hairline_split", name = "Hairline Split", isBuiltIn = true, style = ClockStyle.HORIZON_LINE, is24Hour = true, showWeekday = true, showDate = true, showHairlineBorder = true, sizeScale = 1.2f, fontWeight = 300),
        ClockSpec(id = "tpl_swiss_asymmetric", name = "Swiss Asymmetric", isBuiltIn = true, style = ClockStyle.EDITORIAL_DIVIDER, alignment = ClockAlignment.TOP_LEFT, is24Hour = true, showWeekday = true, showDate = true, sizeScale = 1.15f, fontWeight = 600),
        ClockSpec(id = "tpl_zero_weight_airy", name = "Zero Weight Airy", isBuiltIn = true, style = ClockStyle.DESK_STANDBY_THIN, is24Hour = true, showDate = true, sizeScale = 1.55f, fontWeight = 100),
        ClockSpec(id = "tpl_negative_space", name = "Negative Space", isBuiltIn = true, style = ClockStyle.GLASS_PILL, is24Hour = false, showGlassCard = true, showHairlineBorder = true, sizeScale = 1.0f, fontWeight = 500),
        ClockSpec(id = "tpl_word_clock", name = "Pure Word Time", isBuiltIn = true, style = ClockStyle.WORD_CLOCK, alignment = ClockAlignment.TOP_LEFT, showDate = true, showWeekday = true, sizeScale = 1.05f, fontWeight = 300),

        // Sci-Fi Cyber HUD (9-16)
        ClockSpec(id = "tpl_orbital_chrono", name = "Orbital Chrono", isBuiltIn = true, style = ClockStyle.ORBIT_RING, is24Hour = true, showSeconds = true, showTicks = true, showDate = true, sizeScale = 1.2f, fontWeight = 300),
        ClockSpec(id = "tpl_radar_arc", name = "Radar Arc", isBuiltIn = true, style = ClockStyle.RADAR_SWEEP_ANALOG, showTicks = true, showSeconds = true, smoothSweep = true, showDate = true, sizeScale = 1.15f, fontWeight = 300),
        ClockSpec(id = "tpl_dot_matrix", name = "Dot Matrix LED", isBuiltIn = true, style = ClockStyle.DOT_MATRIX, is24Hour = true, showSeconds = true, showDate = true, sizeScale = 1.1f, fontWeight = 400),
        ClockSpec(id = "tpl_seven_segment", name = "Seven-Segment", isBuiltIn = true, style = ClockStyle.TABULAR_HORIZONTAL, is24Hour = true, showSeconds = true, sizeScale = 1.2f, fontWeight = 500),
        ClockSpec(id = "tpl_outline_wireframe", name = "Outline Wireframe", isBuiltIn = true, style = ClockStyle.OUTLINE_WIREFRAME, is24Hour = true, showDate = true, sizeScale = 1.35f, fontWeight = 300),
        ClockSpec(id = "tpl_telemetry_hud", name = "Telemetry HUD", isBuiltIn = true, style = ClockStyle.BATTERY_RING_DUAL, is24Hour = true, showSeconds = true, showBatteryRing = true, showDate = true, sizeScale = 1.15f, fontWeight = 400),
        ClockSpec(id = "tpl_pulse_bar", name = "Pulse Bar", isBuiltIn = true, style = ClockStyle.HORIZON_LINE, is24Hour = true, showSeconds = true, showDate = true, sizeScale = 1.15f, fontWeight = 300),
        ClockSpec(id = "tpl_cyber_split", name = "Cyber Split Stack", isBuiltIn = true, style = ClockStyle.STACKED_VERTICAL, is24Hour = true, showSeconds = true, sizeScale = 1.3f, fontWeight = 400),

        // Analog Luxury (17-24)
        ClockSpec(id = "tpl_minimal_batons", name = "Minimal Batons", isBuiltIn = true, style = ClockStyle.ANALOG_MINIMAL, showTicks = true, showSeconds = true, showDate = true, sizeScale = 1.15f, fontWeight = 300),
        ClockSpec(id = "tpl_roman_chrono", name = "Roman Chronometer", isBuiltIn = true, style = ClockStyle.ANALOG_ROMAN, showTicks = true, showHairlineBorder = true, showSeconds = true, sizeScale = 1.15f, fontWeight = 300),
        ClockSpec(id = "tpl_skeleton_ring", name = "Skeleton Ring", isBuiltIn = true, style = ClockStyle.ORBIT_RING, showTicks = true, showSeconds = true, sizeScale = 1.2f, fontWeight = 200),
        ClockSpec(id = "tpl_sub_dial_sec", name = "Sub-Dial Seconds", isBuiltIn = true, style = ClockStyle.ANALOG_MINIMAL, showTicks = true, showSeconds = true, smoothSweep = true, sizeScale = 1.2f, fontWeight = 300),
        ClockSpec(id = "tpl_horizon_watch", name = "Horizon Watch", isBuiltIn = true, style = ClockStyle.RADAR_SWEEP_ANALOG, showTicks = true, showDate = true, sizeScale = 1.1f, fontWeight = 300),
        ClockSpec(id = "tpl_dot_perimeter", name = "Dot Perimeter", isBuiltIn = true, style = ClockStyle.ORBIT_RING, showTicks = true, showSeconds = true, sizeScale = 1.15f, fontWeight = 300),
        ClockSpec(id = "tpl_glass_bezel", name = "Glass Bezel Dial", isBuiltIn = true, style = ClockStyle.ANALOG_MINIMAL, showGlassCard = true, showHairlineBorder = true, showTicks = true, sizeScale = 1.2f, fontWeight = 300),
        ClockSpec(id = "tpl_compass_chrono", name = "Compass Chrono", isBuiltIn = true, style = ClockStyle.ANALOG_ROMAN, showTicks = true, showSeconds = true, sizeScale = 1.15f, fontWeight = 400),

        // Glass Dynamic (25-32)
        ClockSpec(id = "tpl_split_flip", name = "Split Flip Glass", isBuiltIn = true, style = ClockStyle.SPLIT_FLIP_CARD, is24Hour = true, showGlassCard = true, showHairlineBorder = true, showDate = true, sizeScale = 1.1f, fontWeight = 500),
        ClockSpec(id = "tpl_pill_capsule", name = "Pill Capsule", isBuiltIn = true, style = ClockStyle.GLASS_PILL, alignment = ClockAlignment.TOP_CENTER, is24Hour = false, showSeconds = true, showGlassCard = true, showHairlineBorder = true, sizeScale = 0.95f, fontWeight = 400),
        ClockSpec(id = "tpl_battery_halo", name = "Battery Halo", isBuiltIn = true, style = ClockStyle.BATTERY_RING_DUAL, is24Hour = false, showBatteryRing = true, showDate = true, sizeScale = 1.2f, fontWeight = 300),
        ClockSpec(id = "tpl_dual_stacked_glass", name = "Dual Stacked Glass", isBuiltIn = true, style = ClockStyle.SPLIT_FLIP_CARD, is24Hour = true, showGlassCard = true, sizeScale = 1.15f, fontWeight = 300),
        ClockSpec(id = "tpl_typo_poster", name = "Typographic Poster", isBuiltIn = true, style = ClockStyle.STACKED_VERTICAL, is24Hour = true, sizeScale = 1.55f, fontWeight = 700),
        ClockSpec(id = "tpl_desk_standby_pro", name = "Desk Standby Pro", isBuiltIn = true, style = ClockStyle.DESK_STANDBY_THIN, is24Hour = true, showDate = true, nightDim = true, sizeScale = 1.5f, fontWeight = 100),
        ClockSpec(id = "tpl_binary_minimal", name = "Binary Minimal", isBuiltIn = true, style = ClockStyle.DOT_MATRIX, is24Hour = true, showSeconds = true, sizeScale = 1.0f, fontWeight = 400),
        ClockSpec(id = "tpl_gradient_chrome", name = "Gradient Chrome", isBuiltIn = true, style = ClockStyle.TABULAR_HORIZONTAL, is24Hour = false, showDate = true, sizeScale = 1.35f, fontWeight = 400)
    )
}
