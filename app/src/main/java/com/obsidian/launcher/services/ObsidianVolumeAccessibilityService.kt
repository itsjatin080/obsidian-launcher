package com.obsidian.launcher.services

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.obsidian.launcher.ui.components.DynamicIslandPill
import com.obsidian.launcher.ui.components.RotaryVolumeDial
import com.obsidian.launcher.ui.theme.ObsidianTheme
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class ObsidianVolumeAccessibilityService : AccessibilityService() {

    private lateinit var audioManager: AudioManager
    private lateinit var windowManager: WindowManager
    private var overlayView: ComposeView? = null
    private var isOverlayAttached = false

    private var islandView: ComposeView? = null
    private var isIslandAttached = false

    private var shieldView: ComposeView? = null
    private var isShieldAttached = false

    @Volatile
    private var serviceConnectedAtMs = 0L
    private val volDownTimestamps = ArrayDeque<Long>()

    private var dialVisible by mutableStateOf(false)
    private var volumePercent by mutableIntStateOf(50)
    private var interactionTrigger by mutableLongStateOf(0L)

    private val lifecycleOwner = ServiceLifecycleOwner()

    private val screenLockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> LauncherLockStore.isSessionUnlocked = false
                Intent.ACTION_USER_PRESENT -> {
                    val safeMode = getSharedPreferences("obsidian_crash", MODE_PRIVATE).getBoolean("safe_mode", false)
                    val now = System.currentTimeMillis()
                    if (!safeMode &&
                        LauncherLockStore.isLockEnabled(this@ObsidianVolumeAccessibilityService) &&
                        !LauncherLockStore.isSessionUnlocked &&
                        (now - LauncherLockStore.lastUserPresentMs) >= 800L
                    ) {
                        LauncherLockStore.lastUserPresentMs = now
                        runCatching {
                            startActivity(
                                Intent(
                                    this@ObsidianVolumeAccessibilityService,
                                    com.obsidian.launcher.LauncherLockActivity::class.java
                                ).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    private var floatingTaskbar: FloatingEdgeTaskbarController? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        serviceConnectedAtMs = SystemClock.elapsedRealtime()
        audioManager = getSystemService(AudioManager::class.java)
        VolumeSyncRepository.init(this)
        com.obsidian.launcher.volume.TransportSoundEngine.init(this)
        windowManager = getSystemService(WindowManager::class.java)
        lifecycleOwner.onCreate()
        lifecycleOwner.onResume()

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(this, screenLockReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
        floatingTaskbar = FloatingEdgeTaskbarController(this).also { it.attach() }

        lifecycleOwner.lifecycleScope.launch {
            NotificationRepository.notifications.collect { list ->
                if (list.isNotEmpty()) {
                    showIslandOverlay()
                } else {
                    removeIslandOverlay()
                }
            }
        }
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val mode = audioManager.mode
        if (mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_RINGTONE) {
            return super.onKeyEvent(event)
        }
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    adjustMusicVolume(AudioManager.ADJUST_RAISE)
                    return true
                }

                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    val now = SystemClock.elapsedRealtime()
                    volDownTimestamps.addLast(now)
                    while (volDownTimestamps.isNotEmpty() && now - volDownTimestamps.first() > 1500L) {
                        volDownTimestamps.removeFirst()
                    }
                    if (volDownTimestamps.size >= 3) {
                        volDownTimestamps.clear()
                        emergencyKillAllOverlays()
                        return true
                    }
                    adjustMusicVolume(AudioManager.ADJUST_LOWER)
                    return true
                }
            }
        }
        return super.onKeyEvent(event)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val safeMode = getSharedPreferences("obsidian_crash", MODE_PRIVATE).getBoolean("safe_mode", false)
        if (safeMode) return
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val pkg = event.packageName?.toString()
            GameModeRepository.updateForegroundPackage(this, pkg)
            if (pkg != null && pkg != packageName && pkg != AppLockRepository.temporarilyUnlockedPackage) {
                if (AppLockRepository.isLocked(pkg)) {
                    performGlobalAction(GLOBAL_ACTION_HOME)
                    runCatching {
                        val lockIntent = android.content.Intent(
                            this,
                            com.obsidian.launcher.LauncherLockActivity::class.java
                        ).apply {
                            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            putExtra("locked_package", pkg)
                        }
                        startActivity(lockIntent)
                    }
                } else {
                    AppLockRepository.temporarilyUnlockedPackage = null
                }
            }
        }
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        floatingTaskbar?.detach()
        floatingTaskbar = null
        removeOverlay()
        removeIslandOverlay()
        hideAntiPeekShield()
        lifecycleOwner.onDestroy()
        if (instance === this) instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        floatingTaskbar?.detach()
        floatingTaskbar = null
        runCatching { unregisterReceiver(screenLockReceiver) }
        removeOverlay()
        removeIslandOverlay()
        lifecycleOwner.onDestroy()
        if (instance === this) instance = null
    }

    private fun emergencyKillAllOverlays() {
        floatingTaskbar?.detach()
        removeOverlay()
        removeIslandOverlay()
        hideAntiPeekShield()
        EyeDistanceGuard.setEnabled(false)
        PrivacySettingsRepository.setPocketGuard(false)
        SensorGuardManager.setUltraDim(0f)
        SensorGuardManager.stop()
        ObsidianCameraHub.stop()
        overlayView?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    private fun adjustMusicVolume(direction: Int) {
        VolumeSyncRepository.adjustStream(this, AudioManager.STREAM_MUSIC, direction)
        volumePercent = VolumeSyncRepository.musicPercent.value
        showOverlay()
        overlayView?.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    private fun showOverlay() {
        if (!isOverlayAttached) {
            val view = ComposeView(this).apply {
                setViewTreeLifecycleOwner(lifecycleOwner)
                setViewTreeSavedStateRegistryOwner(lifecycleOwner)
                setContent {
                    ObsidianTheme {
                        val activeStyle by VolumeSyncRepository.activeLeverStyle.collectAsState()
                        val livePct by VolumeSyncRepository.musicPercent.collectAsState()
                        androidx.compose.runtime.LaunchedEffect(livePct, dialVisible) {
                            kotlinx.coroutines.delay(2200L)
                            dialVisible = false
                            removeOverlay()
                        }
                        com.obsidian.launcher.volume.TransportVolumeLever(
                            style = activeStyle,
                            volumePercent = livePct,
                            streamType = AudioManager.STREAM_MUSIC,
                            leverWidth = 84.dp,
                            leverHeight = 236.dp
                        )
                    }
                }
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.END or Gravity.CENTER_VERTICAL
            }
            runCatching {
                windowManager.addView(view, params)
                overlayView = view
                isOverlayAttached = true
            }
        }
        dialVisible = true
        interactionTrigger = System.currentTimeMillis()
    }

    private fun removeOverlay() {
        if (isOverlayAttached && overlayView != null) {
            runCatching { windowManager.removeViewImmediate(overlayView) }
            overlayView = null
            isOverlayAttached = false
        }
    }

    private fun showIslandOverlay() {
        if (isIslandAttached) return
        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setContent {
                val notifications by NotificationRepository.notifications.collectAsState()
                ObsidianTheme {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        DynamicIslandPill(
                            notifications = notifications,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        }
        runCatching {
            windowManager.addView(view, params)
            islandView = view
            isIslandAttached = true
        }
    }

    private fun removeIslandOverlay() {
        if (isIslandAttached && islandView != null) {
            runCatching { windowManager.removeViewImmediate(islandView) }
            islandView = null
            isIslandAttached = false
        }
    }

    private fun readMusicVolumePercent(): Int {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return ((current.toFloat() / max.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    }

    private fun setMusicVolumePercent(percent: Int) {
        VolumeSyncRepository.setStreamPercent(this, AudioManager.STREAM_MUSIC, percent)
    }

    private class ServiceLifecycleOwner : LifecycleOwner, SavedStateRegistryOwner {
        private val registry = LifecycleRegistry(this)
        private val savedStateController = SavedStateRegistryController.create(this)

        override val lifecycle: Lifecycle get() = registry
        override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

        fun onCreate() {
            savedStateController.performRestore(null)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        }

        fun onResume() {
            registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }

        fun onDestroy() {
            registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            registry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        }
    }

    companion object {
        @Volatile
        var instance: ObsidianVolumeAccessibilityService? = null
            private set

        fun isEnabled(): Boolean = instance != null

        fun showAntiPeekShield() {
            val s = instance ?: return
            if (SystemClock.elapsedRealtime() - s.serviceConnectedAtMs < 3000L) return
            if (s.isShieldAttached) return
            val view = ComposeView(s).apply {
                setViewTreeLifecycleOwner(s.lifecycleOwner)
                setViewTreeSavedStateRegistryOwner(s.lifecycleOwner)
                setContent {
                    ObsidianTheme {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(com.obsidian.launcher.ui.theme.ObsidianColors.PitchBlack)
                                .navigationBarsPadding()
                                .padding(bottom = 48.dp)
                        ) {
                            com.obsidian.launcher.ui.components.SmokedGlassSurface(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .pointerInput(Unit) {
                                        detectTapGestures(
                                            onLongPress = { s.emergencyKillAllOverlays() }
                                        )
                                    },
                                shape = androidx.compose.foundation.shape.CircleShape
                            ) {
                                Text(
                                    text = "Hold 2s to Close",
                                    color = com.obsidian.launcher.ui.theme.ObsidianColors.HairlineSilver,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.OPAQUE
            )
            runCatching {
                s.windowManager.addView(view, params)
                s.shieldView = view
                s.isShieldAttached = true
            }
        }

        fun hideAntiPeekShield() {
            val s = instance ?: return
            if (s.isShieldAttached && s.shieldView != null) {
                runCatching { s.windowManager.removeViewImmediate(s.shieldView) }
                s.shieldView = null
                s.isShieldAttached = false
            }
        }

        fun lockScreen(): Boolean {
            val service = instance ?: return false
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                service.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            } else {
                false
            }
        }

        fun takeScreenshot(): Boolean {
            val service = instance ?: return false
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                service.performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
            } else {
                false
            }
        }

        fun pressBack(): Boolean = instance?.performGlobalAction(GLOBAL_ACTION_BACK) ?: false

        fun pressHome(): Boolean = instance?.performGlobalAction(GLOBAL_ACTION_HOME) ?: false

        fun readScreenSummary(): String {
            val root = instance?.rootInActiveWindow ?: return "NO_WINDOW"
            val sb = StringBuilder()
            fun walk(node: android.view.accessibility.AccessibilityNodeInfo?) {
                if (node == null || sb.length > 1200) return
                if (node.isPassword) {
                    sb.append("PASSWORD_FIELD ")
                    return
                }
                val t = node.text?.toString()?.trim()
                if (!t.isNullOrEmpty()) sb.append(t).append(" | ")
                for (i in 0 until node.childCount) walk(node.getChild(i))
            }
            walk(root)
            return sb.toString()
        }
    }
}
