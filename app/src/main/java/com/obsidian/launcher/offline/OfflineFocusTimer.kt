package com.obsidian.launcher.offline

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

data class FocusTimerState(
    val remainingSeconds: Int = 25 * 60,
    val totalSeconds: Int = 25 * 60,
    val isRunning: Boolean = false
) {
    val formatted: String
        get() {
            val m = (remainingSeconds / 60).coerceAtLeast(0)
            val s = (remainingSeconds % 60).coerceAtLeast(0)
            return String.format(Locale.US, "%02d:%02d", m, s)
        }
}

class OfflineFocusTimer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickJob: Job? = null

    private val _state = MutableStateFlow(FocusTimerState())
    val state: StateFlow<FocusTimerState> = _state.asStateFlow()

    fun setMinutes(minutes: Int) {
        pause()
        val secs = (minutes.coerceIn(1, 180)) * 60
        _state.value = FocusTimerState(remainingSeconds = secs, totalSeconds = secs, isRunning = false)
    }

    fun start() {
        if (_state.value.isRunning || _state.value.remainingSeconds <= 0) return
        _state.value = _state.value.copy(isRunning = true)
        tickJob?.cancel()
        tickJob = scope.launch {
            while (_state.value.isRunning && _state.value.remainingSeconds > 0) {
                delay(1_000L)
                val next = (_state.value.remainingSeconds - 1).coerceAtLeast(0)
                _state.value = _state.value.copy(
                    remainingSeconds = next,
                    isRunning = next > 0 && _state.value.isRunning
                )
            }
        }
    }

    fun pause() {
        tickJob?.cancel()
        tickJob = null
        _state.value = _state.value.copy(isRunning = false)
    }

    fun reset() {
        pause()
        val total = _state.value.totalSeconds
        _state.value = FocusTimerState(remainingSeconds = total, totalSeconds = total, isRunning = false)
    }
}
