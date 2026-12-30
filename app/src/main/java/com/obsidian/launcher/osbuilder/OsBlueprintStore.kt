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

enum class OsSurfaceType(val label: String) {
    HOME("Home"),
    APPS_DRAWER("Apps"),
    SYSTEM_PANEL("System"),
    COMPASS_VIEW("Compass")
}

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
                slotX = obj.getDouble("slotX").toFloat().coerceIn(0.08f, 0.92f),
                slotY = obj.getDouble("slotY").toFloat().coerceIn(0.05f, 0.95f),
                scale = obj.optDouble("scale", 1.0).toFloat().coerceIn(0.70f, 1.35f),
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
    val surface: OsSurfaceType = OsSurfaceType.HOME,
    val gridSnapStep: Float = 0.05f,
    val pages: List<OsScreenPage>
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("surface", surface.name)
        put("gridSnapStep", gridSnapStep.toDouble())
        put("pages", JSONArray().apply { pages.forEach { put(it.toJson()) } })
    }

    companion object {
        fun fromJson(raw: String, fallbackSurface: OsSurfaceType = OsSurfaceType.HOME): OsBlueprint? = runCatching {
            val obj = JSONObject(raw)
            val surf = runCatching { OsSurfaceType.valueOf(obj.optString("surface", fallbackSurface.name)) }
                .getOrDefault(fallbackSurface)
            val arr = obj.getJSONArray("pages")
            val parsedPages = (0 until arr.length()).mapNotNull { OsScreenPage.fromJson(arr.getJSONObject(it)) }
                .sortedBy { it.orderIndex }
            val safePages = if (parsedPages.isEmpty()) factoryDefault(surf).pages else parsedPages
            OsBlueprint(
                id = obj.getString("id"),
                name = obj.getString("name"),
                surface = surf,
                gridSnapStep = obj.optDouble("gridSnapStep", 0.05).toFloat().coerceIn(0f, 0.2f),
                pages = safePages
            )
        }.getOrNull()

        fun factoryDefault(surface: OsSurfaceType = OsSurfaceType.HOME): OsBlueprint = when (surface) {
            OsSurfaceType.HOME -> OsBlueprint(
                id = "bp_home_default",
                name = "Aero Dark v1",
                surface = OsSurfaceType.HOME,
                gridSnapStep = 0.05f,
                pages = listOf(
                    OsScreenPage(
                        id = "pg_home_0",
                        title = "Main Home",
                        orderIndex = 0,
                        modules = listOf(
                            OsModuleNode("m_island", OsModuleType.DYNAMIC_ISLAND, 0.50f, 0.05f, 1.00f, 5),
                            OsModuleNode("m_compass", OsModuleType.COMPASS, 0.86f, 0.09f, 0.95f, 3),
                            OsModuleNode("m_clock", OsModuleType.CLOCK, 0.50f, 0.22f, 1.05f, 2),
                            OsModuleNode("m_quote", OsModuleType.DAILY_QUOTE, 0.50f, 0.83f, 1.00f, 1),
                            OsModuleNode("m_voice", OsModuleType.VOICE_ORB, 0.18f, 0.93f, 1.00f, 4),
                            OsModuleNode("m_search", OsModuleType.SEARCH_BAR, 0.60f, 0.93f, 1.00f, 4)
                        )
                    ),
                    OsScreenPage(
                        id = "pg_home_1",
                        title = "Control Deck",
                        orderIndex = 1,
                        modules = listOf(
                            OsModuleNode("m_bat", OsModuleType.BATTERY_STATUS, 0.50f, 0.12f, 1.00f, 2),
                            OsModuleNode("m_toggles", OsModuleType.QUICK_TOGGLES, 0.50f, 0.30f, 1.00f, 2),
                            OsModuleNode("m_media", OsModuleType.MEDIA_CARD, 0.50f, 0.50f, 1.00f, 2),
                            OsModuleNode("m_dock", OsModuleType.APP_DOCK, 0.50f, 0.78f, 1.00f, 3)
                        )
                    ),
                    OsScreenPage(
                        id = "pg_home_2",
                        title = "Focus Bay",
                        orderIndex = 2,
                        modules = listOf(
                            OsModuleNode("m_fclock", OsModuleType.CLOCK, 0.50f, 0.18f, 0.95f, 2),
                            OsModuleNode("m_focus", OsModuleType.FOCUS_TIMER, 0.50f, 0.45f, 1.10f, 3),
                            OsModuleNode("m_note", OsModuleType.NOTE_PIN, 0.50f, 0.72f, 1.00f, 2)
                        )
                    )
                )
            )
            OsSurfaceType.APPS_DRAWER -> OsBlueprint(
                id = "bp_apps_default",
                name = "Apps Deck",
                surface = OsSurfaceType.APPS_DRAWER,
                gridSnapStep = 0.05f,
                pages = listOf(
                    OsScreenPage(
                        id = "pg_apps_0",
                        title = "Apps Deck",
                        orderIndex = 0,
                        modules = listOf(
                            OsModuleNode("m_asearch", OsModuleType.SEARCH_BAR, 0.50f, 0.10f, 1.00f, 4),
                            OsModuleNode("m_adock", OsModuleType.APP_DOCK, 0.50f, 0.22f, 1.00f, 3),
                            OsModuleNode("m_abat", OsModuleType.BATTERY_STATUS, 0.50f, 0.92f, 0.90f, 2)
                        )
                    )
                )
            )
            OsSurfaceType.SYSTEM_PANEL -> OsBlueprint(
                id = "bp_sys_default",
                name = "System Deck",
                surface = OsSurfaceType.SYSTEM_PANEL,
                gridSnapStep = 0.05f,
                pages = listOf(
                    OsScreenPage(
                        id = "pg_sys_0",
                        title = "System Deck",
                        orderIndex = 0,
                        modules = listOf(
                            OsModuleNode("m_sbat", OsModuleType.BATTERY_STATUS, 0.50f, 0.10f, 1.05f, 3),
                            OsModuleNode("m_stog", OsModuleType.QUICK_TOGGLES, 0.50f, 0.28f, 1.05f, 3),
                            OsModuleNode("m_smedia", OsModuleType.MEDIA_CARD, 0.50f, 0.48f, 1.00f, 2),
                            OsModuleNode("m_sfocus", OsModuleType.FOCUS_TIMER, 0.50f, 0.68f, 1.00f, 2)
                        )
                    )
                )
            )
            OsSurfaceType.COMPASS_VIEW -> OsBlueprint(
                id = "bp_comp_default",
                name = "Compass Deck",
                surface = OsSurfaceType.COMPASS_VIEW,
                gridSnapStep = 0.05f,
                pages = listOf(
                    OsScreenPage(
                        id = "pg_comp_0",
                        title = "Compass Deck",
                        orderIndex = 0,
                        modules = listOf(
                            OsModuleNode("m_ccomp", OsModuleType.COMPASS, 0.50f, 0.38f, 1.30f, 4),
                            OsModuleNode("m_cclock", OsModuleType.CLOCK, 0.50f, 0.72f, 0.95f, 2),
                            OsModuleNode("m_cquote", OsModuleType.DAILY_QUOTE, 0.50f, 0.86f, 0.95f, 1)
                        )
                    )
                )
            )
        }
    }
}

