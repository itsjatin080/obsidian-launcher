package com.obsidian.launcher.clock

object ClockPromptParser {
    private val HEX_REGEX = Regex("#[0-9A-Fa-f]{6}")

    fun parse(prompt: String): ClockSpec {
        val p = prompt.lowercase().trim()
        val style = when {
            "roman" in p || "xii" in p || "luxury" in p -> ClockStyle.ANALOG_ROMAN
            "radar" in p -> ClockStyle.RADAR_SWEEP_ANALOG
            "analog" in p || "clock face" in p || "dial" in p || "hands" in p -> ClockStyle.ANALOG_MINIMAL
            "orbit" in p || "ring" in p || "circle" in p -> ClockStyle.ORBIT_RING
            "dot" in p || "matrix" in p || "led" in p || "pixel" in p || "retro" in p -> ClockStyle.DOT_MATRIX
            "flip" in p || "split card" in p -> ClockStyle.SPLIT_FLIP_CARD
            "word" in p || "text time" in p || "english time" in p -> ClockStyle.WORD_CLOCK
            "outline" in p || "wireframe" in p || "hollow" in p || "stroke" in p -> ClockStyle.OUTLINE_WIREFRAME
            "stacked" in p || "vertical" in p || "tall" in p -> ClockStyle.STACKED_VERTICAL
            "divider" in p || "editorial" in p -> ClockStyle.EDITORIAL_DIVIDER
            "micro" in p || "minimal tiny" in p -> ClockStyle.CORNER_MICRO
            "battery ring" in p || "dual ring" in p -> ClockStyle.BATTERY_RING_DUAL
            "horizon" in p || "underline" in p -> ClockStyle.HORIZON_LINE
            "standby" in p || "desk" in p || "bedside" in p -> ClockStyle.DESK_STANDBY_THIN
            "pill" in p || "capsule" in p || "badge" in p -> ClockStyle.GLASS_PILL
            else -> ClockStyle.TABULAR_HORIZONTAL
        }

        val alignment = when {
            "top left" in p -> ClockAlignment.TOP_LEFT
            "top right" in p -> ClockAlignment.TOP_RIGHT
            "top" in p -> ClockAlignment.TOP_CENTER
            "bottom left" in p -> ClockAlignment.BOTTOM_LEFT
            "bottom" in p -> ClockAlignment.BOTTOM_CENTER
            else -> ClockAlignment.CENTER
        }

        val sizeScale = when {
            "huge" in p || "giant" in p -> 1.55f
            "big" in p || "large" in p -> 1.3f
            "small" in p -> 0.8f
            "tiny" in p || "compact" in p -> 0.65f
            else -> 1.0f
        }

        val weight = when {
            "ultra thin" in p || "hairline" in p -> 100
            "thin" in p -> 200
            "light" in p -> 300
            "regular" in p || "normal" in p -> 400
            "medium" in p -> 500
            "bold" in p -> 700
            "heavy" in p || "black" in p -> 800
            else -> 300
        }

        val spacing = when {
            "wide" in p || "spaced" in p -> 4.0f
            "airy" in p -> 2.5f
            "tight" in p -> -1.8f
            else -> -1.0f
        }

        val hexMatch = HEX_REGEX.find(prompt)?.value
        val primaryHex = hexMatch ?: when {
            "warm white" in p -> "#F3EFE6"
            "amber" in p -> "#E6B86A"
            "ice blue" in p -> "#A7C7E7"
            "emerald" in p -> "#7EC8A0"
            "red" in p -> "#E07A7A"
            "silver" in p -> "#8E8E93"
            else -> "#F5F5F7"
        }

        return ClockSpec(
            id = "clk_${System.currentTimeMillis()}_${p.hashCode()}",
            name = prompt.trim().take(28).ifEmpty { "Obsidian Clock" },
            promptText = prompt.trim(),
            isBuiltIn = false,
            style = style,
            alignment = alignment,
            is24Hour = "12h" !in p && "12 hour" !in p,
            showSeconds = "seconds" in p && "no seconds" !in p,
            showAmPm = "am pm" in p || "12h" in p,
            showDate = "no date" !in p,
            showWeekday = "weekday" in p || "day" in p || "no date" !in p,
            showBatteryRing = "battery" in p || style == ClockStyle.BATTERY_RING_DUAL,
            showGlassCard = "glass" in p || "card" in p || style == ClockStyle.GLASS_PILL || style == ClockStyle.SPLIT_FLIP_CARD,
            showHairlineBorder = "border" in p || "hairline" in p || "glass" in p,
            showTicks = "ticks" in p || style == ClockStyle.ANALOG_MINIMAL || style == ClockStyle.ANALOG_ROMAN || style == ClockStyle.RADAR_SWEEP_ANALOG,
            pulseColon = "pulse" in p,
            smoothSweep = "smooth sweep" in p || "sweep" in p || style == ClockStyle.RADAR_SWEEP_ANALOG,
            nightDim = "dim" in p || "night" in p,
            sizeScale = sizeScale,
            fontWeight = weight,
            letterSpacingSp = spacing,
            primaryColorHex = primaryHex,
            seed = p.hashCode().toLong()
        )
    }
}
