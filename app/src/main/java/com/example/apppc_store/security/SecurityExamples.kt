package com.example.apppc_store.security

/**
 * Ejemplos de uso de los componentes de seguridad.
 * NO incluir en producción, solo como referencia.
 */
object SecurityExamples {

    /**
     * Ejemplo: Guardar y recuperar token de forma segura
     */
    fun exampleTokenManagement(credentialsRepo: SecureCredentialsRepository) {
        // Guardar token después de autenticación exitosa
        val authToken = "jwt_token_from_server"
        credentialsRepo.saveAuthToken(authToken)
        
        // Recuperar token para hacer peticiones
        val storedToken = credentialsRepo.getAuthToken()
        
        // El token está encriptado en SecurePreferences
        // Con AES256-GCM y almacenado de forma segura
    }

    /**
     * Ejemplo: Encriptar datos sensibles
     */
    fun exampleDataEncryption(encryptionManager: EncryptionManager) {
        val sensitiveData = "Información confidencial del usuario"
        
        // Encriptar
        val encrypted = encryptionManager.encrypt(sensitiveData)
        println("Encriptado: $encrypted")
        
        // Desencriptar
        val decrypted = encryptionManager.decrypt(encrypted)
        println("Desencriptado: $decrypted")
        
        // Verificar
        assert(sensitiveData == decrypted)
    }

    /**
     * Ejemplo: Validar integridad de datos
     */
    fun exampleDataIntegrity(integrityService: DataIntegrityService) {
        val originalData = "Compra #123 - Total: $500"
        val secretKey = "clave_secreta_del_servidor"
        
        // Generar HMAC para validar
        val hmac = integrityService.generateHMAC(originalData, secretKey)
        println("HMAC: $hmac")
        
        // Más tarde, validar que no fue alterado
        val isValid = integrityService.validateHMAC(
            originalData,
            hmac,
            secretKey
        )
        println("¿Datos intactos? $isValid")
    }

    /**
     * Ejemplo: Hash seguro de contraseña
     */
    fun examplePasswordHashing(integrityService: DataIntegrityService) {
        val userPassword = "MiContraseñaSegura123!"
        
        // Generar salt aleatorio
        val salt = integrityService.generateSalt(16)
        
        // Hash de la contraseña (PBKDF2 con 100k iteraciones)
        val passwordHash = integrityService.hashPassword(userPassword, salt)
        
        // Guardar en BD: salt + passwordHash (NUNCA la contraseña)
        println("Salt: $salt")
        println("Hash: $passwordHash")
        
        // En login, validar contraseña
        val enteredPassword = "MiContraseñaSegura123!"
        val isCorrect = integrityService.validatePassword(
            enteredPassword,
            salt,
            passwordHash
        )
        println("¿Contraseña correcta? $isCorrect")
    }

    /**
     * Ejemplo: Flujo completo de login seguro
     */
    fun exampleSecureLogin(
        credentialsRepo: SecureCredentialsRepository,
        encryptionManager: EncryptionManager,
        securityValidator: SecurityValidator,
        integrityService: DataIntegrityService
    ) {
        // Paso 1: Validar seguridad del dispositivo
        val isDeviceSecure = securityValidator.isDeviceSecure()
        if (!isDeviceSecure) {
            println("ADVERTENCIA: Dispositivo potencialmente comprometido")
            return
        }
        
        // Paso 2: Autenticarse con servidor (HTTPS - no implementado aquí)
        val authResponse = SimulatedAuthResponse(
            authToken = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
            refreshToken = "refresh_token_xyz",
            userId = "user_123",
            userEmail = "usuario@example.com",
            userRole = "CLIENTE"
        )
        
        // Paso 3: Guardar credenciales de forma segura
        credentialsRepo.saveAuthToken(authResponse.authToken)
        credentialsRepo.saveRefreshToken(authResponse.refreshToken)
        credentialsRepo.saveUserData(
            authResponse.userId,
            authResponse.userEmail,
            authResponse.userRole
        )
        
        // Paso 4: Generar y guardar huella digital del dispositivo
        val fingerprint = credentialsRepo.generateAndSaveDeviceFingerprint()
        println("Huella digital del dispositivo: ${fingerprint.take(20)}...")
        
        // Paso 5: Establecer expiración de sesión (ej: 24 horas)
        val sessionDuration = 24 * 60 * 60 * 1000L
        credentialsRepo.setSessionExpiry(System.currentTimeMillis() + sessionDuration)
        
        println("✅ Login seguro completado")
    }

    /**
     * Ejemplo: Validar sesión activa
     */
    fun exampleSessionValidation(credentialsRepo: SecureCredentialsRepository) {
        // Verificar que hay sesión activa y no expirada
        val hasSession = credentialsRepo.isLoggedIn()
        val isExpired = credentialsRepo.isSessionExpired()
        
        if (hasSession && !isExpired) {
            // Obtener datos de forma segura
            val userId = credentialsRepo.getUserId()
            val email = credentialsRepo.getUserEmail()
            val token = credentialsRepo.getAuthToken()
            
            println("✅ Sesión válida")
            println("Usuario: $email")
        } else {
            println("❌ Sesión inválida o expirada - requiere re-login")
        }
    }

