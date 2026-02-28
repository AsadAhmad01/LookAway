package com.lookaway.app.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.lookaway.app.R
import com.lookaway.app.core.data.PrivacyPreferences
import com.lookaway.app.ui.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collectLatest
import javax.inject.Inject

/**
 * Foreground service that owns the always-on-top privacy overlay.
 *
 * This version uses [PrivacyCanvasView] instead of a GLSurfaceView/OpenGL
 * pipeline, which ensures:
 *  - The overlay never renders a fully-opaque black frame (the main cause of
 *    the Pixel 3 device-lock issue).
 *  - Touch events always pass through (FLAG_NOT_TOUCHABLE is always set).
 *  - No EGL/GPU driver crashes can render the phone unusable.
 *
 * Lifecycle:
 *  - Started via startForegroundService() from the Dashboard toggle.
 *  - Attaches [PrivacyCanvasView] to [WindowManager] covering the full screen.
 *  - Listens for settings changes via [PrivacyPreferences] and forwards them
 *    to [PrivacyCanvasView].
 *  - Cleans up on destroy.
 */
@AndroidEntryPoint
class PrivacyOverlayService : Service() {

    companion object {
        const val ACTION_START = "com.lookaway.app.ACTION_START_OVERLAY"
        const val ACTION_STOP  = "com.lookaway.app.ACTION_STOP_OVERLAY"
        const val NOTIFICATION_ID = 1001
        const val CHANNEL_ID = "lookaway_overlay"

        fun startIntent(context: Context) =
            Intent(context, PrivacyOverlayService::class.java).apply { action = ACTION_START }

        fun stopIntent(context: Context) =
            Intent(context, PrivacyOverlayService::class.java).apply { action = ACTION_STOP }
    }

    @Inject lateinit var preferences: PrivacyPreferences

    private lateinit var windowManager: WindowManager
    private var overlayView: PrivacyCanvasView? = null

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        startForeground(NOTIFICATION_ID, buildNotification())
        attachOverlay()
        observeSettings()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopSelf()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        detachOverlay()
    }

    // ── Overlay attachment ────────────────────────────────────────────────────

    private fun attachOverlay() {
        if (overlayView != null) return

        val view = PrivacyCanvasView(this)
        overlayView = view

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            // CRITICAL: both NOT_FOCUSABLE and NOT_TOUCHABLE must be set and
            // never cleared — this ensures the overlay never intercepts input.
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }

        windowManager.addView(view, params)
        view.startAnimators()
    }

    private fun detachOverlay() {
        overlayView?.let { v ->
            v.stopAnimators()
            try {
                windowManager.removeViewImmediate(v)
            } catch (_: Exception) { /* View already removed */ }
        }
        overlayView = null
    }

    // ── Settings observation ──────────────────────────────────────────────────

    private fun observeSettings() {
        serviceScope.launch {
            preferences.settingsFlow.collectLatest { settings ->
                overlayView?.updateSettings(settings)
                if (!settings.isEnabled) {
                    // Settings say "off" — stop the service (user disabled via DataStore)
                    stopSelf()
                }
            }
        }
    }

    // ── Notification ──────────────────────────────────────────────────────────

    private fun buildNotification(): Notification {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Privacy Overlay",
                    NotificationManager.IMPORTANCE_LOW
                ).apply { description = "Persistent notification while LookAway is active." }
            )
        }

        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this, 1,
            stopIntent(this),
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_privacy_tile)
            .setContentTitle("LookAway Active")
            .setContentText("Privacy overlay is protecting your screen.")
            .setContentIntent(openIntent)
            .addAction(R.drawable.ic_privacy_tile, "Disable", stopIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}
