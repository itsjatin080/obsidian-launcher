package com.obsidian.launcher.ui.theme

import android.graphics.Typeface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.R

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

private val CleanSansFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Light),
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_regular, FontWeight.Medium),
    Font(R.font.inter_regular, FontWeight.Bold)
)

private val ObsidianTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = CleanSansFamily,
        fontWeight = FontWeight.Light,
        fontSize = 68.sp,
        letterSpacing = (-1.5).sp,
        color = ObsidianColors.LuminousWhite
    ),
    headlineMedium = TextStyle(
        fontFamily = CleanSansFamily,
        fontWeight = FontWeight.Light,
        fontSize = 26.sp,
        letterSpacing = 0.5.sp,
        color = ObsidianColors.LuminousWhite
    ),
    titleMedium = TextStyle(
        fontFamily = CleanSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        letterSpacing = 0.2.sp,
        color = ObsidianColors.LuminousWhite
    ),
    bodyMedium = TextStyle(
        fontFamily = CleanSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        letterSpacing = 0.2.sp,
        color = ObsidianColors.HairlineSilver
    ),
    labelMedium = TextStyle(
        fontFamily = CleanSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        letterSpacing = 1.2.sp,
        color = ObsidianColors.HairlineSilver
    )
)

@Composable
fun ObsidianTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ObsidianColorScheme,
        typography = ObsidianTypography,
        content = content
    )
}
