package com.maxigimenez.nodes.di

import com.maxigimenez.nodes.core.platform.AndroidImageCompressor
import com.maxigimenez.nodes.core.platform.AndroidMediaStorageSaver
import com.maxigimenez.nodes.core.platform.AndroidReminderAlarmScheduler
import com.maxigimenez.nodes.core.platform.ImageCompressor
import com.maxigimenez.nodes.core.platform.MediaStorageSaver
import com.maxigimenez.nodes.core.platform.ReminderAlarmScheduler
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PlatformModule {

    @Binds
    @Singleton
    abstract fun bindImageCompressor(impl: AndroidImageCompressor): ImageCompressor

    @Binds
    @Singleton
    abstract fun bindMediaStorageSaver(impl: AndroidMediaStorageSaver): MediaStorageSaver

    @Binds
    @Singleton
    abstract fun bindReminderAlarmScheduler(impl: AndroidReminderAlarmScheduler): ReminderAlarmScheduler
}
