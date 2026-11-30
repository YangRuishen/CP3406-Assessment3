package au.edu.jcu.assessment.quickquiz.domain.model

/** Summary of a finished session. */
data class QuizResult(
    val totalQuestions: Int,
    val correctAnswers: Int,
    val bestStreak: Int,
) {
    val accuracy: Float
        get() = if (totalQuestions == 0) 0f else correctAnswers.toFloat() / totalQuestions
}
