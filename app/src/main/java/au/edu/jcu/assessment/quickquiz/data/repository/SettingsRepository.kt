package au.edu.jcu.assessment.quickquiz.data.repository

import kotlinx.coroutines.flow.Flow
import au.edu.jcu.assessment.quickquiz.domain.model.Difficulty
import au.edu.jcu.assessment.quickquiz.domain.model.UserSettings

/** Preferences surfaced to the settings screen and to the quiz configuration. */
interface SettingsRepository {

    val settings: Flow<UserSettings>

    suspend fun updateDifficulty(difficulty: Difficulty)

    suspend fun updateSoundEnabled(enabled: Boolean)

    suspend fun updateDailyGoal(goal: Int)

    suspend fun recordBestStreak(streak: Int)

    suspend fun resetPreferences()
}
