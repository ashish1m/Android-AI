package com.example.androidai.di

import android.content.Context
import com.example.androidai.ui.canrunai.DeviceFactsReader
import com.example.androidai.ui.canrunai.NanoStatusChecker
import com.example.androidai.util.DeviceFacts
import com.example.androidai.util.NanoStatus
import com.example.androidai.util.checkNano
import com.example.androidai.util.readDeviceFacts
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object CanRunAiModule {

    @Provides
    fun provideDeviceFactsReader(
        @ApplicationContext context: Context,
    ): DeviceFactsReader = object : DeviceFactsReader {
        override fun readFacts(): DeviceFacts = readDeviceFacts(context)
    }

    @Provides
    fun provideNanoStatusChecker(
        @ApplicationContext context: Context,
    ): NanoStatusChecker = object : NanoStatusChecker {
        override suspend fun checkNanoStatus(): NanoStatus = checkNano(context)
    }
}
