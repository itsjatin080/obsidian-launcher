package com.obsidian.launcher.motion

import android.content.Context
import android.content.SharedPreferences
import com.obsidian.launcher.apps.MotionMode
import com.obsidian.launcher.studio.ObsidianStateBus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

enum class MotionPack(val label: String, val tag: String) {
    OBSIDIAN_ZERO("Obsidian Zero", "0ms Instant Snap"),
    CINETIC_CUT("Cinetic Cut", "Editorial Cinema"),
    LIQUID_MERCURY("Liquid Mercury", "Fluid Glass"),
    CYBER_SNAP("Cyber Snap", "Razor Tactical"),
    GRAVITY_FLOAT("Gravity Float", "Calm Drift"),
    HYPER_120HZ("Hyper 120Hz", "Expressive Springs")
}

enum class ButtonTapAnim(val label: String) {
    SHIMMER_SWEEP("Shimmer Sweep"),
    MAGNETIC_PRESS("Magnetic Press"),
    RIPPLE_HALO("Ripple Halo"),
    TILT_3D_SHEEN("Tilt 3D Sheen"),
    BORDER_PULSE("Border Pulse"),
    INSTANT_FLASH("Instant Flash")
}

enum class ScreenTransAnim(val label: String) {
    CINETIC_DISSOLVE("Cinetic Dissolve"),
    SLIDE_PARALLAX("Slide Parallax"),
    DEPTH_ZOOM("Depth Zoom"),
    VERTICAL_GLIDE("Vertical Glide"),
    SHUTTER_CUT("Shutter Cut"),
    INSTANT_SNAP("Instant Snap")
}

enum class DrawerOpenAnim(val label: String) {
    STAGGER_CASCADE("Stagger Cascade"),
    GLASS_RISE("Glass Rise"),
    ORIGIN_EXPAND("Origin Expand"),
    BLINDS_REVEAL("Blinds Reveal"),
    FAN_ARC("Fan Arc"),
    INSTANT_POP("Instant Pop")
}

enum class ClockSwapAnim(val label: String) {
    ODOMETER_ROLL("Odometer Roll"),
    SOFT_CROSSFADE("Soft Crossfade"),
    FLIP_3D_FOLD("Flip 3D Fold"),
    BREATH_PULSE("Breath Pulse"),
    MATRIX_FLICKER("Matrix Flicker"),
    STATIC_CRISP("Static Crisp")
}

enum class IslandNotifAnim(val label: String) {
    MORPH_EXPAND("Morph Expand"),
    DROP_SETTLE("Drop Settle"),
    RIM_GLOW_SLIDE("Rim Glow Slide"),
    CENTER_UNFOLD("Center Unfold"),
    MAGNETIC_PEEK("Magnetic Peek"),
    INSTANT_BADGE("Instant Badge")
}

enum class VolumeCcAnim(val label: String) {
    RADIAL_ARC_BLOOM("Radial Arc Bloom"),
    STAGGER_TILES("Stagger Tiles"),
    EDGE_ELASTIC("Edge Elastic"),
    GLASS_VEIL("Glass Veil"),
    ORBIT_POP("Orbit Pop"),
    INSTANT_PANEL("Instant Panel")
}

enum class ApplyWallpaperAnim(val label: String) {
    LIQUID_REFRACTION_SWEEP("Refraction Sweep"),
    HORIZONTAL_WIPE("Horizontal Wipe"),
    IRIS_CIRCLE_REVEAL("Iris Reveal"),
    DIP_TO_BLACK("Dip to Black"),
    PRISM_SPLIT("Prism Split"),
    INSTANT_APPLY("Instant Apply")
}

enum class CompassNeedleAnim(val label: String) {
    FLUID_DAMPED("Fluid Damped"),
    TAUT_LOCK("Taut Lock"),
    MICRO_OVERSHOOT("Micro Overshoot"),
    STEPPED_TICK("Stepped Tick"),
    GYRO_SMOOTH("Gyro Smooth"),
    RAW_DIRECT("Raw Direct")
}

