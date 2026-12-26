package com.obsidian.launcher.theme

import androidx.annotation.DrawableRes
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.obsidian.launcher.R
import kotlin.math.max
import kotlin.math.min

/**
 * Built-in theme preset identifiers persisted in DataStore.
 */
enum class ThemePresetId(val displayName: String) {
    AUTO_DYNAMIC("Auto-Dynamic"),
    FARMING_NATURE("Farming / Nature"),
    WATER_GLASS("Water Glass"),
    CRIMSON_OLED("Crimson OLED"),
    PASTEL_DREAM("Pastel Dream")
}

/**
 * Mood categories inferred by [WallpaperPaletteExtractor] from the live wallpaper bitmap.
 */
enum class WallpaperMood(val label: String, val recommendedPreset: ThemePresetId) {
    NATURE_EARTHY("Earthy / Nature", ThemePresetId.FARMING_NATURE),
    WATER_GLASS("Cool / Glass", ThemePresetId.WATER_GLASS),
    CRIMSON_DARK("Dark / Crimson", ThemePresetId.CRIMSON_OLED),
    PASTEL_BRIGHT("Soft / Pastel", ThemePresetId.PASTEL_DREAM),
    DYNAMIC("Dynamic", ThemePresetId.AUTO_DYNAMIC)
}

/**
 * User-selectable icon/tile corner geometry.
 */
enum class TileShapeOption(val label: String) {
    CIRCLE("Circle"),
    SQUIRCLE("Squircle"),
    ROUNDED("Rounded"),
    PILL("Pill");

    fun toComposeShape(): Shape = when (this) {
        CIRCLE -> CircleShape
        SQUIRCLE -> RoundedCornerShape(percent = 30)
        ROUNDED -> RoundedCornerShape(18.dp)
        PILL -> RoundedCornerShape(percent = 46)
    }
}

/**
 * Offline color statistics extracted from the current wallpaper via Palette + pixel sampling.
 */
@Immutable
data class ExtractedWallpaperPalette(
    val dominant: Color,
    val vibrant: Color,
    val darkMuted: Color,
    val lightVibrant: Color,
    val avgHue: Float,
    val avgSaturation: Float,
    val avgLuminance: Float,
    val detectedMood: WallpaperMood,
    val isFallback: Boolean = false
)

/**
 * Single source of truth for adaptive colors, glass optics, shape, and optional icon/texture packs.
 * Provided globally via [LocalLauncherTheme].
 */
@Immutable
data class LauncherTheme(
    val id: ThemePresetId,
    val name: String,
    val primaryTint: Color,
    val secondaryTint: Color,
    val iconColor: Color,
    val textColor: Color,
    val surfaceBase: Color,
    val tileShape: Shape,
    val shapeOption: TileShapeOption,
    val glassAlpha: Float,
    val blurRadiusDp: Float,
    val blurEnabled: Boolean,
    val borderStartColor: Color,
    val borderEndColor: Color,
    @DrawableRes val textureResId: Int? = null,
    val iconPackPrefix: String? = null
) {
    /** Crisp edge highlight brush simulating liquid glass / brushed metal rim lighting. */
    val borderBrush: Brush
        get() = Brush.linearGradient(
            colors = listOf(borderStartColor, borderEndColor)
        )
}

/**
 * CompositionLocal giving every launcher surface instant reactive access to the active theme.
 */
val LocalLauncherTheme = staticCompositionLocalOf { ThemePresets.crimsonOled }

/**
 * Handcrafted built-in presets + dynamic generator from extracted wallpaper colors.
 */
object ThemePresets {

    val farmingNature = LauncherTheme(
        id = ThemePresetId.FARMING_NATURE,
        name = "Farming / Nature",
        primaryTint = Color(0xFF4F772D),
        secondaryTint = Color(0xFFD9A441),
        iconColor = Color(0xFFF6F1DE),
        textColor = Color(0xFFF9F7EE),
        surfaceBase = Color(0xFF10190E),
        tileShape = TileShapeOption.ROUNDED.toComposeShape(),
        shapeOption = TileShapeOption.ROUNDED,
        glassAlpha = 0.24f,
        blurRadiusDp = 16f,
        blurEnabled = true,
        borderStartColor = Color(0x99D9A441),
        borderEndColor = Color(0x334F772D),
        textureResId = R.drawable.texture_leaf_grain,
        iconPackPrefix = "farm"
    )

    val waterGlass = LauncherTheme(
        id = ThemePresetId.WATER_GLASS,
        name = "Water Glass",
        primaryTint = Color(0xFF56CCF2),
        secondaryTint = Color(0xFFBDEEFF),
        iconColor = Color(0xFFF3FBFF),
        textColor = Color(0xFFFFFFFF),
        surfaceBase = Color(0xFF0A141C),
        tileShape = TileShapeOption.SQUIRCLE.toComposeShape(),
        shapeOption = TileShapeOption.SQUIRCLE,
        glassAlpha = 0.20f,
        blurRadiusDp = 24f,
        blurEnabled = true,
        borderStartColor = Color(0xBBFFFFFF),
        borderEndColor = Color(0x3356CCF2),
        textureResId = R.drawable.texture_water_ripple,
        iconPackPrefix = "glass"
    )

