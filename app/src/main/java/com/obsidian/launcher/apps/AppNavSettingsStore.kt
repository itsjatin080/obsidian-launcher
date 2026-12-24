package com.obsidian.launcher.apps

import android.content.Context
import android.content.SharedPreferences
import android.provider.Settings
import com.obsidian.launcher.studio.ObsidianStateBus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

enum class DrawerTemplate(val label: String, val tag: String) {
    OBSIDIAN_LIST_AZ("Obsidian List A-Z", "Monochrome + Scrub"),
    MINIMAL_TEXT_ONLY("Minimal Text-Only", "Zero Icons"),
    CRYSTAL_GRID_4X("Crystal Grid 4x", "Glass Tiles"),
    DENSE_POWER_5X("Dense Power 5x", "Compact 5-Col"),
    BENTO_GLASS_CARDS("Bento Glass Cards", "Grouped Cards"),
    THUMB_BOTTOM_SHEET("Thumb Bottom Sheet", "1-Hand Reach"),
    SEARCH_FIRST_HUD("Search-First HUD", "Instant Fuzzy"),
    PAGED_HORIZONTAL("Paged Horizontal", "Swipe Pages"),
    TERMINAL_MONO_INDEX("Terminal Mono Index", "01. Numbered"),
    LARGE_ACCESSIBLE_3X("Large 3x Grid", "Bold Labels"),
    ALL_ON_HOME_DOCK("All-on-Home Dock", "Zero Drawer"),
    SPLIT_SIDEBAR_RAIL("Split Sidebar Rail", "Category Rail")
}

enum class AppOpenMode(val label: String, val subtitle: String) {
    BUTTON_DRAWER("Apps Button", "Tap pill on Home"),
    ALL_ON_HOME("All on Home", "Grid right on Home"),
    SEARCH_FIRST("Search First", "Instant fuzzy search"),
    SWIPE_VERTICAL_LIST("Vertical List", "A-Z scrollable list"),
    SWIPE_PAGED_GRID("Paged Grid", "Classic swipe pages"),
    BOTTOM_SHEET_POPUP("Bottom Sheet", "Quick half-sheet")
}

enum class IconStyle(val label: String) {
    MONOCHROME("Monochrome"),
    MONOCHROME_ACCENT("Mono Accent"),
    ORIGINAL_COLOR("Original"),
    MINIMAL_OUTLINE("Outline"),
    GLASS_BADGE("Glass Badge"),
    TEXT_ONLY("Text-Only"),
    MONO_INITIAL("Initial Letter")
}

enum class IconShape(val label: String) {
    CIRCLE("Circle"),
    SQUIRCLE("Squircle"),
    ROUNDED_SQUARE("Rounded"),
    SHARP_SQUARE("Sharp"),
    PILL("Pill"),
    HEXAGON("Hexagon"),
    DIAMOND_CUT("Diamond")
}

enum class AppSortMode(val label: String) {
    A_TO_Z("A–Z"),
    Z_TO_A("Z–A"),
    MOST_USED("Most Used"),
    RECENT("Recent"),
    BY_CATEGORY("Category"),
    CUSTOM("Custom")
}

enum class TransitionStyle(val label: String) {
    LIQUID_ZOOM("Liquid Zoom"),
    GLASS_FADE("Glass Fade"),
    SLIDE_UP("Slide Up"),
    INSTANT_NONE("Instant")
}

enum class GestureAction(val label: String) {
    NONE("None (Disabled)"),
    OPEN_APPS("Open Apps"),
    OPEN_SEARCH("Open Search"),
    OPEN_CONTROL_CENTER("Control Center"),
    LOCK_SCREEN("Lock Screen"),
    OPEN_VAULT("Notification Vault"),
    OPEN_OBSIDIAN_LINK("Obsidian Link"),
    OPEN_STUDIO("Obsidian Studio")
}

enum class MotionMode(val label: String) {
    OFF_INSTANT("Off (Instant)"),
    REDUCED("Minimal"),
    FULL_120HZ("120Hz Smooth")
}

