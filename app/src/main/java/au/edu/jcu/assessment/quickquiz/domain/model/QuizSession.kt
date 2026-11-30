package au.edu.jcu.assessment.quickquiz.domain.model

/**
 * Immutable state of a practice session (retrieval practice, one question at a time).
 *
 * The class holds no Android dependency on purpose: every rule about scoring and
 * streaks can be verified with plain JVM unit tests.
 */
data class QuizSession(
    val questions: List<Question>,
    val currentIndex: Int = 0,
    val answers: List<Answer> = emptyList(),
    val streak: Int = 0,
    val bestStreak: Int = 0,
) {
    /** Question currently on screen, or null once the session is over. */
    val currentQuestion: Question?
        get() = questions.getOrNull(currentIndex)

    val isFinished: Boolean
        get() = currentIndex >= questions.size

    /** Fraction of the session completed, in the range 0..1. */
    val progress: Float
        get() = if (questions.isEmpty()) 0f else (currentIndex.toFloat() / questions.size).coerceIn(0f, 1f)

    val correctCount: Int
        get() = answers.count { it.isCorrect }

    /**
     * Records the answer for the current question and moves to the next one.
     * Calling this on a finished session returns the same instance unchanged.
     */
    fun submitAnswer(chosen: String, durationMs: Long): QuizSession {
        val question = currentQuestion ?: return this
        val isCorrect = chosen == question.correctAnswer
        val updatedStreak = if (isCorrect) streak + 1 else 0
        return copy(
            currentIndex = currentIndex + 1,
            answers = answers + Answer(question.id, chosen, isCorrect, durationMs),
            streak = updatedStreak,
            bestStreak = maxOf(bestStreak, updatedStreak),
        )
    }

    fun toResult(): QuizResult = QuizResult(
        totalQuestions = questions.size,
        correctAnswers = correctCount,
        bestStreak = bestStreak,
    )
}
