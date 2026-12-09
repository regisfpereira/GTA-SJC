package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object SoundAndHaptics {
    private val audioScope = CoroutineScope(Dispatchers.Default)

    fun playNotificationChime(context: Context) {
        vibrate(context, longArrayOf(0, 60, 50, 60))
        audioScope.launch {
            playNotes(
                notesHz = listOf(587.33, 880.0), // D5 -> A5
                noteDurationMs = 110,
                gapMs = 25,
            )
        }
    }

    fun playVictoryFanfare(context: Context) {
        vibrate(context, longArrayOf(0, 90, 60, 90, 60, 180))
        audioScope.launch {
            playNotes(
                notesHz = listOf(523.25, 659.25, 783.99, 1046.50), // C5 - E5 - G5 - C6
                noteDurationMs = 135,
                gapMs = 30,
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun vibrate(context: Context, timings: LongArray) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
            } else {
                vibrator.vibrate(timings, -1)
            }
        } catch (_: Exception) {
        }
    }

    private fun playNotes(
        notesHz: List<Double>,
        noteDurationMs: Int,
        gapMs: Int,
    ) {
        val sampleRate = 22050
        val noteSamples = (sampleRate * noteDurationMs) / 1000
        val gapSamples = (sampleRate * gapMs) / 1000
        val totalSamples = notesHz.size * noteSamples + (notesHz.size - 1).coerceAtLeast(0) * gapSamples
        val pcm = ShortArray(totalSamples)

        var cursor = 0
        notesHz.forEachIndexed { index, freq ->
            for (i in 0 until noteSamples) {
                val t = i.toDouble() / sampleRate
                val progress = i.toDouble() / noteSamples
                val attack = (i / (sampleRate * 0.012)).coerceAtMost(1.0)
                val decay = exp(-3.2 * progress)
                val sample = (sin(2.0 * PI * freq * t) * 0.35 + sin(4.0 * PI * freq * t) * 0.1) * attack * decay
                pcm[cursor + i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            cursor += noteSamples
            if (index < notesHz.lastIndex) {
                cursor += gapSamples
            }
        }

        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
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
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(pcm.size * 2)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((totalSamples * 1000L / sampleRate) + 120L)
            track.release()
        } catch (_: Exception) {
        }
    }
}
