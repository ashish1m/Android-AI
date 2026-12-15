package com.example.androidai.di

import com.example.androidai.domain.repository.GenerativeAiRepository
import com.example.androidai.domain.repository.InterviewSessionFactory
import com.example.androidai.domain.repository.QuizRepository
import com.example.androidai.domain.repository.RoastClientFactory
import com.example.androidai.domain.repository.SummariserSessionFactory
import com.example.androidai.domain.usecase.AskInitialInterviewQuestionUseCase
import com.example.androidai.domain.usecase.CountPromptTokensUseCase
import com.example.androidai.domain.usecase.CreateInterviewSessionUseCase
import com.example.androidai.domain.usecase.CreateSummariserSessionUseCase
import com.example.androidai.domain.usecase.EstimateSummaryTokensUseCase
import com.example.androidai.domain.usecase.EvaluateFinalInterviewTurnUseCase
import com.example.androidai.domain.usecase.EvaluateSamplingUseCase
import com.example.androidai.domain.usecase.GenerateQuizUseCase
import com.example.androidai.domain.usecase.ParseRoastResponseUseCase
import com.example.androidai.domain.usecase.ParseScorecardUseCase
import com.example.androidai.domain.usecase.PickSampleWordsUseCase
import com.example.androidai.domain.usecase.StreamCodeRoastUseCase
import com.example.androidai.domain.usecase.StreamPromptResponseUseCase
import com.example.androidai.domain.usecase.SubmitInterviewAnswerUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object UseCaseModule {

    @Provides
    fun provideCountPromptTokensUseCase(
        repository: GenerativeAiRepository,
    ) = CountPromptTokensUseCase(repository)

    @Provides
    fun provideStreamPromptResponseUseCase(
        repository: GenerativeAiRepository,
    ) = StreamPromptResponseUseCase(repository)

    @Provides
    fun provideStreamCodeRoastUseCase(
        roastClientFactory: RoastClientFactory,
    ) = StreamCodeRoastUseCase(roastClientFactory)

    @Provides
    fun provideCreateInterviewSessionUseCase(
        sessionFactory: InterviewSessionFactory,
    ) = CreateInterviewSessionUseCase(sessionFactory)

    @Provides
    fun provideGenerateQuizUseCase(
        quizRepository: QuizRepository,
    ) = GenerateQuizUseCase(quizRepository)

    @Provides
    fun provideAskInitialInterviewQuestionUseCase() = AskInitialInterviewQuestionUseCase()

    @Provides
    fun provideSubmitInterviewAnswerUseCase() = SubmitInterviewAnswerUseCase()

    @Provides
    fun provideEvaluateFinalInterviewTurnUseCase() = EvaluateFinalInterviewTurnUseCase()

    @Provides
    fun provideParseScorecardUseCase() = ParseScorecardUseCase()

    @Provides
    fun provideEvaluateSamplingUseCase() = EvaluateSamplingUseCase()

    @Provides
    fun providePickSampleWordsUseCase() = PickSampleWordsUseCase()

    @Provides
    fun provideParseRoastResponseUseCase() = ParseRoastResponseUseCase()

    @Provides
    fun provideCreateSummariserSessionUseCase(
        sessionFactory: SummariserSessionFactory,
    ) = CreateSummariserSessionUseCase(sessionFactory)

    @Provides
    fun provideEstimateSummaryTokensUseCase() = EstimateSummaryTokensUseCase()
}
