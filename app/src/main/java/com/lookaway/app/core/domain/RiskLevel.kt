package com.lookaway.app.core.domain

/**
 * Enumeration of privacy risk levels produced by the [RiskMeter].
 * The UI maps these to colour-coded indicators on the dashboard.
 */
enum class RiskLevel {
    /** Low risk — no anomalous faces detected, environment is dark. */
    LOW,
    /** Moderate risk — possibly crowded environment or bright conditions. */
    MEDIUM,
    /** High risk — a secondary face detected nearby. */
    HIGH,
    /** Critical — multiple faces or active shoulder surfing detected. */
    CRITICAL
}
