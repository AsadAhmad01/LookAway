package com.lookaway.app.core.domain

import kotlinx.serialization.Serializable

/**
 * Immutable snapshot of all user-configurable privacy settings.
 *
 * This is the single source of truth flowing from DataStore → ViewModel → Service.
 *
 * @param isEnabled             Global on/off switch for the privacy overlay.
 * @param mode                  Currently active [PrivacyMode].
 * @param intensity             Overall effect strength, range 0.0–1.0.
 * @param gamma                 Gamma value for Contrast Collapse mode (0.2–3.0).
 * @param blurRadius            Blur radius in pixels for Peripheral Blur (2–25).
 * @param blurFalloff           Gradient falloff width for Peripheral Blur (0.0–1.0).
 * @param maskDensity           Pattern density for Luminance Mask mode (0.0–1.0).
 * @param maskBlendMode         Blend mode for Luminance Mask (Multiply/Overlay/Screen).
 * @param temporalScrambleHz    Target frame alternation rate for Temporal Scramble.
 * @param aiDetectionEnabled    Whether shoulder-surf AI detection is active.
 * @param reactionDelayMs       Delay before triggering privacy escalation (0–500 ms).
 * @param gazeTrackingEnabled   Whether gaze-based clear-zone is active.
 * @param whitelistedApps       Package names of apps that auto-activate the overlay.
 * @param autoAdaptBrightness   Whether ambient light auto-scales intensity.
 * @param startOnBoot           Whether the service restarts after device reboot.
 */
@Serializable
data class PrivacySettings(
    val isEnabled: Boolean = false,
    val mode: PrivacyMode = PrivacyMode.CONTRAST_COLLAPSE,
    val intensity: Float = 0.7f,
    val gamma: Float = 2.5f,
    val blurRadius: Float = 12f,
    val blurFalloff: Float = 0.4f,
    val maskDensity: Float = 0.5f,
    val maskBlendMode: BlendMode = BlendMode.OVERLAY,
    val temporalScrambleHz: Int = 60,
    val aiDetectionEnabled: Boolean = false,
    val reactionDelayMs: Long = 150L,
    val gazeTrackingEnabled: Boolean = false,
    val whitelistedApps: Set<String> = emptySet(),
    val autoAdaptBrightness: Boolean = true,
    val startOnBoot: Boolean = false
)

/**
 * Blend mode options for the Luminance Mask shader.
 */
@Serializable
enum class BlendMode {
    MULTIPLY,
    OVERLAY,
    SCREEN
}
