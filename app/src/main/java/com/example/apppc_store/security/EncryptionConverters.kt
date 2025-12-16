package com.example.apppc_store.security

import androidx.room.TypeConverter

/**
 * Conversores de Room para tipos complejos.
 * NOTA: La encriptación a nivel de campo se comenta porque SQLCipher ya encripta la BD.
 * Para casos específicos donde necesites encriptar un campo individual, usa EncryptionManager manualmente.
 */
object EncryptionConverters {

    // Los conversores a nivel de campo se desactivan para evitar conflictos con SQLCipher
    // La base de datos completa está protegida por SQLCipher en DatabaseModule
}
