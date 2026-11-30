package au.edu.jcu.assessment.quickquiz.domain.model

/**
 * Difficulty levels offered by the trivia service and by the settings screen.
 *
 * @property apiValue the value expected by the Open Trivia DB query string.
 */
enum class Difficulty(val apiValue: String) {
    EASY("easy"),
    MEDIUM("medium"),
    HARD("hard");

    companion object {
        /** Returns a matching difficulty, defaulting to [MEDIUM] for unknown input. */
        fun fromApiValue(value: String?): Difficulty =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: MEDIUM
    }
}
