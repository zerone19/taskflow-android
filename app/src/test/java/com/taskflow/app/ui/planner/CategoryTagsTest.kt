package com.taskflow.app.ui.planner

import com.taskflow.app.data.local.toEntity
import com.taskflow.app.data.local.toDomain
import com.taskflow.app.data.model.Task
import org.junit.Assert.*
import org.junit.Test

class CategoryTagsTest {
    @Test fun twentyUniqueCategories() {
        val tags = categoryGroups.values.flatten()
        assertEquals(20, tags.size)
        assertEquals(tags, parseTags(tags.joinToString(",")))
        assertTrue(tags.containsAll(listOf("Event", "Mata Kuliah", "Kerjaan")))
    }

    @Test fun customTagsAndCaseInsensitiveToggle() {
        val tags = parseTags(" , Desain UI,kerjaan, Kerjaan, , ")
        assertEquals(listOf("Desain UI", "kerjaan"), tags)
        assertTrue(tags.hasTag("KERJAAN"))
        assertFalse(tags.hasTag("Kerja"))
        assertEquals("Desain UI", tags.toggleTag("Kerjaan"))
        assertEquals("Desain UI, kerjaan, Event", tags.toggleTag("Event"))
    }

    @Test fun categoriesSurviveStorageForTasksAndEvents() {
        val tags = categoryGroups.values.flatten() + "Proyek Pribadi"
        for (event in listOf(false, true)) {
            val task = Task(title = "Jadwal", isEvent = event, tags = tags)
            assertEquals(tags, task.toEntity().toDomain().tags)
        }
    }
}
