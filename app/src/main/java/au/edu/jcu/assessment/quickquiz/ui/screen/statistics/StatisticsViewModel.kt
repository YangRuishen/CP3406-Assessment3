package au.edu.jcu.assessment.quickquiz.ui.screen.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import au.edu.jcu.assessment.quickquiz.data.repository.QuizRepository
import au.edu.jcu.assessment.quickquiz.domain.model.Statistics
import javax.inject.Inject

/** Streams the aggregated statistics; Room re-emits whenever an answer is inserted. */
@HiltViewModel
class StatisticsViewModel @Inject constructor(
    repository: QuizRepository,
) : ViewModel() {

    val state: StateFlow<Statistics> = repository.observeStatistics().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = Statistics(),
    )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
