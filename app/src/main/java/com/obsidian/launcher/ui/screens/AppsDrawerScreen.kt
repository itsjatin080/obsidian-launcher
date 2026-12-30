package com.obsidian.launcher.ui.screens

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.obsidian.launcher.apps.MotionMode
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.apps.AppNavSettingsStore
import com.obsidian.launcher.apps.IconShape
import com.obsidian.launcher.apps.IconStyle
import com.obsidian.launcher.services.AppEntry
import com.obsidian.launcher.services.AppLockRepository
import com.obsidian.launcher.services.AppRepository
import com.obsidian.launcher.ui.components.SmokedGlassSurface
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppsDrawerScreen(
    apps: List<AppEntry>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val navSettings by AppNavSettingsStore.settings.collectAsState()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var activeLetter by remember { mutableStateOf<Char?>(null) }
    var showHiddenVault by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("All") }

    val lockedPackages by AppLockRepository.lockedPackages.collectAsState()
    val hiddenPackages by AppLockRepository.hiddenPackages.collectAsState()

    val monochromeFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }

    val filtered = remember(apps, query, hiddenPackages, showHiddenVault, selectedCategory) {
        val base = if (showHiddenVault) {
            apps.filter { it.packageName in hiddenPackages }
        } else {
            apps.filterNot { it.packageName in hiddenPackages }
        }
        val catFiltered = when (selectedCategory) {
            "Social" -> base.filter { it.category == ApplicationInfo.CATEGORY_SOCIAL }
            "Media" -> base.filter { it.category == ApplicationInfo.CATEGORY_AUDIO || it.category == ApplicationInfo.CATEGORY_VIDEO || it.category == ApplicationInfo.CATEGORY_IMAGE }
            "Tools" -> base.filter { it.category == ApplicationInfo.CATEGORY_PRODUCTIVITY }
            else -> base
        }
        if (query.isBlank()) catFiltered
        else catFiltered.filter { it.label.contains(query, ignoreCase = true) }
    }

    val alphabet = remember { ('A'..'Z').toList() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianColors.PitchBlack.copy(alpha = 0.99f))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 20.dp, end = 44.dp, top = 16.dp, bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SmokedGlassSurface(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = CircleShape
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search Apps",
                            tint = ObsidianColors.HairlineSilver,
                            modifier = Modifier.size(18.dp)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Search Apps",
                                    color = ObsidianColors.HairlineSilver,
                                    fontSize = 14.sp
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = ObsidianColors.LuminousWhite,
                                    fontSize = 14.sp
                                ),
                                cursorBrush = SolidColor(ObsidianColors.LuminousWhite),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { query = "" },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear Search",
                                    tint = ObsidianColors.HairlineSilver,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = {
                        if (showHiddenVault) {
                            showHiddenVault = false
                        } else {
                            val activity = context as? FragmentActivity
                            if (activity != null) {
                                AppLockRepository.authenticate(
                                    activity = activity,
                                    title = "Hidden Apps",
                                    subtitle = "Authenticate to view hidden apps"
                                ) {
                                    showHiddenVault = true
                                }
                            } else {
                                showHiddenVault = true
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VisibilityOff,
                        contentDescription = "Hidden Apps",
                        tint = if (showHiddenVault) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver
                    )
                }

                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Drawer",
                        tint = ObsidianColors.HairlineSilver
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("All", "Social", "Media", "Tools").forEach { cat ->
                    SmokedGlassSurface(
                        shape = CircleShape,
                        alpha = if (selectedCategory == cat) 0.95f else 0.55f,
                        onClick = { selectedCategory = cat }
                    ) {
                        Text(
                            text = cat,
                            color = if (selectedCategory == cat) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val drawerMotion by com.obsidian.launcher.motion.MotionPresetStore.settings.collectAsState()
            val drawerAnim = remember { androidx.compose.animation.core.Animatable(0f) }
            LaunchedEffect(drawerMotion.drawerOpen, drawerMotion.masterMode) {
                val isInstant = drawerMotion.masterMode == MotionMode.OFF_INSTANT ||
                    drawerMotion.drawerOpen == com.obsidian.launcher.motion.DrawerOpenAnim.INSTANT_POP
                if (isInstant) {
                    drawerAnim.snapTo(1f)
                } else {
                    drawerAnim.snapTo(0f)
                    val dur = com.obsidian.launcher.motion.ObsidianMotionEngine.scaledDuration(260, drawerMotion.speedMultiplier, false)
                    drawerAnim.animateTo(
                        1f,
                        androidx.compose.animation.core.tween(dur, easing = com.obsidian.launcher.motion.ObsidianMotionEngine.CineticCut)
                    )
                }
            }
            val dp = drawerAnim.value

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = dp
                        translationY = (1f - dp) * 28f
                        if (drawerMotion.drawerOpen == com.obsidian.launcher.motion.DrawerOpenAnim.ORIGIN_EXPAND ||
                            drawerMotion.drawerOpen == com.obsidian.launcher.motion.DrawerOpenAnim.GLASS_RISE
                        ) {
                            val sVal = 0.94f + 0.06f * dp
                            scaleX = sVal
                            scaleY = sVal
                        }
                    },
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(filtered, key = { it.packageName }) { app ->
                    var showMenu by remember { mutableStateOf(false) }

                    Box {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .combinedClickable(
                                    onClick = {
                                        if (app.packageName in lockedPackages) {
                                            val activity = context as? FragmentActivity
                                            if (activity != null) {
                                                AppLockRepository.authenticate(
                                                    activity = activity,
                                                    title = "Unlock ${app.label}",
                                                    subtitle = "Verify identity to open"
                                                ) {
                                                    AppRepository.launchApp(context, app.packageName)
                                                    onDismiss()
                                                }
                                            }
                                        } else {
                                            AppRepository.launchApp(context, app.packageName)
                                            onDismiss()
                                        }
                                    },
                                    onLongClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        showMenu = true
                                    }
                                )
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (app.icon != null && navSettings.iconStyle != IconStyle.TEXT_ONLY) {
                                val iconShape = when (navSettings.iconShape) {
                                    IconShape.CIRCLE -> CircleShape
                                    IconShape.SQUIRCLE -> RoundedCornerShape(14.dp)
                                    IconShape.ROUNDED_SQUARE -> RoundedCornerShape(8.dp)
                                    IconShape.SHARP_SQUARE -> RoundedCornerShape(2.dp)
                                    IconShape.PILL -> RoundedCornerShape(50)
                                    IconShape.HEXAGON -> RoundedCornerShape(10.dp)
                                    IconShape.DIAMOND_CUT -> RoundedCornerShape(4.dp)
                                }
                                val filter = when (navSettings.iconStyle) {
                                    IconStyle.MONOCHROME,
                                    IconStyle.MONOCHROME_ACCENT,
                                    IconStyle.MINIMAL_OUTLINE,
                                    IconStyle.GLASS_BADGE,
                                    IconStyle.MONO_INITIAL -> monochromeFilter
                                    IconStyle.ORIGINAL_COLOR,
                                    IconStyle.TEXT_ONLY -> null
                                }
                                Image(
                                    bitmap = app.icon.asImageBitmap(),
                                    contentDescription = app.label,
                                    colorFilter = filter,
                                    modifier = Modifier
                                        .size(navSettings.iconSizeDp.dp.coerceIn(28.dp, 48.dp))
                                        .clip(iconShape)
                                )
                            } else if (navSettings.iconStyle != IconStyle.TEXT_ONLY) {
                                Box(
                                    modifier = Modifier
                                        .size(navSettings.iconSizeDp.dp.coerceIn(28.dp, 48.dp))
                                        .clip(CircleShape)
                                        .background(ObsidianColors.SmokedGlass),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = app.label.firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                        color = ObsidianColors.LuminousWhite,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                            if (navSettings.showAppLabels || navSettings.iconStyle == IconStyle.TEXT_ONLY) {
                                Text(
                                    text = app.label,
                                    color = ObsidianColors.LuminousWhite,
                                    fontSize = (15f * navSettings.uiTextScale).sp,
                                    fontWeight = FontWeight.Normal,
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                            if (app.packageName in lockedPackages) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Locked",
                                    tint = ObsidianColors.HairlineSilver,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            modifier = Modifier.background(ObsidianColors.SmokedGlass)
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (app.packageName in lockedPackages) "Unlock App" else "Lock App",
                                        color = ObsidianColors.LuminousWhite
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    AppLockRepository.toggleLock(app.packageName)
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (app.packageName in hiddenPackages) "Unhide App" else "Hide App",
                                        color = ObsidianColors.LuminousWhite
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    AppLockRepository.toggleHide(app.packageName)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("App Info", color = ObsidianColors.LuminousWhite) },
                                onClick = {
                                    showMenu = false
                                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.parse("package:${app.packageName}")
                                    }
                                    runCatching { context.startActivity(intent) }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Uninstall", color = ObsidianColors.HairlineSilver) },
                                onClick = {
                                    showMenu = false
                                    val intent = Intent(Intent.ACTION_DELETE).apply {
                                        data = Uri.parse("package:${app.packageName}")
                                    }
                                    runCatching { context.startActivity(intent) }
                                }
                            )
                        }
                    }
                }
            }
        }

        // Curved semicircular right-edge A–Z wheel
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(36.dp)
                .fillMaxHeight(0.76f)
                .padding(end = 4.dp)
                .pointerInput(filtered) {
                    detectVerticalDragGestures(
                        onDragEnd = { activeLetter = null },
                        onDragCancel = { activeLetter = null }
                    ) { change, _ ->
                        change.consume()
                        val fraction = (change.position.y / size.height.toFloat()).coerceIn(0f, 0.999f)
                        val index = (fraction * alphabet.size).toInt().coerceIn(0, alphabet.lastIndex)
                        val letter = alphabet[index]
                        if (letter != activeLetter) {
                            activeLetter = letter
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val targetIdx = filtered.indexOfFirst {
                                it.label.firstOrNull()?.uppercaseChar() == letter
                            }
                            if (targetIdx >= 0) {
                                scope.launch { listState.scrollToItem(targetIdx) }
                            }
                        }
                    }
                },
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            alphabet.forEachIndexed { idx, letter ->
                val isSelected = letter == activeLetter
                val currentActive = activeLetter
                val curveOffset = if (currentActive != null) {
                    val dist = abs(idx - alphabet.indexOf(currentActive))
                    (10 - dist * 2).coerceAtLeast(0).dp
                } else {
                    0.dp
                }
                Text(
                    text = letter.toString(),
                    color = if (isSelected) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver.copy(alpha = 0.65f),
                    fontSize = if (isSelected) 13.sp else 10.sp,
                    fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                    modifier = Modifier.padding(end = curveOffset)
                )
            }
        }
    }
}
