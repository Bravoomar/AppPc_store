package com.example.apppc_store.security

import android.content.Context
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repositorio seguro para gestión de credenciales, tokens y datos sensibles de sesión.
 * Todos los datos se encriptan automáticamente usando SecurePreferences.
 */
@Singleton
class SecureCredentialsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val encryptionManager: EncryptionManager
) {

    companion object {
        // Claves para almacenamiento seguro
        private const val KEY_AUTH_TOKEN = "auth_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_USER_ROLE = "user_role"
        private const val KEY_LAST_LOGIN = "last_login"
        private const val KEY_SESSION_EXPIRY = "session_expiry"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val KEY_DEVICE_FINGERPRINT = "device_fingerprint"
    }

    // Inicializar SecurePreferences si no está inicializado
    init {
        try {
            SecurePreferences.init(context)
        } catch (e: Exception) {
            Log.e("SecureCredentialsRepository", "Error inicializando SecurePreferences", e)
        }
    }

    /**
     * Guarda el token de autenticación.
     */
    fun saveAuthToken(token: String) {
        SecurePreferences.putString(KEY_AUTH_TOKEN, token)
        Log.d("SecureCredentialsRepository", "Token de autenticación guardado de forma segura")
    }

    /**
     * Obtiene el token de autenticación.
     */
    fun getAuthToken(): String? {
        return SecurePreferences.getString(KEY_AUTH_TOKEN).takeIf { it.isNotEmpty() }
    }

    /**
     * Guarda el token de refresco.
     */
    fun saveRefreshToken(token: String) {
        SecurePreferences.putString(KEY_REFRESH_TOKEN, token)
    }

    /**
     * Obtiene el token de refresco.
     */
    fun getRefreshToken(): String? {
        return SecurePreferences.getString(KEY_REFRESH_TOKEN).takeIf { it.isNotEmpty() }
    }

    /**
     * Guarda los datos del usuario autenticado.
     */
    fun saveUserData(userId: String, email: String, role: String) {
        SecurePreferences.putString(KEY_USER_ID, userId)
        SecurePreferences.putString(KEY_USER_EMAIL, email)
        SecurePreferences.putString(KEY_USER_ROLE, role)
        SecurePreferences.putBoolean(KEY_IS_LOGGED_IN, true)
        SecurePreferences.putLong(KEY_LAST_LOGIN, System.currentTimeMillis())
    }

    /**
     * Obtiene el ID del usuario.
     */
    fun getUserId(): String? {
        return SecurePreferences.getString(KEY_USER_ID).takeIf { it.isNotEmpty() }
    }

    /**
     * Obtiene el email del usuario.
     */
    fun getUserEmail(): String? {
        return SecurePreferences.getString(KEY_USER_EMAIL).takeIf { it.isNotEmpty() }
    }

    /**
     * Obtiene el rol del usuario.
     */
    fun getUserRole(): String? {
        return SecurePreferences.getString(KEY_USER_ROLE).takeIf { it.isNotEmpty() }
    }

    /**
     * Verifica si hay una sesión activa.
     */
    fun isLoggedIn(): Boolean {
        return SecurePreferences.getBoolean(KEY_IS_LOGGED_IN, false)
    }

    /**
     * Obtiene la hora del último login.
     */
    fun getLastLogin(): Long {
        return SecurePreferences.getLong(KEY_LAST_LOGIN, 0L)
    }

    /**
     * Establece la expiración de la sesión.
     */
    fun setSessionExpiry(expiryTimeMs: Long) {
        SecurePreferences.putLong(KEY_SESSION_EXPIRY, expiryTimeMs)
    }

    /**
     * Verifica si la sesión ha expirado.
     */
    fun isSessionExpired(): Boolean {
        val expiryTime = SecurePreferences.getLong(KEY_SESSION_EXPIRY, 0L)
        return expiryTime > 0 && System.currentTimeMillis() > expiryTime
    }

    /**
     * Genera y guarda una huella digital del dispositivo.
     */
    fun generateAndSaveDeviceFingerprint(): String {
        val fingerprint = generateDeviceFingerprint()
        SecurePreferences.putString(KEY_DEVICE_FINGERPRINT, fingerprint)
        return fingerprint
    }

    /**
     * Obtiene la huella digital del dispositivo.
     */
    fun getDeviceFingerprint(): String? {
        return SecurePreferences.getString(KEY_DEVICE_FINGERPRINT).takeIf { it.isNotEmpty() }
    }

    /**
     * Genera una huella digital única basada en características del dispositivo.
     */
    private fun generateDeviceFingerprint(): String {
        val androidId = android.provider.Settings.Secure.getString(
            context.contentResolver,
            android.provider.Settings.Secure.ANDROID_ID
        )
        val buildInfo = "${android.os.Build.MANUFACTURER}${android.os.Build.MODEL}${android.os.Build.DEVICE}"
        val combined = "$androidId$buildInfo"
        
        return encryptionManager.encrypt(combined)
    }

    /**
     * Cierra la sesión y limpia todas las credenciales.
     */
    fun logout() {
        SecurePreferences.remove(KEY_AUTH_TOKEN)
        SecurePreferences.remove(KEY_REFRESH_TOKEN)
        SecurePreferences.remove(KEY_USER_ID)
        SecurePreferences.remove(KEY_USER_EMAIL)
        SecurePreferences.remove(KEY_USER_ROLE)
        SecurePreferences.remove(KEY_SESSION_EXPIRY)
        SecurePreferences.putBoolean(KEY_IS_LOGGED_IN, false)
        Log.d("SecureCredentialsRepository", "Sesión cerrada, credenciales eliminadas")
    }

    /**
     * Limpia todos los datos sensibles de forma segura.
     */
    fun clearAllSecureData() {
        SecurePreferences.clear()
        Log.d("SecureCredentialsRepository", "Todos los datos sensibles han sido eliminados")
    }
}
