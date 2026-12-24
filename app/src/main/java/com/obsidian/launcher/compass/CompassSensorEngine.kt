package com.obsidian.launcher.compass

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.roundToInt

data class CompassReading(
    val azimuthDeg: Float = 0f,
    val directionLabel: String = "N",
    val hasCompassSensor: Boolean = true
)

object CompassMath {
    private val DIRECTIONS = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    const val ALPHA = 0.22f

    fun toDirection8(azimuthDeg: Float): String {
        val norm = ((azimuthDeg % 360f) + 360f) % 360f
        val idx = ((norm + 22.5f) / 45f).toInt() % 8
        return DIRECTIONS[idx]
    }

    fun lowPassAngle(current: Float, target: Float, alpha: Float = ALPHA): Float {
        var delta = ((target - current + 540f) % 360f) - 180f
        if (delta < -180f) delta += 360f
        val next = current + alpha * delta
        return ((next % 360f) + 360f) % 360f
    }
}

@Composable
fun rememberCompassReading(enabled: Boolean): State<CompassReading> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val readingState = remember { mutableStateOf(CompassReading()) }
    val filteredAzimuth = remember { mutableFloatStateOf(0f) }

    DisposableEffect(enabled, lifecycleOwner, context) {
        if (!enabled) {
            onDispose { }
        } else {
            val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val rotSensor = sm?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            val accelSensor = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val magSensor = sm?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

            val hasSensor = rotSensor != null || (accelSensor != null && magSensor != null)
            if (!hasSensor || sm == null) {
                readingState.value = CompassReading(0f, "--", hasCompassSensor = false)
                onDispose { }
            } else {
                val rotMatrix = FloatArray(9)
                val orientation = FloatArray(3)
                val accelVals = FloatArray(3)
                val magVals = FloatArray(3)
                var hasAccel = false
                var hasMag = false

                val listener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent) {
                        val rawAzimuth: Float? = when (event.sensor.type) {
                            Sensor.TYPE_ROTATION_VECTOR -> {
                                SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                                SensorManager.getOrientation(rotMatrix, orientation)
                                Math.toDegrees(orientation[0].toDouble()).toFloat()
                            }
                            Sensor.TYPE_ACCELEROMETER -> {
                                System.arraycopy(event.values, 0, accelVals, 0, 3)
                                hasAccel = true
                                if (hasMag && SensorManager.getRotationMatrix(rotMatrix, null, accelVals, magVals)) {
                                    SensorManager.getOrientation(rotMatrix, orientation)
                                    Math.toDegrees(orientation[0].toDouble()).toFloat()
                                } else null
                            }
                            Sensor.TYPE_MAGNETIC_FIELD -> {
                                System.arraycopy(event.values, 0, magVals, 0, 3)
                                hasMag = true
                                if (hasAccel && SensorManager.getRotationMatrix(rotMatrix, null, accelVals, magVals)) {
                                    SensorManager.getOrientation(rotMatrix, orientation)
                                    Math.toDegrees(orientation[0].toDouble()).toFloat()
                                } else null
                            }
                            else -> null
                        }

                        if (rawAzimuth != null) {
                            val norm = ((rawAzimuth % 360f) + 360f) % 360f
                            val smooth = CompassMath.lowPassAngle(filteredAzimuth.floatValue, norm)
                            filteredAzimuth.floatValue = smooth
                            readingState.value = CompassReading(
                                azimuthDeg = smooth,
                                directionLabel = CompassMath.toDirection8(smooth),
                                hasCompassSensor = true
                            )
                        }
                    }

                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                }

                fun register() {
                    if (rotSensor != null) {
                        sm.registerListener(listener, rotSensor, SensorManager.SENSOR_DELAY_UI)
                    } else {
                        if (accelSensor != null) sm.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
                        if (magSensor != null) sm.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_UI)
                    }
                }

                fun unregister() {
                    sm.unregisterListener(listener)
                }

                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> register()
                        Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> unregister()
                        else -> Unit
                    }
                }

                lifecycleOwner.lifecycle.addObserver(observer)
                if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                    register()
                }

                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    unregister()
                }
            }
        }
    }

    return readingState
}
