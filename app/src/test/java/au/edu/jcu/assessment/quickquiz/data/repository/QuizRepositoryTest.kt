package au.edu.jcu.assessment.quickquiz.data.repository

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import au.edu.jcu.assessment.quickquiz.data.local.AttemptEntity
import au.edu.jcu.assessment.quickquiz.data.local.QuestionEntity
import au.edu.jcu.assessment.quickquiz.data.remote.QuestionMapper
import au.edu.jcu.assessment.quickquiz.data.remote.TriviaResponseDto
import au.edu.jcu.assessment.quickquiz.domain.model.Answer
import au.edu.jcu.assessment.quickquiz.domain.model.Difficulty
import au.edu.jcu.assessment.quickquiz.domain.model.Question
import au.edu.jcu.assessment.quickquiz.domain.model.UserSettings
import au.edu.jcu.assessment.quickquiz.testing.FakeQuizDao
import au.edu.jcu.assessment.quickquiz.testing.FakeSettingsRepository
import au.edu.jcu.assessment.quickquiz.testing.FakeStatisticsDao
import au.edu.jcu.assessment.quickquiz.testing.FakeStore
import au.edu.jcu.assessment.quickquiz.testing.FakeTriviaApi
import au.edu.jcu.assessment.quickquiz.testing.triviaDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class QuizRepositoryTest {

    private val store = FakeStore()
    private val api = FakeTriviaApi()
    private val settings = FakeSettingsRepository(UserSettings(bestStreak = 4))
    private val repository = QuizRepositoryImpl(
        api = api,
        quizDao = FakeQuizDao(store),
        statisticsDao = FakeStatisticsDao(store),
        settingsRepository = settings,
        mapper = QuestionMapper(),
        ioDispatcher = UnconfinedTestDispatcher(),
    )

    private val zone = ZoneId.systemDefault()
    private val fixedNow = LocalDate.of(2026, 11, 30)
        .atTime(12, 0)
        .atZone(zone)
        .toInstant()
        .toEpochMilli()

    @Test
    fun loadQuestions_usesTheNetworkAndCachesTheResult() = runTest {
        repository.nowMillis = { fixedNow }
        api.response = TriviaResponseDto(responseCode = 0, results = listOf(triviaDto()))

        val batch = repository.loadQuestions(Difficulty.EASY, 5).getOrThrow()

        assertFalse(batch.fromCache)
        assertEquals(1, batch.questions.size)
        assertEquals("Mars", batch.questions.first().correctAnswer)
        assertEquals("easy", api.lastDifficulty)
        assertEquals(5, api.lastAmount)
        assertEquals(1, store.questions.value.size)
    }

    @Test
    fun loadQuestions_fallsBackToTheCacheWhenTheNetworkFails() = runTest {
        repository.nowMillis = { fixedNow }
        store.questions.value = listOf(cachedQuestion(id = "cache-1", difficulty = "easy"))
        api.error = IOException("No network")

        val batch = repository.loadQuestions(Difficulty.EASY, 5).getOrThrow()

        assertTrue(batch.fromCache)
        assertEquals("cache-1", batch.questions.first().id)
    }

    @Test
    fun loadQuestions_failsWhenTheNetworkAndTheCacheAreEmpty() = runTest {
        api.error = IOException("No network")

        val result = repository.loadQuestions(Difficulty.HARD, 5)

        assertTrue(result.isFailure)
        assertEquals("No network", result.exceptionOrNull()?.message)
    }

    @Test
    fun loadQuestions_failsWhenTheServiceReturnsAnErrorCode() = runTest {
        api.response = TriviaResponseDto(responseCode = 5, results = emptyList())

        assertTrue(repository.loadQuestions(Difficulty.MEDIUM, 5).isFailure)
    }

    @Test
    fun saveAttempt_storesTheAnswerInTheDatabase() = runTest {
        repository.nowMillis = { fixedNow }
        val question = Question(
            id = "q-1",
            category = "Science",
            difficulty = Difficulty.EASY,
            text = "Question?",
            correctAnswer = "Right",
            options = listOf("Right", "Wrong", "Other", "Last"),
        )

        repository.saveAttempt(question, Answer("q-1", "Right", isCorrect = true, durationMs = 1_200L))

        val stored = store.attempts.value.single()
        assertEquals("Science", stored.category)
        assertTrue(stored.isCorrect)
        assertEquals(fixedNow, stored.answeredAt)
    }

    @Test
    fun observeStatistics_aggregatesRoomDataAndPreferences() = runTest {
        repository.nowMillis = { fixedNow }
        store.attempts.value = listOf(
            attempt(category = "Science", correct = true, at = fixedNow),
            attempt(category = "Science", correct = false, at = fixedNow),
            attempt(category = "History", correct = true, at = fixedNow - ONE_DAY),
        )

        val statistics = repository.observeStatistics().first()

        assertEquals(3, statistics.totalAnswers)
        assertEquals(2, statistics.correctAnswers)
        assertEquals(4, statistics.bestStreak)
        assertEquals(2, statistics.categories.size)
        assertEquals(7, statistics.week.size)
        assertEquals(2, statistics.week.last().answered)
    }

    @Test
    fun observeAnswersToday_ignoresOlderAnswers() = runTest {
        repository.nowMillis = { fixedNow }
        store.attempts.value = listOf(
            attempt(category = "Science", correct = true, at = fixedNow),
            attempt(category = "Science", correct = true, at = fixedNow - ONE_DAY),
        )

        assertEquals(1, repository.observeAnswersToday().first())
    }

    @Test
    fun clearAllData_removesAnswersAndResetsPreferences() = runTest {
        store.attempts.value = listOf(attempt(category = "Science", correct = true, at = fixedNow))
        settings.recordBestStreak(9)

        repository.clearAllData()

        assertTrue(store.attempts.value.isEmpty())
        assertEquals(0, settings.current().bestStreak)
    }

    @Test
    fun recordBestStreak_keepsOnlyImprovements() = runTest {
        repository.recordBestStreak(2)
        assertEquals(4, settings.current().bestStreak)

        repository.recordBestStreak(7)
        assertEquals(7, settings.current().bestStreak)
    }

    private fun cachedQuestion(id: String, difficulty: String) = QuestionEntity(
        id = id,
        category = "Science",
        difficulty = difficulty,
        text = "Cached question?",
        correctAnswer = "Right",
        options = listOf("Right", "Wrong", "Other", "Last"),
        lastShownAt = 0L,
    )

    private fun attempt(category: String, correct: Boolean, at: Long) = AttemptEntity(
        questionId = "q-$at-$category",
        category = category,
        chosen = if (correct) "Right" else "Wrong",
        isCorrect = correct,
        answeredAt = at,
        durationMs = 1_000L,
    )

    private companion object {
        const val ONE_DAY = 24L * 60L * 60L * 1000L
    }
}
