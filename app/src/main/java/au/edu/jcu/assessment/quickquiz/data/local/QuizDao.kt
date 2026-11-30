package au.edu.jcu.assessment.quickquiz.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Cache and answer persistence for the quiz feature. */
@Dao
interface QuizDao {

    /** Inserts questions, or updates the rows whose primary key already exists. */
    @Upsert
    suspend fun upsertQuestions(questions: List<QuestionEntity>)

    /**
     * Cached questions for a difficulty, randomly ordered so a retry after a
     * network failure does not replay the same set in the same order.
     */
    @Query("SELECT * FROM questions WHERE difficulty = :difficulty ORDER BY RANDOM() LIMIT :limit")
    suspend fun cachedQuestions(difficulty: String, limit: Int): List<QuestionEntity>

    @Insert
    suspend fun insertAttempt(attempt: AttemptEntity)

    /** Marks questions as shown so the cache can rotate its oldest entries. */
    @Query("UPDATE questions SET lastShownAt = :time WHERE id IN (:ids)")
    suspend fun markShown(ids: List<String>, time: Long)

    /** Number of answers recorded since [since], used by the landing progress card. */
    @Query("SELECT COUNT(*) FROM attempts WHERE answeredAt >= :since")
    fun observeAnswersSince(since: Long): Flow<Int>

    @Query("DELETE FROM attempts")
    suspend fun clearAttempts()
}
