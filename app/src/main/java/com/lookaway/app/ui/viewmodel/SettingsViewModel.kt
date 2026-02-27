package com.lookaway.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lookaway.app.core.data.PrivacyPreferences
import com.lookaway.app.core.domain.BlendMode
import com.lookaway.app.core.domain.PrivacySettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for the Settings screen.
 * Provides fine-grained controls for all shader parameters and service settings.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferences: PrivacyPreferences
) : ViewModel() {

    val settings: StateFlow<PrivacySettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, PrivacySettings())

    fun updateGamma(gamma: Float) = update { copy(gamma = gamma) }
    fun updateBlurRadius(radius: Float) = update { copy(blurRadius = radius) }
    fun updateBlurFalloff(falloff: Float) = update { copy(blurFalloff = falloff) }
    fun updateMaskDensity(density: Float) = update { copy(maskDensity = density) }
    fun updateBlendMode(mode: BlendMode) = update { copy(maskBlendMode = mode) }
    fun updateTemporalHz(hz: Int) = update { copy(temporalScrambleHz = hz) }
    fun updateReactionDelay(ms: Long) = update { copy(reactionDelayMs = ms) }
    fun updateAutoAdaptBrightness(enabled: Boolean) = update { copy(autoAdaptBrightness = enabled) }
    fun updateStartOnBoot(enabled: Boolean) = update { copy(startOnBoot = enabled) }

    fun addToWhitelist(packageName: String) = update {
        copy(whitelistedApps = whitelistedApps + packageName)
    }

    fun removeFromWhitelist(packageName: String) = update {
        copy(whitelistedApps = whitelistedApps - packageName)
    }

    private fun update(transform: PrivacySettings.() -> PrivacySettings) {
        viewModelScope.launch {
            preferences.updateSettings(settings.value.transform())
        }
    }
}
