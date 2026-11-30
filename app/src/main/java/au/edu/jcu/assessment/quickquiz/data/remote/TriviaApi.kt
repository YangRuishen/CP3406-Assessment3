package au.edu.jcu.assessment.quickquiz.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

/** Open Trivia DB API, https://opentdb.com/api_config.php */
interface TriviaApi {

    /**
     * Fetches multiple choice questions.
     *
     * @param amount number of questions to request.
     * @param difficulty one of "easy", "medium", "hard".
     * @param type always "multiple" for this app.
     */
    @GET("api.php")
    suspend fun fetchQuestions(
        @Query("amount") amount: Int,
        @Query("difficulty") difficulty: String,
        @Query("type") type: String = "multiple",
    ): TriviaResponseDto
}
