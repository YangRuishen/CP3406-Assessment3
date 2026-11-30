package au.edu.jcu.assessment.quickquiz.domain.model

import java.time.LocalDate

/** Accuracy for one trivia category. */
data class CategoryAccuracy(
    val category: String,
    val total: Int,
    val correct: Int,
) {
    val accuracy: Float
        get() = if (total == 0) 0f else correct.toFloat() / total
}

/** Answers recorded on a single day, used by the weekly trend chart. */
data class DailyActivity(
    val day: LocalDate,
    val answered: Int,
    val correct: Int,
)

/** Everything the statistics screen needs, assembled from Room and DataStore. */
data class Statistics(
    val totalAnswers: Int = 0,
    val correctAnswers: Int = 0,
    val bestStreak: Int = 0,
    val categories: List<CategoryAccuracy> = emptyList(),
    val week: List<DailyActivity> = emptyList(),
) {
    val accuracy: Float
        get() = if (totalAnswers == 0) 0f else correctAnswers.toFloat() / totalAnswers

    val isEmpty: Boolean
        get() = totalAnswers == 0
}
