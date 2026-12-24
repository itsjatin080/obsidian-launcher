package com.obsidian.launcher.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.widget.Toast
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

object VolumeSyncRepository {
    private const val ACTION_VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"

    private val _musicPercent = MutableStateFlow(50)
    val musicPercent: StateFlow<Int> = _musicPercent.asStateFlow()

    private val _ringPercent = MutableStateFlow(50)
    val ringPercent: StateFlow<Int> = _ringPercent.asStateFlow()

    private val _alarmPercent = MutableStateFlow(50)
    val alarmPercent: StateFlow<Int> = _alarmPercent.asStateFlow()

    private val _notifPercent = MutableStateFlow(50)
    val notifPercent: StateFlow<Int> = _notifPercent.asStateFlow()

    private var initialized = false

    private val volumeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (context != null && intent?.action == ACTION_VOLUME_CHANGED) {
                refreshAll(context)
            }
        }
    }

    fun init(context: Context) {
        val appCtx = context.applicationContext
        if (!initialized) {
            initialized = true
            ContextCompat.registerReceiver(
                appCtx,
                volumeReceiver,
                IntentFilter(ACTION_VOLUME_CHANGED),
                ContextCompat.RECEIVER_EXPORTED
            )
        }
        refreshAll(appCtx)
    }

    fun refreshAll(context: Context) {
        val am = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        _musicPercent.value = readPercent(am, AudioManager.STREAM_MUSIC)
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

    fun setStreamPercent(context: Context, streamType: Int, percent: Int) {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val clamped = percent.coerceIn(0, 100)
        val maxVol = am.getStreamMaxVolume(streamType).coerceAtLeast(1)
        val targetIndex = ((clamped / 100f) * maxVol).roundToInt().coerceIn(0, maxVol)
        try {
            am.setStreamVolume(streamType, targetIndex, 0)
            updateFlow(streamType, clamped)
        } catch (_: SecurityException) {
            Toast.makeText(appCtx, "DND active — Ring volume locked", Toast.LENGTH_SHORT).show()
            updateFlow(streamType, readPercent(am, streamType))
        }
    }

    fun adjustStream(context: Context, streamType: Int, direction: Int) {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        try {
            am.adjustStreamVolume(streamType, direction, 0)
        } catch (_: SecurityException) {
            Toast.makeText(appCtx, "DND active — Ring volume locked", Toast.LENGTH_SHORT).show()
        }
        updateFlow(streamType, readPercent(am, streamType))
    }

    private fun readPercent(am: AudioManager, streamType: Int): Int {
        val max = am.getStreamMaxVolume(streamType).coerceAtLeast(1)
        val cur = am.getStreamVolume(streamType)
        return ((cur.toFloat() / max.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    }

    private fun updateFlow(streamType: Int, percent: Int) {
        when (streamType) {
            AudioManager.STREAM_MUSIC -> _musicPercent.value = percent
            AudioManager.STREAM_RING -> _ringPercent.value = percent
            AudioManager.STREAM_ALARM -> _alarmPercent.value = percent
            AudioManager.STREAM_NOTIFICATION -> _notifPercent.value = percent
        }
    }
}
