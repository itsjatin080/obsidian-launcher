package com.obsidian.launcher

import android.Manifest
import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import androidx.fragment.app.FragmentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.obsidian.launcher.apps.AppNavSettingsStore
import com.obsidian.launcher.apps.GestureAction
import com.obsidian.launcher.apps.MotionMode
import com.obsidian.launcher.clock.ClockPresetStore
import com.obsidian.launcher.clock.ClockStudioScreen
import com.obsidian.launcher.colors.ColorSettingsStore
import com.obsidian.launcher.colors.ColorsStudioScreen
import com.obsidian.launcher.compass.CompassPresetStore
import com.obsidian.launcher.compass.CompassStudioScreen
import com.obsidian.launcher.core.BuildInstanceIdManager
import com.obsidian.launcher.fonts.FontSettingsStore
import com.obsidian.launcher.fonts.FontsStudioScreen
import com.obsidian.launcher.motion.MotionPresetStore
import com.obsidian.launcher.motion.MotionShopScreen
import com.obsidian.launcher.motion.ObsidianMotionEngine
import com.obsidian.launcher.studio.FullSetupStudioScreen
import com.obsidian.launcher.layout.LayoutPresetStore
import com.obsidian.launcher.link.ObsidianLinkScreen
import com.obsidian.launcher.notifications.NotificationSettingsStore
import com.obsidian.launcher.notifications.NotificationStudioScreen
import com.obsidian.launcher.notifications.ObsidianNotificationCenter
import com.obsidian.launcher.studio.GlassSettingsStore
import com.obsidian.launcher.studio.ObsidianStudioHub
import com.obsidian.launcher.studio.StudioProfileStore
import com.obsidian.launcher.theme.ObsidianThemeController
import com.obsidian.launcher.theme.ObsidianThemeProvider
import com.obsidian.launcher.wallpaper.WallpaperPresetStore
import com.obsidian.launcher.wallpaper.WallpaperStudioScreen
import com.obsidian.launcher.link.ObsidianLinkStore
import com.obsidian.launcher.services.AntiPeekAnalyzer
import com.obsidian.launcher.services.AntiPeekMode
import com.obsidian.launcher.services.AppEntry
import com.obsidian.launcher.services.AppLockRepository
import com.obsidian.launcher.services.AppRepository
import com.obsidian.launcher.services.ClipboardNotesRepository
import com.obsidian.launcher.services.DialSide
import com.obsidian.launcher.services.FocusRepository
import com.obsidian.launcher.services.FolderRepository
import com.obsidian.launcher.services.GameModeRepository
import com.obsidian.launcher.services.MediaSessionRepository
import com.obsidian.launcher.services.NotificationFilterRepository
import com.obsidian.launcher.services.NotificationRepository
import com.obsidian.launcher.services.NotificationVaultRepository
import com.obsidian.launcher.services.ObsidianKeepAliveService
import com.obsidian.launcher.services.ObsidianSettingsRepository
import com.obsidian.launcher.services.ObsidianVolumeAccessibilityService
import com.obsidian.launcher.services.PrivacySettingsRepository
import com.obsidian.launcher.services.ShakeTorchDetector
import com.obsidian.launcher.ui.components.ControlCenterOverlay
import com.obsidian.launcher.ui.components.EdgeQuickActionArc
import com.obsidian.launcher.ui.components.RotaryVolumeDial
import com.obsidian.launcher.ui.screens.AppsDrawerScreen
import com.obsidian.launcher.ui.screens.CalculatorConverterScreen
import com.obsidian.launcher.ui.screens.DiagnosticsScreen
import com.obsidian.launcher.ui.screens.FocusModeScreen
import com.obsidian.launcher.ui.screens.FuzzySearchScreen
import com.obsidian.launcher.ui.screens.HomeScreen
import com.obsidian.launcher.ui.screens.LockedNotesScreen
import com.obsidian.launcher.ui.screens.MusicPlayerScreen
import com.obsidian.launcher.welcome.WelcomeGreetingOverlay
import com.obsidian.launcher.welcome.WelcomeSessionGate
import com.obsidian.launcher.welcome.WelcomeSettingsStore
import com.obsidian.launcher.welcome.WelcomeStudioScreen
import com.obsidian.launcher.ui.screens.NotesClipboardScreen
import com.obsidian.launcher.ui.screens.NotificationVaultScreen
import com.obsidian.launcher.ui.screens.OledChargingScreen
import com.obsidian.launcher.ui.screens.ScreenTimeScreen
import com.obsidian.launcher.ui.screens.SetupWizardScreen
import com.obsidian.launcher.ui.screens.SplashScreen
import com.obsidian.launcher.ui.screens.StandbyClockScreen
import com.obsidian.launcher.ui.screens.SystemSettingsScreen
import com.obsidian.launcher.ui.screens.TimerScreen
import com.obsidian.launcher.ui.screens.UtilityLightScreen
import com.obsidian.launcher.ui.screens.VoiceMemoScreen
import com.obsidian.launcher.ui.theme.ObsidianColors
import com.obsidian.launcher.ui.theme.ObsidianTheme
import kotlin.math.roundToInt

