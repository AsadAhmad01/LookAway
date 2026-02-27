package com.lookaway.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.lookaway.app.core.data.PrivacyPreferences
import com.lookaway.app.overlay.PrivacyOverlayService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Restarts the Privacy Overlay Service after device reboot,
 * if the user has enabled "Start on Boot" in settings.
 */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject lateinit var preferences: PrivacyPreferences

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != "android.intent.action.QUICKBOOT_POWERON") return

        CoroutineScope(Dispatchers.IO).launch {
            val settings = preferences.settingsFlow.first()
            if (settings.startOnBoot && settings.isEnabled) {
                ContextCompat.startForegroundService(
                    context,
                    PrivacyOverlayService.startIntent(context)
                )
            }
        }
    }
}
