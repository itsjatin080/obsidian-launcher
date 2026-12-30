package com.obsidian.launcher.osbuilder

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

object CockpitSoundEngine {
    private const val SAMPLE_RATE = 44100
    private const val PREFS_NAME = "obsidian_os_blueprints"
    private const val KEY_SFX_ENABLED = "cockpit_sfx_enabled"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _enabled = MutableStateFlow(true)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    @Volatile private var initialized = false
    private var audioManager: AudioManager? = null

    private var tickPcm: ShortArray? = null
    private var snapPcm: ShortArray? = null
    private var gearPcm: ShortArray? = null
    private var leverOnPcm: ShortArray? = null
    private var leverOffPcm: ShortArray? = null
    private var dustPcm: ShortArray? = null
    private var chimePcm: ShortArray? = null

    fun init(context: Context) {
        val appCtx = context.applicationContext
        audioManager = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _enabled.value = prefs.getBoolean(KEY_SFX_ENABLED, true)
        if (initialized) return
        initialized = true
        scope.launch {
            tickPcm = synthSweep(ms = 18, fStart = 1800.0, fEnd = 900.0, decay = 9.0, gain = 0.22f)
            snapPcm = synthDualSnap(ms = 42, fLow = 240.0, fHigh = 1200.0, gain = 0.35f)
            gearPcm = synthDoubleClick(ms = 65, f1 = 1100.0, f2 = 1450.0, gain = 0.30f)
            leverOnPcm = synthSweep(ms = 38, fStart = 620.0, fEnd = 1380.0, decay = 6.5, gain = 0.28f)
            leverOffPcm = synthSweep(ms = 38, fStart = 1120.0, fEnd = 420.0, decay = 6.5, gain = 0.28f)
            dustPcm = synthFilteredNoise(ms = 320, gain = 0.18f)
            chimePcm = synthTwoToneChime(ms = 220, f1 = 523.25, f2 = 783.99, gain = 0.28f)
        }
    }

    fun setEnabled(context: Context, value: Boolean) {
        _enabled.value = value
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SFX_ENABLED, value)
            .apply()
    }

    fun playGridTick() = play(tickPcm)
    fun playCenterSnap() = play(snapPcm)
    fun playGearShift() = play(gearPcm)
    fun playLeverToggle(on: Boolean) = play(if (on) leverOnPcm else leverOffPcm)
    fun playDustWhoosh() = play(dustPcm)
    fun playApplyChime() = play(chimePcm)

    private fun canPlay(): Boolean {
        if (!_enabled.value) return false
        val am = audioManager ?: return false
        return am.ringerMode == AudioManager.RINGER_MODE_NORMAL
    }

    private fun play(pcm: ShortArray?) {
        if (pcm == null || !canPlay()) return
        scope.launch {
            runCatching {
                val byteSize = pcm.size * 2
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
                    .setBufferSizeInBytes(byteSize)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                val sleepMs = (pcm.size * 1000L / SAMPLE_RATE) + 40L
                Thread.sleep(sleepMs)
                track.stop()
                track.release()
            }
        }
    }

    private fun synthSweep(ms: Int, fStart: Double, fEnd: Double, decay: Double, gain: Float): ShortArray {
        val n = (SAMPLE_RATE * ms) / 1000
        val out = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / n.toDouble()
            val freq = fStart + (fEnd - fStart) * t
            phase += (2.0 * PI * freq) / SAMPLE_RATE
            val env = exp(-decay * t) * (1.0 - exp(-60.0 * t))
            val s = sin(phase) * env * gain
            out[i] = (s.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthDualSnap(ms: Int, fLow: Double, fHigh: Double, gain: Float): ShortArray {
        val n = (SAMPLE_RATE * ms) / 1000
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / n.toDouble()
            val timeSec = i.toDouble() / SAMPLE_RATE
            val low = sin(2.0 * PI * fLow * timeSec) * exp(-8.0 * t)
            val high = sin(2.0 * PI * fHigh * timeSec) * exp(-22.0 * t)
            val s = (low * 0.65 + high * 0.35) * gain
            out[i] = (s.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthDoubleClick(ms: Int, f1: Double, f2: Double, gain: Float): ShortArray {
        val n = (SAMPLE_RATE * ms) / 1000
        val out = ShortArray(n)
        val secondStart = (SAMPLE_RATE * 28) / 1000
        for (i in 0 until n) {
            val t1 = i.toDouble() / SAMPLE_RATE
            val c1 = if (i < (SAMPLE_RATE * 16) / 1000) {
                sin(2.0 * PI * f1 * t1) * exp(-180.0 * t1)
            } else 0.0
            val c2 = if (i >= secondStart) {
                val t2 = (i - secondStart).toDouble() / SAMPLE_RATE
                sin(2.0 * PI * f2 * t2) * exp(-160.0 * t2)
            } else 0.0
            val s = (c1 + c2) * gain
            out[i] = (s.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthFilteredNoise(ms: Int, gain: Float): ShortArray {
        val n = (SAMPLE_RATE * ms) / 1000
        val out = ShortArray(n)
        val rng = Random(42)
        var prev = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / n.toDouble()
            val raw = rng.nextDouble(-1.0, 1.0)
            prev = prev * 0.86 + raw * 0.14
            val fadeIn = (t / 0.08).coerceIn(0.0, 1.0)
            val env = fadeIn * exp(-4.2 * t)
            val s = prev * env * gain * 2.2
            out[i] = (s.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthTwoToneChime(ms: Int, f1: Double, f2: Double, gain: Float): ShortArray {
        val n = (SAMPLE_RATE * ms) / 1000
        val split = n / 2
        val out = ShortArray(n)
        for (i in 0 until n) {
            val timeSec = i.toDouble() / SAMPLE_RATE
            val localT = if (i < split) i.toDouble() / split else (i - split).toDouble() / (n - split)
            val freq = if (i < split) f1 else f2
            val env = (1.0 - exp(-28.0 * localT)) * exp(-3.6 * localT)
            val s = sin(2.0 * PI * freq * timeSec) * env * gain
            out[i] = (s.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
