package com.obsidian.launcher.osbuilder

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import com.obsidian.launcher.studio.ObsidianStateBus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

enum class OsModuleType(val label: String) {
    CLOCK("Clock"),
    COMPASS("Compass"),
    DYNAMIC_ISLAND("Dynamic Island"),
    DAILY_QUOTE("Daily Quote"),
    SEARCH_BAR("Search Bar"),
    VOICE_ORB("Voice Orb"),
    APP_DOCK("App Dock"),
    BATTERY_STATUS("Battery"),
    QUICK_TOGGLES("Quick Toggles"),
    FOCUS_TIMER("Focus Timer"),
    MEDIA_CARD("Media Strip"),
    NOTE_PIN("Pinned Note")
}

@Immutable
data class OsModuleNode(
    val id: String,
    val type: OsModuleType,
    val slotX: Float,
    val slotY: Float,
    val scale: Float = 1f,
    val zIndex: Int = 0,
    val locked: Boolean = false,
    val visible: Boolean = true
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("type", type.name)
        put("slotX", slotX.toDouble())
        put("slotY", slotY.toDouble())
        put("scale", scale.toDouble())
        put("zIndex", zIndex)
        put("locked", locked)
        put("visible", visible)
    }

    companion object {
        fun fromJson(obj: JSONObject): OsModuleNode? = runCatching {
            OsModuleNode(
                id = obj.getString("id"),
                type = OsModuleType.valueOf(obj.getString("type")),
                slotX = obj.getDouble("slotX").toFloat().coerceIn(0f, 1f),
                slotY = obj.getDouble("slotY").toFloat().coerceIn(0f, 1f),
                scale = obj.optDouble("scale", 1.0).toFloat().coerceIn(0.7f, 1.35f),
                zIndex = obj.optInt("zIndex", 0),
                locked = obj.optBoolean("locked", false),
                visible = obj.optBoolean("visible", true)
            )
        }.getOrNull()
    }
}

@Immutable
data class OsScreenPage(
    val id: String,
    val title: String,
    val orderIndex: Int,
    val modules: List<OsModuleNode>
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("orderIndex", orderIndex)
        put("modules", JSONArray().apply { modules.forEach { put(it.toJson()) } })
    }

    companion object {
        fun fromJson(obj: JSONObject): OsScreenPage? = runCatching {
            val arr = obj.getJSONArray("modules")
            val mods = (0 until arr.length()).mapNotNull { OsModuleNode.fromJson(arr.getJSONObject(it)) }
            OsScreenPage(
                id = obj.getString("id"),
                title = obj.getString("title"),
                orderIndex = obj.optInt("orderIndex", 0),
                modules = mods
            )
        }.getOrNull()
    }
}

@Immutable
data class OsBlueprint(
    val id: String,
    val name: String,
    val gridSnapStep: Float = 0.05f,
    val pages: List<OsScreenPage>
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("gridSnapStep", gridSnapStep.toDouble())
        put("pages", JSONArray().apply { pages.forEach { put(it.toJson()) } })
    }

    companion object {
        fun fromJson(raw: String): OsBlueprint? = runCatching {
            val obj = JSONObject(raw)
            val arr = obj.getJSONArray("pages")
            val pages = (0 until arr.length()).mapNotNull { OsScreenPage.fromJson(arr.getJSONObject(it)) }
                .sortedBy { it.orderIndex }
            if (pages.isEmpty()) return null
            OsBlueprint(
                id = obj.getString("id"),
                name = obj.getString("name"),
                gridSnapStep = obj.optDouble("gridSnapStep", 0.05).toFloat().coerceIn(0f, 0.2f),
                pages = pages
            )
        }.getOrNull()

        fun factoryDefault(): OsBlueprint = OsBlueprint(
            id = "os_default",
            name = "Obsidian Aero",
            gridSnapStep = 0.05f,
            pages = listOf(
                OsScreenPage(
                    id = "page_home",
                    title = "Main Home",
                    orderIndex = 0,
                    modules = listOf(
                        OsModuleNode("m_island", OsModuleType.DYNAMIC_ISLAND, 0.50f, 0.06f, 1.0f, 2),
                        OsModuleNode("m_compass", OsModuleType.COMPASS, 0.86f, 0.14f, 1.0f, 1),
                        OsModuleNode("m_clock", OsModuleType.CLOCK, 0.50f, 0.36f, 1.0f, 1),
                        OsModuleNode("m_quote", OsModuleType.DAILY_QUOTE, 0.50f, 0.54f, 1.0f, 1),
                        OsModuleNode("m_search", OsModuleType.SEARCH_BAR, 0.50f, 0.84f, 1.0f, 1),
                        OsModuleNode("m_dock", OsModuleType.APP_DOCK, 0.50f, 0.93f, 1.0f, 2)
                    )
                ),
                OsScreenPage(
                    id = "page_deck",
                    title = "Control Deck",
                    orderIndex = 1,
                    modules = listOf(
                        OsModuleNode("m_bat", OsModuleType.BATTERY_STATUS, 0.50f, 0.18f, 1.0f, 1),
                        OsModuleNode("m_toggles", OsModuleType.QUICK_TOGGLES, 0.50f, 0.34f, 1.0f, 1),
                        OsModuleNode("m_focus", OsModuleType.FOCUS_TIMER, 0.50f, 0.52f, 1.0f, 1),
                        OsModuleNode("m_note", OsModuleType.NOTE_PIN, 0.50f, 0.70f, 1.0f, 1)
                    )
                )
            )
        )
    }
}

