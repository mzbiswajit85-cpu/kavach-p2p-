package com.example

import android.Manifest
import android.app.Activity
import android.content.Context
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.model.DeviceManager
import com.example.model.IndianLanguage
import com.example.model.P2pConnectionStatus
import com.example.service.P2pEngine
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MainDashboardScreen
import com.example.ui.theme.BlackBackground
import com.example.ui.theme.KavachTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private lateinit var deviceManager: DeviceManager
    private lateinit var p2pEngine: P2pEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        deviceManager = DeviceManager(applicationContext)
        p2pEngine = P2pEngine(applicationContext)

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

    // Every touch tells the sensor manager "the user is using the phone"
    // (needed to tell a deliberate power-button press from the automatic screen timeout).
    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
        if (::p2pEngine.isInitialized) p2pEngine.sensorsManager.noteUserInteraction()
        return super.dispatchTouchEvent(ev)
    }

    override fun onDestroy() {
        super.onDestroy()
        p2pEngine.disconnectSession()
    }
}

@Composable
fun KavachApp(
    deviceManager: DeviceManager,
    p2pEngine: P2pEngine
) {
    var isLoggedIn by remember { mutableStateOf(false) }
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
    LaunchedEffect(Unit) {
        p2pEngine.sensorsManager.detectionEvents.collect {
            if (isLoggedIn &&
                p2pEngine.connectionStatus.value == P2pConnectionStatus.PAIRED_UNLOCKED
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
            if (msg.startsWith("Peer Alert:") && isLoggedIn) {
                delay(1200)
                p2pEngine.disconnectSession()
                isLoggedIn = false
            }
        }
    }

    if (!isLoggedIn) {
        LoginScreen(
            deviceManager = deviceManager,
            currentLanguage = currentLanguage,
            onLanguageChange = { currentLanguage = it },
            onLoginSuccess = { username, password ->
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
