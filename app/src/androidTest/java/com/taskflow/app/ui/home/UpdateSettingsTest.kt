package com.taskflow.app.ui.home

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.taskflow.app.data.local.testing.FakeSubtaskDao
import com.taskflow.app.data.local.testing.FakeTaskDao
import com.taskflow.app.data.repository.DefaultSubtaskRepository
import com.taskflow.app.data.repository.DefaultTaskRepository
import com.taskflow.app.data.update.AppReleaseInfo
import com.taskflow.app.data.update.UpdateCheckState
import com.taskflow.app.ui.navigation.TaskFlowNavHost
import com.taskflow.app.ui.theme.TaskFlowTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class UpdateSettingsTest {
    @get:Rule val ui = createComposeRule()
    private val tasks = DefaultTaskRepository(FakeTaskDao())
    private val children = DefaultSubtaskRepository(FakeSubtaskDao())

    @Test
    fun showsUpdateBannerInSettingsWhenOnline() {
        val release = AppReleaseInfo(
            versionName = "1.1.0",
            releaseUrl = "https://github.com/zerone19/taskflow-android/releases/tag/v1.1.0",
            apkUrl = "https://github.com/zerone19/taskflow-android/releases/download/v1.1.0/TaskFlow-v1.1.0.apk",
            notes = "Fitur Plan Personal dan Kolaborasi."
        )
        ui.setContent {
            TaskFlowTheme {
                TaskFlowNavHost(
                    taskRepository = tasks,
                    subtaskRepository = children,
                    checkUpdate = { UpdateCheckState.UpdateAvailable(release) },
                    onlineOverride = true
                )
            }
        }
        ui.onNodeWithContentDescription("Pengaturan").performClick()
        ui.onNodeWithText("Pembaruan tersedia · v1.1.0").assertIsDisplayed()
        ui.onNodeWithText("Unduh APK").assertIsDisplayed()
    }

    @Test
    fun doesNotQueryUpdateWhenOffline() {
        var networkCalls = 0
        ui.setContent {
            TaskFlowTheme {
                TaskFlowNavHost(
                    taskRepository = tasks,
                    subtaskRepository = children,
                    checkUpdate = {
                        networkCalls++
                        UpdateCheckState.UpToDate("1.0.3")
                    },
                    onlineOverride = false
                )
            }
        }
        ui.onNodeWithContentDescription("Pengaturan").performClick()
        ui.onNodeWithText("Offline").assertIsDisplayed()
        ui.onNodeWithText("Periksa pembaruan (butuh koneksi)").assertIsNotEnabled()
        assertEquals(0, networkCalls)
    }
}
