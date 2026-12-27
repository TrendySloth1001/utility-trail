package com.utilitytrail.app.core.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.utilitytrail.app.core.data.AppsRepository
import com.utilitytrail.app.core.data.ClipsRepository
import com.utilitytrail.app.core.data.DataStoreClipsRepository
import com.utilitytrail.app.core.data.DataStoreSettingsRepository
import com.utilitytrail.app.core.data.DataStoreSidebarRepository
import com.utilitytrail.app.core.data.DeviceAppsRepository
import com.utilitytrail.app.core.data.SettingsRepository
import com.utilitytrail.app.core.data.SidebarRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier
import javax.inject.Singleton

/** Clips get their own file, apart from settings. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ClipsStore

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {
    @Binds
    @Singleton
    abstract fun bindSettingsRepository(implementation: DataStoreSettingsRepository): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindSidebarRepository(implementation: DataStoreSidebarRepository): SidebarRepository

    @Binds
    @Singleton
    abstract fun bindAppsRepository(implementation: DeviceAppsRepository): AppsRepository

    @Binds
    @Singleton
    abstract fun bindClipsRepository(implementation: DataStoreClipsRepository): ClipsRepository

    companion object {
        @Provides
        @Singleton
        fun provideSettingsDataStore(
            @ApplicationContext context: Context,
        ): DataStore<Preferences> = createDataStore(context, name = "settings")

        @Provides
        @Singleton
        @ClipsStore
        fun provideClipsDataStore(
            @ApplicationContext context: Context,
        ): DataStore<Preferences> = createDataStore(context, name = "clips")

        private fun createDataStore(
            context: Context,
            name: String,
        ): DataStore<Preferences> =
            PreferenceDataStoreFactory.create(
                corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
                produceFile = { context.preferencesDataStoreFile(name) },
            )
    }
}
