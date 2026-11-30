package au.edu.jcu.assessment.quickquiz.ui.screen.activity

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import au.edu.jcu.assessment.quickquiz.data.repository.QuizRepository
import au.edu.jcu.assessment.quickquiz.data.repository.SettingsRepository
import au.edu.jcu.assessment.quickquiz.domain.model.Answer
import au.edu.jcu.assessment.quickquiz.domain.model.Difficulty
import au.edu.jcu.assessment.quickquiz.domain.model.QuizSession
import javax.inject.Inject

/**
 * Owns the session lifecycle: loading questions, revealing feedback, persisting each
 * answer and producing the end of session summary.
 */
@HiltViewModel
class QuizViewModel @Inject constructor(
    private val repository: QuizRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<QuizUiState>(QuizUiState.Loading)
    val state: StateFlow<QuizUiState> = _state.asStateFlow()

    /** Mirrors the settings switch so the screen can decide whether to play a tone. */
    val soundEnabled: StateFlow<Boolean> = settingsRepository.settings
        .map { it.soundEnabled }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = true,
        )

    /** Injectable clock keeps the timing logic testable outside an Android device. */
    internal var elapsedMillis: () -> Long = { SystemClock.elapsedRealtime() }

    private var session = QuizSession(emptyList())
    private var questionStartedAt = 0L
    private var difficulty = Difficulty.MEDIUM
    private var started = false

    /** Starts a session once per screen visit; configuration changes must not restart it. */
    fun startIfNeeded(requested: Difficulty) {
        if (started) return
        started = true
        difficulty = requested
        load(requested)
    }

    /** Restarts the session with the same difficulty, used by "play again" and "retry". */
    fun restart(requested: Difficulty) {
        difficulty = requested
        started = true
        load(requested)
    }

    /** Reveals the answer for the current question. Further taps are ignored. */
    fun select(option: String) {
        val active = _state.value as? QuizUiState.Active ?: return
        if (active.revealed) return
        _state.value = active.copy(selected = option, revealed = true)
    }

    /** Persists the revealed answer and advances to the next question. */
    fun next() {
        val active = _state.value as? QuizUiState.Active ?: return
        val selected = active.selected ?: return
        val question = active.session.currentQuestion ?: return

        val duration = (elapsedMillis() - questionStartedAt).coerceAtLeast(0L)
        val answer = Answer(
            questionId = question.id,
            chosen = selected,
            isCorrect = selected == question.correctAnswer,
            durationMs = duration,
        )
        val updated = active.session.submitAnswer(selected, duration)
        questionStartedAt = elapsedMillis()

        viewModelScope.launch {
            repository.saveAttempt(question, answer)
            if (updated.isFinished) repository.recordBestStreak(updated.bestStreak)
        }

        _state.value = if (updated.isFinished) {
            QuizUiState.Finished(result = updated.toResult(), fromCache = active.fromCache)
        } else {
            QuizUiState.Active(session = updated, fromCache = active.fromCache)
        }
    }

    private fun load(requested: Difficulty) {
        viewModelScope.launch {
            _state.value = QuizUiState.Loading
            val goal = settingsRepository.settings.first().dailyGoal
            repository.loadQuestions(requested, goal)
                .onSuccess { batch ->
                    session = QuizSession(batch.questions)
                    questionStartedAt = elapsedMillis()
                    repository.markShown(batch.questions)
                    _state.value = QuizUiState.Active(
                        session = session,
                        fromCache = batch.fromCache,
                    )
                }
                .onFailure { error ->
                    _state.value = QuizUiState.Error(error.message ?: UNKNOWN_ERROR)
                }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val UNKNOWN_ERROR = "Unable to load questions"
    }
}