data class MotionSettings(
    val activePack: MotionPack = MotionPack.HYPER_120HZ,
    val buttonTap: ButtonTapAnim = ButtonTapAnim.SHIMMER_SWEEP,
    val screenTrans: ScreenTransAnim = ScreenTransAnim.CINETIC_DISSOLVE,
    val drawerOpen: DrawerOpenAnim = DrawerOpenAnim.GLASS_RISE,
    val clockSwap: ClockSwapAnim = ClockSwapAnim.SOFT_CROSSFADE,
    val islandNotif: IslandNotifAnim = IslandNotifAnim.MORPH_EXPAND,
    val volumeCc: VolumeCcAnim = VolumeCcAnim.RADIAL_ARC_BLOOM,
    val applyWallpaper: ApplyWallpaperAnim = ApplyWallpaperAnim.LIQUID_REFRACTION_SWEEP,
    val compassNeedle: CompassNeedleAnim = CompassNeedleAnim.FLUID_DAMPED,
    val masterMode: MotionMode = MotionMode.FULL_120HZ,
    val followAndroidReduceMotion: Boolean = true,
    val speedMultiplier: Float = 1.0f,
    val springDamping: Float = 0.72f,
    val springStiffness: Float = 520f,
    val hapticsOnAnim: Boolean = true
) {
    fun toJson(): String = JSONObject().apply {
        put("activePack", activePack.name)
        put("buttonTap", buttonTap.name)
        put("screenTrans", screenTrans.name)
        put("drawerOpen", drawerOpen.name)
        put("clockSwap", clockSwap.name)
        put("islandNotif", islandNotif.name)
        put("volumeCc", volumeCc.name)
        put("applyWallpaper", applyWallpaper.name)
        put("compassNeedle", compassNeedle.name)
        put("masterMode", masterMode.name)
        put("followAndroidReduceMotion", followAndroidReduceMotion)
        put("speedMultiplier", speedMultiplier.toDouble())
        put("springDamping", springDamping.toDouble())
        put("springStiffness", springStiffness.toDouble())
        put("hapticsOnAnim", hapticsOnAnim)
    }.toString()

    companion object {
        fun fromJson(raw: String?): MotionSettings {
            if (raw.isNullOrBlank()) return MotionSettings()
            return runCatching {
                val o = JSONObject(raw)
                MotionSettings(
                    activePack = runCatching { MotionPack.valueOf(o.optString("activePack")) }.getOrDefault(MotionPack.HYPER_120HZ),
                    buttonTap = runCatching { ButtonTapAnim.valueOf(o.optString("buttonTap")) }.getOrDefault(ButtonTapAnim.SHIMMER_SWEEP),
                    screenTrans = runCatching { ScreenTransAnim.valueOf(o.optString("screenTrans")) }.getOrDefault(ScreenTransAnim.CINETIC_DISSOLVE),
                    drawerOpen = runCatching { DrawerOpenAnim.valueOf(o.optString("drawerOpen")) }.getOrDefault(DrawerOpenAnim.GLASS_RISE),
                    clockSwap = runCatching { ClockSwapAnim.valueOf(o.optString("clockSwap")) }.getOrDefault(ClockSwapAnim.SOFT_CROSSFADE),
                    islandNotif = runCatching { IslandNotifAnim.valueOf(o.optString("islandNotif")) }.getOrDefault(IslandNotifAnim.MORPH_EXPAND),
                    volumeCc = runCatching { VolumeCcAnim.valueOf(o.optString("volumeCc")) }.getOrDefault(VolumeCcAnim.RADIAL_ARC_BLOOM),
                    applyWallpaper = runCatching { ApplyWallpaperAnim.valueOf(o.optString("applyWallpaper")) }.getOrDefault(ApplyWallpaperAnim.LIQUID_REFRACTION_SWEEP),
                    compassNeedle = runCatching { CompassNeedleAnim.valueOf(o.optString("compassNeedle")) }.getOrDefault(CompassNeedleAnim.FLUID_DAMPED),
                    masterMode = runCatching { MotionMode.valueOf(o.optString("masterMode")) }.getOrDefault(MotionMode.FULL_120HZ),
                    followAndroidReduceMotion = o.optBoolean("followAndroidReduceMotion", true),
                    speedMultiplier = o.optDouble("speedMultiplier", 1.0).toFloat().coerceIn(0.5f, 2.0f),
                    springDamping = o.optDouble("springDamping", 0.72).toFloat().coerceIn(0.45f, 1.0f),
                    springStiffness = o.optDouble("springStiffness", 520.0).toFloat().coerceIn(180f, 900f),
                    hapticsOnAnim = o.optBoolean("hapticsOnAnim", true)
                )
            }.getOrElse { MotionSettings() }
        }
    }
}

object MotionPresetStore {
    private const val PREFS_NAME = "obsidian_motion_shop_prefs"
    private const val KEY_SETTINGS = "motion_settings_json"

