package com.obsidian.launcher.compass

object CompassTemplates {
    val all: List<CompassSpec> = listOf(
        CompassSpec(
            id = "cmp_micro_corner",
            name = "Micro Corner Needle",
            style = CompassStyle.MICRO_CORNER_NEEDLE,
            sizeDp = 34,
            showDirectionBeside = true,
            showDegrees = false
        ),
        CompassSpec(
            id = "cmp_degree_ring",
            name = "Degree Ring",
            style = CompassStyle.DEGREE_RING,
            sizeDp = 44,
            showDirectionBeside = true,
            showDegrees = true
        ),
        CompassSpec(
            id = "cmp_tactical_cross",
            name = "Tactical Crosshair",
            style = CompassStyle.TACTICAL_CROSSHAIR,
            sizeDp = 46,
            showDirectionBeside = true,
            showDegrees = true
        ),
        CompassSpec(
            id = "cmp_cardinal_strip",
            name = "Cardinal Line Strip",
            style = CompassStyle.CARDINAL_STRIP,
            sizeDp = 36,
            showDirectionBeside = true,
            showDegrees = true
        ),
        CompassSpec(
            id = "cmp_minimal_arrow",
            name = "Minimal Arrow",
            style = CompassStyle.MINIMAL_ARROW,
            sizeDp = 34,
            showDirectionBeside = true,
            showDegrees = false
        ),
        CompassSpec(
            id = "cmp_glass_dial",
            name = "Crystal Glass Dial",
            style = CompassStyle.GLASS_DIAL,
            sizeDp = 48,
            showDirectionBeside = true,
            showDegrees = true,
            showGlassRing = true
        ),
        CompassSpec(
            id = "cmp_radar_tick",
            name = "Radar Tick Dial",
            style = CompassStyle.RADAR_TICK,
            sizeDp = 46,
            showDirectionBeside = true,
            showDegrees = false
        ),
        CompassSpec(
            id = "cmp_full_card",
            name = "Full Studio Dial",
            style = CompassStyle.FULL_COMPASS_CARD,
            sizeDp = 120,
            showDirectionBeside = false,
            showDegrees = true
        )
    )
}
