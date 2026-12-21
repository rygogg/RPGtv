package com.example.data.trakt

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.traktAuthStore: DataStore<Preferences> by preferencesDataStore(name = "rpgtv_trakt_auth")

data class TraktSession(
    val accessToken: String = "",
    val refreshToken: String = "",
    val expiresAtEpochSec: Long = 0L,
    val username: String = "",
    val autoScrobble: Boolean = true
) {
    val isConnected: Boolean get() = accessToken.isNotBlank()
    val isExpired: Boolean get() = expiresAtEpochSec > 0L && (System.currentTimeMillis() / 1000L) >= (expiresAtEpochSec - 300L)
}

/**
 * Encrypts Trakt OAuth access and refresh tokens using an Android Keystore AES-256-GCM key
 * before persisting them to app-private DataStore Preferences.
 */
class TraktTokenStore(private val context: Context) {
    private object Keys {
        val ACCESS_TOKEN_ENC = stringPreferencesKey("access_token_enc")
        val REFRESH_TOKEN_ENC = stringPreferencesKey("refresh_token_enc")
        val EXPIRES_AT = longPreferencesKey("expires_at_sec")
        val USERNAME = stringPreferencesKey("trakt_username")
        val AUTO_SCROBBLE = booleanPreferencesKey("trakt_auto_scrobble")
    }

    private val keyAlias = "rpgtv_trakt_aes_gcm_key"

    val sessionFlow: Flow<TraktSession> = context.traktAuthStore.data.map { prefs ->
        val encAccess = prefs[Keys.ACCESS_TOKEN_ENC].orEmpty()
        val encRefresh = prefs[Keys.REFRESH_TOKEN_ENC].orEmpty()
        TraktSession(
            accessToken = decryptOrEmpty(encAccess),
            refreshToken = decryptOrEmpty(encRefresh),
            expiresAtEpochSec = prefs[Keys.EXPIRES_AT] ?: 0L,
            username = prefs[Keys.USERNAME].orEmpty(),
            autoScrobble = prefs[Keys.AUTO_SCROBBLE] ?: true
        )
    }

    suspend fun getSessionOnce(): TraktSession = sessionFlow.first()

    suspend fun saveTokens(
        accessToken: String,
        refreshToken: String,
        expiresAtEpochSec: Long,
        username: String? = null
    ) {
        val encAccess = encrypt(accessToken)
        val encRefresh = encrypt(refreshToken)
        context.traktAuthStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN_ENC] = encAccess
            prefs[Keys.REFRESH_TOKEN_ENC] = encRefresh
            prefs[Keys.EXPIRES_AT] = expiresAtEpochSec
            if (username != null) prefs[Keys.USERNAME] = username
        }
    }

    suspend fun saveUsername(username: String) {
        context.traktAuthStore.edit { it[Keys.USERNAME] = username }
    }

    suspend fun setAutoScrobble(enabled: Boolean) {
        context.traktAuthStore.edit { it[Keys.AUTO_SCROBBLE] = enabled }
    }

    suspend fun clearSession() {
        context.traktAuthStore.edit { prefs ->
            prefs.remove(Keys.ACCESS_TOKEN_ENC)
            prefs.remove(Keys.REFRESH_TOKEN_ENC)
            prefs.remove(Keys.EXPIRES_AT)
            prefs.remove(Keys.USERNAME)
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(keyAlias, null) as? SecretKey)?.let { return it }
        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGen.init(spec)
        return keyGen.generateKey()
    }

    private fun encrypt(plaintext: String): String {
        if (plaintext.isBlank()) return ""
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + ciphertext.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
            Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (_: Exception) {
            ""
        }
    }

    private fun decryptOrEmpty(encoded: String): String {
        if (encoded.isBlank()) return ""
        return try {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size <= 12) return ""
            val iv = combined.copyOfRange(0, 12)
            val ciphertext = combined.copyOfRange(12, combined.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        } catch (_: Exception) {
            ""
        }
    }
}
