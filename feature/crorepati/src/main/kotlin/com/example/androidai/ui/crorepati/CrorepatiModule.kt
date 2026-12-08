package com.example.androidai.ui.crorepati

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent

@Module
@InstallIn(ViewModelComponent::class)
internal abstract class CrorepatiModule {
    @Binds
    abstract fun bindQuizProvider(impl: FirebaseQuizProvider): QuizProvider
}
