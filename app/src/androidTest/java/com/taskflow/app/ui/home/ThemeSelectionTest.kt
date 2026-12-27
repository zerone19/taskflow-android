package com.taskflow.app.ui.home

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.taskflow.app.MainActivity
import com.taskflow.app.data.local.ThemePreferences
import com.taskflow.app.data.model.AppTheme
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test

class ThemeSelectionTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun awaitSelection(theme: AppTheme) {
        ui.waitUntil(10000) {
            ui.onAllNodes(hasText(theme.label) and isSelected()).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test fun selectThemesAndRestoreAfterRecreation() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = ThemePreferences(context)
        val original = runBlocking { prefs.theme.first() }
        try {
            ui.waitUntil(10000) {
                ui.onAllNodesWithContentDescription("Pengaturan").fetchSemanticsNodes().isNotEmpty()
            }
            ui.onNodeWithContentDescription("Pengaturan").performClick()
            awaitSelection(original)
            for (choice in AppTheme.entries) {
                ui.onNodeWithText(choice.label).performScrollTo().performClick()
                awaitSelection(choice)
                if (android.os.Build.VERSION.SDK_INT >= 26 &&
                    InstrumentationRegistry.getArguments().getString("captureThemes") == "true") {
                    val bitmap = ui.onRoot().captureToImage().asAndroidBitmap()
                    File(context.cacheDir, "theme-${choice.id}.png").outputStream().use {
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                    }
                }
            }
            ui.activityRule.scenario.recreate()
            awaitSelection(AppTheme.MONOCHROME)
            ui.onNodeWithText(AppTheme.SYSTEM.label).performScrollTo().performClick()
            awaitSelection(AppTheme.SYSTEM)
            ui.activityRule.scenario.recreate()
            awaitSelection(AppTheme.SYSTEM)
        } finally {
            runBlocking { prefs.setTheme(original) }
        }
    }
}
