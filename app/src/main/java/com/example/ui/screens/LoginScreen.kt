package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppStrings
import com.example.model.UiText
import com.example.model.DeviceLockResult
import com.example.model.DeviceManager
import com.example.model.IndianLanguage
import com.example.ui.theme.BlackBackground
import com.example.ui.theme.DarkSurfaceBorder
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.NeonRed
import com.example.ui.theme.NeonRedBright
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@Composable
fun LoginScreen(
    deviceManager: DeviceManager,
    currentLanguage: IndianLanguage,
    onLanguageChange: (IndianLanguage) -> Unit,
    onLoginSuccess: (username: String, password: String) -> Unit
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var blockedInfo by remember { mutableStateOf<DeviceLockResult.Blocked?>(null) }
    // pop-up: "Wrong password" / "Wrong username" (title, message)
    var wrongPopup by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showLanguageMenu by remember { mutableStateOf(false) }

    val detectedImei = remember { deviceManager.getDeviceImei() }
    val (boundUser, _) = remember { deviceManager.getBoundAccountInfo() }

    val redInputColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = NeonRedBright,
        unfocusedTextColor = NeonRed,
        cursorColor = NeonRedBright,
        focusedBorderColor = NeonRed,
        unfocusedBorderColor = NeonRed.copy(alpha = 0.6f),
        focusedLabelColor = NeonRedBright,
        unfocusedLabelColor = NeonRed.copy(alpha = 0.8f),
        focusedLeadingIconColor = NeonRedBright,
        unfocusedLeadingIconColor = NeonRed.copy(alpha = 0.7f),
        focusedPlaceholderColor = NeonRed.copy(alpha = 0.4f),
        unfocusedPlaceholderColor = NeonRed.copy(alpha = 0.3f),
        focusedContainerColor = Color(0xFF0F0404),
        unfocusedContainerColor = Color(0xFF0A0202)
    )

    fun attemptPair() {
        if (username.isBlank() || password.isBlank()) {
            errorMessage = UiText.get(currentLanguage, "login_required")
            return
        }

        // Check 15-day single account rule on device IMEI
        when (val result = deviceManager.checkAccountAccess(username, password)) {
            is DeviceLockResult.Blocked -> {
                // This phone already paired with another username / password: say which one is wrong.
                val bn = currentLanguage == com.example.model.IndianLanguage.BENGALI
                val (title, msg) = when {
                    result.usernameOk && !result.passwordOk -> if (bn)
                        "ভুল পাসওয়ার্ড" to "ইউজারনেম ঠিক আছে, কিন্তু পাসওয়ার্ড ভুল। প্রথমবার যে পাসওয়ার্ড দিয়ে পেয়ারিং হয়েছিল ঠিক সেটাই লিখুন।"
                    else
                        "Wrong password" to "The username is correct but the password is wrong. Type the password used for the first pairing."
                    !result.usernameOk && result.passwordOk -> if (bn)
                        "ভুল ইউজারনেম" to "পাসওয়ার্ড ঠিক আছে, কিন্তু ইউজারনেম ভুল। প্রথমবার যে ইউজারনেম দিয়ে পেয়ারিং হয়েছিল ঠিক সেটাই লিখুন।"
                    else
                        "Wrong username" to "The password is correct but the username is wrong. Type the username used for the first pairing."
                    else -> if (bn)
                        "ইউজারনেম ও পাসওয়ার্ড ভুল" to "দুটোই আগের সাথে মেলেনি। প্রথমবার যেটা দিয়ে পেয়ারিং হয়েছিল ঠিক সেটাই লিখুন।"
                    else
                        "Wrong username and password" to "Neither matches the first pairing. Type exactly the same ones."
                }
                errorMessage = title
                wrongPopup = title to msg
            }
            is DeviceLockResult.Allowed -> {
                onLoginSuccess(username.trim(), password.trim())
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BlackBackground)
            .testTag("login_screen_container")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Language selector top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    OutlinedButton(
                        onClick = { showLanguageMenu = true },
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonRed),
                        modifier = Modifier.testTag("language_selector_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = "Language",
                            tint = NeonRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = currentLanguage.nativeName,
                            fontSize = 13.sp,
                            color = NeonRed,
                            fontWeight = FontWeight.SemiBold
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
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = lang.nativeName,
                                            color = if (lang == currentLanguage) NeonRed else Color.White,
                                            fontWeight = if (lang == currentLanguage) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 14.sp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "(${lang.displayName})",
                                            color = TextMuted,
                                            fontSize = 12.sp
                                        )
                                    }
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

            Spacer(modifier = Modifier.height(16.dp))

            // Shield / Secure Node Icon
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF3B0000), Color(0xFF100000), BlackBackground)
                        )
                    )
                    .border(2.dp, NeonRed, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = "Security Node",
                    tint = NeonRedBright,
                    modifier = Modifier.size(42.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = AppStrings.get(currentLanguage, "app_title"),
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = NeonRedBright,
                letterSpacing = 2.sp,
                fontFamily = FontFamily.Monospace
            )

            Text(
                text = AppStrings.get(currentLanguage, "tagline"),
                fontSize = 12.sp,
                color = TextSecondary,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Hardware IMEI & Lock status card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF120303),
                border = androidx.compose.foundation.BorderStroke(1.dp, NeonRed.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "IMEI",
                            tint = NeonRed,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = AppStrings.get(currentLanguage, "imei_detected"),
                            color = NeonRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "••••${detectedImei.takeLast(4)}",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 2.dp, start = 22.dp)
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (boundUser != null) {
                            "${UiText.get(currentLanguage, "bound_to")}: $boundUser • ${UiText.get(currentLanguage, "policy_enforced")}"
                        } else {
                            AppStrings.get(currentLanguage, "lock_warning")
                        },
                        color = TextMuted,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(start = 22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Inputs with black background and red text
            Text(
                text = AppStrings.get(currentLanguage, "login_title"),
                color = NeonRedBright,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )

            OutlinedTextField(
                value = username,
                onValueChange = {
                    username = it
                    errorMessage = null
                },
                label = { Text(AppStrings.get(currentLanguage, "username_label")) },
                placeholder = { Text(AppStrings.get(currentLanguage, "username_hint")) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Username"
                    )
                },
                singleLine = true,
                colors = redInputColors,
                shape = RoundedCornerShape(10.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("username_input")
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    errorMessage = null
                },
                label = { Text(AppStrings.get(currentLanguage, "password_label")) },
                placeholder = { Text(AppStrings.get(currentLanguage, "password_hint")) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.VpnKey,
                        contentDescription = "Password"
                    )
                },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                colors = redInputColors,
                shape = RoundedCornerShape(10.dp),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { attemptPair() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("password_input")
            )

            AnimatedVisibility(
                visible = errorMessage != null,
                enter = fadeIn() + slideInVertically()
            ) {
                errorMessage?.let {
                    Text(
                        text = it,
                        color = NeonRedBright,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Primary Pairing Button
            Button(
                onClick = { attemptPair() },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonRed,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("pair_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = AppStrings.get(currentLanguage, "pair_btn"),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Spacer(modifier = Modifier.height(24.dp))

            // Core Rule Notice Box
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF0D0D12),
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkSurfaceBorder)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Core Rule",
                        tint = NeonRed,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = AppStrings.get(currentLanguage, "locked_banner"),
                        color = TextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        // 15-Day Blocked Alert Dialog
        wrongPopup?.let { (t, m) ->
            AlertDialog(
                onDismissRequest = { wrongPopup = null },
                title = { Text(text = t, color = NeonRed, fontWeight = FontWeight.Bold) },
                text = { Text(text = m, fontSize = 14.sp, lineHeight = 20.sp) },
                confirmButton = {
                    Button(
                        onClick = { wrongPopup = null },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonRed)
                    ) {
                        Text(UiText.get(currentLanguage, "ok"))
                    }
                }
            )
        }

        if (blockedInfo != null) {
            val blocked = blockedInfo!!
            AlertDialog(
                onDismissRequest = { blockedInfo = null },
                containerColor = Color(0xFF140404),
                titleContentColor = NeonRedBright,
                textContentColor = Color.White,
                icon = {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Lock",
                        tint = NeonRedBright,
                        modifier = Modifier.size(36.dp)
                    )
                },
                title = {
                    Text(
                        text = AppStrings.get(currentLanguage, "lock_active_title"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                },
                text = {
                    Column {
                        Text(
                            text = String.format(
                                AppStrings.get(currentLanguage, "lock_active_msg"),
                                blocked.boundUsername,
                                blocked.daysRemaining
                            ),
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "${UiText.get(currentLanguage, "dev_id")}: ••••${detectedImei.takeLast(4)}",
                            fontSize = 11.sp,
                            color = TextMuted,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "${UiText.get(currentLanguage, "lock_expiry")}: ${blocked.expiryDateStr}",
                            fontSize = 11.sp,
                            color = NeonRed,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { blockedInfo = null },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonRed)
                    ) {
                        Text(UiText.get(currentLanguage, "ok"))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            deviceManager.resetLockForTesting()
                            blockedInfo = null
                            errorMessage = "15-day device lock reset for testing."
                        }
                    ) {
                        Text(
                            text = AppStrings.get(currentLanguage, "test_override"),
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            )
        }
    }
}
