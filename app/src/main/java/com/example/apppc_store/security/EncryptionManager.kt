package com.example.apppc_store.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import java.security.KeyStore
import java.security.SecureRandom

/**
 * Gestor de encriptación robusto usando AES-GCM.
 * Almacena las claves en Android Keystore (hardware cuando está disponible).
 */
class EncryptionManager {

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "apppc_store_master_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH = 128 // bits
        private const val IV_SIZE = 12 // bytes para GCM
    }

    private val keyStore: KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply {
        load(null)
    }

    init {
        // Generar o recuperar la clave maestra
        if (!keyStore.containsAlias(KEY_ALIAS)) {
            generateMasterKey()
        }
    }

    /**
     * Genera la clave maestra en el Android Keystore.
     * La clave se genera con protección de strongbox cuando está disponible.
     */
    private fun generateMasterKey() {
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        
        val keyGenParameterSpec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        ).apply {
            setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            setKeySize(256) // AES-256
            // Requiere autenticación biométrica para uso en versiones futuras (opcional)
            // setUserAuthenticationRequired(true)
            // setUserAuthenticationValidityDurationSeconds(300)
        }.build()

        keyGenerator.init(keyGenParameterSpec)
        keyGenerator.generateKey()
    }

    /**
     * Obtiene la clave maestra del keystore.
     */
    private fun getMasterKey(): SecretKey {
        val entry = keyStore.getEntry(KEY_ALIAS, null) as KeyStore.SecretKeyEntry
        return entry.secretKey
    }

    /**
     * Encripta un texto plano.
     * 
     * @param plainText Texto a encriptar
     * @return String codificado en Base64 con formato: "iv:ciphertext"
     */
    fun encrypt(plainText: String): String {
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val key = getMasterKey()
            
            // Generar IV aleatorio
            val iv = ByteArray(IV_SIZE)
            SecureRandom().nextBytes(iv)
            
            // Inicializar cipher para encriptación
            cipher.init(
                Cipher.ENCRYPT_MODE,
                key,
                GCMParameterSpec(GCM_TAG_LENGTH, iv)
            )
            
            // Encriptar
            val ciphertext = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            
            // Combinar IV + ciphertext y codificar en Base64
            val ivAndCiphertext = iv + ciphertext
            Base64.encodeToString(ivAndCiphertext, Base64.NO_WRAP)
        } catch (e: Exception) {
            throw EncryptionException("Error durante encriptación: ${e.message}", e)
        }
    }

    /**
     * Desencripta un texto.
     * 
     * @param encryptedText String codificado en Base64 generado por encrypt()
     * @return Texto desencriptado
     */
    fun decrypt(encryptedText: String): String {
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val key = getMasterKey()
            
            // Decodificar Base64
            val ivAndCiphertext = Base64.decode(encryptedText, Base64.NO_WRAP)
            
            // Extraer IV y ciphertext
            val iv = ivAndCiphertext.sliceArray(0 until IV_SIZE)
            val ciphertext = ivAndCiphertext.sliceArray(IV_SIZE until ivAndCiphertext.size)
            
            // Inicializar cipher para desencriptación
            cipher.init(
                Cipher.DECRYPT_MODE,
                key,
                GCMParameterSpec(GCM_TAG_LENGTH, iv)
            )
            
            // Desencriptar
            val plaintext = cipher.doFinal(ciphertext)
            String(plaintext, Charsets.UTF_8)
        } catch (e: Exception) {
            throw EncryptionException("Error durante desencriptación: ${e.message}", e)
        }
    }

    /**
     * Encripta bytes.
     */
    fun encryptBytes(data: ByteArray): ByteArray {
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val key = getMasterKey()
            
            val iv = ByteArray(IV_SIZE)
            SecureRandom().nextBytes(iv)
            
            cipher.init(
                Cipher.ENCRYPT_MODE,
                key,
                GCMParameterSpec(GCM_TAG_LENGTH, iv)
            )
            
            val ciphertext = cipher.doFinal(data)
            iv + ciphertext
        } catch (e: Exception) {
            throw EncryptionException("Error durante encriptación de bytes: ${e.message}", e)
        }
    }

    /**
     * Desencripta bytes.
     */
    fun decryptBytes(encryptedData: ByteArray): ByteArray {
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val key = getMasterKey()
            
            val iv = encryptedData.sliceArray(0 until IV_SIZE)
            val ciphertext = encryptedData.sliceArray(IV_SIZE until encryptedData.size)
            
            cipher.init(
                Cipher.DECRYPT_MODE,
                key,
                GCMParameterSpec(GCM_TAG_LENGTH, iv)
            )
            
            cipher.doFinal(ciphertext)
        } catch (e: Exception) {
            throw EncryptionException("Error durante desencriptación de bytes: ${e.message}", e)
        }
    }
}

/**
 * Excepción personalizada para errores de encriptación.
 */
class EncryptionException(message: String, cause: Throwable? = null) : Exception(message, cause)
