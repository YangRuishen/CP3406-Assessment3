package au.edu.jcu.assessment.quickquiz.data.repository

import au.edu.jcu.assessment.quickquiz.domain.model.Answer
import au.edu.jcu.assessment.quickquiz.domain.model.Difficulty
import au.edu.jcu.assessment.quickquiz.domain.model.Question
import au.edu.jcu.assessment.quickquiz.domain.model.QuestionBatch
import au.edu.jcu.assessment.quickquiz.domain.model.Statistics
import kotlinx.coroutines.flow.Flow

/**
 * Single entry point for quiz data. The UI layer never talks to Retrofit or Room directly,
 * which keeps view models testable with fakes.
 */
interface QuizRepository {

    /** Loads questions for a session, falling back to the cache when the network fails. */
    suspend fun loadQuestions(difficulty: Difficulty, amount: Int): Result<QuestionBatch>

    /** Stores one submitted answer in the local database. */
    suspend fun saveAttempt(question: Question, answer: Answer)

    /** Updates the rotation stamp of the questions that were just shown. */
    suspend fun markShown(questions: List<Question>)

    /** Keeps the personal best streak if [streak] is higher than the stored value. */
    suspend fun recordBestStreak(streak: Int)

    /** Statistics assembled from Room aggregations and stored preferences. */
    fun observeStatistics(): Flow<Statistics>

    /** Number of answers recorded since local midnight. */
    fun observeAnswersToday(): Flow<Int>

    /** Removes the answer history and resets preferences. Used by the settings screen. */
    suspend fun clearAllData()
}
