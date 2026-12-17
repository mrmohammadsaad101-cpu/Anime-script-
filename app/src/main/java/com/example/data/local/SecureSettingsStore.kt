package com.example.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppSettings
import com.example.model.GeminiModels
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "anime_script_settings"
)

class SecureSettingsStore(private val context: Context) {

    private object Keys {
        val ENCRYPTED_API_KEY = stringPreferencesKey("encrypted_gemini_api_key")
        val SELECTED_MODEL = stringPreferencesKey("selected_gemini_model")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val TTS_MUTED = booleanPreferencesKey("tts_muted")
        val ACTIVE_PROJECT_ID = stringPreferencesKey("active_project_id")
        val MAX_CHUNKS = intPreferencesKey("max_chunks_per_run")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        val decrypted = decryptApiKey(prefs[Keys.ENCRYPTED_API_KEY])
        AppSettings(
            hasApiKey = decrypted.isNotBlank(),
            maskedApiKey = maskKey(decrypted),
            selectedModelId = prefs[Keys.SELECTED_MODEL]?.takeIf { it.isNotBlank() }
                ?: GeminiModels.DEFAULT_MODEL_ID,
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            ttsMuted = prefs[Keys.TTS_MUTED] ?: false,
            maxChunksPerRun = (prefs[Keys.MAX_CHUNKS] ?: 6).coerceIn(1, 12)
        )
    }

    val activeProjectIdFlow: Flow<String?> = context.settingsDataStore.data.map {
        it[Keys.ACTIVE_PROJECT_ID]
    }

    suspend fun getApiKey(): String {
        val encrypted = context.settingsDataStore.data.first()[Keys.ENCRYPTED_API_KEY]
        return decryptApiKey(encrypted)
    }

    suspend fun saveApiKey(rawKey: String): Boolean {
        val trimmed = rawKey.trim()
        if (trimmed.isEmpty()) {
            clearApiKey()
            return true
        }
        val encoded = encryptApiKey(trimmed) ?: return false
        context.settingsDataStore.edit { it[Keys.ENCRYPTED_API_KEY] = encoded }
        return true
    }

    suspend fun clearApiKey() {
        context.settingsDataStore.edit { it.remove(Keys.ENCRYPTED_API_KEY) }
    }

    suspend fun setSelectedModel(modelId: String) {
        val clean = modelId.trim().ifEmpty { GeminiModels.DEFAULT_MODEL_ID }
        context.settingsDataStore.edit { it[Keys.SELECTED_MODEL] = clean }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setTtsMuted(muted: Boolean) {
        context.settingsDataStore.edit { it[Keys.TTS_MUTED] = muted }
    }

    suspend fun setMaxChunks(count: Int) {
        context.settingsDataStore.edit { it[Keys.MAX_CHUNKS] = count.coerceIn(1, 12) }
    }

    suspend fun setActiveProjectId(projectId: String?) {
        context.settingsDataStore.edit {
            if (projectId == null) it.remove(Keys.ACTIVE_PROJECT_ID)
            else it[Keys.ACTIVE_PROJECT_ID] = projectId
        }
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encryptApiKey(plain: String): String? = runCatching {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val ctB64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
        "$ivB64:$ctB64"
    }.getOrNull()

    private fun decryptApiKey(payload: String?): String {
        if (payload.isNullOrBlank()) return ""
        val parts = payload.split(":")
        if (parts.size != 2) return ""
        return runCatching {
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.getOrDefault("")
    }

    private fun maskKey(key: String): String {
        if (key.isBlank()) return ""
        if (key.length <= 8) return "••••••••"
        return "${key.take(4)}••••••••${key.takeLast(4)}"
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "animescript2d_gemini_aes_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
