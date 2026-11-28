package com.example.service

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.projection.MediaProjection
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.example.model.CallStatus
import com.example.model.CallType
import com.example.model.ChatMessage
import com.example.model.DetectionLog
import com.example.model.DetectionTriggerType
import com.example.model.MissedCall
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeoutOrNull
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
import org.webrtc.ExternalAudioProcessingFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpSender
import org.webrtc.RtpTransceiver
import org.webrtc.ScreenCapturerAndroid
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
 *  - Video quality: the camera's best supported 16:9 mode (up to 4K) is chosen automatically
 *    for the front and the back camera, but never bigger than the OTHER phone can play
 *    (the phones swap this limit when they pair). WebRTC then lowers / raises quality by itself
 *    depending on the internet speed.
 */
class P2pEngine(private val context: Context) {
    private val appCtx = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val fileIo = Executors.newSingleThreadExecutor().asCoroutineDispatcher()

    val audioTonePlayer = AudioTonePlayer(appCtx)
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

    // missed calls of this session (shown as a small list on the Calls tab)
    private val _missedCalls = MutableStateFlow<List<MissedCall>>(emptyList())
    val missedCalls: StateFlow<List<MissedCall>> = _missedCalls.asStateFlow()
    fun clearMissedCalls() { _missedCalls.value = emptyList() }

    // true while the connection is weak / being re-built (shows a small "network weak" strip)
    private val _netTrouble = MutableStateFlow(false)
    val netTrouble: StateFlow<Boolean> = _netTrouble.asStateFlow()

    // the other person is typing a message
    private val _peerTyping = MutableStateFlow(false)
    val peerTyping: StateFlow<Boolean> = _peerTyping.asStateFlow()
    private var typingJob: Job? = null

    // running file sends (so they can be cancelled / restarted)
    private val sendJobs = java.util.concurrent.ConcurrentHashMap<String, Job>()
    private val seenSent = mutableSetOf<String>()

    // a call that was cut by a network change continues by itself after the re-pairing
    private var callWasCaller = false
    private var resumeType: CallType? = null
    private var resumeCaller = false
    private var resumeUntil = 0L

    private val _activeTransferProgress = MutableStateFlow<Float?>(null)
    val activeTransferProgress: StateFlow<Float?> = _activeTransferProgress.asStateFlow()

    /** receiver tells us "I got the whole file" -> only then the sender shows "Sent" */
    private val fileAcks = MutableSharedFlow<String>(extraBufferCapacity = 16)

    private val _activeTransferStatus = MutableStateFlow<String?>(null)
    val activeTransferStatus: StateFlow<String?> = _activeTransferStatus.asStateFlow()

    private val _latestAlert = MutableSharedFlow<String>(extraBufferCapacity = 5)
    val latestAlert: SharedFlow<String> = _latestAlert.asSharedFlow()

    // ---- screen sharing (like WhatsApp: sharer's camera is replaced by the screen)
    private val _isScreenSharing = MutableStateFlow(false)
    val isScreenSharing: StateFlow<Boolean> = _isScreenSharing.asStateFlow()

    private val _remoteScreenSharing = MutableStateFlow(false)
    val remoteScreenSharing: StateFlow<Boolean> = _remoteScreenSharing.asStateFlow()

    /** the UI (MainActivity) listens to this and shows Android's "start screen capture" question */
    val screenShareRequest = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    private var projectionData: Intent? = null
    private var screenCapturer: ScreenCapturerAndroid? = null
    // screen sharing uses its OWN video source / track (marked as "screen"), the camera ones stay untouched
    private var screenSource: VideoSource? = null
    private var screenHelper: SurfaceTextureHelper? = null
    private var screenTrack: VideoTrack? = null
    private var lastCameraMode: VideoMode? = null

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

    // ---- voice changer: one processor for OUR microphone, one for the voice we HEAR
    private val outVoice = VoiceProcessor()
    private val inVoice = VoiceProcessor()

    private val _myVoice = MutableStateFlow(VoiceMode.NORMAL)
    /** voice the other person hears from us */
    val myVoice: StateFlow<VoiceMode> = _myVoice.asStateFlow()

    private val _theirVoice = MutableStateFlow(VoiceMode.NORMAL)
    /** how we hear the other person */
    val theirVoice: StateFlow<VoiceMode> = _theirVoice.asStateFlow()

    fun setMyVoice(mode: VoiceMode) {
        outVoice.mode = mode
        _myVoice.value = mode
    }

    fun setTheirVoice(mode: VoiceMode) {
        inVoice.mode = mode
        _theirVoice.value = mode
    }

