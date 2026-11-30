package au.edu.jcu.assessment.quickquiz.ui.screen.activity

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import au.edu.jcu.assessment.quickquiz.data.remote.QuestionMapper
import au.edu.jcu.assessment.quickquiz.data.remote.TriviaResponseDto
import au.edu.jcu.assessment.quickquiz.data.repository.QuizRepositoryImpl
import au.edu.jcu.assessment.quickquiz.domain.model.Difficulty
import au.edu.jcu.assessment.quickquiz.domain.model.UserSettings
import au.edu.jcu.assessment.quickquiz.testing.FakeQuizDao
import au.edu.jcu.assessment.quickquiz.testing.FakeSettingsRepository
import au.edu.jcu.assessment.quickquiz.testing.FakeStatisticsDao
import au.edu.jcu.assessment.quickquiz.testing.FakeStore
import au.edu.jcu.assessment.quickquiz.testing.FakeTriviaApi
import au.edu.jcu.assessment.quickquiz.testing.MainDispatcherRule
import au.edu.jcu.assessment.quickquiz.testing.triviaDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QuizViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val store = FakeStore()
    private val api = FakeTriviaApi()
    private val settings = FakeSettingsRepository(UserSettings(dailyGoal = 2))
    private val repository = QuizRepositoryImpl(
        api = api,
        quizDao = FakeQuizDao(store),
        statisticsDao = FakeStatisticsDao(store),
        settingsRepository = settings,
        mapper = QuestionMapper(),
        ioDispatcher = UnconfinedTestDispatcher(),
    )

    private lateinit var viewModel: QuizViewModel

    @Before
    fun setUp() {
        viewModel = QuizViewModel(repository, settings)
        viewModel.elapsedMillis = { 0L }
    }

    @Test
    fun startIfNeeded_loadsAQuestionAndShowsTheFirstItem() = runTest {
        api.response = TriviaResponseDto(
            responseCode = 0,
            results = listOf(triviaDto(question = "First question"), triviaDto(question = "Second question")),
        )
        val subscription = backgroundScope.launch { viewModel.state.collect {} }

        viewModel.startIfNeeded(Difficulty.EASY)

        val state = viewModel.state.value
        assertTrue(state is QuizUiState.Active)
        val active = state as QuizUiState.Active
        assertEquals("First question", active.session.currentQuestion?.text)
        assertEquals(2, active.session.questions.size)
        subscription.cancel()
    }

    @Test
    fun startIfNeeded_isIdempotentForConfigurationChanges() = runTest {
        api.response = TriviaResponseDto(responseCode = 0, results = listOf(triviaDto()))
        val subscription = backgroundScope.launch { viewModel.state.collect {} }

        viewModel.startIfNeeded(Difficulty.EASY)
        api.response = TriviaResponseDto(responseCode = 0, results = emptyList())
        viewModel.startIfNeeded(Difficulty.HARD)

        val active = viewModel.state.value as QuizUiState.Active
        assertEquals(Difficulty.EASY, active.session.currentQuestion?.difficulty)
        subscription.cancel()
    }

    @Test
    fun select_revealsTheAnswerWithoutAdvancing() = runTest {
        api.response = TriviaResponseDto(responseCode = 0, results = listOf(triviaDto()))
        val subscription = backgroundScope.launch { viewModel.state.collect {} }
        viewModel.startIfNeeded(Difficulty.EASY)

        viewModel.select("Venus")

        val active = viewModel.state.value as QuizUiState.Active
        assertTrue(active.revealed)
        assertEquals("Venus", active.selected)
        assertEquals(0, active.session.currentIndex)
        subscription.cancel()
    }

    @Test
    fun select_isIgnoredOnceTheAnswerIsRevealed() = runTest {
        api.response = TriviaResponseDto(responseCode = 0, results = listOf(triviaDto()))
        val subscription = backgroundScope.launch { viewModel.state.collect {} }
        viewModel.startIfNeeded(Difficulty.EASY)

        viewModel.select("Venus")
        viewModel.select("Mars")

        val active = viewModel.state.value as QuizUiState.Active
        assertEquals("Venus", active.selected)
        subscription.cancel()
    }

    @Test
    fun next_persistsTheAnswerAndAdvances() = runTest {
        api.response = TriviaResponseDto(
            responseCode = 0,
            results = listOf(triviaDto(question = "First"), triviaDto(question = "Second")),
        )
        val subscription = backgroundScope.launch { viewModel.state.collect {} }
        viewModel.startIfNeeded(Difficulty.EASY)

        viewModel.select("Mars")
        viewModel.next()

        assertEquals(1, store.attempts.value.size)
        assertTrue(store.attempts.value.single().isCorrect)
        val active = viewModel.state.value as QuizUiState.Active
        assertEquals(1, active.session.currentIndex)
        assertEquals("Second", active.session.currentQuestion?.text)
        subscription.cancel()
    }

    @Test
    fun answeringEveryQuestion_finishesTheSessionAndStoresTheBestStreak() = runTest {
        api.response = TriviaResponseDto(
            responseCode = 0,
            results = listOf(triviaDto(question = "First"), triviaDto(question = "Second")),
        )
        val subscription = backgroundScope.launch { viewModel.state.collect {} }
        viewModel.startIfNeeded(Difficulty.EASY)

        repeat(2) {
            val active = viewModel.state.value as QuizUiState.Active
            viewModel.select(active.session.currentQuestion!!.correctAnswer)
            viewModel.next()
        }

        val finished = viewModel.state.value as QuizUiState.Finished
        assertEquals(2, finished.result.correctAnswers)
        assertEquals(2, finished.result.totalQuestions)
        assertEquals(1f, finished.result.accuracy, 0.001f)
        assertEquals(2, settings.current().bestStreak)
        assertEquals(2, store.attempts.value.size)
        subscription.cancel()
    }

    @Test
    fun failedLoad_showsAnErrorState() = runTest {
        api.error = java.io.IOException("Offline")
        val subscription = backgroundScope.launch { viewModel.state.collect {} }

        viewModel.startIfNeeded(Difficulty.MEDIUM)

        val state = viewModel.state.value
        assertTrue(state is QuizUiState.Error)
        assertEquals("Offline", (state as QuizUiState.Error).message)
        subscription.cancel()
    }
}
