package com.obsidian.launcher.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.SystemClock
import android.widget.Toast
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

object VolumeSyncRepository {
    private const val ACTION_VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"
    private const val DRAG_LOCK_GRACE_MS = 250L

    private val _musicPercent = MutableStateFlow(50)
    val musicPercent: StateFlow<Int> = _musicPercent.asStateFlow()

    private val _ringPercent = MutableStateFlow(50)
    val ringPercent: StateFlow<Int> = _ringPercent.asStateFlow()

    private val _alarmPercent = MutableStateFlow(50)
    val alarmPercent: StateFlow<Int> = _alarmPercent.asStateFlow()

    private val _notifPercent = MutableStateFlow(50)
    val notifPercent: StateFlow<Int> = _notifPercent.asStateFlow()

    private val _musicStepIndex = MutableStateFlow(7)
    val musicStepIndex: StateFlow<Int> = _musicStepIndex.asStateFlow()

    private val _musicMaxSteps = MutableStateFlow(15)
    val musicMaxSteps: StateFlow<Int> = _musicMaxSteps.asStateFlow()

    private val _activeLeverStyle = MutableStateFlow(com.obsidian.launcher.volume.TransportLeverStyle.JET_THROTTLE)
    val activeLeverStyle: StateFlow<com.obsidian.launcher.volume.TransportLeverStyle> = _activeLeverStyle.asStateFlow()

    private val _transportSfxEnabled = MutableStateFlow(true)
    val transportSfxEnabled: StateFlow<Boolean> = _transportSfxEnabled.asStateFlow()

    @Volatile private var initialized = false
    @Volatile private var isUserDragging = false
    @Volatile private var lastUserWriteUptimeMs = 0L
    @Volatile private var dndToastShownThisDrag = false

