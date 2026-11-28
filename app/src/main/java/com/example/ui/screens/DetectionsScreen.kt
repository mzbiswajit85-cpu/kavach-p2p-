package com.example.ui.screens

import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.example.model.UiText
import com.example.model.DetectionTriggerType
import com.example.model.IndianLanguage
import com.example.model.P2pConnectionStatus
import com.example.service.P2pEngine
import com.example.ui.theme.PageBrush
import com.example.ui.theme.ToneCyan
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.DarkRed
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.NeonRed
import com.example.ui.theme.NeonRedBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DetectionsScreen(
    p2pEngine: P2pEngine,
    currentLanguage: IndianLanguage
) {
    val connectionStatus by p2pEngine.connectionStatus.collectAsState()
    val isPaired = connectionStatus == P2pConnectionStatus.PAIRED_UNLOCKED

    val currentAcc by p2pEngine.sensorsManager.currentAcceleration.collectAsState()
    val currentDb by p2pEngine.sensorsManager.currentDecibel.collectAsState()
    val detectionLogs by p2pEngine.detectionLogs.collectAsState()
    val dropOn by p2pEngine.sensorsManager.dropEnabled.collectAsState()
    val angryOn by p2pEngine.sensorsManager.angryEnabled.collectAsState()
    val powerOn by p2pEngine.sensorsManager.powerEnabled.collectAsState()
    val forceLogin by p2pEngine.forceLoginOnDisconnect.collectAsState()
    val bn = currentLanguage.code == "bn"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("detections_screen_container")
    ) {
        // Status Bar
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
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (isPaired) Color(0xFFBDF3D6) else Color(0xFFFBD5D5)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = if (isPaired) Color(0xFF0FA968) else NeonRed,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (isPaired) UiText.get(currentLanguage, "sensor_guard") else AppStrings.get(currentLanguage, "status_unpaired"),
                        color = if (isPaired) Color(0xFF0A6E44) else NeonRedBright,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isPaired) UiText.get(currentLanguage, "sensors_armed") else UiText.get(currentLanguage, "sensors_locked"),
                        color = if (isPaired) Color(0xFF1F5E43) else TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Three Detection Cards
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 0. Small switch (default OFF): disconnect / alarm -> both phones back to login
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.85f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFC9D9FA))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = EmeraldGreen,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (bn) "ডিসকানেক্ট হলে দুজনেই লগইনে" else "Both back to login on disconnect",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (bn) "চালু থাকলে Disconnect বা ডিটেকশনে দুই ফোনই লগইন স্ক্রিনে ফিরবে"
                                else "When ON, Disconnect or a detection sends both phones to login",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = forceLogin,
                            onCheckedChange = { p2pEngine.setForceLoginOnDisconnect(it) },
                            modifier = Modifier.testTag("force_login_switch")
                        )
                    }
                }
            }

            // 1. Mobile Drop Detection Card
            item {
                DetectionCard(
                    title = AppStrings.get(currentLanguage, "drop_detection"),
                    description = AppStrings.get(currentLanguage, "drop_desc"),
                    icon = Icons.Default.Vibration,
                    isPaired = isPaired,
                    telemetryText = "${UiText.get(currentLanguage, "tele_acc")}: ${String.format("%.1f", currentAcc)} m/s²",
                    progressValue = (currentAcc / 30f).coerceIn(0f, 1f),
                    testButtonLabel = AppStrings.get(currentLanguage, "test_drop"),
                    testTag = "trigger_drop_test_btn",
                    onTestTrigger = { p2pEngine.sensorsManager.simulateMobileDrop() },
                    isOn = dropOn,
                    onToggle = { p2pEngine.sensorsManager.setDropEnabled(it) },
                    currentLanguage = currentLanguage
                )
            }

            // 2. Angry Tone Detection Card
            item {
                DetectionCard(
                    title = AppStrings.get(currentLanguage, "angry_detection"),
                    description = AppStrings.get(currentLanguage, "angry_desc"),
                    icon = Icons.Default.Hearing,
                    isPaired = isPaired,
                    telemetryText = "${UiText.get(currentLanguage, "tele_sound")}: ${currentDb.toInt()} dB (>82 dB)",
                    progressValue = ((currentDb - 20f) / 80f).coerceIn(0f, 1f),
                    testButtonLabel = AppStrings.get(currentLanguage, "test_angry"),
                    testTag = "trigger_angry_tone_btn",
                    onTestTrigger = { p2pEngine.sensorsManager.simulateAngryTone() },
                    isOn = angryOn,
                    onToggle = { p2pEngine.sensorsManager.setAngryEnabled(it) },
                    currentLanguage = currentLanguage
                )
            }

            // 3. Intentional Power Button Press Card
            item {
                DetectionCard(
                    title = AppStrings.get(currentLanguage, "power_detection"),
                    description = AppStrings.get(currentLanguage, "power_desc"),
                    icon = Icons.Default.PowerSettingsNew,
                    isPaired = isPaired,
                    telemetryText = UiText.get(currentLanguage, "tele_power"),
                    progressValue = 1.0f,
                    testButtonLabel = AppStrings.get(currentLanguage, "test_power"),
                    testTag = "trigger_power_press_btn",
                    onTestTrigger = { p2pEngine.sensorsManager.simulatePowerPress() },
                    isOn = powerOn,
                    onToggle = { p2pEngine.sensorsManager.setPowerEnabled(it) },
                    currentLanguage = currentLanguage
                )
            }

            // Detection History / Logs
            if (detectionLogs.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = UiText.get(currentLanguage, "audit_log"),
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(detectionLogs) { log ->
                    val timeStr = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(log.timestamp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFFDECEC),
                        border = androidx.compose.foundation.BorderStroke(1.dp, NeonRed.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ReportProblem,
                                contentDescription = null,
                                tint = NeonRedBright,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "${when (log.type) {
                                        com.example.model.DetectionTriggerType.MOBILE_DROP -> UiText.get(currentLanguage, "t_drop")
                                        com.example.model.DetectionTriggerType.ANGRY_TONE -> UiText.get(currentLanguage, "t_angry")
                                        com.example.model.DetectionTriggerType.POWER_BUTTON_PRESS -> UiText.get(currentLanguage, "t_power")
                                    }} • $timeStr",
                                    color = NeonRedBright,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = log.description,
                                    color = TextPrimary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetectionCard(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isPaired: Boolean,
    telemetryText: String,
    progressValue: Float,
    testButtonLabel: String,
    testTag: String,
    onTestTrigger: () -> Unit,
    isOn: Boolean,
    onToggle: (Boolean) -> Unit,
    currentLanguage: IndianLanguage
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFDCE6FC)),
        shadowElevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE7F0FF)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (isPaired) Color(0xFF015FFC) else TextMuted,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = description,
                        color = TextSecondary,
                        fontSize = 13.sp,
                        lineHeight = 17.sp
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Switch(
                        checked = isOn,
                        onCheckedChange = onToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFF3B3BF5),
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = Color(0xFFC9CDDD)
                        )
                    )
                    if (!isPaired) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Locked",
                            tint = TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Real-time telemetry: monospace line + blue-violet gradient bar (green when fully armed)
            val armedFull = progressValue >= 1f
            Text(
                text = if (isOn) telemetryText else UiText.get(currentLanguage, "detection_off"),
                color = if (!isPaired) TextMuted else if (armedFull) Color(0xFF0A7A3E) else Color(0xFF015FFC),
                fontSize = 16.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFFE3E6F0))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (isPaired) progressValue.coerceIn(0.02f, 1f) else 0.02f)
                        .fillMaxHeight()
                        .background(
                            if (armedFull) Brush.horizontalGradient(listOf(Color(0xFF0FA968), Color(0xFF087F43)))
                            else Brush.horizontalGradient(listOf(Color(0xFF015FFC), Color(0xFF8B22FC), Color(0xFFC9B5F5)))
                        )
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Manual test trigger button (soft pink, red text + warning icon)
            Button(
                onClick = onTestTrigger,
                enabled = isPaired && isOn,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFDE8EE),
                    contentColor = Color(0xFFDC2626),
                    disabledContainerColor = Color(0xFFECEEF6),
                    disabledContentColor = TextMuted
                ),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (isPaired) Color(0xFFF2A9B8) else Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag(testTag)
            ) {
                Icon(
                    imageVector = Icons.Default.ReportProblem,
                    contentDescription = null,
                    tint = if (isPaired) Color(0xFFDC2626) else TextMuted,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = testButtonLabel,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
