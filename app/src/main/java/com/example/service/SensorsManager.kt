package com.example.service

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import com.example.model.DetectionLog
import com.example.model.DetectionTriggerType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.log10
import kotlin.math.sqrt

class SensorsManager(private val context: Context) : SensorEventListener {
    private val scope = CoroutineScope(Dispatchers.Default)

    private val _detectionEvents = MutableSharedFlow<DetectionLog>(extraBufferCapacity = 10)
    val detectionEvents: SharedFlow<DetectionLog> = _detectionEvents.asSharedFlow()

    // Real-time sensor telemetry for UI meters
    private val _currentAcceleration = MutableStateFlow(9.8f)
    val currentAcceleration: StateFlow<Float> = _currentAcceleration.asStateFlow()

    private val _currentDecibel = MutableStateFlow(30f)
    val currentDecibel: StateFlow<Float> = _currentDecibel.asStateFlow()

    private val _isListeningAngryTone = MutableStateFlow(false)
    val isListeningAngryTone: StateFlow<Boolean> = _isListeningAngryTone.asStateFlow()

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private var inFreefallWindow = false
    private var freefallTimestamp = 0L

    private var audioRecordJob: Job? = null
    private var screenOffReceiver: BroadcastReceiver? = null

    fun startSensors() {
        // 1. Accelerometer for drop detection
        accelerometer?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }

        // 2. Screen off receiver for intentional power press
        registerScreenOffReceiver()

        // 3. Audio level monitor for angry tone
        startAngryToneMonitor()
    }

    fun stopSensors() {
        try {
            sensorManager?.unregisterListener(this)
        } catch (_: Exception) {}

        unregisterScreenOffReceiver()
        stopAngryToneMonitor()
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val totalAcc = sqrt((x * x + y * y + z * z).toDouble()).toFloat()
        _currentAcceleration.value = totalAcc

        val now = System.currentTimeMillis()
        // Free-fall: total acceleration drops below 3.0 m/s^2 (near zero g)
        if (totalAcc < 3.0f) {
            inFreefallWindow = true
            freefallTimestamp = now
        } else if (inFreefallWindow && totalAcc > 22.0f && (now - freefallTimestamp) < 700) {
            // Freefall followed immediately by high G shock impact = phone dropped!
            inFreefallWindow = false
            triggerDetection(
                DetectionTriggerType.MOBILE_DROP,
                "Hardware Accelerometer detected phone drop impact (${String.format("%.1f", totalAcc)} m/s²)",
                "${String.format("%.1f", totalAcc)} m/s²"
            )
        } else if (now - freefallTimestamp > 800) {
            inFreefallWindow = false
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun registerScreenOffReceiver() {
        if (screenOffReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                    triggerDetection(
                        DetectionTriggerType.POWER_BUTTON_PRESS,
                        "Hardware Power Button pressed (Intent.ACTION_SCREEN_OFF)",
                        "Power Key Event"
                    )
                }
            }
        }
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        context.registerReceiver(receiver, filter)
        screenOffReceiver = receiver
    }

    private fun unregisterScreenOffReceiver() {
        screenOffReceiver?.let {
            try {
                context.unregisterReceiver(it)
            } catch (_: Exception) {}
            screenOffReceiver = null
        }
    }

    @SuppressLint("MissingPermission")
    private fun startAngryToneMonitor() {
        if (audioRecordJob != null) return
        audioRecordJob = scope.launch(Dispatchers.IO) {
            _isListeningAngryTone.value = true
            val sampleRate = 8000
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(1024)

            var audioRecord: AudioRecord? = null
            try {
                audioRecord = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf
                )
                if (audioRecord.state == AudioRecord.STATE_INITIALIZED) {
                    audioRecord.startRecording()
                    val buffer = ShortArray(minBuf)
                    var angryCount = 0

                    while (isActive) {
                        val read = audioRecord.read(buffer, 0, buffer.size)
                        if (read > 0) {
                            var sum = 0.0
                            for (i in 0 until read) {
                                sum += (buffer[i] * buffer[i]).toDouble()
                            }
                            val amplitude = sqrt(sum / read)
                            val db = if (amplitude > 0) (20 * log10(amplitude)).toFloat().coerceIn(20f, 100f) else 20f
                            _currentDecibel.value = db

                            // Screaming / angry voice threshold: sustained > 82 dB
                            if (db > 82f) {
                                angryCount++
                                if (angryCount >= 3) {
                                    angryCount = 0
                                    triggerDetection(
                                        DetectionTriggerType.ANGRY_TONE,
                                        "Acoustic Monitor detected shouting/angry tone ($db dB)",
                                        "${db.toInt()} dB"
                                    )
                                }
                            } else {
                                angryCount = 0
                            }
                        }
                        delay(100)
                    }
                }
            } catch (_: Exception) {
                // If mic permission is pending or unavailable, audio recorder will sleep
            } finally {
                try {
                    audioRecord?.stop()
                    audioRecord?.release()
                } catch (_: Exception) {}
                _isListeningAngryTone.value = false
            }
        }
    }

    private fun stopAngryToneMonitor() {
        audioRecordJob?.cancel()
        audioRecordJob = null
        _isListeningAngryTone.value = false
    }

    fun triggerDetection(type: DetectionTriggerType, description: String, value: String) {
        val log = DetectionLog(type = type, description = description, value = value)
        _detectionEvents.tryEmit(log)
    }

    // Manual test triggers from UI buttons
    fun simulateMobileDrop() {
        triggerDetection(
            DetectionTriggerType.MOBILE_DROP,
            "User triggered Mobile Drop test button (Freefall + 26.4 m/s² impact simulated)",
            "26.4 m/s²"
        )
    }

    fun simulateAngryTone() {
        triggerDetection(
            DetectionTriggerType.ANGRY_TONE,
            "User triggered Angry Tone test button (Agitated tone / 88 dB peak simulated)",
            "88 dB"
        )
    }

    fun simulatePowerPress() {
        triggerDetection(
            DetectionTriggerType.POWER_BUTTON_PRESS,
            "User triggered Intentional Power Button Press disconnect test",
            "Power Key Simulation"
        )
    }
}
