package au.edu.jcu.assessment.quickquiz.data.remote

import au.edu.jcu.assessment.quickquiz.domain.model.Difficulty
import au.edu.jcu.assessment.quickquiz.domain.model.Question
import java.util.UUID
import kotlin.random.Random

/**
 * Converts network payloads into domain questions.
 *
 * The mapper rejects incomplete payloads instead of showing broken questions, and
 * shuffles answers with a seed derived from the question text so that the order is
 * stable for tests while the correct answer is not always in the same position.
 */
class QuestionMapper(private val decoder: HtmlDecoder = HtmlDecoder()) {

    fun map(dto: TriviaQuestionDto): Question? {
        val text = decoder.decode(dto.question).trim()
        val correct = decoder.decode(dto.correctAnswer).trim()
        val incorrect = dto.incorrectAnswers
            .map { decoder.decode(it).trim() }
            .filter { it.isNotEmpty() }

        if (text.isEmpty() || correct.isEmpty() || incorrect.size != EXPECTED_WRONG_ANSWERS) {
            return null
        }

        val options = (incorrect + correct).shuffled(Random(text.hashCode()))
        return Question(
            id = stableId(text, options),
            category = decoder.decode(dto.category).trim(),
            difficulty = Difficulty.fromApiValue(dto.difficulty),
            text = text,
            correctAnswer = correct,
            options = options,
        )
    }

    /** Identifier that survives repeated downloads of the same question. */
    private fun stableId(text: String, options: List<String>): String {
        val seed = text + options.sorted().joinToString(separator = "|")
        return UUID.nameUUIDFromBytes(seed.toByteArray()).toString()
    }

    private companion object {
        const val EXPECTED_WRONG_ANSWERS = 3
    }
}
