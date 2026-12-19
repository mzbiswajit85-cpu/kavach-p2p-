package com.example

import android.Manifest
import android.app.Activity
import android.app.KeyguardManager
import android.app.NotificationManager
import android.app.PictureInPictureParams
import android.content.res.Configuration
import android.util.Rational
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.view.MotionEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.lifecycleScope
import com.example.model.CallStatus
import com.example.model.DeviceManager
import com.example.model.IndianLanguage
import com.example.model.P2pConnectionStatus
import com.example.model.CallType
import com.example.service.AppNotifier
import com.example.service.AppState
import com.example.service.AutoStartHelper
import com.example.service.CallKeepAliveService
import com.example.service.NotifText
import com.example.service.EngineHolder
import com.example.service.P2pEngine
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MainDashboardScreen
import com.example.ui.theme.BlackBackground
import com.example.ui.theme.KavachTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var deviceManager: DeviceManager
    private lateinit var p2pEngine: P2pEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = androidx.activity.SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )

        deviceManager = DeviceManager(applicationContext)
        p2pEngine = EngineHolder.get(applicationContext)   // one engine for the whole process

        // Opened by the "incoming call" notification (full-screen on the lock screen)
        handleCallIntent(intent)

        // INCOMING CALL: show this app on top of the lock screen and wake the screen - but ONLY while
        // the call is ringing. At every other time the app stays hidden behind the lock screen.
        lifecycleScope.launch {
            p2pEngine.callStatus.collect { st -> showOverLockScreen(st == CallStatus.RINGING_INCOMING) }
        }

        // Video call: tell Android the call window may shrink into picture-in-picture automatically
        // (Android 12+ does it on the Home gesture; older versions use onUserLeaveHint below).
        lifecycleScope.launch {
            kotlinx.coroutines.flow.combine(p2pEngine.callStatus, p2pEngine.callType) { s, ty ->
                s == CallStatus.CONNECTED && ty == CallType.VIDEO
            }.collect { videoLive -> updatePipParams(videoLive) }
        }

        setContent {
            KavachTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = BlackBackground
                ) {
                    KavachApp(
                        deviceManager = deviceManager,
                        p2pEngine = p2pEngine
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleCallIntent(intent)
    }

    private fun handleCallIntent(i: Intent?) {
        if (i == null) return
        val incoming = i.getBooleanExtra(EXTRA_INCOMING, false)
        val answer = i.getBooleanExtra(EXTRA_ANSWER, false)
        if (incoming || answer) showOverLockScreen(true)
        if (answer) {
            i.removeExtra(EXTRA_ANSWER)
            answerAfterUnlock()
        }
    }

    /** Lock-screen visibility is switched ON only while a call rings. */
    @Suppress("DEPRECATION")
    private fun showOverLockScreen(on: Boolean) {
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(on)
            setTurnScreenOn(on)
        } else {
            val f = WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            if (on) window.addFlags(f) else window.clearFlags(f)
        }
        // keep the screen from timing out while it rings
        if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    /** "Answer" button of the notification: unlock the phone first (PIN / pattern), then accept. */
    @Suppress("DEPRECATION")
    private fun answerAfterUnlock() {
        val e = EngineHolder.peek() ?: return
        if (e.callStatus.value != CallStatus.RINGING_INCOMING) return
        val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        if (!km.isKeyguardLocked) {
            e.acceptIncomingCall()
            return
        }
        if (Build.VERSION.SDK_INT >= 26) {
            km.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() {
                    if (e.callStatus.value == CallStatus.RINGING_INCOMING) e.acceptIncomingCall()
                }
            })
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD)
        }
    }

    // Every touch tells the sensor manager "the user is using the phone"
    // (needed to tell a deliberate power-button press from the automatic screen timeout).
    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
        if (::p2pEngine.isInitialized) p2pEngine.sensorsManager.noteUserInteraction()
        return super.dispatchTouchEvent(ev)
    }

    // Every time the app comes back to the screen, refresh the keep-alive notification
    // (so it also covers microphone / camera permissions that were granted a moment ago).
    override fun onStart() {
        super.onStart()
        AppState.visible = true
        // the app is on screen now: the incoming-call pop-up is not needed any more
        try { (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(4713) } catch (_: Exception) {}
        AppNotifier.clear(this)
        val e = EngineHolder.peek()
        if (e != null && e.connectionStatus.value != P2pConnectionStatus.UNPAIRED_LOCKED) {
            CallKeepAliveService.start(this)
        }
    }

    override fun onStop() {
        super.onStop()
        AppState.visible = false
    }

    private fun updatePipParams(videoLive: Boolean) {
        if (Build.VERSION.SDK_INT < 26) return
        try {
            val bld = PictureInPictureParams.Builder().setAspectRatio(Rational(9, 16))
            if (Build.VERSION.SDK_INT >= 31) bld.setAutoEnterEnabled(videoLive)
            setPictureInPictureParams(bld.build())
        } catch (_: Exception) {
        }
    }

    // Video call + Home button -> the call shrinks into a small floating window (picture-in-picture).
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val e = EngineHolder.peek() ?: return
        if (Build.VERSION.SDK_INT >= 26 &&
            e.callStatus.value == CallStatus.CONNECTED && e.callType.value == CallType.VIDEO
        ) {
            try {
                enterPictureInPictureMode(
                    PictureInPictureParams.Builder().setAspectRatio(Rational(9, 16)).build()
                )
            } catch (_: Exception) {
            }
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        AppState.inPip = isInPictureInPictureMode
    }

    companion object {
        const val EXTRA_INCOMING = "kavach_incoming_call"
        const val EXTRA_ANSWER = "kavach_answer_call"
    }

    // NOTE: the connection is NOT cut here any more. It is cut only by "Logout / Disconnect",
    // by the "Disconnect" button of the notification, or by a detection alarm.
}

