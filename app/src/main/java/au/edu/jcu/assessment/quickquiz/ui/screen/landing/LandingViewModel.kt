package au.edu.jcu.assessment.quickquiz.ui.screen.landing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import au.edu.jcu.assessment.quickquiz.data.repository.QuizRepository
import au.edu.jcu.assessment.quickquiz.data.repository.SettingsRepository
import au.edu.jcu.assessment.quickquiz.domain.model.Difficulty
import javax.inject.Inject

/** What the landing screen needs to show: goal progress and the active difficulty. */
data class LandingUiState(
    val answeredToday: Int = 0,
    val dailyGoal: Int = 5,
    val difficulty: Difficulty = Difficulty.MEDIUM,
)

/**
 * Combines the persisted goal with today's answer count so the progress card
 * updates the moment a session ends.
 */
@HiltViewModel
class LandingViewModel @Inject constructor(
    quizRepository: QuizRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    val state: StateFlow<LandingUiState> =
        combine(settingsRepository.settings, quizRepository.observeAnswersToday()) { settings, answered ->
            LandingUiState(
                answeredToday = answered,
                dailyGoal = settings.dailyGoal,
                difficulty = settings.difficulty,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = LandingUiState(),
        )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
