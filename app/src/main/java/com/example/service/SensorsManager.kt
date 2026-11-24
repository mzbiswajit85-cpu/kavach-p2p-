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
import android.provider.Settings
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

    // ON/OFF switches (saved on the phone)
    private val prefs = context.getSharedPreferences("kavach_detection", Context.MODE_PRIVATE)
    private val _dropEnabled = MutableStateFlow(prefs.getBoolean("drop", true))
    val dropEnabled: StateFlow<Boolean> = _dropEnabled.asStateFlow()
    private val _angryEnabled = MutableStateFlow(prefs.getBoolean("angry", true))
    val angryEnabled: StateFlow<Boolean> = _angryEnabled.asStateFlow()
    private val _powerEnabled = MutableStateFlow(prefs.getBoolean("power", true))
    val powerEnabled: StateFlow<Boolean> = _powerEnabled.asStateFlow()
    private var sensorsRunning = false

    // Last time the user touched the screen / screen turned on (used to tell a deliberate
    // power-button press from the automatic screen timeout)
    @Volatile private var lastInteractionAt = System.currentTimeMillis()
    fun noteUserInteraction() { lastInteractionAt = System.currentTimeMillis() }

    // Set by the engine: "an incoming call is ringing right now?" and "silence the ringtone".
    // A deliberate power-button press during an incoming call only silences the ringtone.
    @Volatile var isIncomingRinging: () -> Boolean = { false }
    @Volatile var onSilenceRingtone: () -> Unit = {}

    fun setDropEnabled(on: Boolean) {
        _dropEnabled.value = on
        prefs.edit().putBoolean("drop", on).apply()
    }

    fun setAngryEnabled(on: Boolean) {
        _angryEnabled.value = on
        prefs.edit().putBoolean("angry", on).apply()
        if (sensorsRunning) {
            if (on) startAngryToneMonitor() else stopAngryToneMonitor()
        }
    }

    fun setPowerEnabled(on: Boolean) {
        _powerEnabled.value = on
        prefs.edit().putBoolean("power", on).apply()
    }

    private var inFreefallWindow = false
    private var freefallTimestamp = 0L

    private var audioRecordJob: Job? = null
    private var screenOffReceiver: BroadcastReceiver? = null

    fun startSensors() {
        sensorsRunning = true
        // 1. Accelerometer for drop detection
        accelerometer?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }

        // 2. Screen off receiver for intentional power press
        lastInteractionAt = System.currentTimeMillis()
        registerScreenOffReceiver()

        // 3. Audio level monitor for angry tone (only if switched ON)
        if (_angryEnabled.value) startAngryToneMonitor()
    }

    fun stopSensors() {
        sensorsRunning = false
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
                when (intent?.action) {
                    Intent.ACTION_SCREEN_ON -> lastInteractionAt = System.currentTimeMillis()
                    Intent.ACTION_SCREEN_OFF -> {
                        val timeout = try {
                            Settings.System.getInt(
                                this@SensorsManager.context.contentResolver,
                                Settings.System.SCREEN_OFF_TIMEOUT, 30000
                            ).toLong()
                        } catch (_: Exception) { 30000L }
                        val idle = System.currentTimeMillis() - lastInteractionAt
                        // Automatic timeout turns the screen off after ~'timeout' ms of no touch.
                        // Screen going off clearly EARLIER than that = deliberate power-button press.
                        if (idle < timeout - 3000L) {
                            if (isIncomingRinging()) {
                                // normal phone behaviour: power button = silence the ringing
                                onSilenceRingtone()
                            } else {
                                triggerDetection(
                                    DetectionTriggerType.POWER_BUTTON_PRESS,
                                    "Power button pressed while screen was in use",
                                    "Power Key Event"
                                )
                            }
                        }
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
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
        val allowed = when (type) {
            DetectionTriggerType.MOBILE_DROP -> _dropEnabled.value
            DetectionTriggerType.ANGRY_TONE -> _angryEnabled.value
            DetectionTriggerType.POWER_BUTTON_PRESS -> _powerEnabled.value
            else -> true
        }
        if (!allowed) return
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
