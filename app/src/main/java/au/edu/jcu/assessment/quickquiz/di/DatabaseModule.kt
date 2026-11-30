package au.edu.jcu.assessment.quickquiz.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import au.edu.jcu.assessment.quickquiz.data.local.QuizDao
import au.edu.jcu.assessment.quickquiz.data.local.QuizDatabase
import au.edu.jcu.assessment.quickquiz.data.local.StatisticsDao
import javax.inject.Singleton

/** Room database and DAO providers. */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private const val DATABASE_NAME = "quickquiz.db"

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): QuizDatabase =
        Room.databaseBuilder(context, QuizDatabase::class.java, DATABASE_NAME)
            .build()

    @Provides
    fun provideQuizDao(database: QuizDatabase): QuizDao = database.quizDao()

    @Provides
    fun provideStatisticsDao(database: QuizDatabase): StatisticsDao = database.statisticsDao()
}
