package com.utilitytrail.app.feature.onboarding

import androidx.lifecycle.ViewModel
import com.utilitytrail.app.core.data.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel
    @Inject
    constructor(
        private val settingsRepository: SettingsRepository,
    ) : ViewModel() {
        fun finish() {
            // Not in viewModelScope, which ends as soon as the screen closes and could cancel this.
            CoroutineScope(Dispatchers.IO).launch { settingsRepository.setIntroSeen() }
        }
    }
