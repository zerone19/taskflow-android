package com.taskflow.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TaskEntity::class,
        SubtaskEntity::class,
        PlanEntity::class,
        PlanSectionEntity::class,
        RoomMessageEntity::class
    ],
    version = 11,
    exportSchema = false
)
abstract class TaskDatabase : RoomDatabase() {

    abstract fun taskDao(): TaskDao
    abstract fun subtaskDao(): SubtaskDao
    abstract fun planDao(): PlanDao
    abstract fun roomMessageDao(): RoomMessageDao

    companion object {
        @Volatile
        private var INSTANCE: TaskDatabase? = null

        /** Migration v1 → v2: tambah kolom dueDate (nullable). */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN dueDate INTEGER")
            }
        }

        /** Migration v2 → v3: tambah kolom tags (TEXT, default ''). */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
            }
        }

        /** Migration v3 → v4: buat tabel subtasks. */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS subtasks (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "taskId INTEGER NOT NULL, " +
                        "title TEXT NOT NULL, " +
                        "completed INTEGER NOT NULL DEFAULT 0, " +
                        "FOREIGN KEY(taskId) REFERENCES tasks(id) ON DELETE CASCADE)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_subtasks_taskId ON subtasks(taskId)")
            }
        }

        /** Migration v4 → v5: tambah kolom expiresAt (nullable). */
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN expiresAt INTEGER")
            }
        }

        // Ada dua skema v5 di lapangan, dengan dan tanpa reminderSent.
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val hasReminder = db.query("PRAGMA table_info(tasks)").use { cursor ->
                    val name = cursor.getColumnIndexOrThrow("name")
                    generateSequence { if (cursor.moveToNext()) cursor.getString(name) else null }
                        .any { it == "reminderSent" }
                }
                if (!hasReminder) {
                    db.execSQL("ALTER TABLE tasks ADD COLUMN reminderSent INTEGER NOT NULL DEFAULT 0")
                }
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN isEvent INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE tasks ADD COLUMN planDay TEXT")
                db.execSQL("ALTER TABLE tasks ADD COLUMN startAt INTEGER")
                db.execSQL("ALTER TABLE tasks ADD COLUMN endAt INTEGER")
                db.execSQL("ALTER TABLE tasks ADD COLUMN dueDay TEXT")
                db.execSQL("ALTER TABLE tasks ADD COLUMN reminderAt INTEGER")
                // Match the old form's local display while retaining its exact notification instant.
                val date = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                db.query("SELECT id, dueDate FROM tasks WHERE dueDate IS NOT NULL").use { rows ->
                    while (rows.moveToNext()) {
                        val day = date.format(java.util.Date(rows.getLong(1)))
                        db.execSQL("UPDATE tasks SET dueDay=?, reminderAt=dueDate WHERE id=?",
                            arrayOf(day, rows.getLong(0)))
                    }
                }
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN cancelled INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS plans (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "name TEXT NOT NULL, " +
                        "description TEXT NOT NULL, " +
                        "kind TEXT NOT NULL, " +
                        "icon TEXT NOT NULL, " +
                        "colorHex INTEGER NOT NULL, " +
                        "startDay TEXT, " +
                        "targetDay TEXT, " +
                        "notes TEXT NOT NULL, " +
                        "status TEXT NOT NULL, " +
                        "members TEXT NOT NULL, " +
                        "createdAt INTEGER NOT NULL, " +
                        "updatedAt INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS plan_sections (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "planId INTEGER NOT NULL, " +
                        "name TEXT NOT NULL, " +
                        "position INTEGER NOT NULL, " +
                        "FOREIGN KEY(planId) REFERENCES plans(id) ON DELETE CASCADE)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_plan_sections_planId ON plan_sections(planId)")
                db.execSQL("ALTER TABLE tasks ADD COLUMN planId INTEGER")
                db.execSQL("ALTER TABLE tasks ADD COLUMN sectionId INTEGER")
                db.execSQL("ALTER TABLE tasks ADD COLUMN assignee TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_planId ON tasks(planId)")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE plans ADD COLUMN roomCode TEXT")
                db.execSQL("ALTER TABLE plans ADD COLUMN ownerAccountId TEXT")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS room_messages (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "planId INTEGER NOT NULL, " +
                        "senderAccountId TEXT NOT NULL, " +
                        "senderName TEXT NOT NULL, " +
                        "body TEXT NOT NULL, " +
                        "kind TEXT NOT NULL, " +
                        "syncState TEXT NOT NULL, " +
                        "createdAt INTEGER NOT NULL, " +
                        "FOREIGN KEY(planId) REFERENCES plans(id) ON DELETE CASCADE)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_room_messages_planId ON room_messages(planId)")
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN reminderType TEXT NOT NULL DEFAULT 'NOTIFICATION'")
            }
        }

        internal fun open(context: Context, name: String): TaskDatabase =
            Room.databaseBuilder(context.applicationContext, TaskDatabase::class.java, name)
                .addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7,
                    MIGRATION_7_8,
                    MIGRATION_8_9,
                    MIGRATION_9_10,
                    MIGRATION_10_11
                )
                .build()

        fun getDatabase(context: Context): TaskDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: open(context, "taskflow_database").also { INSTANCE = it }
            }
    }
}
