package com.example.androidai.ui.chat

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ChatModule {

    @Provides
    @Singleton
    fun provideLocalLlmClient(
        @ApplicationContext context: Context
    ): LocalLlmClient {
        return RealLocalLlmClient(context)
    }
}