    val crimsonOled = LauncherTheme(
        id = ThemePresetId.CRIMSON_OLED,
        name = "Crimson OLED",
        primaryTint = Color(0xFFC1121F),
        secondaryTint = Color(0xFFE5383B),
        iconColor = Color(0xFFF5F5F7),
        textColor = Color(0xFFF8F9FA),
        surfaceBase = Color(0xFF050505),
        tileShape = TileShapeOption.CIRCLE.toComposeShape(),
        shapeOption = TileShapeOption.CIRCLE,
        glassAlpha = 0.22f,
        blurRadiusDp = 18f,
        blurEnabled = true,
        borderStartColor = Color(0x88FF4D5A),
        borderEndColor = Color(0x28FFFFFF),
        textureResId = R.drawable.texture_oled_glow,
        iconPackPrefix = "oled"
    )

    val pastelDream = LauncherTheme(
        id = ThemePresetId.PASTEL_DREAM,
        name = "Pastel Dream",
        primaryTint = Color(0xFFD8B4F8),
        secondaryTint = Color(0xFFF9A8D4),
        iconColor = Color(0xFFFFFAFC),
        textColor = Color(0xFFFFF8FB),
        surfaceBase = Color(0xFF1A1220),
        tileShape = TileShapeOption.PILL.toComposeShape(),
        shapeOption = TileShapeOption.PILL,
        glassAlpha = 0.26f,
        blurRadiusDp = 22f,
        blurEnabled = true,
        borderStartColor = Color(0xBBFDE2F3),
        borderEndColor = Color(0x44C084FC),
        textureResId = R.drawable.texture_pastel_bloom,
        iconPackPrefix = "pastel"
    )

    val allBuiltIn: List<LauncherTheme> = listOf(
        farmingNature,
        waterGlass,
        crimsonOled,
        pastelDream
    )

    fun byId(id: ThemePresetId): LauncherTheme = when (id) {
        ThemePresetId.FARMING_NATURE -> farmingNature
        ThemePresetId.WATER_GLASS -> waterGlass
        ThemePresetId.CRIMSON_OLED -> crimsonOled
        ThemePresetId.PASTEL_DREAM -> pastelDream
        ThemePresetId.AUTO_DYNAMIC -> crimsonOled
    }

    /**
     * Generates a cohesive theme directly from extracted [WallpaperManager] palette colors.
     */
    fun fromExtracted(palette: ExtractedWallpaperPalette): LauncherTheme {
        val isBrightWallpaper = palette.avgLuminance > 0.60f
        val primary = ensureMinimumContrastTint(palette.vibrant)
        val secondary = palette.lightVibrant
        val surface = if (isBrightWallpaper) {
            Color(0xFF14171D)
        } else {
            darken(palette.darkMuted, factor = 0.45f)
        }
        val iconFg = Color(0xFFF8FAFC)
        return LauncherTheme(
            id = ThemePresetId.AUTO_DYNAMIC,
            name = "Auto-Dynamic",
            primaryTint = primary,
            secondaryTint = secondary,
            iconColor = iconFg,
            textColor = iconFg,
            surfaceBase = surface,
            tileShape = TileShapeOption.SQUIRCLE.toComposeShape(),
            shapeOption = TileShapeOption.SQUIRCLE,
            glassAlpha = if (isBrightWallpaper) 0.28f else 0.22f,
            blurRadiusDp = 20f,
            blurEnabled = true,
            borderStartColor = secondary.copy(alpha = 0.65f),
            borderEndColor = primary.copy(alpha = 0.22f),
            textureResId = R.drawable.texture_oled_glow,
            iconPackPrefix = null
        )
    }

    /**
     * Resolves the final active [LauncherTheme] combining preset/auto-match with user overrides.
     */
    fun resolve(
        autoMatch: Boolean,
        selectedPreset: ThemePresetId,
        extractedPalette: ExtractedWallpaperPalette?,
        shapeOverride: TileShapeOption?,
        glassAlphaOverride: Float?,
        blurEnabled: Boolean,
        blurRadiusOverride: Float?
    ): LauncherTheme {
        val base = when {
            autoMatch && extractedPalette != null -> {
                val moodPreset = extractedPalette.detectedMood.recommendedPreset
                if (moodPreset == ThemePresetId.AUTO_DYNAMIC) {
                    fromExtracted(extractedPalette)
                } else {
                    byId(moodPreset)
                }
            }
            selectedPreset == ThemePresetId.AUTO_DYNAMIC && extractedPalette != null -> {
                fromExtracted(extractedPalette)
            }
            else -> byId(selectedPreset)
        }

        val finalShapeOption = shapeOverride ?: base.shapeOption
        return base.copy(
            shapeOption = finalShapeOption,
            tileShape = finalShapeOption.toComposeShape(),
            glassAlpha = (glassAlphaOverride ?: base.glassAlpha).coerceIn(0.06f, 0.45f),
            blurEnabled = blurEnabled,
            blurRadiusDp = (blurRadiusOverride ?: base.blurRadiusDp).coerceIn(0f, 32f)
        )
    }

    private fun darken(color: Color, factor: Float): Color = Color(
        red = (color.red * factor).coerceIn(0f, 1f),
        green = (color.green * factor).coerceIn(0f, 1f),
        blue = (color.blue * factor).coerceIn(0f, 1f),
        alpha = 1f
    )

    private fun ensureMinimumContrastTint(color: Color): Color {
        val luma = 0.2126f * color.red + 0.7152f * color.green + 0.0722f * color.blue
        return if (luma < 0.16f) {
            Color(
                red = min(1f, max(0.28f, color.red + 0.22f)),
                green = min(1f, max(0.28f, color.green + 0.22f)),
                blue = min(1f, max(0.32f, color.blue + 0.24f)),
                alpha = 1f
            )
        } else {
            color
        }
    }
}