data class AppFolder(
    val id: String,
    val name: String,
    val packageNames: List<String> = emptyList()
)

data class AppNavSettings(
    val appOpenMode: AppOpenMode = AppOpenMode.BUTTON_DRAWER,
    val drawerTemplate: DrawerTemplate = DrawerTemplate.OBSIDIAN_LIST_AZ,
    val gridColumns: Int = 4,
    val iconStyle: IconStyle = IconStyle.MONOCHROME,
    val iconShape: IconShape = IconShape.SQUIRCLE,
    val iconSizeDp: Int = 46,
    val horizontalSpacingDp: Int = 12,
    val verticalSpacingDp: Int = 12,
    val appLabelSizeSp: Int = 13,
    val drawerBgOpacity: Float = 0.96f,
    val showAppLabels: Boolean = true,
    val showAzScrubWheel: Boolean = true,
    val showCategoryTabs: Boolean = true,
    val appSortMode: AppSortMode = AppSortMode.A_TO_Z,
    val transitionStyle: TransitionStyle = TransitionStyle.LIQUID_ZOOM,
    val animationSpeed: Float = 1.0f,
    val uiTextScale: Float = 1.0f,
    val swipeUpAction: GestureAction = GestureAction.OPEN_APPS,
    val swipeDownAction: GestureAction = GestureAction.OPEN_CONTROL_CENTER,
    val doubleTapAction: GestureAction = GestureAction.LOCK_SCREEN,
    val disableAllSwipes: Boolean = false,
    val showDedicatedAppsButtonOnHome: Boolean = true,
    val foldersJson: String = "[]",
    val motionMode: MotionMode = MotionMode.FULL_120HZ,
    val respectSystemReduceMotion: Boolean = true
) {
    fun effectiveMotionMode(context: Context): MotionMode {
        if (respectSystemReduceMotion) {
            val scale = runCatching {
                Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
            }.getOrDefault(1f)
            if (scale <= 0f) return MotionMode.OFF_INSTANT
        }
        return motionMode
    }
    fun parsedFolders(): List<AppFolder> = runCatching {
        val arr = JSONArray(foldersJson)
        List(arr.length()) { idx ->
            val obj = arr.getJSONObject(idx)
            val pkgsArr = obj.optJSONArray("packageNames") ?: JSONArray()
            val pkgs = List(pkgsArr.length()) { pIdx -> pkgsArr.optString(pIdx) }.filter { it.isNotBlank() }
            AppFolder(
                id = obj.optString("id", "folder_$idx"),
                name = obj.optString("name", "Folder"),
                packageNames = pkgs
            )
        }
    }.getOrElse { emptyList() }

    fun toJson(): String = JSONObject().apply {
        put("appOpenMode", appOpenMode.name)
        put("gridColumns", gridColumns)
        put("iconStyle", iconStyle.name)
        put("iconShape", iconShape.name)
        put("iconSizeDp", iconSizeDp)
        put("showAppLabels", showAppLabels)
        put("showAzScrubWheel", showAzScrubWheel)
        put("showCategoryTabs", showCategoryTabs)
        put("appSortMode", appSortMode.name)
        put("transitionStyle", transitionStyle.name)
        put("animationSpeed", animationSpeed.toDouble())
        put("uiTextScale", uiTextScale.toDouble())
        put("swipeUpAction", swipeUpAction.name)
        put("swipeDownAction", swipeDownAction.name)
        put("doubleTapAction", doubleTapAction.name)
        put("disableAllSwipes", disableAllSwipes)
        put("showDedicatedAppsButtonOnHome", showDedicatedAppsButtonOnHome)
        put("foldersJson", foldersJson)
        put("motionMode", motionMode.name)
        put("respectSystemReduceMotion", respectSystemReduceMotion)
    }.toString()

    companion object {
        fun fromJson(raw: String?): AppNavSettings {
            if (raw.isNullOrBlank()) return AppNavSettings()
            return runCatching {
                val obj = JSONObject(raw)
                AppNavSettings(
                    appOpenMode = runCatching { AppOpenMode.valueOf(obj.optString("appOpenMode")) }
                        .getOrDefault(AppOpenMode.BUTTON_DRAWER),
                    gridColumns = obj.optInt("gridColumns", 4).coerceIn(3, 5),
                    iconStyle = runCatching { IconStyle.valueOf(obj.optString("iconStyle")) }
                        .getOrDefault(IconStyle.MONOCHROME),
                    iconShape = runCatching { IconShape.valueOf(obj.optString("iconShape")) }
                        .getOrDefault(IconShape.SQUIRCLE),
                    iconSizeDp = obj.optInt("iconSizeDp", 46).coerceIn(36, 60),
                    showAppLabels = obj.optBoolean("showAppLabels", true),
                    showAzScrubWheel = obj.optBoolean("showAzScrubWheel", true),
                    showCategoryTabs = obj.optBoolean("showCategoryTabs", true),
                    appSortMode = runCatching { AppSortMode.valueOf(obj.optString("appSortMode")) }
                        .getOrDefault(AppSortMode.A_TO_Z),
                    transitionStyle = runCatching { TransitionStyle.valueOf(obj.optString("transitionStyle")) }
                        .getOrDefault(TransitionStyle.LIQUID_ZOOM),
                    animationSpeed = obj.optDouble("animationSpeed", 1.0).toFloat().coerceIn(0f, 1.5f),
                    uiTextScale = obj.optDouble("uiTextScale", 1.0).toFloat().coerceIn(0.85f, 1.20f),
                    swipeUpAction = runCatching { GestureAction.valueOf(obj.optString("swipeUpAction")) }
                        .getOrDefault(GestureAction.OPEN_APPS),
                    swipeDownAction = runCatching { GestureAction.valueOf(obj.optString("swipeDownAction")) }
                        .getOrDefault(GestureAction.OPEN_CONTROL_CENTER),
                    doubleTapAction = runCatching { GestureAction.valueOf(obj.optString("doubleTapAction")) }
                        .getOrDefault(GestureAction.LOCK_SCREEN),
                    disableAllSwipes = obj.optBoolean("disableAllSwipes", false),
                    showDedicatedAppsButtonOnHome = obj.optBoolean("showDedicatedAppsButtonOnHome", true),
                    foldersJson = obj.optString("foldersJson", "[]"),
                    motionMode = runCatching { MotionMode.valueOf(obj.optString("motionMode")) }
                        .getOrDefault(MotionMode.FULL_120HZ),
                    respectSystemReduceMotion = obj.optBoolean("respectSystemReduceMotion", true)
                )
            }.getOrElse { AppNavSettings() }
        }

        fun encodeFolders(folders: List<AppFolder>): String {
            val arr = JSONArray()
            folders.forEach { folder ->
                arr.put(JSONObject().apply {
                    put("id", folder.id)
                    put("name", folder.name)
                    put("packageNames", JSONArray(folder.packageNames))
                })
            }
            return arr.toString()
        }
    }
}

object AppNavSettingsStore {
    private const val PREFS_NAME = "obsidian_app_nav_prefs"
    private const val KEY_SETTINGS = "app_nav_settings_json"

    private var prefs: SharedPreferences? = null
    private val _settings = MutableStateFlow(AppNavSettings())
    val settings: StateFlow<AppNavSettings> = _settings.asStateFlow()

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
        val raw = prefs?.getString(KEY_SETTINGS, null)
        _settings.value = AppNavSettings.fromJson(raw)
    }

    fun update(transform: (AppNavSettings) -> AppNavSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs?.edit()?.putString(KEY_SETTINGS, next.toJson())?.apply()
    }

    fun applyAndNotify() {
        prefs?.edit()?.putString(KEY_SETTINGS, _settings.value.toJson())?.apply()
        ObsidianStateBus.bumpRevision("Apps & Drawer Applied \u2713")
    }

    fun reset() {
        val def = AppNavSettings()
        _settings.value = def
        prefs?.edit()?.putString(KEY_SETTINGS, def.toJson())?.apply()
    }
}
