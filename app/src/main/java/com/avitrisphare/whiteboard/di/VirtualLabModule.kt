package com.avitrisphare.whiteboard.di

import com.avitrisphare.whiteboard.data.virtuallab.LocalVirtualLabAnalytics
import com.avitrisphare.whiteboard.data.virtuallab.VirtualLabAnalytics
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class VirtualLabModule {

    @Binds
    @Singleton
    abstract fun bindVirtualLabAnalytics(
        impl: LocalVirtualLabAnalytics
    ): VirtualLabAnalytics
}
