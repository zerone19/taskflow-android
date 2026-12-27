package com.taskflow.app.ui.theme

import com.taskflow.app.data.model.AppTheme
import androidx.compose.ui.graphics.Color
import org.junit.Assert.*
import org.junit.Test

class AppThemeTest {
    @Test fun systemUsesPurpleOnWhiteOrBlack() {
        val light = AppTheme.SYSTEM.scheme(false)
        val dark = AppTheme.SYSTEM.scheme(true)
        assertEquals(Color.White, light.background)
        assertEquals(Color.Black, dark.background)
        assertEquals(Color(0xFF6735E8), light.primary)
        assertEquals(Color(0xFFC2A7FF), dark.primary)
    }

    @Test fun defaultAndLegacyValues() {
        assertEquals(AppTheme.SYSTEM, AppTheme.fromPreferences(null, null))
        assertEquals(AppTheme.LIGHT, AppTheme.fromPreferences(null, false))
        assertEquals(AppTheme.DARK, AppTheme.fromPreferences(null, true))
        assertEquals(AppTheme.SYSTEM, AppTheme.fromPreferences("unknown", true))
        for (theme in AppTheme.entries) assertEquals(theme, AppTheme.fromPreferences(theme.id, true))
    }

    @Test fun onlySystemFollowsDevice() {
        assertSame(AppTheme.DARK.scheme(false), AppTheme.SYSTEM.scheme(true))
        assertSame(AppTheme.LIGHT.scheme(true), AppTheme.SYSTEM.scheme(false))
        for (theme in AppTheme.entries - AppTheme.SYSTEM) assertSame(theme.scheme(true), theme.scheme(false))
    }
}
