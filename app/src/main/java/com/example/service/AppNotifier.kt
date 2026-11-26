package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import com.example.MainActivity

/** Is the app on the screen right now? Is it shown as the small floating (picture-in-picture) window? */
object AppState {
    @Volatile var visible = false
    var inPip by mutableStateOf(false)
}

/**
 * Missed calls and new messages while the app is NOT on the screen.
 * One notification that shows the COUNTS ("Missed calls: 2 • New messages: 5"), also on the lock screen.
 * The message text itself is never shown there. The notification sound is the phone's own
 * notification sound, so silent / vibrate mode and Do Not Disturb are respected by Android.
 */
object AppNotifier {
    private const val CHANNEL = "kavach_alerts_v2"
    private const val ID_SUMMARY = 4720
    private var missed = 0
    private var messages = 0
    private var peer = ""

    private fun lang(ctx: Context) = ctx.getSharedPreferences("kavach_prefs", Context.MODE_PRIVATE)
        .getString("lang_code", "en") ?: "en"

    private fun open(ctx: Context): PendingIntent {
        val i = Intent(ctx, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(ctx, 20, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    @Synchronized
    private fun postSummary(ctx: Context) {
        try {
            val l = lang(ctx)
            val parts = ArrayList<String>()
            if (missed > 0) parts.add(String.format(NotifText.getMore(l, NotifText.MISSED_N), missed))
            if (messages > 0) parts.add(String.format(NotifText.getMore(l, NotifText.MSG_N), messages))
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= 26) {
                nm.createNotificationChannel(
                    NotificationChannel(CHANNEL, "Kavach messages and missed calls", NotificationManager.IMPORTANCE_HIGH).apply {
                        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    }
                )
            }
            val n = NotificationCompat.Builder(ctx, CHANNEL)
                .setSmallIcon(if (missed > 0 && messages == 0) android.R.drawable.sym_call_missed else android.R.drawable.stat_notify_chat)
                .setContentTitle(if (peer.isNotEmpty()) peer else "Kavach P2P")
                .setContentText(parts.joinToString(" • "))
                .setNumber(missed + messages)
                .setCategory(if (messages > 0) NotificationCompat.CATEGORY_MESSAGE else NotificationCompat.CATEGORY_MISSED_CALL)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)   // only the counts, never the message text
                .setAutoCancel(true)
                .setContentIntent(open(ctx))
                .build()
            nm.notify(ID_SUMMARY, n)
        } catch (_: Throwable) {
        }
    }

    /** The phone's own notification sound (silent when the phone is silent / in Do Not Disturb). */
    fun playMessageSound(ctx: Context) {
        try {
            val am = ctx.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
            if (am.ringerMode != android.media.AudioManager.RINGER_MODE_NORMAL) return
            val uri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
            val r = android.media.RingtoneManager.getRingtone(ctx, uri) ?: return
            r.setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            r.play()
        } catch (_: Throwable) {
        }
    }

    fun missedCall(ctx: Context, who: String) {
        if (AppState.visible) return
        synchronized(this) { missed++; peer = who }
        postSummary(ctx)
    }

    fun newMessage(ctx: Context, who: String, inCall: Boolean) {
        if (AppState.visible) {
            if (!inCall) playMessageSound(ctx)
            return
        }
        synchronized(this) { messages++; peer = who }
        postSummary(ctx)
    }

    /** Called when the app comes to the screen: the person has now seen everything. */
    @Synchronized
    fun clear(ctx: Context) {
        missed = 0
        messages = 0
        try {
            (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(ID_SUMMARY)
        } catch (_: Throwable) {
        }
    }
}

/** Opens the phone maker's own "Auto-start" page (Xiaomi, Samsung, Oppo, Vivo ...), if the phone has one. */
object AutoStartHelper {
    private val targets = listOf(
        "xiaomi" to ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
        "redmi" to ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
        "poco" to ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
        "samsung" to ComponentName("com.samsung.android.lool", "com.samsung.android.sm.ui.battery.BatteryActivity"),
        "oppo" to ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
        "realme" to ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
        "vivo" to ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
        "iqoo" to ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
        "huawei" to ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
        "honor" to ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
        "oneplus" to ComponentName("com.oneplus.security", "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity")
    )

    private fun target(): ComponentName? {
        val maker = Build.MANUFACTURER.lowercase()
        return targets.firstOrNull { maker.contains(it.first) }?.second
    }

    /** True only on phones that have such a page (a Motorola / Pixel phone has none). */
    fun isNeeded(): Boolean = target() != null

    fun open(ctx: Context): Boolean {
        val c = target() ?: return false
        return try {
            ctx.startActivity(Intent().setComponent(c).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (_: Throwable) {
            false
        }
    }
}
