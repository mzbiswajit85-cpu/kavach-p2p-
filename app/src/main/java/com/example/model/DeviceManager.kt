package com.example.model

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.telephony.TelephonyManager
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

sealed class DeviceLockResult {
    data object Allowed : DeviceLockResult()
    data class Blocked(
        val boundUsername: String,
        val daysRemaining: Long,
        val hoursRemaining: Long,
        val expiryDateStr: String,
        /** typed username is the saved one */
        val usernameOk: Boolean = false,
        /** typed password is the saved one (false when unknown) */
        val passwordOk: Boolean = false
    ) : DeviceLockResult()
}

class DeviceManager(private val context: Context) {
    private val prefs = context.getSharedPreferences("kavach_device_lock_prefs", Context.MODE_PRIVATE)

    companion object {
        const val LOCK_DURATION_DAYS = 15L
        val LOCK_DURATION_MS = TimeUnit.DAYS.toMillis(LOCK_DURATION_DAYS)

        // The username and password are NEVER stored as text any more - only one-way hashes.
        private const val KEY_USER_HASH = "bound_user_hash"
        private const val KEY_FULL_HASH = "bound_user_password_hash"
        private const val KEY_PASS_HASH = "bound_password_only_hash"
        private const val KEY_BOUND_TIMESTAMP = "bound_account_timestamp"
        private const val KEY_CACHED_IMEI = "cached_device_imei"

        /** What the screens show instead of the real account name. */
        const val HIDDEN_ACCOUNT = "••••••••"
    }

