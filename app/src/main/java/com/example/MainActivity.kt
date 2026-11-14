package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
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
import androidx.core.content.ContextCompat
import com.example.model.DeviceManager
import com.example.model.IndianLanguage
import com.example.service.P2pEngine
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MainDashboardScreen
import com.example.ui.theme.BlackBackground
import com.example.ui.theme.KavachTheme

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

    LaunchedEffect(Unit) {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.CAMERA,
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.READ_PHONE_STATE
            )
        )
    }

    if (!isLoggedIn) {
        LoginScreen(
            deviceManager = deviceManager,
            currentLanguage = currentLanguage,
            onLanguageChange = { currentLanguage = it },
            onLoginSuccess = { username, password, simulateLoopback ->
                p2pEngine.startP2pPairing(username, password, simulateLoopback)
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
