package com.taskflow.app.data.local

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import java.security.KeyStore

// Only the old storage identifiers remain. Never load or decrypt the saved value.
internal fun removeRetiredCredentials(
    context: Context,
    preferencesName: String = "taskflow_settings",
    alias: String = "taskflow_gemini_key"
) {
    val prefs = context.getSharedPreferences(preferencesName, Context.MODE_PRIVATE)
    val key = "gemini_api_key"
    if (prefs.contains(key)) prefs.edit { remove(key) }

    // The previous Clear action could leave an orphaned key. Retry on the next launch
    // if the device keystore is temporarily unavailable.
    try {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (store.containsAlias(alias)) store.deleteEntry(alias)
    } catch (_: Exception) {
        Log.w("TaskFlow", "Keystore belum tersedia. Pembersihan akan dicoba lagi.")
    }
}