object OsBlueprintStore {
    private const val PREFS_NAME = "obsidian_os_blueprints"
    private const val KEY_SAVED = "saved_profiles_json"

    private var prefs: SharedPreferences? = null
    private val undoMap = mutableMapOf<OsSurfaceType, ArrayDeque<OsBlueprint>>()
    private val redoMap = mutableMapOf<OsSurfaceType, ArrayDeque<OsBlueprint>>()

    private val _activeSurface = MutableStateFlow(OsSurfaceType.HOME)
    val activeSurface: StateFlow<OsSurfaceType> = _activeSurface.asStateFlow()

    private val _surfaceBlueprints = MutableStateFlow(
        OsSurfaceType.entries.associateWith { OsBlueprint.factoryDefault(it) }
    )

    private val _activeBlueprint = MutableStateFlow(OsBlueprint.factoryDefault(OsSurfaceType.HOME))
    val activeBlueprint: StateFlow<OsBlueprint> = _activeBlueprint.asStateFlow()

    private val _savedBlueprints = MutableStateFlow<List<OsBlueprint>>(emptyList())
    val savedBlueprints: StateFlow<List<OsBlueprint>> = _savedBlueprints.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        val loaded = OsSurfaceType.entries.associateWith { surf ->
            val raw = sp.getString("active_${surf.name}_v2", null)
            (raw?.let { OsBlueprint.fromJson(it, surf) }) ?: OsBlueprint.factoryDefault(surf)
        }
        _surfaceBlueprints.value = loaded
        _activeBlueprint.value = loaded[_activeSurface.value] ?: OsBlueprint.factoryDefault(_activeSurface.value)

