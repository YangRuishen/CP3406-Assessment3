package au.edu.jcu.assessment.quickquiz.ui.screen.activity

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import au.edu.jcu.assessment.quickquiz.R
import au.edu.jcu.assessment.quickquiz.domain.model.Difficulty
import au.edu.jcu.assessment.quickquiz.ui.component.EmptyState
import au.edu.jcu.assessment.quickquiz.ui.component.difficultyLabel

@Composable
fun QuizScreen(
    difficulty: Difficulty,
    onExit: () -> Unit,
    viewModel: QuizViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val soundEnabled by viewModel.soundEnabled.collectAsStateWithLifecycle()
    var confirmExit by remember { mutableStateOf(false) }

    LaunchedEffect(difficulty) { viewModel.startIfNeeded(difficulty) }

    QuizContent(
        state = state,
        soundEnabled = soundEnabled,
        onSelect = viewModel::select,
        onNext = viewModel::next,
        onRetry = { viewModel.restart(difficulty) },
        onPlayAgain = { viewModel.restart(difficulty) },
        onExit = {
            if (state is QuizUiState.Active) confirmExit = true else onExit()
        },
    )

    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text(text = stringResource(R.string.quiz_exit_title)) },
            text = { Text(text = stringResource(R.string.quiz_exit_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmExit = false
                        onExit()
                    },
                ) {
                    Text(text = stringResource(R.string.quiz_exit_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmExit = false }) {
                    Text(text = stringResource(R.string.quiz_exit_cancel))
                }
            },
        )
    }
}

/**
 * Stateless quiz screen. Keeping it free of view models allows the layout and the
 * feedback states to be verified with Compose UI tests.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizContent(
    state: QuizUiState,
    soundEnabled: Boolean,
    onSelect: (String) -> Unit,
    onNext: () -> Unit,
    onRetry: () -> Unit,
    onPlayAgain: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val playTone = rememberFeedbackTone()
    LaunchedEffect(state, soundEnabled) {
        if (soundEnabled && state is QuizUiState.Active && state.revealed) {
            val question = state.session.currentQuestion
            playTone(state.selected == question?.correctAnswer)
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.app_name)) },
                navigationIcon = {
                    IconButton(onClick = onExit) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.common_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (state) {
                is QuizUiState.Loading -> LoadingBody()
                is QuizUiState.Error -> ErrorBody(message = state.message, onRetry = onRetry)
                is QuizUiState.Active -> ActiveBody(
                    state = state,
                    onSelect = onSelect,
                    onNext = onNext,
                )
                is QuizUiState.Finished -> FinishedBody(
                    state = state,
                    onPlayAgain = onPlayAgain,
                    onExit = onExit,
                )
            }
        }
    }
}

@Composable
private fun LoadingBody() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 64.dp),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun ErrorBody(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        EmptyState(
            title = stringResource(R.string.quiz_error_title),
            body = stringResource(R.string.quiz_error_body),
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(
            onClick = onRetry,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(text = stringResource(R.string.quiz_retry))
        }
    }
}

@Composable
private fun ActiveBody(
    state: QuizUiState.Active,
    onSelect: (String) -> Unit,
    onNext: () -> Unit,
) {
    val session = state.session
    val question = session.currentQuestion ?: return

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(
                R.string.quiz_question_counter,
                session.currentIndex + 1,
                session.questions.size,
            ),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.weight(1f))
        if (state.fromCache) {
            OfflineBadge()
        }
    }

    LinearProgressIndicator(
        progress = { session.progress },
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp),
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "${question.category} \u00B7 ${difficultyLabel(question.difficulty)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = question.text,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }

    question.options.forEach { option ->
        val visual = when {
            !state.revealed -> OptionVisual.Idle
            option == question.correctAnswer -> OptionVisual.Correct
            option == state.selected -> OptionVisual.Wrong
            else -> OptionVisual.Muted
        }
        OptionCard(
            text = option,
            visual = visual,
            enabled = !state.revealed,
            onClick = { onSelect(option) },
        )
    }

    if (state.revealed) {
        val isCorrect = state.selected == question.correctAnswer
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (isCorrect) {
                    stringResource(R.string.quiz_correct)
                } else {
                    stringResource(R.string.quiz_incorrect, question.correctAnswer)
                },
                style = MaterialTheme.typography.titleLarge,
                color = if (isCorrect) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.error
                },
                modifier = Modifier.weight(1f),
            )
        }
        Button(
            onClick = onNext,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
        ) {
            Text(text = stringResource(R.string.quiz_next))
        }
    }
}

@Composable
private fun FinishedBody(
    state: QuizUiState.Finished,
    onPlayAgain: () -> Unit,
    onExit: () -> Unit,
) {
    val result = state.result
    val percent = (result.accuracy * 100).toInt()

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.quiz_result_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                text = stringResource(
                    R.string.quiz_result_score,
                    result.correctAnswers,
                    result.totalQuestions,
                ),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                text = stringResource(R.string.statistics_percent, percent),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                text = stringResource(R.string.quiz_result_streak, result.bestStreak),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }

    Button(
        onClick = onPlayAgain,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
    ) {
        Text(text = stringResource(R.string.quiz_play_again))
    }
    OutlinedButton(
        onClick = onExit,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
    ) {
        Text(text = stringResource(R.string.quiz_back_home))
    }
}

@Composable
private fun OfflineBadge() {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        shape = RoundedCornerShape(percent = 50),
    ) {
        Text(
            text = stringResource(R.string.quiz_offline),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        )
    }
}

private enum class OptionVisual { Idle, Correct, Wrong, Muted }

@Composable
private fun OptionCard(
    text: String,
    visual: OptionVisual,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val container = when (visual) {
        OptionVisual.Idle -> MaterialTheme.colorScheme.surface
        OptionVisual.Correct -> MaterialTheme.colorScheme.secondaryContainer
        OptionVisual.Wrong -> MaterialTheme.colorScheme.errorContainer
        OptionVisual.Muted -> MaterialTheme.colorScheme.surfaceVariant
    }
    val content = when (visual) {
        OptionVisual.Idle -> MaterialTheme.colorScheme.onSurface
        OptionVisual.Correct -> MaterialTheme.colorScheme.onSecondaryContainer
        OptionVisual.Wrong -> MaterialTheme.colorScheme.onErrorContainer
        OptionVisual.Muted -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Card(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        shape = RoundedCornerShape(14.dp),
        border = if (visual == OptionVisual.Idle) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        } else {
            null
        },
        colors = CardDefaults.cardColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = container,
            disabledContentColor = content,
        ),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
        )
    }
}

/** Short tone for answer feedback. Released with the composable lifetime. */
@Composable
private fun rememberFeedbackTone(): (Boolean) -> Unit {
    val tone = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, TONE_VOLUME) }.getOrNull()
    }
    DisposableEffect(tone) {
        onDispose { tone?.release() }
    }
    return remember(tone) {
        { correct: Boolean ->
            tone?.startTone(
                if (correct) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_NACK,
                TONE_DURATION_MS,
            )
        }
    }
}

private const val TONE_VOLUME = 60
private const val TONE_DURATION_MS = 140