private enum class LauncherRoute {
    SPLASH,
    SETUP,
    HOME
}

private enum class HomeOverlay {
    NONE,
    CONTROL_CENTER,
    APPS_DRAWER,
    FUZZY_SEARCH,
    MUSIC_PLAYER,
    NOTIFICATION_VAULT,
    FOCUS_MODE,
    SYSTEM_SETTINGS,
    STANDBY_CLOCK,
    NOTES_CLIPBOARD,
    CALCULATOR,
    SCREEN_TIME,
    DIAGNOSTICS,
    TIMERS,
    VOICE_MEMOS,
    UTILITY_LIGHT,
    OBSIDIAN_LINK,
    LOCKED_NOTES,
    CLOCK_STUDIO,
    WALLPAPER_STUDIO,
    LAYOUT_STUDIO,
    OBSIDIAN_STUDIO,
    NOTIFICATION_STUDIO,
    NOTIFICATION_CENTER,
    COMPASS_STUDIO,
    WELCOME_STUDIO,
    FONTS_STUDIO,
    COLORS_STUDIO,
    MOTION_SHOP,
    FULL_SETUP_STUDIO
}

class MainActivity : FragmentActivity() {

    companion object {
        const val EXTRA_OPEN_OVERLAY = "extra_open_overlay"
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    private lateinit var audioManager: AudioManager
    private lateinit var mediaRepository: MediaSessionRepository

    private var dialVisible by mutableStateOf(false)
    private var volumePercent by mutableIntStateOf(50)
    private var dialInteractionTrigger by mutableLongStateOf(0L)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        // Request 120Hz high-refresh-rate display mode on supported devices
        window.attributes = window.attributes.apply {
            preferredRefreshRate = 120f
        }

        audioManager = getSystemService(AudioManager::class.java)
        volumePercent = readMusicVolumePercent()
        AppLockRepository.init(this)
        NotificationVaultRepository.init(this)
        ObsidianSettingsRepository.init(this)
        FocusRepository.init(this)
        FolderRepository.init(this)
        ClipboardNotesRepository.init(this)
        NotificationFilterRepository.init(this)
        PrivacySettingsRepository.init(this)
        ObsidianLinkStore.init(this)
        ClockPresetStore.init(this)
        WallpaperPresetStore.init(this)
        LayoutPresetStore.init(this)
        GlassSettingsStore.init(this)
        StudioProfileStore.init(this)
        AppNavSettingsStore.init(this)
        NotificationSettingsStore.init(this)
        CompassPresetStore.init(this)
        WelcomeSettingsStore.init(this)
        FontSettingsStore.init(this)
        ColorSettingsStore.init(this)
        MotionPresetStore.init(this)
        lifecycleScope.launch {
            BuildInstanceIdManager.getOrCreateBuildId(applicationContext)
        }
        ObsidianKeepAliveService.start(this)
        mediaRepository = MediaSessionRepository(this)
        mediaRepository.start()

        val prefs = getSharedPreferences("obsidian_prefs", Context.MODE_PRIVATE)
        val setupDone = prefs.getBoolean("setup_complete", false)

        setContent {
            var route by remember {
                mutableStateOf(if (setupDone) LauncherRoute.HOME else LauncherRoute.SPLASH)
            }
            var overlay by remember { mutableStateOf(HomeOverlay.NONE) }
            LaunchedEffect(intent?.getStringExtra(EXTRA_OPEN_OVERLAY)) {
                when (intent?.getStringExtra(EXTRA_OPEN_OVERLAY)) {
                    "FOCUS_MODE" -> overlay = HomeOverlay.FOCUS_MODE
                    "DIAGNOSTICS" -> overlay = HomeOverlay.DIAGNOSTICS
                    "OBSIDIAN_LINK" -> overlay = HomeOverlay.OBSIDIAN_LINK
                }
                intent?.removeExtra(EXTRA_OPEN_OVERLAY)
            }
            var apps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }

            var antiPeekEnabled by remember { mutableStateOf(false) }
            var antiPeekMode by remember { mutableStateOf(AntiPeekMode.OLED_SHIELD) }
            var oledShieldActive by remember { mutableStateOf(false) }
            var chargingScreenActive by remember { mutableStateOf(false) }
            var chargingBatteryPct by remember { mutableIntStateOf(100) }

            val notifications by NotificationRepository.notifications.collectAsState()
            val vaultEntries by NotificationVaultRepository.entries.collectAsState()
            val mediaState by mediaRepository.mediaState.collectAsState()
            val settings by ObsidianSettingsRepository.settings.collectAsState()
            val isGameActive by GameModeRepository.isGameActive.collectAsState()
            val lifecycleOwner = LocalLifecycleOwner.current
            val shakeTorchDetector = remember { ShakeTorchDetector(this) }

            LaunchedEffect(isGameActive) {
                if (isGameActive) {
                    shakeTorchDetector.stop()
                }
            }

            DisposableEffect(lifecycleOwner, settings.shakeToTorchEnabled, isGameActive) {
                val obs = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME && !isGameActive) {
                        mediaRepository.refresh()
                        if (settings.shakeToTorchEnabled) shakeTorchDetector.start()
                    } else if (event == Lifecycle.Event.ON_PAUSE) {
                        shakeTorchDetector.stop()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(obs)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(obs)
                    shakeTorchDetector.stop()
                }
            }

