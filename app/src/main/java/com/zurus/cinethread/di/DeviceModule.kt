package com.zurus.cinethread.di

import com.zurus.cinethread.data.device.DeviceInfoProvider
import com.zurus.cinethread.data.device.DeviceInfoProviderImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * D14 (docs/debugging.md): привязка [DeviceInfoProvider] →
 * [DeviceInfoProviderImpl] (как репозитории в [RepositoryModule]).
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class DeviceModule {

    @Binds
    @Singleton
    abstract fun bindDeviceInfoProvider(impl: DeviceInfoProviderImpl): DeviceInfoProvider
}
