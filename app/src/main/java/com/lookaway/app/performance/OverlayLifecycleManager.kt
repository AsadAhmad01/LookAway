package com.lookaway.app.performance

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import com.lookaway.app.ai.CameraController
import com.lookaway.app.environment.AmbientLightManager
import com.lookaway.app.overlay.PrivacyOverlayService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages service lifecycle in response to screen on/off events to save battery.
 *
 * - Screen OFF → pauses camera and ambient light sensor, reduces GPU rendering.
 * - Screen ON  → resumes all active subsystems.
 *
 * Registered dynamically (not in the manifest) to avoid waking the app unnecessarily.
 */
@Singleton
class OverlayLifecycleManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cameraController: CameraController,
    private val ambientLightManager: AmbientLightManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var registered = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> onScreenOff()
                Intent.ACTION_SCREEN_ON  -> onScreenOn()
            }
        }
    }

    /** Register for screen events. Call from [PrivacyOverlayService.onCreate]. */
    fun register() {
        if (registered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        context.registerReceiver(screenReceiver, filter)
        registered = true
    }

    /** Unregister receivers. Call from [PrivacyOverlayService.onDestroy]. */
    fun unregister() {
        if (!registered) return
        context.unregisterReceiver(screenReceiver)
        registered = false
        scope.cancel()
    }

    private fun onScreenOff() {
        cameraController.unbind()
        ambientLightManager.stop()
    }

    private fun onScreenOn() {
        // Camera will be re-bound by the ViewModel/Service on resume
        ambientLightManager.start()
    }
}
