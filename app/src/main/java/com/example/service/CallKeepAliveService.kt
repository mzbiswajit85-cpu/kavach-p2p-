package com.example.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.model.CallStatus
import com.example.model.CallType
import com.example.model.P2pConnectionStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Keeps ONE P2pEngine alive for the whole process, so the connection does not die when the
 * screen / activity goes away (the engine used to be created inside the activity).
 */
object EngineHolder {
    @Volatile private var engine: P2pEngine? = null

    fun get(context: Context): P2pEngine = engine ?: synchronized(this) {
        engine ?: P2pEngine(context.applicationContext).also { engine = it }
    }

    fun peek(): P2pEngine? = engine
}

/**
 * Android "foreground service": a small, permanent notification.
 * It tells Android NOT to freeze or kill the app while it is in the background, so the
 * P2P connection, the microphone and the camera keep working when you open another app.
 *
 * The notification now follows the real state by itself (it listens to the engine, so it also
 * updates while the app is in the background):
 *   waiting for the other phone / connected / calling / in call (running timer)
 * and has buttons:  [Disconnect]  and, during a call, [Mute] [Loudspeaker] [End call].
 *
 * INCOMING call: a second, high-priority notification with a full-screen intent is shown, so the
 * call screen appears on top of the lock screen (ringtone plays from the engine). Buttons:
 * [Decline] and [Answer] (Answer asks to unlock the phone first).
 *
 * It runs only on the phone - it is not a server and costs nothing.
 */
class CallKeepAliveService : Service() {

    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null
    private val svcScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var stateJob: Job? = null
    private var foregroundStarted = false
    private var ringWake: PowerManager.WakeLock? = null

    // The Kavach shield picture for the permanent notification:
    //  1) the picture file you put in res/drawable (ic_notif_shield.png or ic_notif_shield.jpg), found by NAME;
    //  2) if that file is not there: the built-in copy stored as text in ShieldIconData.kt;
    //  3) if both fail: no big icon (the notification still works).
    private val shieldBitmap: Bitmap? by lazy {
        (loadShieldFromRes() ?: ShieldIconData.bitmap())?.let { fitShield(it) }
    }

    /** Never hand a big picture to the notification: at most 192 px on the long side. */
    private fun fitShield(src: Bitmap): Bitmap {
        val big = maxOf(src.width, src.height)
        if (big <= 192) return src
        val k = 192f / big
        return try {
            Bitmap.createScaledBitmap(
                src,
                (src.width * k).toInt().coerceAtLeast(1),
                (src.height * k).toInt().coerceAtLeast(1),
                true
            )
        } catch (_: Throwable) {
            src
        }
    }

