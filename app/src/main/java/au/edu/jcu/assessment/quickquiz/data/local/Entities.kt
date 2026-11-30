package au.edu.jcu.assessment.quickquiz.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Cached copy of a question so a session can start without a network call.
 * The primary key is derived from the question text, so re-downloading the same
 * question updates the row instead of duplicating it.
 */
@Entity(tableName = "questions")
data class QuestionEntity(
    @PrimaryKey val id: String,
    val category: String,
    val difficulty: String,
    val text: String,
    val correctAnswer: String,
    val options: List<String>,
    val lastShownAt: Long,
)

/**
 * One submitted answer. This table is the single source of truth for statistics,
 * which is why the category is copied here: aggregations then avoid a join.
 */
@Entity(
    tableName = "attempts",
    indices = [Index("answeredAt"), Index("category")],
)
data class AttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val questionId: String,
    val category: String,
    val chosen: String,
    val isCorrect: Boolean,
    val answeredAt: Long,
    val durationMs: Long,
)
