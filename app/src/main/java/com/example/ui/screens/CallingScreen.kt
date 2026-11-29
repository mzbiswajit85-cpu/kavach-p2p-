package com.example.ui.screens

import com.example.model.ExtraText

import org.webrtc.EglBase
import org.webrtc.EglRenderer
import org.webrtc.GlRectDrawer
import org.webrtc.VideoFrame
import org.webrtc.VideoSink
import org.webrtc.RendererCommon
import org.webrtc.SurfaceViewRenderer
import org.webrtc.VideoTrack
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.ui.draw.shadow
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import com.example.service.VoiceMode
import com.example.service.VoiceText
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
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.filled.ScreenShare
import androidx.compose.material.icons.filled.StopScreenShare
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import com.example.model.AppStrings
import com.example.model.UiText
import com.example.model.CallStatus
import com.example.model.CallType
import com.example.model.IndianLanguage
import com.example.model.P2pConnectionStatus
import com.example.service.P2pEngine
import com.example.ui.theme.ToneLavender
import com.example.ui.theme.ToneCyan
import com.example.ui.theme.DkBackground
import com.example.ui.theme.DkSurface
import com.example.ui.theme.DkElevated
import com.example.ui.theme.DkBorder
import com.example.ui.theme.DkRed
import com.example.ui.theme.DkRedBright
import com.example.ui.theme.DkGreen
import com.example.ui.theme.DkTextSecondary
import com.example.ui.theme.DkTextMuted
import com.example.ui.theme.BlackBackground
import com.example.ui.theme.TextPrimary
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
    val isScreenSharing by p2pEngine.isScreenSharing.collectAsState()
    val myVoice by p2pEngine.myVoice.collectAsState()
    val theirVoice by p2pEngine.theirVoice.collectAsState()
    val remoteSharing by p2pEngine.remoteScreenSharing.collectAsState()

    val isPaired = connectionStatus == P2pConnectionStatus.PAIRED_UNLOCKED
    val fullScreenVideo = callStatus == CallStatus.CONNECTED && callType == CallType.VIDEO

    // full-screen video is dark: light status-bar icons there, dark icons on the light pages
    val sbView = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.DisposableEffect(fullScreenVideo) {
        val w = (sbView.context as? android.app.Activity)?.window
        if (w != null) androidx.core.view.WindowCompat.getInsetsController(w, sbView).isAppearanceLightStatusBars = true
        onDispose {
            if (w != null) androidx.core.view.WindowCompat.getInsetsController(w, sbView).isAppearanceLightStatusBars = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (fullScreenVideo) Color(0xFFE9ECF5) else Color.Transparent)
            .padding(if (fullScreenVideo) 0.dp else 16.dp)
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
                        isScreenSharing = isScreenSharing,
                        remoteSharing = remoteSharing,
                        localVideo = localVideo,
                        remoteVideo = remoteVideo,
                        eglContext = p2pEngine.eglBaseContext,
                        onToggleSpeakerMute = { p2pEngine.toggleSpeakerMute() },
                        onToggleMic = { p2pEngine.toggleMicMute() },
                        onSwitchCamera = { p2pEngine.toggleCameraDirection() },
                        onToggleVideo = { p2pEngine.toggleVideoEnabled() },
                        onToggleScreenShare = { p2pEngine.requestScreenShare() },
                        myVoice = myVoice,
                        theirVoice = theirVoice,
                        onSetMyVoice = { p2pEngine.setMyVoice(it) },
                        onSetTheirVoice = { p2pEngine.setTheirVoice(it) },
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
                        myVoice = myVoice,
                        theirVoice = theirVoice,
                        onSetMyVoice = { p2pEngine.setMyVoice(it) },
                        onSetTheirVoice = { p2pEngine.setTheirVoice(it) },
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
            color = if (isPaired) Color(0xFFD9FBE8) else Color(0xFFFEECEC),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (isPaired) Color(0xFFA7ECCB) else Color(0xFFFBC4C4)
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
                        .background(if (isPaired) Color(0xFF0FA968) else NeonRed)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (isPaired) UiText.get(currentLanguage, "pairing_ok") else UiText.get(currentLanguage, "pairing_fail"),
                        color = if (isPaired) Color(0xFF0A6E44) else NeonRedBright,
                        fontSize = 15.sp,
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

        CallActionCard(
            icon = Icons.Default.Call,
            iconBg = Color(0xFFE7F0FF),
            iconTint = Color(0xFF015FFC),
            title = AppStrings.get(currentLanguage, "audio_call"),
            subtitle = if (isPaired) UiText.get(currentLanguage, "voice_stream") else UiText.get(currentLanguage, "locked_link"),
            buttonText = AppStrings.get(currentLanguage, "start_call"),
            enabled = isPaired,
            tag = "start_audio_call_btn",
            onClick = onStartAudioCall
        )

        CallActionCard(
            icon = Icons.Default.Videocam,
            iconBg = Color(0xFFF1E8FF),
            iconTint = Color(0xFF8B22FC),
            title = AppStrings.get(currentLanguage, "video_call"),
            subtitle = if (isPaired) UiText.get(currentLanguage, "video_hd") else UiText.get(currentLanguage, "locked_link"),
            buttonText = AppStrings.get(currentLanguage, "start_call"),
            enabled = isPaired,
            tag = "start_video_call_btn",
            onClick = onStartVideoCall
        )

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
                    color = TextPrimary,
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
                                    color = TextPrimary,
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
                                    tint = Color.White,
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

/** One big white call card: round icon, divider, title + subtitle, blue-violet Start Call pill. */
@Composable
private fun CallActionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    buttonText: String,
    enabled: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFDCE6FC)),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(66.dp).clip(CircleShape).background(iconBg.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier.size(54.dp).clip(CircleShape).background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = title, tint = if (enabled) iconTint else TextMuted, modifier = Modifier.size(26.dp))
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Box(modifier = Modifier.width(1.dp).height(42.dp).background(Color(0xFFDCE6FC)))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = if (enabled) TextPrimary else TextMuted)
                Text(text = subtitle, fontSize = 12.sp, color = TextSecondary)
            }
            Spacer(modifier = Modifier.width(8.dp))
            com.example.ui.components.KavachGradientPill(
                text = buttonText,
                icon = if (enabled) icon else Icons.Default.Lock,
                onClick = onClick,
                enabled = enabled,
                modifier = Modifier.testTag(tag)
            )
        }
    }
}

