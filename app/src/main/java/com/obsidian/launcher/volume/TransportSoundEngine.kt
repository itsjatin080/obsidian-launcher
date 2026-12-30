package com.obsidian.launcher.volume

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

object TransportSoundEngine {
    private const val SAMPLE_RATE = 44100
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var audioManager: AudioManager? = null

    fun init(context: Context) {
        audioManager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    fun playDetent(context: Context, style: TransportLeverStyle, fraction: Float) {
        val prefs = context.applicationContext.getSharedPreferences("obsidian_edge_dock", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("transport_sfx_enabled", true)) return
        val am = audioManager ?: context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        audioManager = am
        if (am?.ringerMode != AudioManager.RINGER_MODE_NORMAL) return

        val f = fraction.coerceIn(0f, 1f)
        val pitch = 0.78 + 0.52 * f

        scope.launch {
            val pcm = when (style) {
                TransportLeverStyle.JET_THROTTLE -> synthJetClick(pitch)
                TransportLeverStyle.ROCKET_BOOSTER -> synthRocketRumbleTick(pitch)
                TransportLeverStyle.CAR_GEAR_STICK -> synthGearClunk(pitch)
                TransportLeverStyle.TRAIN_BRAKE -> synthPneumaticNotch(pitch)
                TransportLeverStyle.STUDIO_FADER -> synthCleanTick(pitch * 1.15)
                TransportLeverStyle.SUBMARINE_DEPTH -> synthBrassDetent(pitch * 0.8)
                TransportLeverStyle.REACTOR_CORE -> synthCorePulse(pitch * 1.25)
                TransportLeverStyle.HYDRAULIC_VALVE -> synthValveClick(pitch * 0.9)
            }
            playStatic(pcm)
        }
    }

    private fun playStatic(pcm: ShortArray) {
        runCatching {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((pcm.size * 1000L / SAMPLE_RATE) + 35L)
            track.stop()
            track.release()
        }
    }

    private fun synthGearClunk(pitch: Double): ShortArray {
        val n = (SAMPLE_RATE * 44) / 1000
        return ShortArray(n) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val u = i.toDouble() / n
            val low = sin(2 * PI * (190.0 * pitch) * t) * exp(-10.0 * u)
            val metallic = sin(2 * PI * (1180.0 * pitch) * t) * exp(-26.0 * u)
            ((low * 0.72 + metallic * 0.28) * 0.34 * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthJetClick(pitch: Double): ShortArray {
        val n = (SAMPLE_RATE * 28) / 1000
        val rng = Random(11)
        return ShortArray(n) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val u = i.toDouble() / n
            val turbine = sin(2 * PI * (920.0 * pitch) * t) * exp(-14.0 * u)
            val air = rng.nextDouble(-0.25, 0.25) * exp(-12.0 * u)
            ((turbine + air) * 0.26 * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthRocketRumbleTick(pitch: Double): ShortArray {
        val n = (SAMPLE_RATE * 48) / 1000
        val rng = Random(77)
        var prev = 0.0
        return ShortArray(n) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val u = i.toDouble() / n
            prev = prev * 0.85 + rng.nextDouble(-1.0, 1.0) * 0.15
            val thump = sin(2 * PI * (115.0 * pitch) * t) * exp(-7.5 * u)
            ((thump * 0.7 + prev * 0.6) * 0.32 * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthPneumaticNotch(pitch: Double): ShortArray {
        val n = (SAMPLE_RATE * 36) / 1000
        val rng = Random(23)
        return ShortArray(n) { i ->
            val u = i.toDouble() / n
            val t = i.toDouble() / SAMPLE_RATE
            val hiss = rng.nextDouble(-0.6, 0.6) * exp(-8.0 * u)
            val click = sin(2 * PI * (640.0 * pitch) * t) * exp(-24.0 * u)
            ((hiss * 0.45 + click * 0.55) * 0.28 * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthCleanTick(pitch: Double): ShortArray {
        val n = (SAMPLE_RATE * 14) / 1000
        return ShortArray(n) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val u = i.toDouble() / n
            (sin(2 * PI * (1650.0 * pitch) * t) * exp(-14.0 * u) * 0.22 * Short.MAX_VALUE)
                .toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthBrassDetent(pitch: Double): ShortArray {
        val n = (SAMPLE_RATE * 32) / 1000
        return ShortArray(n) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val u = i.toDouble() / n
            val s = sin(2 * PI * (480.0 * pitch) * t) + 0.35 * sin(2 * PI * (960.0 * pitch) * t)
            (s * exp(-11.0 * u) * 0.22 * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthCorePulse(pitch: Double): ShortArray {
        val n = (SAMPLE_RATE * 24) / 1000
        return ShortArray(n) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val u = i.toDouble() / n
            val freq = (1200.0 * pitch) * (1.0 - 0.35 * u)
            (sin(2 * PI * freq * t) * exp(-10.0 * u) * 0.22 * Short.MAX_VALUE)
                .toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    private fun synthValveClick(pitch: Double): ShortArray {
        val n = (SAMPLE_RATE * 30) / 1000
        return ShortArray(n) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val u = i.toDouble() / n
            (sin(2 * PI * (360.0 * pitch) * t) * exp(-15.0 * u) * 0.30 * Short.MAX_VALUE)
                .toInt().coerceIn(-32767, 32767).toShort()
        }
    }
}
