package com.lookaway.app.ai

import com.lookaway.app.core.domain.RiskLevel
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Risk score output from [RiskMeter].
 *
 * @param score      0–100 privacy risk score (100 = maximum risk).
 * @param riskLevel  Categorised [RiskLevel] based on the score.
 */
data class RiskScore(
    val score: Int = 0,
    val riskLevel: RiskLevel = RiskLevel.LOW
)

/**
 * Computes a real-time privacy risk score from multiple signals.
 *
 * Scoring weights:
 *  - Face count    : 40 points (each additional face adds 20 pts, max 40)
 *  - Head tilt     : 20 points (higher yaw → user looking away → shoulder surfer closer)
 *  - Distance      : 20 points (larger bounding box → face is very close)
 *  - Ambient lux   : 20 points (bright environment → easier for shoulder surfer to see)
 *
 * Total is clamped to [0, 100].
 */
@Singleton
class RiskMeter @Inject constructor() {

    /**
     * Computes a [RiskScore] from the current frame's signals.
     *
     * @param faces         Faces detected in this frame.
     * @param ambientLux    Current ambient light in lux (0 = dark, 10000 = bright sun).
     * @param imageWidth    Width of camera frame (for distance estimation).
     * @param imageHeight   Height of camera frame.
     */
    fun compute(
        faces: List<DetectedFace>,
        ambientLux: Float,
        imageWidth: Int,
        imageHeight: Int
    ): RiskScore {
        // 1) Face count score (0-40 pts)
        val faceScore = minOf((faces.size) * 20, 40)

        // 2) Head tilt score of primary face (0-20 pts)
        val primaryFace = faces.maxByOrNull { it.boundingBox.width() }
        val headTiltScore = primaryFace?.let {
            (abs(it.headEulerY) / 90f * 20f).roundToInt().coerceIn(0, 20)
        } ?: 0

        // 3) Distance score — larger bounding box = closer face (0-20 pts)
        val distanceScore = primaryFace?.let {
            val fraction = (it.boundingBox.width() / imageWidth.toFloat()).coerceIn(0f, 1f)
            (fraction * 20f).roundToInt().coerceIn(0, 20)
        } ?: 0

        // 4) Ambient brightness score (0-20 pts)
        // Normalize: 0 lux (dark) → 0 pts; 10000+ lux (bright sun) → 20 pts
        val brightnessScore = ((ambientLux / 10000f) * 20f).roundToInt().coerceIn(0, 20)

        val total = (faceScore + headTiltScore + distanceScore + brightnessScore).coerceIn(0, 100)

        val level = when {
            total < 25 -> RiskLevel.LOW
            total < 50 -> RiskLevel.MEDIUM
            total < 75 -> RiskLevel.HIGH
            else       -> RiskLevel.CRITICAL
        }

        return RiskScore(score = total, riskLevel = level)
    }
}
