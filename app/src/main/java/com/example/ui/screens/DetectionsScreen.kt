package com.example.ui.screens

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF07070A))
            .padding(16.dp)
            .testTag("detections_screen_container")
    ) {
        // Status Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = if (isPaired) Color(0xFF061A11) else Color(0xFF140707),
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
                        text = if (isPaired) UiText.get(currentLanguage, "sensor_guard") else AppStrings.get(currentLanguage, "status_unpaired"),
                        color = if (isPaired) EmeraldGreen else NeonRedBright,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isPaired) UiText.get(currentLanguage, "sensors_armed") else UiText.get(currentLanguage, "sensors_locked"),
                        color = TextSecondary,
                        fontSize = 11.sp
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
                        color = Color.White,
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
                        color = Color(0xFF170909),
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
                                    color = Color.White,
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isPaired) EmeraldGreen.copy(alpha = 0.35f) else DarkSurfaceBorder
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (isPaired) Color(0xFF082E1E) else Color(0xFF1E1E28)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = if (isPaired) EmeraldGreen else TextMuted,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = title,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = description,
                            color = TextMuted,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Switch(
                        checked = isOn,
                        onCheckedChange = onToggle,
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = EmeraldGreen,
                            uncheckedTrackColor = Color(0xFF3A3A48)
                        )
                    )
                    Text(
                        text = if (isOn) UiText.get(currentLanguage, "on") else UiText.get(currentLanguage, "off"),
                        color = if (isOn) EmeraldGreen else TextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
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

            // Real-time telemetry gauge
            Text(
                text = if (isOn) telemetryText else UiText.get(currentLanguage, "detection_off"),
                color = if (isPaired) EmeraldGreen else TextMuted,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { if (isPaired) progressValue else 0f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (progressValue > 0.8f) NeonRed else EmeraldGreen,
                trackColor = Color(0xFF222230)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Manual Test Trigger Button
            Button(
                onClick = onTestTrigger,
                enabled = isPaired && isOn,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF280B0B),
                    contentColor = NeonRedBright,
                    disabledContainerColor = Color(0xFF181822),
                    disabledContentColor = TextMuted
                ),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (isPaired) NeonRed.copy(alpha = 0.6f) else Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag(testTag)
            ) {
                Icon(
                    imageVector = Icons.Default.ReportProblem,
                    contentDescription = null,
                    tint = if (isPaired) NeonRedBright else TextMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = testButtonLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
