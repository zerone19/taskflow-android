package com.taskflow.app.data.local

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskDatabaseMigrationTest {
    @Test fun upgradeV7() = verifyUpgrade(7, true)
    @Test fun upgradeV6() = verifyUpgrade(6, true)
    @Test fun upgradeV4() = verifyUpgrade(4, false)
    @Test fun upgradeOriginalV5() = verifyUpgrade(5, false)
    @Test fun upgradeV5WithReminders() = verifyUpgrade(5, true)

    @Test fun interruptedUpgradeKeepsOldSchemaAndRows() = verifyUpgrade(6, true, true)

    private fun verifyUpgrade(version: Int, reminders: Boolean, interrupt: Boolean = false) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "migration-test-${System.nanoTime()}.db"
        try {
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { db ->
                db.execSQL("""CREATE TABLE tasks (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    title TEXT NOT NULL, description TEXT NOT NULL, priority TEXT NOT NULL,
                    completed INTEGER NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL,
                    dueDate INTEGER, tags TEXT NOT NULL DEFAULT '')""")
                db.execSQL("""CREATE TABLE subtasks (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    taskId INTEGER NOT NULL, title TEXT NOT NULL, completed INTEGER NOT NULL DEFAULT 0,
                    FOREIGN KEY(taskId) REFERENCES tasks(id) ON DELETE CASCADE)""")
                db.execSQL("CREATE INDEX index_subtasks_taskId ON subtasks(taskId)")
                db.execSQL("INSERT INTO tasks VALUES(7,'Task','','HIGH',0,1,2,3,'')")
                db.execSQL("INSERT INTO subtasks VALUES(9,7,'Child',1)")
                if (version >= 5) db.execSQL("ALTER TABLE tasks ADD COLUMN expiresAt INTEGER")
                if (reminders) {
                    db.execSQL("ALTER TABLE tasks ADD COLUMN reminderSent INTEGER NOT NULL DEFAULT 0")
                    db.execSQL("UPDATE tasks SET reminderSent=1")
                }
                if (version == 6) db.execSQL("UPDATE tasks SET expiresAt=1, tags='lama'")
                if (interrupt) db.execSQL("""CREATE TRIGGER reject_update BEFORE UPDATE ON tasks
                    BEGIN SELECT RAISE(ABORT, 'simulated failure'); END""")
                if (version == 7) {
                    db.execSQL("ALTER TABLE tasks ADD COLUMN isEvent INTEGER NOT NULL DEFAULT 0")
                    db.execSQL("ALTER TABLE tasks ADD COLUMN planDay TEXT")
                    db.execSQL("ALTER TABLE tasks ADD COLUMN startAt INTEGER")
                    db.execSQL("ALTER TABLE tasks ADD COLUMN endAt INTEGER")
                    db.execSQL("ALTER TABLE tasks ADD COLUMN dueDay TEXT")
                    db.execSQL("ALTER TABLE tasks ADD COLUMN reminderAt INTEGER")
                    db.execSQL("UPDATE tasks SET reminderAt=3, planDay='2026-12-27', dueDay=?",
                        arrayOf(java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date(3))))
                }
                db.version = version
            }
            if (interrupt) {
                val broken = TaskDatabase.open(context, name)
                try {
                    val failure = runCatching { runBlocking { broken.taskDao().getTaskById(7) } }
                    check(failure.isFailure)
                } finally {
                    broken.close()
                }
                context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { db ->
                    assertEquals(6, db.version)
                    db.rawQuery("SELECT * FROM tasks WHERE id=7", null).use {
                        check(it.moveToFirst())
                        assertEquals(-1, it.getColumnIndex("planDay"))
                        assertEquals("Task", it.getString(it.getColumnIndexOrThrow("title")))
                    }
                    db.execSQL("DROP TRIGGER reject_update")
                }
            }
            val database = TaskDatabase.open(context, name)
            try {
                runBlocking {
                    val task = checkNotNull(database.taskDao().getTaskById(7))
                    assertEquals("Task", task.title)
                    assertEquals(reminders, task.reminderSent)
                    assertEquals(3L, task.dueDate)
                    assertEquals(3L, task.reminderAt)
                    assertEquals(java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                        .format(java.util.Date(3)), task.dueDay)
                    assertEquals(null, task.startAt)
                    assertEquals(if (version == 7) "2026-12-27" else null, task.planDay)
                    assertEquals(false, task.cancelled)
                    database.taskDao().updateTask(task.copy(cancelled = true))
                    assertEquals(true, database.taskDao().getTaskById(7)?.toDomain()?.cancelled)
                    assertEquals(false, task.isEvent)
                    if (version == 6) {
                        assertEquals(1L, task.expiresAt)
                        assertEquals("lama", task.tags)
                    }
                    val child = database.subtaskDao().getSubtasksForTask(7).first().single()
                    assertEquals(SubtaskEntity(9, 7, "Child", true), child)
                }
            } finally {
                database.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
    }
}
