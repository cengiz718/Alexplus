package com.example.utils

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.ui.theme.ClickSoundStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Low-latency offline procedural UI sound synthesizer and haptic engine.
 * Generates subtle luxury click/chime waveforms in memory with zero external audio files.
 */
class FeedbackManager(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var soundStyle: ClickSoundStyle = ClickSoundStyle.CRYSTAL

    @Volatile
    var hapticEnabled: Boolean = true

    private val pcmCache = mutableMapOf<ClickSoundStyle, ShortArray>()

    fun playTap(overrideStyle: ClickSoundStyle? = null) {
        if (hapticEnabled) triggerHaptic(light = true)
        if (soundEnabled || overrideStyle != null) {
            val style = overrideStyle ?: soundStyle
            scope.launch { playPcm(style) }
        }
    }

    fun playConfirm() {
        if (hapticEnabled) triggerHaptic(light = false)
        if (soundEnabled) {
            scope.launch { playPcm(soundStyle, accentHigher = true) }
        }
    }

    fun previewSound(style: ClickSoundStyle) {
        if (hapticEnabled) triggerHaptic(light = true)
        scope.launch { playPcm(style) }
    }

    private fun triggerHaptic(light: Boolean) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val duration = if (light) 12L else 24L
                val amplitude = if (light) 70 else 130
                vibrator.vibrate(VibrationEffect.createOneShot(duration, amplitude))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(if (light) 12L else 24L)
            }
        }
    }

    private fun playPcm(style: ClickSoundStyle, accentHigher: Boolean = false) {
        runCatching {
            val base = synchronized(pcmCache) {
                pcmCache.getOrPut(style) { synthesize(style) }
            }
            val buffer = if (accentHigher) synthesize(style, pitchBoost = 1.24f) else base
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
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(buffer.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(buffer, 0, buffer.size)
            track.setVolume(0.45f)
            track.play()
            Thread.sleep((buffer.size * 1000L) / sampleRate + 25L)
            track.stop()
            track.release()
        }
    }

    private fun synthesize(style: ClickSoundStyle, pitchBoost: Float = 1f): ShortArray {
        val (durationMs, f1, f2, decay) = when (style) {
            ClickSoundStyle.CRYSTAL -> Quad(38, 1760f, 2640f, 9.5f)
            ClickSoundStyle.TECH_TICK -> Quad(22, 1180f, 2100f, 16f)
            ClickSoundStyle.SOFT_CHIME -> Quad(75, 880f, 1320f, 6.2f)
            ClickSoundStyle.MECHANICAL -> Quad(26, 420f, 920f, 15f)
        }
        val numSamples = (sampleRate * durationMs) / 1000
        val out = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val progress = i.toFloat() / numSamples
            val envelope = exp(-decay * progress).toDouble() * (if (i < 18) i / 18.0 else 1.0)
            val wave = 0.65 * sin(2.0 * PI * (f1 * pitchBoost) * t) +
                0.35 * sin(2.0 * PI * (f2 * pitchBoost) * t)
            val value = (wave * envelope * 26000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = value.toShort()
        }
        return out
    }

    private data class Quad(val durationMs: Int, val f1: Float, val f2: Float, val decay: Float)
}

val LocalFeedbackController = staticCompositionLocalOf<FeedbackManager?> { null }
