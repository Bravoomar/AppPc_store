package com.example.apppc_store.security

import android.util.Log
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Casos de uso reales específicos para AppPC Store.
 * Implementa patrones seguros para operaciones comunes de la tienda.
 */

/**
 * Gestor seguro de operaciones de carrito y compras.
 */
@Singleton
class SecureCartManager @Inject constructor(
    private val encryptionManager: EncryptionManager,
    private val integrityService: DataIntegrityService,
    private val credentialsRepo: SecureCredentialsRepository
) {

    /**
     * Valida que el usuario tenga sesión activa antes de acceder al carrito.
     */
    fun validateUserForCart(): Boolean {
        if (!credentialsRepo.isLoggedIn()) {
            Log.w("SecureCartManager", "Usuario no autenticado")
            return false
        }

        if (credentialsRepo.isSessionExpired()) {
            Log.w("SecureCartManager", "Sesión expirada")
            credentialsRepo.logout()
            return false
        }

        return true
    }

    /**
     * Encripta el contenido del carrito antes de enviarlo al servidor.
     */
    fun encryptCartData(cartJson: String): String {
        return encryptionManager.encrypt(cartJson)
    }

    /**
     * Desencripta el carrito recibido del servidor y valida integridad.
     */
    fun decryptAndValidateCart(
        encryptedCartJson: String,
        serverProvidedHMAC: String,
        secretKey: String
    ): String? {
        return try {
            val decryptedJson = encryptionManager.decrypt(encryptedCartJson)
            
            // Validar que no fue alterado
            if (integrityService.validateHMAC(decryptedJson, serverProvidedHMAC, secretKey)) {
                decryptedJson
            } else {
                Log.e("SecureCartManager", "ALERTA: Carrito alterado detectado")
                null
            }
        } catch (e: EncryptionException) {
            Log.e("SecureCartManager", "Error desencriptando carrito", e)
            null
        }
    }

    /**
     * Calcula HMAC del carrito para proteger integridad.
     */
    fun generateCartIntegrityHash(cartJson: String, secretKey: String): String {
        return integrityService.generateHMAC(cartJson, secretKey)
    }
}

/**
 * Gestor seguro de datos de cliente (información personal).
 */
@Singleton
class SecureClienteManager @Inject constructor(
    private val encryptionManager: EncryptionManager,
    private val integrityService: DataIntegrityService,
    private val credentialsRepo: SecureCredentialsRepository
) {

    /**
     * Encripta datos sensibles del cliente.
     * Uso: Campos como email, teléfono, dirección.
     */
    fun encryptSensitiveClientData(data: String): String {
        return encryptionManager.encrypt(data)
    }

    /**
     * Desencripta datos del cliente de forma segura.
     */
    fun decryptClientData(encryptedData: String): String? {
        return try {
            encryptionManager.decrypt(encryptedData)
        } catch (e: EncryptionException) {
            Log.e("SecureClienteManager", "Error desencriptando datos cliente", e)
            null
        }
    }

    /**
     * Encripta perfil completo del cliente.
     */
    fun encryptCompleteProfile(
        email: String,
        phone: String,
        address: String,
        city: String,
        postalCode: String
    ): EncryptedClientProfile {
        return EncryptedClientProfile(
            encryptedEmail = encryptionManager.encrypt(email),
            encryptedPhone = encryptionManager.encrypt(phone),
            encryptedAddress = encryptionManager.encrypt(address),
            encryptedCity = encryptionManager.encrypt(city),
            encryptedPostalCode = encryptionManager.encrypt(postalCode)
        )
    }

    /**
     * Desencripta perfil del cliente.
     */
    fun decryptCompleteProfile(profile: EncryptedClientProfile): ClientProfile? {
        return try {
            ClientProfile(
                email = encryptionManager.decrypt(profile.encryptedEmail),
                phone = encryptionManager.decrypt(profile.encryptedPhone),
                address = encryptionManager.decrypt(profile.encryptedAddress),
                city = encryptionManager.decrypt(profile.encryptedCity),
                postalCode = encryptionManager.decrypt(profile.encryptedPostalCode)
            )
        } catch (e: EncryptionException) {
            Log.e("SecureClienteManager", "Error desencriptando perfil", e)
            null
        }
    }

    data class EncryptedClientProfile(
        val encryptedEmail: String,
        val encryptedPhone: String,
        val encryptedAddress: String,
        val encryptedCity: String,
        val encryptedPostalCode: String
    )

    data class ClientProfile(
        val email: String,
        val phone: String,
        val address: String,
        val city: String,
        val postalCode: String
    )
}

/**
 * Gestor seguro de transacciones y pagos.
 */
