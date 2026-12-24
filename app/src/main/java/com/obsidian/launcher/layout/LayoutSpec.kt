package com.obsidian.launcher.layout

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

enum class BlockType {
    CLOCK,
    DATE,
    BATTERY,
    MEDIA_PILL,
    SEARCH_BAR,
    QUICK_APPS,
    FOCUS_TIMER,
    MINI_TOGGLES,
    COMPASS,
    CUSTOM_LABEL
}

enum class GlassStyle {
    CRYSTAL_CLEAR,
    SMOKED_GLASS,
    OLED_FLAT
}

@Immutable
data class BlockPlacement(
    val type: BlockType,
    val xFrac: Float = 0.5f,
    val yFrac: Float = 0.5f,
    val scale: Float = 1.0f,
    val visible: Boolean = true,
    val locked: Boolean = false,
    val showBorder: Boolean = true,
    val glassStyle: GlassStyle = GlassStyle.SMOKED_GLASS
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("type", type.name)
        put("xFrac", xFrac.toDouble())
        put("yFrac", yFrac.toDouble())
        put("scale", scale.toDouble())
        put("visible", visible)
        put("locked", locked)
        put("showBorder", showBorder)
        put("glassStyle", glassStyle.name)
    }

    companion object {
        fun fromJson(obj: JSONObject): BlockPlacement? = runCatching {
            BlockPlacement(
                type = BlockType.valueOf(obj.getString("type")),
                xFrac = obj.optDouble("xFrac", 0.5).toFloat().coerceIn(0f, 1f),
                yFrac = obj.optDouble("yFrac", 0.5).toFloat().coerceIn(0f, 1f),
                scale = obj.optDouble("scale", 1.0).toFloat().coerceIn(0.6f, 1.6f),
                visible = obj.optBoolean("visible", true),
                locked = obj.optBoolean("locked", false),
                showBorder = obj.optBoolean("showBorder", true),
                glassStyle = runCatching { GlassStyle.valueOf(obj.optString("glassStyle")) }.getOrDefault(GlassStyle.SMOKED_GLASS)
            )
        }.getOrNull()
    }
}

@Immutable
data class LayoutSpec(
    val id: String,
    val name: String,
    val category: String = "Custom",
    val isBuiltIn: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val linkedClockId: String = "tpl_obsidian_tabular",
    val linkedWallpaperId: String = "wp_obsidian_pure",
    val glassStyle: GlassStyle = GlassStyle.SMOKED_GLASS,
    val blocks: List<BlockPlacement> = emptyList()
) {
    fun toJson(): String = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("category", category)
        put("isBuiltIn", isBuiltIn)
        put("createdAt", createdAt)
        put("linkedClockId", linkedClockId)
        put("linkedWallpaperId", linkedWallpaperId)
        put("glassStyle", glassStyle.name)
        put("blocks", JSONArray().apply { blocks.forEach { put(it.toJson()) } })
    }.toString()

    companion object {
        fun fromJson(raw: String): LayoutSpec? = runCatching {
            val obj = JSONObject(raw)
            val arr = obj.optJSONArray("blocks") ?: JSONArray()
            val blocks = (0 until arr.length()).mapNotNull { i -> BlockPlacement.fromJson(arr.getJSONObject(i)) }
            LayoutSpec(
                id = obj.getString("id"),
                name = obj.optString("name", "Custom Layout"),
                category = obj.optString("category", "Custom"),
                isBuiltIn = obj.optBoolean("isBuiltIn", false),
                createdAt = obj.optLong("createdAt", 0L),
                linkedClockId = obj.optString("linkedClockId", "tpl_obsidian_tabular"),
                linkedWallpaperId = obj.optString("linkedWallpaperId", "wp_obsidian_pure"),
                glassStyle = runCatching { GlassStyle.valueOf(obj.optString("glassStyle")) }.getOrDefault(GlassStyle.SMOKED_GLASS),
                blocks = blocks
            )
        }.getOrNull()
    }
}