/**
 * Bouncing Calling Animation & Ringing Screen
 */
@Composable
internal fun BouncingRingingView(
    peerName: String,
    callType: CallType,
    isIncoming: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    currentLanguage: IndianLanguage,
    isLocked: Boolean = false,
    onUnlock: () -> Unit = {}
) {
    val bn = currentLanguage == IndianLanguage.BENGALI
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
            color = TextPrimary,
            fontSize = 30.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Spacer(modifier = Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(50),
            color = Color.White,
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFDCE6FC)),
            shadowElevation = 3.dp
        ) {
            Text(
                text = peerName,
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp)
            )
        }

        Text(
            text = if (callType == CallType.VIDEO) UiText.get(currentLanguage, "direct_video") else UiText.get(currentLanguage, "direct_audio"),
            color = DkTextMuted,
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
                    .border(2.dp, DkGreen.copy(alpha = (1.7f - rippleScale).coerceIn(0f, 0.8f)), CircleShape)
            )

            // Inner bouncing glowing orb (your picture), with the same icon fallback
            com.example.ui.components.KavachOrb(
                drawableName = if (callType == CallType.VIDEO) "user_incoming_video_orb" else "user_audio_orb_clean",
                fallbackIcon = if (callType == CallType.VIDEO) Icons.Default.Videocam else Icons.Default.Call,
                size = 150.dp,
                modifier = Modifier.scale(bounceScale)
            )
        }

        Spacer(modifier = Modifier.height(60.dp))

        // Action Buttons: prominent RED disconnect button, or Green accept + Red decline if incoming
        if (isIncoming && isLocked) {
            // PHONE IS LOCKED: the call can only be ended from here. To answer, unlock the phone first.
            Text(
                text = ExtraText.get(currentLanguage, "unlock_to_answer"),
                color = DkTextMuted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDecline,
                    colors = IconButtonDefaults.iconButtonColors(containerColor = DkRed),
                    modifier = Modifier
                        .size(64.dp)
                        .testTag("decline_call_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.CallEnd,
                        contentDescription = "End Call",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
                IconButton(
                    onClick = onUnlock,
                    colors = IconButtonDefaults.iconButtonColors(containerColor = DkElevated),
                    modifier = Modifier
                        .size(64.dp)
                        .border(2.dp, DkGreen, CircleShape)
                        .testTag("unlock_to_answer_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Unlock",
                        tint = DkGreen,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        } else if (isIncoming) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Red decline
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = onDecline,
                        colors = IconButtonDefaults.iconButtonColors(containerColor = DkRed),
                        modifier = Modifier
                            .size(76.dp)
                            .shadow(8.dp, CircleShape)
                            .testTag("decline_call_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CallEnd,
                            contentDescription = "Decline Call",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = ExtraText.get(currentLanguage, "decline"),
                        color = DkRed,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Green accept
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = onAccept,
                        colors = IconButtonDefaults.iconButtonColors(containerColor = DkGreen),
                        modifier = Modifier
                            .size(76.dp)
                            .shadow(8.dp, CircleShape)
                            .testTag("accept_call_btn")
                    ) {
                        Icon(
                            imageVector = if (callType == CallType.VIDEO) Icons.Default.Videocam else Icons.Default.Call,
                            contentDescription = "Accept Call",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = ExtraText.get(currentLanguage, "accept"),
                        color = DkGreen,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            // Outgoing: prominent Red Disconnect button
            IconButton(
                onClick = onDecline,
                colors = IconButtonDefaults.iconButtonColors(containerColor = DkRed),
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
                color = DkRedBright,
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
    myVoice: VoiceMode,
    theirVoice: VoiceMode,
    onSetMyVoice: (VoiceMode) -> Unit,
    onSetTheirVoice: (VoiceMode) -> Unit,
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
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFFD9FBE8),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFA7ECCB))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(DkGreen)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = AppStrings.get(currentLanguage, "call_connected"),
                        color = Color(0xFF0A6E44),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = peerName,
                color = TextPrimary,
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = durationFormatted,
                color = DkGreen,
                fontSize = 22.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )

            if (isRecording) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(Color(0xFFFDECEC), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(DkRedBright)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = AppStrings.get(currentLanguage, "recording_active"),
                        color = DkRedBright,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Center glowing orb
        com.example.ui.components.KavachOrb(
            drawableName = "user_audio_orb_clean",
            fallbackIcon = Icons.Default.VoiceChat,
            size = 190.dp
        )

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
                            containerColor = if (isMicMuted) DkRed else Color.White
                        ),
                        modifier = Modifier
                            .size(60.dp)
                            .shadow(4.dp, CircleShape)
                            .border(1.dp, Color(0xFFDCE6FC), CircleShape)
                            .testTag("mic_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (isMicMuted) Icons.Default.MicOff else Icons.Default.Mic,
                            contentDescription = "Mute Mic",
                            tint = if (isMicMuted) Color.White else TextPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isMicMuted) AppStrings.get(currentLanguage, "mic_unmute") else AppStrings.get(currentLanguage, "mic_mute"),
                        color = DkTextSecondary,
                        fontSize = 11.sp
                    )
                }

                // Earpiece <-> Loudspeaker toggle
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = onToggleLoudspeaker,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = if (isLoudspeaker) DkGreen else Color.White
                        ),
                        modifier = Modifier
                            .size(60.dp)
                            .shadow(4.dp, CircleShape)
                            .border(1.dp, Color(0xFFDCE6FC), CircleShape)
                            .testTag("loudspeaker_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (isLoudspeaker) Icons.Default.VolumeUp else Icons.Default.PhoneInTalk,
                            contentDescription = "Speaker",
                            tint = if (isLoudspeaker) Color.White else TextPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isLoudspeaker) AppStrings.get(currentLanguage, "speaker_loud") else AppStrings.get(currentLanguage, "speaker_ear"),
                        color = DkTextSecondary,
                        fontSize = 11.sp
                    )
                }

                // Call Recording toggle
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = onToggleRecord,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = if (isRecording) DkRed else Color.White
                        ),
                        modifier = Modifier
                            .size(60.dp)
                            .shadow(4.dp, CircleShape)
                            .border(1.dp, Color(0xFFDCE6FC), CircleShape)
                            .testTag("call_record_toggle_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FiberManualRecord,
                            contentDescription = "Record Call",
                            tint = if (isRecording) Color.White else DkRed,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isRecording) AppStrings.get(currentLanguage, "stop_record") else AppStrings.get(currentLanguage, "start_record"),
                        color = DkTextSecondary,
                        fontSize = 11.sp
                    )
                }

                // Voice changer
                var voiceMenuOpen by remember { mutableStateOf(false) }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    VoiceChangerButton(
                        lang = currentLanguage,
                        myVoice = myVoice,
                        theirVoice = theirVoice,
                        expanded = voiceMenuOpen,
                        onExpandedChange = { voiceMenuOpen = it },
                        onSetMyVoice = onSetMyVoice,
                        onSetTheirVoice = onSetTheirVoice,
                        idleColor = Color.White,
                        size = 60.dp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = VoiceText.button(currentLanguage),
                        color = DkTextSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Prominent RED button to disconnect
            Button(
                onClick = onEndCall,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = DkRed),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                modifier = Modifier
                    .size(84.dp)
                    .shadow(10.dp, CircleShape)
                    .testTag("disconnect_call_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.CallEnd,
                    contentDescription = "Disconnect Call",
                    tint = Color.White,
                    modifier = Modifier.size(40.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = AppStrings.get(currentLanguage, "end_call"),
                color = Color(0xFFDC2626),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .background(Color(0xFFFDE8EE), RoundedCornerShape(50))
                    .padding(horizontal = 18.dp, vertical = 6.dp)
            )
        }
    }
}

