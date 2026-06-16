package com.example.data.database

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "memory_notes")
data class MemoryNote(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val originalText: String,
    val keyKeyword: String,
    val parsedInformation: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "scheduled_tasks")
data class ScheduledTask(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val contactName: String,
    val contactPhone: String,
    val message: String,
    val taskType: String, // "WHATSAPP", "SMS", "CALL"
    val timeInMillis: Long,
    val isCompleted: Boolean = false
)

@Dao
interface JarvisDao {
    // Memory Notes
    @Query("SELECT * FROM memory_notes ORDER BY timestamp DESC")
    fun getAllMemoryNotes(): Flow<List<MemoryNote>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemoryNote(note: MemoryNote)

    @Query("DELETE FROM memory_notes WHERE id = :id")
    suspend fun deleteMemoryNote(id: Int)

    @Query("SELECT * FROM memory_notes")
    suspend fun getMemoryNotesList(): List<MemoryNote>

    // Scheduled Tasks
    @Query("SELECT * FROM scheduled_tasks ORDER BY timeInMillis ASC")
    fun getAllScheduledTasks(): Flow<List<ScheduledTask>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScheduledTask(task: ScheduledTask): Long

    @Query("UPDATE scheduled_tasks SET isCompleted = :completed WHERE id = :id")
    suspend fun setTaskCompleted(id: Int, completed: Boolean)

    @Query("DELETE FROM scheduled_tasks WHERE id = :id")
    suspend fun deleteScheduledTask(id: Int)

    @Query("SELECT * FROM scheduled_tasks WHERE isCompleted = 0 AND timeInMillis >= :currentTime")
    suspend fun getPendingTasks(currentTime: Long): List<ScheduledTask>
}

@Database(entities = [MemoryNote::class, ScheduledTask::class], version = 1, exportSchema = false)
abstract class JarvisDatabase : RoomDatabase() {
    abstract val dao: JarvisDao

    companion object {
        @Volatile
        private var INSTANCE: JarvisDatabase? = null

        fun getDatabase(context: Context): JarvisDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    JarvisDatabase::class.java,
                    "jarvis_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
