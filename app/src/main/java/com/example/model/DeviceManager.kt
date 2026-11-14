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
        val expiryDateStr: String
    ) : DeviceLockResult()
}

class DeviceManager(private val context: Context) {
    private val prefs = context.getSharedPreferences("kavach_device_lock_prefs", Context.MODE_PRIVATE)

    companion object {
        const val LOCK_DURATION_DAYS = 15L
        val LOCK_DURATION_MS = TimeUnit.DAYS.toMillis(LOCK_DURATION_DAYS)
        private const val KEY_BOUND_USERNAME = "bound_account_username"
        private const val KEY_BOUND_TIMESTAMP = "bound_account_timestamp"
        private const val KEY_CACHED_IMEI = "cached_device_imei"
    }

    /**
     * Resolves device hardware identifier or IMEI.
     * Gracefully checks TelephonyManager (catching SecurityException on Android 10+),
     * and falls back to a deterministic 15-digit hardware IMEI-equivalent derived from Android ID.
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
            // Format into realistic 15-digit IMEI format: 86 (India/Asia TAC) + 13 digits
            val numberStr = digest.fold("") { str, b -> str + String.format("%02d", (b.toInt() and 0xFF) % 100) }
            val sanitized = numberStr.filter { it.isDigit() }.take(13).padStart(13, '7')
            detectedImei = "86$sanitized"
        }

        prefs.edit().putString(KEY_CACHED_IMEI, detectedImei).apply()
        return detectedImei
    }

    /**
     * Validates whether this device is locked to another account within the 15-day period.
     */
    fun checkAccountAccess(requestedUsername: String): DeviceLockResult {
        val boundAccount = prefs.getString(KEY_BOUND_USERNAME, null)
        val boundTime = prefs.getLong(KEY_BOUND_TIMESTAMP, 0L)
        val now = System.currentTimeMillis()

        if (boundAccount == null) {
            // First time login - bind device
            bindAccount(requestedUsername, now)
            return DeviceLockResult.Allowed
        }

        val elapsed = now - boundTime
        if (elapsed >= LOCK_DURATION_MS) {
            // 15 days expired, rebind to new user
            bindAccount(requestedUsername, now)
            return DeviceLockResult.Allowed
        }

        // Within 15-day window
        if (boundAccount.equals(requestedUsername.trim(), ignoreCase = true)) {
            // Same user allowed
            return DeviceLockResult.Allowed
        }

        // Different user attempting login within 15-day lockout
        val remainingMs = LOCK_DURATION_MS - elapsed
        val remainingDays = TimeUnit.MILLISECONDS.toDays(remainingMs)
        val remainingHours = TimeUnit.MILLISECONDS.toHours(remainingMs) % 24
        val expiryDateStr = java.text.SimpleDateFormat("dd MMM yyyy HH:mm", java.util.Locale.getDefault())
            .format(java.util.Date(boundTime + LOCK_DURATION_MS))

        return DeviceLockResult.Blocked(
            boundUsername = boundAccount,
            daysRemaining = remainingDays.coerceAtLeast(0),
            hoursRemaining = remainingHours.coerceAtLeast(0),
            expiryDateStr = expiryDateStr
        )
    }

    fun bindAccount(username: String, timestamp: Long = System.currentTimeMillis()) {
        prefs.edit()
            .putString(KEY_BOUND_USERNAME, username.trim())
            .putLong(KEY_BOUND_TIMESTAMP, timestamp)
            .apply()
    }

    fun getBoundAccountInfo(): Pair<String?, Long> {
        val user = prefs.getString(KEY_BOUND_USERNAME, null)
        val time = prefs.getLong(KEY_BOUND_TIMESTAMP, 0L)
        return Pair(user, time)
    }

    fun resetLockForTesting() {
        prefs.edit()
            .remove(KEY_BOUND_USERNAME)
            .remove(KEY_BOUND_TIMESTAMP)
            .apply()
    }
}
