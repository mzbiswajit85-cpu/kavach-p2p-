package com.example.service

import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.net.Uri
import android.provider.Settings
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.sin

class AudioTonePlayer(private val ctx: Context? = null) {
    private val scope = CoroutineScope(Dispatchers.Default)
    private var ringingJob: Job? = null
    private var ringtonePlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    // true while WE put the phone into "ringing" audio mode (so we only undo what we did)
    private var ringModeSet = false

    /**
     * INCOMING call: plays the phone's normal ringtone on the RING volume (same loudness as a
     * normal phone call) + vibration. Follows the phone's Silent / Vibrate / Normal switch.
     * If the ringtone cannot be played, the old synthesized tone is used as a fallback.
     */
    fun startIncomingRingtone() {
        stopRinging()
        val c = ctx
        if (c == null) {
            startRinging(incoming = true)
            return
        }
        val am = c.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val mode = am.ringerMode
        // Follow the phone's own settings: ringer Silent / Vibrate / Normal and Do Not Disturb.
        //   Do Not Disturb ON (no calls allowed through) -> silent, no sound
        //   Do Not Disturb "priority only"               -> vibrate only
        val dnd = try {
            (c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).currentInterruptionFilter
        } catch (_: Exception) {
            NotificationManager.INTERRUPTION_FILTER_ALL
        }
        val dndAll = dnd == NotificationManager.INTERRUPTION_FILTER_ALL ||
            dnd == NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        val dndBlocksAll = dnd == NotificationManager.INTERRUPTION_FILTER_NONE ||
            dnd == NotificationManager.INTERRUPTION_FILTER_ALARMS
        val playSound = mode == AudioManager.RINGER_MODE_NORMAL && dndAll
        val vibrate = mode != AudioManager.RINGER_MODE_SILENT && !dndBlocksAll
        if (playSound) {
            // Put the phone's audio into the normal "phone is ringing" state first. This clears any
            // leftover "in call / ear speaker" setting of an earlier call, so the ring always comes
            // out of the LOUD speaker (like the phone's own dialer does).
            try {
                am.mode = AudioManager.MODE_RINGTONE
                ringModeSet = true
                if (Build.VERSION.SDK_INT < 31 && loudspeakerDevice(am) != null) {
                    am.isSpeakerphoneOn = true
                }
            } catch (_: Exception) {}
            // The ringtone the person chose in the phone's Sound settings. The first address
            // ("content://settings/system/ringtone") can be played by every app even when the
            // tone is a song downloaded from the internet; the other two are only back-ups.
            val candidates = ArrayList<Uri>()
            try { candidates.add(Settings.System.DEFAULT_RINGTONE_URI) } catch (_: Exception) {}
            try {
                RingtoneManager.getActualDefaultRingtoneUri(c, RingtoneManager.TYPE_RINGTONE)?.let { candidates.add(it) }
            } catch (_: Exception) {}
            try { candidates.add(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)) } catch (_: Exception) {}

            var started = false
            for (uri in candidates) {
                var mp: MediaPlayer? = null
                try {
                    mp = MediaPlayer()
                    mp.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    mp.setDataSource(c, uri)
                    mp.isLooping = true
                    // always the LOUD speaker (never the small ear speaker) unless a headset is plugged in
                    loudspeakerDevice(am)?.let {
                        if (Build.VERSION.SDK_INT >= 28) mp.setPreferredDevice(it)
                    }
                    mp.prepare()
                    mp.start()
                    ringtonePlayer = mp
                    started = true
                    break
                } catch (_: Exception) {
                    try { mp?.release() } catch (_: Exception) {}
                }
            }
            if (!started) startRinging(incoming = true)
        }
        if (vibrate) startVibration(c)
    }

    /** The phone's loud speaker, or null when a headset / bluetooth / USB audio is connected. */
    private fun loudspeakerDevice(am: AudioManager): AudioDeviceInfo? {
        return try {
            val outs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            val headsetTypes = setOf(
                AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE
            )
            if (outs.any { it.type in headsetTypes }) null
            else outs.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
        } catch (_: Exception) { null }
    }

    @Suppress("DEPRECATION")
    private fun startVibration(c: Context) {
        try {
            val v: Vibrator = if (Build.VERSION.SDK_INT >= 31) {
                (c.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                c.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            val pattern = longArrayOf(0, 900, 900)
            if (Build.VERSION.SDK_INT >= 26) {
                v.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                v.vibrate(pattern, 0)
            }
            vibrator = v
        } catch (_: Exception) {
        }
    }

    /**
     * Plays a synthesized dual-tone frequency pulse (standard ringing tone 440Hz + 480Hz).
     */
    fun startRinging(incoming: Boolean = false) {
        stopRinging()
        ringingJob = scope.launch {
            val sampleRate = 16000
            val bufferSize = sampleRate / 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(
                            // the CALLER hears the ring-back in the ear speaker (like a normal call);
                            // the person who is being called gets it on the loud speaker
                            if (incoming) AudioAttributes.USAGE_NOTIFICATION_RINGTONE
                            else AudioAttributes.USAGE_VOICE_COMMUNICATION_SIGNALLING
                        )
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
                if (incoming && ctx != null) {
                    val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    loudspeakerDevice(am)?.let { track.setPreferredDevice(it) }
                }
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
        try {
            ringtonePlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            ringtonePlayer?.release()
        } catch (_: Exception) {
        }
        ringtonePlayer = null
        if (ringModeSet) {
            ringModeSet = false
            try {
                val am = ctx?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                // only undo our own ringing mode; a call that already started keeps its own mode
                if (am != null && am.mode == AudioManager.MODE_RINGTONE) {
                    am.mode = AudioManager.MODE_NORMAL
                    if (Build.VERSION.SDK_INT < 31) {
                        am.isSpeakerphoneOn = false
                    }
                }
            } catch (_: Exception) {}
        }
        try {
            vibrator?.cancel()
        } catch (_: Exception) {
        }
        vibrator = null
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