/**
 * Full-screen video call.
 *  - buttons appear on touch and hide again after a few seconds
 *  - small picture-in-picture view: drag it anywhere, tap it to swap with the big picture
 *  - screen sharing like WhatsApp: the sharer's camera is replaced by the screen, the viewer sees
 *    the shared screen big and his own camera small, the sharer sees "You are sharing your screen"
 *    and the viewer's camera small. Microphone keeps working, so they guide each other by voice.
 */
@Composable
private fun ActiveVideoCallView(
    peerName: String,
    durationSeconds: Long,
    isMicMuted: Boolean,
    isCameraFront: Boolean,
    isVideoEnabled: Boolean,
    isSpeakerMuted: Boolean,
    isScreenSharing: Boolean,
    remoteSharing: Boolean,
    localVideo: VideoTrack?,
    remoteVideo: VideoTrack?,
    eglContext: EglBase.Context,
    onToggleSpeakerMute: () -> Unit,
    onToggleMic: () -> Unit,
    onSwitchCamera: () -> Unit,
    onToggleVideo: () -> Unit,
    onToggleScreenShare: () -> Unit,
    myVoice: VoiceMode,
    theirVoice: VoiceMode,
    onSetMyVoice: (VoiceMode) -> Unit,
    onSetTheirVoice: (VoiceMode) -> Unit,
    onEndCall: () -> Unit,
    currentLanguage: IndianLanguage
) {
    val context = LocalContext.current
    val view = LocalView.current
    val durationFormatted = remember(durationSeconds) {
        val m = durationSeconds / 60
        val s = durationSeconds % 60
        String.format("%02d:%02d", m, s)
    }

    // real full screen + keep the screen awake (only this window, phone settings are not touched)
    DisposableEffect(Unit) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        view.keepScreenOn = true
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            view.keepScreenOn = false
        }
    }

    var swapped by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var pipPos by remember { mutableStateOf<Offset?>(null) }

    var voiceMenuOpen by remember { mutableStateOf(false) }
    var moreOpen by remember { mutableStateOf(false) }
    LaunchedEffect(controlsVisible, interactionTick, voiceMenuOpen, moreOpen) {
        if (controlsVisible && !voiceMenuOpen && !moreOpen) {
            delay(4000)
            controlsVisible = false
        }
    }

    // While WE share our screen: nothing extra is drawn (no text, no tile, no overlay) and our own
    // screen is not shown back to us. Buttons appear only when the screen is tapped.
    // While the OTHER person shares: big = his screen only (fitted, nothing cut off). Our camera is
    // switched off meanwhile, so there is no small picture either.
    val mainTrack = when {
        isScreenSharing -> null
        remoteSharing -> remoteVideo
        swapped -> localVideo
        else -> remoteVideo
    }
    val pipTrack = when {
        isScreenSharing -> null   // the other person's camera is not sent while we share
        remoteSharing -> null     // our camera is off while the other person shares
        swapped -> remoteVideo
        else -> localVideo
    }
    val mainFit = remoteSharing && !isScreenSharing
    val pipFit = false
    val localMirror = isCameraFront

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFE9ECF5))
            .testTag("active_video_call_view")
    ) {
        val density = LocalDensity.current
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }
        val pipWPx = with(density) { 120.dp.toPx() }
        val pipHPx = with(density) { 168.dp.toPx() }
        val marginPx = with(density) { 12.dp.toPx() }
        val topPx = with(density) { 150.dp.toPx() }
        val defaultPip = Offset(wPx - pipWPx - marginPx, topPx)
        val currentPip = pipPos ?: defaultPip

        // ---- big picture
        WebRtcVideoView(
            track = mainTrack,
            eglContext = eglContext,
            mirror = swapped && localMirror,
            overlay = false,
            fit = mainFit,
            modifier = Modifier.fillMaxSize()
        )
        if (!isScreenSharing && mainTrack == null) {
            Text(
                text = AppStrings.get(currentLanguage, "waiting_video"),
                color = DkTextMuted,
                fontSize = 16.sp,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // ---- tap anywhere = show / hide the buttons
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(onTap = {
                        controlsVisible = !controlsVisible
                        interactionTick++
                    })
                }
        )

        // ---- small picture-in-picture: drag anywhere, tap = swap
        if (pipTrack != null && !com.example.service.AppState.inPip) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(currentPip.x.roundToInt(), currentPip.y.roundToInt()) }
                    .size(width = 120.dp, height = 168.dp)
            ) {
                RoundedWebRtcVideoView(
                    track = pipTrack,
                    eglContext = eglContext,
                    mirror = !swapped && localMirror,
                    cornerRadiusDp = 8f,
                    modifier = Modifier.fillMaxSize()
                )
                // white border drawn on top of the (already rounded) video
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(1.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(onTap = {
                                swapped = !swapped
                                interactionTick++
                            })
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                val cur = pipPos ?: defaultPip
                                pipPos = Offset(
                                    (cur.x + drag.x).coerceIn(0f, wPx - pipWPx),
                                    (cur.y + drag.y).coerceIn(0f, hPx - pipHPx)
                                )
                            }
                        }
                )
            }
        }

        // ---- auto-hiding top bar + buttons
        AnimatedVisibility(
            visible = controlsVisible && !com.example.service.AppState.inPip,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val bn = currentLanguage == IndianLanguage.BENGALI
                val cfg = androidx.compose.ui.platform.LocalConfiguration.current
                val compact = cfg.screenWidthDp < 390 || cfg.screenHeightDp < 720
                val btnBlue = Color(0xE61E40D8)
                val glass = Color(0xB818223D)
                val glassLine = Color(0x55FFFFFF)

                // ---- bottom wave picture (optional PNG)
                val waveVid = com.example.ui.components.rememberDrawableId("user_video_wave_clean")
                if (waveVid != 0) {
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(id = waveVid),
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.FillWidth,
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    )
                }

                // ---- top header: shield + Kavach P2P + Connected
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                        .background(Color.White.copy(alpha = 0.82f))
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    com.example.ui.components.KavachShieldBadge(sizeDp = 48)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = androidx.compose.ui.text.buildAnnotatedString {
                                withStyle(SpanStyle(color = com.example.ui.components.KNavy)) { append("Kavach ") }
                                withStyle(SpanStyle(color = com.example.ui.components.KBrandViolet)) { append("P2P") }
                            },
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(DkGreen))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = ExtraText.get(currentLanguage, "connected"),
                                color = Color(0xFF0A8F4E),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // ---- name + timer pill under the header
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 84.dp),
                    shape = RoundedCornerShape(50),
                    color = glass,
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0x886D8CFF))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = null,
                            tint = Color(0xFF22E07A),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "$peerName  •  $durationFormatted",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // ---- bottom: glass control bar (left) + More panel (right) and End Call
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(30.dp))
                            .background(glass)
                            .border(1.2.dp, Color(0x886D8CFF), RoundedCornerShape(30.dp))
                            .padding(horizontal = 6.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            GlassAction(
                                modifier = Modifier.weight(1f),
                                compact = compact,
                                icon = if (isVideoEnabled) Icons.Default.Videocam else Icons.Default.VideocamOff,
                                label = ExtraText.get(currentLanguage, "camera_toggle"),
                                tag = "video_toggle_side_btn",
                                active = !isVideoEnabled,
                                activeColor = DkRed
                            ) { onToggleVideo(); interactionTick++ }

                            GlassAction(
                                modifier = Modifier.weight(1f),
                                compact = compact,
                                icon = Icons.Default.Cameraswitch,
                                label = ExtraText.get(currentLanguage, "switch_camera"),
                                tag = "switch_camera_side_btn"
                            ) { onSwitchCamera(); interactionTick++ }

                            GlassAction(
                                modifier = Modifier.weight(1f),
                                compact = compact,
                                icon = if (isSpeakerMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                label = ExtraText.get(currentLanguage, "speaker_toggle"),
                                tag = "speaker_mute_side_btn",
                                active = isSpeakerMuted,
                                activeColor = DkRed
                            ) { onToggleSpeakerMute(); interactionTick++ }

                            GlassAction(
                                modifier = Modifier.weight(1f),
                                compact = compact,
                                icon = if (isMicMuted) Icons.Default.MicOff else Icons.Default.Mic,
                                label = if (isMicMuted) AppStrings.get(currentLanguage, "mic_unmute") else AppStrings.get(currentLanguage, "mic_mute"),
                                tag = "mic_side_btn",
                                active = isMicMuted,
                                activeColor = DkRed
                            ) { onToggleMic(); interactionTick++ }
                        }

                        // vertical divider
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .width(1.dp)
                                .height(104.dp)
                                .background(Color(0x44FFFFFF))
                        )

                        // "More" panel: Screen Share + Voice Changer
                        Column(
                            modifier = Modifier.width(if (compact) 92.dp else 112.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(Color(0xFF1E6BFF), Color(0xFF6B2BFF))))
                                    .clickable { moreOpen = !moreOpen; interactionTick++ }
                                    .testTag("video_more_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.MoreHoriz, contentDescription = "More", tint = Color.White, modifier = Modifier.size(26.dp))
                            }
                            Text(
                                text = ExtraText.get(currentLanguage, "more"),
                                color = Color.White,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 3.dp, bottom = 4.dp)
                            )
                            // tap "More" to show / hide Screen Share + Voice Changer
                            if (moreOpen) {
                            if (!remoteSharing) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onToggleScreenShare(); interactionTick++ }
                                        .testTag("screen_share_btn")
                                        .padding(vertical = 4.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isScreenSharing) Icons.Default.StopScreenShare else Icons.Default.ScreenShare,
                                        contentDescription = "Share Screen",
                                        tint = if (isScreenSharing) Color(0xFF22E07A) else Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = ExtraText.get(currentLanguage, "screen_share"),
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        lineHeight = 13.sp
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { voiceMenuOpen = true; interactionTick++ }
                                    .padding(vertical = 2.dp, horizontal = 0.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                VoiceChangerButton(
                                    lang = currentLanguage,
                                    myVoice = myVoice,
                                    theirVoice = theirVoice,
                                    expanded = voiceMenuOpen,
                                    onExpandedChange = { voiceMenuOpen = it; interactionTick++ },
                                    onSetMyVoice = onSetMyVoice,
                                    onSetTheirVoice = onSetTheirVoice,
                                    idleColor = Color.Transparent,
                                    size = 32.dp,
                                    iconTint = Color.White
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = VoiceText.button(currentLanguage),
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    lineHeight = 13.sp
                                )
                            }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // big red End Call with soft red glow
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(if (compact) 92.dp else 112.dp)
                                .clip(CircleShape)
                                .background(Brush.radialGradient(listOf(Color(0x66FF2D2D), Color.Transparent)))
                        )
                        VideoCallButton(
                            icon = Icons.Default.CallEnd,
                            description = "End Call",
                            containerColor = Color(0xFFEF1F1F),
                            iconTint = Color.White,
                            tag = "end_video_call_btn",
                            size = if (compact) 68.dp else 80.dp
                        ) { onEndCall() }
                    }
                    Text(
                        text = AppStrings.get(currentLanguage, "end_call"),
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Voice changer button (sits in the same row as mic / speaker / record).
 * Tap -> menu: "my voice" (what the other person hears) and "their voice" (what I hear).
 */
@Composable
private fun VoiceChangerButton(
    lang: IndianLanguage,
    myVoice: VoiceMode,
    theirVoice: VoiceMode,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSetMyVoice: (VoiceMode) -> Unit,
    onSetTheirVoice: (VoiceMode) -> Unit,
    idleColor: Color,
    size: androidx.compose.ui.unit.Dp,
    iconTint: Color = TextPrimary
) {
    val active = myVoice != VoiceMode.NORMAL || theirVoice != VoiceMode.NORMAL
    Box {
        IconButton(
            onClick = { onExpandedChange(true) },
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = if (active) DkGreen else idleColor
            ),
            modifier = Modifier
                .size(size)
                .testTag("voice_changer_btn")
        ) {
            Icon(
                imageVector = Icons.Default.VoiceChat,
                contentDescription = VoiceText.description(lang),
                tint = if (active) Color.White else iconTint,
                modifier = Modifier.size(if (size > 50.dp) 28.dp else 24.dp)
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { onExpandedChange(false) }) {
            DropdownMenuItem(
                text = { Text(VoiceText.myVoiceTitle(lang), fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                onClick = {},
                enabled = false
            )
            VoiceMode.values().forEach { m ->
                DropdownMenuItem(
                    text = { Text((if (m == myVoice) "✓ " else "    ") + VoiceText.label(m, lang)) },
                    onClick = { onSetMyVoice(m); onExpandedChange(false) }
                )
            }
            DropdownMenuItem(
                text = { Text(VoiceText.theirVoiceTitle(lang), fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                onClick = {},
                enabled = false
            )
            VoiceMode.values().forEach { m ->
                DropdownMenuItem(
                    text = { Text((if (m == theirVoice) "✓ " else "    ") + VoiceText.label(m, lang)) },
                    onClick = { onSetTheirVoice(m); onExpandedChange(false) }
                )
            }
        }
    }
}

@Composable
private fun GlassAction(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    icon: ImageVector,
    label: String,
    tag: String,
    active: Boolean = false,
    activeColor: Color = DkGreen,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        IconButton(
            onClick = onClick,
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = if (active) activeColor else Color(0xE61E40D8)
            ),
            modifier = Modifier
                .size(if (compact) 42.dp else 50.dp)
                .border(1.5.dp, Color(0x886D8CFF), CircleShape)
                .testTag(tag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = if (compact) 9.sp else 10.sp,
            maxLines = 2,
            lineHeight = 11.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun VideoCallButton(
    icon: ImageVector,
    description: String,
    containerColor: Color,
    tag: String,
    iconTint: Color = TextPrimary,
    size: androidx.compose.ui.unit.Dp = 48.dp,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(containerColor = containerColor),
        modifier = Modifier
            .size(size)
            .testTag(tag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = iconTint,
            modifier = Modifier.size(24.dp)
        )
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
    modifier: Modifier = Modifier,
    fit: Boolean = false,
    cornerRadiusDp: Float = 0f
) {
    val context = LocalContext.current
    val renderer = remember {
        SurfaceViewRenderer(context).apply {
            setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
            setEnableHardwareScaler(true)
            if (overlay) setZOrderMediaOverlay(true)
            if (cornerRadiusDp > 0f) {
                // a video surface ignores Compose's .clip(): cut the rounded corners on the view itself
                val radiusPx = cornerRadiusDp * context.resources.displayMetrics.density
                outlineProvider = object : android.view.ViewOutlineProvider() {
                    override fun getOutline(view: android.view.View, outline: android.graphics.Outline) {
                        outline.setRoundRect(0, 0, view.width, view.height, radiusPx)
                    }
                }
                clipToOutline = true
            }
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
        update = {
            it.setMirror(mirror)
            it.setScalingType(
                if (fit) RendererCommon.ScalingType.SCALE_ASPECT_FIT
                else RendererCommon.ScalingType.SCALE_ASPECT_FILL
            )
        },
        modifier = modifier
    )
}


/**
 * A video view whose picture itself has rounded corners (used for the small picture-in-picture).
 * A normal SurfaceView cannot be clipped, so this one draws into a TextureView, which can.
 * Always fills the box (centre-crop), like SCALE_ASPECT_FILL.
 */
class RoundedTextureRenderer(context: android.content.Context) :
    android.view.TextureView(context), VideoSink, android.view.TextureView.SurfaceTextureListener {
    private val eglRenderer = EglRenderer("kavachPip")

    init {
        surfaceTextureListener = this
    }

    fun initRenderer(shared: EglBase.Context) {
        eglRenderer.init(shared, EglBase.CONFIG_PLAIN, GlRectDrawer())
    }

    fun releaseRenderer() {
        eglRenderer.release()
    }

    fun setMirror(on: Boolean) {
        eglRenderer.setMirror(on)
    }

    override fun onFrame(frame: VideoFrame) {
        eglRenderer.onFrame(frame)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        val w = right - left
        val h = bottom - top
        if (w > 0 && h > 0) eglRenderer.setLayoutAspectRatio(w.toFloat() / h.toFloat())
    }

    override fun onSurfaceTextureAvailable(st: android.graphics.SurfaceTexture, width: Int, height: Int) {
        eglRenderer.createEglSurface(st)
    }

    override fun onSurfaceTextureSizeChanged(st: android.graphics.SurfaceTexture, width: Int, height: Int) {}

    override fun onSurfaceTextureDestroyed(st: android.graphics.SurfaceTexture): Boolean {
        val latch = java.util.concurrent.CountDownLatch(1)
        eglRenderer.releaseEglSurface { latch.countDown() }
        try { latch.await(1, java.util.concurrent.TimeUnit.SECONDS) } catch (_: InterruptedException) {}
        return true
    }

    override fun onSurfaceTextureUpdated(st: android.graphics.SurfaceTexture) {}
}

@Composable
fun RoundedWebRtcVideoView(
    track: VideoTrack?,
    eglContext: EglBase.Context,
    mirror: Boolean,
    cornerRadiusDp: Float,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val renderer = remember {
        RoundedTextureRenderer(context).apply {
            initRenderer(eglContext)
            val radiusPx = cornerRadiusDp * context.resources.displayMetrics.density
            outlineProvider = object : android.view.ViewOutlineProvider() {
                override fun getOutline(view: android.view.View, outline: android.graphics.Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, radiusPx)
                }
            }
            clipToOutline = true
        }
    }
    DisposableEffect(renderer) {
        onDispose { try { renderer.releaseRenderer() } catch (_: Exception) {} }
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
