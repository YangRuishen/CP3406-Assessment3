package au.edu.jcu.assessment.quickquiz.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import au.edu.jcu.assessment.quickquiz.data.repository.QuizRepository
import au.edu.jcu.assessment.quickquiz.data.repository.QuizRepositoryImpl
import au.edu.jcu.assessment.quickquiz.data.repository.SettingsRepository
import au.edu.jcu.assessment.quickquiz.data.repository.SettingsRepositoryImpl
import javax.inject.Singleton

/** Binds repository interfaces to their implementations so view models depend on abstractions. */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindQuizRepository(impl: QuizRepositoryImpl): QuizRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository
}
