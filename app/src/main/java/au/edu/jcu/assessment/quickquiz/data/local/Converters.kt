package au.edu.jcu.assessment.quickquiz.data.local

import androidx.room.TypeConverter
import kotlinx.serialization.json.Json

/** Stores question options as JSON in a single column instead of a child table. */
class Converters {

    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromOptions(options: List<String>): String = json.encodeToString(options)

    @TypeConverter
    fun toOptions(raw: String): List<String> =
        runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
}
