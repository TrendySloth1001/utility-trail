package com.utilitytrail.app.feature.sidebar.fps

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class FrameRateViewModel
    @Inject
    constructor(
        private val access: FrameRateAccess,
    ) : ViewModel() {
        val setup: StateFlow<FrameRateSetup> = access.setup

        fun refresh() = access.refresh()

        /** Returns false if only the Shizuku app can change the user's earlier answer. */
        fun requestShizuku(): Boolean = access.requestShizuku()
    }
