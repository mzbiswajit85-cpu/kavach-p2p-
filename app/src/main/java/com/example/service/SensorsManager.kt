app/src/main/java/com/example/service/SensorsManager.kt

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
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder
import com.example.model.CallStatus
import com.example.model.DetectionLog
import com.example.model.DetectionTriggerType
import com.example.model.P2pConnectionStatus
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

enum class DetectionMode {
    OFF,
    TEMPORARY,
    ALWAYS;

    companion object {
        fun fromName(name: String?): DetectionMode =
            entries.firstOrNull { it.name == name } ?: OFF
    }
}

class SensorsManager(private val context: Context) : SensorEventListener {
    private val scope = CoroutineScope(Dispatchers.Default)

    private val _detectionEvents = MutableSharedFlow<DetectionLog>(extraBufferCapacity = 10)
    val detectionEvents: SharedFlow<DetectionLog> = _detectionEvents.asSharedFlow()

    private val _currentAcceleration = MutableStateFlow(9.8f)
    val currentAcceleration: StateFlow<Float> = _currentAcceleration.asStateFlow()

    private val _currentDecibel = MutableStateFlow(30f)
    val currentDecibel: StateFlow<Float> = _currentDecibel.asStateFlow()

    private val _isListeningAngryTone = MutableStateFlow(false)
    val isListeningAngryTone: StateFlow<Boolean> = _isListeningAngryTone.asStateFlow()

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val prefs = context.getSharedPreferences("kavach_detection", Context.MODE_PRIVATE)
    private val _dropMode = MutableStateFlow(DetectionMode.fromName(prefs.getString("drop_mode", null)))
    val dropMode: StateFlow<DetectionMode> = _dropMode.asStateFlow()
    private val _angryMode = MutableStateFlow(DetectionMode.fromName(prefs.getString("angry_mode", null)))
    val angryMode: StateFlow<DetectionMode> = _angryMode.asStateFlow()
    private val _powerMode = MutableStateFlow(DetectionMode.fromName(prefs.getString("power_mode", null)))
    val powerMode: StateFlow<DetectionMode> = _powerMode.asStateFlow()
    private var sensorsRunning = false

    private val _busyNow = MutableStateFlow(false)
    val busyNow: StateFlow<Boolean> = _busyNow.asStateFlow()
    private var monitorJob: Job? = null

    @Volatile private var lastInteractionAt = System.currentTimeMillis()
    fun noteUserInteraction() { lastInteractionAt = System.currentTimeMillis() }

    @Volatile var isIncomingRinging: () -> Boolean = { false }
    @Volatile var onSilenceRingtone: () -> Unit = {}

    fun setDropMode(mode: DetectionMode) {
        _dropMode.value = mode
        prefs.edit().putString("drop_mode", mode.name).apply()
    }

    fun setAngryMode(mode: DetectionMode) {
        _angryMode.value = mode
        prefs.edit().putString("angry_mode", mode.name).apply()
        syncAngryMonitor()
    }

    fun setPowerMode(mode: DetectionMode) {
        _powerMode.value = mode
        prefs.edit().putString("power_mode", mode.name).apply()
    }

    private fun isPairedNow(): Boolean =
        EngineHolder.peek()?.connectionStatus?.value == P2pConnectionStatus.PAIRED_UNLOCKED

    private fun isModeActive(mode: DetectionMode): Boolean = when (mode) {
        DetectionMode.OFF -> false
        DetectionMode.ALWAYS -> isPairedNow()
        DetectionMode.TEMPORARY -> refreshBusy()
    }

    private fun refreshBusy(): Boolean {
        val engine = EngineHolder.peek()
        val busy = if (engine == null ||
            engine.connectionStatus.value != P2pConnectionStatus.PAIRED_UNLOCKED
        ) {
            false
        } else {
            val cs = engine.callStatus.value
            cs == CallStatus.CONNECTED ||
                cs == CallStatus.RINGING_OUTGOING ||
                cs == CallStatus.RINGING_INCOMING
        }
        _busyNow.value = busy
        return busy
    }

