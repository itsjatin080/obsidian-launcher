package com.obsidian.launcher.clock

import org.json.JSONArray
import org.json.JSONObject

enum class ClockElementType(val label: String) {
    HOUR("Hour"),
    MINUTE("Minute"),
    SECONDS("Seconds"),
    DATE("Date"),
    WEEKDAY("Weekday"),
    AM_PM("AM/PM"),
    BATTERY_RING("Battery Ring"),
    DECOR_LINE("Divider")
}

data class ClockElementPlacement(
    val type: ClockElementType,
    val xFrac: Float = 0.5f,
    val yFrac: Float = 0.5f,
    val scale: Float = 1.0f,
    val weight: Int = 300,
    val visible: Boolean = true,
    val colorHex: String = "#F5F5F7",
    val dateFormat: String = "THU 24"
)

data class ClockCustomCanvasSpec(
    val elements: List<ClockElementPlacement> = defaultElements()
) {
    fun toJson(): String {
        val arr = JSONArray()
        elements.forEach { e ->
            arr.put(JSONObject().apply {
                put("type", e.type.name)
                put("xFrac", e.xFrac.toDouble())
                put("yFrac", e.yFrac.toDouble())
                put("scale", e.scale.toDouble())
                put("weight", e.weight)
                put("visible", e.visible)
                put("colorHex", e.colorHex)
                put("dateFormat", e.dateFormat)
            })
        }
        return arr.toString()
    }

    companion object {
        fun defaultElements(): List<ClockElementPlacement> = listOf(
            ClockElementPlacement(ClockElementType.HOUR, 0.38f, 0.42f, 1.3f, 300, true),
            ClockElementPlacement(ClockElementType.MINUTE, 0.62f, 0.42f, 1.3f, 300, true),
            ClockElementPlacement(ClockElementType.SECONDS, 0.78f, 0.40f, 0.7f, 400, true),
            ClockElementPlacement(ClockElementType.DATE, 0.50f, 0.60f, 1.0f, 400, true),
            ClockElementPlacement(ClockElementType.WEEKDAY, 0.50f, 0.68f, 0.9f, 400, true),
            ClockElementPlacement(ClockElementType.AM_PM, 0.78f, 0.48f, 0.7f, 400, false),
            ClockElementPlacement(ClockElementType.BATTERY_RING, 0.50f, 0.22f, 1.0f, 300, false),
            ClockElementPlacement(ClockElementType.DECOR_LINE, 0.50f, 0.53f, 1.0f, 300, true)
        )

        fun fromJson(raw: String?): ClockCustomCanvasSpec {
            if (raw.isNullOrBlank()) return ClockCustomCanvasSpec()
            return runCatching {
                val arr = JSONArray(raw)
                val list = List(arr.length()) { i ->
                    val o = arr.getJSONObject(i)
                    ClockElementPlacement(
                        type = ClockElementType.valueOf(o.optString("type")),
                        xFrac = o.optDouble("xFrac", 0.5).toFloat().coerceIn(0.05f, 0.95f),
                        yFrac = o.optDouble("yFrac", 0.5).toFloat().coerceIn(0.05f, 0.95f),
                        scale = o.optDouble("scale", 1.0).toFloat().coerceIn(0.5f, 2.2f),
                        weight = o.optInt("weight", 300).coerceIn(100, 900),
                        visible = o.optBoolean("visible", true),
                        colorHex = o.optString("colorHex", "#F5F5F7"),
                        dateFormat = o.optString("dateFormat", "THU 24")
                    )
                }
                ClockCustomCanvasSpec(list.ifEmpty { defaultElements() })
            }.getOrElse { ClockCustomCanvasSpec() }
        }
    }
}
