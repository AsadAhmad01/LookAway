package com.lookaway.app.ai

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Shoulder Surf Event emitted when a secondary observer is detected.
 *
 * @param faceCount  Number of faces detected in the frame.
 * @param triggered  True when shoulder surfing condition is met.
 */
data class ShoulderSurfEvent(
    val faceCount: Int,
    val triggered: Boolean
)

/**
 * Detects potential shoulder surfers by checking the face count from [FaceAnalyzer].
 *
 * Policy:
 *  - If [facesDetected] > 1 for [reactionDelayMs] milliseconds: emit a triggered event.
 *  - Reverts to safe when face count drops back to ≤1.
 *
 * The delay prevents flickering on frame-to-frame noise. A debounce window
 * is maintained internally with a timestamp.
 */
@Singleton
class ShoulderSurfDetector @Inject constructor() {

    private val _events = MutableStateFlow(ShoulderSurfEvent(0, false))
    val events: Flow<ShoulderSurfEvent> = _events.asStateFlow()

    @Volatile private var reactionDelayMs: Long = 150L
    private var firstMultiFaceTimestamp: Long = 0L

    fun configure(delayMs: Long) {
        reactionDelayMs = delayMs
    }

    /**
     * Called on each [FaceAnalyzer] update with the current list of detected faces.
     * Updates the [events] flow accordingly.
     */
    fun onFacesDetected(faces: List<DetectedFace>) {
        val count = faces.size
        val now = System.currentTimeMillis()

        when {
            count > 1 -> {
                if (firstMultiFaceTimestamp == 0L) {
                    firstMultiFaceTimestamp = now
                }
                val elapsed = now - firstMultiFaceTimestamp
                val triggered = elapsed >= reactionDelayMs
                _events.value = ShoulderSurfEvent(count, triggered)
            }
            else -> {
                firstMultiFaceTimestamp = 0L
                _events.value = ShoulderSurfEvent(count, triggered = false)
            }
        }
    }
}
