package au.edu.jcu.assessment.quickquiz.domain.model

/**
 * Result of a question request.
 *
 * @property fromCache true when the network call failed and cached questions were served,
 * so the UI can tell the learner why the set may be older.
 */
data class QuestionBatch(
    val questions: List<Question>,
    val fromCache: Boolean,
)
