package com.example.apppc_store.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Proveedor de SharedPreferences encriptadas de forma segura.
 * Encripta automáticamente todos los datos almacenados.
 */
object SecurePreferences {

    private lateinit var encryptedPreferences: SharedPreferences

    /**
     * Inicializa las preferencias encriptadas.
     * Debe ser llamado en la clase Application.
     */
    fun init(context: Context) {
        val masterKey = MasterKey.Builder(context, MasterKey.DEFAULT_MASTER_KEY_ALIAS)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        encryptedPreferences = EncryptedSharedPreferences.create(
            context,
            "secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun putString(key: String, value: String) {
        encryptedPreferences.edit().putString(key, value).apply()
    }

    fun getString(key: String, defaultValue: String = ""): String {
        return encryptedPreferences.getString(key, defaultValue) ?: defaultValue
    }

    fun putInt(key: String, value: Int) {
        encryptedPreferences.edit().putInt(key, value).apply()
    }

    fun getInt(key: String, defaultValue: Int = 0): Int {
        return encryptedPreferences.getInt(key, defaultValue)
    }

    fun putBoolean(key: String, value: Boolean) {
        encryptedPreferences.edit().putBoolean(key, value).apply()
    }

    fun getBoolean(key: String, defaultValue: Boolean = false): Boolean {
        return encryptedPreferences.getBoolean(key, defaultValue)
    }

    fun putLong(key: String, value: Long) {
        encryptedPreferences.edit().putLong(key, value).apply()
    }

    fun getLong(key: String, defaultValue: Long = 0L): Long {
        return encryptedPreferences.getLong(key, defaultValue)
    }

    fun remove(key: String) {
        encryptedPreferences.edit().remove(key).apply()
    }

    fun clear() {
        encryptedPreferences.edit().clear().apply()
    }

    fun contains(key: String): Boolean {
        return encryptedPreferences.contains(key)
    }
}
