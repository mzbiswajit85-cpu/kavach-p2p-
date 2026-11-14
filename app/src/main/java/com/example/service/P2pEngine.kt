package com.example.service

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.example.model.CallStatus
import com.example.model.CallType
import com.example.model.ChatMessage
import com.example.model.DetectionLog
import com.example.model.DetectionTriggerType
import com.example.model.P2pConnectionStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.Camera2Enumerator
import org.webrtc.CameraVideoCapturer
import org.webrtc.DataChannel
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpSender
import org.webrtc.RtpTransceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.SurfaceTextureHelper
import org.webrtc.VideoSource
import org.webrtc.VideoTrack
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.util.UUID
import java.util.concurrent.Executors
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Real serverless P2P engine.
 *
 *  - Pairing: both phones type the same username+password -> same channel id (PBKDF2 hash).
 *    The two phones meet through a tiny Firestore rendezvous ([FirestoreSignaling]) ONLY to swap
 *    the WebRTC handshake. Once the WebRTC DataChannel opens, the Firestore data is deleted.
 *  - Calls (audio/video), chat and file transfer all go directly phone <-> phone over WebRTC
 *    (DTLS-SRTP encrypted). Nothing is stored anywhere.
 *  - Call control (ring / accept / reject / hang up) travels over the same DataChannel, so the
 *    other phone's button turns into Accept / Reject instantly.
 */
class P2pEngine(private val context: Context) {
    private val appCtx = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val fileIo = Executors.newSingleThreadExecutor().asCoroutineDispatcher()

    val audioTonePlayer = AudioTonePlayer()
    val callRecorder = CallRecorder(context)
    val sensorsManager = SensorsManager(context)

    // ---------------------------------------------------------------- public state
    private val _connectionStatus = MutableStateFlow(P2pConnectionStatus.UNPAIRED_LOCKED)
    val connectionStatus: StateFlow<P2pConnectionStatus> = _connectionStatus.asStateFlow()

    private val _activeUsername = MutableStateFlow("")
    val activeUsername: StateFlow<String> = _activeUsername.asStateFlow()

    private val _peerUsername = MutableStateFlow("Peer Device")
    val peerUsername: StateFlow<String> = _peerUsername.asStateFlow()

    private val _carrierNetworkName = MutableStateFlow("Detecting Cellular...")
    val carrierNetworkName: StateFlow<String> = _carrierNetworkName.asStateFlow()

    private val _callType = MutableStateFlow(CallType.NONE)
    val callType: StateFlow<CallType> = _callType.asStateFlow()

    private val _callStatus = MutableStateFlow(CallStatus.IDLE)
    val callStatus: StateFlow<CallStatus> = _callStatus.asStateFlow()

    private val _isMicMuted = MutableStateFlow(false)
    val isMicMuted: StateFlow<Boolean> = _isMicMuted.asStateFlow()

    private val _isCameraFront = MutableStateFlow(true)
    val isCameraFront: StateFlow<Boolean> = _isCameraFront.asStateFlow()

    private val _isVideoEnabled = MutableStateFlow(true)
    val isVideoEnabled: StateFlow<Boolean> = _isVideoEnabled.asStateFlow()

    /** true = loudspeaker, false = earpiece (audio calls). */
    private val _isLoudspeaker = MutableStateFlow(false)
    val isLoudspeaker: StateFlow<Boolean> = _isLoudspeaker.asStateFlow()

    /** true = the other person's voice is muted on this phone (the new "speaker off" button). */
    private val _isSpeakerMuted = MutableStateFlow(false)
    val isSpeakerMuted: StateFlow<Boolean> = _isSpeakerMuted.asStateFlow()

    private val _callDurationSeconds = MutableStateFlow(0L)
    val callDurationSeconds: StateFlow<Long> = _callDurationSeconds.asStateFlow()
    private var callTimerJob: Job? = null
    private var ringTimeoutJob: Job? = null

    private val _localVideoTrack = MutableStateFlow<VideoTrack?>(null)
    val localVideoTrack: StateFlow<VideoTrack?> = _localVideoTrack.asStateFlow()

