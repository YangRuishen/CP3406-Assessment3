package au.edu.jcu.assessment.quickquiz.ui.screen.activity

import au.edu.jcu.assessment.quickquiz.domain.model.QuizResult
import au.edu.jcu.assessment.quickquiz.domain.model.QuizSession

/** Screen states for the learning activity. */
sealed interface QuizUiState {

    /** Questions are being fetched or read from the cache. */
    data object Loading : QuizUiState

    /** A question is on screen. [selected] is null until the learner taps an option. */
    data class Active(
        val session: QuizSession,
        val selected: String? = null,
        val revealed: Boolean = false,
        val fromCache: Boolean = false,
    ) : QuizUiState

    /** Every question has been answered. */
    data class Finished(
        val result: QuizResult,
        val fromCache: Boolean,
    ) : QuizUiState

    /** The request failed and no cached questions were available. */
    data class Error(val message: String) : QuizUiState
}
