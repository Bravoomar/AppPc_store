# Guía de Integración Paso a Paso

## Introducción

Esta guía te lleva por cada paso para integrar la seguridad robusta en tu app de forma progresiva y segura.

---

## Tiempo Estimado: 2-3 horas

- Sincronización Gradle: 5 min
- Testing básico: 15 min
- Integración en LoginActivity: 30 min
- Integración en ViewModels: 45 min
- Integración en Repositorios: 45 min
- Testing exhaustivo: 30 min

---

## Fase 1: Preparación (5 minutos)

### Paso 1.1: Sincronizar Gradle
```bash
# En terminal
cd c:\Users\famg2\Desktop\AppPc_store-master
./gradlew clean
./gradlew sync
```

Esperar a que termine sin errores.

### Paso 1.2: Verificar que no hay errores de compilación
```bash
./gradlew build
```

Si hay errores, revisar el output y cualquier import faltante.

---

## Fase 2: Login Seguro (30 minutos)

### Paso 2.1: Actualizar LoginViewModel

En tu `LoginViewModel.kt`:

```kotlin
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.apppc_store.security.SecureCredentialsRepository
import com.example.apppc_store.security.SecurityValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val credentialsRepo: SecureCredentialsRepository,
    private val securityValidator: SecurityValidator,
    // ... otros repositorios
) : ViewModel() {

    private val _loginState = MutableStateFlow<LoginState>(LoginState.Idle)
    val loginState: StateFlow<LoginState> = _loginState.asStateFlow()

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _loginState.value = LoginState.Loading

            // 1. Validar dispositivo
            if (!securityValidator.isDeviceSecure()) {
                _loginState.value = LoginState.Error(
                    "Advertencia: Tu dispositivo podría estar comprometido. " +
                    "Procede con precaución."
                )
                return@launch
            }

            try {
                // 2. Autenticar (tu lógica actual de API)
                val response = apiService.login(email, password)
                
                if (response.isSuccessful && response.body() != null) {
                    val loginData = response.body()!!
                    
                    // 3. Guardar credenciales de forma segura
                    credentialsRepo.saveAuthToken(loginData.authToken)
                    credentialsRepo.saveRefreshToken(loginData.refreshToken)
                    credentialsRepo.saveUserData(
                        userId = loginData.userId,
                        email = email,
                        role = loginData.role
                    )
                    
                    // 4. Generar huella del dispositivo
                    credentialsRepo.generateAndSaveDeviceFingerprint()
                    
                    // 5. Establecer expiración de sesión (24 horas)
                    val sessionDuration = 24 * 60 * 60 * 1000L
                    credentialsRepo.setSessionExpiry(
                        System.currentTimeMillis() + sessionDuration
                    )
                    
                    _loginState.value = LoginState.Success
                } else {
                    _loginState.value = LoginState.Error("Credenciales inválidas")
                }
            } catch (e: Exception) {
                _loginState.value = LoginState.Error("Error: ${e.message}")
            }
        }
    }

    fun logout() {
        credentialsRepo.logout()
        _loginState.value = LoginState.Idle
    }

    sealed class LoginState {
        object Idle : LoginState()
        object Loading : LoginState()
        object Success : LoginState()
        data class Error(val message: String) : LoginState()
    }
}
```

---

## 🛡️ Fase 3: Proteger Datos de Cliente (45 minutos)

### Paso 3.1: Actualizar ClienteRepository

En tu `RepositorioClientesImpl.kt`:

