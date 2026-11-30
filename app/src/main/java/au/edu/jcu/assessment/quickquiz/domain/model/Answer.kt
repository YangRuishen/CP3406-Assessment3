package au.edu.jcu.assessment.quickquiz.domain.model

/**
 * A single submitted choice.
 *
 * @property durationMs time spent on the question before answering.
 */
data class Answer(
    val questionId: String,
    val chosen: String,
    val isCorrect: Boolean,
    val durationMs: Long,
)