    private val volumeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (context == null || intent?.action != ACTION_VOLUME_CHANGED) return
            val elapsed = SystemClock.uptimeMillis() - lastUserWriteUptimeMs
            if (isUserDragging || elapsed < DRAG_LOCK_GRACE_MS) return
            refreshAll(context)
        }
    }

    fun init(context: Context) {
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences("obsidian_edge_dock", Context.MODE_PRIVATE)
        _activeLeverStyle.value = runCatching {
            com.obsidian.launcher.volume.TransportLeverStyle.valueOf(
                prefs.getString("transport_lever_style", com.obsidian.launcher.volume.TransportLeverStyle.JET_THROTTLE.name)
                    ?: com.obsidian.launcher.volume.TransportLeverStyle.JET_THROTTLE.name
            )
        }.getOrDefault(com.obsidian.launcher.volume.TransportLeverStyle.JET_THROTTLE)
        _transportSfxEnabled.value = prefs.getBoolean("transport_sfx_enabled", true)
        if (!initialized) {
            initialized = true
            runCatching {
                ContextCompat.registerReceiver(
                    appCtx,
                    volumeReceiver,
                    IntentFilter(ACTION_VOLUME_CHANGED),
                    ContextCompat.RECEIVER_EXPORTED
                )
            }
        }
        refreshAll(appCtx)
    }

    fun setLeverStyle(context: Context, style: com.obsidian.launcher.volume.TransportLeverStyle) {
        _activeLeverStyle.value = style
        context.applicationContext.getSharedPreferences("obsidian_edge_dock", Context.MODE_PRIVATE)
            .edit().putString("transport_lever_style", style.name).apply()
    }

    fun setTransportSfxEnabled(context: Context, enabled: Boolean) {
        _transportSfxEnabled.value = enabled
        context.applicationContext.getSharedPreferences("obsidian_edge_dock", Context.MODE_PRIVATE)
            .edit().putBoolean("transport_sfx_enabled", enabled).apply()
    }

    fun beginUserDrag() {
        isUserDragging = true
        dndToastShownThisDrag = false
    }

    fun endUserDrag(context: Context) {
        isUserDragging = false
        lastUserWriteUptimeMs = SystemClock.uptimeMillis()
        refreshAll(context)
    }

    fun refreshAll(context: Context) {
        val am = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val maxMusic = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curMusic = am.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, maxMusic)
        _musicMaxSteps.value = maxMusic
        _musicStepIndex.value = curMusic
        _musicPercent.value = toPercent(curMusic, maxMusic)

        _ringPercent.value = readPercent(am, AudioManager.STREAM_RING)
        _alarmPercent.value = readPercent(am, AudioManager.STREAM_ALARM)
        _notifPercent.value = readPercent(am, AudioManager.STREAM_NOTIFICATION)
    }

    fun flowForStream(streamType: Int): StateFlow<Int> = when (streamType) {
        AudioManager.STREAM_RING -> ringPercent
        AudioManager.STREAM_ALARM -> alarmPercent
        AudioManager.STREAM_NOTIFICATION -> notifPercent
        else -> musicPercent
    }

    fun setStreamFraction(context: Context, streamType: Int, fraction: Float): Boolean {
        val pct = (fraction.coerceIn(0f, 1f) * 100f).roundToInt()
        return setStreamPercent(context, streamType, pct)
    }

    fun setStreamPercent(context: Context, streamType: Int, percent: Int): Boolean {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        val clamped = percent.coerceIn(0, 100)
        val maxVol = am.getStreamMaxVolume(streamType).coerceAtLeast(1)
        val previousIndex = am.getStreamVolume(streamType).coerceIn(0, maxVol)
        val targetIndex = ((clamped / 100f) * maxVol).roundToInt().coerceIn(0, maxVol)
        val quantizedPct = toPercent(targetIndex, maxVol)

        lastUserWriteUptimeMs = SystemClock.uptimeMillis()

        return try {
            if (targetIndex != previousIndex) {
                am.setStreamVolume(streamType, targetIndex, 0)
            }
            if (streamType == AudioManager.STREAM_MUSIC) {
                _musicMaxSteps.value = maxVol
                _musicStepIndex.value = targetIndex
            }
            updateFlow(streamType, quantizedPct)
            targetIndex != previousIndex
        } catch (_: SecurityException) {
            if (!dndToastShownThisDrag) {
                dndToastShownThisDrag = true
                Toast.makeText(appCtx, "DND active — Ring volume locked", Toast.LENGTH_SHORT).show()
            }
            updateFlow(streamType, readPercent(am, streamType))
            false
        }
    }

    fun adjustStream(context: Context, streamType: Int, direction: Int) {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        lastUserWriteUptimeMs = SystemClock.uptimeMillis()
        try {
            am.adjustStreamVolume(streamType, direction, 0)
        } catch (_: SecurityException) {
            Toast.makeText(appCtx, "DND active — Ring volume locked", Toast.LENGTH_SHORT).show()
        }
        refreshAll(appCtx)
    }

    fun toggleMuteMusic(context: Context) {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        if (cur > 0) {
            appCtx.getSharedPreferences("obsidian_edge_dock", Context.MODE_PRIVATE)
                .edit().putInt("pre_mute_music_pct", readPercent(am, AudioManager.STREAM_MUSIC)).apply()
            setStreamPercent(appCtx, AudioManager.STREAM_MUSIC, 0)
        } else {
            val restore = appCtx.getSharedPreferences("obsidian_edge_dock", Context.MODE_PRIVATE)
                .getInt("pre_mute_music_pct", 40).coerceAtLeast(15)
            setStreamPercent(appCtx, AudioManager.STREAM_MUSIC, restore)
        }
    }

    private fun readPercent(am: AudioManager, streamType: Int): Int {
        val max = am.getStreamMaxVolume(streamType).coerceAtLeast(1)
        val cur = am.getStreamVolume(streamType).coerceIn(0, max)
        return toPercent(cur, max)
    }

    private fun toPercent(index: Int, max: Int): Int =
        ((index.toFloat() / max.toFloat()) * 100f).roundToInt().coerceIn(0, 100)

    private fun updateFlow(streamType: Int, percent: Int) {
        when (streamType) {
            AudioManager.STREAM_MUSIC -> _musicPercent.value = percent
            AudioManager.STREAM_RING -> _ringPercent.value = percent
            AudioManager.STREAM_ALARM -> _alarmPercent.value = percent
            AudioManager.STREAM_NOTIFICATION -> _notifPercent.value = percent
        }
    }
}
