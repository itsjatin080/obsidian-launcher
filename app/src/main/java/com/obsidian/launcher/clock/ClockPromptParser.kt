package com.obsidian.launcher.clock

object ClockPromptParser {
    private val HEX_REGEX = Regex("#[0-9A-Fa-f]{6}")

    fun parse(prompt: String): ClockSpec {
        val p = prompt.lowercase().trim()
        val style = when {
            "roman" in p -> ClockStyle.ANALOG_ROMAN
            "analog" in p || "dial" in p -> ClockStyle.ANALOG_MINIMAL
            "stacked" in p || "vertical" in p -> ClockStyle.DIGITAL_STACKED
            "orbit" in p || "ring" in p -> ClockStyle.ORBIT_RING
            "dot" in p || "matrix" in p -> ClockStyle.DOT_MATRIX
            "flip" in p -> ClockStyle.FLIP_CARD
            "word" in p -> ClockStyle.WORD_CLOCK
            "split" in p -> ClockStyle.SPLIT_TABULAR
            "outline" in p -> ClockStyle.MINIMAL_OUTLINE
            else -> ClockStyle.DIGITAL_HORIZONTAL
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
            "huge" in p || "giant" in p -> 1.45f
            "big" in p || "large" in p -> 1.25f
            "small" in p || "tiny" in p || "compact" in p -> 0.78f
            else -> 1.0f
        }

        val weight = when {
            "ultra thin" in p || "thin" in p -> 200
            "light" in p -> 300
            "bold" in p || "heavy" in p || "black" in p -> 700
            else -> 300
        }

        val hexMatch = HEX_REGEX.find(prompt)?.value
        val primaryHex = hexMatch ?: when {
            "warm white" in p -> "#FFF4E0"
            "amber" in p -> "#FFB300"
            "ice blue" in p -> "#A5D8FF"
            "emerald" in p -> "#51CF66"
            "red" in p -> "#FF6B6B"
            "silver" in p -> "#C0C0C5"
            else -> "#F5F5F7"
        }

        return ClockSpec(
            id = "clk_${System.currentTimeMillis()}_${p.hashCode()}",
            name = prompt.trim().take(28).ifEmpty { "Obsidian Clock" },
            promptText = prompt.trim(),
            style = style,
            alignment = alignment,
            is24Hour = "12h" !in p && "12 hour" !in p,
            showSeconds = "seconds" in p && "no seconds" !in p,
            showAmPm = "am pm" in p || "12h" in p,
            showDate = "no date" !in p,
            showWeekday = "weekday" in p || "day" in p || "no date" !in p,
            showBatteryRing = "battery" in p || "ring" in p,
            showGlassCard = "glass" in p || "card" in p,
            showHairlineBorder = "border" in p || "glass" in p,
            showTicks = "ticks" in p || style == ClockStyle.ANALOG_MINIMAL || style == ClockStyle.ANALOG_ROMAN,
            pulseColon = "pulse" in p,
            smoothSweep = "sweep" in p,
            sizeScale = sizeScale,
            fontWeight = weight,
            letterSpacingSp = if ("wide" in p || "spaced" in p) 4.0f else if ("tight" in p) -2.0f else -1.0f,
            glowAlpha = if ("glow" in p) 0.25f else 0.0f,
            primaryColorHex = primaryHex,
            seed = p.hashCode().toLong()
        )
    }
}
