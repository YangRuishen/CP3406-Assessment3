package au.edu.jcu.assessment.quickquiz.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Envelope returned by the trivia endpoint. responseCode 0 means success. */
@Serializable
data class TriviaResponseDto(
    @SerialName("response_code") val responseCode: Int = 0,
    val results: List<TriviaQuestionDto> = emptyList(),
)

/**
 * Raw question as delivered by the service. Text fields are HTML encoded,
 * so they must pass through [HtmlDecoder] before use.
 */
@Serializable
data class TriviaQuestionDto(
    val type: String = "multiple",
    val difficulty: String = "easy",
    val category: String = "",
    val question: String = "",
    @SerialName("correct_answer") val correctAnswer: String = "",
    @SerialName("incorrect_answers") val incorrectAnswers: List<String> = emptyList(),
)
