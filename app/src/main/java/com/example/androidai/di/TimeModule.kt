package com.example.androidai.di

import android.os.SystemClock
import com.example.androidai.common.ElapsedTimeClock
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlin.time.TimeSource

@Module
@InstallIn(SingletonComponent::class)
object TimeModule {

    @Provides
    fun provideTimeSource(): TimeSource = TimeSource.Monotonic

    @Provides
    fun provideElapsedTimeClock(): ElapsedTimeClock =
        ElapsedTimeClock { SystemClock.elapsedRealtime() }
}
