package com.taskflow.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.taskflow.app.data.model.AccountIds
import com.taskflow.app.data.model.LocalAccount
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.accountDataStore: DataStore<Preferences> by preferencesDataStore(name = "local_account_prefs")

class LocalAccountPreferences(private val context: Context) {
    private val accountIdKey = stringPreferencesKey("account_id")
    private val displayNameKey = stringPreferencesKey("display_name")
    private val roleKey = stringPreferencesKey("role")
    private val avatarColorKey = longPreferencesKey("avatar_color")
    private val authTokenKey = stringPreferencesKey("auth_token")
    private val cloudflareUrlKey = stringPreferencesKey("cloudflare_room_url")

    val account: Flow<LocalAccount?> = context.accountDataStore.data.map { prefs ->
        val id = prefs[accountIdKey]?.takeIf(AccountIds::isValid) ?: return@map null
        val storedToken = prefs[authTokenKey]
        val resolvedToken = when {
            DeviceSecretCipher.isEncrypted(storedToken) -> DeviceSecretCipher.decrypt(storedToken).orEmpty()
            !storedToken.isNullOrBlank() && storedToken.length >= 32 -> storedToken
            else -> ""
        }
        LocalAccount(
            accountId = id,
            displayName = prefs[displayNameKey]?.takeIf { it.isNotBlank() } ?: LocalAccount.DEFAULT_NAME,
            role = prefs[roleKey].orEmpty(),
            avatarColorHex = prefs[avatarColorKey] ?: LocalAccount.DEFAULT_COLOR,
            authToken = resolvedToken
        )
    }

    suspend fun ensureInitialized(): LocalAccount {
        val existing = account.first()
        val generatedId = existing?.accountId ?: AccountIds.generate()
        val validToken = existing?.authToken?.takeIf { it.length >= 32 } ?: AccountIds.generateAuthToken()
        context.accountDataStore.edit { prefs ->
            // Scrub any previously persisted server URL override from local storage.
            prefs.remove(cloudflareUrlKey)
            val currentId = prefs[accountIdKey]?.takeIf(AccountIds::isValid)
            if (currentId == null) {
                prefs[accountIdKey] = generatedId
            }
            val currentStoredToken = prefs[authTokenKey]
            val needsRotationOrEncryption =
                currentStoredToken.isNullOrBlank() ||
                    !DeviceSecretCipher.isEncrypted(currentStoredToken) ||
                    DeviceSecretCipher.decrypt(currentStoredToken).isNullOrBlank()
            if (needsRotationOrEncryption) {
                prefs[authTokenKey] = DeviceSecretCipher.encrypt(validToken) ?: validToken
            }
            if (prefs[displayNameKey].isNullOrBlank()) {
                prefs[displayNameKey] = existing?.displayName ?: LocalAccount.DEFAULT_NAME
            }
            if (prefs[avatarColorKey] == null) {
                prefs[avatarColorKey] = existing?.avatarColorHex ?: LocalAccount.DEFAULT_COLOR
            }
        }
        return account.first() ?: LocalAccount(accountId = generatedId, authToken = validToken)
    }

    suspend fun updateProfile(displayName: String, role: String, avatarColorHex: Long) {
        val cleanName = displayName.trim().ifEmpty { LocalAccount.DEFAULT_NAME }
        val cleanRole = role.trim()
        context.accountDataStore.edit { prefs ->
            if (prefs[accountIdKey]?.takeIf(AccountIds::isValid) == null) {
                prefs[accountIdKey] = AccountIds.generate()
            }
            val currentStoredToken = prefs[authTokenKey]
            if (currentStoredToken.isNullOrBlank() ||
                !DeviceSecretCipher.isEncrypted(currentStoredToken) ||
                DeviceSecretCipher.decrypt(currentStoredToken).isNullOrBlank()
            ) {
                val rawToken = AccountIds.generateAuthToken()
                prefs[authTokenKey] = DeviceSecretCipher.encrypt(rawToken) ?: rawToken
            }
            prefs[displayNameKey] = cleanName
            prefs[roleKey] = cleanRole
            prefs[avatarColorKey] = avatarColorHex
        }
    }
}
