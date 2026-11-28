package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CallStatus
import com.example.model.ChatMessage
import com.example.model.IndianLanguage
import com.example.service.NotifText
import com.example.service.P2pEngine
import kotlinx.coroutines.delay

/**
 * Small pop-up at the top of the screen when a chat message arrives while the person is on ANY
 * tab except Chat (and not in a call). Shows the latest messages in full. Swipe up to hide it,
 * tap it or "Reply" to jump to the Chat & Media tab.
 */
@Composable
fun MessageBanner(
    p2pEngine: P2pEngine,
    selectedTab: Int,
    currentLanguage: IndianLanguage,
    onReply: () -> Unit,
    modifier: Modifier = Modifier
) {
    val messages by p2pEngine.messages.collectAsState()
    val callStatus by p2pEngine.callStatus.collectAsState()
    var seenCount by remember { mutableIntStateOf(messages.size) }
    val pending = remember { mutableStateListOf<ChatMessage>() }

    LaunchedEffect(messages.size) {
        if (messages.size < seenCount) {
            seenCount = messages.size
        } else if (messages.size > seenCount) {
            val fresh = messages.subList(seenCount, messages.size).toList()
            seenCount = messages.size
            if (selectedTab != 1 && callStatus == CallStatus.IDLE) {
                fresh.filter { it.sender != "me" && it.sender != "SYSTEM" }.forEach { pending.add(it) }
            }
        }
    }
    LaunchedEffect(selectedTab, callStatus) {
        if (selectedTab == 1 || callStatus != CallStatus.IDLE) pending.clear()
    }
    LaunchedEffect(pending.size) {
        if (pending.isNotEmpty()) {
            delay(10_000)
            pending.clear()
        }
    }

    if (pending.isNotEmpty()) {
        val shown = pending.takeLast(4)
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .shadow(6.dp, RoundedCornerShape(16.dp))
                .background(Color(0xFFFFFFFF), RoundedCornerShape(16.dp))
                .pointerInput(Unit) {
                    var drag = 0f
                    detectVerticalDragGestures(
                        onDragStart = { drag = 0f },
                        onVerticalDrag = { _, dy ->
                            drag += dy
                            if (drag < -40f) pending.clear()
                        }
                    )
                }
                .clickable {
                    pending.clear()
                    onReply()
                }
                .padding(14.dp)
        ) {
            Text(
                text = pending.last().sender + if (pending.size > 1) "  (${pending.size})" else "",
                color = Color(0xFF5B5BF0),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            shown.forEach { m ->
                Text(
                    text = if (m.isMedia) "📎 " + (m.mediaName ?: m.text) else m.text,
                    color = Color(0xFF151A33),
                    fontSize = 15.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = NotifText.getMore(currentLanguage.code, NotifText.REPLY),
                    color = Color(0xFF5B5BF0),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    }
}


/** Amber strip at the top: the network is weak / switched (WiFi <-> mobile data), reconnecting. */
@Composable
fun NetworkStrip(
    p2pEngine: P2pEngine,
    currentLanguage: IndianLanguage,
    modifier: Modifier = Modifier
) {
    val trouble by p2pEngine.netTrouble.collectAsState()
    if (trouble) {
        Text(
            text = "⚠ " + NotifText.getMore(currentLanguage.code, NotifText.NET_WEAK),
            color = Color.Black,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            modifier = modifier
                .fillMaxWidth()
                .background(Color(0xFFFFB300))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

/** List of calls I missed (shown on the call tab while idle). "Clear" empties it. */
@Composable
fun MissedCallsCard(
    p2pEngine: P2pEngine,
    currentLanguage: IndianLanguage,
    modifier: Modifier = Modifier
) {
    val list by p2pEngine.missedCalls.collectAsState()
    if (list.isEmpty()) return
    val fmt = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .shadow(6.dp, RoundedCornerShape(16.dp))
                .background(Color(0xFFFFFFFF), RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = NotifText.getMore(currentLanguage.code, NotifText.MISSED_N).replace("%d", list.size.toString()),
                color = Color(0xFFFF5252),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Text(
                text = NotifText.getMore(currentLanguage.code, NotifText.CLEAR),
                color = Color(0xFF5B5BF0),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                modifier = Modifier
                    .clickable { p2pEngine.clearMissedCalls() }
                    .padding(6.dp)
            )
        }
        list.takeLast(5).reversed().forEach { c ->
            Text(
                text = (if (c.video) "🎥  " else "📞  ") + fmt.format(Date(c.time)),
                color = Color(0xFF151A33),
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
