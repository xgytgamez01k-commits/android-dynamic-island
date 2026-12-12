package com.example.dynamicisland

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp

/**
 * Foreground service that renders the Dynamic Island as a system overlay window
 * ([WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY]).
 *
 * The island is only shown when the user has granted "Display over other apps"
 * permission. The service reconnects its view on [onStartCommand] so it survives
 * process death / task removal (START_STICKY).
 */
class IslandService : Service() {
    private var windowManager: WindowManager? = null
    private var composeView: ComposeView? = null

    override fun onCreate() {
        super.onCreate()
        SettingsRepo.init(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Recreate the overlay view each time the service is (re)started so the island
        // comes back after the app is swiped from recents or the process dies.
        tearDownView()
        if (canDrawOverlays()) {
            showIsland()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                1,
                islandNotification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(1, islandNotification())
        }
        return START_STICKY
    }

    override fun onDestroy() {
        tearDownView()
        stopForeground(true)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun showIsland() {
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val density = resources.displayMetrics.density
        val sbRes = resources.getIdentifier("status_bar_height", "dimen", "android")
        val sb = if (sbRes > 0) resources.getDimensionPixelSize(sbRes) else 0
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = sb + (16 * density).toInt()
        }
        composeView = ComposeView(this).apply {
            setContent {
                MaterialTheme {
                    Surface(color = Color.Transparent) {
                        IslandOverlay()
                    }
                }
            }
        }
        windowManager?.addView(composeView, params)
    }

    private fun tearDownView() {
        composeView?.let { windowManager?.removeView(it) }
        composeView = null
        windowManager = null
    }

    private fun canDrawOverlays(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
            Settings.canDrawOverlays(this)
        else true

    private fun islandNotification(): android.app.Notification {
        val channelId = "dynamic_island"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                channelId,
                "Dynamic Island",
                android.app.NotificationManager.IMPORTANCE_LOW
            )
            channel.description = "Keeps the Dynamic Island overlay running"
            (getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager)
                .createNotificationChannel(channel)
        }
        return android.app.Notification.Builder(this, channelId)
            .setContentTitle("Dynamic Island")
            .setContentText("Overlay is active")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build()
    }

    /** Compose preview only — not used at runtime. */
    @Composable
    fun IslandPreview() {
        Surface(color = Color.Black) {
            androidx.compose.material3.Text(
                text = "Dynamic Island",
                color = Color.White,
                modifier = androidx.compose.ui.Modifier.padding(16.dp)
            )
        }
    }
}
