package au.edu.jcu.assessment.quickquiz.domain.model

/** User preferences persisted with DataStore. */
data class UserSettings(
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val soundEnabled: Boolean = true,
    val dailyGoal: Int = DEFAULT_GOAL,
    val bestStreak: Int = 0,
) {
    companion object {
        const val DEFAULT_GOAL = 5
        val ALLOWED_GOALS = listOf(5, 10)
    }
}
