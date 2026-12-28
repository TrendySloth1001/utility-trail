package com.utilitytrail.app.feature.sidebar.key

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface OwnAccessModule {
    @Binds
    fun bindOwnAccess(implementation: WirelessAccess): OwnAccess
}