    private fun sha256(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun userHash(username: String) =
        sha256("kavach-lock-user:${username.trim().lowercase()}")

    private fun passHash(password: String) =
        sha256("kavach-lock-pass:${password.trim()}")

    private fun fullHash(username: String, password: String) =
        sha256("kavach-lock-full:${username.trim().lowercase()}:${password.trim()}")

    /**
     * Resolves a device identifier. Real IMEI cannot be read on Android 10+, so an app-generated
     * 15-digit device id (derived from Android ID) is used.
     */
    @SuppressLint("HardwareIds")
    fun getDeviceImei(): String {
        prefs.getString(KEY_CACHED_IMEI, null)?.let { return it }

        var detectedImei: String? = null
        try {
            val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            if (telephonyManager != null && Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                @Suppress("DEPRECATION")
                detectedImei = telephonyManager.deviceId
            }
        } catch (_: SecurityException) {
            // Android 10+ blocks IMEI access to non-system apps
        } catch (_: Exception) {
            // Ignore
        }

        if (detectedImei.isNullOrEmpty()) {
            val androidId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: "UNKNOWN_DEVICE"
            val raw = "${Build.MANUFACTURER}_${Build.MODEL}_$androidId"
            val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
            val numberStr = digest.fold("") { str, b -> str + String.format("%02d", (b.toInt() and 0xFF) % 100) }
            val sanitized = numberStr.filter { it.isDigit() }.take(13).padStart(13, '7')
            detectedImei = "86$sanitized"
        }

        prefs.edit().putString(KEY_CACHED_IMEI, detectedImei).apply()
        return detectedImei
    }

    /**
     * Validates whether this device may log in with this account.
     * Within 15 days the device is tied to ONE account = username + password together.
     * (An empty [password] only checks the username - kept so older screens still compile.)
     */
    fun checkAccountAccess(requestedUsername: String, password: String = ""): DeviceLockResult {
        val boundUserHash = prefs.getString(KEY_USER_HASH, null)
        val boundTime = prefs.getLong(KEY_BOUND_TIMESTAMP, 0L)
        val now = System.currentTimeMillis()

        if (boundUserHash == null) {
            // First time login: NOT saved yet. It is saved by bindIfNeeded() only after the pairing
            // really succeeded, so a typing mistake on the very first entry is never remembered.
            return DeviceLockResult.Allowed
        }

        val elapsed = now - boundTime
        if (elapsed >= LOCK_DURATION_MS) {
            // 15 days expired: the new account is saved after its pairing succeeds (bindIfNeeded)
            return DeviceLockResult.Allowed
        }

        // Within the 15-day window
        if (boundUserHash == userHash(requestedUsername)) {
            if (password.isEmpty()) return DeviceLockResult.Allowed
            val boundFull = prefs.getString(KEY_FULL_HASH, null)
            if (boundFull == null) {
                // account was bound before passwords were checked: remember the password now
                prefs.edit()
                    .putString(KEY_FULL_HASH, fullHash(requestedUsername, password))
                    .putString(KEY_PASS_HASH, passHash(password))
                    .apply()
                return DeviceLockResult.Allowed
            }
            if (boundFull == fullHash(requestedUsername, password)) return DeviceLockResult.Allowed
        }

        // Different username, or same username with a different password
        val remainingMs = LOCK_DURATION_MS - elapsed
        val remainingDays = TimeUnit.MILLISECONDS.toDays(remainingMs)
        val remainingHours = TimeUnit.MILLISECONDS.toHours(remainingMs) % 24
        val expiryDateStr = java.text.SimpleDateFormat("dd MMM yyyy HH:mm", java.util.Locale.getDefault())
            .format(java.util.Date(boundTime + LOCK_DURATION_MS))

        // Which of the two is wrong? (so the screen can say "wrong password" / "wrong username")
        val savedPass = prefs.getString(KEY_PASS_HASH, null)
        return DeviceLockResult.Blocked(
            boundUsername = HIDDEN_ACCOUNT,
            daysRemaining = remainingDays.coerceAtLeast(0),
            hoursRemaining = remainingHours.coerceAtLeast(0),
            expiryDateStr = expiryDateStr,
            usernameOk = boundUserHash == userHash(requestedUsername),
            passwordOk = savedPass != null && password.isNotEmpty() && savedPass == passHash(password)
        )
    }

    /**
     * Call when the pairing with the other phone has SUCCEEDED. Saves this username + password
     * (as one-way hashes) on this phone - unless it is already saved and still valid.
     */
    fun bindIfNeeded(username: String, password: String) {
        val boundUserHash = prefs.getString(KEY_USER_HASH, null)
        val boundTime = prefs.getLong(KEY_BOUND_TIMESTAMP, 0L)
        val now = System.currentTimeMillis()
        if (boundUserHash == null || now - boundTime >= LOCK_DURATION_MS) {
            bindAccount(username, password, now)
        }
    }

    fun bindAccount(username: String, password: String = "", timestamp: Long = System.currentTimeMillis()) {
        val editor = prefs.edit()
            .putString(KEY_USER_HASH, userHash(username))
            .putLong(KEY_BOUND_TIMESTAMP, timestamp)
            .remove("bound_account_username")   // old versions stored the name as text
        if (password.isNotEmpty()) {
            editor.putString(KEY_FULL_HASH, fullHash(username, password))
                .putString(KEY_PASS_HASH, passHash(password))
        } else {
            editor.remove(KEY_FULL_HASH).remove(KEY_PASS_HASH)
        }
        editor.apply()
    }

    /** The account name is never shown: screens get "••••••••" instead. */
    fun getBoundAccountInfo(): Pair<String?, Long> {
        val bound = prefs.getString(KEY_USER_HASH, null)
        val time = prefs.getLong(KEY_BOUND_TIMESTAMP, 0L)
        return Pair(if (bound != null) HIDDEN_ACCOUNT else null, time)
    }

    fun resetLockForTesting() {
        prefs.edit()
            .remove(KEY_USER_HASH)
            .remove(KEY_FULL_HASH)
            .remove(KEY_PASS_HASH)
            .remove("bound_account_username")
            .remove(KEY_BOUND_TIMESTAMP)
            .apply()
    }
}
