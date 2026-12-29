package com.obsidian.launcher.packs.motion

import com.obsidian.launcher.motion.MotionPresetStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object MotionTemplateApplier {
    private val _lastAppliedId = MutableStateFlow<String?>(null)
    val lastAppliedId: StateFlow<String?> = _lastAppliedId.asStateFlow()

    fun apply(preset: MotionTemplatePreset) {
        MotionPresetStore.update { current ->
            current.copy(
                activePack = preset.activePack,
                springDamping = preset.springDamping.coerceIn(0.45f, 1.0f),
                springStiffness = preset.springStiffness.coerceIn(180f, 900f),
                speedMultiplier = preset.speedMultiplier.coerceIn(0.5f, 2.0f),
                hapticsOnAnim = preset.hapticsOnAnim,
                masterMode = preset.masterMode,
                buttonTap = preset.buttonTap ?: current.buttonTap,
                screenTrans = preset.screenTrans ?: current.screenTrans,
                drawerOpen = preset.drawerOpen ?: current.drawerOpen,
                clockSwap = preset.clockSwap ?: current.clockSwap,
                islandNotif = preset.islandNotif ?: current.islandNotif,
                volumeCc = preset.volumeCc ?: current.volumeCc,
                applyWallpaper = preset.applyWallpaper ?: current.applyWallpaper,
                compassNeedle = preset.compassNeedle ?: current.compassNeedle
            )
        }
        MotionPresetStore.applyAndNotify()
        _lastAppliedId.value = preset.id
    }
}
