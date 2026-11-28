package com.example.service

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.IndianLanguage
import com.example.model.UiText
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.NeonRed
import kotlinx.coroutines.delay

/**
 * Only the phone's own (default / pre-installed) keyboard may be used to type the username,
 * the password and chat messages. A keyboard the user installed later (third-party) could record
 * what is typed, so while one is active the typing fields stay locked and a message asks the
 * user to switch back to the phone's default keyboard.
 */
object KeyboardGuard {
    /** Well-known keyboards that ship with phones (some phones list them as normal apps). */
    private val TRUSTED_PACKAGES = setOf(
        "com.google.android.inputmethod.latin",   // Gboard
        "com.android.inputmethod.latin",          // Android (AOSP) keyboard
        "com.samsung.android.honeyboard",         // Samsung keyboard
        "com.sec.android.inputmethod",            // older Samsung keyboard
        "com.miui.securityinputmethod",           // Xiaomi secure keyboard
        "com.baidu.input_mi",                     // Xiaomi keyboard
        "com.sohu.inputmethod.sogou.xiaomi",      // Xiaomi keyboard
        "com.oppo.ime", "com.coloros.ime",        // Oppo / Realme
        "com.vivo.ime", "com.vivo.upslide",       // Vivo
        "com.motorola.inputmethod",               // Motorola
        "com.huawei.ohos.inputmethod"             // Huawei
    )

    /** true = the active keyboard is the phone's own one (or it cannot be told: then we allow). */
    fun isSystemKeyboardActive(ctx: Context): Boolean {
        return try {
            val id = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
                ?: return true
            val pkg = id.substringBefore('/')
            if (pkg in TRUSTED_PACKAGES) return true
            val info = ctx.packageManager.getApplicationInfo(pkg, 0)
            (info.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0
        } catch (_: Exception) {
            true
        }
    }

    /** Shows Android's own "choose keyboard" list; falls back to the keyboard settings page. */
    fun openKeyboardChooser(ctx: Context) {
        try {
            val imm = ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        } catch (_: Exception) {
            try {
                ctx.startActivity(
                    Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Exception) {
            }
        }
    }
}

/** true while the phone's own keyboard is active. Re-checked every second. */
@Composable
fun rememberSystemKeyboardOk(): Boolean {
    val ctx = LocalContext.current
    var ok by remember { mutableStateOf(KeyboardGuard.isSystemKeyboardActive(ctx)) }
    LaunchedEffect(Unit) {
        while (true) {
            ok = KeyboardGuard.isSystemKeyboardActive(ctx)
            delay(1000)
        }
    }
    return ok
}

/** Red box shown instead of the typing fields while a third-party keyboard is active. */
@Composable
fun KeyboardBlockedNotice(lang: IndianLanguage) {
    val ctx = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .background(Color(0xFFFDECEC), RoundedCornerShape(10.dp))
            .border(1.dp, NeonRed, RoundedCornerShape(10.dp))
            .padding(12.dp)
    ) {
        Text(
            text = UiText.get(lang, "keyboard_blocked_msg"),
            color = TextPrimary,
            fontSize = 13.sp,
            lineHeight = 18.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = { KeyboardGuard.openKeyboardChooser(ctx) },
            colors = ButtonDefaults.buttonColors(containerColor = NeonRed, contentColor = Color.White)
        ) {
            Text(UiText.get(lang, "keyboard_open_settings"))
        }
    }
}
