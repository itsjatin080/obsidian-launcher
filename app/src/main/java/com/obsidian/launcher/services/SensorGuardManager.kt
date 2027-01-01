package com.obsidian.launcher.services

import android.app.NotificationManager
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object SensorGuardManager : SensorEventListener {

    private var sensorManager: SensorManager? = null
    private var proximitySensor: Sensor? = null
    private var accelSensor: Sensor? = null
    private var appContext: Context? = null

    private val _isPocketCovered = MutableStateFlow(false)
    val isPocketCovered: StateFlow<Boolean> = _isPocketCovered.asStateFlow()

    private val _ultraDimAlpha = MutableStateFlow(0f)
    val ultraDimAlpha: StateFlow<Float> = _ultraDimAlpha.asStateFlow()

    private var lastFlipMs = 0L
    private var hasSeenFar = false
    private var nearStartMs = 0L

    fun start(context: Context) {
        if (sensorManager != null) return
        val appCtx = context.applicationContext
        appContext = appCtx
        val sm = appCtx.getSystemService(SensorManager::class.java) ?: return
        sensorManager = sm
        proximitySensor = sm.getDefaultSensor(Sensor.TYPE_PROXIMITY)?.also {
            sm.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
        accelSensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.also {
            sm.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
        sensorManager = null
        _isPocketCovered.value = false
    }

    fun hasDndPolicyAccess(context: Context): Boolean {
        val nm = context.getSystemService(android.app.NotificationManager::class.java)
        return nm?.isNotificationPolicyAccessGranted == true
    }

    fun setUltraDim(alpha: Float) {
        _ultraDimAlpha.value = alpha.coerceIn(0f, 0.72f)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || GameModeRepository.isGameActive.value) return
        val settings = PrivacySettingsRepository.state.value

        when (event.sensor.type) {
            Sensor.TYPE_PROXIMITY -> {
                if (settings.pocketGuard) {
                    val maxRange = event.sensor.maximumRange
                    val isNear = event.values[0] < maxRange
                    if (!isNear) {
                        hasSeenFar = true
                        nearStartMs = 0L
                        _isPocketCovered.value = false
                    } else if (hasSeenFar) {
                        val now = System.currentTimeMillis()
                        if (nearStartMs == 0L) nearStartMs = now
                        if (now - nearStartMs >= 650L) {
                            _isPocketCovered.value = true
                        }
                    }
                } else {
                    hasSeenFar = false
                    nearStartMs = 0L
                    _isPocketCovered.value = false
                }
            }

            Sensor.TYPE_ACCELEROMETER -> {
                if (settings.flipToDnd) {
                    val z = event.values[2]
                    val now = System.currentTimeMillis()
                    if (z < -8.5f && now - lastFlipMs > 2000L) {
                        lastFlipMs = now
                        val nm = appContext?.getSystemService(NotificationManager::class.java)
                        if (nm?.isNotificationPolicyAccessGranted == true) {
                            runCatching { nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY) }
                        }
                    }
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
