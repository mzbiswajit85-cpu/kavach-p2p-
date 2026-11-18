package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

/**
 * Needed by Android while the screen is being shared (foreground service of type
 * "mediaProjection"). It also draws the yellow touch dots over every other app,
 * when the user allowed "Display over other apps".
 */
class ScreenShareService : Service() {

    private var overlay: DotsView? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        instance = this
        val channelId = "kavach_screen_share"
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(
                NotificationChannel(channelId, "Screen sharing", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Kavach P2P")
            .setContentText("Screen sharing is on")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIF_ID, notification)
        }
        attachOverlay()
        Handler(Looper.getMainLooper()).post { onReady?.invoke() }
        return START_NOT_STICKY
    }

    private fun attachOverlay() {
        if (overlay != null) return
        if (!Settings.canDrawOverlays(this)) return
        try {
            val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
            val lp = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            )
            val v = DotsView(this)
            wm.addView(v, lp)
            overlay = v
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        try {
            overlay?.let { (getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(it) }
        } catch (_: Exception) {
        }
        overlay = null
        if (instance === this) instance = null
        super.onDestroy()
    }

    /** Transparent full-screen view that shows fading yellow dots. */
    private class DotsView(ctx: Context) : View(ctx) {
        private class Dot(val x: Float, val y: Float, val born: Long)

        private val dots = ArrayList<Dot>()
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.YELLOW }

        fun addDot(nx: Float, ny: Float) {
            dots.add(Dot(nx * width, ny * height, SystemClock.uptimeMillis()))
            if (dots.size > 15) dots.removeAt(0)
            postInvalidateOnAnimation()
        }

        override fun onDraw(canvas: Canvas) {
            val now = SystemClock.uptimeMillis()
            dots.removeAll { now - it.born > 800L }
            for (d in dots) {
                val age = (now - d.born) / 800f
                paint.alpha = (255 * (1f - age)).toInt().coerceIn(0, 255)
                canvas.drawCircle(d.x, d.y, 28f * (1f + 0.4f * age), paint)
            }
            if (dots.isNotEmpty()) postInvalidateOnAnimation()
        }
    }

    companion object {
        private const val NOTIF_ID = 4711

        /** Called once the service is in the foreground and screen capture may start. */
        @Volatile var onReady: (() -> Unit)? = null
        @Volatile private var instance: ScreenShareService? = null

        fun start(ctx: Context) {
            ContextCompat.startForegroundService(ctx, Intent(ctx, ScreenShareService::class.java))
        }

        fun stop(ctx: Context) {
            try {
                ctx.stopService(Intent(ctx, ScreenShareService::class.java))
            } catch (_: Exception) {
            }
        }

        fun addDot(nx: Float, ny: Float) {
            val v = instance?.overlay ?: return
            v.post { v.addDot(nx, ny) }
        }
    }
}
