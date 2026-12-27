package com.utilitytrail.app.core.data

import kotlinx.coroutines.flow.Flow

/** Text the user chose to keep. Stored on the device only. */
interface ClipsRepository {
    /** Newest first. */
    val clips: Flow<List<String>>

    suspend fun add(text: String)

    suspend fun remove(text: String)
}
