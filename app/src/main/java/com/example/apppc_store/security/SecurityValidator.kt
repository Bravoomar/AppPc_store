package com.example.apppc_store.security

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import android.util.Log
import java.io.File

/**
 * Servicio para detección de entorno inseguro (jailbreak/root detection).
 * Ayuda a prevenir ejecución en dispositivos comprometidos.
 */
class SecurityValidator(private val context: Context) {

    companion object {
        private const val TAG = "SecurityValidator"
    }

    /**
     * Verifica múltiples indicadores de jailbreak/root.
     */
    fun isDeviceSecure(): Boolean {
        val checks = listOf(
            !hasRootAccess(),
            !isDangerousApp(),
            !hasXposedInstalled(),
            !hasSuspiciousApps(),
            !isDebuggable(),
            !isEmulator()
        )
        
        val isSecure = checks.all { it }
        
        if (!isSecure) {
            Log.w(TAG, "Dispositivo potencialmente comprometido detectado")
        }
        
        return isSecure
    }

    /**
     * Verifica acceso root.
     */
    private fun hasRootAccess(): Boolean {
        return checkRootMethod1() || checkRootMethod2() || checkRootMethod3()
    }

    private fun checkRootMethod1(): Boolean {
        // Buscar archivos típicos de root
        val rootFiles = arrayOf(
            "/system/app/Superuser.apk",
            "/system/xbin/su",
            "/system/bin/su",
            "/data/local/xbin/su",
            "/data/local/bin/su",
            "/system/sd/xbin/su",
            "/system/bin/failsafe/su",
            "/data/nativelib/libu.so"
        )
        
        for (file in rootFiles) {
            if (File(file).exists()) {
                Log.w(TAG, "Archivo de root detectado: $file")
                return true
            }
        }
        return false
    }

    private fun checkRootMethod2(): Boolean {
        // Intentar ejecutar comando su
        return try {
            val process = Runtime.getRuntime().exec("su")
            process.destroy()
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun checkRootMethod3(): Boolean {
        // Verificar propiedades del sistema
        val securityProperty = getSystemProperty("ro.secure")
        val debugProperty = getSystemProperty("ro.debuggable")
        
        return securityProperty == "0" || debugProperty == "1"
    }

    /**
     * Verifica si el app es debuggable.
     */
    private fun isDebuggable(): Boolean {
        return (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }

    /**
     * Verifica si se ejecuta en emulador.
     */
    private fun isEmulator(): Boolean {
        return Build.FINGERPRINT.startsWith("generic") ||
                Build.FINGERPRINT.startsWith("unknown") ||
                Build.MODEL.contains("google_sdk") ||
                Build.MODEL.contains("Emulator") ||
                Build.MODEL.contains("Android SDK") ||
                Build.MANUFACTURER.contains("Genymotion") ||
                (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
    }

    /**
     * Verifica aplicaciones peligrosas.
     */
    private fun isDangerousApp(): Boolean {
        val dangerousApps = arrayOf(
            "com.koushikdutta.superuser",
            "com.thirdparty.superuser",
            "eu.chainfire.supersu",
            "com.stericson.busybox",
            "com.noshufou.android.su"
        )
        
        val pm = context.packageManager
        for (app in dangerousApps) {
            try {
                pm.getApplicationInfo(app, 0)
                Log.w(TAG, "Aplicación peligrosa detectada: $app")
                return true
            } catch (e: Exception) {
                // App no instalada
            }
        }
        return false
    }

    /**
     * Verifica si Xposed está instalado.
     */
    private fun hasXposedInstalled(): Boolean {
        return try {
            val classLoader = context.classLoader
            classLoader.loadClass("de.robv.android.xposed.XposedBridge")
            Log.w(TAG, "Xposed Framework detectado")
            true
        } catch (e: ClassNotFoundException) {
            false
        }
    }

    /**
     * Busca aplicaciones sospechosas.
     */
    private fun hasSuspiciousApps(): Boolean {
        val suspiciousApps = arrayOf(
            "com.android.vending.billing.InAppBillingService.LOCK",
            "com.chelpus.lackypatch",
            "com.ramdroid.appquarantine"
        )
        
        val pm = context.packageManager
        for (app in suspiciousApps) {
            try {
                pm.getApplicationInfo(app, 0)
                Log.w(TAG, "Aplicación sospechosa detectada: $app")
                return true
            } catch (e: Exception) {
                // App no instalada
            }
        }
        return false
    }

    /**
     * Obtiene propiedades del sistema.
     */
    private fun getSystemProperty(propName: String): String {
        return try {
            val clazz = Class.forName("android.os.SystemProperties")
            val method = clazz.getMethod("get", String::class.java, String::class.java)
            method.invoke(null, propName, "") as String
        } catch (e: Exception) {
            ""
        }
    }
}
