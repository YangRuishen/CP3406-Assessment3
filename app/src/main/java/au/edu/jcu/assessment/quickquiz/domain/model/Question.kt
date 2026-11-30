package au.edu.jcu.assessment.quickquiz.domain.model

/**
 * One multiple choice question, already decoded and ready for the UI.
 *
 * @property id stable identifier derived from the question text, used as cache key.
 * @property options the four answers in the order they should be shown.
 */
data class Question(
    val id: String,
    val category: String,
    val difficulty: Difficulty,
    val text: String,
    val correctAnswer: String,
    val options: List<String>,
)