            DisposableEffect(Unit) {
                val powerReceiver = object : BroadcastReceiver() {
                    override fun onReceive(ctx: Context?, intent: Intent?) {
                        when (intent?.action) {
                            Intent.ACTION_POWER_CONNECTED -> chargingScreenActive = true
                            Intent.ACTION_BATTERY_CHANGED -> {
                                val lvl = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                                if (lvl >= 0 && scale > 0) {
                                    chargingBatteryPct = (lvl * 100) / scale
                                }
                            }
                        }
                    }
                }
                val filter = IntentFilter().apply {
                    addAction(Intent.ACTION_POWER_CONNECTED)
                    addAction(Intent.ACTION_BATTERY_CHANGED)
                }
                ContextCompat.registerReceiver(this@MainActivity, powerReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
                onDispose { unregisterReceiver(powerReceiver) }
            }

            val antiPeekAnalyzer = remember {
                AntiPeekAnalyzer(this) {
                    if (antiPeekMode == AntiPeekMode.LOCK_SCREEN) {
                        val locked = ObsidianVolumeAccessibilityService.lockScreen()
                        if (!locked) oledShieldActive = true
                    } else {
                        oledShieldActive = true
                    }
                }
            }

            val cameraPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted) {
                    antiPeekEnabled = true
                    antiPeekAnalyzer.start(lifecycleOwner)
                }
            }

            LaunchedEffect(Unit) {
                apps = AppRepository.loadLaunchableApps(this@MainActivity)
            }

            DisposableEffect(lifecycleOwner, antiPeekEnabled) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> {
                            if (antiPeekEnabled) antiPeekAnalyzer.start(lifecycleOwner)
                        }
                        Lifecycle.Event.ON_PAUSE -> {
                            antiPeekAnalyzer.stop()
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            DisposableEffect(Unit) {
                onDispose {
                    antiPeekAnalyzer.release()
                }
            }

            val themeController = remember { ObsidianThemeController(applicationContext) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                DisposableEffect(Unit) {
                    val wm = WallpaperManager.getInstance(applicationContext)
                    val listener = WallpaperManager.OnColorsChangedListener { _, which ->
                        if ((which and WallpaperManager.FLAG_SYSTEM) != 0) {
                            themeController.rescanWallpaper()
                        }
                    }
                    try {
                        wm.addOnColorsChangedListener(listener, Handler(Looper.getMainLooper()))
                    } catch (_: Exception) {}
                    onDispose {
                        try { wm.removeOnColorsChangedListener(listener) } catch (_: Exception) {}
                    }
                }
            }
            ObsidianThemeProvider(controller = themeController) {
            ObsidianTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = route,
                        transitionSpec = {
                            fadeIn(tween(220, easing = FastOutSlowInEasing)) togetherWith
                                fadeOut(tween(220, easing = FastOutSlowInEasing))
                        },
                        label = "routeTransition"
                    ) { currentRoute ->
                        when (currentRoute) {
                            LauncherRoute.SPLASH -> {
                                SplashScreen(
                                    onFinished = {
                                        route = LauncherRoute.SETUP
                                    }
                                )
                            }

                            LauncherRoute.SETUP -> {
                                SetupWizardScreen(
                                    onEnterObsidian = {
                                        prefs.edit().putBoolean("setup_complete", true).apply()
                                        route = LauncherRoute.HOME
                                    }
                                )
                            }

                            LauncherRoute.HOME -> {
                                val navSettings by AppNavSettingsStore.settings.collectAsState()
                                val welcomeSpec by WelcomeSettingsStore.spec.collectAsState()
                                val motionSettings by MotionPresetStore.settings.collectAsState()
                                val motionMode = if (motionSettings.masterMode == MotionMode.OFF_INSTANT) {
                                    MotionMode.OFF_INSTANT
                                } else {
                                    navSettings.effectiveMotionMode(this@MainActivity)
                                }
                                var showWelcome by remember {
                                    val shouldShow = welcomeSpec.enabled &&
                                        motionMode != MotionMode.OFF_INSTANT &&
                                        !WelcomeSessionGate.hasShownThisProcess
                                    if (shouldShow) WelcomeSessionGate.hasShownThisProcess = true
                                    mutableStateOf(shouldShow)
                                }
                                val handleGesture: (GestureAction) -> Unit = { action ->
                                    when (action) {
                                        GestureAction.NONE -> Unit
                                        GestureAction.OPEN_APPS -> overlay = HomeOverlay.APPS_DRAWER
                                        GestureAction.OPEN_SEARCH -> overlay = HomeOverlay.FUZZY_SEARCH
                                        GestureAction.OPEN_CONTROL_CENTER -> overlay = HomeOverlay.CONTROL_CENTER
                                        GestureAction.LOCK_SCREEN -> {
                                            com.obsidian.launcher.services.ObsidianVolumeAccessibilityService.instance
                                                ?.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
                                        }
                                        GestureAction.OPEN_VAULT -> overlay = HomeOverlay.NOTIFICATION_VAULT
                                        GestureAction.OPEN_OBSIDIAN_LINK -> overlay = HomeOverlay.OBSIDIAN_LINK
                                        GestureAction.OPEN_STUDIO -> overlay = HomeOverlay.OBSIDIAN_STUDIO
                                    }
                                }
                                HomeScreen(
                                    notifications = notifications,
                                    mediaState = mediaState,
                                    onPlayPause = { mediaRepository.togglePlayPause() },
                                    onSwipeDown = {
                                        if (!navSettings.disableAllSwipes) handleGesture(navSettings.swipeDownAction)
                                    },
                                    onSwipeUp = {
                                        if (!navSettings.disableAllSwipes) handleGesture(navSettings.swipeUpAction)
                                    },
                                    onSearchClick = { overlay = HomeOverlay.FUZZY_SEARCH },
                                    onMediaClick = { overlay = HomeOverlay.MUSIC_PLAYER },
                                    onCompassClick = { overlay = HomeOverlay.COMPASS_STUDIO },
                                    isModalOpen = overlay != HomeOverlay.NONE
                                )

                                AnimatedContent(
                                    targetState = overlay,
                                    transitionSpec = {
                                        val effectiveOverlayMode = if (motionSettings.followAndroidReduceMotion) {
                                            ObsidianMotionEngine.effectiveMode(this@MainActivity, motionSettings)
                                        } else {
                                            motionMode
                                        }
                                        ObsidianMotionEngine.overlayTransition(motionSettings, effectiveOverlayMode)
                                    },
                                    label = "overlayTransition"
                                ) { currentOverlay ->
                                    when (currentOverlay) {
                                    HomeOverlay.NONE -> Unit
                                    HomeOverlay.CONTROL_CENTER -> {
                                        ControlCenterOverlay(
                                            mediaState = mediaState,
                                            antiPeekEnabled = antiPeekEnabled,
                                            antiPeekMode = antiPeekMode,
                                            onToggleAntiPeek = {
                                                if (antiPeekEnabled) {
                                                    antiPeekEnabled = false
                                                    antiPeekAnalyzer.stop()
                                                } else {
                                                    val granted = ContextCompat.checkSelfPermission(
                                                        this@MainActivity,
                                                        Manifest.permission.CAMERA
                                                    ) == PackageManager.PERMISSION_GRANTED
                                                    if (granted) {
                                                        antiPeekEnabled = true
                                                        antiPeekAnalyzer.start(lifecycleOwner)
                                                    } else {
                                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                                    }
                                                }
                                            },
                                            onToggleAntiPeekMode = {
                                                antiPeekMode = if (antiPeekMode == AntiPeekMode.OLED_SHIELD) {
                                                    AntiPeekMode.LOCK_SCREEN
                                                } else {
                                                    AntiPeekMode.OLED_SHIELD
                                                }
                                            },
                                            onPlayPause = { mediaRepository.togglePlayPause() },
                                            onSkipNext = { mediaRepository.skipNext() },
                                            onOpenMusicPlayer = { overlay = HomeOverlay.MUSIC_PLAYER },
                                            onOpenSystemSettings = { overlay = HomeOverlay.SYSTEM_SETTINGS },
                                            onDismiss = { overlay = HomeOverlay.NONE }
                                        )
                                    }

                                    HomeOverlay.FOCUS_MODE -> {
                                        FocusModeScreen(
                                            apps = apps,
                                            onDismiss = { overlay = HomeOverlay.NONE }
                                        )
                                    }

                                    HomeOverlay.SYSTEM_SETTINGS -> {
                                        SystemSettingsScreen(
                                            onOpenFocusMode = { overlay = HomeOverlay.FOCUS_MODE },
                                            onOpenDiagnostics = { overlay = HomeOverlay.DIAGNOSTICS },
                                            onOpenObsidianLink = { overlay = HomeOverlay.OBSIDIAN_LINK },
                                            onOpenLockedNotes = { overlay = HomeOverlay.LOCKED_NOTES },
                                            onOpenClockStudio = { overlay = HomeOverlay.CLOCK_STUDIO },
                                            onOpenWallpaperStudio = { overlay = HomeOverlay.WALLPAPER_STUDIO },
                                            onOpenLayoutStudio = { overlay = HomeOverlay.LAYOUT_STUDIO },
                                            onOpenObsidianStudio = { overlay = HomeOverlay.OBSIDIAN_STUDIO },
                                            onOpenNotificationStudio = { overlay = HomeOverlay.NOTIFICATION_STUDIO },
                                            onOpenCompassStudio = { overlay = HomeOverlay.COMPASS_STUDIO },
                                            onOpenWelcomeStudio = { overlay = HomeOverlay.WELCOME_STUDIO },
                                            onDismiss = { overlay = HomeOverlay.NONE }
                                        )
                                    }

                                    HomeOverlay.CLOCK_STUDIO -> {
                                        ClockStudioScreen(onDismiss = { overlay = HomeOverlay.NONE })
                                    }

                                    HomeOverlay.WALLPAPER_STUDIO -> {
                                        WallpaperStudioScreen(onDismiss = { overlay = HomeOverlay.NONE })
                                    }

                                    HomeOverlay.LAYOUT_STUDIO -> {
                                        FullSetupStudioScreen(onDismiss = { overlay = HomeOverlay.NONE })
                                    }

                                    HomeOverlay.OBSIDIAN_STUDIO -> {
                                        ObsidianStudioHub(
                                            apps = apps,
                                            onOpenFocusMode = { overlay = HomeOverlay.FOCUS_MODE },
                                            onOpenDiagnostics = { overlay = HomeOverlay.DIAGNOSTICS },
                                            onOpenObsidianLink = { overlay = HomeOverlay.OBSIDIAN_LINK },
                                            onDismiss = { overlay = HomeOverlay.NONE }
                                        )
                                    }

                                    HomeOverlay.NOTIFICATION_STUDIO -> {
                                        NotificationStudioScreen(
                                            apps = apps,
                                            onDismiss = { overlay = HomeOverlay.NONE }
                                        )
                                    }

                                    HomeOverlay.NOTIFICATION_CENTER -> {
                                        ObsidianNotificationCenter(onDismiss = { overlay = HomeOverlay.NONE })
                                    }

                                    HomeOverlay.COMPASS_STUDIO -> {
                                        CompassStudioScreen(onDismiss = { overlay = HomeOverlay.NONE })
                                    }

                                    HomeOverlay.WELCOME_STUDIO -> {
                                        WelcomeStudioScreen(
                                            onDismiss = { overlay = HomeOverlay.NONE },
                                            onPreviewFullScreen = {
                                                if (welcomeSpec.enabled && motionMode != MotionMode.OFF_INSTANT) {
                                                    showWelcome = true
                                                }
                                            }
                                        )
                                    }

                                    HomeOverlay.FONTS_STUDIO -> {
                                        FontsStudioScreen(onDismiss = { overlay = HomeOverlay.NONE })
                                    }

                                    HomeOverlay.COLORS_STUDIO -> {
                                        ColorsStudioScreen(onDismiss = { overlay = HomeOverlay.NONE })
                                    }

                                    HomeOverlay.MOTION_SHOP -> {
                                        MotionShopScreen(onDismiss = { overlay = HomeOverlay.NONE })
                                    }

                                    HomeOverlay.FULL_SETUP_STUDIO -> {
                                        FullSetupStudioScreen(onDismiss = { overlay = HomeOverlay.NONE })
                                    }

                                    HomeOverlay.LOCKED_NOTES -> {
                                        LockedNotesScreen(onDismiss = { overlay = HomeOverlay.NONE })
                                    }

                                    HomeOverlay.DIAGNOSTICS -> {
                                        DiagnosticsScreen(onDismiss = { overlay = HomeOverlay.NONE })
                                    }

                                    HomeOverlay.APPS_DRAWER -> {
                                        AppsDrawerScreen(
                                            apps = apps,
                                            onDismiss = { overlay = HomeOverlay.NONE }
                                        )
                                    }

                                    HomeOverlay.FUZZY_SEARCH -> {
                                        FuzzySearchScreen(
                                            apps = apps,
                                            onOpenVault = { overlay = HomeOverlay.NOTIFICATION_VAULT },
                                            onOpenStandby = { overlay = HomeOverlay.STANDBY_CLOCK },
                                            onOpenNotes = { overlay = HomeOverlay.NOTES_CLIPBOARD },
                                            onOpenCalculator = { overlay = HomeOverlay.CALCULATOR },
                                            onOpenScreenTime = { overlay = HomeOverlay.SCREEN_TIME },
                                            onOpenTimers = { overlay = HomeOverlay.TIMERS },
                                            onOpenMemos = { overlay = HomeOverlay.VOICE_MEMOS },
                                            onOpenLight = { overlay = HomeOverlay.UTILITY_LIGHT },
                                            onOpenLink = { overlay = HomeOverlay.OBSIDIAN_LINK },
                                            onDismiss = { overlay = HomeOverlay.NONE }
                                        )
                                    }

                                    HomeOverlay.OBSIDIAN_LINK -> {
                                        ObsidianLinkScreen(onDismiss = { overlay = HomeOverlay.NONE })
                                    }

                                    HomeOverlay.TIMERS -> {
                                        TimerScreen(onDismiss = { overlay = HomeOverlay.NONE })
                                    }

                                    HomeOverlay.VOICE_MEMOS -> {
                                        VoiceMemoScreen(onDismiss = { overlay = HomeOverlay.NONE })
                                    }

                                    HomeOverlay.UTILITY_LIGHT -> {
                                        UtilityLightScreen(onDismiss = { overlay = HomeOverlay.NONE })
                                    }

                                    HomeOverlay.STANDBY_CLOCK -> {
                                        StandbyClockScreen(onDismiss = { overlay = HomeOverlay.NONE })
                                    }

                                    HomeOverlay.NOTES_CLIPBOARD -> {
                                        NotesClipboardScreen(onDismiss = { overlay = HomeOverlay.NONE })
                                    }

                                    HomeOverlay.CALCULATOR -> {
                                        CalculatorConverterScreen(onDismiss = { overlay = HomeOverlay.NONE })
                                    }

                                    HomeOverlay.SCREEN_TIME -> {
                                        ScreenTimeScreen(onDismiss = { overlay = HomeOverlay.NONE })
                                    }

                                    HomeOverlay.NOTIFICATION_VAULT -> {
                                        NotificationVaultScreen(
                                            entries = vaultEntries,
                                            onClearAll = { NotificationVaultRepository.clearAll() },
                                            onDismiss = { overlay = HomeOverlay.NONE }
                                        )
                                    }

                                    HomeOverlay.MUSIC_PLAYER -> {
                                        MusicPlayerScreen(
                                            mediaState = mediaState,
                                            onPlayPause = { mediaRepository.togglePlayPause() },
                                            onSkipNext = { mediaRepository.skipNext() },
                                            onSkipPrevious = { mediaRepository.skipPrevious() },
                                            onDismiss = { overlay = HomeOverlay.NONE }
                                        )
                                    }
                                }
                                }
                                if (showWelcome) {
                                    WelcomeGreetingOverlay(
                                        spec = welcomeSpec,
                                        onDismiss = { showWelcome = false }
                                    )
                                }
                            }
                        }
                    }

                    RotaryVolumeDial(
                        visible = dialVisible,
                        volumePercent = volumePercent,
                        interactionTrigger = dialInteractionTrigger,
                        holdSeconds = settings.dialHoldSeconds,
                        onVolumeChange = { newPercent ->
                            setMusicVolumePercent(newPercent)
                            volumePercent = newPercent
                            dialInteractionTrigger = System.currentTimeMillis()
                        },
                        onInteraction = {
                            dialInteractionTrigger = System.currentTimeMillis()
                        },
                        onDismiss = { dialVisible = false },
                        modifier = Modifier.align(
                            if (settings.dialSide == DialSide.LEFT) Alignment.CenterStart else Alignment.CenterEnd
                        )
                    )

                    if (route == LauncherRoute.HOME && overlay == HomeOverlay.NONE) {
                        EdgeQuickActionArc(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(bottom = 160.dp)
                        )
                    }

                    if (chargingScreenActive && settings.oledChargingEnabled) {
                        OledChargingScreen(
                            batteryPercent = chargingBatteryPct,
                            chargingLabel = "CHARGING",
                            onDismiss = { chargingScreenActive = false }
                        )
                    }

                    if (oledShieldActive) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(ObsidianColors.PitchBlack)
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onDoubleTap = { oledShieldActive = false }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "Privacy Shield Active",
                                    color = ObsidianColors.HairlineSilver.copy(alpha = 0.5f),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Light
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Double-tap to unlock",
                                    color = ObsidianColors.HairlineSilver.copy(alpha = 0.35f),
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        mediaRepository.stop()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    adjustMusicVolume(AudioManager.ADJUST_RAISE)
                    return true
                }

                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    adjustMusicVolume(AudioManager.ADJUST_LOWER)
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun adjustMusicVolume(direction: Int) {
        audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0)
        window.decorView.performHapticFeedback(HapticFeedbackConstants.TEXT_HANDLE_MOVE)
        volumePercent = readMusicVolumePercent()
        dialVisible = true
        dialInteractionTrigger = System.currentTimeMillis()
    }

    private fun readMusicVolumePercent(): Int {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return ((current.toFloat() / max.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    }

    private fun setMusicVolumePercent(percent: Int) {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = ((percent.coerceIn(0, 100) / 100f) * max).roundToInt()
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
    }
}