    /**
     * Ejemplo: Logout seguro
     */
    fun exampleSecureLogout(credentialsRepo: SecureCredentialsRepository) {
        // Notificar al servidor (si es necesario)
        // val apiResponse = logoutFromServer()
        
        // Limpiar todas las credenciales de forma segura
        credentialsRepo.logout()
        
        println("✅ Logout completado - Todas las credenciales han sido eliminadas")
    }

    /**
     * Ejemplo: Encriptación a nivel de BD
     * 
     * Las entidades automáticamente usan encriptación gracias a:
     * @TypeConverters(EncryptionConverters::class)
     */
    fun exampleDatabaseEncryption() {
        // ClienteEntity con email encriptado automáticamente
        /*
        val cliente = ClienteEntity(
            id = "client_001",
            nombre = "Juan Pérez",
            email = "juan@example.com",  // Se encripta automáticamente en BD
            telefono = "+56912345678",    // Se encripta automáticamente
            direccion = "Calle Principal 123", // Se encripta automáticamente
        )
        
        // Al guardar en BD, email/telefono/direccion se encriptan
        // Al recuperar, se desencriptan automáticamente
        // La BD entera también está encriptada con SQLCipher
        */
    }

    /**
     * Ejemplo: Encriptación bytes (para archivos, imágenes, etc.)
     */
    fun exampleBytesEncryption(encryptionManager: EncryptionManager) {
        // Supongamos datos binarios (imagen, PDF, etc.)
        val binaryData = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47)
        
        // Encriptar bytes
        val encryptedBytes = encryptionManager.encryptBytes(binaryData)
        
        // Desencriptar bytes
        val decryptedBytes = encryptionManager.decryptBytes(encryptedBytes)
        
        // Verificar
        assert(binaryData.contentEquals(decryptedBytes))
    }

    /**
     * Respuesta simulada de autenticación del servidor
     */
    private data class SimulatedAuthResponse(
        val authToken: String,
        val refreshToken: String,
        val userId: String,
        val userEmail: String,
        val userRole: String
    )
}

/**
 * Mejores prácticas para integración de seguridad
 */
object SecurityBestPractices {

    /**
     * 1. NUNCA almacenes contraseñas en texto plano
     */
    fun wrongWay_DontDoThis(password: String) {
        // ❌ NUNCA HAGAS ESTO
        // SecurePreferences.putString("user_password", password)
    }

    /**
     * 2. SIEMPRE encripta datos sensibles
     */
    fun correctWay_EncryptSensitiveData(
        encryptionManager: EncryptionManager
    ) {
        val ssn = "12-345-6789" // Número de seguridad social simulado
        val encrypted = encryptionManager.encrypt(ssn)
        // Guardar 'encrypted', no 'ssn'
    }

    /**
     * 3. Valida integridad de datos críticos
     */
    fun alwaysValidateIntegrity(
        integrityService: DataIntegrityService,
        dataFromServer: String,
        serverProvidedHMAC: String,
        serverSecret: String
    ): Boolean {
        return integrityService.validateHMAC(dataFromServer, serverProvidedHMAC, serverSecret)
    }

    /**
     * 4. Usa SecurePreferences para TODOS los datos sensibles
     */
    fun usageSecurePreferences() {
        // ✅ CORRECTO
        SecurePreferences.putString("api_token", "token_value")
        
        // ❌ INCORRECTO
        // val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        // prefs.edit().putString("api_token", "token_value").apply()
    }

    /**
     * 5. Maneja excepciones de encriptación
     */
    fun handleEncryptionExceptions(
        encryptionManager: EncryptionManager
    ) {
        try {
            val decrypted = encryptionManager.decrypt("invalid_data")
        } catch (e: EncryptionException) {
            // Log pero NO expongas el error al usuario
            android.util.Log.e("Security", "Error en operación de encriptación", e)
            // Usa valor por defecto o pide re-autenticación
        }
    }

    /**
     * 6. Configura timeouts de sesión
     */
    fun configureSessionTimeouts(
        credentialsRepo: SecureCredentialsRepository
    ) {
        // Sesión de 1 hora para datos financieros
        val oneHourMs = 60 * 60 * 1000L
        credentialsRepo.setSessionExpiry(System.currentTimeMillis() + oneHourMs)
        
        // Verificar antes de operaciones críticas
        if (!credentialsRepo.isSessionExpired()) {
            // Proceder
        }
    }

    /**
     * 7. Valida dispositivo en operaciones críticas
     */
    fun validateDeviceBeforeCriticalOp(
        securityValidator: SecurityValidator
    ): Boolean {
        val isSecure = securityValidator.isDeviceSecure()
        if (!isSecure) {
            android.util.Log.w("Security", "Dispositivo comprometido detectado")
            // No permitir operaciones sensibles
            return false
        }
        return true
    }
}
