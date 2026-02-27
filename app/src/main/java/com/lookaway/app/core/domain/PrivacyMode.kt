package com.lookaway.app.core.domain

/**
 * Defines all available privacy rendering modes.
 *
 * Each mode uses a different GPU shader strategy to reduce visual legibility
 * from off-axis viewing angles while keeping the display usable for the owner.
 */
enum class PrivacyMode {
    /**
     * Reduces local contrast to collapse the perceived difference between
     * foreground text and background. Uses gamma correction: L' = L^γ
     */
    CONTRAST_COLLAPSE,

    /**
     * Injects high-frequency visual noise (blue-noise dithering, micro vertical
     * lines, sub-pixel dot mesh) that disrupts pattern recognition at an angle.
     */
    LUMINANCE_MASK,

    /**
     * Renders the screen clearly only in a circular zone around the screen centre
     * (or gaze point). Everything outside is blurred with a Gaussian kernel.
     */
    PERIPHERAL_BLUR,

    /**
     * Alternates between a clear frame and a heavily patterned masking frame on
     * every display refresh cycle. Causes motion-blur perception for off-axis viewers.
     */
    TEMPORAL_SCRAMBLE
}
