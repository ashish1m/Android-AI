package com.example.androidai.ui.bench

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ModelBenchModule {

    @Provides
    @Singleton
    fun provideModelBenchClient(
        @ApplicationContext context: Context
    ): ModelBenchClient {
        return RealModelBenchClient(context)
    }
}
