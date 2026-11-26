package com.example.ui.screens

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppStrings
import com.example.model.CallStatus
import com.example.model.CallType
import com.example.model.UiText
import com.example.model.DeviceManager
import com.example.model.IndianLanguage
import com.example.model.P2pConnectionStatus
import com.example.service.P2pEngine
import com.example.ui.theme.BlackBackground
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.NeonRed
import com.example.ui.theme.NeonRedBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun MainDashboardScreen(
    p2pEngine: P2pEngine,
    deviceManager: DeviceManager,
    currentLanguage: IndianLanguage,
    onLanguageChange: (IndianLanguage) -> Unit,
    onLogout: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val connectionStatus by p2pEngine.connectionStatus.collectAsState()
    val isPaired = connectionStatus == P2pConnectionStatus.PAIRED_UNLOCKED
    val peerName by p2pEngine.peerUsername.collectAsState()
    val callStatus by p2pEngine.callStatus.collectAsState()
    val callType by p2pEngine.callType.collectAsState()

    // INCOMING CALL on ANY tab (Calls / Chat / Sensors / Settings): a full-screen call view is shown
    // above everything. If the phone is locked it only offers End + "Unlock"; after unlocking
    // the Accept button appears.
    val context = LocalContext.current
    val keyguard = remember { context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager }
    var deviceLocked by remember { mutableStateOf(keyguard.isKeyguardLocked) }
    val incomingRinging = callStatus == CallStatus.RINGING_INCOMING
    LaunchedEffect(callStatus) {
        if (callStatus == CallStatus.RINGING_INCOMING) {
            while (true) {
                deviceLocked = keyguard.isKeyguardLocked
                delay(300)
            }
        } else {
            deviceLocked = false
        }
    }

    var activeAlertText by remember { mutableStateOf<String?>(null) }
    var showLanguageMenu by remember { mutableStateOf(false) }
    // full-screen video call: no top bar, no bottom bar
    val inVideoCall = callStatus == CallStatus.CONNECTED && callType == CallType.VIDEO && selectedTab == 0

    LaunchedEffect(Unit) {
        p2pEngine.latestAlert.collect { alert ->
            activeAlertText = alert
            delay(4500)
            if (activeAlertText == alert) activeAlertText = null
        }
    }

    BackHandler {
        if (selectedTab != 0) {
            selectedTab = 0
        } else {
            p2pEngine.disconnectSession()
            onLogout()
        }
    }

    // the Back button must not cut the pairing while a call is ringing
    BackHandler(enabled = incomingRinging) { }

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(BlackBackground)
            .then(if (inVideoCall) Modifier else Modifier.statusBarsPadding())
            .testTag("main_dashboard_scaffold"),
        containerColor = BlackBackground,
        topBar = {
            if (!inVideoCall) Surface(
                modifier = Modifier.fillMaxWidth(),
                color = DarkSurface,
                border = androidx.compose.foundation.BorderStroke(0.dp, Color.Transparent)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(if (isPaired) EmeraldGreen else NeonRed)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = AppStrings.get(currentLanguage, "app_title"),
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = if (isPaired) UiText.get(currentLanguage, "pairing_ok") else UiText.get(currentLanguage, "pairing_fail"),
                                color = if (isPaired) EmeraldGreen else TextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }

                    // Top Action Icons
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box {
                            IconButton(
                                onClick = { showLanguageMenu = true },
                                modifier = Modifier.testTag("top_language_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Language,
                                    contentDescription = "Language",
                                    tint = if (isPaired) EmeraldGreen else NeonRed
                                )
                            }

                            DropdownMenu(
                                expanded = showLanguageMenu,
                                onDismissRequest = { showLanguageMenu = false },
                                modifier = Modifier
                                    .background(DarkSurfaceElevated)
                                    .border(1.dp, DarkSurfaceBorder, RoundedCornerShape(8.dp))
                            ) {
                                IndianLanguage.entries.forEach { lang ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "${lang.nativeName} (${lang.displayName})",
                                                color = if (lang == currentLanguage) EmeraldGreen else Color.White,
                                                fontWeight = if (lang == currentLanguage) FontWeight.Bold else FontWeight.Normal,
                                                fontSize = 14.sp
                                            )
                                        },
                                        onClick = {
                                            onLanguageChange(lang)
                                            showLanguageMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (!inVideoCall) NavigationBar(
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("bottom_nav_bar"),
                containerColor = DarkSurface,
                tonalElevation = 8.dp
            ) {
                val callIconColor = if (isPaired) EmeraldGreen else Color.Gray

                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = "Calls",
                            tint = if (selectedTab == 0) callIconColor else TextMuted
                        )
                    },
                    label = {
                        Text(
                            text = AppStrings.get(currentLanguage, "tab_calls"),
                            fontSize = 11.sp,
                            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = callIconColor,
                        selectedTextColor = if (isPaired) EmeraldGreen else NeonRedBright,
                        unselectedIconColor = TextMuted,
                        unselectedTextColor = TextMuted,
                        indicatorColor = if (isPaired) Color(0xFF072B1A) else Color(0xFF260D0D)
                    ),
                    modifier = Modifier.testTag("nav_item_calls")
                )

                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Chat,
                            contentDescription = "Chat",
                            tint = if (selectedTab == 1) EmeraldGreen else TextMuted
                        )
                    },
                    label = {
                        Text(
                            text = AppStrings.get(currentLanguage, "tab_chat"),
                            fontSize = 11.sp,
                            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = EmeraldGreen,
                        selectedTextColor = EmeraldGreen,
                        unselectedIconColor = TextMuted,
                        unselectedTextColor = TextMuted,
                        indicatorColor = Color(0xFF072B1A)
                    ),
                    modifier = Modifier.testTag("nav_item_chat")
                )

                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Sensors,
                            contentDescription = "Sensors",
                            tint = if (selectedTab == 2) NeonRedBright else TextMuted
                        )
                    },
                    label = {
                        Text(
                            text = AppStrings.get(currentLanguage, "tab_detection"),
                            fontSize = 11.sp,
                            fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = NeonRedBright,
                        selectedTextColor = NeonRedBright,
                        unselectedIconColor = TextMuted,
                        unselectedTextColor = TextMuted,
                        indicatorColor = Color(0xFF260D0D)
                    ),
                    modifier = Modifier.testTag("nav_item_sensors")
                )

                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = if (selectedTab == 3) Color.White else TextMuted
                        )
                    },
                    label = {
                        Text(
                            text = AppStrings.get(currentLanguage, "tab_settings"),
                            fontSize = 11.sp,
                            fontWeight = if (selectedTab == 3) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.White,
                        selectedTextColor = Color.White,
                        unselectedIconColor = TextMuted,
                        unselectedTextColor = TextMuted,
                        indicatorColor = Color(0xFF222230)
                    ),
                    modifier = Modifier.testTag("nav_item_settings")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> CallingScreen(p2pEngine = p2pEngine, currentLanguage = currentLanguage)
                1 -> ChatAndMediaScreen(p2pEngine = p2pEngine, currentLanguage = currentLanguage)
                2 -> DetectionsScreen(p2pEngine = p2pEngine, currentLanguage = currentLanguage)
                3 -> SettingsScreen(
                    p2pEngine = p2pEngine,
                    deviceManager = deviceManager,
                    currentLanguage = currentLanguage,
                    onLanguageChange = onLanguageChange,
                    onLogout = {
                        p2pEngine.disconnectSession()
                        onLogout()
                    }
                )
            }

            // new chat message: small pop-up on every tab except Chat
            MessageBanner(
                p2pEngine = p2pEngine,
                selectedTab = selectedTab,
                currentLanguage = currentLanguage,
                onReply = { selectedTab = 1 },
                modifier = Modifier.align(androidx.compose.ui.Alignment.TopCenter)
            )

            // weak / switched network strip
            NetworkStrip(
                p2pEngine = p2pEngine,
                currentLanguage = currentLanguage,
                modifier = Modifier.align(androidx.compose.ui.Alignment.TopCenter)
            )

            // missed calls list (call tab, nothing ringing)
            if (selectedTab == 0 && callStatus == CallStatus.IDLE) {
                MissedCallsCard(
                    p2pEngine = p2pEngine,
                    currentLanguage = currentLanguage,
                    modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter)
                )
            }

            // Emergency Disconnect Alert Banner
            AnimatedVisibility(
                visible = activeAlertText != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF240606),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, NeonRedBright),
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = NeonRedBright,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = activeAlertText ?: "",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = { activeAlertText = null },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss",
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // ---- incoming call overlay (above the tabs, the top bar and the bottom bar)
    if (incomingRinging) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF07070A))
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(16.dp)
        ) {
            BouncingRingingView(
                peerName = peerName,
                callType = callType,
                isIncoming = true,
                onAccept = {
                    selectedTab = 0
                    p2pEngine.acceptIncomingCall()
                },
                onDecline = { p2pEngine.endCall() },
                currentLanguage = currentLanguage,
                isLocked = deviceLocked,
                onUnlock = { requestPhoneUnlock(context, keyguard) }
            )
        }
    }
    } // Box
}

/** Asks Android to show its own unlock screen (PIN / pattern / fingerprint). */
private fun requestPhoneUnlock(context: Context, km: KeyguardManager) {
    var c: Context? = context
    while (c is ContextWrapper && c !is Activity) c = c.baseContext
    val act = c as? Activity ?: return
    if (Build.VERSION.SDK_INT >= 26) km.requestDismissKeyguard(act, null)
}