    private val _remoteVideoTrack = MutableStateFlow<VideoTrack?>(null)
    val remoteVideoTrack: StateFlow<VideoTrack?> = _remoteVideoTrack.asStateFlow()

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _activeTransferProgress = MutableStateFlow<Float?>(null)
    val activeTransferProgress: StateFlow<Float?> = _activeTransferProgress.asStateFlow()

    private val _activeTransferStatus = MutableStateFlow<String?>(null)
    val activeTransferStatus: StateFlow<String?> = _activeTransferStatus.asStateFlow()

    private val _latestAlert = MutableSharedFlow<String>(extraBufferCapacity = 5)
    val latestAlert: SharedFlow<String> = _latestAlert.asSharedFlow()

    private val _detectionLogs = MutableStateFlow<List<DetectionLog>>(emptyList())
    val detectionLogs: StateFlow<List<DetectionLog>> = _detectionLogs.asStateFlow()

    // ---------------------------------------------------------------- identity
    private val deviceId: String = run {
        val prefs = appCtx.getSharedPreferences("kavach_p2p_engine", Context.MODE_PRIVATE)
        prefs.getString("device_id", null) ?: UUID.randomUUID().toString().replace("-", "").take(20)
            .also { prefs.edit().putString("device_id", it).apply() }
    }

    // ---------------------------------------------------------------- WebRTC plumbing
    private val eglBase: EglBase by lazy { EglBase.create() }
    val eglBaseContext: EglBase.Context get() = eglBase.eglBaseContext

    private val factory: PeerConnectionFactory by lazy {
        PeerConnectionFactory.initialize(
            PeerConnectionFactory.InitializationOptions.builder(appCtx).createInitializationOptions()
        )
        PeerConnectionFactory.builder()
            .setVideoEncoderFactory(DefaultVideoEncoderFactory(eglBase.eglBaseContext, true, true))
            .setVideoDecoderFactory(DefaultVideoDecoderFactory(eglBase.eglBaseContext))
            .createPeerConnectionFactory()
    }

    private val audioManager = appCtx.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private var active = false
    private var channelToken = ""
    private var signaling: FirestoreSignaling? = null
    private var lastPeers: List<PeerInfo> = emptyList()
    private var negotiatingSession: String? = null
    private var remoteDeviceId = ""
    private var remoteSession = ""
    private var alertedSignalingError = false

    private var pc: PeerConnection? = null
    private var pcGen = 0
    private var dc: DataChannel? = null
    private var remoteDescSet = false
    private val pendingIce = ArrayList<IceCandidate>()
    private var handshakeTimeout: Job? = null
    private var reconnectJob: Job? = null
    private var disconnectCheck: Job? = null

    // local media
    private var audioSource: AudioSource? = null
    private var localAudioTrack: AudioTrack? = null
    private var videoSource: VideoSource? = null
    private var surfaceHelper: SurfaceTextureHelper? = null
    private var capturer: CameraVideoCapturer? = null
    private val senders = ArrayList<RtpSender>()
    private var remoteAudioTrack: AudioTrack? = null

    init {
        detectCarrierNetwork()
        observeSensorEvents()
    }

    private fun onMain(block: () -> Unit) {
        mainHandler.post(block)
    }

    private fun detectCarrierNetwork() {
        try {
            val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            val simOperatorName = telephonyManager?.simOperatorName?.ifEmpty { null }
                ?: telephonyManager?.networkOperatorName?.ifEmpty { null }

            val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val activeNet = connectivityManager?.activeNetwork
            val caps = connectivityManager?.getNetworkCapabilities(activeNet)

            val networkType = when {
                caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "Cellular 4G/5G"
                caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> "WiFi / Broadband"
                else -> "Internet"
            }
            val carrier = simOperatorName ?: "Internet"
            _carrierNetworkName.value = "$carrier ($networkType)"
        } catch (_: Exception) {
            _carrierNetworkName.value = "Internet"
        }
    }

    private fun observeSensorEvents() {
        scope.launch {
            sensorsManager.detectionEvents.collect { log ->
                _detectionLogs.value = listOf(log) + _detectionLogs.value
                handleDetectionTrigger(log)
            }
        }
    }

