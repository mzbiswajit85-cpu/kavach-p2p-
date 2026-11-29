package com.example.ui.screens

import com.example.model.ExtraText

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import android.widget.Toast
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.OpenInNew
import com.example.service.FileOpener
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.rememberCoroutineScope
import com.example.service.MediaSaver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.model.AppStrings
import com.example.model.UiText
import com.example.model.ChatMessage
import com.example.model.IndianLanguage
import com.example.model.P2pConnectionStatus
import com.example.service.P2pEngine
import com.example.ui.theme.PageBrush
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.NeonRed
import com.example.ui.theme.NeonRedBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import java.io.File
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import com.example.service.NotifText
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChatAndMediaScreen(
    p2pEngine: P2pEngine,
    currentLanguage: IndianLanguage
) {
    val context = LocalContext.current
    val connectionStatus by p2pEngine.connectionStatus.collectAsState()
    val messages by p2pEngine.messages.collectAsState()

    val scope = rememberCoroutineScope()
    var autoDownload by remember { mutableStateOf(MediaSaver.isAutoDownload(context)) }
    val autoSavedIds = remember { mutableSetOf<String>() }

    // Auto-download ON: every file we RECEIVE is saved to the phone as soon as it is complete
    LaunchedEffect(messages, autoDownload) {
        if (autoDownload) {
            messages.forEach { m ->
                val uri = m.mediaUri
                if (m.isMedia && m.sender != "me" && m.sender != "SYSTEM" &&
                    m.transferProgress >= 1f && uri != null && m.id !in autoSavedIds
                ) {
                    autoSavedIds += m.id
                    val ok = withContext(Dispatchers.IO) {
                        MediaSaver.save(context, uri, m.mediaName ?: "kavach_file", m.mediaType ?: "application/octet-stream")
                    }
                    if (ok) {
                        Toast.makeText(context, UiText.get(currentLanguage, "saved_ok"), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    // the Save button on a photo / video / file
    val saveMedia: (ChatMessage) -> Unit = { m ->
        scope.launch {
            val uri = m.mediaUri
            val ok = if (uri == null) false else withContext(Dispatchers.IO) {
                MediaSaver.save(context, uri, m.mediaName ?: "kavach_file", m.mediaType ?: "application/octet-stream")
            }
            Toast.makeText(
                context,
                UiText.get(currentLanguage, if (ok) "saved_ok" else "save_failed"),
                Toast.LENGTH_SHORT
            ).show()
        }
    }
    // full-screen photo viewer (tap a photo -> zoom / check quality -> Save)
    var viewerMsg by remember { mutableStateOf<ChatMessage?>(null) }

    // only the phone's own keyboard may be used for typing messages
    val kbOk = com.example.service.rememberSystemKeyboardOk()

    val activeTransferProgress by p2pEngine.activeTransferProgress.collectAsState()
    val activeTransferStatus by p2pEngine.activeTransferStatus.collectAsState()
    val peerName by p2pEngine.peerUsername.collectAsState()

    val isPaired = connectionStatus == P2pConnectionStatus.PAIRED_UNLOCKED

    var messageText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    var replyingTo by remember { mutableStateOf<ChatMessage?>(null) }
    val inputFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    val softKeyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    // Reply pressed -> cursor goes into the message box and the keyboard opens by itself
    LaunchedEffect(replyingTo) {
        if (replyingTo != null) {
            kotlinx.coroutines.delay(150)
            try { inputFocus.requestFocus() } catch (_: Exception) {}
            softKeyboard?.show()
        }
    }
    val peerTyping by p2pEngine.peerTyping.collectAsState()
    val lc = currentLanguage.code

    // the Chat screen is open: tell the other phone his messages were seen (blue ticks)
    LaunchedEffect(messages, isPaired) {
        if (isPaired) p2pEngine.markSeen()
    }
    // "typing..." on the other phone while my text box is not empty
    LaunchedEffect(messageText.isNotBlank(), isPaired) {
        if (isPaired && messageText.isNotBlank()) {
            while (true) {
                p2pEngine.sendTyping(true)
                kotlinx.coroutines.delay(3000)
            }
        } else if (isPaired) {
            p2pEngine.sendTyping(false)
        }
    }

    // VOICE MESSAGE: tap the microphone to start, tap Send to send (or X to throw it away)
    val recorder = remember { com.example.service.VoiceRecorder(context) }
    var recording by remember { mutableStateOf(false) }
    var recSeconds by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val chatCallStatus by p2pEngine.callStatus.collectAsState()
    LaunchedEffect(recording) {
        recSeconds = 0
        while (recording) {
            kotlinx.coroutines.delay(1000)
            recSeconds++
        }
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { recorder.cancel() }
    }

    // Scroll to latest message
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    // Android file picker: ANY file (photo, video, audio, zip, apk, document ...) up to 1 GB
    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            var fileName = "p2p_media_${System.currentTimeMillis()}"
            var fileSize = 0L

            try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (cursor.moveToFirst()) {
                        if (nameIndex != -1) fileName = cursor.getString(nameIndex) ?: fileName
                        if (sizeIndex != -1) fileSize = cursor.getLong(sizeIndex)
                    }
                }
            } catch (_: Exception) {}

            val mimeType = context.contentResolver.getType(uri) ?: "application/octet-stream"
            p2pEngine.sendMediaFile(uri, mimeType, fileName, fileSize)
        }
    }

    viewerMsg?.let { m ->
        PhotoViewerDialog(
            msg = m,
            currentLanguage = currentLanguage,
            onSave = saveMedia,
            onClose = { viewerMsg = null }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("chat_screen_container")
    ) {
        // Status & Peer Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = if (isPaired) Color(0xFFD9FBE8) else Color(0xFFFEECEC),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (isPaired) Color(0xFFA7ECCB) else Color(0xFFFBC4C4)
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (isPaired) Color(0xFFBDF3D6) else Color(0xFFFBD5D5)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPaired) Icons.Default.VerifiedUser else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (isPaired) Color(0xFF0FA968) else NeonRed,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (isPaired) "${UiText.get(currentLanguage, "chat_link")}: $peerName" else AppStrings.get(currentLanguage, "status_unpaired"),
                            color = if (isPaired) Color(0xFF0A6E44) else NeonRedBright,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isPaired) UiText.get(currentLanguage, "chat_sub") else UiText.get(currentLanguage, "chat_locked"),
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Auto-download ON / OFF
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFDCE6FC)),
            shadowElevation = 3.dp
        ) {
            Row(
                modifier = Modifier.padding(start = 14.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE7F0FF)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        tint = Color(0xFF015FFC),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = UiText.get(currentLanguage, "auto_download"),
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = autoDownload,
                    onCheckedChange = {
                        autoDownload = it
                        MediaSaver.setAutoDownload(context, it)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFF3B3BF5),
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color(0xFFC9CDDD)
                    )
                )
            }
        }

        // Active File Transfer Progress Bar
        AnimatedVisibility(visible = activeTransferProgress != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .background(Color(0xFFEEEFFE), RoundedCornerShape(8.dp))
                    .border(1.dp, EmeraldGreen.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = activeTransferStatus ?: AppStrings.get(currentLanguage, "transferring"),
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "${((activeTransferProgress ?: 0f) * 100).toInt()}%",
                        color = EmeraldGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { activeTransferProgress ?: 0f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = EmeraldGreen,
                    trackColor = Color(0xFFE3E6F0),
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Chat Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 60.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = if (isPaired) Icons.AutoMirrored.Filled.Send else Icons.Default.Lock,
                                contentDescription = null,
                                tint = if (isPaired) EmeraldGreen.copy(alpha = 0.5f) else TextMuted,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (isPaired) UiText.get(currentLanguage, "chat_ready")
                                else AppStrings.get(currentLanguage, "locked_banner"),
                                color = TextMuted,
                                fontSize = 13.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }

            items(messages) { msg ->
                ChatMessageItem(
                    msg = msg,
                    currentLanguage = currentLanguage,
                    onSave = saveMedia,
                    onOpenImage = { viewerMsg = it },
                    onCancel = { p2pEngine.cancelTransfer(it.id) },
                    onRetry = { p2pEngine.retryTransfer(it.id) },
                    onDelete = { if (it.sender == "me") p2pEngine.deleteMessage(it.id) else p2pEngine.deleteMessageForMe(it.id) },
                    onReact = { m, e -> p2pEngine.reactToMessage(m.id, e) },
                    onReply = { replyingTo = it }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (!kbOk) com.example.service.KeyboardBlockedNotice(currentLanguage)

        if (peerTyping) {
            Text(
                text = "$peerName " + NotifText.getMore(lc, NotifText.TYPING),
                color = EmeraldGreen,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 12.dp, bottom = 4.dp)
            )
        }
        replyingTo?.let { r ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .background(Color(0xFFECEEF6), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "↩ " + quoteOf(r),
                    color = TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cancel reply",
                    tint = TextMuted,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable { replyingTo = null }
                )
            }
        }

        // Input Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Attach File Button (any file, up to 1 GB)
            IconButton(
                onClick = {
                    mediaPickerLauncher.launch(arrayOf("*/*"))
                },
                enabled = isPaired,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("attach_file_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.AttachFile,
                    contentDescription = "Attach Media (Up to 100MB)",
                    tint = if (isPaired) EmeraldGreen else TextMuted,
                    modifier = Modifier.size(24.dp)
                )
            }

            if (!recording) {
                // Microphone button (not while a call is running: the microphone is busy then)
                IconButton(
                    onClick = {
                        if (recorder.start()) recording = true
                        else Toast.makeText(context, "🎤 ✗", Toast.LENGTH_SHORT).show()
                    },
                    enabled = isPaired && chatCallStatus == com.example.model.CallStatus.IDLE,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("voice_record_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Voice message",
                        tint = if (isPaired && chatCallStatus == com.example.model.CallStatus.IDLE) EmeraldGreen else TextMuted,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            if (recording) {
                // recording bar: red dot + timer, X = cancel, arrow = send
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.White)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFF3B30))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = String.format(Locale.US, "%d:%02d", recSeconds / 60, recSeconds % 60),
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            recorder.cancel()
                            recording = false
                        },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cancel",
                            tint = TextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            recording = false
                            val f = recorder.stop()
                            if (f != null) {
                                p2pEngine.sendMediaFile(Uri.fromFile(f), "audio/mp4", f.name, f.length())
                            }
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF015FFC), Color(0xFF8B22FC))))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send voice message",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            } else {
            Spacer(modifier = Modifier.width(4.dp))

            // Text message input
            OutlinedTextField(
                value = messageText,
                onValueChange = { messageText = it },
                placeholder = {
                    Text(
                        text = if (isPaired) AppStrings.get(currentLanguage, "send_message") else UiText.get(currentLanguage, "input_locked"),
                        color = TextMuted,
                        fontSize = 13.sp
                    )
                },
                enabled = isPaired && kbOk,
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    disabledTextColor = TextMuted,
                    focusedBorderColor = Color(0xFF015FFC),
                    unfocusedBorderColor = Color(0xFFDCE6FC),
                    disabledBorderColor = Color(0xFFDCE6FC),
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    disabledContainerColor = Color(0xFFF1F2F8)
                ),
                shape = RoundedCornerShape(28.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (messageText.isNotBlank()) {
                            p2pEngine.sendTextMessage(messageText, replyingTo?.let { quoteOf(it) } ?: "")
                            messageText = ""
                            replyingTo = null
                        }
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(inputFocus)
                    .testTag("chat_text_input")
            )

            Spacer(modifier = Modifier.width(6.dp))

            // Send Button
            IconButton(
                onClick = {
                    if (messageText.isNotBlank()) {
                        p2pEngine.sendTextMessage(messageText, replyingTo?.let { quoteOf(it) } ?: "")
                        messageText = ""
                        replyingTo = null
                    }
                },
                enabled = isPaired && kbOk && messageText.isNotBlank(),
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (isPaired && messageText.isNotBlank())
                            androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF015FFC), Color(0xFF8B22FC)))
                        else androidx.compose.ui.graphics.SolidColor(Color(0xFFECEEF6))
                    )
                    .testTag("chat_send_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send",
                    tint = if (isPaired && messageText.isNotBlank()) Color.White else TextMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
fun ChatMessageItem(
    msg: ChatMessage,
    currentLanguage: IndianLanguage,
    onSave: (ChatMessage) -> Unit = {},
    onOpenImage: (ChatMessage) -> Unit = {},
    onCancel: (ChatMessage) -> Unit = {},
    onRetry: (ChatMessage) -> Unit = {},
    onDelete: (ChatMessage) -> Unit = {},
    onReact: (ChatMessage, String) -> Unit = { _, _ -> },
    onReply: (ChatMessage) -> Unit = {}
) {
    val lc = currentLanguage.code
    var menuOpen by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val ctx = LocalContext.current
    val isMe = msg.sender == "me"
    val isSystem = msg.sender == "SYSTEM"

    val timeStr = remember(msg.timestamp) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(msg.timestamp))
    }

    if (isSystem) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = UiText.systemMessage(currentLanguage, msg.text),
                color = Color(0xFF3B3BF5),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .background(Color(0xFFE9EEFF), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isMe) 20.dp else 4.dp,
                bottomEnd = if (isMe) 4.dp else 20.dp
            ),
            color = if (isMe) Color(0xFFDDE9FF) else Color.White,
            shadowElevation = 2.dp,
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (isMe) Color(0xFFBFD4FA) else Color(0xFFDCE6FC)
            ),
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .combinedClickable(
                    onClick = {},
                    onLongClick = { if (!msg.deleted) menuOpen = true }
                )
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                // long-press menu: emoji reactions, Reply, Copy, Delete
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    if (!msg.isMedia) {
                        Row(modifier = Modifier.padding(horizontal = 8.dp)) {
                            listOf("👍", "❤️", "😂", "😮", "😢", "🙏").forEach { e ->
                                Text(
                                    text = e,
                                    fontSize = 24.sp,
                                    modifier = Modifier
                                        .clickable {
                                            onReact(msg, if (msg.reaction == e) "" else e)
                                            menuOpen = false
                                        }
                                        .padding(6.dp)
                                )
                            }
                        }
                        DropdownMenuItem(
                            text = { Text(NotifText.getMore(lc, NotifText.REPLY)) },
                            onClick = { menuOpen = false; onReply(msg) }
                        )
                        DropdownMenuItem(
                            text = { Text(NotifText.getMore(lc, NotifText.COPY)) },
                            onClick = {
                                menuOpen = false
                                clipboard.setText(AnnotatedString(msg.text))
                                Toast.makeText(ctx, ExtraText.get(currentLanguage, "copied"), Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                    // my own message: delete on both phones; received message: delete only on this phone
                    DropdownMenuItem(
                        text = {
                            Text(
                                NotifText.getMore(lc, NotifText.DELETE) + if (isMe) "" else " (only me)",
                                color = Color(0xFFFF5252)
                            )
                        },
                        onClick = { menuOpen = false; onDelete(msg) }
                    )
                }
                if (msg.replyTo.isNotBlank()) {
                    Text(
                        text = "↩ " + msg.replyTo,
                        color = TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF151A33).copy(alpha = 0.06f), RoundedCornerShape(6.dp))
                            .padding(6.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
                // Sender label
                Text(
                    text = if (isMe) UiText.get(currentLanguage, "you") else msg.sender,
                    color = if (isMe) EmeraldGreen else NeonRedBright,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Media display if attached (never cropped, size + format on top of the picture, Save button)
                if (msg.isMedia) {
                    val ready = msg.mediaUri != null && msg.transferProgress >= 1f
                    val fileName = msg.mediaName ?: UiText.get(currentLanguage, "media_file")
                    val ext = fileName.substringAfterLast('.', "")
                        .ifBlank { (msg.mediaType ?: "").substringAfter('/', "") }
                    val info = "${formatBytes(msg.mediaSize)} • ${ext.uppercase()}"
                    val isImage = msg.mediaType?.startsWith("image") == true
                    val isVideo = msg.mediaType?.startsWith("video") == true
                    val isApk = FileOpener.isApk(fileName, msg.mediaType)

                    // Open with the phone's own app: installer (apk), video player, document viewer ...
                    val openFile: () -> Unit = {
                        val src = msg.mediaUri
                        if (src != null) {
                            when (FileOpener.open(ctx, src, fileName, msg.mediaType)) {
                                FileOpener.Result.NO_APP ->
                                    Toast.makeText(ctx, UiText.get(currentLanguage, "no_app_to_open"), Toast.LENGTH_LONG).show()
                                FileOpener.Result.NEED_INSTALL_PERMISSION ->
                                    Toast.makeText(ctx, UiText.get(currentLanguage, "allow_install_hint"), Toast.LENGTH_LONG).show()
                                FileOpener.Result.FAILED ->
                                    Toast.makeText(ctx, UiText.get(currentLanguage, "no_app_to_open"), Toast.LENGTH_SHORT).show()
                                FileOpener.Result.OPENED -> {}
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFE9ECF5))
                            .border(1.dp, Color(0xFFD5DBEE), RoundedCornerShape(8.dp))
                    ) {
                        if (isImage && msg.mediaUri != null) {
                            AsyncImage(
                                model = msg.mediaUri,
                                contentDescription = "P2P Photo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 120.dp, max = 360.dp)
                                    .clickable(enabled = ready) { onOpenImage(msg) }
                            )
                        } else if (msg.mediaType?.startsWith("audio") == true) {
                            VoicePlayer(uri = msg.mediaUri, ready = ready)
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (isVideo) 150.dp else 90.dp)
                                    .clickable(enabled = ready) { openFile() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isVideo) Icons.Default.PlayCircle else Icons.Default.Image,
                                    contentDescription = "File",
                                    tint = EmeraldGreen,
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                        }

                        // size + format, on top of the picture
                        Text(
                            text = info,
                            color = TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(6.dp)
                                .background(Color.White.copy(alpha = 0.88f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )

                        // Open / Install + Save buttons in the corner
                        if (ready) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (!isImage) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Color.White.copy(alpha = 0.92f))
                                            .clickable { openFile() }
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.OpenInNew,
                                            contentDescription = "Open",
                                            tint = EmeraldGreen,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = UiText.get(currentLanguage, if (isApk) "install" else "open"),
                                            color = EmeraldGreen,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White.copy(alpha = 0.92f))
                                        .clickable { onSave(msg) }
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Download,
                                        contentDescription = "Save",
                                        tint = EmeraldGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = UiText.get(currentLanguage, "save"),
                                        color = EmeraldGreen,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "$fileName (${formatBytes(msg.mediaSize)})",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    val inProgress = msg.transferStatus.isEmpty() && msg.transferProgress < 1f
                    val failed = msg.transferStatus == "FAILED" || msg.transferStatus == "CANCELLED"
                    if (inProgress) {
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { msg.transferProgress },
                            color = EmeraldGreen,
                            modifier = Modifier.fillMaxWidth().height(3.dp)
                        )
                    }
                    if (inProgress || failed) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (inProgress) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color(0xFFFDECEC))
                                        .clickable { onCancel(msg) }
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Close, "Cancel", tint = NeonRedBright, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(ExtraText.get(currentLanguage, "cancel"), color = NeonRedBright, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (isMe && (failed || inProgress)) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color(0xFFEEEFFE))
                                        .clickable { onRetry(msg) }
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Refresh, "Retry", tint = EmeraldGreen, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(ExtraText.get(currentLanguage, "retry"), color = EmeraldGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                if (msg.deleted) {
                    Text(
                        text = "🚫 " + NotifText.getMore(lc, NotifText.DELETED),
                        color = TextMuted,
                        fontSize = 12.sp,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                    )
                } else if (msg.text.isNotBlank()) {
                    // long-press = select words and copy; for plain text messages
                    // the small copy icon below copies the whole message in one tap
                    // (no SelectionContainer: it swallowed the long-press, so the menu with
                    // reactions / Reply / Copy / Delete did not open on every message)
                    Text(
                        text = msg.text,
                        color = TextPrimary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (msg.text.isNotBlank() && !msg.isMedia) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy",
                            tint = TextMuted,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable {
                                    clipboard.setText(AnnotatedString(msg.text))
                                    Toast.makeText(ctx, ExtraText.get(currentLanguage, "copied"), Toast.LENGTH_SHORT).show()
                                }
                        )
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (msg.reaction.isNotBlank()) {
                            Text(
                                text = msg.reaction,
                                fontSize = 18.sp,
                                modifier = Modifier
                                    .background(Color.White, RoundedCornerShape(50))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = timeStr,
                            color = TextMuted,
                            fontSize = 10.sp
                        )
                        if (isMe && !msg.isMedia && !msg.deleted) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (msg.delivery >= 1) "✓✓" else "✓",
                                color = if (msg.delivery >= 2) Color(0xFF40C4FF) else TextMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun quoteOf(m: ChatMessage): String =
    (if (m.isMedia) "📎 " + (m.mediaName ?: "") else m.text).take(120)

private fun formatBytes(bytes: Long): String {
    return when {
        bytes >= 1024 * 1024 -> String.format("%.1f MB", bytes / (1024f * 1024f))
        bytes >= 1024 -> String.format("%.1f KB", bytes / 1024f)
        else -> "$bytes B"
    }
}

/**
 * Full-screen photo viewer: pinch to zoom, drag to move, double-tap to zoom in / out.
 * Look at the real quality first, then press Save.
 */
@Composable
private fun PhotoViewerDialog(
    msg: ChatMessage,
    currentLanguage: IndianLanguage,
    onSave: (ChatMessage) -> Unit,
    onClose: () -> Unit
) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF1F4FF))
        ) {
            AsyncImage(
                model = msg.mediaUri,
                contentDescription = "P2P Photo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 6f)
                            scale = newScale
                            offset = if (newScale <= 1f) Offset.Zero else offset + pan
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = 2.5f
                                }
                            }
                        )
                    }
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
            )

            // top bar: close + file info
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.92f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "${msg.mediaName ?: ""}  •  ${formatBytes(msg.mediaSize)}",
                    color = TextPrimary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    modifier = Modifier
                        .weight(1f)
                        .background(Color.White.copy(alpha = 0.92f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            // bottom: download
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 28.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(EmeraldGreen)
                    .clickable { onSave(msg) }
                    .padding(horizontal = 22.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Download,
                    contentDescription = "Save",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = UiText.get(currentLanguage, "save"),
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}


/** Play / pause button for a received or sent voice message (any audio file). */
@Composable
private fun VoicePlayer(uri: String?, ready: Boolean) {
    val ctx = LocalContext.current
    var player by remember { mutableStateOf<android.media.MediaPlayer?>(null) }
    var playing by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }

    androidx.compose.runtime.DisposableEffect(uri) {
        onDispose {
            try { player?.release() } catch (_: Exception) {}
            player = null
        }
    }
    LaunchedEffect(playing) {
        while (playing) {
            val p = player
            if (p != null && p.duration > 0) progress = p.currentPosition.toFloat() / p.duration.toFloat()
            kotlinx.coroutines.delay(200)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(90.dp)
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = if (playing) Icons.Default.PauseCircle else Icons.Default.PlayCircle,
            contentDescription = "Play",
            tint = if (ready) EmeraldGreen else TextMuted,
            modifier = Modifier
                .size(44.dp)
                .clickable(enabled = ready && uri != null) {
                    try {
                        val cur = player
                        if (cur != null && playing) {
                            cur.pause()
                            playing = false
                        } else if (cur != null) {
                            cur.start()
                            playing = true
                        } else {
                            val mp = android.media.MediaPlayer()
                            mp.setDataSource(ctx, Uri.parse(uri))
                            mp.setOnCompletionListener {
                                playing = false
                                progress = 0f
                                try { it.release() } catch (_: Exception) {}
                                player = null
                            }
                            mp.prepare()
                            mp.start()
                            player = mp
                            playing = true
                        }
                    } catch (_: Exception) {
                        playing = false
                        player = null
                    }
                }
        )
        Spacer(modifier = Modifier.height(6.dp))
        androidx.compose.material3.LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp),
            color = EmeraldGreen,
            trackColor = Color(0xFFE3E6F0)
        )
    }
}
