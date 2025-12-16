# Guía de Implementación de Seguridad Robusta - AppPC Store

## Resumen de Implementación

Se ha implementado un sistema completo de encriptación y seguridad robusta para tu aplicación Android. A continuación se detalla cada componente implementado.

---

## Nuevas Dependencias Agregadas

```gradle
// Encriptación de Base de Datos
implementation("net.zetetic:android-database-sqlcipher:4.5.4")

// Android Security/Crypto (Keystore + EncryptedSharedPreferences)
implementation("androidx.security:security-crypto:1.1.0-alpha06")
```

---

## Componentes de Seguridad Implementados

### 1. **EncryptionManager** - Gestor Central de Encriptación
**Ubicación:** `security/EncryptionManager.kt`

Características:
- Encriptación AES-256-GCM
- Almacenamiento de claves en Android Keystore (hardware cuando disponible)
- IV aleatorio para cada operación (máxima seguridad)
- Soporte para encriptación de texto y bytes
- Manejo robusto de excepciones

**Uso:**
```kotlin
@Inject
lateinit var encryptionManager: EncryptionManager

// Encriptar
val encrypted = encryptionManager.encrypt("datos sensibles")

// Desencriptar
val decrypted = encryptionManager.decrypt(encrypted)
```

---

### 2. **SecurePreferences** - Preferencias Encriptadas
**Ubicación:** `security/SecurePreferences.kt`

Características:
- Encriptación automática de ALL claves y valores
- Usa MasterKey con AES256-GCM
- API simple tipo SharedPreferences
- Ya inicializado en Application

**Uso:**
```kotlin
// Guardar datos sensibles
SecurePreferences.putString("auth_token", token)
SecurePreferences.putInt("user_id", userId)

// Recuperar datos
val token = SecurePreferences.getString("auth_token")
val userId = SecurePreferences.getInt("user_id")

// Limpiar
SecurePreferences.remove("auth_token")
SecurePreferences.clear()
```

---

### 3. **AppDatabase + SQLCipher** - Base de Datos Encriptada
**Ubicación:** `data/local/AppDatabase.kt` | `di/DatabaseModule.kt`

Características:
- Encriptación de BD a nivel de base de datos
- Usa SQLCipher con AES256-GCM
- Automático en DatabaseModule
- Sin cambios necesarios en DAOs

**Beneficio:** Toda la base de datos está encriptada, imposible leerla sin la clave maestra.

---

### 4. **EncryptionConverters** - Conversores de Room
**Ubicación:** `security/EncryptionConverters.kt`

Características:
- Encriptación automática de campos específicos
- Funciona con TypeConverters de Room
- Manejo automático de errores

**Uso en Entities:**
Los conversores se aplican automáticamente a través de `@TypeConverters(EncryptionConverters::class)` en la database.

---

### 5. **SecureCredentialsRepository** - Gestión Segura de Credenciales
**Ubicación:** `security/SecureCredentialsRepository.kt`

Características:
- Almacenamiento seguro de tokens JWT
- Huella digital del dispositivo
- Control de sesión y expiración
- Logout seguro con limpieza completa

**Uso:**
```kotlin
@Inject
lateinit var credentialsRepo: SecureCredentialsRepository

// Login
credentialsRepo.saveAuthToken(authToken)
credentialsRepo.saveRefreshToken(refreshToken)
credentialsRepo.saveUserData(userId, email, role)

// Verificar sesión
if (credentialsRepo.isLoggedIn() && !credentialsRepo.isSessionExpired()) {
    val token = credentialsRepo.getAuthToken()
}

// Logout seguro
credentialsRepo.logout()
```

---

### 6. **DataIntegrityService** - Integridad de Datos
**Ubicación:** `security/DataIntegrityService.kt`

Características:
- HMAC-SHA256 para validación de datos
- PBKDF2 para hashing seguro de contraseñas
- Generación de salt aleatorio
- Protección contra timing attacks

**Uso:**
```kotlin
val integrityService = DataIntegrityService()

// Hash de contraseña
val salt = integrityService.generateSalt()
val hash = integrityService.hashPassword("contraseña", salt)

// Validar contraseña
val isValid = integrityService.validatePassword("contraseña", salt, hash)

// HMAC de datos
val hmac = integrityService.generateHMAC("datos", "clave_secreta")
val isIntact = integrityService.validateHMAC("datos", hmac, "clave_secreta")
```

---

### 7. **SecurityValidator** - Detección de Jailbreak/Root
**Ubicación:** `security/SecurityValidator.kt`

Características:
- Detección de root access
- Detección de aplicaciones peligrosas
- Detección de Xposed Framework
- Detección de emulador
- Verificación de debuggable

**Uso:**
```kotlin
val validator = SecurityValidator(context)

if (!validator.isDeviceSecure()) {
    // Mostrar advertencia o cerrar app
    Log.w("Security", "Dispositivo potencialmente comprometido")
}
```

Ya se ejecuta automáticamente en `AppPcStoreApplication.onCreate()`.

---

### 8. **EncryptionModule** - Inyección de Dependencias
**Ubicación:** `security/EncryptionModule.kt`