@Composable
fun KavachApp(
    deviceManager: DeviceManager,
    p2pEngine: P2pEngine
) {
    var isLoggedIn by remember { mutableStateOf(p2pEngine.connectionStatus.value != P2pConnectionStatus.UNPAIRED_LOCKED) }
    var currentLanguage by remember { mutableStateOf(IndianLanguage.ENGLISH) }

    // Request permissions for Camera, Microphone, and Phone state
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        // Permissions handled gracefully
    }

    // SCREEN SHARING: the engine asks, Android shows its own "start recording / casting" question
    val context = LocalContext.current
    val projectionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            p2pEngine.onScreenCapturePermission(data)
        }
    }
    LaunchedEffect(Unit) {
        p2pEngine.screenShareRequest.collect {
            val mpm = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projectionLauncher.launch(mpm.createScreenCaptureIntent())
        }
    }

    LaunchedEffect(Unit) {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.CAMERA,
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.POST_NOTIFICATIONS
            )
        )
    }

    // DETECTION ON THIS PHONE (drop / angry tone / power button):
    // the engine plays the alarm, ends the call and warns the other phone.
    // Then we cut the PAIRING completely and go back to the login screen.
    // (Also while still WAITING for the other phone: that only happens for "PERMANENT ON".)
    LaunchedEffect(Unit) {
        p2pEngine.sensorsManager.detectionEvents.collect {
            if (isLoggedIn && p2pEngine.forceLoginOnDisconnect.value &&
                p2pEngine.connectionStatus.value != P2pConnectionStatus.UNPAIRED_LOCKED
            ) {
                delay(1200)   // give the warning message time to reach the other phone
                p2pEngine.disconnectSession()
                isLoggedIn = false
            }
        }
    }

    // THE OTHER PHONE reported a detection -> we also cut the pairing and go to login.
    LaunchedEffect(Unit) {
        p2pEngine.latestAlert.collect { msg ->
            // (the other phone's DISCONNECT message follows its alarm and cuts us if its switch is ON)
            if (msg.startsWith("Peer Alert:")) { /* alarm/tone already played by the engine */ }
        }
    }

    // KEEP ALIVE: while paired, a foreground service keeps the app (and the connection) alive in
    // the background. When the pairing ends (logout, disconnect button, alarm) it is stopped again.
    val connStatus by p2pEngine.connectionStatus.collectAsState()
    val callStatus by p2pEngine.callStatus.collectAsState()
    LaunchedEffect(connStatus, callStatus, currentLanguage) {
        // the notification text follows the app language
        context.getSharedPreferences("kavach_prefs", Context.MODE_PRIVATE)
            .edit().putString("lang_code", currentLanguage.code).apply()
        if (connStatus == P2pConnectionStatus.UNPAIRED_LOCKED) {
            CallKeepAliveService.stop(context)
            isLoggedIn = false
        } else {
            CallKeepAliveService.start(context)
        }
    }

    // Android 14+: the "show incoming call on the lock screen" permission must be allowed by the user.
    // While it is missing, a short explanation is shown each time the app is opened.
    var showFsAsk by remember { mutableStateOf(false) }
    LaunchedEffect(isLoggedIn) {
        if (isLoggedIn && Build.VERSION.SDK_INT >= 34) {
            delay(2500)   // not at the same moment as the other Android question boxes
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (!nm.canUseFullScreenIntent()) showFsAsk = true
        }
    }
    if (showFsAsk) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showFsAsk = false },
            title = { androidx.compose.material3.Text(NotifText.getMore(currentLanguage.code, NotifText.FS_TITLE)) },
            text = { androidx.compose.material3.Text(NotifText.getMore(currentLanguage.code, NotifText.FS_BODY)) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    showFsAsk = false
                    try {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                Uri.parse("package:" + context.packageName)
                            )
                        )
                    } catch (_: Exception) {
                    }
                }) { androidx.compose.material3.Text(NotifText.getExtra(currentLanguage.code, NotifText.AUTO_OPEN)) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showFsAsk = false }) {
                    androidx.compose.material3.Text(NotifText.getExtra(currentLanguage.code, NotifText.AUTO_LATER))
                }
            }
        )
    }

    // Ask ONCE to exclude the app from battery optimisation (Android shows its own Allow / Deny box).
    LaunchedEffect(isLoggedIn) {
        if (isLoggedIn && Build.VERSION.SDK_INT >= 23) {
            val prefs = context.getSharedPreferences("kavach_prefs", Context.MODE_PRIVATE)
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            if (!pm.isIgnoringBatteryOptimizations(context.packageName) &&
                !prefs.getBoolean("asked_battery", false)
            ) {
                prefs.edit().putBoolean("asked_battery", true).apply()
                try {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:" + context.packageName)
                        )
                    )
                } catch (_: Exception) {
                }
            }
        }
    }

    // Xiaomi / Samsung / Oppo / Vivo ... kill background apps unless "Auto-start" is allowed.
    // Ask ONCE, with a short explanation in the app language, then open the maker's own page.
    var showAutoStart by remember { mutableStateOf(false) }
    LaunchedEffect(isLoggedIn) {
        if (isLoggedIn && AutoStartHelper.isNeeded()) {
            delay(12000)   // after the other Android question boxes
            val prefs = context.getSharedPreferences("kavach_prefs", Context.MODE_PRIVATE)
            if (!prefs.getBoolean("asked_autostart", false)) {
                prefs.edit().putBoolean("asked_autostart", true).apply()
                showAutoStart = true
            }
        }
    }
    if (showAutoStart) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showAutoStart = false },
            title = { androidx.compose.material3.Text(NotifText.getExtra(currentLanguage.code, NotifText.AUTO_TITLE)) },
            text = { androidx.compose.material3.Text(NotifText.getExtra(currentLanguage.code, NotifText.AUTO_BODY)) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    showAutoStart = false
                    AutoStartHelper.open(context)
                }) { androidx.compose.material3.Text(NotifText.getExtra(currentLanguage.code, NotifText.AUTO_OPEN)) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showAutoStart = false }) {
                    androidx.compose.material3.Text(NotifText.getExtra(currentLanguage.code, NotifText.AUTO_LATER))
                }
            }
        )
    }

    // Remember the typed username + password on this phone ONLY after the pairing has succeeded.
    var pendingLogin by remember { mutableStateOf<Pair<String, String>?>(null) }
    LaunchedEffect(connStatus) {
        val p = pendingLogin
        if (p != null && connStatus == P2pConnectionStatus.PAIRED_UNLOCKED) {
            deviceManager.bindIfNeeded(p.first, p.second)
            pendingLogin = null
        }
    }

    if (!isLoggedIn) {
        LoginScreen(
            deviceManager = deviceManager,
            currentLanguage = currentLanguage,
            onLanguageChange = { currentLanguage = it },
            onLoginSuccess = { username, password ->
                pendingLogin = Pair(username, password)
                p2pEngine.startP2pPairing(username, password)
                isLoggedIn = true
            }
        )
    } else {
        MainDashboardScreen(
            p2pEngine = p2pEngine,
            deviceManager = deviceManager,
            currentLanguage = currentLanguage,
            onLanguageChange = { currentLanguage = it },
            onLogout = {
                isLoggedIn = false
            }
        )
    }
}