    private var prefs: SharedPreferences? = null
    private val _settings = MutableStateFlow(MotionSettings())
    val settings: StateFlow<MotionSettings> = _settings.asStateFlow()

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
        _settings.value = MotionSettings.fromJson(prefs?.getString(KEY_SETTINGS, null))
    }

    fun update(transform: (MotionSettings) -> MotionSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs?.edit()?.putString(KEY_SETTINGS, next.toJson())?.apply()
    }

    fun applyPack(pack: MotionPack) {
        update { cur ->
            when (pack) {
                MotionPack.OBSIDIAN_ZERO -> cur.copy(
                    activePack = pack,
                    masterMode = MotionMode.OFF_INSTANT,
                    buttonTap = ButtonTapAnim.INSTANT_FLASH,
                    screenTrans = ScreenTransAnim.INSTANT_SNAP,
                    drawerOpen = DrawerOpenAnim.INSTANT_POP,
                    clockSwap = ClockSwapAnim.STATIC_CRISP,
                    islandNotif = IslandNotifAnim.INSTANT_BADGE,
                    volumeCc = VolumeCcAnim.INSTANT_PANEL,
                    applyWallpaper = ApplyWallpaperAnim.INSTANT_APPLY,
                    compassNeedle = CompassNeedleAnim.RAW_DIRECT,
                    speedMultiplier = 1.0f,
                    springDamping = 1.0f,
                    springStiffness = 900f
                )
                MotionPack.CINETIC_CUT -> cur.copy(
                    activePack = pack,
                    masterMode = MotionMode.FULL_120HZ,
                    buttonTap = ButtonTapAnim.RIPPLE_HALO,
                    screenTrans = ScreenTransAnim.CINETIC_DISSOLVE,
                    drawerOpen = DrawerOpenAnim.CASCADING_STAGGER,
                    clockSwap = ClockSwapAnim.PRECISION_TICK,
                    islandNotif = IslandNotifAnim.ELASTIC_CAPSULE,
                    volumeCc = VolumeCcAnim.SLIDE_DETENT,
                    applyWallpaper = ApplyWallpaperAnim.CROSSFADE_BLOOM,
                    compassNeedle = CompassNeedleAnim.TAUT_LOCK,
                    speedMultiplier = 1.2f,
                    springDamping = 0.80f,
                    springStiffness = 620f
                )
                MotionPack.LIQUID_MERCURY -> cur.copy(
                    activePack = pack,
                    masterMode = MotionMode.FULL_120HZ,
                    buttonTap = ButtonTapAnim.SHIMMER_SWEEP,
                    screenTrans = ScreenTransAnim.DEPTH_ZOOM,
                    drawerOpen = DrawerOpenAnim.LIQUID_UNFOLD,
                    clockSwap = ClockSwapAnim.MORPHING_FLIP,
                    islandNotif = IslandNotifAnim.MERCURY_SPLIT,
                    volumeCc = VolumeCcAnim.MERCURY_DOCK,
                    applyWallpaper = ApplyWallpaperAnim.LIQUID_REFRACTION_SWEEP,
                    compassNeedle = CompassNeedleAnim.FLUID_DAMPED,
                    speedMultiplier = 0.95f,
                    springDamping = 0.65f,
                    springStiffness = 440f
                )
                MotionPack.CYBER_SNAP -> cur.copy(
                    activePack = pack,
                    masterMode = MotionMode.FULL_120HZ,
                    buttonTap = ButtonTapAnim.BORDER_PULSE,
                    screenTrans = ScreenTransAnim.SHUTTER_CUT,
                    drawerOpen = DrawerOpenAnim.SNAP_GRID,
                    clockSwap = ClockSwapAnim.DIGITAL_GLITCH,
                    islandNotif = IslandNotifAnim.PULSE_BANNER,
                    volumeCc = VolumeCcAnim.DIAL_EXPAND,
                    applyWallpaper = ApplyWallpaperAnim.RADIAL_SHOCKWAVE,
                    compassNeedle = CompassNeedleAnim.STEPPED_TICK,
                    speedMultiplier = 1.5f,
                    springDamping = 0.85f,
                    springStiffness = 780f
                )
                MotionPack.GRAVITY_FLOAT -> cur.copy(
                    activePack = pack,
                    masterMode = MotionMode.FULL_120HZ,
                    buttonTap = ButtonTapAnim.MAGNETIC_PRESS,
                    screenTrans = ScreenTransAnim.VERTICAL_GLIDE,
                    drawerOpen = DrawerOpenAnim.GLASS_RISE,
                    clockSwap = ClockSwapAnim.SMOOTH_CROSSFADE,
                    islandNotif = IslandNotifAnim.SLIDE_DROP,
                    volumeCc = VolumeCcAnim.SPRING_OVERLAY,
                    applyWallpaper = ApplyWallpaperAnim.CURTAIN_WIPE,
                    compassNeedle = CompassNeedleAnim.GYRO_SMOOTH,
                    speedMultiplier = 0.85f,
                    springDamping = 0.76f,
                    springStiffness = 340f
                )
                MotionPack.HYPER_120HZ -> cur.copy(
                    activePack = pack,
                    masterMode = MotionMode.FULL_120HZ,
                    buttonTap = ButtonTapAnim.TILT_3D_SHEAR,
                    screenTrans = ScreenTransAnim.SLIDE_PARALLAX,
                    drawerOpen = DrawerOpenAnim.ZOOM_THROUGH,
                    clockSwap = ClockSwapAnim.ELASTIC_SLIDE,
                    islandNotif = IslandNotifAnim.GLOW_EXPAND,
                    volumeCc = VolumeCcAnim.BLUR_REVEAL,
                    applyWallpaper = ApplyWallpaperAnim.FLASH_LOCK,
                    compassNeedle = CompassNeedleAnim.MICRO_OVERSHOOT,
                    speedMultiplier = 1.0f,
                    springDamping = 0.68f,
                    springStiffness = 560f
                )
            }
        }
    }

    fun applyAndNotify() {
        prefs?.edit()?.putString(KEY_SETTINGS, _settings.value.toJson())?.apply()
        ObsidianStateBus.bumpRevision("Motion Pack Applied \u2713")
    }
}
