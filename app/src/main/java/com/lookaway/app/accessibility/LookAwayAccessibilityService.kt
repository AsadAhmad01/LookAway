package com.lookaway.app.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.lookaway.app.core.data.PrivacyPreferences
import com.lookaway.app.overlay.PrivacyOverlayService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Optional AccessibilityService that detects foreground app changes.
 *
 * Used as a fallback to [UsageStats] for detecting which app is in the foreground,
 * enabling the whitelist feature without the PACKAGE_USAGE_STATS special permission.
 *
 * In the manifest, this service is declared with TYPE_WINDOW_STATE_CHANGED to
 * receive app-switch events.
 */
@AndroidEntryPoint
class LookAwayAccessibilityService : AccessibilityService() {

    @Inject lateinit var preferences: PrivacyPreferences

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var lastPackage: String? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        serviceInfo = serviceInfo?.apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            flags = AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        if (pkg == lastPackage) return
        lastPackage = pkg

        scope.launch {
            val settings = preferences.settingsFlow.first()
            if (!settings.isEnabled) return@launch

            val shouldActivate = pkg in settings.whitelistedApps
            if (shouldActivate) {
                startForegroundService(PrivacyOverlayService.startIntent(this@LookAwayAccessibilityService))
            }
        }
    }

    override fun onInterrupt() {
        scope.cancel()
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}
