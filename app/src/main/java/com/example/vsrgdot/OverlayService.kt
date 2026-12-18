package com.example.vsrgdot

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.View
import android.view.WindowManager

class OverlayService : Service() {

    companion object {
        const val ACTION_UPDATE = "UPDATE_OVERLAY"
        const val ACTION_STOP = "STOP_OVERLAY"
        private const val CHANNEL_ID = "vsrg_dot_channel"
        var isRunning = false
    }

    private lateinit var windowManager: WindowManager
    private var dotView: View? = null
    private lateinit var params: WindowManager.LayoutParams

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        startForegroundNotification()

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        dotView = View(this)

        params = WindowManager.LayoutParams(
            24,
            24,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }

        applySavedSettings()
        windowManager.addView(dotView, params)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_UPDATE -> {
                applySavedSettings()
                if (dotView?.parent != null) {
                    windowManager.updateViewLayout(dotView, params)
                }
            }
        }
        return START_STICKY
    }

    private fun applySavedSettings() {
        val prefs = getSharedPreferences("dot_prefs", Context.MODE_PRIVATE)
        val size = prefs.getInt("size", 24).coerceAtLeast(4)
        val alpha = prefs.getInt("alpha", 80).coerceIn(1, 100) / 100f
        val posX = prefs.getInt("pos_x", 500)
        val posY = prefs.getInt("pos_y", 1000)
        val colorHex = prefs.getString("color", "#00FF88") ?: "#00FF88"

        params.width = size
        params.height = size
        params.x = posX - (size / 2)
        params.y = posY - (size / 2)

        val circleDrawable = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor(colorHex))
        }

        dotView?.apply {
            background = circleDrawable
            this.alpha = alpha
        }
    }

    private fun startForegroundNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "VSRG Dot Overlay",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }

        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
                .setContentTitle("Точка активна")
                .setContentText("Отображается поверх игр")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("Точка активна")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .build()
        }

        startForeground(102, notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        if (dotView?.parent != null) {
            windowManager.removeView(dotView)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
