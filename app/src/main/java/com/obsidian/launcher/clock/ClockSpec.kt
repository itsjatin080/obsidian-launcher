package com.obsidian.launcher.clock

import androidx.compose.runtime.Immutable
import org.json.JSONObject

enum class ClockStyle {
    TABULAR_HORIZONTAL,
    STACKED_VERTICAL,
    ANALOG_MINIMAL,
    ANALOG_ROMAN,
    ORBIT_RING,
    DOT_MATRIX,
    SPLIT_FLIP_CARD,
    WORD_CLOCK,
    OUTLINE_WIREFRAME,
    EDITORIAL_DIVIDER,
    CORNER_MICRO,
    BATTERY_RING_DUAL,
    HORIZON_LINE,
    DESK_STANDBY_THIN,
    GLASS_PILL,
    RADAR_SWEEP_ANALOG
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
    val promptText: String = "",
    val isBuiltIn: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val style: ClockStyle = ClockStyle.TABULAR_HORIZONTAL,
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
    val nightDim: Boolean = false,
    val sizeScale: Float = 1.0f,
    val fontWeight: Int = 300,
    val letterSpacingSp: Float = -1.0f,
    val primaryColorHex: String = "#F5F5F7",
    val secondaryColorHex: String = "#8E8E93",
    val accentColorHex: String = "#F5F5F7",
    val seed: Long = 0L
) {
    fun toJson(): String = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("promptText", promptText)
        put("isBuiltIn", isBuiltIn)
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
        put("nightDim", nightDim)
        put("sizeScale", sizeScale.toDouble())
        put("fontWeight", fontWeight)
        put("letterSpacingSp", letterSpacingSp.toDouble())
        put("primaryColorHex", primaryColorHex)
        put("secondaryColorHex", secondaryColorHex)
        put("accentColorHex", accentColorHex)
        put("seed", seed)
    }.toString()

    companion object {
        fun fromJson(raw: String): ClockSpec? = runCatching {
            val obj = JSONObject(raw)
            ClockSpec(
                id = obj.getString("id"),
                name = obj.optString("name", "Custom Clock"),
                promptText = obj.optString("promptText", ""),
                isBuiltIn = obj.optBoolean("isBuiltIn", false),
                createdAt = obj.optLong("createdAt", 0L),
                style = runCatching { ClockStyle.valueOf(obj.optString("style")) }.getOrDefault(ClockStyle.TABULAR_HORIZONTAL),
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
                nightDim = obj.optBoolean("nightDim", false),
                sizeScale = obj.optDouble("sizeScale", 1.0).toFloat().coerceIn(0.6f, 1.8f),
                fontWeight = obj.optInt("fontWeight", 300).coerceIn(100, 900),
                letterSpacingSp = obj.optDouble("letterSpacingSp", -1.0).toFloat().coerceIn(-2f, 8f),
                primaryColorHex = obj.optString("primaryColorHex", "#F5F5F7"),
                secondaryColorHex = obj.optString("secondaryColorHex", "#8E8E93"),
                accentColorHex = obj.optString("accentColorHex", "#F5F5F7"),
                seed = obj.optLong("seed", 0L)
            )
        }.getOrNull()
    }
}
