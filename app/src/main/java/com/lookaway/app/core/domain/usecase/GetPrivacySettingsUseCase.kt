package com.lookaway.app.core.domain.usecase

import com.lookaway.app.core.data.PrivacyPreferences
import com.lookaway.app.core.domain.PrivacySettings
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Use case that provides an observable stream of the current [PrivacySettings].
 */
class GetPrivacySettingsUseCase @Inject constructor(
    private val preferences: PrivacyPreferences
) {
    operator fun invoke(): Flow<PrivacySettings> = preferences.settingsFlow
}
