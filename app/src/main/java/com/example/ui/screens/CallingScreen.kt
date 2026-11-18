package com.example.ui.screens

import org.webrtc.EglBase
import org.webrtc.RendererCommon
import org.webrtc.SurfaceViewRenderer
import org.webrtc.VideoTrack
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.VoiceChat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.model.AppStrings
import com.example.model.UiText
import com.example.model.CallStatus
import com.example.model.CallType
import com.example.model.IndianLanguage
import com.example.model.P2pConnectionStatus
import com.example.service.P2pEngine
import com.example.ui.theme.DarkRed
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.NeonRed
import com.example.ui.theme.NeonRedBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@Composable
fun CallingScreen(
    p2pEngine: P2pEngine,
    currentLanguage: IndianLanguage
) {
    val connectionStatus by p2pEngine.connectionStatus.collectAsState()
    val callStatus by p2pEngine.callStatus.collectAsState()
    val callType by p2pEngine.callType.collectAsState()
    val isMicMuted by p2pEngine.isMicMuted.collectAsState()
    val isCameraFront by p2pEngine.isCameraFront.collectAsState()
    val isVideoEnabled by p2pEngine.isVideoEnabled.collectAsState()
    val isLoudspeaker by p2pEngine.isLoudspeaker.collectAsState()
    val isSpeakerMuted by p2pEngine.isSpeakerMuted.collectAsState()
    val localVideo by p2pEngine.localVideoTrack.collectAsState()
    val remoteVideo by p2pEngine.remoteVideoTrack.collectAsState()
    val callDuration by p2pEngine.callDurationSeconds.collectAsState()
    val peerName by p2pEngine.peerUsername.collectAsState()
    val carrierName by p2pEngine.carrierNetworkName.collectAsState()
    val isRecording by p2pEngine.callRecorder.isRecording.collectAsState()
    val recordings by p2pEngine.callRecorder.recordings.collectAsState()
    val playingId by p2pEngine.callRecorder.playingId.collectAsState()

    val isPaired = connectionStatus == P2pConnectionStatus.PAIRED_UNLOCKED

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF07070A))
            .padding(16.dp)
            .testTag("calling_screen_container")
    ) {
        when {
            // 1. In Active Audio or Video Call
            callStatus == CallStatus.CONNECTED -> {
                if (callType == CallType.VIDEO) {
                    ActiveVideoCallView(
                        peerName = peerName,
                        durationSeconds = callDuration,
                        isMicMuted = isMicMuted,
                        isCameraFront = isCameraFront,
                        isVideoEnabled = isVideoEnabled,
                        isSpeakerMuted = isSpeakerMuted,
                        localVideo = localVideo,
                        remoteVideo = remoteVideo,
                        eglContext = p2pEngine.eglBaseContext,
                        onToggleSpeakerMute = { p2pEngine.toggleSpeakerMute() },
                        onToggleMic = { p2pEngine.toggleMicMute() },
                        onSwitchCamera = { p2pEngine.toggleCameraDirection() },
                        onToggleVideo = { p2pEngine.toggleVideoEnabled() },
                        onEndCall = { p2pEngine.endCall() },
                        currentLanguage = currentLanguage
                    )
                } else {
                    ActiveAudioCallView(
                        peerName = peerName,
                        durationSeconds = callDuration,
                        isMicMuted = isMicMuted,
                        isRecording = isRecording,
                        isLoudspeaker = isLoudspeaker,
                        onToggleLoudspeaker = { p2pEngine.toggleLoudspeaker() },
                        onToggleMic = { p2pEngine.toggleMicMute() },
                        onToggleRecord = { p2pEngine.toggleCallRecording() },
                        onEndCall = { p2pEngine.endCall() },
                        currentLanguage = currentLanguage
                    )
                }
            }

            // 2. Ringing State (Outgoing or Incoming) with bouncing animation
            callStatus == CallStatus.RINGING_OUTGOING || callStatus == CallStatus.RINGING_INCOMING -> {
                BouncingRingingView(
                    peerName = peerName,
                    callType = callType,
                    isIncoming = callStatus == CallStatus.RINGING_INCOMING,
                    onAccept = { p2pEngine.acceptIncomingCall() },
                    onDecline = { p2pEngine.endCall() },
                    currentLanguage = currentLanguage
                )
            }

            // 3. Normal Calling Dashboard (Unlocked or Locked)
            else -> {
                CallingDashboardView(
                    isPaired = isPaired,
                    peerName = peerName,
                    carrierName = carrierName,
                    recordings = recordings,
                    playingId = playingId,
                    onStartAudioCall = { p2pEngine.startCall(CallType.AUDIO) },
                    onStartVideoCall = { p2pEngine.startCall(CallType.VIDEO) },
                    onPlayRecording = { p2pEngine.callRecorder.playRecording(it) },
                    onStopRecording = { p2pEngine.callRecorder.stopPlayback() },
                    currentLanguage = currentLanguage
                )
            }
        }
    }
}

