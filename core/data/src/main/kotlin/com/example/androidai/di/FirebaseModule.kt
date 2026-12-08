package com.example.androidai.di

import com.google.firebase.Firebase
import com.google.firebase.ai.FirebaseAI
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object FirebaseModule {

    private const val MODEL_NAME = "gemini-3.6-flash"

    @Provides
    @Singleton
    fun provideFirebaseAi(): FirebaseAI =
        Firebase.ai(backend = GenerativeBackend.googleAI())

    @Provides
    @Singleton
    fun provideGenerativeModel(firebaseAi: FirebaseAI): GenerativeModel =
        firebaseAi.generativeModel(MODEL_NAME)
}