        sp.getString(KEY_SAVED, null)?.let { raw ->
            runCatching {
                val arr = JSONArray(raw)
                _savedBlueprints.value = (0 until arr.length()).mapNotNull {
                    OsBlueprint.fromJson(arr.getJSONObject(it).toString())
                }
            }
        }
    }

    fun blueprintFor(surface: OsSurfaceType): OsBlueprint =
        _surfaceBlueprints.value[surface] ?: OsBlueprint.factoryDefault(surface)

    fun blueprintFlow(surface: OsSurfaceType): StateFlow<OsBlueprint> =
        if (surface == _activeSurface.value) activeBlueprint else MutableStateFlow(blueprintFor(surface)).asStateFlow()

    fun setSurface(surface: OsSurfaceType) {
        _activeSurface.value = surface
        _activeBlueprint.value = blueprintFor(surface)
    }

    private fun mutate(transform: (OsBlueprint) -> OsBlueprint) {
        val surf = _activeSurface.value
        val prev = _activeBlueprint.value
        val next = transform(prev)
        if (next == prev) return
        val uq = undoMap.getOrPut(surf) { ArrayDeque() }
        uq.addLast(prev)
        if (uq.size > 20) uq.removeFirst()
        redoMap.getOrPut(surf) { ArrayDeque() }.clear()
        _activeBlueprint.value = next
        _surfaceBlueprints.value = _surfaceBlueprints.value + (surf to next)
    }

    fun canUndo(): Boolean = undoMap[_activeSurface.value]?.isNotEmpty() == true
    fun canRedo(): Boolean = redoMap[_activeSurface.value]?.isNotEmpty() == true

    fun undo() {
        val surf = _activeSurface.value
        val prev = undoMap[surf]?.removeLastOrNull() ?: return
        redoMap.getOrPut(surf) { ArrayDeque() }.addLast(_activeBlueprint.value)
        _activeBlueprint.value = prev
        _surfaceBlueprints.value = _surfaceBlueprints.value + (surf to prev)
    }

    fun redo() {
        val surf = _activeSurface.value
        val next = redoMap[surf]?.removeLastOrNull() ?: return
        undoMap.getOrPut(surf) { ArrayDeque() }.addLast(_activeBlueprint.value)
        _activeBlueprint.value = next
        _surfaceBlueprints.value = _surfaceBlueprints.value + (surf to next)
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
                id = "pg_${System.currentTimeMillis()}",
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

    fun addModule(pageId: String, type: OsModuleType) {
        mutate { bp ->
            val node = OsModuleNode(
                id = "mod_${System.currentTimeMillis()}_${type.name}",
                type = type,
                slotX = 0.50f,
                slotY = 0.50f,
                scale = 1.0f,
                zIndex = 2
            )
            bp.copy(
                pages = bp.pages.map { p ->
                    if (p.id == pageId) p.copy(modules = p.modules + node) else p
                }
            )
        }
    }

    fun applyTemplateToPage(pageId: String, modules: List<OsModuleNode>) {
        mutate { bp ->
            val stamped = modules.mapIndexed { idx, m ->
                m.copy(id = "tpl_${System.currentTimeMillis()}_${idx}_${m.type.name}")
            }
            bp.copy(
                pages = bp.pages.map { p ->
                    if (p.id == pageId) p.copy(modules = stamped) else p
                }
            )
        }
    }

    fun addComboToPage(pageId: String, modules: List<OsModuleNode>) {
        mutate { bp ->
            val stamped = modules.mapIndexed { idx, m ->
                m.copy(id = "cmb_${System.currentTimeMillis()}_${idx}_${m.type.name}")
            }
            bp.copy(
                pages = bp.pages.map { p ->
                    if (p.id == pageId) p.copy(modules = p.modules + stamped) else p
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
        val next = listOf(saved) + _savedBlueprints.value.filterNot { it.name == clean && it.surface == saved.surface }
        _savedBlueprints.value = next
        persistSaved(next)
    }

    fun loadBlueprint(id: String) {
        val found = _savedBlueprints.value.firstOrNull { it.id == id } ?: return
        _activeSurface.value = found.surface
        mutate { found }
    }

    fun resetToFactoryDefault() {
        mutate { OsBlueprint.factoryDefault(_activeSurface.value) }
    }

    fun applyToHome(context: Context) {
        init(context)
        val surf = _activeSurface.value
        val bp = _activeBlueprint.value
        prefs?.edit()?.putString("active_${surf.name}_v2", bp.toJson().toString())?.apply()
        ObsidianStateBus.bumpRevision("OS Applied ✓")
    }

    private fun persistSaved(list: List<OsBlueprint>) {
        val arr = JSONArray().apply { list.forEach { put(it.toJson()) } }
        prefs?.edit()?.putString(KEY_SAVED, arr.toString())?.apply()
    }

    fun snap(value: Float, step: Float): Float {
        if (step <= 0f) return value.coerceIn(0.08f, 0.92f)
        return ((value / step).roundToInt() * step).coerceIn(0.08f, 0.92f)
    }
}
