package com.obsidian.launcher.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max

/**
 * Reusable Control Center / quick-action glass tile automatically synced to [LocalLauncherTheme].
 */
@Composable
fun ThemedIconTile(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    size: Dp = 64.dp,
    theme: LauncherTheme = LocalLauncherTheme.current
) {
    val targetFill = if (active) {
        theme.primaryTint.copy(alpha = (theme.glassAlpha + 0.34f).coerceAtMost(0.78f))
    } else {
        theme.surfaceBase.copy(alpha = (theme.glassAlpha + 0.24f).coerceAtMost(0.68f))
    }
    val fillColor by animateColorAsState(
        targetValue = targetFill,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tile_fill"
    )
    val iconTint by animateColorAsState(
        targetValue = if (active) theme.iconColor else theme.iconColor.copy(alpha = 0.72f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tile_icon_tint"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(theme.tileShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            // Optional softly blurred backing layer on Android 12+ (graceful alpha fallback below API 31).
            val backdropModifier = if (theme.blurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && theme.blurRadiusDp > 0f) {
                Modifier
                    .fillMaxSize()
                    .background(fillColor)
                    .blur(radius = theme.blurRadiusDp.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
            } else {
                Modifier
                    .fillMaxSize()
                    .background(fillColor)
            }
            Box(modifier = backdropModifier)

            // Subtle vector texture overlay (water ripple, leaf grain, glow, pastel bloom).
            theme.textureResId?.let { resId ->
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(if (active) 0.24f else 0.14f)
                )
            }

            // Crisp specular edge highlight.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(
                        width = if (active) 1.4.dp else 1.dp,
                        brush = theme.borderBrush,
                        shape = theme.tileShape
                    )
            )

            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(size * 0.42f)
            )
        }

        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                color = theme.textColor.copy(alpha = if (active) 0.96f else 0.72f),
                fontSize = 11.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

enum class SliderOrientation { VERTICAL, HORIZONTAL }

/**
 * Glass pill slider matching Control Center tile styling (Brightness, Volume, etc.).
 */
@Composable
fun ThemedSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    orientation: SliderOrientation = SliderOrientation.VERTICAL,
    theme: LauncherTheme = LocalLauncherTheme.current
) {
    val clamped = value.coerceIn(0f, 1f)
    val pillShape = RoundedCornerShape(percent = 36)

    val gestureModifier = if (orientation == SliderOrientation.VERTICAL) {
        Modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val next = 1f - (offset.y / size.height.toFloat())
                    onValueChange(next.coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, _ ->
                    change.consume()
                    val next = 1f - (change.position.y / size.height.toFloat())
                    onValueChange(next.coerceIn(0f, 1f))
                }
            }
    } else {
        Modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val next = offset.x / size.width.toFloat()
                    onValueChange(next.coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val next = change.position.x / size.width.toFloat()
                    onValueChange(next.coerceIn(0f, 1f))
                }
            }
    }

    val containerSize = if (orientation == SliderOrientation.VERTICAL) {
        Modifier.width(68.dp).height(168.dp)
    } else {
        Modifier.fillMaxWidth().height(54.dp)
    }

    Box(
        modifier = modifier
            .then(containerSize)
            .clip(pillShape)
            .background(theme.surfaceBase.copy(alpha = (theme.glassAlpha + 0.24f).coerceAtMost(0.68f)))
            .border(1.dp, theme.borderBrush, pillShape)
            .then(gestureModifier)
    ) {
        val fillBrush = Brush.linearGradient(
            colors = listOf(
                theme.secondaryTint.copy(alpha = 0.85f),
                theme.primaryTint.copy(alpha = 0.90f)
            )
        )

        if (orientation == SliderOrientation.VERTICAL) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(clamped)
                    .background(fillBrush)
            )
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = theme.iconColor,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp)
                    .size(22.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .fillMaxWidth(clamped)
                    .background(fillBrush)
            )
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = theme.iconColor,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 16.dp)
                    .size(22.dp)
            )
        }
    }
}

