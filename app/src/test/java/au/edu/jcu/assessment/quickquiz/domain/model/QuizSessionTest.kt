package au.edu.jcu.assessment.quickquiz.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizSessionTest {

    private val questions = listOf(
        question("q1", "Correct one"),
        question("q2", "Correct two"),
    )

    private fun question(id: String, correct: String) = Question(
        id = id,
        category = "General",
        difficulty = Difficulty.EASY,
        text = "Question $id",
        correctAnswer = correct,
        options = listOf(correct, "wrong a", "wrong b", "wrong c"),
    )

    @Test
    fun startsOnTheFirstQuestion() {
        val session = QuizSession(questions)

        assertEquals(questions.first(), session.currentQuestion)
        assertFalse(session.isFinished)
        assertEquals(0f, session.progress, 0.001f)
    }

    @Test
    fun correctAnswerIncrementsTheStreak() {
        val session = QuizSession(questions).submitAnswer("Correct one", 1_200L)

        assertEquals(1, session.streak)
        assertEquals(1, session.bestStreak)
        assertEquals(1, session.correctCount)
        assertEquals(questions[1], session.currentQuestion)
        assertEquals(0.5f, session.progress, 0.001f)
    }

    @Test
    fun wrongAnswerResetsTheCurrentStreakButKeepsTheBest() {
        val session = QuizSession(questions)
            .submitAnswer("Correct one", 900L)
            .submitAnswer("wrong a", 1_500L)

        assertEquals(0, session.streak)
        assertEquals(1, session.bestStreak)
        assertEquals(1, session.correctCount)
    }

    @Test
    fun finishesAfterTheLastQuestion() {
        val session = QuizSession(questions)
            .submitAnswer("Correct one", 800L)
            .submitAnswer("Correct two", 800L)

        assertTrue(session.isFinished)
        assertNull(session.currentQuestion)
        assertEquals(1f, session.progress, 0.001f)
        assertEquals(
            QuizResult(totalQuestions = 2, correctAnswers = 2, bestStreak = 2),
            session.toResult(),
        )
    }

    @Test
    fun answeringAfterTheEndChangesNothing() {
        val session = QuizSession(listOf(questions.first())).submitAnswer("Correct one", 500L)
        val repeated = session.submitAnswer("Correct one", 500L)

        assertEquals(session, repeated)
    }

    @Test
    fun accuracyIsZeroForEmptyResult() {
        assertEquals(0f, QuizSession(emptyList()).toResult().accuracy, 0.001f)
    }
}
