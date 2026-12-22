package com.obsidian.launcher.services

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class EyeSensitivity(val thresholdRatio: Float, val label: String) {
    BALANCED(0.42f, "Balanced"),
    STRICT(0.35f, "Strict"),
    PROXIMITY_ONLY(1.0f, "Proximity Only")
}

data class EyeGuardState(
    val enabled: Boolean = false,
    val sensitivity: EyeSensitivity = EyeSensitivity.BALANCED,
    val isWarning: Boolean = false,
    val countdownSec: Int = 3,
    val isBlackout: Boolean = false
)

object EyeDistanceGuard {
    private val _state = MutableStateFlow(EyeGuardState())
    val state: StateFlow<EyeGuardState> = _state.asStateFlow()

    private var tooCloseStartMs = 0L
    private var safeStartMs = 0L

    fun setEnabled(enabled: Boolean) {
        _state.value = _state.value.copy(enabled = enabled)
        if (!enabled) reset()
    }

    fun cycleSensitivity() {
        val next = when (_state.value.sensitivity) {
            EyeSensitivity.BALANCED -> EyeSensitivity.STRICT
            EyeSensitivity.STRICT -> EyeSensitivity.PROXIMITY_ONLY
            EyeSensitivity.PROXIMITY_ONLY -> EyeSensitivity.BALANCED
        }
        _state.value = _state.value.copy(sensitivity = next)
    }

    fun evaluateFaceWidthRatio(ratio: Float) {
        val s = _state.value
        if (!s.enabled || GameModeRepository.isGameActive.value) return
        val now = System.currentTimeMillis()
        if (ratio >= s.sensitivity.thresholdRatio) {
            safeStartMs = 0L
            if (tooCloseStartMs == 0L) tooCloseStartMs = now
            val elapsed = now - tooCloseStartMs
            if (elapsed >= 1200L) {
                val secLeft = (3 - ((elapsed - 1200L) / 1000L).toInt()).coerceIn(0, 3)
                if (secLeft == 0) {
                    _state.value = s.copy(isWarning = false, countdownSec = 0, isBlackout = true)
                    ObsidianVolumeAccessibilityService.showAntiPeekShield()
                } else {
                    _state.value = s.copy(isWarning = true, countdownSec = secLeft, isBlackout = false)
                }
            }
        } else {
            tooCloseStartMs = 0L
            if (s.isWarning || s.isBlackout) {
                if (safeStartMs == 0L) safeStartMs = now
                if (now - safeStartMs >= 500L) {
                    reset()
                }
            }
        }
    }

    fun reset() {
        tooCloseStartMs = 0L
        safeStartMs = 0L
        _state.value = _state.value.copy(isWarning = false, countdownSec = 3, isBlackout = false)
        ObsidianVolumeAccessibilityService.hideAntiPeekShield()
    }
}
