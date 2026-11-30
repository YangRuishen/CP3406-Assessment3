package au.edu.jcu.assessment.quickquiz.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import au.edu.jcu.assessment.quickquiz.domain.model.Difficulty
import au.edu.jcu.assessment.quickquiz.domain.model.UserSettings
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** DataStore instance owned by the application context. */
val Context.quickQuizDataStore: DataStore<Preferences> by preferencesDataStore(name = "quickquiz_settings")

/**
 * Stores preferences with DataStore instead of SharedPreferences: reads are flows,
 * writes are transactional, and no disk I/O happens on the main thread.
 */
@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    override val settings: Flow<UserSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            UserSettings(
                difficulty = Difficulty.fromApiValue(preferences[KEY_DIFFICULTY]),
                soundEnabled = preferences[KEY_SOUND] ?: true,
                dailyGoal = preferences[KEY_DAILY_GOAL] ?: UserSettings.DEFAULT_GOAL,
                bestStreak = preferences[KEY_BEST_STREAK] ?: 0,
            )
        }

    override suspend fun updateDifficulty(difficulty: Difficulty) {
        dataStore.edit { it[KEY_DIFFICULTY] = difficulty.apiValue }
    }

    override suspend fun updateSoundEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_SOUND] = enabled }
    }

    override suspend fun updateDailyGoal(goal: Int) {
        dataStore.edit { it[KEY_DAILY_GOAL] = goal }
    }

    override suspend fun recordBestStreak(streak: Int) {
        dataStore.edit { preferences ->
            val stored = preferences[KEY_BEST_STREAK] ?: 0
            if (streak > stored) preferences[KEY_BEST_STREAK] = streak
        }
    }

    override suspend fun resetPreferences() {
        dataStore.edit { it.clear() }
    }

    private companion object {
        val KEY_DIFFICULTY = stringPreferencesKey("difficulty")
        val KEY_SOUND = booleanPreferencesKey("sound_enabled")
        val KEY_DAILY_GOAL = intPreferencesKey("daily_goal")
        val KEY_BEST_STREAK = intPreferencesKey("best_streak")
    }
}
