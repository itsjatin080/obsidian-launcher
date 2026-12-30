package com.obsidian.launcher.ui.screens

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.launcher.apps.AppNavSettingsStore
import com.obsidian.launcher.clock.ClockPresetStore
import com.obsidian.launcher.clock.CustomClockRenderer
import com.obsidian.launcher.motion.ApplyWallpaperAnim
import com.obsidian.launcher.motion.ClockSwapAnim
import com.obsidian.launcher.motion.MotionPresetStore
import com.obsidian.launcher.motion.ObsidianMotionEngine
import com.obsidian.launcher.osbuilder.OsBlueprintStore
import com.obsidian.launcher.osbuilder.OsRealModuleRenderer
import com.obsidian.launcher.osbuilder.OsSurfaceType
import com.obsidian.launcher.osbuilder.osNodePlacement
import com.obsidian.launcher.colors.ColorSettingsStore
import com.obsidian.launcher.compass.CompassPresetStore
import com.obsidian.launcher.compass.CompassRenderer
import com.obsidian.launcher.packs.ui.ClockZone
import com.obsidian.launcher.packs.ui.UiLayoutPackStore
import com.obsidian.launcher.fonts.FontSettingsStore
import com.obsidian.launcher.layout.LayoutCanvasRenderer
import com.obsidian.launcher.layout.LayoutPresetStore
import com.obsidian.launcher.layout.LayoutTemplates
import com.obsidian.launcher.offline.OfflineSmartTools
import com.obsidian.launcher.studio.GlassSettingsStore
import com.obsidian.launcher.studio.ObsidianStateBus
import com.obsidian.launcher.wallpaper.WallpaperPresetStore
import com.obsidian.launcher.services.ActiveNotificationItem
import com.obsidian.launcher.services.MediaState
import com.obsidian.launcher.ui.components.DynamicIslandPill
import com.obsidian.launcher.ui.components.SmokedGlassSurface
import com.obsidian.launcher.ui.theme.ObsidianColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    notifications: List<ActiveNotificationItem>,
    mediaState: MediaState,
    onPlayPause: () -> Unit,
    onSwipeDown: () -> Unit,
    onSwipeUp: () -> Unit,
    onSearchClick: () -> Unit,
    onMediaClick: () -> Unit,
    onCompassClick: () -> Unit = {},
    isModalOpen: Boolean = false
) {
    val compassSpec by CompassPresetStore.activeSpec.collectAsState()
    val configRevision by ObsidianStateBus.configRevision.collectAsState()
    val activeWallpaperBitmap by WallpaperPresetStore.activeWallpaperBitmap.collectAsState()
    val activeHomeClockId by ClockPresetStore.activeHomeClockId.collectAsState()
    val activeLayoutId by LayoutPresetStore.activeLayoutId.collectAsState()
    val uiPackLayout by UiLayoutPackStore.activeLayout.collectAsState()
    val activeLayout = remember(activeLayoutId, configRevision) {
        (LayoutTemplates.ALL + LayoutPresetStore.customLayouts.value).firstOrNull { it.id == activeLayoutId }
    }
    val navSettings by AppNavSettingsStore.settings.collectAsState()
    val colorSettings by ColorSettingsStore.settings.collectAsState()
    val fontSettings by FontSettingsStore.settings.collectAsState()
    val glassSettings by GlassSettingsStore.settings.collectAsState()
    val activeClock = remember(activeHomeClockId, configRevision) { ClockPresetStore.getHomeClock() }
    val bgColor = remember(colorSettings.backgroundHex) { ColorSettingsStore.parseColor(colorSettings.backgroundHex, ObsidianColors.PitchBlack) }
    val motionSettings by MotionPresetStore.settings.collectAsState()
    val effectiveMotion = ObsidianMotionEngine.effectiveMode(LocalContext.current, motionSettings)
    val primaryTextColor = remember(colorSettings.primaryTextHex) {
        ColorSettingsStore.parseColor(colorSettings.primaryTextHex, ObsidianColors.LuminousWhite)
    }
    val secondaryTextColor = remember(colorSettings.secondaryTextHex) {
        ColorSettingsStore.parseColor(colorSettings.secondaryTextHex, ObsidianColors.HairlineSilver)
    }
    val iconTintColor = remember(colorSettings.iconTintHex) {
        ColorSettingsStore.parseColor(colorSettings.iconTintHex, ObsidianColors.HairlineSilver)
    }
    val accentColor = remember(colorSettings.accentHex) {
        ColorSettingsStore.parseColor(colorSettings.accentHex, ObsidianColors.LuminousWhite)
    }
    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var batteryPct by remember { mutableIntStateOf(readBatteryLevel(context)) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            val millisUntilNextMinute = 60_000L - (nowMillis % 60_000L)
            delay(millisUntilNextMinute)
        }
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent == null) return
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                if (level >= 0 && scale > 0) {
                    batteryPct = (level * 100) / scale
                }
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose { context.unregisterReceiver(receiver) }
    }

    val is24Hour = DateFormat.is24HourFormat(context)
    val timePattern = if (is24Hour) "HH:mm" else "h:mm"
    val timeText = remember(nowMillis, is24Hour) {
        SimpleDateFormat(timePattern, Locale.getDefault()).format(Date(nowMillis))
    }
    val dateText = remember(nowMillis) {
        SimpleDateFormat("EEE dd", Locale.getDefault()).format(Date(nowMillis)).uppercase(Locale.getDefault())
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .pointerInput(Unit) {
                var totalDrag = 0f
                var triggered = false
                detectVerticalDragGestures(
                    onDragStart = {
                        totalDrag = 0f
                        triggered = false
                    },
                    onVerticalDrag = { _, dragAmount ->
                        if (triggered) return@detectVerticalDragGestures
                        totalDrag += dragAmount
                        if (totalDrag > 90f) {
                            triggered = true
                            onSwipeDown()
                        } else if (totalDrag < -90f) {
                            triggered = true
                            onSwipeUp()
                        }
                    }
                )
            }
    ) {
        AnimatedContent(
            targetState = activeWallpaperBitmap,
            transitionSpec = {
                val dur = ObsidianMotionEngine.scaledDuration(
                    280,
                    motionSettings.speedMultiplier,
                    effectiveMotion == com.obsidian.launcher.apps.MotionMode.OFF_INSTANT
                )
                when (motionSettings.applyWallpaper) {
                    ApplyWallpaperAnim.INSTANT_APPLY -> fadeIn(snap()) togetherWith fadeOut(snap())
                    ApplyWallpaperAnim.DIP_TO_BLACK -> fadeIn(tween(dur)) togetherWith fadeOut(tween(dur))
                    ApplyWallpaperAnim.IRIS_CIRCLE_REVEAL -> (scaleIn(initialScale = 0.88f, animationSpec = tween(dur)) + fadeIn(tween(dur))) togetherWith fadeOut(tween(dur))
                    ApplyWallpaperAnim.HORIZONTAL_WIPE -> (slideInHorizontally(tween(dur)) { it / 6 } + fadeIn(tween(dur))) togetherWith fadeOut(tween(dur))
                    else -> fadeIn(tween(dur)) togetherWith fadeOut(tween(dur))
                }
            },
            label = "wallpaperApply"
        ) { bmp ->
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        if (activeWallpaperBitmap != null && uiPackLayout.wallpaperDim > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = (uiPackLayout.wallpaperDim * 0.25f).coerceIn(0f, 0.35f)))
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {

        // Screen 06: Dynamic Island (auto-collapses when empty)
        DynamicIslandPill(
            notifications = notifications,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
        )

        val todayQuote = remember { OfflineSmartTools.todayQuote() }
        val todayHoliday = remember { OfflineSmartTools.todayHolidayOrNull() }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 68.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (todayHoliday != null) {
                Text(todayHoliday, color = ObsidianColors.LuminousWhite, fontSize = 11.sp)
            }
            Text(todayQuote, color = ObsidianColors.HairlineSilver.copy(alpha = 0.75f), fontSize = 11.sp, maxLines = 1)
        }

        // Top-right ~0.5 cm Hardware Micro Compass + Live Direction beside it
        // Hidden & sensor unregistered whenever any full-screen modal/settings/studio is open
        if (!isModalOpen) {
            CompassRenderer(
                spec = compassSpec,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp),
                onClick = onCompassClick
            )
        }

        // Multi-Screen OS Blueprint Pager
        val homeBlueprint by OsBlueprintStore.blueprintFlow(OsSurfaceType.HOME).collectAsState()
        val pages = remember(homeBlueprint) {
            homeBlueprint.pages
                .sortedBy { it.orderIndex }
                .ifEmpty { com.obsidian.launcher.osbuilder.OsBlueprint.factoryDefault(OsSurfaceType.HOME).pages }
        }
        val pagerState = rememberPagerState(initialPage = 0, pageCount = { pages.size })
        LaunchedEffect(pages.size) {
            if (pagerState.currentPage >= pages.size) {
                pagerState.scrollToPage((pages.size - 1).coerceAtLeast(0))
            }
        }
        Box(modifier = Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize()
            ) { pageIndex ->
                val page = pages.getOrNull(pageIndex) ?: return@HorizontalPager
                Box(modifier = Modifier.fillMaxSize()) {
                    page.modules
                        .filter { it.visible }
                        .sortedBy { it.zIndex }
                        .forEach { node ->
                            OsRealModuleRenderer(
                                node = node,
                                notifications = notifications,
                                mediaState = mediaState,
                                isBuilderPreview = false,
                                onOpenDrawer = onSwipeUp,
                                onOpenVoice = onSearchClick,
                                onOpenCompass = onCompassClick,
                                onOpenFocus = {
                                    val tState = com.obsidian.launcher.services.TimerRepository.state.value
                                    if (!tState.isActive) {
                                        com.obsidian.launcher.services.TimerRepository.start(25)
                                    } else {
                                        com.obsidian.launcher.services.TimerRepository.togglePause()
                                    }
                                },
                                modifier = Modifier.osNodePlacement(node)
                            )
                        }
                }
            }
            if (pages.size > 1) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 92.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(pages.size) { idx ->
                        val selected = pagerState.currentPage == idx
                        val w by animateDpAsState(
                            targetValue = if (selected) 18.dp else 4.dp,
                            animationSpec = tween(durationMillis = 180),
                            label = "homePagerDot"
                        )
                        Box(
                            modifier = Modifier
                                .height(4.dp)
                                .width(w)
                                .clip(CircleShape)
                                .background(
                                    if (selected) Color(0xFFF5F5F7).copy(alpha = 0.85f)
                                    else Color(0xFF8E8E93).copy(alpha = 0.40f)
                                )
                        )
                    }
                }
            }
        }
        if (false) {
            val clockAlign = when (uiPackLayout.clockPosition) {
                ClockZone.TOP_CENTER -> Alignment.TopCenter
                ClockZone.TOP_LEFT -> Alignment.TopStart
                ClockZone.CENTER_STACK -> Alignment.Center
                ClockZone.BOTTOM_LEFT -> Alignment.BottomStart
            }
            val clockTopPad = if (uiPackLayout.clockPosition == ClockZone.TOP_CENTER || uiPackLayout.clockPosition == ClockZone.TOP_LEFT) 72.dp else 0.dp
            val clockBottomPad = if (uiPackLayout.clockPosition == ClockZone.BOTTOM_LEFT) 128.dp else 0.dp
            Column(
                modifier = Modifier
                    .align(clockAlign)
                    .padding(top = clockTopPad, bottom = clockBottomPad)
                    .graphicsLayer {
                        val sc = uiPackLayout.clockScale.coerceIn(0.75f, 1.45f)
                        scaleX = sc
                        scaleY = sc
                    },
                horizontalAlignment = if (uiPackLayout.clockPosition == ClockZone.TOP_LEFT || uiPackLayout.clockPosition == ClockZone.BOTTOM_LEFT)
                    Alignment.Start else Alignment.CenterHorizontally
            ) {
                AnimatedContent(
                    targetState = activeClock.id,
                    transitionSpec = {
                        val dur = ObsidianMotionEngine.scaledDuration(
                            220,
                            motionSettings.speedMultiplier,
                            effectiveMotion == com.obsidian.launcher.apps.MotionMode.OFF_INSTANT
                        )
                        when (motionSettings.clockSwap) {
                            ClockSwapAnim.STATIC_CRISP -> fadeIn(snap()) togetherWith fadeOut(snap())
                            ClockSwapAnim.ODOMETER_ROLL -> (slideInVertically(tween(dur)) { it / 3 } + fadeIn(tween(dur))) togetherWith (slideOutVertically(tween(dur)) { -it / 3 } + fadeOut(tween(dur)))
                            ClockSwapAnim.FLIP_3D_FOLD, ClockSwapAnim.BREATH_PULSE -> (scaleIn(initialScale = 0.92f, animationSpec = tween(dur)) + fadeIn(tween(dur))) togetherWith fadeOut(tween(dur))
                            else -> fadeIn(tween(dur)) togetherWith fadeOut(tween(dur))
                        }
                    },
                    label = "clockSwap"
                ) { _ ->
                    CustomClockRenderer(spec = activeClock, batteryPct = batteryPct)
                }
            }
        }

        // Bottom Smoked-Glass Waveform Pill + Search Pill
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmokedGlassSurface(
                modifier = Modifier
                    .height(48.dp)
                    .width(if (mediaState.isActive) 118.dp else 92.dp),
                shape = RoundedCornerShape(uiPackLayout.cornerRadiusDp.coerceIn(10, 32).dp),
                alpha = uiPackLayout.glassAlpha.coerceIn(0.35f, 0.92f),
                onClick = onMediaClick
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    IdleWaveformIcon(
                        isPlaying = mediaState.isPlaying,
                        modifier = Modifier.size(width = 36.dp, height = 18.dp)
                    )
                    if (mediaState.isActive) {
                        IconButton(
                            onClick = onPlayPause,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = ObsidianColors.LuminousWhite,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            SmokedGlassSurface(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(uiPackLayout.cornerRadiusDp.coerceIn(10, 32).dp),
                alpha = uiPackLayout.glassAlpha.coerceIn(0.35f, 0.92f),
                onClick = onSearchClick
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = ObsidianColors.HairlineSilver,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Search",
                        color = ObsidianColors.HairlineSilver,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        }
        }
    }
}

private val IDLE_WAVEFORM_BARS = floatArrayOf(0.35f, 0.7f, 1.0f, 0.55f, 0.85f, 0.4f)

@Composable
private fun IdleWaveformIcon(
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val step = size.width / (IDLE_WAVEFORM_BARS.size - 1).coerceAtLeast(1)
        val strokeWidth = 2.dp.toPx()

        IDLE_WAVEFORM_BARS.forEachIndexed { index, fraction ->
            val x = index * step
            val barH = size.height * fraction
            val topY = (size.height - barH) / 2f
            drawLine(
                color = if (isPlaying) ObsidianColors.LuminousWhite else ObsidianColors.HairlineSilver,
                start = Offset(x, topY),
                end = Offset(x, topY + barH),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun readBatteryLevel(context: Context): Int {
    val bm = context.getSystemService(BatteryManager::class.java) ?: return 100
    val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    return if (pct in 0..100) pct else 100
}
