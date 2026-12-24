package com.obsidian.launcher.services

import android.content.Context
import android.media.AudioManager
import android.view.KeyEvent
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@Immutable
data class TimerState(
    val isActive: Boolean = false,
    val isPaused: Boolean = false,
    val totalMs: Long = 0L,
    val remainingMs: Long = 0L
)

object TimerRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    private val _state = MutableStateFlow(TimerState())
    val state: StateFlow<TimerState> = _state.asStateFlow()

    fun start(minutes: Int) {
        val total = minutes.coerceAtLeast(1) * 60_000L
        _state.value = TimerState(isActive = true, isPaused = false, totalMs = total, remainingMs = total)
        launchTicker()
    }

    fun togglePause() {
        val s = _state.value
        if (!s.isActive) return
        val nextPaused = !s.isPaused
        _state.value = s.copy(isPaused = nextPaused)
        if (!nextPaused) launchTicker() else job?.cancel()
    }

    fun cancel() {
        job?.cancel()
        _state.value = TimerState()
    }

    private fun launchTicker() {
        job?.cancel()
        job = scope.launch {
            while (_state.value.isActive && !_state.value.isPaused && _state.value.remainingMs > 0L) {
                delay(1000L)
                val next = (_state.value.remainingMs - 1000L).coerceAtLeast(0L)
                if (next == 0L) {
                    _state.value = TimerState()
                    val am = appContext?.getSystemService(AudioManager::class.java)
                    am?.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE))
                    am?.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE))
                    break
                } else {
                    _state.value = _state.value.copy(remainingMs = next)
                }
            }
        }
    }
}
