package com.example.apppc_store

import android.app.Application
import android.util.Log
import com.example.apppc_store.security.SecurePreferences
import com.example.apppc_store.security.SecurityValidator
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class AppPcStoreApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        
        // Inicializar SecurePreferences
        initializeSecurePreferences()
        
        // Validar seguridad del dispositivo
        validateDeviceSecurity()
    }

    /**
     * Inicializa las preferencias encriptadas.
     */
    private fun initializeSecurePreferences() {
        try {
            SecurePreferences.init(this)
            Log.d("AppPcStoreApplication", "SecurePreferences inicializado correctamente")
        } catch (e: Exception) {
            Log.e("AppPcStoreApplication", "Error inicializando SecurePreferences", e)
        }
    }

    /**
     * Valida que el dispositivo no esté comprometido.
     */
    private fun validateDeviceSecurity() {
        try {
            val securityValidator = SecurityValidator(this)
            val isSecure = securityValidator.isDeviceSecure()
            
            if (!isSecure) {
                Log.w("AppPcStoreApplication", "ADVERTENCIA: Dispositivo potencialmente inseguro")
                // En producción, podrías mostrar un dialogo o cerrar la app
                // Aquí solo registramos la advertencia
            } else {
                Log.d("AppPcStoreApplication", "Validación de seguridad pasada")
            }
        } catch (e: Exception) {
            Log.e("AppPcStoreApplication", "Error validando seguridad del dispositivo", e)
        }
    }
}

