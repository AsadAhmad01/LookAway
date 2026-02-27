package com.lookaway.app.core.domain.usecase

import com.lookaway.app.core.data.PrivacyPreferences
import com.lookaway.app.core.domain.PrivacyMode
import com.lookaway.app.core.domain.PrivacySettings
import javax.inject.Inject

/**
 * Use case for updating any field on [PrivacySettings].
 * Accepts a lambda to transform the current settings.
 */
class UpdatePrivacySettingsUseCase @Inject constructor(
    private val preferences: PrivacyPreferences
) {
    suspend operator fun invoke(update: PrivacySettings.() -> PrivacySettings) {
        var currentSettings = PrivacySettings()
        preferences.settingsFlow.collect { settings ->
            currentSettings = settings
            return@collect
        }
        preferences.updateSettings(currentSettings.update())
    }

    suspend fun setEnabled(enabled: Boolean) {
        preferences.setEnabled(enabled)
    }

    suspend fun updateFull(settings: PrivacySettings) {
        preferences.updateSettings(settings)
    }
}
