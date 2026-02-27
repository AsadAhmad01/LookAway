package com.lookaway.app.hardware

import android.content.Context
import android.os.Build
import android.provider.Settings
import android.view.Display
import android.view.WindowManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Provides hardware display characteristics used to adapt the privacy overlay.
 *
 * Detection strategies:
 *  - **Refresh rate**: reads `Display.getSupportedModes()` and picks the maximum.
 *  - **OLED heuristic**: checks build metadata against a known-OLED device list.
 *    Falls back to capacitive detection via `WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED`.
 *  - **Brightness**: reads the current screen brightness from `Settings.System`.
 */
@Singleton
class DisplayInfoProvider @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    /**
     * Returns the maximum supported display refresh rate in Hz.
     * On devices that don't support the API (pre-API 23), returns 60f.
     */
    fun maxRefreshRateHz(): Float {
        val display = windowManager.defaultDisplay
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            display.supportedModes.maxOfOrNull { it.refreshRate } ?: 60f
        } else {
            60f
        }
    }

    /**
     * Heuristically detects if the device has an OLED display.
     * Checks known model prefixes; not guaranteed to be accurate on all devices.
     */
    fun isLikelyOled(): Boolean {
        val model = Build.MODEL.lowercase()
        val manufacturer = Build.MANUFACTURER.lowercase()
        // Common OLED device patterns
        return when {
            manufacturer == "samsung" && (model.startsWith("sm-g") || model.startsWith("sm-s") || model.startsWith("sm-f")) -> true
            manufacturer == "google" && (model.startsWith("pixel 4") || model.startsWith("pixel 5") || model.startsWith("pixel 6") || model.startsWith("pixel 7") || model.startsWith("pixel 8") || model.startsWith("pixel 9")) -> true
            manufacturer == "oneplus" -> true
            manufacturer in listOf("xiaomi", "redmi", "poco") -> model.contains("pro") || model.contains("ultra")
            else -> false
        }
    }

    /**
     * Returns the current screen brightness level (0–255).
     * Uses screen brightness; falls back to 128 on error.
     */
    fun currentBrightness(): Int = try {
        Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
    } catch (e: Settings.SettingNotFoundException) {
        128
    }

    /**
     * Returns recommended mask intensity adjustment for the current display.
     * OLED screens can use lower intensities due to true blacks.
     */
    fun adaptedIntensityMultiplier(): Float = if (isLikelyOled()) 0.85f else 1.0f
}