    private val factory: PeerConnectionFactory by lazy {
        PeerConnectionFactory.initialize(
            PeerConnectionFactory.InitializationOptions.builder(appCtx).createInitializationOptions()
        )
        val voiceFx: ExternalAudioProcessingFactory? = try {
            ExternalAudioProcessingFactory().also {
                it.setCapturePostProcessing(outVoice)   // microphone -> before sending
                it.setRenderPreProcessing(inVoice)      // received voice -> before playing
            }
        } catch (_: Throwable) {
            null   // if this WebRTC build has no such hook, calls still work, only the voice changer is off
        }
        val builder = PeerConnectionFactory.builder()
            .setVideoEncoderFactory(DefaultVideoEncoderFactory(eglBase.eglBaseContext, true, true))
            .setVideoDecoderFactory(DefaultVideoDecoderFactory(eglBase.eglBaseContext))
        if (voiceFx != null) builder.setAudioProcessingFactory(voiceFx)
        builder.createPeerConnectionFactory()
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
    private var videoSender: RtpSender? = null
    private var remoteAudioTrack: AudioTrack? = null

    init {
        detectCarrierNetwork()
        observeSensorEvents()
        // While an incoming call is ringing, a deliberate power-button press only SILENCES the
        // ringtone (like a normal phone). It must not fire the emergency "power button" detection.
        sensorsManager.isIncomingRinging = { _callStatus.value == CallStatus.RINGING_INCOMING }
        sensorsManager.onSilenceRingtone = { onMain { audioTonePlayer.stopRinging() } }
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
        // Nothing to cut while we are still waiting for the other phone (e.g. the screen was
        // locked with the power button while waiting): no alarm, no disconnect.
        if (_connectionStatus.value != P2pConnectionStatus.PAIRED_UNLOCKED) return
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
                    PeerConnection.PeerConnectionState.CONNECTED -> {
                        disconnectCheck?.cancel()
                        _netTrouble.value = false
                    }
                    PeerConnection.PeerConnectionState.DISCONNECTED -> {
                        _netTrouble.value = true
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

    private fun newChannelObserver(ch: DataChannel, gen: Int) = object : DataChannel.Observer {
        override fun onBufferedAmountChange(p0: Long) {}

        override fun onStateChange() {
            onMain {
                if (gen != pcGen) return@onMain
                when (ch.state()) {
                    DataChannel.State.OPEN -> onDataChannelOpen()
                    DataChannel.State.CLOSED -> connectionLost()
                    else -> {}
                }
            }
        }

        override fun onMessage(buffer: DataChannel.Buffer?) {
            val b = buffer ?: return
            val bytes = ByteArray(b.data.remaining())
            b.data.get(bytes)
            if (b.binary) {
                scope.launch(fileIo) { handleFileChunk(bytes) }
            } else {
                val text = String(bytes, Charsets.UTF_8)
                try {
                    val json = JSONObject(text)
                    if (json.optString("action").startsWith("FILE_")) {
                        // keep file frames strictly ordered with the binary chunks
                        scope.launch(fileIo) { handleFileControl(json) }
                    } else {
                        onMain { handleControl(json) }
                    }
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun onDataChannelOpen() {
        if (_connectionStatus.value == P2pConnectionStatus.PAIRED_UNLOCKED) return
        handshakeTimeout?.cancel()
        _peerUsername.value = lastPeers.firstOrNull { it.deviceId == remoteDeviceId }?.name ?: "Peer Device"
        _connectionStatus.value = P2pConnectionStatus.PAIRED_UNLOCKED
        _netTrouble.value = false
        val rt = resumeType
        if (rt != null && resumeCaller && System.currentTimeMillis() < resumeUntil) {
            resumeType = null
            scope.launch {
                delay(1500)
                startCall(rt)
            }
        }
        audioTonePlayer.playTone(587.33, 200)
        addSystemMessage("সরাসরি P2P কানেকশন চালু হয়েছে ✓  (Direct P2P connected)")
        sendControl("VIDEO_CAPS") { put("maxPixels", deviceMaxDecodePixels()) }
        // Handshake finished: wipe our footprint from Firestore. Everything now flows directly.
        signaling?.leave()
        signaling = null
    }

    private fun connectionLost() {
        if (!active) return
        if (_connectionStatus.value == P2pConnectionStatus.UNPAIRED_LOCKED) return
        _netTrouble.value = true
        if (_callStatus.value == CallStatus.CONNECTED) {
            // remember the call: after the automatic re-pairing it is started again (the caller redials)
            resumeType = _callType.value
            resumeCaller = callWasCaller
            resumeUntil = System.currentTimeMillis() + 90_000L
        }
        if (_callStatus.value != CallStatus.IDLE) endCall(reason = "Connection lost", isRemote = true)
        if (_connectionStatus.value == P2pConnectionStatus.PAIRED_UNLOCKED) {
            addSystemMessage("কানেকশন বিচ্ছিন্ন, আবার পেয়ারিং হচ্ছে… (Reconnecting)")
        }
        _connectionStatus.value = P2pConnectionStatus.PAIRING_HANDSHAKE
        teardownPeerConnection()
        signaling?.leave()
        signaling = null
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(2000)
            if (active) beginSignaling()
        }
    }

    private fun teardownPeerConnection() {
        pcGen++
        handshakeTimeout?.cancel()
        disconnectCheck?.cancel()
        stopLocalMedia()
        val oldDc = dc
        val oldPc = pc
        dc = null
        pc = null
        remoteDescSet = false
        pendingIce.clear()
        try { oldDc?.unregisterObserver() } catch (_: Exception) {}
        try { oldDc?.close() } catch (_: Exception) {}
        try { oldDc?.dispose() } catch (_: Exception) {}
        try { oldPc?.close() } catch (_: Exception) {}
        try { oldPc?.dispose() } catch (_: Exception) {}
    }

    // ---------------------------------------------------------------- SDP / ICE
    private fun sdpJson(sd: SessionDescription) = JSONObject().apply {
        put("type", sd.type.canonicalForm())
        put("sdp", sd.description)
    }

    /** Before the DataChannel is open -> Firestore. After it is open -> straight over the channel. */
    private fun sendNegotiation(kind: String, payload: JSONObject) {
        val ch = dc
        val open = try { ch != null && ch.state() == DataChannel.State.OPEN } catch (_: Exception) { false }
        if (open) {
            sendControl(kind.uppercase()) { put("payload", payload.toString()) }
        } else {
            signaling?.send(remoteDeviceId, remoteSession, kind, payload.toString())
        }
    }

    private fun makeOffer() {
        val conn = pc ?: return
        conn.createOffer(object : SimpleSdpObserver() {
            override fun onCreateSuccess(sdp: SessionDescription?) {
                val sd = sdp ?: return
                conn.setLocalDescription(SimpleSdpObserver(), sd)
                onMain { if (pc === conn) sendNegotiation("sdp", sdpJson(sd)) }
            }
        }, MediaConstraints())
    }

    private fun makeAnswer() {
        val conn = pc ?: return
        conn.createAnswer(object : SimpleSdpObserver() {
            override fun onCreateSuccess(sdp: SessionDescription?) {
                val sd = sdp ?: return
                conn.setLocalDescription(SimpleSdpObserver(), sd)
                onMain { if (pc === conn) sendNegotiation("sdp", sdpJson(sd)) }
            }
        }, MediaConstraints())
    }

    private fun applyRemoteSdp(type: String, sdp: String) {
        val conn = pc ?: return
        val desc = SessionDescription(SessionDescription.Type.fromCanonicalForm(type), sdp)
        conn.setRemoteDescription(object : SimpleSdpObserver() {
            override fun onSetSuccess() {
                onMain {
                    if (pc !== conn) return@onMain
                    remoteDescSet = true
                    pendingIce.forEach { conn.addIceCandidate(it) }
                    pendingIce.clear()
                    if (desc.type == SessionDescription.Type.OFFER) makeAnswer()
                }
            }
        }, desc)
    }

    private fun applyRemoteIce(j: JSONObject) {
        val ice = IceCandidate(j.optString("sdpMid"), j.getInt("sdpMLineIndex"), j.getString("candidate"))
        val conn = pc ?: return
        if (remoteDescSet) conn.addIceCandidate(ice) else pendingIce += ice
    }

    // ---------------------------------------------------------------- DataChannel control protocol
    private fun sendControl(action: String, build: JSONObject.() -> Unit = {}): Boolean {
        val ch = dc ?: return false
        return try {
            if (ch.state() != DataChannel.State.OPEN) return false
            val o = JSONObject().apply { put("action", action); build() }
            ch.send(DataChannel.Buffer(ByteBuffer.wrap(o.toString().toByteArray(Charsets.UTF_8)), false))
        } catch (_: Exception) {
            false
        }
    }

    private fun handleControl(json: JSONObject) {
        try {
            when (json.optString("action")) {
                "SDP" -> {
                    val p = JSONObject(json.getString("payload"))
                    applyRemoteSdp(p.getString("type"), p.getString("sdp"))
                }
                "ICE" -> applyRemoteIce(JSONObject(json.getString("payload")))

                "VIDEO_CAPS" -> peerMaxPixels = json.optLong("maxPixels", Long.MAX_VALUE).coerceAtLeast(640L * 360)

                "CALL_OFFER" -> onCallOffer(json)
                "CALL_ACCEPT" -> onCallAccepted()
                "CALL_REJECT", "CALL_HANGUP" -> endCall(isRemote = true)

                "CHAT_MSG" -> {
                    val mid = json.optString("id", "").ifBlank { UUID.randomUUID().toString() }
                    _messages.update {
                        it + ChatMessage(id = mid, sender = _peerUsername.value, text = json.optString("text", ""), replyTo = json.optString("reply", ""))
                    }
                    _peerTyping.value = false
                    sendControl("MSG_ACK") { put("id", mid) }          // "delivered" tick on the other phone
                    AppNotifier.newMessage(appCtx, _peerUsername.value, _callStatus.value != CallStatus.IDLE)
                }
                "MSG_ACK" -> {
                    val mid = json.optString("id")
                    updateMessage(mid) { if (it.delivery < 1) it.copy(delivery = 1) else it }
                }
                "MSG_SEEN" -> {
                    val arr = json.optJSONArray("ids")
                    if (arr != null) for (i in 0 until arr.length()) {
                        updateMessage(arr.optString(i)) { it.copy(delivery = 2) }
                    }
                }
                "MSG_REACT" -> {
                    val mid = json.optString("id")
                    val em = json.optString("emoji", "")
                    updateMessage(mid) { it.copy(reaction = em) }
                }
                "MSG_DELETE" -> {
                    val mid = json.optString("id")
                    _messages.update { l ->
                        l.map {
                            if (it.id == mid && it.sender != "me")
                                it.copy(text = "", deleted = true, isMedia = false, mediaUri = null)
                            else it
                        }
                    }
                }
                "TYPING" -> {
                    val on = json.optBoolean("on", false)
                    _peerTyping.value = on
                    typingJob?.cancel()
                    if (on) typingJob = scope.launch {
                        delay(5000)
                        _peerTyping.value = false
                    }
                }
                "DISCONNECT_TRIGGER" -> {
                    val reason = json.optString("reason", "Peer triggered emergency disconnect")
                    audioTonePlayer.playDisconnectTone()
                    _latestAlert.tryEmit("Peer Alert: $reason")
                    endCall(reason = reason, isRemote = true)
                }
                "SCREEN_SHARE" -> {
                    val on = json.optBoolean("on", false)
                    _remoteScreenSharing.value = on
                    // While the other person shares his screen our camera is switched OFF completely
                    // (not captured, not sent): the screen gets all the power. It comes back when he stops.
                    if (!_isScreenSharing.value) setCameraPaused(on)
                }
                // The other person pressed Disconnect (or his sensor alarm cut the pairing on purpose):
                // we leave too -> this phone goes back to the login screen. (A weak network is NOT
                // this message; that case still just waits and re-pairs by itself.)
                "DISCONNECT" -> if (active) {
                    // the sender's switch decides: ON -> we leave too, OFF -> just wait and re-pair
                    if (json.optBoolean("force", false)) disconnectSession(notifyPeer = false)
                    else connectionLost()
                }
            }
        } catch (_: Exception) {
        }
    }

    // ================================================================ CALLS
    fun startCall(type: CallType) {
        if (_connectionStatus.value != P2pConnectionStatus.PAIRED_UNLOCKED) return
        if (_callStatus.value != CallStatus.IDLE) return
        _callType.value = type
        callWasCaller = true
        _callStatus.value = CallStatus.RINGING_OUTGOING
        audioTonePlayer.startRinging()
        if (!sendControl("CALL_OFFER") { put("call_type", type.name) }) {
            endCall(reason = "Not connected", isRemote = true)
            return
        }
        // give up after 45 s if nobody picks up
        ringTimeoutJob?.cancel()
        ringTimeoutJob = scope.launch {
            delay(45_000)
            if (_callStatus.value == CallStatus.RINGING_OUTGOING) endCall()
        }
    }

    private fun onCallOffer(json: JSONObject) {
        val type = if (json.optString("call_type") == "VIDEO") CallType.VIDEO else CallType.AUDIO
        when (_callStatus.value) {
            CallStatus.IDLE -> {
                _callType.value = type
                callWasCaller = false
                _callStatus.value = CallStatus.RINGING_INCOMING
                if (resumeType != null && !resumeCaller && System.currentTimeMillis() < resumeUntil) {
                    // the call that a network change had cut: it continues by itself, without ringing
                    resumeType = null
                    acceptIncomingCall()
                } else {
                    audioTonePlayer.startIncomingRingtone()
                }
            }
            CallStatus.RINGING_OUTGOING -> {
                // Both pressed "call" at the same moment: the smaller device id keeps being the caller.
                if (remoteDeviceId < deviceId) {
                    ringTimeoutJob?.cancel()
                    _callType.value = type
                    _callStatus.value = CallStatus.RINGING_INCOMING
                    audioTonePlayer.startIncomingRingtone()
                }
            }
            else -> sendControl("CALL_REJECT") // busy
        }
    }

    fun acceptIncomingCall() {
        if (_callStatus.value != CallStatus.RINGING_INCOMING) return
        audioTonePlayer.stopRinging()
        if (!startLocalMedia(_callType.value == CallType.VIDEO)) {
            endCall()   // no microphone permission -> reject
            return
        }
        enterCallAudio(_callType.value == CallType.VIDEO)
        _callStatus.value = CallStatus.CONNECTED
        sendControl("CALL_ACCEPT")
        audioTonePlayer.playTone(660.0, 150)
        startCallTimer()
    }

    /** We are the caller and the other phone pressed Accept: now send our media + the offer. */
    private fun onCallAccepted() {
        if (_callStatus.value != CallStatus.RINGING_OUTGOING) return
        ringTimeoutJob?.cancel()
        audioTonePlayer.stopRinging()
        if (!startLocalMedia(_callType.value == CallType.VIDEO)) {
            endCall()
            return
        }
        enterCallAudio(_callType.value == CallType.VIDEO)
        _callStatus.value = CallStatus.CONNECTED
        audioTonePlayer.playTone(660.0, 150)
        startCallTimer()
        makeOffer()
    }

    fun endCall(reason: String? = null, isRemote: Boolean = false) {
        val st = _callStatus.value
        if (st == CallStatus.IDLE || st == CallStatus.ENDED) return

        audioTonePlayer.stopRinging()
        ringTimeoutJob?.cancel()
        callTimerJob?.cancel()
        callTimerJob = null
        if (callRecorder.isRecording.value) callRecorder.stopRecording(_peerUsername.value)

        if (!isRemote) {
            resumeType = null   // I ended it myself: no automatic re-start
            sendControl(if (st == CallStatus.RINGING_INCOMING) "CALL_REJECT" else "CALL_HANGUP")
        }
        when (st) {
            CallStatus.RINGING_INCOMING -> {
                addSystemMessage(if (isRemote) "📵 মিসড কল (Missed call)" else "📵 কল রিসিভ করা হয়নি (Call not received)")
                if (isRemote) {
                    _missedCalls.update { it + MissedCall(System.currentTimeMillis(), _callType.value == CallType.VIDEO) }
                    AppNotifier.missedCall(appCtx, _peerUsername.value)
                }
            }
            CallStatus.RINGING_OUTGOING ->
                addSystemMessage(if (isRemote) "📵 অপর প্রান্ত কল রিসিভ করেনি (Call not answered)" else "কল বাতিল (Call cancelled)")
            else -> {}
        }

        stopLocalMedia()
        _remoteVideoTrack.value = null
        _remoteScreenSharing.value = false
        remoteAudioTrack = null
        exitCallAudio()

        _callStatus.value = CallStatus.ENDED
        audioTonePlayer.playDisconnectTone()
        scope.launch {
            delay(1000)
            if (_callStatus.value == CallStatus.ENDED) {
                _callStatus.value = CallStatus.IDLE
                _callType.value = CallType.NONE
                _callDurationSeconds.value = 0L
            }
        }
    }

    private fun startCallTimer() {
        callTimerJob?.cancel()
        _callDurationSeconds.value = 0L
        callTimerJob = scope.launch {
            while (true) {
                delay(1000)
                _callDurationSeconds.value += 1
            }
        }
    }

    // ---------------------------------------------------------------- local media
    private fun hasPermission(p: String) =
        ContextCompat.checkSelfPermission(appCtx, p) == PackageManager.PERMISSION_GRANTED

    private fun startLocalMedia(video: Boolean): Boolean {
        val conn = pc ?: return false
        if (!hasPermission(Manifest.permission.RECORD_AUDIO)) {
            _latestAlert.tryEmit("মাইক্রোফোনের অনুমতি দিন (Microphone permission needed)")
            return false
        }
        return try {
            stopLocalMedia()
            _isMicMuted.value = false
            _isVideoEnabled.value = true

            val aSource = factory.createAudioSource(MediaConstraints())
            val aTrack = factory.createAudioTrack("kavach_audio", aSource)
            aTrack.setEnabled(true)
            audioSource = aSource
            localAudioTrack = aTrack
            conn.addTrack(aTrack, listOf("kavach"))?.let { senders += it }

            if (video) {
                if (hasPermission(Manifest.permission.CAMERA)) startCamera(conn)
                else _latestAlert.tryEmit("ক্যামেরার অনুমতি নেই, শুধু অডিও চলবে (Camera permission missing)")
            }
            true
        } catch (e: Exception) {
            _latestAlert.tryEmit("মিডিয়া চালু করা যায়নি: ${e.message}")
            false
        }
    }

    // ---------------------------------------------------------------- automatic best camera quality
    private class VideoMode(val width: Int, val height: Int, val fps: Int)

    /** Largest picture (width*height) the OTHER phone told us it can play. Unknown = no limit. */
    @Volatile private var peerMaxPixels: Long = Long.MAX_VALUE

    /**
     * What THIS phone's hardware video decoder can play (4K / 1440p / 1080p / 720p).
     * Sent to the other phone so it does not send us a picture we cannot show.
     */
    private fun deviceMaxDecodePixels(): Long {
        val sizes = listOf(3840 to 2160, 2560 to 1440, 1920 to 1080, 1280 to 720)
        return try {
            val decoders = android.media.MediaCodecList(android.media.MediaCodecList.REGULAR_CODECS)
                .codecInfos.filter { !it.isEncoder }
            for ((w, h) in sizes) {
                val ok = decoders.any { info ->
                    listOf("video/avc", "video/x-vnd.on2.vp8").any { mime ->
                        info.supportedTypes.any { it.equals(mime, ignoreCase = true) } &&
                            try {
                                info.getCapabilitiesForType(mime).videoCapabilities?.isSizeSupported(w, h) == true
                            } catch (_: Exception) { false }
                    }
                }
                if (ok) return w.toLong() * h
            }
            1280L * 720
        } catch (_: Exception) {
            1920L * 1080
        }
    }

    /**
     * Looks at what THIS camera really supports and picks the best 16:9 mode
     * (up to MAX_VIDEO_PIXELS = 4K). Front and back camera are checked separately.
     */
    private fun pickBestVideoMode(enumerator: Camera2Enumerator, camName: String): VideoMode {
        val fallback = VideoMode(1280, 720, 30)
        val all = try {
            enumerator.getSupportedFormats(camName)
        } catch (_: Exception) {
            null
        }
        if (all.isNullOrEmpty()) return fallback

        val usable = all.filter {
            it.width.toLong() * it.height <= minOf(MAX_VIDEO_PIXELS, peerMaxPixels) && it.framerate.max >= 15_000
        }
        if (usable.isEmpty()) return fallback

        // prefer true 16:9 shapes (no stretched / cropped picture); otherwise take anything
        val wide = usable.filter { Math.abs(it.width * 9 - it.height * 16) <= it.width / 20 }
        val pool = if (wide.isNotEmpty()) wide else usable

        val best = pool.maxWithOrNull(
            compareBy({ it.width.toLong() * it.height }, { it.framerate.max })
        ) ?: return fallback

        val fps = minOf(60, best.framerate.max / 1000).coerceAtLeast(15)
        return VideoMode(best.width, best.height, fps)
    }

    /** Upper bitrate limit for the picked resolution. WebRTC still goes lower when the net is slow. */
    private fun maxBitrateFor(width: Int, height: Int): Int {
        val pixels = width.toLong() * height
        return when {
            pixels >= 3_000_000L * 2 -> 16_000_000   // ~4K
            pixels >= 3_500_000L -> 10_000_000        // ~1440p
            pixels >= 1_800_000L -> 6_000_000         // ~1080p
            pixels >= 900_000L -> 3_000_000           // ~720p
            else -> 1_500_000
        }
    }

    private fun applyVideoBitrate(width: Int, height: Int) {
        try {
            val sender = videoSender ?: return
            val params = sender.parameters
            if (params.encodings.isNotEmpty()) {
                params.encodings[0].maxBitrateBps = maxBitrateFor(width, height)
                sender.setParameters(params)
            }
        } catch (_: Exception) {
        }
    }

    private fun startCamera(conn: PeerConnection) {
        val enumerator = Camera2Enumerator(appCtx)
        val names = enumerator.deviceNames
        val wantFront = _isCameraFront.value
        val camName = names.firstOrNull { enumerator.isFrontFacing(it) == wantFront }
            ?: names.firstOrNull() ?: return
        val cap = enumerator.createCapturer(camName, null) ?: return
        val helper = SurfaceTextureHelper.create("KavachCapture", eglBase.eglBaseContext)
        val vSource = factory.createVideoSource(cap.isScreencast)
        cap.initialize(helper, appCtx, vSource.capturerObserver)

        val mode = pickBestVideoMode(enumerator, camName)
        lastCameraMode = mode
        cap.startCapture(mode.width, mode.height, mode.fps)

        val vTrack = factory.createVideoTrack("kavach_video", vSource)
        vTrack.setEnabled(true)
        capturer = cap
        surfaceHelper = helper
        videoSource = vSource
        val sender = conn.addTrack(vTrack, listOf("kavach"))
        if (sender != null) {
            senders += sender
            videoSender = sender
        }
        applyVideoBitrate(mode.width, mode.height)
        _localVideoTrack.value = vTrack
    }

    private fun stopLocalMedia() {
        cameraPausedForShare = false
        if (screenCapturer != null || _isScreenSharing.value) stopScreenShare(false, false)
        val oldVideoTrack = _localVideoTrack.value
        _localVideoTrack.value = null          // UI detaches its renderer first
        val oldAudioTrack = localAudioTrack
        val oldAudioSource = audioSource
        val oldVideoSource = videoSource
        val oldHelper = surfaceHelper
        val oldCapturer = capturer
        localAudioTrack = null; audioSource = null
        videoSource = null; surfaceHelper = null; capturer = null
        videoSender = null

        val conn = pc
        senders.forEach { s -> try { conn?.removeTrack(s) } catch (_: Exception) {} }
        senders.clear()
        try { oldCapturer?.stopCapture() } catch (_: Exception) {}
        try { oldAudioTrack?.setEnabled(false) } catch (_: Exception) {}
        try { oldVideoTrack?.setEnabled(false) } catch (_: Exception) {}

        if (oldAudioTrack != null || oldVideoTrack != null || oldCapturer != null) {
            scope.launch {
                delay(500) // let the UI release its renderer before native objects are disposed
                try { oldVideoTrack?.dispose() } catch (_: Exception) {}
                try { oldCapturer?.dispose() } catch (_: Exception) {}
                try { oldVideoSource?.dispose() } catch (_: Exception) {}
                try { oldHelper?.dispose() } catch (_: Exception) {}
                try { oldAudioTrack?.dispose() } catch (_: Exception) {}
                try { oldAudioSource?.dispose() } catch (_: Exception) {}
            }
        }
    }

    // ---------------------------------------------------------------- audio route
    // Rule: a connected headset (3.5 mm wired / USB / Bluetooth) ALWAYS wins. Without a headset a
    // video call starts on the loudspeaker and an audio call on the earpiece. The loudspeaker
    // button overrides this until a headset is plugged in or out.
    private val headsetTypes = setOf(
        AudioDeviceInfo.TYPE_WIRED_HEADSET,
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
        AudioDeviceInfo.TYPE_USB_HEADSET,
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,   // most Bluetooth earphones first show up as A2DP
        AudioDeviceInfo.TYPE_BLE_HEADSET
    )
    private var inCallAudio = false
    private var userSpeakerChoice: Boolean? = null      // null = automatic
    private var routeCallbackRegistered = false
    private val routeCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            userSpeakerChoice = null
            applyAudioRoute()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            userSpeakerChoice = null
            applyAudioRoute()
        }
    }

    private fun findHeadset(): AudioDeviceInfo? =
        audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { it.type in headsetTypes }

    @Suppress("DEPRECATION")
    private fun applyAudioRoute() {
        if (!inCallAudio) return
        try {
            val headset = findHeadset()
            val video = _callType.value == CallType.VIDEO
            val speaker = userSpeakerChoice ?: (headset == null && video)
            if (Build.VERSION.SDK_INT >= 31) {
                val devices = audioManager.availableCommunicationDevices
                val target = when {
                    speaker -> devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                    headset != null -> devices.firstOrNull { it.type in headsetTypes }
                    else -> devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE }
                }
                if (target != null) audioManager.setCommunicationDevice(target)
                else audioManager.clearCommunicationDevice()
            } else {
                if (!speaker && (headset?.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO || headset?.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)) {
                    audioManager.startBluetoothSco()
                    audioManager.isBluetoothScoOn = true
                } else {
                    try { audioManager.stopBluetoothSco() } catch (_: Exception) {}
                    audioManager.isBluetoothScoOn = false
                }
                audioManager.isSpeakerphoneOn = speaker
            }
            _isLoudspeaker.value = speaker
            // audio call held to the ear (no speaker, no headset): the screen switches off near the face
            setProximity(!video && !speaker && headset == null)
        } catch (_: Exception) {
        }
    }

    private var proximityLock: PowerManager.WakeLock? = null

    @Suppress("DEPRECATION")
    private fun setProximity(on: Boolean) {
        try {
            val pm = appCtx.getSystemService(Context.POWER_SERVICE) as PowerManager
            if (on) {
                if (!pm.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) return
                if (proximityLock == null) {
                    proximityLock = pm.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "Kavach:proximity")
                        .apply { setReferenceCounted(false) }
                }
                if (proximityLock?.isHeld != true) proximityLock?.acquire(4 * 60 * 60 * 1000L)
            } else if (proximityLock?.isHeld == true) {
                proximityLock?.release()
            }
        } catch (_: Exception) {
        }
    }

    private fun enterCallAudio(video: Boolean) {
        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
        _isSpeakerMuted.value = false
        remoteAudioTrack?.setEnabled(true)
        inCallAudio = true
        userSpeakerChoice = null
        if (!routeCallbackRegistered) {
            try {
                audioManager.registerAudioDeviceCallback(routeCallback, Handler(Looper.getMainLooper()))
                routeCallbackRegistered = true
            } catch (_: Exception) {}
        }
        applyAudioRoute()
    }

    @Suppress("DEPRECATION")
    private fun exitCallAudio() {
        setProximity(false)
        inCallAudio = false
        userSpeakerChoice = null
        if (routeCallbackRegistered) {
            try { audioManager.unregisterAudioDeviceCallback(routeCallback) } catch (_: Exception) {}
            routeCallbackRegistered = false
        }
        try {
            if (Build.VERSION.SDK_INT >= 31) {
                audioManager.clearCommunicationDevice()
            } else {
                try { audioManager.stopBluetoothSco() } catch (_: Exception) {}
                audioManager.isBluetoothScoOn = false
                audioManager.isSpeakerphoneOn = false
            }
            audioManager.mode = AudioManager.MODE_NORMAL
        } catch (_: Exception) {}
        _isLoudspeaker.value = false
        _isSpeakerMuted.value = false
    }

    private fun setLoud(on: Boolean) {
        userSpeakerChoice = on
        applyAudioRoute()
    }

    // ---------------------------------------------------------------- in-call toggles
    fun toggleMicMute() {
        val mute = !_isMicMuted.value
        _isMicMuted.value = mute
        localAudioTrack?.setEnabled(!mute)
    }

    /** Switches front <-> back camera and re-picks the best quality for the NEW camera. */
    fun toggleCameraDirection() {
        if (_isScreenSharing.value) return
        val cap = capturer ?: return
        cap.switchCamera(object : CameraVideoCapturer.CameraSwitchHandler {
            override fun onCameraSwitchDone(isFrontCamera: Boolean) {
                onMain {
                    _isCameraFront.value = isFrontCamera
                    try {
                        val enumerator = Camera2Enumerator(appCtx)
                        val camName = enumerator.deviceNames
                            .firstOrNull { enumerator.isFrontFacing(it) == isFrontCamera }
                        if (camName != null && capturer === cap) {
                            val mode = pickBestVideoMode(enumerator, camName)
                            lastCameraMode = mode
                            cap.changeCaptureFormat(mode.width, mode.height, mode.fps)
                            applyVideoBitrate(mode.width, mode.height)
                        }
                    } catch (_: Exception) {
                    }
                }
            }

            override fun onCameraSwitchError(errorDescription: String?) {}
        })
    }

    fun toggleVideoEnabled() {
        val on = !_isVideoEnabled.value
        _isVideoEnabled.value = on
        _localVideoTrack.value?.setEnabled(on)
    }

    /** Audio call: earpiece <-> loudspeaker. */
    fun toggleLoudspeaker() {
        setLoud(!_isLoudspeaker.value)
    }

    /** Video call: "speaker off" – silences the other person's voice on this phone. */
    fun toggleSpeakerMute() {
        val mute = !_isSpeakerMuted.value
        _isSpeakerMuted.value = mute
        remoteAudioTrack?.setEnabled(!mute)
    }

    fun toggleCallRecording(): Boolean {
        return if (callRecorder.isRecording.value) {
            callRecorder.stopRecording(_peerUsername.value)
            false
        } else {
            callRecorder.startRecording(_peerUsername.value)
            true
        }
    }

    // ================================================================ SCREEN SHARING
    private fun applyRawBitrate(bps: Int) {
        try {
            val sender = videoSender ?: return
            val params = sender.parameters
            if (params.encodings.isNotEmpty()) {
                params.encodings[0].maxBitrateBps = bps
                sender.setParameters(params)
            }
        } catch (_: Exception) {
        }
    }

    @Volatile private var cameraPausedForShare = false

    /** Camera OFF (paused = true) or back ON (false) because the OTHER phone shares its screen. */
    private fun setCameraPaused(paused: Boolean) {
        if (paused == cameraPausedForShare) return
        cameraPausedForShare = paused
        setCameraSending(!paused)
        try {
            val cap = capturer ?: return
            if (paused) {
                cap.stopCapture()
            } else {
                val mode = lastCameraMode
                if (mode != null) cap.startCapture(mode.width, mode.height, mode.fps)
            }
        } catch (_: Exception) {
        }
    }

    /** Starts / stops uploading our camera picture. Local preview is not affected. */
    private fun setCameraSending(on: Boolean) {
        try {
            val sender = videoSender ?: return
            val params = sender.parameters
            if (params.encodings.isNotEmpty()) {
                params.encodings[0].active = on
                sender.setParameters(params)
            }
        } catch (_: Exception) {
        }
    }

    /** Button "share screen": start (asks Android for permission) or stop. */
    fun requestScreenShare() {
        if (_callStatus.value != CallStatus.CONNECTED || _callType.value != CallType.VIDEO) return
        if (_isScreenSharing.value) {
            stopScreenShare(true, true)
            return
        }
        if (_remoteScreenSharing.value) return   // only one person shares at a time (button is hidden anyway)
        screenShareRequest.tryEmit(Unit)
    }

    /** Called by MainActivity after the person agreed in Android's own dialog. */
    fun onScreenCapturePermission(data: Intent) {
        projectionData = data
        ScreenShareService.onReady = { onMain { beginScreenCapture() } }
        ScreenShareService.start(appCtx)
    }

    private fun beginScreenCapture() {
        val data = projectionData
        val sender = videoSender
        if (data == null || sender == null || _callStatus.value != CallStatus.CONNECTED) {
            ScreenShareService.stop(appCtx)
            return
        }
        try {
            // 1) camera completely OFF while the screen is shared
            try { capturer?.stopCapture() } catch (_: Exception) {}

            // 2) separate "screen" video source. isScreencast = true tells WebRTC this is a screen:
            //    it keeps text sharp (no quality drop) and keeps sending even when the screen is still.
            val helper = SurfaceTextureHelper.create("KavachScreen", eglBase.eglBaseContext)
            val src = factory.createVideoSource(true)
            val dm = appCtx.resources.displayMetrics
            var w = dm.widthPixels
            var h = dm.heightPixels
            val scale = minOf(1f, SCREEN_SHARE_MAX_SIDE.toFloat() / maxOf(w, h))
            w = (w * scale).toInt() / 2 * 2
            h = (h * scale).toInt() / 2 * 2
            val sc = ScreenCapturerAndroid(data, object : MediaProjection.Callback() {
                override fun onStop() {
                    onMain { if (_isScreenSharing.value) stopScreenShare(true, true) }
                }
            })
            sc.initialize(helper, appCtx, src.capturerObserver)
            sc.startCapture(w, h, SCREEN_SHARE_FPS)
            val track = factory.createVideoTrack("kavach_screen", src)
            track.setEnabled(true)

            // 3) the picture that goes to the other phone is now the screen (no new negotiation needed)
            sender.setTrack(track, false)

            screenCapturer = sc
            screenSource = src
            screenHelper = helper
            screenTrack = track
            _isScreenSharing.value = true
            applyRawBitrate(SCREEN_SHARE_BITRATE)
            sendControl("SCREEN_SHARE") {
                put("on", true)
                put("w", w)
                put("h", h)
            }
        } catch (e: Exception) {
            _latestAlert.tryEmit("Screen sharing failed: ${e.message}")
            stopScreenShare(false, true)
        }
    }

    private fun stopScreenShare(notifyPeer: Boolean, restoreCamera: Boolean) {
        val sc = screenCapturer
        screenCapturer = null
        if (sc != null) {
            try { sc.stopCapture() } catch (_: Exception) {}
            try { sc.dispose() } catch (_: Exception) {}

            // give the sender its camera picture back (or nothing, if the call is ending)
            val connected = _callStatus.value == CallStatus.CONNECTED
            val camTrack = _localVideoTrack.value
            try {
                if (restoreCamera && connected && camTrack != null) videoSender?.setTrack(camTrack, false)
                else videoSender?.setTrack(null, false)
            } catch (_: Exception) {
            }
            if (restoreCamera && connected) {
                try {
                    val cap = capturer
                    val mode = lastCameraMode
                    if (cap != null && mode != null) {
                        cap.startCapture(mode.width, mode.height, mode.fps)
                        applyVideoBitrate(mode.width, mode.height)
                    }
                } catch (_: Exception) {
                }
            }
        }
        // free the screen video pieces (the sender does not use them any more)
        try { screenTrack?.dispose() } catch (_: Exception) {}
        try { screenSource?.dispose() } catch (_: Exception) {}
        try { screenHelper?.dispose() } catch (_: Exception) {}
        screenTrack = null
        screenSource = null
        screenHelper = null

        projectionData = null
        ScreenShareService.onReady = null
        ScreenShareService.stop(appCtx)
        if (_isScreenSharing.value) {
            _isScreenSharing.value = false
            if (notifyPeer) sendControl("SCREEN_SHARE") { put("on", false) }
        }
    }

    // ================================================================ DISCONNECT
    // Small switch on the Detections tab (default OFF). When ON, a manual Disconnect or a sensor
    // alarm on THIS phone sends BOTH phones back to the login screen. When OFF nothing forces
    // the other phone out (it just waits / re-pairs).
    private val _forceLogin = MutableStateFlow(
        appCtx.getSharedPreferences("kavach_prefs", Context.MODE_PRIVATE)
            .getBoolean("force_login_on_disconnect", false)
    )
    val forceLoginOnDisconnect: kotlinx.coroutines.flow.StateFlow<Boolean> = _forceLogin
    fun setForceLoginOnDisconnect(on: Boolean) {
        _forceLogin.value = on
        appCtx.getSharedPreferences("kavach_prefs", Context.MODE_PRIVATE)
            .edit().putBoolean("force_login_on_disconnect", on).apply()
    }

    fun disconnectSession(notifyPeer: Boolean = true) {
        active = false
        reconnectJob?.cancel()
        endCall()
        if (notifyPeer) sendControl("DISCONNECT") { put("force", _forceLogin.value) }
        teardownPeerConnection()
        signaling?.leave()
        signaling = null
        sensorsManager.stopSensors()
        _connectionStatus.value = P2pConnectionStatus.UNPAIRED_LOCKED
        _messages.value = emptyList()
        seenSent.clear()
        _missedCalls.value = emptyList()
        _netTrouble.value = false
        _peerTyping.value = false
        resumeType = null
        audioTonePlayer.playDisconnectTone()
    }

    // ================================================================ CHAT
    /** The other person is typing (called while the text box is not empty). */
    fun sendTyping(on: Boolean) {
        if (_connectionStatus.value == P2pConnectionStatus.PAIRED_UNLOCKED) sendControl("TYPING") { put("on", on) }
    }

    /** The Chat screen is open: tell the other phone that we have read his messages ("seen" ticks). */
    fun markSeen() {
        if (_connectionStatus.value != P2pConnectionStatus.PAIRED_UNLOCKED) return
        val ids = _messages.value
            .filter { it.sender != "me" && it.sender != "SYSTEM" && !it.isMedia && !it.deleted && it.id !in seenSent }
            .map { it.id }
        if (ids.isEmpty()) return
        seenSent.addAll(ids)
        sendControl("MSG_SEEN") { put("ids", org.json.JSONArray(ids)) }
    }

    /** Deletes one of MY messages on both phones. */
    fun deleteMessage(id: String) {
        val m = _messages.value.firstOrNull { it.id == id && it.sender == "me" } ?: return
        _messages.update { l -> l.map { if (it.id == id) it.copy(text = "", deleted = true, isMedia = false, mediaUri = null) else it } }
        sendControl("MSG_DELETE") { put("id", id) }
    }

    /** "Delete for me": removes a RECEIVED message only on this phone (the sender keeps it). */
    fun deleteMessageForMe(id: String) {
        _messages.update { l -> l.map { if (it.id == id) it.copy(text = "", deleted = true, isMedia = false, mediaUri = null) else it } }
    }

    /** Put (or remove, emoji = "") a reaction on any text message; both phones show it. */
    fun reactToMessage(id: String, emoji: String) {
        if (_connectionStatus.value != P2pConnectionStatus.PAIRED_UNLOCKED) return
        updateMessage(id) { it.copy(reaction = emoji) }
        sendControl("MSG_REACT") { put("id", id); put("emoji", emoji) }
    }

    fun sendTextMessage(text: String, replyTo: String = "") {
        if (text.isBlank() || _connectionStatus.value != P2pConnectionStatus.PAIRED_UNLOCKED) return
        val clean = text.trim()
        val mid = UUID.randomUUID().toString()
        if (sendControl("CHAT_MSG") { put("id", mid); put("text", clean); put("reply", replyTo) }) {
            _messages.update { it + ChatMessage(id = mid, sender = "me", text = clean, replyTo = replyTo) }
        } else {
            _latestAlert.tryEmit("মেসেজ পাঠানো যায়নি (Message not sent)")
        }
    }

    // ================================================================ FILES (real, chunked over DataChannel)
    /** Sends a photo/video/file (up to 1 GB) straight to the other phone in 16 KB chunks. */
    fun sendMediaFile(uri: Uri, mimeType: String, fileName: String, fileSize: Long) {
        if (_connectionStatus.value != P2pConnectionStatus.PAIRED_UNLOCKED) return
        val ch = dc ?: return

        var size = fileSize
        if (size <= 0) {
            size = try {
                appCtx.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: 0L
            } catch (_: Exception) { 0L }
        }
        if (size <= 0) {
            _latestAlert.tryEmit("ফাইলের সাইজ জানা যায়নি")
            return
        }
        if (size > MAX_FILE_BYTES) {
            _latestAlert.tryEmit("File exceeds 1 GB limit!")
            return
        }

        val msgId = UUID.randomUUID().toString()
        _messages.update {
            it + ChatMessage(
                id = msgId, sender = "me",
                text = "Sending: $fileName (${formatBytes(size)})",
                isMedia = true, mediaType = mimeType, mediaName = fileName,
                mediaSize = size, mediaUri = uri.toString(), transferProgress = 0f
            )
        }

        val total = size
        // Keep a private copy of what I send (picked files are content:// links that Android may stop
        // honouring), so that I can ALSO view / play / install / save my own sent file later.
        val keepCopy: File? = if (uri.scheme == "content") {
            val dir = File(appCtx.filesDir, "received").apply { mkdirs() }
            val safe = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            File(dir, "${System.currentTimeMillis()}_sent_$safe")
        } else null
        val sendJob = scope.launch(Dispatchers.IO) {
            var copyOut: FileOutputStream? = null
            try {
                val input = appCtx.contentResolver.openInputStream(uri) ?: throw IOException("cannot open file")
                copyOut = keepCopy?.let { FileOutputStream(it) }
                _activeTransferStatus.value = "Sending: $fileName"
                _activeTransferProgress.value = 0f
                sendControl("FILE_START") {
                    put("id", msgId); put("name", fileName); put("mime", mimeType); put("size", total)
                }
                val buffer = ByteArray(CHUNK_BYTES)
                var sent = 0L
                var lastPct = -1
                input.use { stream ->
                    while (true) {
                        val read = stream.read(buffer)
                        if (read <= 0) break
                        copyOut?.write(buffer, 0, read)
                        // back-pressure: don't flood the channel's send buffer
                        while (ch.bufferedAmount() > MAX_BUFFERED_BYTES) {
                            if (_connectionStatus.value != P2pConnectionStatus.PAIRED_UNLOCKED) throw IOException("connection lost")
                            delay(5)
                        }
                        if (!ch.send(DataChannel.Buffer(ByteBuffer.wrap(buffer, 0, read), true))) {
                            throw IOException("send failed")
                        }
                        sent += read
                        // real progress = what already left the phone (not just what was queued)
                        val onTheWay = try { ch.bufferedAmount() } catch (_: Exception) { 0L }
                        val delivered = (sent - onTheWay).coerceAtLeast(0L)
                        val pct = (delivered * 100 / total).toInt()
                        if (pct != lastPct) {
                            lastPct = pct
                            val p = (delivered.toFloat() / total).coerceIn(0f, 1f)
                            _activeTransferProgress.value = p
                            updateMessage(msgId) { it.copy(transferProgress = p) }
                        }
                    }
                }
                try { copyOut?.close() } catch (_: Exception) {}
                copyOut = null
                if (keepCopy != null && keepCopy.exists()) {
                    updateMessage(msgId) { it.copy(mediaUri = Uri.fromFile(keepCopy).toString()) }
                }
                sendControl("FILE_END") { put("id", msgId) }
                // everything is queued; now wait until the other phone confirms it has the whole file
                updateMessage(msgId) { it.copy(text = "Sending: $fileName (${formatBytes(total)})") }
                _activeTransferStatus.value = "Finishing: $fileName"
                withTimeoutOrNull(ACK_TIMEOUT_MS) { fileAcks.first { it == msgId } }
                updateMessage(msgId) { it.copy(transferProgress = 1f, text = "Sent: $fileName (${formatBytes(total)})") }
                _activeTransferStatus.value = "Transfer complete: $fileName"
                audioTonePlayer.playTone(950.0, 150)
                delay(1200)
            } catch (e: kotlinx.coroutines.CancellationException) {
                try { copyOut?.close() } catch (_: Exception) {}
                updateMessage(msgId) { it.copy(text = "Cancelled: $fileName", transferStatus = "CANCELLED") }
                sendControl("FILE_CANCEL") { put("id", msgId) }
                _activeTransferStatus.value = null
            } catch (e: Exception) {
                updateMessage(msgId) { it.copy(text = "Failed: $fileName", transferStatus = "FAILED") }
                _activeTransferStatus.value = "Transfer failed: ${e.message}"
                delay(2000)
            } finally {
                _activeTransferStatus.value = null
                _activeTransferProgress.value = null
            }
        }
        sendJobs[msgId] = sendJob
        sendJob.invokeOnCompletion { sendJobs.remove(msgId) }
    }

    /** X button: stops a running send (or a running receive) and tells the other phone. */
    fun cancelTransfer(id: String) {
        val j = sendJobs[id]
        if (j != null) {
            j.cancel()
            return
        }
        scope.launch(fileIo) {
            if (id == rxId) {
                closeRx()
                try { rxFile?.delete() } catch (_: Exception) {}
                rxId = null
                updateMessage(id) { it.copy(text = "Cancelled: ${it.mediaName}", transferStatus = "CANCELLED", mediaUri = null) }
                sendControl("FILE_CANCEL") { put("id", id) }
                _activeTransferStatus.value = null
                _activeTransferProgress.value = null
            }
        }
    }

    /** Retry button: starts the same file again from the beginning (also while it is still slow). */
    fun retryTransfer(id: String) {
        val m = _messages.value.firstOrNull { it.id == id && it.sender == "me" && it.isMedia } ?: return
        val uriStr = m.mediaUri ?: return
        val name = m.mediaName ?: "file"
        val mime = m.mediaType ?: "application/octet-stream"
        val size = m.mediaSize
        scope.launch {
            sendJobs[id]?.let {
                it.cancel()
                it.join()
            }
            _messages.update { l -> l.filterNot { it.id == id } }
            sendMediaFile(Uri.parse(uriStr), mime, name, size)
        }
    }

    // --- receiving side (always runs on the single ordered fileIo thread)
    private var rxId: String? = null
    private var rxOut: FileOutputStream? = null
    private var rxFile: File? = null
    private var rxSize = 0L
    private var rxGot = 0L
    private var rxName = ""
    private var rxLastPct = -1

    private fun handleFileControl(json: JSONObject) {
        try {
            when (json.optString("action")) {
                "FILE_START" -> {
                    closeRx()
                    val size = json.optLong("size", 0L)
                    if (size <= 0 || size > MAX_FILE_BYTES) return
                    val dir = File(appCtx.filesDir, "received").apply { mkdirs() }
                    val safe = json.optString("name", "file").replace(Regex("[^A-Za-z0-9._-]"), "_")
                    val file = File(dir, "${System.currentTimeMillis()}_$safe")
                    rxId = json.getString("id")
                    rxFile = file
                    rxOut = FileOutputStream(file)
                    rxSize = size; rxGot = 0L; rxLastPct = -1
                    rxName = json.optString("name", "file")
                    val mime = json.optString("mime", "application/octet-stream")
                    _messages.update {
                        it + ChatMessage(
                            id = rxId!!, sender = _peerUsername.value,
                            text = "Receiving: $rxName (${formatBytes(size)})",
                            isMedia = true, mediaType = mime, mediaName = rxName,
                            mediaSize = size, mediaUri = null, transferProgress = 0f
                        )
                    }
                    _activeTransferStatus.value = "Receiving: $rxName"
                    _activeTransferProgress.value = 0f
                    AppNotifier.newMessage(appCtx, _peerUsername.value, _callStatus.value != CallStatus.IDLE)
                }
                "FILE_CANCEL" -> {
                    val cid = json.optString("id")
                    if (cid == rxId) {
                        closeRx()
                        try { rxFile?.delete() } catch (_: Exception) {}
                        rxId = null
                        updateMessage(cid) { it.copy(text = "Cancelled: ${it.mediaName}", transferStatus = "CANCELLED", mediaUri = null) }
                        _activeTransferStatus.value = null
                        _activeTransferProgress.value = null
                    }
                }
                "FILE_ACK" -> {
                    fileAcks.tryEmit(json.optString("id"))
                }
                "FILE_END" -> {
                    val id = rxId
                    val file = rxFile
                    val complete = rxGot == rxSize
                    closeRx()
                    if (id != null && file != null) {
                        val uriStr = if (complete) Uri.fromFile(file).toString() else null
                        updateMessage(id) {
                            it.copy(
                                transferProgress = if (complete) 1f else it.transferProgress,
                                mediaUri = uriStr,
                                text = if (complete) "Received: ${it.mediaName} (${formatBytes(it.mediaSize)})"
                                else "Incomplete: ${it.mediaName}"
                            )
                        }
                        if (complete) {
                            audioTonePlayer.playTone(950.0, 150)
                            sendControl("FILE_ACK") { put("id", id) }
                        }
                    }
                    _activeTransferStatus.value = null
                    _activeTransferProgress.value = null
                }
            }
        } catch (_: Exception) {
            closeRx()
        }
    }

    private fun handleFileChunk(bytes: ByteArray) {
        val out = rxOut ?: return
        val id = rxId ?: return
        try {
            if (rxGot + bytes.size > rxSize) { closeRx(); return }   // more data than announced -> abort
            out.write(bytes)
            rxGot += bytes.size
            val pct = (rxGot * 100 / rxSize).toInt()
            if (pct != rxLastPct) {
                rxLastPct = pct
                val p = (rxGot.toFloat() / rxSize).coerceIn(0f, 1f)
                _activeTransferProgress.value = p
                updateMessage(id) { it.copy(transferProgress = p) }
            }
        } catch (_: Exception) {
            closeRx()
        }
    }

    private fun closeRx() {
        try { rxOut?.flush(); rxOut?.close() } catch (_: Exception) {}
        rxOut = null
    }

    private fun updateMessage(id: String, change: (ChatMessage) -> ChatMessage) {
        _messages.update { list -> list.map { if (it.id == id) change(it) else it } }
    }

    private fun addSystemMessage(text: String) {
        _messages.update { it + ChatMessage(sender = "SYSTEM", text = text) }
    }

    fun formatBytes(bytes: Long): String {
        return when {
            bytes >= 1024 * 1024 -> String.format("%.1f MB", bytes / (1024f * 1024f))
            bytes >= 1024 -> String.format("%.1f KB", bytes / 1024f)
            else -> "$bytes B"
        }
    }

    private open class SimpleSdpObserver : SdpObserver {
        override fun onCreateSuccess(sdp: SessionDescription?) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(error: String?) {}
        override fun onSetFailure(error: String?) {}
    }

    companion object {
        private const val MAX_FILE_BYTES = 1024L * 1024 * 1024
        // 64 KB per message (WebRTC allows up to 256 KB) = 4x fewer messages than before.
        private const val CHUNK_BYTES = 64 * 1024
        // How much may wait in the send queue. Bigger = the line is always full (faster), but chat /
        // call buttons have to wait behind it, so it is kept at 2 MB.
        private const val MAX_BUFFERED_BYTES = 2L * 1024 * 1024
        private const val ACK_TIMEOUT_MS = 120_000L

        // Screen sharing: longest side of the shared picture (pixels)
        private const val SCREEN_SHARE_MAX_SIDE = 1920
        private const val SCREEN_SHARE_FPS = 30
        private const val SCREEN_SHARE_BITRATE = 6_000_000

        // Highest camera mode the app will ever pick: 4K (3840 x 2160).
        // If a phone gets too hot / laggy at 4K, lower this to 1920L * 1080 (Full HD).
        private const val MAX_VIDEO_PIXELS = 3840L * 2160

        // Optional TURN relay. Leave blank to use direct (STUN) connections only.
        private const val TURN_URL = ""        // e.g. "turn:your-turn-host:3478"
        private const val TURN_USER = ""
        private const val TURN_PASS = ""
    }
}


