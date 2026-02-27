package com.lookaway.app.overlay

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.result.ActivityResultLauncher
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages all permission checks required by the privacy overlay.
 *
 * Checks and helps request:
 *  - [Settings.canDrawOverlays] — SYSTEM_ALERT_WINDOW for the overlay
 *  - Battery optimisation exemption — allows the service to run reliably
 *  - POST_NOTIFICATIONS — required on API 33+
 */
@Singleton
class PermissionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    /** Returns true if the app can draw overlays. */
    fun hasOverlayPermission(): Boolean = Settings.canDrawOverlays(context)

    /** Returns true if the app is exempt from battery optimisation. */
    fun isBatteryOptimizationIgnored(): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    /** Returns an intent to open the overlay permission settings page. */
    fun overlayPermissionIntent(): Intent =
        Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        )

    /** Returns an intent to open battery optimization settings for this app. */
    fun batteryOptimizationIntent(): Intent =
        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)

    /** Returns an intent to open app notification settings. */
    fun notificationSettingsIntent(): Intent =
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }

    /**
     * Returns true if all mandatory permissions are granted and the overlay
     * service can be safely started.
     */
    fun areAllPermissionsGranted(): Boolean = hasOverlayPermission()

    /** Returns a summary of outstanding permissions for the onboarding screen. */
    fun pendingPermissions(): List<PendingPermission> = buildList {
        if (!hasOverlayPermission()) add(PendingPermission.OVERLAY)
        if (!isBatteryOptimizationIgnored()) add(PendingPermission.BATTERY_OPTIMIZATION)
    }

    enum class PendingPermission {
        OVERLAY,
        BATTERY_OPTIMIZATION,
        NOTIFICATION
    }
}