object OsBlueprintStore {
    private const val PREFS_NAME = "obsidian_os_blueprints"
    private const val KEY_ACTIVE = "active_blueprint"
    private const val KEY_SAVED = "saved_blueprints"

    private var prefs: SharedPreferences? = null
    private val undoStack = ArrayDeque<OsBlueprint>()
    private val redoStack = ArrayDeque<OsBlueprint>()

    private val _activeBlueprint = MutableStateFlow(OsBlueprint.factoryDefault())
    val activeBlueprint: StateFlow<OsBlueprint> = _activeBlueprint.asStateFlow()

    private val _savedBlueprints = MutableStateFlow<List<OsBlueprint>>(emptyList())
    val savedBlueprints: StateFlow<List<OsBlueprint>> = _savedBlueprints.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        sp.getString(KEY_ACTIVE, null)?.let { raw ->
            OsBlueprint.fromJson(raw)?.let { _activeBlueprint.value = it }
        }
        sp.getString(KEY_SAVED, null)?.let { raw ->
            runCatching {
                val arr = JSONArray(raw)
                _savedBlueprints.value = (0 until arr.length()).mapNotNull {
                    OsBlueprint.fromJson(arr.getJSONObject(it).toString())
                }
            }
        }
    }

    private fun mutate(transform: (OsBlueprint) -> OsBlueprint) {
        val prev = _activeBlueprint.value
        val next = transform(prev)
        if (next == prev) return
        undoStack.addLast(prev)
        if (undoStack.size > 20) undoStack.removeFirst()
        redoStack.clear()
        _activeBlueprint.value = next
    }

    fun canUndo(): Boolean = undoStack.isNotEmpty()
    fun canRedo(): Boolean = redoStack.isNotEmpty()

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(_activeBlueprint.value)
        _activeBlueprint.value = prev
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(_activeBlueprint.value)
        _activeBlueprint.value = next
    }

    fun setSnapStep(step: Float) {
        mutate { it.copy(gridSnapStep = step) }
    }

    fun renameBlueprint(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        mutate { it.copy(name = clean) }
    }

    fun addPage() {
        mutate { bp ->
            val idx = bp.pages.size
            val newPage = OsScreenPage(
                id = "page_${System.currentTimeMillis()}",
                title = "Screen ${idx + 1}",
                orderIndex = idx,
                modules = emptyList()
            )
            bp.copy(pages = bp.pages + newPage)
        }
    }

    fun removePage(pageId: String) {
        mutate { bp ->
            if (bp.pages.size <= 1) return@mutate bp
            val next = bp.pages.filterNot { it.id == pageId }
                .mapIndexed { i, p -> p.copy(orderIndex = i) }
            bp.copy(pages = next)
        }
    }

    fun reorderPage(fromIdx: Int, toIdx: Int) {
        mutate { bp ->
            if (fromIdx !in bp.pages.indices || toIdx !in bp.pages.indices || fromIdx == toIdx) return@mutate bp
            val list = bp.pages.toMutableList()
            val item = list.removeAt(fromIdx)
            list.add(toIdx, item)
            bp.copy(pages = list.mapIndexed { i, p -> p.copy(orderIndex = i) })
        }
    }

    fun renamePage(pageId: String, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        mutate { bp ->
            bp.copy(pages = bp.pages.map { if (it.id == pageId) it.copy(title = clean) else it })
        }
    }

    fun addModule(pageId: String, type: OsModuleType) {
        mutate { bp ->
            val node = OsModuleNode(
                id = "mod_${System.currentTimeMillis()}_${type.name}",
                type = type,
                slotX = 0.50f,
                slotY = 0.50f,
                scale = 1.0f,
                zIndex = 1
            )
            bp.copy(
                pages = bp.pages.map { p ->
                    if (p.id == pageId) p.copy(modules = p.modules + node) else p
                }
            )
        }
    }

    fun removeModule(pageId: String, nodeId: String) {
        mutate { bp ->
            bp.copy(
                pages = bp.pages.map { p ->
                    if (p.id == pageId) p.copy(modules = p.modules.filterNot { it.id == nodeId }) else p
                }
            )
        }
    }

    fun updateNode(pageId: String, node: OsModuleNode) {
        mutate { bp ->
            bp.copy(
                pages = bp.pages.map { p ->
                    if (p.id == pageId) {
                        p.copy(modules = p.modules.map { if (it.id == node.id) node else it })
                    } else p
                }
            )
        }
    }

    fun toggleLock(pageId: String, nodeId: String) {
        mutate { bp ->
            bp.copy(
                pages = bp.pages.map { p ->
                    if (p.id == pageId) {
                        p.copy(modules = p.modules.map { if (it.id == nodeId) it.copy(locked = !it.locked) else it })
                    } else p
                }
            )
        }
    }

    fun bringForward(pageId: String, nodeId: String) {
        mutate { bp ->
            bp.copy(
                pages = bp.pages.map { p ->
                    if (p.id == pageId) {
                        val maxZ = (p.modules.maxOfOrNull { it.zIndex } ?: 0) + 1
                        p.copy(modules = p.modules.map { if (it.id == nodeId) it.copy(zIndex = maxZ) else it })
                    } else p
                }
            )
        }
    }

    fun sendBackward(pageId: String, nodeId: String) {
        mutate { bp ->
            bp.copy(
                pages = bp.pages.map { p ->
                    if (p.id == pageId) {
                        p.copy(modules = p.modules.map { if (it.id == nodeId) it.copy(zIndex = (it.zIndex - 1).coerceAtLeast(0)) else it })
                    } else p
                }
            )
        }
    }

    fun saveBlueprint(name: String) {
        val clean = name.trim().ifEmpty { _activeBlueprint.value.name }
        val saved = _activeBlueprint.value.copy(
            id = "os_${System.currentTimeMillis()}",
            name = clean
        )
        val next = listOf(saved) + _savedBlueprints.value.filterNot { it.name == clean }
        _savedBlueprints.value = next
        persistSaved(next)
    }

    fun loadBlueprint(id: String) {
        val found = _savedBlueprints.value.firstOrNull { it.id == id } ?: return
        mutate { found }
    }

    fun deleteSavedBlueprint(id: String) {
        val next = _savedBlueprints.value.filterNot { it.id == id }
        _savedBlueprints.value = next
        persistSaved(next)
    }

    fun resetToFactoryDefault() {
        mutate { OsBlueprint.factoryDefault() }
    }

    fun applyToHome(context: Context) {
        init(context)
        prefs?.edit()?.putString(KEY_ACTIVE, _activeBlueprint.value.toJson().toString())?.apply()
        ObsidianStateBus.bumpRevision("OS Applied ✓")
    }

    private fun persistSaved(list: List<OsBlueprint>) {
        val arr = JSONArray().apply { list.forEach { put(it.toJson()) } }
        prefs?.edit()?.putString(KEY_SAVED, arr.toString())?.apply()
    }

    fun snap(value: Float, step: Float): Float {
        if (step <= 0f) return value.coerceIn(0.05f, 0.95f)
        return ((value / step).roundToInt() * step).coerceIn(0.05f, 0.95f)
    }
}
