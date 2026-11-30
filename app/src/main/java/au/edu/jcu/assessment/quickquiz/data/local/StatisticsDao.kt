package au.edu.jcu.assessment.quickquiz.data.local

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Aggregations used by the statistics screen. All work is done by SQLite. */
@Dao
interface StatisticsDao {

    /** Totals across the whole history. COALESCE keeps the values non null on an empty table. */
    @Query("SELECT COUNT(*) AS total, COALESCE(SUM(isCorrect), 0) AS correct FROM attempts")
    fun observeSummary(): Flow<AccuracySummary>

    /** Accuracy per category, most practised first. */
    @Query(
        "SELECT category, COUNT(*) AS total, COALESCE(SUM(isCorrect), 0) AS correct " +
            "FROM attempts GROUP BY category ORDER BY total DESC",
    )
    fun observeCategoryAccuracy(): Flow<List<CategoryAccuracyRow>>

    /** Raw attempts since a timestamp; the repository groups them by day for the trend chart. */
    @Query("SELECT answeredAt, isCorrect FROM attempts WHERE answeredAt >= :since ORDER BY answeredAt ASC")
    fun observeAttemptsSince(since: Long): Flow<List<AttemptStamp>>
}

/** Projection returned by [StatisticsDao.observeSummary]. */
data class AccuracySummary(val total: Int = 0, val correct: Int = 0)

/** Projection returned by [StatisticsDao.observeCategoryAccuracy]. */
data class CategoryAccuracyRow(val category: String, val total: Int, val correct: Int)

/** Projection returned by [StatisticsDao.observeAttemptsSince]. */
data class AttemptStamp(val answeredAt: Long, val isCorrect: Boolean)
