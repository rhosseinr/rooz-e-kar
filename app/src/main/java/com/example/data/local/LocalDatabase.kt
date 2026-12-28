package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "local_lists")
data class LocalTodoListEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorKey: String,
    val iconKey: String,
    val groupName: String = "",
    val pinned: Boolean = false,
    val sortOrder: Long,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Entity(tableName = "local_tasks")
data class LocalTodoTaskEntity(
    @PrimaryKey val id: String,
    val listId: String,
    val title: String,
    val note: String,
    val completed: Boolean,
    val important: Boolean,
    val myDay: Boolean,
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val cardColorKey: String = "DEFAULT",
    val labelsJson: String = "[]",
    val dueDateEpochMs: Long?,
    val reminderAtEpochMs: Long? = null,
    val repeatRule: String,
    val stepsJson: String,
    val completedAtEpochMs: Long?,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

@Dao
interface LocalTodoDao {
    @Query("SELECT * FROM local_lists ORDER BY sortOrder ASC, createdAtMs ASC")
    fun observeLists(): Flow<List<LocalTodoListEntity>>

    @Query("SELECT * FROM local_tasks ORDER BY createdAtMs DESC")
    fun observeTasks(): Flow<List<LocalTodoTaskEntity>>

    @Query("SELECT * FROM local_lists")
    suspend fun getAllListsOnce(): List<LocalTodoListEntity>

    @Query("SELECT * FROM local_tasks")
    suspend fun getAllTasksOnce(): List<LocalTodoTaskEntity>

    @Query("SELECT * FROM local_tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: String): LocalTodoTaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertList(list: LocalTodoListEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: LocalTodoTaskEntity)

    @Query("DELETE FROM local_lists WHERE id = :id")
    suspend fun deleteListById(id: String)

    @Query("DELETE FROM local_tasks WHERE id = :id")
    suspend fun deleteTaskById(id: String)

    @Query("UPDATE local_tasks SET listId = :newListId, updatedAtMs = :now WHERE listId = :oldListId")
    suspend fun reassignTasks(oldListId: String, newListId: String, now: Long)

    @Query("DELETE FROM local_lists")
    suspend fun clearAllLists()

    @Query("DELETE FROM local_tasks")
    suspend fun clearAllTasks()
}

@Database(
    entities = [LocalTodoListEntity::class, LocalTodoTaskEntity::class],
    version = 4,
    exportSchema = false,
)
abstract class LocalAppDatabase : RoomDatabase() {
    abstract fun localTodoDao(): LocalTodoDao

    companion object {
        private val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE local_tasks ADD COLUMN reminderAtEpochMs INTEGER")
            }
        }

        private val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE local_tasks ADD COLUMN pinned INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE local_tasks ADD COLUMN archived INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE local_tasks ADD COLUMN cardColorKey TEXT NOT NULL DEFAULT 'DEFAULT'")
                db.execSQL("ALTER TABLE local_tasks ADD COLUMN labelsJson TEXT NOT NULL DEFAULT '[]'")
            }
        }

        private val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE local_lists ADD COLUMN groupName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE local_lists ADD COLUMN pinned INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var instance: LocalAppDatabase? = null

        fun getInstance(context: Context): LocalAppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    LocalAppDatabase::class.java,
                    "roozkar_guest.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
