package com.example.androidai.ui.crorepati

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent

@Module
@InstallIn(ViewModelComponent::class)
internal object CrorepatiModule {
    @Provides
    fun provideQuizProvider(): QuizProvider = FakeQuiz
}