```kotlin
import com.example.apppc_store.security.EncryptionManager
import com.example.apppc_store.security.SecureCredentialsRepository
import javax.inject.Inject

class RepositorioClientesImpl @Inject constructor(
    private val clienteDao: ClienteDao,
    private val encryptionManager: EncryptionManager,
    private val credentialsRepo: SecureCredentialsRepository
) : RepositorioClientes {

    override suspend fun guardarCliente(cliente: Cliente) {
        // Validar que hay sesión
        if (!credentialsRepo.isLoggedIn()) {
            throw SecurityException("Usuario no autenticado")
        }

        // Encriptar datos sensibles (si lo deseas adicional a la BD)
        val encryptedEmail = encryptionManager.encrypt(cliente.email)
        
        val entity = ClienteEntity(
            id = cliente.id,
            nombre = cliente.nombre,
            email = cliente.email, // Ya se encripta en BD vía TypeConverter
            telefono = cliente.telefono,
            direccion = cliente.direccion,
            esActivo = cliente.esActivo,
            rol = cliente.rol.name
        )
        
        clienteDao.insert(entity)
    }

    override suspend fun obtenerCliente(clienteId: String): Cliente? {
        // Validar sesión
        if (!credentialsRepo.isLoggedIn()) {
            throw SecurityException("Usuario no autenticado")
        }

        return clienteDao.obtenerPorId(clienteId)?.toCliente()
    }

    override suspend fun actualizarCliente(cliente: Cliente) {
        if (!credentialsRepo.isLoggedIn()) {
            throw SecurityException("Usuario no autenticado")
        }

        val entity = ClienteEntity.fromCliente(cliente)
        clienteDao.update(entity)
    }

    override suspend fun eliminarCliente(clienteId: String) {
        if (!credentialsRepo.isLoggedIn()) {
            throw SecurityException("Usuario no autenticado")
        }

        clienteDao.delete(clienteId)
    }
}

class SecurityException(message: String) : Exception(message)
```

---

## 💳 Fase 4: Proteger Transacciones (45 minutos)

### Paso 4.1: Crear TransactionViewModel

En un nuevo archivo `TransactionViewModel.kt`:

```kotlin
import com.example.apppc_store.security.*
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class TransactionViewModel @Inject constructor(
    private val paymentManager: SecurePaymentManager,
    private val credentialsRepo: SecureCredentialsRepository,
    private val securityValidator: SecurityValidator
) : ViewModel() {

    fun processPayment(orderId: String, amount: Double, currency: String) {
        viewModelScope.launch {
            // 1. Validar seguridad
            if (!securityValidator.isDeviceSecure()) {
                showError("Dispositivo inseguro - Operación cancelada")
                return@launch
            }

            // 2. Validar sesión
            if (!credentialsRepo.isLoggedIn()) {
                showError("Sesión expirada - Por favor inicie sesión")
                return@launch
            }

            // 3. Validar transacción
            val timestamp = System.currentTimeMillis()
            val transactionHash = paymentManager.validatePaymentTransaction(
                orderId, amount, currency, timestamp
            )

            // 4. Procesar pago (ENVIAR AL SERVIDOR HTTPS)
            try {
                val result = apiService.processPayment(
                    orderId = orderId,
                    amount = amount,
                    currency = currency,
                    transactionHash = transactionHash
                )

                if (result.isSuccessful) {
                    // 5. Encriptar referencia
                    val encryptedRef = paymentManager.encryptPaymentReference(
                        result.body()?.transactionReference ?: ""
                    )
                    
                    // Guardar en BD (encriptada)
                    // paymentDao.insert(...)
                    
                    paymentManager.logSecurePayment(orderId, "SUCCESS", amount)
                    showSuccess("Pago procesado exitosamente")
                } else {
                    showError("Error procesando pago")
                }
            } catch (e: Exception) {
                showError("Error: ${e.message}")
            }
        }
    }
}
```

---

## 🧪 Fase 5: Testing (30 minutos)

### Paso 5.1: Test de Encriptación

Crear `SecurityTest.kt` en `test/`:

