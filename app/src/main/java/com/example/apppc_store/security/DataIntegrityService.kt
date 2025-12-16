package com.example.apppc_store.security

import android.util.Log
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Servicio para validación de integridad de datos usando HMAC-SHA256.
 * Protege contra tampering (alteración) de datos.
 */
class DataIntegrityService {

    companion object {
        private const val HMAC_ALGORITHM = "HmacSHA256"
        private const val TAG = "DataIntegrityService"
    }

    private val encryptionManager by lazy { EncryptionManager() }

    /**
     * Genera un hash HMAC-SHA256 para validar integridad de datos.
     * Requiere una clave secreta.
     */
    fun generateHMAC(data: String, secretKey: String): String {
        return try {
            val mac = Mac.getInstance(HMAC_ALGORITHM)
            val keySpec = SecretKeySpec(secretKey.toByteArray(), 0, secretKey.length, HMAC_ALGORITHM)
            mac.init(keySpec)
            
            val rawHmac = mac.doFinal(data.toByteArray())
            bytesToHex(rawHmac)
        } catch (e: Exception) {
            Log.e(TAG, "Error generando HMAC", e)
            ""
        }
    }

    /**
     * Valida que el HMAC proporcionado coincida con el dato.
     */
    fun validateHMAC(data: String, providedHMAC: String, secretKey: String): Boolean {
        return try {
            val calculatedHMAC = generateHMAC(data, secretKey)
            // Comparación de tiempo constante para evitar timing attacks
            constantTimeEquals(calculatedHMAC, providedHMAC)
        } catch (e: Exception) {
            Log.e(TAG, "Error validando HMAC", e)
            false
        }
    }

    /**
     * Genera un hash SHA256 rápido de un dato.
     */
    fun generateSHA256Hash(data: String): String {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            val hash = digest.digest(data.toByteArray())
            bytesToHex(hash)
        } catch (e: Exception) {
            Log.e(TAG, "Error generando SHA256", e)
            ""
        }
    }

    /**
     * Convierte bytes a hexadecimal.
     */
    private fun bytesToHex(bytes: ByteArray): String {
        val sb = StringBuilder()
        for (b in bytes) {
            sb.append(String.format("%02x", b))
        }
        return sb.toString()
    }

    /**
     * Comparación de tiempo constante para evitar timing attacks.
     */
    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) {
            return false
        }
        
        var result = 0
        for (i in a.indices) {
            result = result or (a[i].code xor b[i].code)
        }
        return result == 0
    }

    /**
     * Genera un salt aleatorio para password hashing.
     */
    fun generateSalt(length: Int = 16): String {
        val random = SecureRandom()
        val salt = ByteArray(length)
        random.nextBytes(salt)
        return bytesToHex(salt)
    }

    /**
     * Hashea una contraseña con PBKDF2 (seguro para contraseñas).
     */
    fun hashPassword(password: String, salt: String, iterations: Int = 100000): String {
        return try {
            val pbkdf2 = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val keySpec = javax.crypto.spec.PBEKeySpec(
                password.toCharArray(),
                salt.toByteArray(),
                iterations,
                256
            )
            val secretKey = pbkdf2.generateSecret(keySpec)
            bytesToHex(secretKey.encoded)
        } catch (e: Exception) {
            Log.e(TAG, "Error hasheando contraseña", e)
            ""
        }
    }

    /**
     * Valida una contraseña contra su hash PBKDF2.
     */
    fun validatePassword(password: String, salt: String, hash: String, iterations: Int = 100000): Boolean {
        return try {
            val calculatedHash = hashPassword(password, salt, iterations)
            constantTimeEquals(calculatedHash, hash)
        } catch (e: Exception) {
            Log.e(TAG, "Error validando contraseña", e)
            false
        }
    }
}