    private fun handleDetectionTrigger(log: DetectionLog) {
        val triggerName = when (log.type) {
            DetectionTriggerType.MOBILE_DROP -> "Mobile Drop Impact Detected!"
            DetectionTriggerType.ANGRY_TONE -> "Angry / Agitated Tone Spike Detected!"
            DetectionTriggerType.POWER_BUTTON_PRESS -> "Intentional Power Button Press Triggered!"
        }
        audioTonePlayer.playEmergencyAlarm()
        _latestAlert.tryEmit(triggerName)

        if (_callStatus.value == CallStatus.CONNECTED || _callStatus.value == CallStatus.RINGING_OUTGOING) {
            endCall(reason = triggerName)
        }
        sendControl("DISCONNECT_TRIGGER") {
            put("type", log.type.name)
            put("reason", log.description)
        }
    }

    // ================================================================ PAIRING
    /**
     * Channel id = PBKDF2(password, salt = username) – same username+password => same channel.
     * (PBKDF2WithHmacSHA1 is used on purpose: it exists on every Android version >= 24, so every
     * phone derives the identical id.)
     */
    fun deriveChannelKey(username: String, password: String): String {
        val salt = "kavach-p2p-v1:${username.trim().lowercase()}".toByteArray(Charsets.UTF_8)
        val spec = PBEKeySpec(password.trim().toCharArray(), salt, 120_000, 256)
        val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun startP2pPairing(username: String, password: String) {
        active = true
        alertedSignalingError = false
        _activeUsername.value = username.trim()
        _connectionStatus.value = P2pConnectionStatus.PAIRING_HANDSHAKE
        sensorsManager.startSensors()

        scope.launch {
            val key = withContext(Dispatchers.Default) { deriveChannelKey(username, password) }
            if (!active) return@launch
            channelToken = key
            beginSignaling()
        }
    }

    private fun beginSignaling() {
        teardownPeerConnection()
        signaling?.leave()
        negotiatingSession = null
        lastPeers = emptyList()
        val session = UUID.randomUUID().toString().replace("-", "").take(12)
        signaling = FirestoreSignaling(
            channelId = channelToken,
            deviceId = deviceId,
            session = session,
            deviceName = Build.MODEL ?: "Android",
            onPeers = ::onPeersChanged,
            onSignal = ::onSignal,
            onError = ::onSignalingError
        ).also { it.join() }
    }

    private fun onSignalingError(msg: String) {
        if (alertedSignalingError) return
        alertedSignalingError = true
        val hint = if (msg.contains("PERMISSION_DENIED", true))
            "Firestore rules বন্ধ আছে – Firebase Console-এ rules আপডেট করুন"
        else msg
        _latestAlert.tryEmit(hint)
    }

    private fun onPeersChanged(others: List<PeerInfo>) {
        lastPeers = others
        if (!active || _connectionStatus.value == P2pConnectionStatus.PAIRED_UNLOCKED) return
        if (others.size >= 2) {
            _latestAlert.tryEmit("এই চ্যানেলে আগে থেকেই দুটি ডিভাইস আছে (Channel full)")
            return
        }
        val target = others.firstOrNull() ?: return
        if (target.session == negotiatingSession) return

        teardownPeerConnection()
        negotiatingSession = target.session
        remoteDeviceId = target.deviceId
        remoteSession = target.session
        startHandshakeTimeout()

        // The device with the smaller id makes the offer; the other one waits for it.
        if (deviceId < target.deviceId) {
            createPeerConnection(asOfferer = true)
            makeOffer()
        }
    }

    private fun startHandshakeTimeout() {
        handshakeTimeout?.cancel()
        handshakeTimeout = scope.launch {
            delay(30_000)
            if (active && _connectionStatus.value != P2pConnectionStatus.PAIRED_UNLOCKED) {
                teardownPeerConnection()
                negotiatingSession = null
                onPeersChanged(lastPeers)
            }
        }
    }

    private fun onSignal(msg: SignalMsg) {
        if (!active) return
        try {
            when (msg.kind) {
                "sdp" -> {
                    val j = JSONObject(msg.payload)
                    val type = j.getString("type")
                    if (type == "offer") {
                        // During pairing every offer is a brand-new attempt.
                        teardownPeerConnection()
                        remoteDeviceId = msg.from
                        remoteSession = msg.fromSession
                        negotiatingSession = msg.fromSession
                        createPeerConnection(asOfferer = false)
                        startHandshakeTimeout()
                    }
                    applyRemoteSdp(type, j.getString("sdp"))
                }
                "ice" -> applyRemoteIce(JSONObject(msg.payload))
            }
        } catch (_: Exception) {
        }
    }

    // ================================================================ PeerConnection
    private fun iceServers(): List<PeerConnection.IceServer> {
        val list = ArrayList<PeerConnection.IceServer>()
        list += PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer()
        list += PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer()
        list += PeerConnection.IceServer.builder("stun:stun.cloudflare.com:3478").createIceServer()
        // Optional TURN relay (needed on a minority of mobile networks where a direct path is
        // impossible). Fill TURN_URL / USER / PASS below if you ever need it.
        if (TURN_URL.isNotBlank()) {
            list += PeerConnection.IceServer.builder(TURN_URL)
                .setUsername(TURN_USER).setPassword(TURN_PASS).createIceServer()
        }
        return list
    }

    private fun createPeerConnection(asOfferer: Boolean) {
        val gen = ++pcGen
        val config = PeerConnection.RTCConfiguration(iceServers()).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
        }
        val conn = factory.createPeerConnection(config, newPcObserver(gen)) ?: return
        pc = conn
        remoteDescSet = false
        pendingIce.clear()
        if (asOfferer) {
            val ch = conn.createDataChannel("kavach", DataChannel.Init().apply { ordered = true })
            if (ch != null) {
                dc = ch
                ch.registerObserver(newChannelObserver(ch, gen))
            }
        }
    }

