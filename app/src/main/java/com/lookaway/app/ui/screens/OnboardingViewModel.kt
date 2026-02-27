package com.lookaway.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lookaway.app.core.data.PrivacyPreferences
import com.lookaway.app.overlay.PermissionManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    val preferences: PrivacyPreferences,
    val permissionManager: PermissionManager
) : ViewModel() {

    fun markDone() {
        viewModelScope.launch { preferences.setOnboardingDone() }
    }
}
