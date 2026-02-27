package com.lookaway.app.ai

import android.graphics.PointF
import android.graphics.RectF
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for [GazeEstimator].
 *
 * Validates that the Kalman filter converges and that gaze estimates
 * remain within the normalised [0,1] range under all inputs.
 */
class GazeEstimatorTest {

    private lateinit var gazeEstimator: GazeEstimator

    @Before
    fun setup() {
        gazeEstimator = GazeEstimator()
    }

    @Test
    fun `no faces returns stable center estimate`() {
        val point = gazeEstimator.estimate(emptyList(), 640, 480)
        assertEquals(0.5f, point.x, 0.15f)
        assertEquals(0.5f, point.y, 0.15f)
    }

    @Test
    fun `face with eyes returns estimate within bounds`() {
        val face = DetectedFace(
            boundingBox = RectF(100f, 100f, 300f, 400f),
            leftEye = PointF(150f, 200f),
            rightEye = PointF(250f, 200f),
            headEulerY = 0f, headEulerZ = 0f, headEulerX = 0f
        )
        repeat(10) {
            val point = gazeEstimator.estimate(listOf(face), 640, 480)
            assertTrue("X out of range: ${point.x}", point.x in 0f..1f)
            assertTrue("Y out of range: ${point.y}", point.y in 0f..1f)
        }
    }

    @Test
    fun `kalman filter converges after repeated same input`() {
        val face = DetectedFace(
            boundingBox = RectF(100f, 100f, 300f, 300f),
            leftEye = PointF(160f, 180f),
            rightEye = PointF(240f, 180f),
            headEulerY = 0f, headEulerZ = 0f, headEulerX = 0f
        )
        var lastPoint = PointF(0f, 0f)
        repeat(30) {
            lastPoint = gazeEstimator.estimate(listOf(face), 640, 480)
        }
        // After convergence, estimate should be close to actual eye midpoint (0.3125, 0.375)
        assertEquals(0.31f, lastPoint.x, 0.05f)
    }

    @Test
    fun `reset returns to center`() {
        val face = DetectedFace(RectF(10f, 10f, 50f, 50f), PointF(20f, 30f), PointF(40f, 30f), 0f, 0f, 0f)
        repeat(5) { gazeEstimator.estimate(listOf(face), 640, 480) }
        gazeEstimator.reset()
        val point = gazeEstimator.estimate(emptyList(), 640, 480)
        assertEquals(0.5f, point.x, 0.05f)
        assertEquals(0.5f, point.y, 0.05f)
    }
}