```kotlin
import org.junit.Test
import org.junit.Assert.*
import com.example.apppc_store.security.*

class SecurityTest {

    @Test
    fun testEncryptionDecryption() {
        val manager = EncryptionManager()
        val original = "datos sensibles 123"
        
        val encrypted = manager.encrypt(original)
        val decrypted = manager.decrypt(encrypted)
        
        assertEquals(original, decrypted)
        assertNotEquals(original, encrypted)
    }

    @Test
    fun testPasswordHashing() {
        val integrity = DataIntegrityService()
        val password = "MySecurePassword123!"
        val salt = integrity.generateSalt()
        
        val hash = integrity.hashPassword(password, salt)
        val isValid = integrity.validatePassword(password, salt, hash)
        
        assertTrue(isValid)
        
        val wrongPassword = "WrongPassword"
        val isInvalid = integrity.validatePassword(wrongPassword, salt, hash)
        
        assertFalse(isInvalid)
    }

    @Test
    fun testHMACValidation() {
        val integrity = DataIntegrityService()
        val data = "Compra #123 - Total: $500"
        val secretKey = "clave_secreta"
        
        val hmac = integrity.generateHMAC(data, secretKey)
        val isValid = integrity.validateHMAC(data, hmac, secretKey)
        
        assertTrue(isValid)
        
        val tamperedData = "Compra #123 - Total: $100"
        val isTampered = integrity.validateHMAC(tamperedData, hmac, secretKey)
        
        assertFalse(isTampered)
    }
}
```

Ejecutar tests:
```bash
./gradlew test
```

---

## 🔍 Fase 6: Validación Final (30 minutos)

### Paso 6.1: Checklist de Validación

```kotlin
// 1. Verificar que SecurePreferences está inicializado
SecurePreferences.getString("test") // No debe tirar error

// 2. Verificar que base de datos está encriptada
val clienteFromDb = clienteDao.obtenerPorId("test_id")
// El email debe estar encriptado en la BD

// 3. Verificar login guarda tokens seguros
credentialsRepo.saveAuthToken("test_token")
val token = credentialsRepo.getAuthToken()
assertEquals("test_token", token)

// 4. Verificar encriptación
val manager = EncryptionManager()
val encrypted = manager.encrypt("test")
assertNotEquals("test", encrypted)

// 5. Verificar validación de dispositivo
val validator = SecurityValidator(context)
// No debe fallar, solo loguear advertencias si hay
```

### Paso 6.2: Verificar en Logcat

Ejecutar app y buscar en Logcat:

```
SecurityValidator: Validación de seguridad pasada
SecurePreferences: Inicializado correctamente
EncryptionManager: [Encriptación exitosa]
```

---

## Fase 7: Monitoreo Continuo

### Checklist Diario:

- [ ] Verificar que no hay errores de encriptación en logcat
- [ ] Confirmar que tokens se guardan seguros
- [ ] Validar que logout limpia credenciales
- [ ] Monitorear performance (< 100ms overhead)

### Checklist de Producción:

- [ ] Testear en dispositivo real (no emulador)
- [ ] Validar en diferentes versiones Android (5.0+)
- [ ] Testear con diferentes tipos de data
- [ ] Simular cambio de sesión expirada
- [ ] Validar recuperación de errores

---

## 🚨 Troubleshooting

### "Cannot find symbol EncryptionManager"
```bash
./gradlew clean sync build
```

### "Failed to create KeyStore"
Asegurar que se ejecuta en Android 5.0+

### "HMAC validation failed"
Verificar que el secretKey es el mismo en ambos lados

### "Database locked"
Usar `fallbackToDestructiveMigration()` en DatabaseModule

---

## Próximos Pasos

1. Encriptación básica - **COMPLETADO**
2. HTTPS con Certificate Pinning - **PRÓXIMO**
3. Biometric Authentication - **OPCIONAL**
4. Audit Logging - **FUTURO**

---

**Tiempo Total Estimado:** 2-3 horas  
**Dificultad:** Media  
**Dependencias:** Ya incluidas en build.gradle

¡Adelante con la integración!
