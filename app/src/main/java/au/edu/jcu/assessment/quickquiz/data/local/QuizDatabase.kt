package au.edu.jcu.assessment.quickquiz.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/** Local database holding the question cache and the answer history. */
@Database(
    entities = [QuestionEntity::class, AttemptEntity::class],
    version = 1,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class QuizDatabase : RoomDatabase() {
    abstract fun quizDao(): QuizDao
    abstract fun statisticsDao(): StatisticsDao
}
