package com.lookaway.app.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lookaway.app.ai.FaceAnalyzer
import com.lookaway.app.ai.GazeEstimator
import com.lookaway.app.ai.RiskMeter
import com.lookaway.app.ai.RiskScore
import com.lookaway.app.ai.ShoulderSurfDetector
import com.lookaway.app.core.data.PrivacyPreferences
import com.lookaway.app.core.domain.PrivacyMode
import com.lookaway.app.core.domain.PrivacySettings
import com.lookaway.app.environment.AmbientLightManager
import com.lookaway.app.hardware.DisplayInfoProvider
import com.lookaway.app.overlay.PermissionManager
import com.lookaway.app.overlay.PrivacyOverlayService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for the main Dashboard screen.
 *
 * Aggregates:
 *  - [PrivacySettings] from DataStore
 *  - [RiskScore] from the AI pipeline (face count, head tilt, brightness)
 *  - Shoulder surf alert state
 *  - Permission status
 *
 * Exposes a single [DashboardUiState] StateFlow for the Compose UI.
 */
@HiltViewModel
class DashboardViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: PrivacyPreferences,
    private val permissionManager: PermissionManager,
    private val faceAnalyzer: FaceAnalyzer,
    private val gazeEstimator: GazeEstimator,
    private val shoulderSurfDetector: ShoulderSurfDetector,
    private val riskMeter: RiskMeter,
    private val ambientLightManager: AmbientLightManager,
    private val displayInfoProvider: DisplayInfoProvider
) : ViewModel() {

    // ── UI State ──────────────────────────────────────────────────────────────

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        collectSettings()
        collectRiskSignals()
        collectShoulderSurf()
    }

    // ── Settings collection ───────────────────────────────────────────────────

    private fun collectSettings() {
        preferences.settingsFlow
            .onEach { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
            .launchIn(viewModelScope)
    }

    // ── Risk signals ──────────────────────────────────────────────────────────

    private fun collectRiskSignals() {
        combine(
            faceAnalyzer.facesFlow,
            ambientLightManager.luxFlow
        ) { faces, lux ->
            // Update shoulder surf detector
            shoulderSurfDetector.onFacesDetected(faces)

            // Compute risk score
            riskMeter.compute(faces, lux, imageWidth = 640, imageHeight = 480)
        }
            .onEach { score -> _uiState.update { it.copy(riskScore = score) } }
            .launchIn(viewModelScope)
    }

    private fun collectShoulderSurf() {
        shoulderSurfDetector.events
            .onEach { event ->
                _uiState.update { it.copy(shoulderSurfAlert = event.triggered) }
                // Auto-escalate settings if shoulder surf detected
                if (event.triggered) {
                    val current = _uiState.value.settings
                    if (current.isEnabled) {
                        preferences.updateSettings(current.copy(intensity = 1.0f))
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    // ── User actions ──────────────────────────────────────────────────────────

    fun toggleOverlay(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled && !permissionManager.hasOverlayPermission()) {
                _uiState.update { it.copy(showPermissionDialog = true) }
                return@launch
            }
            preferences.setEnabled(enabled)
            if (enabled) {
                context.startForegroundService(PrivacyOverlayService.startIntent(context))
            } else {
                context.startService(PrivacyOverlayService.stopIntent(context))
            }
        }
    }

    fun selectMode(mode: PrivacyMode) {
        viewModelScope.launch {
            val current = _uiState.value.settings
            preferences.updateSettings(current.copy(mode = mode))
        }
    }

    fun updateIntensity(intensity: Float) {
        viewModelScope.launch {
            val current = _uiState.value.settings
            preferences.updateSettings(current.copy(intensity = intensity))
        }
    }

    fun toggleAiDetection(enabled: Boolean) {
        viewModelScope.launch {
            val current = _uiState.value.settings
            preferences.updateSettings(current.copy(aiDetectionEnabled = enabled))
        }
    }

    fun toggleGazeTracking(enabled: Boolean) {
        viewModelScope.launch {
            val current = _uiState.value.settings
            preferences.updateSettings(current.copy(gazeTrackingEnabled = enabled))
        }
    }

    fun dismissPermissionDialog() {
        _uiState.update { it.copy(showPermissionDialog = false) }
    }

    fun dismissShoulderSurfAlert() {
        _uiState.update { it.copy(shoulderSurfAlert = false) }
    }

    /** Returns the list of outstanding permissions for the onboarding check. */
    fun pendingPermissions() = permissionManager.pendingPermissions()
    fun hasOverlayPermission() = permissionManager.hasOverlayPermission()
    fun overlayPermissionIntent() = permissionManager.overlayPermissionIntent()
    fun batteryOptimizationIntent() = permissionManager.batteryOptimizationIntent()
}

/**
 * Immutable UI state for the Dashboard screen.
 */
data class DashboardUiState(
    val settings: PrivacySettings = PrivacySettings(),
    val riskScore: RiskScore = RiskScore(),
    val shoulderSurfAlert: Boolean = false,
    val showPermissionDialog: Boolean = false
)
