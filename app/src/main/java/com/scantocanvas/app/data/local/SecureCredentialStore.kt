package com.scantocanvas.app.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.scantocanvas.app.domain.OperationException
import com.scantocanvas.app.domain.StoredCredentials

class SecureCredentialStore(context: Context) {
    private val appContext = context.applicationContext

    private val prefs: SharedPreferences by lazy { open() }

    fun read(): StoredCredentials? {
        val url = prefs.getString(KEY_URL, null)?.takeIf { it.isNotBlank() } ?: return null
        val token = prefs.getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() } ?: return null
        return StoredCredentials(
            baseUrl = url,
            token = token,
            displayName = prefs.getString(KEY_NAME, null)?.takeIf { it.isNotBlank() },
        )
    }

    fun write(baseUrl: String, token: String, displayName: String?) {
        prefs.edit()
            .putString(KEY_URL, baseUrl)
            .putString(KEY_TOKEN, token)
            .putString(KEY_NAME, displayName)
            .commit()
    }

    fun clear() {
        prefs.edit().clear().commit()
    }

    @Suppress("DEPRECATION")
    private fun open(): SharedPreferences {
        return try {
            val masterKey = MasterKey.Builder(appContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                appContext,
                FILE_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
        } catch (error: Exception) {
            throw OperationException("Could not open secure storage on this phone.")
        }
    }

    private companion object {
        const val FILE_NAME = "canvas_secure_prefs"
        const val KEY_URL = "canvas_url"
        const val KEY_TOKEN = "canvas_token"
        const val KEY_NAME = "display_name"
    }
}
