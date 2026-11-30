package au.edu.jcu.assessment.quickquiz.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import au.edu.jcu.assessment.quickquiz.data.local.QuestionEntity
import au.edu.jcu.assessment.quickquiz.data.local.QuizDao
import au.edu.jcu.assessment.quickquiz.data.local.StatisticsDao
import au.edu.jcu.assessment.quickquiz.data.local.toDomain
import au.edu.jcu.assessment.quickquiz.data.local.toEntity
import au.edu.jcu.assessment.quickquiz.data.remote.QuestionMapper
import au.edu.jcu.assessment.quickquiz.data.remote.TriviaApi
import au.edu.jcu.assessment.quickquiz.di.IoDispatcher
import au.edu.jcu.assessment.quickquiz.domain.model.Answer
import au.edu.jcu.assessment.quickquiz.domain.model.CategoryAccuracy
import au.edu.jcu.assessment.quickquiz.domain.model.DailyActivity
import au.edu.jcu.assessment.quickquiz.domain.model.Difficulty
import au.edu.jcu.assessment.quickquiz.domain.model.Question
import au.edu.jcu.assessment.quickquiz.domain.model.QuestionBatch
import au.edu.jcu.assessment.quickquiz.domain.model.Statistics
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Combines the remote trivia source with the local Room cache.
 *
 * Read path: try the network, cache the result, and only fall back to the cache when the
 * request fails. That keeps the app usable on a train with no signal without hiding the
 * fact that the questions may be older than the latest set.
 */
@Singleton
class QuizRepositoryImpl @Inject constructor(
    private val api: TriviaApi,
    private val quizDao: QuizDao,
    private val statisticsDao: StatisticsDao,
    private val settingsRepository: SettingsRepository,
    private val mapper: QuestionMapper,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : QuizRepository {

    /** Injectable clock so tests can control "today". */
    internal var nowMillis: () -> Long = System::currentTimeMillis

    override suspend fun loadQuestions(difficulty: Difficulty, amount: Int): Result<QuestionBatch> =
        withContext(ioDispatcher) {
            try {
                val response = api.fetchQuestions(
                    amount = amount,
                    difficulty = difficulty.apiValue,
                    type = "multiple",
                )
                if (response.responseCode != RESPONSE_OK) {
                    throw IOException("Trivia service returned code ${response.responseCode}")
                }
                val questions = response.results.mapNotNull(mapper::map)
                if (questions.isEmpty()) throw IOException("No usable questions in the response")

                quizDao.upsertQuestions(questions.map { it.toEntity(nowMillis()) })
                Result.success(QuestionBatch(questions, fromCache = false))
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                val cached = quizDao.cachedQuestions(difficulty.apiValue, amount)
                if (cached.isEmpty()) {
                    Result.failure(error)
                } else {
                    Result.success(QuestionBatch(cached.map(QuestionEntity::toDomain), fromCache = true))
                }
            }
        }

    override suspend fun saveAttempt(question: Question, answer: Answer) = withContext(ioDispatcher) {
        quizDao.insertAttempt(
            au.edu.jcu.assessment.quickquiz.data.local.AttemptEntity(
                questionId = question.id,
                category = question.category,
                chosen = answer.chosen,
                isCorrect = answer.isCorrect,
                answeredAt = nowMillis(),
                durationMs = answer.durationMs,
            ),
        )
    }

    override suspend fun markShown(questions: List<Question>) = withContext(ioDispatcher) {
        if (questions.isEmpty()) return@withContext
        quizDao.markShown(questions.map { it.id }, nowMillis())
    }

    override suspend fun recordBestStreak(streak: Int) {
        settingsRepository.recordBestStreak(streak)
    }

    override fun observeStatistics(): Flow<Statistics> {
        val since = startOfWindow()
        return combine(
            statisticsDao.observeSummary(),
            statisticsDao.observeCategoryAccuracy(),
            statisticsDao.observeAttemptsSince(since),
            settingsRepository.settings,
        ) { summary, categories, stamps, settings ->
            Statistics(
                totalAnswers = summary.total,
                correctAnswers = summary.correct,
                bestStreak = settings.bestStreak,
                categories = categories.map { CategoryAccuracy(it.category, it.total, it.correct) },
                week = buildWeek(stamps.map { it.answeredAt to it.isCorrect }),
            )
        }
    }

    override fun observeAnswersToday(): Flow<Int> = quizDao.observeAnswersSince(startOfToday())

    override suspend fun clearAllData() = withContext(ioDispatcher) {
        quizDao.clearAttempts()
        settingsRepository.resetPreferences()
    }

    private fun zone(): ZoneId = ZoneId.systemDefault()

    private fun today(): LocalDate = Instant.ofEpochMilli(nowMillis()).atZone(zone()).toLocalDate()

    private fun startOfToday(): Long =
        today().atStartOfDay(zone()).toInstant().toEpochMilli()

    /** Window shown on the trend chart: six days back plus today. */
    private fun startOfWindow(): Long =
        today().minusDays((WEIGHT_DAYS - 1).toLong()).atStartOfDay(zone()).toInstant().toEpochMilli()

    private fun buildWeek(attempts: List<Pair<Long, Boolean>>): List<DailyActivity> {
        val perDay = attempts.groupBy { Instant.ofEpochMilli(it.first).atZone(zone()).toLocalDate() }
        val lastDay = today()
        return (WEIGHT_DAYS - 1 downTo 0).map { offset ->
            val day = lastDay.minusDays(offset.toLong())
            val entries = perDay[day].orEmpty()
            DailyActivity(day = day, answered = entries.size, correct = entries.count { it.second })
        }
    }

    private companion object {
        const val RESPONSE_OK = 0
        const val WEIGHT_DAYS = 7
    }
}
