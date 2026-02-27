package com.lookaway.app.ai

import android.graphics.PointF
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.*

/**
 * Estimates an approximate gaze point on screen from ML Kit face landmarks.
 *
 * Algorithm:
 *  1. Compute midpoint of left and right eye positions (normalised to image size).
 *  2. Offset the midpoint by the head Euler angles to simulate gaze direction.
 *  3. Apply a Kalman filter to smooth out temporal jitter from the detector.
 *
 * Output: normalised (0,0)=top-left, (1,1)=bottom-right screen coordinates.
 *
 * Accuracy note: this is an approximation; a proper eye-tracking model would
 * require calibration and is out of scope for this privacy use case.
 *
 * @param imageWidth  Width of the camera frame in pixels.
 * @param imageHeight Height of the camera frame in pixels.
 */
@Singleton
class GazeEstimator @Inject constructor() {

    // Kalman filter state
    private var estimatedX = 0.5f
    private var estimatedY = 0.5f
    private var errorCovX = 1f
    private var errorCovY = 1f

    // Kalman parameters
    private val processNoise = 0.005f
    private val measurementNoise = 0.08f

    /**
     * Estimates the gaze point for the primary (largest) face in the frame.
     *
     * @param faces       List of detected faces from [FaceAnalyzer].
     * @param imageWidth  Width of the camera frame.
     * @param imageHeight Height of the camera frame.
     * @return Normalised gaze point [PointF] or center (0.5, 0.5) if no face detected.
     */
    fun estimate(faces: List<DetectedFace>, imageWidth: Int, imageHeight: Int): PointF {
        // Select the largest face (primary user)
        val primaryFace = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
            ?: return PointF(estimatedX, estimatedY)

        // Raw measurement: eye midpoint, normalised
        val rawX: Float
        val rawY: Float
        val leftEye = primaryFace.leftEye
        val rightEye = primaryFace.rightEye

        if (leftEye != null && rightEye != null) {
            rawX = ((leftEye.x + rightEye.x) / 2f) / imageWidth
            rawY = ((leftEye.y + rightEye.y) / 2f) / imageHeight
        } else {
            // Fall back to face bounding box center
            rawX = primaryFace.boundingBox.centerX() / imageWidth
            rawY = primaryFace.boundingBox.centerY() / imageHeight
        }

        // Adjust for head rotation: yaw (headEulerY) shifts gaze horizontally
        val yawOffsetNorm = primaryFace.headEulerY / 90f * 0.15f
        val pitchOffsetNorm = primaryFace.headEulerX / 90f * 0.10f

        val measuredX = (rawX - yawOffsetNorm).coerceIn(0f, 1f)
        val measuredY = (rawY + pitchOffsetNorm).coerceIn(0f, 1f)

        // Kalman update — X axis
        val kGainX = errorCovX / (errorCovX + measurementNoise)
        estimatedX += kGainX * (measuredX - estimatedX)
        errorCovX = (1 - kGainX) * errorCovX + processNoise

        // Kalman update — Y axis
        val kGainY = errorCovY / (errorCovY + measurementNoise)
        estimatedY += kGainY * (measuredY - estimatedY)
        errorCovY = (1 - kGainY) * errorCovY + processNoise

        return PointF(estimatedX, estimatedY)
    }

    /** Resets the Kalman filter state. Call when face is lost for several frames. */
    fun reset() {
        estimatedX = 0.5f
        estimatedY = 0.5f
        errorCovX = 1f
        errorCovY = 1f
    }
}