    private fun newPcObserver(gen: Int) = object : PeerConnection.Observer {
        private fun stale() = gen != pcGen

        override fun onSignalingChange(p0: PeerConnection.SignalingState?) {}
        override fun onIceConnectionChange(p0: PeerConnection.IceConnectionState?) {}
        override fun onIceConnectionReceivingChange(p0: Boolean) {}
        override fun onIceGatheringChange(p0: PeerConnection.IceGatheringState?) {}
        override fun onIceCandidatesRemoved(p0: Array<out IceCandidate>?) {}
        override fun onAddStream(p0: MediaStream?) {}
        override fun onRemoveStream(p0: MediaStream?) {}
        override fun onRenegotiationNeeded() {}

        override fun onIceCandidate(candidate: IceCandidate?) {
            val c = candidate ?: return
            onMain {
                if (stale()) return@onMain
                sendNegotiation("ice", JSONObject().apply {
                    put("sdpMid", c.sdpMid)
                    put("sdpMLineIndex", c.sdpMLineIndex)
                    put("candidate", c.sdp)
                })
            }
        }

        override fun onDataChannel(ch: DataChannel?) {
            val channel = ch ?: return
            onMain {
                if (stale()) return@onMain
                dc = channel
                channel.registerObserver(newChannelObserver(channel, gen))
                if (channel.state() == DataChannel.State.OPEN) onDataChannelOpen()
            }
        }

        override fun onTrack(transceiver: RtpTransceiver?) {
            val track = transceiver?.receiver?.track() ?: return
            onMain {
                if (stale()) return@onMain
                when (track) {
                    is VideoTrack -> _remoteVideoTrack.value = track
                    is AudioTrack -> {
                        remoteAudioTrack = track
                        track.setEnabled(!_isSpeakerMuted.value)
                    }
                    else -> {}
                }
            }
        }

        override fun onConnectionChange(newState: PeerConnection.PeerConnectionState?) {
            onMain {
                if (stale()) return@onMain
                when (newState) {
                    PeerConnection.PeerConnectionState.CONNECTED -> disconnectCheck?.cancel()
                    PeerConnection.PeerConnectionState.DISCONNECTED -> {
                        disconnectCheck?.cancel()
                        disconnectCheck = scope.launch {
                            delay(12_000)
                            if (!stale() && pc?.connectionState() != PeerConnection.PeerConnectionState.CONNECTED) {
                                connectionLost()
                            }
                        }
                    }
                    PeerConnection.PeerConnectionState.FAILED,
                    PeerConnection.PeerConnectionState.CLOSED -> connectionLost()
                    else -> {}
                }
            }
        }
    }

    private fun newChannelObserver(ch: DataChannel, gen
