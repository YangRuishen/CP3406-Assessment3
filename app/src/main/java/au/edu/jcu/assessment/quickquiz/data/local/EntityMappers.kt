package au.edu.jcu.assessment.quickquiz.data.local

import au.edu.jcu.assessment.quickquiz.domain.model.Difficulty
import au.edu.jcu.assessment.quickquiz.domain.model.Question

/** Maps a cached row back to a domain question. */
fun QuestionEntity.toDomain(): Question = Question(
    id = id,
    category = category,
    difficulty = Difficulty.fromApiValue(difficulty),
    text = text,
    correctAnswer = correctAnswer,
    options = options,
)

/** Maps a domain question to the cached row, stamping the time it was stored. */
fun Question.toEntity(now: Long): QuestionEntity = QuestionEntity(
    id = id,
    category = category,
    difficulty = difficulty.apiValue,
    text = text,
    correctAnswer = correctAnswer,
    options = options,
    lastShownAt = now,
)