/**
 * 2-tier adaptive app icon wrapper:
 * - Tier 2: Custom vector drawable override (`res/drawable/<prefix>_<role>.xml`) for core/system apps.
 * - Tier 1: Universal monochrome/tinted rendering inside a wallpaper-matched glass container so 100% of apps match.
 */
@Composable
fun ThemedAppIcon(
    packageName: String,
    appLabel: String,
    appIconDrawable: Drawable?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 56.dp,
    showLabel: Boolean = true,
    theme: LauncherTheme = LocalLauncherTheme.current
) {
    val context = LocalContext.current

    // Tier 2 lookup: theme-specific vector icon (e.g. `farm_camera`, `glass_phone`).
    val customOverrideResId = remember(packageName, theme.iconPackPrefix) {
        val prefix = theme.iconPackPrefix ?: return@remember 0
        resolveThemeIconRes(context, prefix, packageName)
    }

    // Tier 1 fallback: safely rasterize installed app drawable once.
    val appBitmap: ImageBitmap? = remember(appIconDrawable) {
        appIconDrawable?.let { drawableToImageBitmap(it, 128) }
    }

    val tintedMonoFilter = remember(theme.iconColor) {
        createMonochromeTintFilter(theme.iconColor)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(iconSize)
                .clip(theme.tileShape)
                .background(theme.surfaceBase.copy(alpha = (theme.glassAlpha + 0.28f).coerceAtMost(0.72f)))
                .border(1.dp, theme.borderBrush, theme.tileShape),
            contentAlignment = Alignment.Center
        ) {
            theme.textureResId?.let { resId ->
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(0.16f)
                )
            }

            when {
                customOverrideResId != 0 -> {
                    Icon(
                        painter = painterResource(id = customOverrideResId),
                        contentDescription = appLabel,
                        tint = theme.iconColor,
                        modifier = Modifier.size(iconSize * 0.56f)
                    )
                }
                appBitmap != null -> {
                    Image(
                        bitmap = appBitmap,
                        contentDescription = appLabel,
                        colorFilter = tintedMonoFilter,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(iconSize * 0.62f)
                            .alpha(0.95f)
                    )
                }
                else -> {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = appLabel,
                        tint = theme.iconColor,
                        modifier = Modifier.size(iconSize * 0.52f)
                    )
                }
            }
        }

        if (showLabel) {
            Text(
                text = appLabel,
                color = theme.textColor.copy(alpha = 0.90f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun resolveThemeIconRes(context: Context, prefix: String, packageName: String): Int {
    val pkg = packageName.lowercase()
    val role = when {
        "dialer" in pkg || "phone" in pkg || "telecom" in pkg -> "phone"
        "messaging" in pkg || "mms" in pkg || "sms" in pkg -> "messages"
        "camera" in pkg -> "camera"
        "gallery" in pkg || "photos" in pkg -> "gallery"
        "settings" in pkg -> "settings"
        "chrome" in pkg || "browser" in pkg -> "browser"
        "music" in pkg || "spotify" in pkg -> "music"
        "clock" in pkg || "deskclock" in pkg || "alarm" in pkg -> "clock"
        "calculator" in pkg -> "calculator"
        "files" in pkg || "filemanager" in pkg -> "files"
        else -> return 0
    }
    return context.resources.getIdentifier("${prefix}_$role", "drawable", context.packageName)
}

private fun createMonochromeTintFilter(tint: Color): ColorFilter {
    // Desaturate to luminance, then scale RGB channels by the active theme's iconColor.
    val r = tint.red
    val g = tint.green
    val b = tint.blue
    val matrix = ColorMatrix(
        floatArrayOf(
            0.299f * r, 0.587f * r, 0.114f * r, 0f, 0f,
            0.299f * g, 0.587f * g, 0.114f * g, 0f, 0f,
            0.299f * b, 0.587f * b, 0.114f * b, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )
    return ColorFilter.colorMatrix(matrix)
}

private fun drawableToImageBitmap(drawable: Drawable, maxSide: Int): ImageBitmap? {
    return try {
        val w = max(1, drawable.intrinsicWidth.coerceIn(1, maxSide))
        val h = max(1, drawable.intrinsicHeight.coerceIn(1, maxSide))
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        bitmap.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}
