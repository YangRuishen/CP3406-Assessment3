package au.edu.jcu.assessment.quickquiz.ui.screen.activity

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import au.edu.jcu.assessment.quickquiz.domain.model.Difficulty
import au.edu.jcu.assessment.quickquiz.domain.model.Question
import au.edu.jcu.assessment.quickquiz.domain.model.QuizSession
import au.edu.jcu.assessment.quickquiz.ui.theme.QuickQuizTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** UI test for the question screen, covering the reveal and advance interaction. */
@RunWith(AndroidJUnit4::class)
class QuizContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val question = Question(
        id = "q-1",
        category = "Science: Space",
        difficulty = Difficulty.EASY,
        text = "Which planet is known as the Red Planet?",
        correctAnswer = "Mars",
        options = listOf("Venus", "Mars", "Jupiter", "Saturn"),
    )

    private var selected: String? = null
    private var advanced = false

    private fun render(state: QuizUiState) {
        composeRule.setContent {
            QuickQuizTheme {
                QuizContent(
                    state = state,
                    soundEnabled = false,
                    onSelect = { selected = it },
                    onNext = { advanced = true },
                    onRetry = {},
                    onPlayAgain = {},
                    onExit = {},
                )
            }
        }
    }

    @Test
    fun showsQuestionAndOptions() {
        render(QuizUiState.Active(QuizSession(listOf(question))))

        composeRule.onNodeWithText("Question 1 of 1").assertIsDisplayed()
        composeRule.onNodeWithText(question.text).assertIsDisplayed()
        composeRule.onNodeWithText("Mars").assertIsDisplayed()
    }

    @Test
    fun tappingAnOptionRevealsTheAnswer() {
        render(QuizUiState.Active(QuizSession(listOf(question))))

        composeRule.onNodeWithText("Venus").performClick()

        composeRule.runOnIdle { assertEquals("Venus", selected) }
    }

    @Test
    fun revealedAnswerOffersTheNextQuestion() {
        render(QuizUiState.Active(QuizSession(listOf(question)), selected = "Mars", revealed = true))

        composeRule.onNodeWithText("Correct").assertIsDisplayed()
        composeRule.onNodeWithText("Next question").performClick()

        composeRule.runOnIdle { assertEquals(true, advanced) }
    }
}
