package au.edu.jcu.assessment.quickquiz.ui.screen.landing

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import au.edu.jcu.assessment.quickquiz.domain.model.Difficulty
import au.edu.jcu.assessment.quickquiz.ui.theme.QuickQuizTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI test for the landing screen. LandingContent is stateless, so the test renders it
 * directly without starting Hilt or a repository.
 */
@RunWith(AndroidJUnit4::class)
class LandingContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var startedDifficulty: Difficulty? = null
    private var statisticsOpened = false
    private var settingsOpened = false

    private fun render(state: LandingUiState) {
        composeRule.setContent {
            QuickQuizTheme {
                LandingContent(
                    state = state,
                    onStartQuiz = { startedDifficulty = it },
                    onOpenStatistics = { statisticsOpened = true },
                    onOpenSettings = { settingsOpened = true },
                )
            }
        }
    }

    @Test
    fun showsGoalProgressAndEntryPoints() {
        render(LandingUiState(answeredToday = 2, dailyGoal = 5))

        composeRule.onNodeWithText("Today's goal").assertIsDisplayed()
        composeRule.onNodeWithText("2 of 5 answered").assertIsDisplayed()
        composeRule.onNodeWithText("Start quiz").assertIsDisplayed()
        composeRule.onNodeWithText("My statistics").assertIsDisplayed()
        composeRule.onNodeWithText("Settings").assertIsDisplayed()
    }

    @Test
    fun startButtonReportsTheConfiguredDifficulty() {
        render(LandingUiState(answeredToday = 0, dailyGoal = 5, difficulty = Difficulty.HARD))

        composeRule.onNodeWithText("Start quiz").performClick()

        composeRule.runOnIdle { assertEquals(Difficulty.HARD, startedDifficulty) }
    }

    @Test
    fun shortcutsOpenTheirScreens() {
        render(LandingUiState())

        composeRule.onNodeWithText("My statistics").performClick()
        composeRule.onNodeWithText("Settings").performClick()

        composeRule.runOnIdle {
            assertTrue(statisticsOpened)
            assertTrue(settingsOpened)
        }
    }
}
