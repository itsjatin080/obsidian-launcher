package com.obsidian.launcher.services

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

enum class HapticPreset {
    OFF,
    SUBTLE,
    CRISP,
    MECHANICAL
}

object ObsidianHaptics {
    @Volatile
    var currentPreset: HapticPreset = HapticPreset.CRISP

    fun tick(hapticFeedback: HapticFeedback) {
        when (currentPreset) {
            HapticPreset.OFF -> Unit
            HapticPreset.SUBTLE,
            HapticPreset.CRISP -> hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            HapticPreset.MECHANICAL -> hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    fun tick(view: View?) {
        if (view == null) return
        when (currentPreset) {
            HapticPreset.OFF -> Unit
            HapticPreset.SUBTLE -> view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            HapticPreset.CRISP -> view.performHapticFeedback(HapticFeedbackConstants.TEXT_HANDLE_MOVE)
            HapticPreset.MECHANICAL -> view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }
}