    private fun loadShieldFromRes(): Bitmap? {
        try {
            val id = resources.getIdentifier("ic_notif_shield", "drawable", packageName)
            if (id == 0) return null
            // a big picture is shrunk while loading (a notification icon never needs more than ~256 px)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(resources, id, bounds)
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= 256 && bounds.outHeight / (sample * 2) >= 256) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            return BitmapFactory.decodeResource(resources, id, opts)
        } catch (_: Throwable) {
            return null
        }
    }

    /**
     * The small icon Android needs for every notification (status bar + the round icon at the left
     * of the notification). With HIDE_SMALL_ICON it is a completely transparent picture
     * (splash_icon_empty), so only the big shield inside the notification is seen.
     */
    private fun shieldSmallIcon(): Int {
        val name = if (HIDE_SMALL_ICON) "splash_icon_empty" else "ic_stat_shield"
        val id = resources.getIdentifier(name, "drawable", packageName)
        return if (id != 0) id else android.R.drawable.stat_sys_phone_call
    }

    /**
     * Android 12+ always draws a round background behind the small icon. When the icon is hidden
     * we paint that circle in the SAME colour as the notification card, so it blends in and
     * nothing is seen. Light mode: very light grey. Dark mode: dark grey.
     * (If it does not match exactly on your phone, change the two numbers below.)
     */
    private fun hiddenIconBlendColor(): Int {
        val night = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        return if (night) 0xFF2B2B2B.toInt() else 0xFFF2F2F2.toInt()
    }

    /** Lights the screen when a call comes in (also when the full-screen permission is missing). */
    @Suppress("DEPRECATION")
    private fun wakeScreen(on: Boolean) {
        try {
            if (on) {
                if (ringWake?.isHeld != true) {
                    val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                    ringWake = pm.newWakeLock(
                        PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP or
                            PowerManager.ON_AFTER_RELEASE,
                        "Kavach:ring"
                    ).apply {
                        setReferenceCounted(false)
                        acquire(45_000L)
                    }
                }
            } else if (ringWake?.isHeld == true) {
                ringWake?.release()
            }
        } catch (_: Throwable) {
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_DISCONNECT -> {
                EngineHolder.peek()?.disconnectSession()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_SPEAKER -> {
                EngineHolder.peek()?.toggleLoudspeaker()
                return START_NOT_STICKY
            }
            ACTION_MUTE -> {
                // microphone mute / unmute (audio AND video calls)
                EngineHolder.peek()?.toggleMicMute()
                return START_NOT_STICKY
            }
            ACTION_END_CALL -> {
                // "End call" / "Decline" button of the notification: only the call ends,
                // the P2P connection stays.
                EngineHolder.peek()?.endCall()
                if (!foregroundStarted) stopSelf()
                return START_NOT_STICKY
            }
        }
        try {
            startInForeground()
            foregroundStarted = true
        } catch (_: Throwable) {
            stopSelf()
            return START_NOT_STICKY
        }
        acquireLocks()
        observeEngine()
        return START_NOT_STICKY
    }

    private fun granted(p: String) =
        ContextCompat.checkSelfPermission(this, p) == PackageManager.PERMISSION_GRANTED

    private fun lang() = getSharedPreferences("kavach_prefs", Context.MODE_PRIVATE)
        .getString("lang_code", "en") ?: "en"

    private fun tr(i: Int) = NotifText.get(lang(), i)

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_CONN, "Kavach connection", NotificationManager.IMPORTANCE_LOW)
            )
            val incoming = NotificationChannel(
                CHANNEL_INCOMING, "Kavach incoming call", NotificationManager.IMPORTANCE_HIGH
            ).apply {
                // the ringtone is played by the engine itself, so the channel stays silent
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(incoming)
        }
    }

    private fun activityIntent(code: Int, incoming: Boolean, answer: Boolean): PendingIntent {
        val i = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        if (incoming) i.putExtra(MainActivity.EXTRA_INCOMING, true)
        if (answer) i.putExtra(MainActivity.EXTRA_ANSWER, true)
        return PendingIntent.getActivity(
            this, code, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun serviceIntent(code: Int, action: String): PendingIntent =
        PendingIntent.getService(
            this, code,
            Intent(this, CallKeepAliveService::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    /** The permanent notification, built from the CURRENT engine state. */
    private fun buildOngoingNotification(): Notification {
        createChannels()
        val e = EngineHolder.peek()
        val conn = e?.connectionStatus?.value ?: P2pConnectionStatus.PAIRING_HANDSHAKE
        val call = e?.callStatus?.value ?: CallStatus.IDLE
        val type = e?.callType?.value ?: CallType.NONE
        val video = type == CallType.VIDEO

        val text = when {
            call == CallStatus.CONNECTED ->
                if (video) tr(NotifText.VIDEO_ON) else tr(NotifText.AUDIO_ON)
            call == CallStatus.RINGING_OUTGOING -> tr(NotifText.CALLING)
            call == CallStatus.RINGING_INCOMING -> tr(NotifText.INCOMING)
            conn == P2pConnectionStatus.PAIRED_UNLOCKED -> tr(NotifText.CONNECTED)
            else -> tr(NotifText.WAITING)
        }

        val inCall = call == CallStatus.CONNECTED || call == CallStatus.RINGING_OUTGOING ||
            call == CallStatus.RINGING_INCOMING
        val peer = e?.peerUsername?.value.orEmpty()

        // Custom layout: name + timer on the left, round loudspeaker button (audio calls only)
        // and round red hang-up button (audio AND video calls) on the right, and a dark pill
        // with the word "Disconnect" underneath.
        val rv = RemoteViews(packageName, com.example.R.layout.notif_call)
        // the Kavach shield at the left (instead of the small round icon)
        val shield = shieldBitmap
        if (shield != null) {
            rv.setImageViewBitmap(com.example.R.id.n_shield, shield)
            rv.setViewVisibility(com.example.R.id.n_shield, View.VISIBLE)
        } else {
            rv.setViewVisibility(com.example.R.id.n_shield, View.GONE)
        }
        rv.setTextViewText(com.example.R.id.n_title, if (inCall && peer.isNotEmpty()) peer else "Kavach P2P")
        rv.setTextViewText(com.example.R.id.n_text, text)
        if (call == CallStatus.CONNECTED) {
            val seconds = e?.callDurationSeconds?.value ?: 0L
            rv.setViewVisibility(com.example.R.id.n_timer, View.VISIBLE)
            rv.setChronometer(
                com.example.R.id.n_timer,
                SystemClock.elapsedRealtime() - seconds * 1000L, null, true
            )
        } else {
            rv.setViewVisibility(com.example.R.id.n_timer, View.GONE)
        }
        val loud = e?.isLoudspeaker?.value == true
        rv.setInt(
            com.example.R.id.n_speaker, "setBackgroundResource",
            if (loud) com.example.R.drawable.notif_btn_green else com.example.R.drawable.notif_btn_gray
        )
        // icon colour: blue on the white button, white on the blue-violet "loudspeaker ON" button
        rv.setInt(
            com.example.R.id.n_speaker, "setColorFilter",
            if (loud) 0xFFFFFFFF.toInt() else 0xFF015FFC.toInt()
        )
        rv.setViewVisibility(
            com.example.R.id.n_speaker,
            if (inCall && !video) View.VISIBLE else View.GONE
        )
        // Mute button (audio AND video calls): white with a blue microphone = mic on,
        // blue-violet with a white "mic off" icon = muted
        val muted = e?.isMicMuted?.value == true
        rv.setImageViewResource(
            com.example.R.id.n_mute,
            if (muted) com.example.R.drawable.ic_notif_mic_off else com.example.R.drawable.ic_notif_mic
        )
        rv.setInt(
            com.example.R.id.n_mute, "setBackgroundResource",
            if (muted) com.example.R.drawable.notif_btn_green else com.example.R.drawable.notif_btn_gray
        )
        rv.setInt(
            com.example.R.id.n_mute, "setColorFilter",
            if (muted) 0xFFFFFFFF.toInt() else 0xFF015FFC.toInt()
        )
        rv.setViewVisibility(
            com.example.R.id.n_mute,
            if (call == CallStatus.CONNECTED) View.VISIBLE else View.GONE
        )
        rv.setViewVisibility(com.example.R.id.n_end, if (inCall) View.VISIBLE else View.GONE)
        rv.setTextViewText(com.example.R.id.n_disconnect, tr(NotifText.DISCONNECT))
        rv.setOnClickPendingIntent(com.example.R.id.n_mute, serviceIntent(6, ACTION_MUTE))
        rv.setOnClickPendingIntent(com.example.R.id.n_speaker, serviceIntent(5, ACTION_SPEAKER))
        rv.setOnClickPendingIntent(com.example.R.id.n_end, serviceIntent(2, ACTION_END_CALL))
        rv.setOnClickPendingIntent(com.example.R.id.n_disconnect, serviceIntent(1, ACTION_DISCONNECT))

        val builder = NotificationCompat.Builder(this, CHANNEL_CONN)
            .setSmallIcon(shieldSmallIcon())
            .setContentTitle("Kavach P2P")
            .setContentText(text)
        // Colour of the round background behind the small icon (Android 12+):
        //  - icon hidden  -> same colour as the notification card, so the circle blends in
        //  - icon visible -> the Kavach blue
        builder.setColor(
            if (HIDE_SMALL_ICON) hiddenIconBlendColor() else 0xFF015FFC.toInt()
        )
        // Use the custom RemoteViews directly. DecoratedCustomViewStyle adds
        // Android's app-icon/header area at the left of the notification card.
        return builder
            .setCustomContentView(rv)
            .setCustomBigContentView(rv)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setContentIntent(activityIntent(0, incoming = false, answer = false))
            .build()
    }

    /** High-priority "incoming call" notification (full-screen on the lock screen). */
    private fun buildIncomingNotification(): Notification {
        createChannels()
        val e = EngineHolder.peek()
        val video = e?.callType?.value == CallType.VIDEO
        val who = e?.peerUsername?.value ?: "Kavach P2P"
        val title = tr(NotifText.INCOMING)
        val kind = if (video) tr(NotifText.VIDEO) else tr(NotifText.AUDIO)
        val full = activityIntent(4, incoming = true, answer = false)

        // App-styled banner: soft blue-violet card, red round Decline + green round Answer
        val rv = RemoteViews(packageName, com.example.R.layout.notif_incoming)
        rv.setTextViewText(com.example.R.id.n_title, "$title • $who")
        rv.setTextViewText(com.example.R.id.n_text, kind)
        rv.setOnClickPendingIntent(com.example.R.id.n_decline, serviceIntent(2, ACTION_END_CALL))
        rv.setOnClickPendingIntent(com.example.R.id.n_answer, activityIntent(3, incoming = true, answer = true))

        return NotificationCompat.Builder(this, CHANNEL_INCOMING)
            .setSmallIcon(android.R.drawable.stat_sys_phone_call)
            .setContentTitle("$title • $who")
            .setContentText(kind)
            .setColor(0xFF015FFC.toInt())
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setTimeoutAfter(60_000L)
            .setContentIntent(full)
            .setFullScreenIntent(full, true)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(rv)
            .setCustomHeadsUpContentView(rv)
            .setCustomBigContentView(rv)
            .build()
    }

    private fun startInForeground() {
        val notification = buildOngoingNotification()
        when {
            Build.VERSION.SDK_INT >= 30 -> {
                var type = 0
                if (granted(Manifest.permission.RECORD_AUDIO)) type = type or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                if (granted(Manifest.permission.CAMERA)) type = type or ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
                if (type == 0) type = ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                startForeground(NOTIF_ID, notification, type)
            }
            Build.VERSION.SDK_INT >= 29 ->
                startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
            else -> startForeground(NOTIF_ID, notification)
        }
    }

    /** Re-draws the notification(s) whenever the connection / call state changes. */
    private fun observeEngine() {
        if (stateJob?.isActive == true) return
        val e = EngineHolder.get(applicationContext)
        stateJob = svcScope.launch {
            combine(
                combine(e.connectionStatus, e.callStatus, e.callType, e.peerUsername, e.isLoudspeaker) { c, s, t, _, _ -> Triple(c, s, t) },
                e.isMicMuted   // the mute button must follow the mute state
            ) { state, _ -> state }
                .collect { (_, status, _) ->
                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    try {
                        nm.notify(NOTIF_ID, buildOngoingNotification())
                        wakeScreen(status == CallStatus.RINGING_INCOMING)
                        // The pop-up is only for when I am in ANOTHER app / the screen is off.
                        // Inside Kavach the full incoming-call screen is already on top.
                        if (status == CallStatus.RINGING_INCOMING && !AppState.visible) {
                            nm.notify(INCOMING_ID, buildIncomingNotification())
                        } else {
                            nm.cancel(INCOMING_ID)
                        }
                    } catch (_: Throwable) {
                    }
                }
        }
    }

    @Suppress("DEPRECATION")
    private fun acquireLocks() {
        try {
            if (wakeLock?.isHeld != true) {
                val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Kavach:connection").apply {
                    setReferenceCounted(false)
                    acquire()
                }
            }
            if (wifiLock?.isHeld != true) {
                val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
                val mode = if (Build.VERSION.SDK_INT >= 29) WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                else WifiManager.WIFI_MODE_FULL_HIGH_PERF
                wifiLock = wm.createWifiLock(mode, "Kavach:wifi").apply {
                    setReferenceCounted(false)
                    acquire()
                }
            }
        } catch (_: Throwable) {
        }
    }

    override fun onDestroy() {
        stateJob?.cancel()
        svcScope.cancel()
        foregroundStarted = false
        try {
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(INCOMING_ID)
        } catch (_: Throwable) {
        }
        wakeScreen(false)
        try { if (wakeLock?.isHeld == true) wakeLock?.release() } catch (_: Throwable) {}
        try { if (wifiLock?.isHeld == true) wifiLock?.release() } catch (_: Throwable) {}
        wakeLock = null
        wifiLock = null
        super.onDestroy()
    }

    companion object {
        // true  = no small round icon at the left of the notification (and none in the status bar);
        //         only the big shield inside the notification is shown.
        //         On Android 12+ the round background is painted in the card colour so it blends in.
        // false = small shield icon in the status bar and in the round icon at the left.
        private const val HIDE_SMALL_ICON = true
        private const val NOTIF_ID = 4712
        private const val INCOMING_ID = 4713
        private const val CHANNEL_CONN = "kavach_connection"
        private const val CHANNEL_INCOMING = "kavach_incoming_call"
        private const val ACTION_DISCONNECT = "com.example.action.DISCONNECT"
        private const val ACTION_END_CALL = "com.example.action.END_CALL"
        private const val ACTION_SPEAKER = "com.example.action.SPEAKER"
        private const val ACTION_MUTE = "com.example.action.MUTE"

        fun start(ctx: Context) {
            try {
                ContextCompat.startForegroundService(ctx, Intent(ctx, CallKeepAliveService::class.java))
            } catch (_: Throwable) {
            }
        }

        fun stop(ctx: Context) {
            try {
                ctx.stopService(Intent(ctx, CallKeepAliveService::class.java))
            } catch (_: Throwable) {
            }
        }
    }
}
