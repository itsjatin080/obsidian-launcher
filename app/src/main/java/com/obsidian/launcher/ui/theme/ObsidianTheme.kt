package com.obsidian.launcher.ui.theme

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.R
import com.obsidian.launcher.colors.ColorSettingsStore
import com.obsidian.launcher.fonts.FontSettingsStore

object ObsidianColors {
    val PitchBlack = Color(0xFF050505)
    val SmokedGlass = Color(0xFF1A1A1D)
    val HairlineSilver = Color(0xFF8E8E93)
    val LuminousWhite = Color(0xFFF5F5F7)
}

private val ObsidianColorScheme = darkColorScheme(
    primary = ObsidianColors.LuminousWhite,
    onPrimary = ObsidianColors.PitchBlack,
    secondary = ObsidianColors.HairlineSilver,
    onSecondary = ObsidianColors.PitchBlack,
    background = ObsidianColors.PitchBlack,
    onBackground = ObsidianColors.LuminousWhite,
    surface = ObsidianColors.SmokedGlass,
    onSurface = ObsidianColors.LuminousWhite,
    surfaceVariant = ObsidianColors.SmokedGlass,
    onSurfaceVariant = ObsidianColors.HairlineSilver,
    outline = ObsidianColors.HairlineSilver
)

val InterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Thin),
    Font(R.font.inter_regular, FontWeight.Light),
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_regular, FontWeight.Medium),
    Font(R.font.inter_regular, FontWeight.SemiBold),
    Font(R.font.inter_regular, FontWeight.Bold)
)

private val BaseInterStyle = TextStyle(
    fontFamily = InterFontFamily,
    color = ObsidianColors.LuminousWhite,
    fontFeatureSettings = "tnum"
)

private val ObsidianTypography = Typography(
    displayLarge = BaseInterStyle.copy(fontWeight = FontWeight.Light, fontSize = 68.sp, letterSpacing = (-1.5).sp),
    displayMedium = BaseInterStyle.copy(fontWeight = FontWeight.Light, fontSize = 48.sp, letterSpacing = (-0.5).sp),
    displaySmall = BaseInterStyle.copy(fontWeight = FontWeight.Light, fontSize = 36.sp),
    headlineLarge = BaseInterStyle.copy(fontWeight = FontWeight.Light, fontSize = 32.sp),
    headlineMedium = BaseInterStyle.copy(fontWeight = FontWeight.Light, fontSize = 26.sp, letterSpacing = 0.5.sp),
    headlineSmall = BaseInterStyle.copy(fontWeight = FontWeight.Normal, fontSize = 22.sp),
    titleLarge = BaseInterStyle.copy(fontWeight = FontWeight.Medium, fontSize = 20.sp),
    titleMedium = BaseInterStyle.copy(fontWeight = FontWeight.Normal, fontSize = 16.sp, letterSpacing = 0.2.sp),
    titleSmall = BaseInterStyle.copy(fontWeight = FontWeight.Medium, fontSize = 14.sp),
    bodyLarge = BaseInterStyle.copy(fontWeight = FontWeight.Normal, fontSize = 15.sp),
    bodyMedium = BaseInterStyle.copy(fontWeight = FontWeight.Normal, fontSize = 14.sp, color = ObsidianColors.HairlineSilver),
    bodySmall = BaseInterStyle.copy(fontWeight = FontWeight.Normal, fontSize = 12.sp, color = ObsidianColors.HairlineSilver),
    labelLarge = BaseInterStyle.copy(fontWeight = FontWeight.Medium, fontSize = 13.sp),
    labelMedium = BaseInterStyle.copy(fontWeight = FontWeight.Normal, fontSize = 12.sp, letterSpacing = 1.2.sp, color = ObsidianColors.HairlineSilver),
    labelSmall = BaseInterStyle.copy(fontWeight = FontWeight.Normal, fontSize = 11.sp, color = ObsidianColors.HairlineSilver)
)

@Composable
fun ObsidianTheme(content: @Composable () -> Unit) {
    val fontSettings by FontSettingsStore.settings.collectAsState()
    val colorSettings by ColorSettingsStore.settings.collectAsState()
    val activeFamily = FontSettingsStore.resolveFontFamily(fontSettings.activeFontId)
    val primaryColor = ColorSettingsStore.parseColor(colorSettings.primaryTextHex, ObsidianColors.LuminousWhite)
    val baseStyle = BaseInterStyle.copy(
        fontFamily = activeFamily,
        color = primaryColor,
        letterSpacing = fontSettings.letterSpacingSp.sp,
        fontFeatureSettings = if (fontSettings.tabularNumerals) "tnum" else null
    )
    MaterialTheme(
        colorScheme = ObsidianColorScheme,
        typography = ObsidianTypography
    ) {
        CompositionLocalProvider(
            LocalTextStyle provides baseStyle,
            content = content
        )
    }
}
