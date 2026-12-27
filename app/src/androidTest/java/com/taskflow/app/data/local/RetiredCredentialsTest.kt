package com.taskflow.app.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import java.security.KeyStore
import javax.crypto.KeyGenerator
import org.junit.Assert.*
import org.junit.Test

class RetiredCredentialsTest {
    @Test fun removesOnlyOldCredentialsAndHandlesRepeatedLaunches() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "cleanup-test-${System.nanoTime()}"
        val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        try {
            prefs.edit {
                putString("gemini_api_key", "enc:dummy")
                putBoolean("monday", true)
            }
            KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
                init(KeyGenParameterSpec.Builder(name, KeyProperties.PURPOSE_ENCRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .build())
                generateKey()
            }
            assertTrue(store.containsAlias(name))
            repeat(2) { removeRetiredCredentials(context, name, name) }
            assertFalse(prefs.contains("gemini_api_key"))
            assertFalse(store.containsAlias(name))
            assertTrue(prefs.getBoolean("monday", false))
        } finally {
            context.deleteSharedPreferences(name)
            if (store.containsAlias(name)) store.deleteEntry(name)
        }
    }
}
