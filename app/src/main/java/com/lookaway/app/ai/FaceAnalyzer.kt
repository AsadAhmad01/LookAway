package com.lookaway.app.ai

import android.graphics.PointF
import android.graphics.RectF
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Data class representing a single detected face.
 *
 * @param boundingBox  Face bounding box in image coordinates.
 * @param leftEye      Left eye position (may be null if landmark disabled).
 * @param rightEye     Right eye position (may be null if landmark disabled).
 * @param headEulerY   Head yaw angle (rotation around Y axis, −90..+90°).
 * @param headEulerZ   Head roll angle (rotation around Z axis, −45..+45°).
 * @param headEulerX   Head pitch angle (rotation around X axis).
 */
data class DetectedFace(
    val boundingBox: RectF,
    val leftEye: PointF?,
    val rightEye: PointF?,
    val headEulerY: Float,
    val headEulerZ: Float,
    val headEulerX: Float
)

/**
 * ML Kit–powered ImageAnalysis.Analyzer that detects faces in each camera frame.
 *
 * Results are emitted via [facesFlow] as a [StateFlow] so clients can collect
 * face events reactively without tight coupling to the camera lifecycle.
 *
 * Privacy: frames are processed on-device only and never stored or uploaded.
 */
@Singleton
class FaceAnalyzer @Inject constructor(
    private val detector: FaceDetector
) : ImageAnalysis.Analyzer {

    private val _facesFlow = MutableStateFlow<List<DetectedFace>>(emptyList())
    val facesFlow: StateFlow<List<DetectedFace>> = _facesFlow.asStateFlow()

    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image ?: run { imageProxy.close(); return }
        val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)

        detector.process(inputImage)
            .addOnSuccessListener { faces ->
                _facesFlow.value = faces.map { it.toDetectedFace() }
            }
            .addOnFailureListener {
                _facesFlow.value = emptyList()
            }
            .addOnCompleteListener {
                imageProxy.close()
            }
    }

    private fun Face.toDetectedFace() = DetectedFace(
        boundingBox = RectF(boundingBox),
        leftEye = getLandmark(com.google.mlkit.vision.face.FaceLandmark.LEFT_EYE)?.position?.let {
            PointF(it.x, it.y)
        },
        rightEye = getLandmark(com.google.mlkit.vision.face.FaceLandmark.RIGHT_EYE)?.position?.let {
            PointF(it.x, it.y)
        },
        headEulerY = headEulerAngleY,
        headEulerZ = headEulerAngleZ,
        headEulerX = headEulerAngleX
    )
}
