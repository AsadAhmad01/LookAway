package com.lookaway.app.environment

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reads ambient light sensor data and exposes it as a [StateFlow].
 *
 * Used by the adaptive environment module to auto-scale overlay intensity:
 *  - Bright environments (>500 lux) → increase masking
 *  - Dark environments (<50 lux)    → reduce masking to avoid eye strain
 *
 * The sensor is registered at [SENSOR_DELAY_NORMAL] to minimize battery usage.
 * Pauses when the screen is off (managed by [OverlayLifecycleManager]).
 */
@Singleton
class AmbientLightManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val lightSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

    private val _luxFlow = MutableStateFlow(0f)
    val luxFlow: StateFlow<Float> = _luxFlow.asStateFlow()

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            _luxFlow.value = event.values[0]
        }
        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }

    /** Start listening to the ambient light sensor. Safe to call multiple times. */
    fun start() {
        lightSensor?.let {
            sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    /** Stop listening to save battery. Call when screen is off. */
    fun stop() {
        sensorManager.unregisterListener(listener)
    }

    /**
     * Computes an intensity multiplier based on current ambient lux.
     *
     * Mapping:
     *  - 0–50 lux   → 0.3× (dark room, reduce eye strain)
     *  - 50–500 lux → linear scale from 0.3 to 1.0
     *  - 500+ lux   → 1.0× (full intensity for outdoor brightness)
     */
    fun intensityMultiplier(lux: Float): Float {
        return when {
            lux < 50f   -> 0.3f
            lux > 500f  -> 1.0f
            else        -> 0.3f + ((lux - 50f) / 450f) * 0.7f
        }
    }

    /** Returns true if light sensor hardware is available. */
    val isAvailable: Boolean get() = lightSensor != null
}
