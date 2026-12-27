package com.taskflow.app.data.model

enum class AppTheme(val id: String, val label: String) {
    SYSTEM("system", "Ikuti sistem"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark"),
    CATPPUCCIN("catppuccin", "Catppuccin"),
    NIGHT_TOKYO("nighttokyo", "NightTokyo"),
    DRACULA("dracula", "Dracula"),
    MONOCHROME("monochrome", "Monochrome");

    fun resolve(systemDark: Boolean): AppTheme = when {
        this != SYSTEM -> this
        systemDark -> DARK
        else -> LIGHT
    }

    companion object {
        fun fromPreferences(id: String?, legacyDark: Boolean?): AppTheme {
            if (id != null) return entries.find { it.id == id } ?: SYSTEM
            return when (legacyDark) {
                true -> DARK
                false -> LIGHT
                null -> SYSTEM
            }
        }
    }
}
