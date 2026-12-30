package com.obsidian.launcher.osbuilder

import androidx.compose.runtime.Immutable

@Immutable
data class OsScreenTemplate(
    val id: String,
    val name: String,
    val surface: OsSurfaceType,
    val mood: String,
    val modules: List<OsModuleNode>
)

@Immutable
data class OsComboBlock(
    val id: String,
    val name: String,
    val modules: List<OsModuleNode>
)

object OsTemplateCatalog {
    val TEMPLATES: List<OsScreenTemplate> = listOf(
        OsScreenTemplate(
            "tpl_jet_cockpit", "Jet Cockpit", OsSurfaceType.HOME, "Tactical",
            listOf(
                OsModuleNode("t1", OsModuleType.DYNAMIC_ISLAND, 0.50f, 0.05f, 1.0f, 5),
                OsModuleNode("t2", OsModuleType.COMPASS, 0.86f, 0.09f, 0.95f, 3),
                OsModuleNode("t3", OsModuleType.CLOCK, 0.50f, 0.24f, 1.10f, 2),
                OsModuleNode("t4", OsModuleType.BATTERY_STATUS, 0.50f, 0.78f, 0.95f, 2),
                OsModuleNode("t5", OsModuleType.VOICE_ORB, 0.18f, 0.92f, 1.0f, 4),
                OsModuleNode("t6", OsModuleType.SEARCH_BAR, 0.60f, 0.92f, 1.0f, 4)
            )
        ),
        OsScreenTemplate(
            "tpl_minimal_zen", "Minimal Zen", OsSurfaceType.HOME, "Pure",
            listOf(
                OsModuleNode("z1", OsModuleType.CLOCK, 0.50f, 0.34f, 1.10f, 2),
                OsModuleNode("z2", OsModuleType.DAILY_QUOTE, 0.50f, 0.54f, 1.0f, 1),
                OsModuleNode("z3", OsModuleType.SEARCH_BAR, 0.50f, 0.90f, 1.0f, 3)
            )
        ),
        OsScreenTemplate(
            "tpl_rocket_launch", "Rocket Launch", OsSurfaceType.HOME, "Telemetry",
            listOf(
                OsModuleNode("r1", OsModuleType.CLOCK, 0.50f, 0.16f, 1.05f, 2),
                OsModuleNode("r2", OsModuleType.BATTERY_STATUS, 0.50f, 0.36f, 1.0f, 2),
                OsModuleNode("r3", OsModuleType.FOCUS_TIMER, 0.50f, 0.52f, 1.10f, 3),
                OsModuleNode("r4", OsModuleType.APP_DOCK, 0.50f, 0.90f, 1.0f, 4)
            )
        ),
        OsScreenTemplate(
            "tpl_car_dash", "Car Dashboard", OsSurfaceType.HOME, "Drive",
            listOf(
                OsModuleNode("c1", OsModuleType.CLOCK, 0.25f, 0.16f, 0.95f, 2),
                OsModuleNode("c2", OsModuleType.COMPASS, 0.82f, 0.16f, 1.05f, 2),
                OsModuleNode("c3", OsModuleType.MEDIA_CARD, 0.50f, 0.50f, 1.05f, 3),
                OsModuleNode("c4", OsModuleType.APP_DOCK, 0.50f, 0.88f, 1.0f, 4)
            )
        ),
        OsScreenTemplate(
            "tpl_focus_bunker", "Focus Bunker", OsSurfaceType.HOME, "Deep Work",
            listOf(
                OsModuleNode("f1", OsModuleType.CLOCK, 0.50f, 0.16f, 0.90f, 2),
                OsModuleNode("f2", OsModuleType.FOCUS_TIMER, 0.50f, 0.44f, 1.20f, 3),
                OsModuleNode("f3", OsModuleType.NOTE_PIN, 0.50f, 0.70f, 1.0f, 2)
            )
        ),
        OsScreenTemplate(
            "tpl_night_stealth", "Night Stealth", OsSurfaceType.HOME, "OLED",
            listOf(
                OsModuleNode("n1", OsModuleType.CLOCK, 0.50f, 0.18f, 0.90f, 2),
                OsModuleNode("n2", OsModuleType.BATTERY_STATUS, 0.50f, 0.88f, 0.90f, 2)
            )
        ),
        OsScreenTemplate(
            "tpl_creator_deck", "Creator Deck", OsSurfaceType.HOME, "Studio",
            listOf(
                OsModuleNode("cr1", OsModuleType.QUICK_TOGGLES, 0.50f, 0.16f, 1.0f, 2),
                OsModuleNode("cr2", OsModuleType.MEDIA_CARD, 0.50f, 0.36f, 1.0f, 2),
                OsModuleNode("cr3", OsModuleType.SEARCH_BAR, 0.50f, 0.72f, 1.0f, 3),
                OsModuleNode("cr4", OsModuleType.APP_DOCK, 0.50f, 0.90f, 1.0f, 4)
            )
        ),
        OsScreenTemplate(
            "tpl_pro_command", "Command Hub", OsSurfaceType.HOME, "All-In",
            listOf(
                OsModuleNode("p1", OsModuleType.CLOCK, 0.50f, 0.14f, 0.95f, 2),
                OsModuleNode("p2", OsModuleType.COMPASS, 0.86f, 0.14f, 0.90f, 3),
                OsModuleNode("p3", OsModuleType.BATTERY_STATUS, 0.50f, 0.34f, 0.95f, 2),
                OsModuleNode("p4", OsModuleType.QUICK_TOGGLES, 0.50f, 0.52f, 1.0f, 2),
                OsModuleNode("p5", OsModuleType.APP_DOCK, 0.50f, 0.90f, 1.0f, 4)
            )
        ),
        OsScreenTemplate(
            "tpl_apps_clean", "Apps — Clean", OsSurfaceType.APPS_DRAWER, "Minimal",
            listOf(
                OsModuleNode("ac1", OsModuleType.SEARCH_BAR, 0.50f, 0.10f, 1.0f, 4),
                OsModuleNode("ac2", OsModuleType.APP_DOCK, 0.50f, 0.22f, 1.0f, 3),
                OsModuleNode("ac3", OsModuleType.BATTERY_STATUS, 0.50f, 0.92f, 0.90f, 2)
            )
        ),
        OsScreenTemplate(
            "tpl_apps_thumb", "Apps — One-Hand", OsSurfaceType.APPS_DRAWER, "Thumb Zone",
            listOf(
                OsModuleNode("at1", OsModuleType.BATTERY_STATUS, 0.50f, 0.10f, 0.90f, 2),
                OsModuleNode("at2", OsModuleType.APP_DOCK, 0.50f, 0.78f, 1.0f, 3),
                OsModuleNode("at3", OsModuleType.SEARCH_BAR, 0.50f, 0.90f, 1.0f, 4)
            )
        ),
        OsScreenTemplate(
            "tpl_sys_cockpit", "System — Cockpit", OsSurfaceType.SYSTEM_PANEL, "Control",
            listOf(
                OsModuleNode("sc1", OsModuleType.BATTERY_STATUS, 0.50f, 0.10f, 1.05f, 3),
                OsModuleNode("sc2", OsModuleType.QUICK_TOGGLES, 0.50f, 0.28f, 1.05f, 3),
                OsModuleNode("sc3", OsModuleType.MEDIA_CARD, 0.50f, 0.48f, 1.0f, 2),
                OsModuleNode("sc4", OsModuleType.FOCUS_TIMER, 0.50f, 0.68f, 1.0f, 2)
            )
        ),
        OsScreenTemplate(
            "tpl_compass_hud", "Compass — HUD", OsSurfaceType.COMPASS_VIEW, "Navigation",
            listOf(
                OsModuleNode("ch1", OsModuleType.COMPASS, 0.50f, 0.38f, 1.35f, 4),
                OsModuleNode("ch2", OsModuleType.CLOCK, 0.50f, 0.72f, 0.95f, 2),
                OsModuleNode("ch3", OsModuleType.DAILY_QUOTE, 0.50f, 0.86f, 0.95f, 1)
            )
        )
    )

