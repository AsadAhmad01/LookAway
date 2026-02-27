package com.lookaway.app.ai

import io.mockk.every
import io.mockk.mockk
import com.lookaway.app.core.domain.RiskLevel
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import android.graphics.RectF

/**
 * Unit tests for [RiskMeter].
 *
 * Validates the scoring model against known configurations,
 * ensuring score ranges and [RiskLevel] thresholds are met.
 */
class RiskMeterTest {

    private lateinit var riskMeter: RiskMeter

    @Before
    fun setup() {
        riskMeter = RiskMeter()
    }

    @Test
    fun `empty face list in dark room yields low risk`() {
        val score = riskMeter.compute(
            faces = emptyList(),
            ambientLux = 20f,
            imageWidth = 640,
            imageHeight = 480
        )
        assertEquals(RiskLevel.LOW, score.riskLevel)
        assertTrue(score.score < 25)
    }

    @Test
    fun `single face straight ahead in moderate light is medium risk`() {
        val face = DetectedFace(
            boundingBox = RectF(160f, 120f, 320f, 360f),
            leftEye = null, rightEye = null,
            headEulerY = 5f, headEulerZ = 0f, headEulerX = 0f
        )
        val score = riskMeter.compute(
            faces = listOf(face),
            ambientLux = 300f,
            imageWidth = 640, imageHeight = 480
        )
        // One face = 20 pts; low tilt; moderate brightness; should be medium
        assertTrue(score.score in 20..60)
    }

    @Test
    fun `multiple faces in bright sunlight yields critical or high risk`() {
        val face1 = DetectedFace(RectF(50f, 50f, 200f, 300f), null, null, 0f, 0f, 0f)
        val face2 = DetectedFace(RectF(300f, 50f, 450f, 300f), null, null, 30f, 0f, 0f)
        val score = riskMeter.compute(
            faces = listOf(face1, face2),
            ambientLux = 15000f,
            imageWidth = 640, imageHeight = 480
        )
        assertTrue(score.riskLevel == RiskLevel.HIGH || score.riskLevel == RiskLevel.CRITICAL)
        assertTrue(score.score >= 50)
    }

    @Test
    fun `score stays within 0-100 bounds`() {
        val face = DetectedFace(RectF(0f, 0f, 640f, 480f), null, null, 90f, 0f, 0f)
        val score = riskMeter.compute(
            faces = listOf(face, face, face),
            ambientLux = 100000f,
            imageWidth = 640, imageHeight = 480
        )
        assertTrue(score.score in 0..100)
    }
}
