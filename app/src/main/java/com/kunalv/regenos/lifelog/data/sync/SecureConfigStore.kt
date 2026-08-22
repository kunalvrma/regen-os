package com.kunalv.regenos.lifelog.data.sync

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Base64

private val Context.secureDataStore: DataStore<Preferences> by preferencesDataStore(name = "secure_config")

class SecureConfigStore(private val context: Context) {
    private val aead: Aead

    init {
        AeadConfig.register()
        val keysetHandle = AndroidKeysetManager.Builder()
            .withSharedPref(context, "tink_keyset", "secure_prefs")
            .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
            .withMasterKeyUri("android-keystore://tink_master_key")
            .build()
            .keysetHandle
        aead = keysetHandle.getPrimitive(Aead::class.java)
    }

    private fun encrypt(data: String): String {
        val encrypted = aead.encrypt(data.toByteArray(Charsets.UTF_8), null)
        return Base64.getEncoder().encodeToString(encrypted)
    }

    private fun decrypt(data: String): String {
        return try {
            val decoded = Base64.getDecoder().decode(data)
            val decrypted = aead.decrypt(decoded, null)
            String(decrypted, Charsets.UTF_8)
        } catch (e: Exception) {
            ""
        }
    }

    val geminiApiKeyFlow: Flow<String> = context.secureDataStore.data.map { prefs ->
        prefs[GEMINI_API_KEY]?.let { decrypt(it) } ?: ""
    }

    val appsScriptTokenFlow: Flow<String> = context.secureDataStore.data.map { prefs ->
        prefs[APPS_SCRIPT_TOKEN]?.let { decrypt(it) } ?: ""
    }
    
    val appsScriptUrlFlow: Flow<String> = context.secureDataStore.data.map { prefs ->
        prefs[APPS_SCRIPT_URL]?.let { decrypt(it) } ?: ""
    }

    suspend fun setGeminiApiKey(key: String) {
        context.secureDataStore.edit { prefs ->
            prefs[GEMINI_API_KEY] = encrypt(key)
        }
    }

    suspend fun setAppsScriptToken(token: String) {
        context.secureDataStore.edit { prefs ->
            prefs[APPS_SCRIPT_TOKEN] = encrypt(token)
        }
    }
    
    suspend fun setAppsScriptUrl(url: String) {
        context.secureDataStore.edit { prefs ->
            prefs[APPS_SCRIPT_URL] = encrypt(url)
        }
    }

    companion object {
        private val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        private val APPS_SCRIPT_TOKEN = stringPreferencesKey("apps_script_token")
        private val APPS_SCRIPT_URL = stringPreferencesKey("apps_script_url")
    }
}
