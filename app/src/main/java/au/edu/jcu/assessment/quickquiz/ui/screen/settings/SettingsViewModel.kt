package au.edu.jcu.assessment.quickquiz.ui.screen.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import au.edu.jcu.assessment.quickquiz.data.repository.QuizRepository
import au.edu.jcu.assessment.quickquiz.data.repository.SettingsRepository
import au.edu.jcu.assessment.quickquiz.domain.model.Difficulty
import au.edu.jcu.assessment.quickquiz.domain.model.UserSettings
import javax.inject.Inject

/** Writes preferences through the repository; the screen reads the resulting flow. */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val quizRepository: QuizRepository,
) : ViewModel() {

    val state: StateFlow<UserSettings> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = UserSettings(),
    )

    fun setDifficulty(difficulty: Difficulty) {
        viewModelScope.launch { settingsRepository.updateDifficulty(difficulty) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateSoundEnabled(enabled) }
    }

    fun setDailyGoal(goal: Int) {
        viewModelScope.launch { settingsRepository.updateDailyGoal(goal) }
    }

    /** Removes answer history and preferences: the learner stays in control of the data. */
    fun clearAllData() {
        viewModelScope.launch { quizRepository.clearAllData() }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