    private fun startMonitor() {
        if (monitorJob != null) return
        monitorJob = scope.launch {
            while (isActive) {
                refreshBusy()
                syncAngryMonitor()
                delay(1000)
            }
        }
    }

    private fun stopMonitor() {
        monitorJob?.cancel()
        monitorJob = null
        _busyNow.value = false
    }

    @Synchronized
    private fun syncAngryMonitor() {
        if (!sensorsRunning) return
        if (isModeActive(_angryMode.value)) startAngryToneMonitor()
        else if (audioRecordJob != null) stopAngryToneMonitor()
    }

    private var inFreefallWindow = false
    private var freefallTimestamp = 0L
    private var impactAt = 0L
    private var impactValue = 0f
    private var movedAfterImpact = false

    private var audioRecordJob: Job? = null
    private var screenOffReceiver: BroadcastReceiver? = null

    @Synchronized
    fun startSensors() {
        sensorsRunning = true
        accelerometer?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        lastInteractionAt = System.currentTimeMillis()
        registerScreenOffReceiver()
        startMonitor()
    }

    @Synchronized
    fun stopSensors() {
        sensorsRunning = false
        try {
            sensorManager?.unregisterListener(this)
        } catch (_: Exception) {}

        unregisterScreenOffReceiver()
        stopMonitor()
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

        if (impactAt != 0L) {
            val since = now - impactAt
            if (since >= 500L && kotlin.math.abs(totalAcc - 9.81f) > 1.3f) movedAfterImpact = true
            if (since >= 1500L) {
                val hit = !movedAfterImpact
                val v = impactValue
                impactAt = 0L
                if (hit) {
                    triggerDetection(
                        DetectionTriggerType.MOBILE_DROP,
                        "Phone dropped: free-fall, impact (${String.format("%.1f", v)} m/s²) and then lay still",
                        "${String.format("%.1f", v)} m/s²"
                    )
                }
            }
            return
        }

        if (totalAcc < 3.0f) {
            inFreefallWindow = true
            freefallTimestamp = now
        } else if (inFreefallWindow && totalAcc > DROP_IMPACT_MS2 && (now - freefallTimestamp) < 700) {
            inFreefallWindow = false
            impactAt = now
            impactValue = totalAcc
            movedAfterImpact = false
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
                        if (idle < timeout - 3000L) {
                            if (isIncomingRinging()) {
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

    private var yamnet: Interpreter? = null
    private var yamnetOutShape: IntArray = intArrayOf(1, 521)

    private fun loadYamnet(): Interpreter? {
        yamnet?.let { return it }
        return try {
            val bytes = context.assets.open("yamnet.tflite").use { it.readBytes() }
            val buf = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder())
            buf.put(bytes); buf.rewind()
            val interp = Interpreter(buf)
            yamnetOutShape = interp.getOutputTensor(0).shape()
            yamnet = interp
            interp
        } catch (_: Throwable) { null }
    }

    private fun shoutScore(window: FloatArray): Float {
        val itp = yamnet ?: return -1f
        return try {
            val classes = yamnetOutShape.last()
            val out = Array(1) { FloatArray(classes) }
            val flat = FloatArray(classes)
            if (yamnetOutShape.size == 1) {
                itp.run(window, flat)
            } else {
                itp.run(window, out)
                System.arraycopy(out[0], 0, flat, 0, classes)
            }
            var best = 0f
            for (i in SHOUT_CLASSES) if (i < classes && flat[i] > best) best = flat[i]
            best
        } catch (_: Throwable) { -1f }
    }

    @SuppressLint("MissingPermission")
    private fun startAngryToneMonitor() {
        if (audioRecordJob != null) return
        audioRecordJob = scope.launch(Dispatchers.IO) {
            _isListeningAngryTone.value = true
            val sampleRate = 16000
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val model = loadYamnet()
            var audioRecord: AudioRecord? = null
            try {
                audioRecord = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf * 2
                )
                if (audioRecord.state == AudioRecord.STATE_INITIALIZED) {
                    audioRecord.startRecording()
                    val buffer = ShortArray(3200)
                    val ring = ShortArray(YAMNET_WINDOW)
                    var ringFill = 0
                    var sinceInference = 0
                    var hits = 0
                    var loudCount = 0
                    val floats = FloatArray(YAMNET_WINDOW)

                    while (isActive) {
                        val read = audioRecord.read(buffer, 0, buffer.size)
                        if (read > 0) {
                            var sum = 0.0
                            for (i in 0 until read) sum += (buffer[i] * buffer[i]).toDouble()
                            val amplitude = sqrt(sum / read)
                            val db = if (amplitude > 0) (20 * log10(amplitude)).toFloat().coerceIn(20f, 100f) else 20f
                            _currentDecibel.value = db

                            if (model != null) {
                                if (read >= YAMNET_WINDOW) {
                                    System.arraycopy(buffer, read - YAMNET_WINDOW, ring, 0, YAMNET_WINDOW)
                                } else {
                                    System.arraycopy(ring, read, ring, 0, YAMNET_WINDOW - read)
                                    System.arraycopy(buffer, 0, ring, YAMNET_WINDOW - read, read)
                                }
                                ringFill = (ringFill + read).coerceAtMost(YAMNET_WINDOW)
                                sinceInference += read
                                if (ringFill >= YAMNET_WINDOW && sinceInference >= 6400) {
                                    sinceInference = 0
                                    for (i in 0 until YAMNET_WINDOW) floats[i] = ring[i] / 32768f
                                    val score = shoutScore(floats)
                                    if (score >= SHOUT_SCORE && db >= 65f) hits++ else hits = 0
                                    if (hits >= 2) {
                                        hits = 0
                                        triggerDetection(
                                            DetectionTriggerType.ANGRY_TONE,
                                            "AI heard shouting (score ${(score * 100).toInt()}%, ${db.toInt()} dB)",
                                            "${(score * 100).toInt()}% / ${db.toInt()} dB"
                                        )
                                    }
                                }
                            } else {
                                if (db > 85f) {
                                    loudCount++
                                    if (loudCount >= 8) {
                                        loudCount = 0
                                        triggerDetection(
                                            DetectionTriggerType.ANGRY_TONE,
                                            "Acoustic Monitor detected shouting/angry tone ($db dB)",
                                            "${db.toInt()} dB"
                                        )
                                    }
                                } else loudCount = 0
                            }
                        }
                        delay(20)
                    }
                }
            } catch (_: Exception) {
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
        val mode = when (type) {
            DetectionTriggerType.MOBILE_DROP -> _dropMode.value
            DetectionTriggerType.ANGRY_TONE -> _angryMode.value
            DetectionTriggerType.POWER_BUTTON_PRESS -> _powerMode.value
        }
        val pairedNow = isPairedNow()
        val active = isModeActive(mode)

        Handler(Looper.getMainLooper()).post {
            try {
                Toast.makeText(
                    context,
                    "DETECT ${type.name}: mode=$mode paired=$pairedNow active=$active",
                    Toast.LENGTH_LONG
                ).show()
            } catch (_: Throwable) {}
        }

        if (!active) return
        val log = DetectionLog(type = type, description = description, value = value)
        _detectionEvents.tryEmit(log)
    }

    companion object {
        private const val DROP_IMPACT_MS2 = 25.0f
        private const val YAMNET_WINDOW = 15600
        private const val SHOUT_SCORE = 0.45f
        private val SHOUT_CLASSES = intArrayOf(6, 7, 9, 10, 11)
    }
}
