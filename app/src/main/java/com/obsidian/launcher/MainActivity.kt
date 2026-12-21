package com.obsidian.launcher

import android.content.Context
import android.graphics.Color
import android.media.AudioManager
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.obsidian.launcher.ui.components.RotaryVolumeDial
import com.obsidian.launcher.ui.screens.HomeScreen
import com.obsidian.launcher.ui.screens.SetupWizardScreen
import com.obsidian.launcher.ui.screens.SplashScreen
import com.obsidian.launcher.ui.theme.ObsidianTheme
import kotlin.math.roundToInt

private enum class LauncherRoute {
    SPLASH,
    SETUP,
    HOME
}

class MainActivity : ComponentActivity() {

    private lateinit var audioManager: AudioManager
    private var dialVisible by mutableStateOf(false)
    private var volumePercent by mutableIntStateOf(50)
    private var dialInteractionTrigger by mutableLongStateOf(0L)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        audioManager = getSystemService(AudioManager::class.java)
        volumePercent = readMusicVolumePercent()

        val prefs = getSharedPreferences("obsidian_prefs", Context.MODE_PRIVATE)
        val setupDone = prefs.getBoolean("setup_complete", false)

        setContent {
            var route by remember { mutableStateOf(LauncherRoute.SPLASH) }

            ObsidianTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    when (route) {
                        LauncherRoute.SPLASH -> {
                            SplashScreen(
                                onFinished = {
                                    route = if (setupDone) LauncherRoute.HOME else LauncherRoute.SETUP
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
                            HomeScreen()
                        }
                    }

                    RotaryVolumeDial(
                        visible = dialVisible,
                        volumePercent = volumePercent,
                        interactionTrigger = dialInteractionTrigger,
                        onVolumeChange = { newPercent ->
                            setMusicVolumePercent(newPercent)
                            volumePercent = newPercent
                            dialInteractionTrigger = System.currentTimeMillis()
                        },
                        onDismiss = { dialVisible = false },
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )
                }
            }
        }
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