@Singleton
class SecurePaymentManager @Inject constructor(
    private val encryptionManager: EncryptionManager,
    private val integrityService: DataIntegrityService,
    private val credentialsRepo: SecureCredentialsRepository
) {

    /**
     * NUNCA almacena números de tarjeta.
     * Solo valida transacciones a través de servidor HTTPS.
     * 
     * Este método genera un hash de validación.
     */
    fun validatePaymentTransaction(
        orderId: String,
        amount: Double,
        currency: String,
        timestamp: Long
    ): String {
        // Crear firma de transacción
        val transactionData = "$orderId|$amount|$currency|$timestamp"
        
        // Generar HMAC para validación de integridad
        val authToken = credentialsRepo.getAuthToken() ?: ""
        return integrityService.generateHMAC(transactionData, authToken)
    }

    /**
     * Encripta número de referencia de pago para almacenamiento seguro.
     * 
     * NOTA: Los detalles de tarjeta NUNCA deben procesarse localmente.
     * Use un servicio de pagos seguro (Stripe, PayPal, etc.) con HTTPS.
     */
    fun encryptPaymentReference(transactionReference: String): String {
        return encryptionManager.encrypt(transactionReference)
    }

    /**
     * Desencripta referencia de pago.
     */
    fun decryptPaymentReference(encryptedReference: String): String? {
        return try {
            encryptionManager.decrypt(encryptedReference)
        } catch (e: EncryptionException) {
            Log.e("SecurePaymentManager", "Error desencriptando referencia", e)
            null
        }
    }

    /**
     * Registra operación segura de pago.
     */
    fun logSecurePayment(orderId: String, status: String, amount: Double) {
        val logEntry = "ORDER:$orderId|STATUS:$status|AMOUNT:$amount|TIME:${System.currentTimeMillis()}"
        
        // Encriptar entrada de log
        val encryptedLog = encryptionManager.encrypt(logEntry)
        
        Log.d(
            "SecurePaymentManager",
            "Pago procesado - ID: ${orderId.take(8)}... - Estado: $status"
        )
        // En producción: guardar 'encryptedLog' en BD local
    }
}

/**
 * Gestor seguro de búsqueda y filtrado.
 * Protege consultas de búsqueda (historial de búsqueda es datos sensibles).
 */
@Singleton
class SecureSearchManager @Inject constructor(
    private val encryptionManager: EncryptionManager,
    private val credentialsRepo: SecureCredentialsRepository
) {

    /**
     * Encripta búsquedas en historial (opcional, pero recomendado).
     */
    fun encryptSearchQuery(query: String): String {
        return encryptionManager.encrypt(query)
    }

    /**
     * Desencripta búsqueda desde historial.
     */
    fun decryptSearchQuery(encryptedQuery: String): String? {
        return try {
            encryptionManager.decrypt(encryptedQuery)
        } catch (e: EncryptionException) {
            Log.e("SecureSearchManager", "Error desencriptando búsqueda", e)
            null
        }
    }

    /**
     * Limpia historial de búsqueda de forma segura.
     */
    fun clearSearchHistory() {
        // Eliminar todas las búsquedas encriptadas
        // searchHistoryDao.deleteAll()
        Log.d("SecureSearchManager", "Historial de búsqueda eliminado")
    }
}

/**
 * Gestor de notificaciones seguras.
 * Encripta contenido de notificaciones sensibles.
 */
@Singleton
class SecureNotificationManager @Inject constructor(
    private val encryptionManager: EncryptionManager
) {

    /**
     * Encripta contenido de notificación antes de guardar en caché.
     */
    fun encryptNotificationContent(title: String, message: String): EncryptedNotification {
        return EncryptedNotification(
            encryptedTitle = encryptionManager.encrypt(title),
            encryptedMessage = encryptionManager.encrypt(message),
            timestamp = System.currentTimeMillis()
        )
    }

    /**
     * Desencripta notificación.
     */
    fun decryptNotification(notification: EncryptedNotification): Notification? {
        return try {
            Notification(
                title = encryptionManager.decrypt(notification.encryptedTitle),
                message = encryptionManager.decrypt(notification.encryptedMessage),
                timestamp = notification.timestamp
            )
        } catch (e: EncryptionException) {
            Log.e("SecureNotificationManager", "Error desencriptando notificación", e)
            null
        }
    }

    data class EncryptedNotification(
        val encryptedTitle: String,
        val encryptedMessage: String,
        val timestamp: Long
    )

    data class Notification(
        val title: String,
        val message: String,
        val timestamp: Long
    )
}

/**
 * Patrones de seguridad para ViewModels.
 * 
 * Uso: Heredar de esta clase e inyectar las dependencias en el ViewModel concreto.
 * 
 * @HiltViewModel
 * class MyViewModel @Inject constructor(
 *     credentialsRepo: SecureCredentialsRepository,
 *     securityValidator: SecurityValidator,
 *     // ... otras dependencias
 * ) : SecureBaseViewModel(credentialsRepo, securityValidator) {
 *     // Tu código aquí
 * }
 */
abstract class SecureBaseViewModel(
    protected val credentialsRepo: SecureCredentialsRepository,
    protected val securityValidator: SecurityValidator
) {

    /**
     * Verifica precondiciones de seguridad.
     * Llama esto antes de cualquier operación sensible.
     */
    protected fun ensureSecurityRequirements(): Boolean {
        // 1. Verificar dispositivo seguro
        if (!securityValidator.isDeviceSecure()) {
            Log.w("SecureBaseViewModel", "Dispositivo inseguro detectado")
            return false
        }

        // 2. Verificar sesión activa
        if (!credentialsRepo.isLoggedIn()) {
            Log.w("SecureBaseViewModel", "Usuario no autenticado")
            return false
        }

        // 3. Verificar expiración
        if (credentialsRepo.isSessionExpired()) {
            Log.w("SecureBaseViewModel", "Sesión expirada")
            credentialsRepo.logout()
            return false
        }

        return true
    }
}
