package com.utilitytrail.app.feature.sidebar.key

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.MutableStateFlow

/** This edition has no Essential Key, and never goes online. */
@Module
@InstallIn(SingletonComponent::class)
object OwnAccessModule {
    @Provides
    fun provideOwnAccess(): OwnAccess =
        object : OwnAccess {
            override val isSupported = false
            override val isPaired = MutableStateFlow(false)
            override val step = MutableStateFlow(PairingStep.Idle)

            override fun pairAndRun(commands: List<SpaceCommand>) = Unit

            override fun cancel() = Unit

            override suspend fun run(commands: List<SpaceCommand>) = false

            override suspend fun forget() = Unit
        }
}
