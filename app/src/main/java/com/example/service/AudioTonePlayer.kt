package com.example.service

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sin

class AudioTonePlayer {
    private val scope = CoroutineScope(Dispatchers.Default)
    private var ringingJob: Job? = null

    /**
     * Plays a synthesized dual-tone frequency pulse (standard ringing tone 440Hz + 480Hz).
     */
    fun startRinging() {
        stopRinging()
        ringingJob = scope.launch {
            val sampleRate = 16000
            val bufferSize = sampleRate / 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION_SIGNALLING)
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
                .setBufferSizeInBytes(bufferSize * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            try {
                track.play()
                val f1 = 440.0
                val f2 = 480.0
                var phase1 = 0.0
                var phase2 = 0.0
                val shortBuf = ShortArray(bufferSize)

                while (isActive) {
                    // Ring 1.2s
                    for (cycle in 0 until 4) {
                        if (!isActive) break
                        for (i in shortBuf.indices) {
                            val s1 = sin(phase1)
                            val s2 = sin(phase2)
                            val sample = ((s1 + s2) * 0.35 * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            shortBuf[i] = sample.toShort()
                            phase1 += 2 * Math.PI * f1 / sampleRate
                            phase2 += 2 * Math.PI * f2 / sampleRate
                        }
                        track.write(shortBuf, 0, shortBuf.size)
                    }
                    // Pause 1.8s
                    delay(1800)
                }
            } catch (_: Exception) {
                // Audio track release safely
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Exception) {}
            }
        }
    }

    fun stopRinging() {
        ringingJob?.cancel()
        ringingJob = null
    }

    /**
     * Plays a short beep for connect or disconnect.
     */
    fun playTone(frequency: Double, durationMs: Long, isWarning: Boolean = false) {
        scope.launch {
            val sampleRate = 16000
            val count = ((sampleRate * durationMs) / 1000).toInt()
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(if (isWarning) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_NOTIFICATION)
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
                .setBufferSizeInBytes(count * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            try {
                val samples = ShortArray(count)
                var phase = 0.0
                for (i in samples.indices) {
                    val s = sin(phase)
                    samples[i] = (s * 0.4 * Short.MAX_VALUE).toInt().toShort()
                    phase += 2 * Math.PI * frequency / sampleRate
                }
                track.write(samples, 0, count)
                track.play()
                delay(durationMs + 50)
            } catch (_: Exception) {
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Exception) {}
            }
        }
    }

    fun playDisconnectTone() {
        playTone(320.0, 300, isWarning = true)
    }

    fun playEmergencyAlarm() {
        scope.launch {
            playTone(880.0, 150, isWarning = true)
            delay(180)
            playTone(550.0, 250, isWarning = true)
        }
    }
}
