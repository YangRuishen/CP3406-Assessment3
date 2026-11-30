package au.edu.jcu.assessment.quickquiz.testing

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import au.edu.jcu.assessment.quickquiz.data.local.AccuracySummary
import au.edu.jcu.assessment.quickquiz.data.local.AttemptEntity
import au.edu.jcu.assessment.quickquiz.data.local.AttemptStamp
import au.edu.jcu.assessment.quickquiz.data.local.CategoryAccuracyRow
import au.edu.jcu.assessment.quickquiz.data.local.QuestionEntity
import au.edu.jcu.assessment.quickquiz.data.local.QuizDao
import au.edu.jcu.assessment.quickquiz.data.local.StatisticsDao
import au.edu.jcu.assessment.quickquiz.data.remote.TriviaApi
import au.edu.jcu.assessment.quickquiz.data.remote.TriviaQuestionDto
import au.edu.jcu.assessment.quickquiz.data.remote.TriviaResponseDto
import au.edu.jcu.assessment.quickquiz.data.repository.SettingsRepository
import au.edu.jcu.assessment.quickquiz.domain.model.Difficulty
import au.edu.jcu.assessment.quickquiz.domain.model.UserSettings

/**
 * In-memory database shared by the DAO fakes, so a write through [FakeQuizDao]
 * is immediately visible to [FakeStatisticsDao]. This mirrors one Room database
 * without needing an emulator.
 */
class FakeStore {
    val questions = MutableStateFlow<List<QuestionEntity>>(emptyList())
    val attempts = MutableStateFlow<List<AttemptEntity>>(emptyList())
}

class FakeQuizDao(private val store: FakeStore) : QuizDao {

    private var nextAttemptId = 1L

    override suspend fun upsertQuestions(questions: List<QuestionEntity>) {
        store.questions.update { current ->
            val byId = current.associateBy { it.id }.toMutableMap()
            questions.forEach { byId[it.id] = it }
            byId.values.toList()
        }
    }

    override suspend fun cachedQuestions(difficulty: String, limit: Int): List<QuestionEntity> =
        store.questions.value
            .filter { it.difficulty == difficulty }
            .take(limit)

    override suspend fun insertAttempt(attempt: AttemptEntity) {
        val stored = attempt.copy(id = nextAttemptId++)
        store.attempts.update { it + stored }
    }

    override suspend fun markShown(ids: List<String>, time: Long) {
        store.questions.update { current ->
            current.map { if (it.id in ids) it.copy(lastShownAt = time) else it }
        }
    }

    override fun observeAnswersSince(since: Long): Flow<Int> =
        store.attempts.map { attempts -> attempts.count { it.answeredAt >= since } }

    override suspend fun clearAttempts() {
        store.attempts.value = emptyList()
    }
}

class FakeStatisticsDao(private val store: FakeStore) : StatisticsDao {

    override fun observeSummary(): Flow<AccuracySummary> = store.attempts.map { attempts ->
        AccuracySummary(total = attempts.size, correct = attempts.count { it.isCorrect })
    }

    override fun observeCategoryAccuracy(): Flow<List<CategoryAccuracyRow>> =
        store.attempts.map { attempts ->
            attempts.groupBy { it.category }
                .map { (category, rows) ->
                    CategoryAccuracyRow(
                        category = category,
                        total = rows.size,
                        correct = rows.count { it.isCorrect },
                    )
                }
                .sortedByDescending { it.total }
        }

    override fun observeAttemptsSince(since: Long): Flow<List<AttemptStamp>> =
        store.attempts.map { attempts ->
            attempts.filter { it.answeredAt >= since }
                .map { AttemptStamp(it.answeredAt, it.isCorrect) }
        }
}

/** Trivia service double. Set [error] to simulate a network failure. */
class FakeTriviaApi : TriviaApi {

    var response: TriviaResponseDto = TriviaResponseDto(responseCode = 0, results = emptyList())
    var error: Exception? = null
    var lastDifficulty: String? = null
    var lastAmount: Int? = null

    override suspend fun fetchQuestions(
        amount: Int,
        difficulty: String,
        type: String,
    ): TriviaResponseDto {
        lastAmount = amount
        lastDifficulty = difficulty
        error?.let { throw it }
        return response
    }
}

/** Preferences double backed by a [MutableStateFlow]. */
class FakeSettingsRepository(initial: UserSettings = UserSettings()) : SettingsRepository {

    private val state = MutableStateFlow(initial)
    override val settings: Flow<UserSettings> = state

    override suspend fun updateDifficulty(difficulty: Difficulty) {
        state.update { it.copy(difficulty = difficulty) }
    }

    override suspend fun updateSoundEnabled(enabled: Boolean) {
        state.update { it.copy(soundEnabled = enabled) }
    }

    override suspend fun updateDailyGoal(goal: Int) {
        state.update { it.copy(dailyGoal = goal) }
    }

    override suspend fun recordBestStreak(streak: Int) {
        state.update { if (streak > it.bestStreak) it.copy(bestStreak = streak) else it }
    }

    override suspend fun resetPreferences() {
        state.value = UserSettings()
    }

    fun current(): UserSettings = state.value
}

/** Payload builder used by the repository tests. */
fun triviaDto(
    question: String = "Which planet is known as the Red Planet?",
    correctAnswer: String = "Mars",
    difficulty: String = "easy",
    category: String = "Science: Space",
): TriviaQuestionDto = TriviaQuestionDto(
    difficulty = difficulty,
    category = category,
    question = question,
    correctAnswer = correctAnswer,
    incorrectAnswers = listOf("Venus", "Jupiter", "Saturn"),
)