/**
 * Normal Calling Dashboard
 */
@Composable
private fun CallingDashboardView(
    isPaired: Boolean,
    peerName: String,
    carrierName: String,
    recordings: List<com.example.model.CallRecordingItem>,
    playingId: String?,
    onStartAudioCall: () -> Unit,
    onStartVideoCall: () -> Unit,
    onPlayRecording: (com.example.model.CallRecordingItem) -> Unit,
    onStopRecording: () -> Unit,
    currentLanguage: IndianLanguage
) {
    val callIconTint = if (isPaired) EmeraldGreen else Color.Gray

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Status Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = if (isPaired) Color(0xFF051C12) else Color(0xFF140707),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (isPaired) EmeraldGreen.copy(alpha = 0.5f) else NeonRed.copy(alpha = 0.4f)
            )
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (isPaired) EmeraldGreen else NeonRed)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (isPaired) UiText.get(currentLanguage, "pairing_ok") else UiText.get(currentLanguage, "pairing_fail"),
                        color = if (isPaired) EmeraldGreen else NeonRedBright,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isPaired) "${UiText.get(currentLanguage, "paired_devices")} ${android.os.Build.MODEL} ↔ $peerName" else UiText.get(currentLanguage, "core_rule"),
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Audio Call Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (isPaired) EmeraldGreen.copy(alpha = 0.4f) else DarkSurfaceBorder
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(if (isPaired) Color(0xFF042B1A) else Color(0xFF1F1F26)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = "Audio Call Icon",
                            tint = callIconTint,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = AppStrings.get(currentLanguage, "audio_call"),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isPaired) Color.White else TextMuted
                        )
                        Text(
                            text = if (isPaired) UiText.get(currentLanguage, "voice_stream") else UiText.get(currentLanguage, "locked_link"),
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }
                }

                Button(
                    onClick = onStartAudioCall,
                    enabled = isPaired,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldGreen,
                        contentColor = Color.Black,
                        disabledContainerColor = Color(0xFF1E1E26),
                        disabledContentColor = Color.Gray
                    ),
                    modifier = Modifier.testTag("start_audio_call_btn")
                ) {
                    Icon(
                        imageVector = if (isPaired) Icons.Default.Call else Icons.Default.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = AppStrings.get(currentLanguage, "start_call"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // Video Call Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (isPaired) EmeraldGreen.copy(alpha = 0.4f) else DarkSurfaceBorder
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(if (isPaired) Color(0xFF042B1A) else Color(0xFF1F1F26)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = "Video Call Icon",
                            tint = callIconTint,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = AppStrings.get(currentLanguage, "video_call"),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isPaired) Color.White else TextMuted
                        )
                        Text(
                            text = if (isPaired) UiText.get(currentLanguage, "video_hd") else UiText.get(currentLanguage, "locked_link"),
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }
                }

                Button(
                    onClick = onStartVideoCall,
                    enabled = isPaired,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldGreen,
                        contentColor = Color.Black,
                        disabledContainerColor = Color(0xFF1E1E26),
                        disabledContentColor = Color.Gray
                    ),
                    modifier = Modifier.testTag("start_video_call_btn")
                ) {
                    Icon(
                        imageVector = if (isPaired) Icons.Default.Videocam else Icons.Default.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = AppStrings.get(currentLanguage, "start_call"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // Call Recordings Section
        if (recordings.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.FiberManualRecord,
                    contentDescription = null,
                    tint = NeonRed,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = AppStrings.get(currentLanguage, "recordings_title"),
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(recordings) { rec ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = DarkSurfaceElevated,
                        border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "${UiText.get(currentLanguage, "call_with")} ${rec.peerName}",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${UiText.get(currentLanguage, "duration")}: ${rec.durationSeconds}s",
                                    color = TextMuted,
                                    fontSize = 11.sp
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (playingId == rec.id) onStopRecording() else onPlayRecording(rec)
                                },
                                colors = IconButtonDefaults.iconButtonColors(
                                    containerColor = if (playingId == rec.id) NeonRed else EmeraldGreen
                                ),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = if (playingId == rec.id) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = "Play/Stop",
                                    tint = Color.Black,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Bouncing Calling Animation & Ringing Screen
 */
@Composable
private fun BouncingRingingView(
    peerName: String,
    callType: CallType,
    isIncoming: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    currentLanguage: IndianLanguage
) {
    val infiniteTransition = rememberInfiniteTransition(label = "bouncing_call")
    val bounceScale by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bounceScale"
    )
    val rippleScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rippleScale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("bouncing_ringing_view"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (isIncoming) UiText.get(currentLanguage, "incoming_call") else AppStrings.get(currentLanguage, "calling_peer"),
            color = EmeraldGreen,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp
        )

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = peerName,
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Text(
            text = if (callType == CallType.VIDEO) UiText.get(currentLanguage, "direct_video") else UiText.get(currentLanguage, "direct_audio"),
            color = TextMuted,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 4.dp)
        )

        Spacer(modifier = Modifier.height(48.dp))

        // Bouncing animated calling avatar with concentric ripple rings
        Box(contentAlignment = Alignment.Center) {
            // Ripple ring
            Box(
                modifier = Modifier
                    .size(160.dp)
                    .scale(rippleScale)
                    .clip(CircleShape)
                    .border(2.dp, EmeraldGreen.copy(alpha = (1.7f - rippleScale).coerceIn(0f, 0.8f)), CircleShape)
            )

            // Inner bouncing button/avatar
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .scale(bounceScale)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF00E676), Color(0xFF045831), Color(0xFF021B0F))
                        )
                    )
                    .border(3.dp, EmeraldGreen, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (callType == CallType.VIDEO) Icons.Default.Videocam else Icons.Default.Call,
                    contentDescription = "Calling Avatar",
                    tint = Color.White,
                    modifier = Modifier.size(54.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(60.dp))

        // Action Buttons: prominent RED disconnect button, or Green accept + Red decline if incoming
        if (isIncoming) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Red decline
                IconButton(
                    onClick = onDecline,
                    colors = IconButtonDefaults.iconButtonColors(containerColor = NeonRed),
                    modifier = Modifier
                        .size(64.dp)
                        .testTag("decline_call_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.CallEnd,
                        contentDescription = "Decline Call",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }

                // Green accept
                IconButton(
                    onClick = onAccept,
                    colors = IconButtonDefaults.iconButtonColors(containerColor = EmeraldGreen),
                    modifier = Modifier
                        .size(64.dp)
                        .testTag("accept_call_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Call,
                        contentDescription = "Accept Call",
                        tint = Color.Black,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        } else {
            // Outgoing: prominent Red Disconnect button
            IconButton(
                onClick = onDecline,
                colors = IconButtonDefaults.iconButtonColors(containerColor = NeonRed),
                modifier = Modifier
                    .size(68.dp)
                    .testTag("cancel_call_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.CallEnd,
                    contentDescription = "Disconnect Call",
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = AppStrings.get(currentLanguage, "end_call"),
                color = NeonRedBright,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Active Audio Call Screen
 */
@Composable
private fun ActiveAudioCallView(
    peerName: String,
    durationSeconds: Long,
    isMicMuted: Boolean,
    isRecording: Boolean,
    isLoudspeaker: Boolean,
    onToggleLoudspeaker: () -> Unit,
    onToggleMic: () -> Unit,
    onToggleRecord: () -> Unit,
    onEndCall: () -> Unit,
    currentLanguage: IndianLanguage
) {
    val durationFormatted = remember(durationSeconds) {
        val m = durationSeconds / 60
        val s = durationSeconds % 60
        String.format("%02d:%02d", m, s)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("active_audio_call_view"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Header
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 24.dp)
        ) {
            Text(
                text = AppStrings.get(currentLanguage, "call_connected"),
                color = EmeraldGreen,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = peerName,
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = durationFormatted,
                color = EmeraldGreen,
                fontSize = 18.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium
            )

            if (isRecording) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(Color(0xFF2E0909), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(NeonRedBright)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = AppStrings.get(currentLanguage, "recording_active"),
                        color = NeonRedBright,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Center visualizer icon
        Box(
            modifier = Modifier
                .size(130.dp)
                .clip(CircleShape)
                .background(Color(0xFF041E12))
                .border(2.dp, EmeraldGreen, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.VoiceChat,
                contentDescription = null,
                tint = EmeraldGreen,
                modifier = Modifier.size(60.dp)
            )
        }

        // Audio controls row + prominent red disconnect button
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 32.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Mic Mute toggle
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = onToggleMic,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = if (isMicMuted) NeonRed else DarkSurfaceElevated
                        ),
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("mic_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (isMicMuted) Icons.Default.MicOff else Icons.Default.Mic,
                            contentDescription = "Mute Mic",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isMicMuted) AppStrings.get(currentLanguage, "mic_unmute") else AppStrings.get(currentLanguage, "mic_mute"),
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }

                // Earpiece <-> Loudspeaker toggle
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = onToggleLoudspeaker,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = if (isLoudspeaker) EmeraldGreen else DarkSurfaceElevated
                        ),
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("loudspeaker_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (isLoudspeaker) Icons.Default.VolumeUp else Icons.Default.PhoneInTalk,
                            contentDescription = "Speaker",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isLoudspeaker) AppStrings.get(currentLanguage, "speaker_loud") else AppStrings.get(currentLanguage, "speaker_ear"),
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }

                // Call Recording toggle
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = onToggleRecord,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = if (isRecording) NeonRed else DarkSurfaceElevated
                        ),
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("call_record_toggle_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FiberManualRecord,
                            contentDescription = "Record Call",
                            tint = if (isRecording) Color.White else NeonRed,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isRecording) AppStrings.get(currentLanguage, "stop_record") else AppStrings.get(currentLanguage, "start_record"),
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Prominent RED button to disconnect
            Button(
                onClick = onEndCall,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = NeonRed),
                modifier = Modifier
                    .size(68.dp)
                    .testTag("disconnect_call_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.CallEnd,
                    contentDescription = "Disconnect Call",
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = AppStrings.get(currentLanguage, "end_call"),
                color = NeonRedBright,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Active Video Call View with Live CameraX & Side Controls
 */
@Composable
private fun ActiveVideoCallView(
    peerName: String,
    durationSeconds: Long,
    isMicMuted: Boolean,
    isCameraFront: Boolean,
    isVideoEnabled: Boolean,
    isSpeakerMuted: Boolean,
    localVideo: VideoTrack?,
    remoteVideo: VideoTrack?,
    eglContext: EglBase.Context,
    onToggleSpeakerMute: () -> Unit,
    onToggleMic: () -> Unit,
    onSwitchCamera: () -> Unit,
    onToggleVideo: () -> Unit,
    onEndCall: () -> Unit,
    currentLanguage: IndianLanguage
) {
    val durationFormatted = remember(durationSeconds) {
        val m = durationSeconds / 60
        val s = durationSeconds % 60
        String.format("%02d:%02d", m, s)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("active_video_call_view")
    ) {
        // Main view = the OTHER person's live video
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0F0F14)),
            contentAlignment = Alignment.Center
        ) {
            WebRtcVideoView(
                track = remoteVideo,
                eglContext = eglContext,
                mirror = false,
                overlay = false,
                modifier = Modifier.fillMaxSize()
            )
            if (remoteVideo == null) {
                Text(
                    text = AppStrings.get(currentLanguage, "waiting_video"),
                    color = TextMuted,
                    fontSize = 16.sp
                )
            }
        }

        // Small self-view (picture-in-picture)
        if (isVideoEnabled && localVideo != null) {
            WebRtcVideoView(
                track = localVideo,
                eglContext = eglContext,
                mirror = isCameraFront,
                overlay = true,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 64.dp, end = 12.dp)
                    .size(width = 100.dp, height = 140.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            )
        }

        // Top Status Header (Timer & Peer Name)
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp),
            shape = RoundedCornerShape(20.dp),
            color = Color.Black.copy(alpha = 0.65f),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(EmeraldGreen)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "$peerName • $durationFormatted",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Side-accessible options bar (Right Side)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp)
                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(28.dp))
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Switch front/back camera
            IconButton(
                onClick = onSwitchCamera,
                colors = IconButtonDefaults.iconButtonColors(containerColor = Color(0xFF222230)),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("switch_camera_side_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Cameraswitch,
                    contentDescription = "Switch Camera",
                    tint = EmeraldGreen,
                    modifier = Modifier.size(24.dp)
                )
            }

            // Mic mute/unmute
            IconButton(
                onClick = onToggleMic,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = if (isMicMuted) NeonRed else Color(0xFF222230)
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("mic_side_btn")
            ) {
                Icon(
                    imageVector = if (isMicMuted) Icons.Default.MicOff else Icons.Default.Mic,
                    contentDescription = "Mute Mic",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            // Speaker off (mutes the other person's voice on this phone)
            IconButton(
                onClick = onToggleSpeakerMute,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = if (isSpeakerMuted) NeonRed else Color(0xFF222230)
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("speaker_mute_side_btn")
            ) {
                Icon(
                    imageVector = if (isSpeakerMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                    contentDescription = "Speaker",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            // Video on/off toggle
            IconButton(
                onClick = onToggleVideo,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = if (!isVideoEnabled) NeonRed else Color(0xFF222230)
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("video_toggle_side_btn")
            ) {
                Icon(
                    imageVector = if (isVideoEnabled) Icons.Default.Videocam else Icons.Default.VideocamOff,
                    contentDescription = "Toggle Video",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // Bottom Prominent RED Disconnect Button
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(
                onClick = onEndCall,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = NeonRed),
                modifier = Modifier
                    .size(68.dp)
                    .testTag("end_video_call_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.CallEnd,
                    contentDescription = "End Call",
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = AppStrings.get(currentLanguage, "end_call"),
                color = NeonRedBright,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Renders a WebRTC video track (remote or local) with hardware-accelerated SurfaceViewRenderer.
 */
@Composable
fun WebRtcVideoView(
    track: VideoTrack?,
    eglContext: EglBase.Context,
    mirror: Boolean,
    overlay: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val renderer = remember {
        SurfaceViewRenderer(context).apply {
            setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
            setEnableHardwareScaler(true)
            if (overlay) setZOrderMediaOverlay(true)
        }
    }

    // init first, release last (effects are disposed in reverse order)
    DisposableEffect(renderer) {
        renderer.init(eglContext, null)
        onDispose { try { renderer.release() } catch (_: Exception) {} }
    }
    DisposableEffect(renderer, track) {
        track?.let { try { it.addSink(renderer) } catch (_: Exception) {} }
        onDispose { track?.let { try { it.removeSink(renderer) } catch (_: Exception) {} } }
    }

    AndroidView(
        factory = { renderer },
        update = { it.setMirror(mirror) },
        modifier = modifier
    )
}
