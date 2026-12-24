package com.obsidian.launcher.clock

import androidx.compose.runtime.Immutable
import org.json.JSONObject

enum class ClockStyle {
    DIGITAL_HORIZONTAL,
    DIGITAL_STACKED,
    SPLIT_TABULAR,
    ANALOG_MINIMAL,
    ANALOG_ROMAN,
    DOT_MATRIX,
    FLIP_CARD,
    ORBIT_RING,
    WORD_CLOCK,
    MINIMAL_OUTLINE
}

enum class ClockAlignment {
    TOP_LEFT,
    TOP_CENTER,
    TOP_RIGHT,
    CENTER,
    BOTTOM_LEFT,
    BOTTOM_CENTER
}

@Immutable
data class ClockSpec(
    val id: String,
    val name: String,
    val promptText: String,
    val createdAt: Long = System.currentTimeMillis(),
    val style: ClockStyle = ClockStyle.DIGITAL_HORIZONTAL,
    val alignment: ClockAlignment = ClockAlignment.CENTER,
    val is24Hour: Boolean = true,
    val showSeconds: Boolean = false,
    val showAmPm: Boolean = false,
    val showDate: Boolean = true,
    val showWeekday: Boolean = true,
    val showBatteryRing: Boolean = false,
    val showGlassCard: Boolean = false,
    val showHairlineBorder: Boolean = true,
    val showTicks: Boolean = true,
    val pulseColon: Boolean = false,
    val smoothSweep: Boolean = false,
    val sizeScale: Float = 1.0f,
    val fontWeight: Int = 300,
    val letterSpacingSp: Float = -1.0f,
    val cardCornerDp: Float = 24f,
    val glowAlpha: Float = 0.0f,
    val primaryColorHex: String = "#F5F5F7",
    val secondaryColorHex: String = "#8E8E93",
    val accentColorHex: String = "#F5F5F7",
    val seed: Long = 0L
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("promptText", promptText)
        put("createdAt", createdAt)
        put("style", style.name)
        put("alignment", alignment.name)
        put("is24Hour", is24Hour)
        put("showSeconds", showSeconds)
        put("showAmPm", showAmPm)
        put("showDate", showDate)
        put("showWeekday", showWeekday)
        put("showBatteryRing", showBatteryRing)
        put("showGlassCard", showGlassCard)
        put("showHairlineBorder", showHairlineBorder)
        put("showTicks", showTicks)
        put("pulseColon", pulseColon)
        put("smoothSweep", smoothSweep)
        put("sizeScale", sizeScale.toDouble())
        put("fontWeight", fontWeight)
        put("letterSpacingSp", letterSpacingSp.toDouble())
        put("cardCornerDp", cardCornerDp.toDouble())
        put("glowAlpha", glowAlpha.toDouble())
        put("primaryColorHex", primaryColorHex)
        put("secondaryColorHex", secondaryColorHex)
        put("accentColorHex", accentColorHex)
        put("seed", seed)
    }

    companion object {
        fun fromJson(obj: JSONObject): ClockSpec = ClockSpec(
            id = obj.getString("id"),
            name = obj.optString("name", "Custom Clock"),
            promptText = obj.optString("promptText", ""),
            createdAt = obj.optLong("createdAt", 0L),
            style = runCatching { ClockStyle.valueOf(obj.optString("style")) }.getOrDefault(ClockStyle.DIGITAL_HORIZONTAL),
            alignment = runCatching { ClockAlignment.valueOf(obj.optString("alignment")) }.getOrDefault(ClockAlignment.CENTER),
            is24Hour = obj.optBoolean("is24Hour", true),
            showSeconds = obj.optBoolean("showSeconds", false),
            showAmPm = obj.optBoolean("showAmPm", false),
            showDate = obj.optBoolean("showDate", true),
            showWeekday = obj.optBoolean("showWeekday", true),
            showBatteryRing = obj.optBoolean("showBatteryRing", false),
            showGlassCard = obj.optBoolean("showGlassCard", false),
            showHairlineBorder = obj.optBoolean("showHairlineBorder", true),
            showTicks = obj.optBoolean("showTicks", true),
            pulseColon = obj.optBoolean("pulseColon", false),
            smoothSweep = obj.optBoolean("smoothSweep", false),
            sizeScale = obj.optDouble("sizeScale", 1.0).toFloat().coerceIn(0.6f, 1.8f),
            fontWeight = obj.optInt("fontWeight", 300).coerceIn(100, 900),
            letterSpacingSp = obj.optDouble("letterSpacingSp", -1.0).toFloat().coerceIn(-2f, 8f),
            cardCornerDp = obj.optDouble("cardCornerDp", 24.0).toFloat(),
            glowAlpha = obj.optDouble("glowAlpha", 0.0).toFloat().coerceIn(0f, 0.4f),
            primaryColorHex = obj.optString("primaryColorHex", "#F5F5F7"),
            secondaryColorHex = obj.optString("secondaryColorHex", "#8E8E93"),
            accentColorHex = obj.optString("accentColorHex", "#F5F5F7"),
            seed = obj.optLong("seed", 0L)
        )
    }
}
