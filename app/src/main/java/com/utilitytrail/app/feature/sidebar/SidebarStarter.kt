package com.utilitytrail.app.feature.sidebar

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Starts the sidebar service. It stops by itself when the sidebar is turned off. */
class SidebarStarter
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) {
        fun start() = SidebarService.start(context)
    }
