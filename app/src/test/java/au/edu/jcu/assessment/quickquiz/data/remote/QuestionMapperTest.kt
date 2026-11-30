package au.edu.jcu.assessment.quickquiz.data.remote

import au.edu.jcu.assessment.quickquiz.domain.model.Difficulty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestionMapperTest {

    private val mapper = QuestionMapper()

    @Test
    fun mapsEncodedPayloadToReadableQuestion() {
        val dto = TriviaQuestionDto(
            difficulty = "medium",
            category = "Science: Computers",
            question = "What does CPU stand for?",
            correctAnswer = "Central Processing Unit",
            incorrectAnswers = listOf("Central Process Unit", "Computer Personal Unit", "Central Processor Unit"),
        )

        val question = mapper.map(dto)

        assertNotNull(question)
        assertEquals("What does CPU stand for?", question!!.text)
        assertEquals("Central Processing Unit", question.correctAnswer)
        assertEquals(Difficulty.MEDIUM, question.difficulty)
        assertEquals("Science: Computers", question.category)
    }

    @Test
    fun keepsTheCorrectAnswerAmongTheOptions() {
        val dto = TriviaQuestionDto(
            question = "Which planet is known as the Red Planet?",
            correctAnswer = "Mars",
            incorrectAnswers = listOf("Venus", "Jupiter", "Saturn"),
        )

        val question = mapper.map(dto)

        assertNotNull(question)
        assertEquals(4, question!!.options.size)
        assertTrue(question.options.contains("Mars"))
    }

    @Test
    fun producesTheSameIdForTheSameQuestion() {
        val first = mapper.map(TriviaQuestionDto(question = "Same text", correctAnswer = "A", incorrectAnswers = listOf("B", "C", "D")))
        val second = mapper.map(TriviaQuestionDto(question = "Same text", correctAnswer = "A", incorrectAnswers = listOf("B", "C", "D")))

        assertEquals(first?.id, second?.id)
    }

    @Test
    fun producesDifferentIdsForDifferentQuestions() {
        val first = mapper.map(TriviaQuestionDto(question = "First", correctAnswer = "A", incorrectAnswers = listOf("B", "C", "D")))
        val second = mapper.map(TriviaQuestionDto(question = "Second", correctAnswer = "A", incorrectAnswers = listOf("B", "C", "D")))

        assertNotEquals(first?.id, second?.id)
    }

    @Test
    fun rejectsIncompletePayload() {
        val dto = TriviaQuestionDto(question = "Only three answers", correctAnswer = "A", incorrectAnswers = listOf("B", "C"))

        assertNull(mapper.map(dto))
    }
}
