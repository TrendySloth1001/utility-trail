package com.utilitytrail.app.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.utilitytrail.app.core.di.ClipsStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import javax.inject.Inject

class DataStoreClipsRepository
    @Inject
    constructor(
        @param:ClipsStore private val dataStore: DataStore<Preferences>,
    ) : ClipsRepository {
        override val clips: Flow<List<String>> =
            dataStore.data
                .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
                .map { it.readClips() }

        override suspend fun add(text: String) {
            if (text.isBlank()) return
            val clip = text.take(MAX_LENGTH)
            save { clips -> (listOf(clip) + (clips - clip)).take(MAX_CLIPS) }
        }

        override suspend fun remove(text: String) = save { it - text }

        private suspend fun save(transform: (List<String>) -> List<String>) {
            dataStore.edit { it[KEY] = Json.encodeToString(transform(it.readClips())) }
        }

        private fun Preferences.readClips(): List<String> = this[KEY]?.let { Json.decodeFromString(it) } ?: emptyList()

        companion object {
            const val MAX_CLIPS = 20
            private const val MAX_LENGTH = 10_000
            private val KEY = stringPreferencesKey("clips")
        }
    }
