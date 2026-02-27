package com.lookaway.app.ai

import android.content.Context
import android.util.Log
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val TAG = "CameraController"

/**
 * Lifecycle-aware CameraX controller that binds the front camera for face detection.
 *
 * Exposes [bind] and [unbind] to attach/detach the camera to a given lifecycle.
 * The actual face detection happens in [FaceAnalyzer]; this class only owns the
 * camera lifecycle binding and analysis use-case setup.
 *
 * Battery efficiency: camera is unbound when the screen is off (managed by
 * [OverlayLifecycleManager]). No camera preview is shown — analysis-only mode.
 */
@Singleton
class CameraController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val faceAnalyzer: FaceAnalyzer
) {
    private var cameraProvider: ProcessCameraProvider? = null

    /**
     * Binds the front camera to [lifecycleOwner] using [ImageAnalysis] for face detection.
     * Safe to call multiple times; rebinds if already bound.
     */
    suspend fun bind(lifecycleOwner: LifecycleOwner) {
        val provider = getCameraProvider()
        provider.unbindAll()

        val analysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
            .build()
            .also { it.setAnalyzer(ContextCompat.getMainExecutor(context), faceAnalyzer) }

        try {
            provider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_FRONT_CAMERA,
                analysis
            )
            Log.d(TAG, "Front camera bound for face analysis.")
        } catch (e: Exception) {
            Log.e(TAG, "Camera binding failed", e)
        }
    }

    /** Releases the camera binding. Should be called when AI detection is disabled. */
    fun unbind() {
        cameraProvider?.unbindAll()
        Log.d(TAG, "Camera unbound.")
    }

    private suspend fun getCameraProvider(): ProcessCameraProvider =
        cameraProvider ?: suspendCancellableCoroutine { cont ->
            val future = ProcessCameraProvider.getInstance(context)
            future.addListener({
                try {
                    val provider = future.get()
                    cameraProvider = provider
                    cont.resume(provider)
                } catch (e: Exception) {
                    cont.resumeWithException(e)
                }
            }, ContextCompat.getMainExecutor(context))
        }
}
