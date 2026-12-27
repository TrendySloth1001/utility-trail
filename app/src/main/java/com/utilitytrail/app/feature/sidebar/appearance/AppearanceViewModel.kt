package com.utilitytrail.app.feature.sidebar.appearance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.utilitytrail.app.core.data.SidebarRepository
import com.utilitytrail.app.core.model.SidebarSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppearanceViewModel
    @Inject
    constructor(
        private val sidebarRepository: SidebarRepository,
    ) : ViewModel() {
        /** Null while loading. */
        val settings: StateFlow<SidebarSettings?> =
            sidebarRepository.settings.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
                initialValue = null,
            )

        fun update(transform: (SidebarSettings) -> SidebarSettings) {
            viewModelScope.launch { sidebarRepository.update(transform) }
        }
    }