    val COMBO_BLOCKS: List<OsComboBlock> = listOf(
        OsComboBlock(
            "cb_header", "Header Deck",
            listOf(
                OsModuleNode("cb_h1", OsModuleType.DYNAMIC_ISLAND, 0.50f, 0.05f, 1.0f, 5),
                OsModuleNode("cb_h2", OsModuleType.COMPASS, 0.86f, 0.09f, 0.95f, 3),
                OsModuleNode("cb_h3", OsModuleType.CLOCK, 0.50f, 0.22f, 1.05f, 2)
            )
        ),
        OsComboBlock(
            "cb_search", "Search Dock",
            listOf(
                OsModuleNode("cb_s1", OsModuleType.VOICE_ORB, 0.18f, 0.92f, 1.0f, 4),
                OsModuleNode("cb_s2", OsModuleType.SEARCH_BAR, 0.60f, 0.92f, 1.0f, 4)
            )
        ),
        OsComboBlock(
            "cb_util", "Utility Strip",
            listOf(
                OsModuleNode("cb_u1", OsModuleType.BATTERY_STATUS, 0.50f, 0.14f, 1.0f, 2),
                OsModuleNode("cb_u2", OsModuleType.QUICK_TOGGLES, 0.50f, 0.30f, 1.0f, 2)
            )
        ),
        OsComboBlock(
            "cb_focus", "Focus Kit",
            listOf(
                OsModuleNode("cb_f1", OsModuleType.FOCUS_TIMER, 0.50f, 0.45f, 1.10f, 3),
                OsModuleNode("cb_f2", OsModuleType.NOTE_PIN, 0.50f, 0.68f, 1.0f, 2)
            )
        ),
        OsComboBlock(
            "cb_media", "Media Bay",
            listOf(
                OsModuleNode("cb_m1", OsModuleType.MEDIA_CARD, 0.50f, 0.50f, 1.0f, 2),
                OsModuleNode("cb_m2", OsModuleType.APP_DOCK, 0.50f, 0.86f, 1.0f, 3)
            )
        ),
        OsComboBlock(
            "cb_daily", "Daily Info",
            listOf(
                OsModuleNode("cb_d1", OsModuleType.CLOCK, 0.50f, 0.24f, 1.0f, 2),
                OsModuleNode("cb_d2", OsModuleType.DAILY_QUOTE, 0.50f, 0.46f, 1.0f, 1)
            )
        )
    )
}
