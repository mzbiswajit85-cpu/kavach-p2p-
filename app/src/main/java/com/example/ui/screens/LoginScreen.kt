package com.example.ui.screens

import com.example.ui.theme.EmeraldGreen
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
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
import com.example.ui.theme.TextPrimary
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
    // only the phone's own keyboard may be used to type the username / password
    val kbOk = com.example.service.rememberSystemKeyboardOk()
    var blockedInfo by remember { mutableStateOf<DeviceLockResult.Blocked?>(null) }
    // pop-up: "Wrong password" / "Wrong username" (title, message)
    var wrongPopup by remember { mutableStateOf<Pair<String, String>?>(null) }
    // wrong username / password tries in a row; from the 3rd one the pop-up also offers "Reset"
    var wrongCount by remember { mutableStateOf(0) }
    val appContext = androidx.compose.ui.platform.LocalContext.current
    var showLanguageMenu by remember { mutableStateOf(false) }

    val detectedImei = remember { deviceManager.getDeviceImei() }
    val (boundUser, _) = remember { deviceManager.getBoundAccountInfo() }

    val redInputColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = com.example.ui.components.KNavy,
        unfocusedTextColor = com.example.ui.components.KNavy,
        cursorColor = com.example.ui.components.KBrandBlue,
        focusedBorderColor = com.example.ui.components.KBrandBlue,
        unfocusedBorderColor = com.example.ui.components.KBorder,
        focusedLabelColor = com.example.ui.components.KBrandBlue,
        unfocusedLabelColor = com.example.ui.components.KSlate,
        focusedPlaceholderColor = Color(0xFF7D89A8),
        unfocusedPlaceholderColor = Color(0xFF7D89A8),
        focusedContainerColor = Color(0xFFF9FBFF),
        unfocusedContainerColor = Color(0xFFF9FBFF)
    )

    fun attemptPair() {
        if (!kbOk) return
        if (username.isBlank() || password.isBlank()) {
            errorMessage = UiText.get(currentLanguage, "login_required")
            return
        }

        // Check 15-day single account rule on device IMEI
        when (val result = deviceManager.checkAccountAccess(username, password)) {
            is DeviceLockResult.Blocked -> {
                // This phone already paired with another username / password: say which one is wrong.
                val (kTitle, kMsg) = when {
                    result.usernameOk && !result.passwordOk -> "wrong_password" to "wrong_password_msg"
                    !result.usernameOk && result.passwordOk -> "wrong_username" to "wrong_username_msg"
                    else -> "wrong_both" to "wrong_both_msg"
                }
                val title = UiText.get(currentLanguage, kTitle)
                val msg = UiText.get(currentLanguage, kMsg)
                errorMessage = title
                wrongCount += 1
                wrongPopup = title to msg
            }
            is DeviceLockResult.Allowed -> {
                wrongCount = 0
                // The very first username + password are saved on this phone RIGHT AWAY (as hashes),
                // whether or not a pairing happens. From then on every login must match them,
                // until the 15 days pass or "Reset" (clear all data) is used.
                deviceManager.bindIfNeeded(username, password)
                onLoginSuccess(username.trim(), password.trim())
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("login_screen_container")
    ) {
        // The background picture lives INSIDE the scrolling area, so it is part of the page:
        // nothing "floats" above it any more. When everything fits, the page does not scroll at all.
        val loginBgId = com.example.ui.components.rememberDrawableId("user_login_background")
        androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val pageHeight = maxHeight
        val pageScroll = rememberScrollState()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(pageScroll, enabled = pageScroll.maxValue > 0)
        ) {
        Box(modifier = Modifier.fillMaxWidth().heightIn(min = pageHeight)) {
        if (loginBgId != 0) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(id = loginBgId),
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.matchParentSize()
            )
        } else {
            com.example.ui.components.KavachAmbientBackground(
                modifier = Modifier.matchParentSize(),
                showBottomWave = false
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Language pill (top right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White,
                        border = androidx.compose.foundation.BorderStroke(1.dp, com.example.ui.components.KBorder),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { showLanguageMenu = true }
                            .testTag("language_selector_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = "Language",
                                tint = com.example.ui.components.KBrandBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = currentLanguage.nativeName,
                                fontSize = 13.sp,
                                color = com.example.ui.components.KNavy,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = com.example.ui.components.KSlate,
                                modifier = Modifier.size(18.dp)
                            )
                        }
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
                                            color = if (lang == currentLanguage) EmeraldGreen else TextPrimary,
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

            if (loginBgId != 0) {
                // leave the space where the picture shows the logo + title + tagline
                val screenH = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
                Spacer(modifier = Modifier.height((screenH * 0.375f - 78f).coerceAtLeast(120f).dp))
            } else {
                Spacer(modifier = Modifier.height(4.dp))

                // Glowing shield + padlock emblem
                com.example.ui.components.KavachOrb(
                    drawableName = "user_hero_shield",
                    fallbackIcon = Icons.Default.Security,
                    size = 170.dp,
                    modifier = Modifier.width(210.dp).height(174.dp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                // "Kavach P2P": last word in violet
                val appTitle = AppStrings.get(currentLanguage, "app_title")
                val cut = appTitle.trim().lastIndexOf(' ')
                Text(
                    text = androidx.compose.ui.text.buildAnnotatedString {
                        if (cut > 0) {
                            withStyle(SpanStyle(color = com.example.ui.components.KNavy)) {
                                append(appTitle.trim().substring(0, cut + 1))
                            }
                            withStyle(SpanStyle(color = com.example.ui.components.KBrandViolet)) {
                                append(appTitle.trim().substring(cut + 1))
                            }
                        } else {
                            withStyle(SpanStyle(color = com.example.ui.components.KNavy)) {
                                append(appTitle)
                            }
                        }
                    },
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = AppStrings.get(currentLanguage, "tagline"),
                    fontSize = 15.sp,
                    color = com.example.ui.components.KSlate,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .width(110.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(Color(0xFF28B5F5), com.example.ui.components.KBrandViolet)))
                )

            }

            Spacer(modifier = Modifier.height(22.dp))

            // Authentication & Pairing card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                border = androidx.compose.foundation.BorderStroke(1.dp, com.example.ui.components.KBorder),
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.horizontalGradient(listOf(Color(0xFFEAF2FF), Color(0xFFF3EBFF))))
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Brush.linearGradient(listOf(com.example.ui.components.KBrandBlue, com.example.ui.components.KBrandViolet))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = AppStrings.get(currentLanguage, "login_title"),
                            color = com.example.ui.components.KNavy,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }

                    Column(modifier = Modifier.padding(18.dp)) {
                        if (!kbOk) com.example.service.KeyboardBlockedNotice(currentLanguage)

                        OutlinedTextField(
                            enabled = kbOk,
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
                                    contentDescription = "Username",
                                    tint = com.example.ui.components.KBrandBlue
                                )
                            },
                            singleLine = true,
                            colors = redInputColors,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("username_input")
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        var passwordVisible by remember { mutableStateOf(false) }
                        OutlinedTextField(
                            enabled = kbOk,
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
                                    contentDescription = "Password",
                                    tint = com.example.ui.components.KBrandViolet
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = "Show or hide password",
                                        tint = com.example.ui.components.KSlate
                                    )
                                }
                            },
                            singleLine = true,
                            visualTransformation = if (passwordVisible) androidx.compose.ui.text.input.VisualTransformation.None else PasswordVisualTransformation(),
                            colors = redInputColors,
                            shape = RoundedCornerShape(16.dp),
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

                        Spacer(modifier = Modifier.height(18.dp))

                        // Primary pairing button (blue -> violet)
                        com.example.ui.components.KavachGradientPill(
                            text = AppStrings.get(currentLanguage, "pair_btn"),
                            icon = Icons.Default.Lock,
                            onClick = { attemptPair() },
                            enabled = kbOk,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("pair_button")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Hardware IMEI & Lock status card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = androidx.compose.foundation.BorderStroke(1.dp, com.example.ui.components.KBorder),
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "IMEI",
                            tint = com.example.ui.components.KBrandBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = AppStrings.get(currentLanguage, "imei_detected"),
                            color = com.example.ui.components.KBrandBlue,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "••••${detectedImei.takeLast(4)}",
                        color = TextPrimary,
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
        }
        }   // end of picture+content box
        }   // end of scrolling box (picture + content move together)
        }   // end of BoxWithConstraints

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
                },
                dismissButton = if (wrongCount >= 3) {
                    {
                        androidx.compose.material3.TextButton(
                            onClick = {
                                // same as phone Settings > App > Storage > Clear all data:
                                // everything of this app is wiped and the app closes
                                try {
                                    (appContext.getSystemService(android.content.Context.ACTIVITY_SERVICE)
                                            as android.app.ActivityManager).clearApplicationUserData()
                                } catch (_: Exception) {
                                }
                            }
                        ) {
                            Text(
                                text = when (currentLanguage.code) {
                                    "hi" -> "रीसेट"
                                    "bn" -> "রিসেট"
                                    "te" -> "రీసెట్"
                                    "ta" -> "ரீசெட்"
                                    "mr" -> "रीसेट"
                                    "gu" -> "રીસેટ"
                                    "kn" -> "ರೀಸೆಟ್"
                                    "ml" -> "റീസെറ്റ്"
                                    "pa" -> "ਰੀਸੈੱਟ"
                                    "or" -> "ରିସେଟ୍"
                                    else -> "Reset"
                                },
                                color = NeonRed,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else null
            )
        }

        if (blockedInfo != null) {
            val blocked = blockedInfo!!
            AlertDialog(
                onDismissRequest = { blockedInfo = null },
                containerColor = Color(0xFFFFFFFF),
                titleContentColor = NeonRedBright,
                textContentColor = TextPrimary,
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