Proporciona:
- `EncryptionManager` como Singleton
- Disponible para inyección en toda la app

---

## 🔄 Flujo de Seguridad Recomendado

### En Login/Autenticación:
```kotlin
// 1. Validar seguridad del dispositivo
val validator = SecurityValidator(context)
if (!validator.isDeviceSecure()) {
    showWarning("Dispositivo inseguro")
    return
}

// 2. Guardar credenciales de forma segura
val token = authenticateWithServer()
credentialsRepo.saveAuthToken(token)
credentialsRepo.saveRefreshToken(refreshToken)
credentialsRepo.saveUserData(userId, email, role)

// 3. Generar huella digital
credentialsRepo.generateAndSaveDeviceFingerprint()
```

### En Operaciones con Datos Sensibles:
```kotlin
// 1. Encriptar datos antes de guardar (además de la BD encriptada)
val sensitiveData = "información confidencial"
val encrypted = encryptionManager.encrypt(sensitiveData)

// 2. Validar integridad
val hmac = integrityService.generateHMAC(sensitiveData, secretKey)

// 3. Guardar en BD
// Los campos sensibles se encriptan automáticamente
```

### En Logout:
```kotlin
// Limpiar de forma segura
credentialsRepo.logout()

// O más agresivamente:
credentialsRepo.clearAllSecureData()
```

---

## 🛡️ Matriz de Seguridad

| Aspecto | Protección | Implementación |
|--------|-----------|-----------------|
| **Almacenamiento de Tokens** | AES-256-GCM | SecurePreferences |
| **Base de Datos** | SQLCipher + AES-256 | DatabaseModule |
| **Campos Sensibles** | AES-256-GCM | EncryptionConverters |
| **Contraseñas** | PBKDF2 + Salt | DataIntegrityService |
| **Integridad de Datos** | HMAC-SHA256 | DataIntegrityService |
| **Huella de Dispositivo** | AES-256-GCM | SecureCredentialsRepository |
| **Detección Jailbreak** | Múltiples métodos | SecurityValidator |
| **Claves Maestra** | Android Keystore | EncryptionManager |

---

## ⚠️ Consideraciones Importantes

### 1. **Inicialización**
Asegúrate que `AppPcStoreApplication` esté declarada en `AndroidManifest.xml`:
```xml
<application
    android:name=".AppPcStoreApplication"
    ...>
</application>
```

### 2. **Errores de Desencriptación**
Maneja posibles errores en recuperación de datos:
```kotlin
try {
    val decrypted = encryptionManager.decrypt(encrypted)
} catch (e: EncryptionException) {
    Log.e("Security", "Error desencriptando", e)
    // Usar valor por defecto o pedir re-autenticación
}
```

### 3. **Performance**
La encriptación AES-256 es rápida (~1-5ms). El impacto es mínimo incluso con muchas operaciones.

### 4. **Migración**
Si tienes datos existentes sin encriptar:
```kotlin
// 1. Leer datos antiguos
// 2. Encriptarlos con encryptionManager
// 3. Guardar encriptados
// 4. Eliminar antiguos de forma segura
```

### 5. **Backup**
- El sistema de backup automático de Android respetar las preferencias encriptadas
- La BD encriptada es segura incluso si se hace backup

---

## Testing

Agregar al proyecto:
```gradle
// Testing de seguridad
testImplementation("androidx.security:security-crypto:1.1.0-alpha06")
testImplementation("junit:junit:4.13.2")
```

Ejemplo de test:
```kotlin
@Test
fun testEncryptionDecryption() {
    val manager = EncryptionManager()
    val original = "test data"
    
    val encrypted = manager.encrypt(original)
    val decrypted = manager.decrypt(encrypted)
    
    assertEquals(original, decrypted)
}
```

---

## Checklist de Integración

- [ ] Agregar dependencias a `build.gradle.kts`
- [ ] Verificar que `AppPcStoreApplication` está en `AndroidManifest.xml`
- [ ] Importar y usar `SecurePreferences` para datos sensibles
- [ ] Usar `SecureCredentialsRepository` para tokens/autenticación
- [ ] Implementar validación de `SecurityValidator` en startup
- [ ] Usar `DataIntegrityService` para validación de contraseñas
- [ ] Testear encriptación/desencriptación en QA
- [ ] Documentar cambios en seguridad para el equipo

---

## Próximos Pasos Opcionales

1. **Biometría:** Integrar con BiometricPrompt para operaciones sensibles
2. **Certificate Pinning:** En NetworkModule para HTTPS
3. **Rate Limiting:** Protección contra fuerza bruta
4. **Audit Logging:** Registrar acceso a datos sensibles
5. **Key Rotation:** Rotación periódica de claves maestras

---

## Referencias

- [Android Security Best Practices](https://developer.android.com/training/articles/security-tips)
- [Android Keystore](https://developer.android.com/training/articles/keystore)
- [SQLCipher Documentation](https://www.zetetic.net/sqlcipher/)
- [OWASP Mobile Security](https://owasp.org/www-project-mobile-top-10/)

---

**Fecha:** 15 Diciembre 2024  
**Versión:** 1.0  
**Estado:** Implementado y listo para usar
