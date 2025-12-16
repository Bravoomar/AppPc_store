package com.example.apppc_store.data.local.converters

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Conversores para serialización JSON en Room.
 * Las funciones inline se convierten a funciones públicas para evitar problemas con acceso a miembros privados.
 */
object JsonConverters {

    private val gson = Gson()

    /**
     * Convierte una lista de objetos a JSON.
     */
    fun <T> listToJson(list: List<T>?): String? {
        return list?.let { gson.toJson(it) }
    }

    /**
     * Convierte JSON a una lista de objetos.
     */
    fun <T> jsonToList(json: String?, clazz: Class<T>): List<T>? {
        return json?.let {
            try {
                gson.fromJson(it, TypeToken.getParameterized(List::class.java, clazz).type)
            } catch (e: Exception) {
                null
            }
        }
    }

    /**
     * Convierte un objeto a JSON.
     */
    fun <T> objectToJson(obj: T?): String? {
        return obj?.let { gson.toJson(it) }
    }

    /**
     * Convierte JSON a un objeto.
     */
    fun <T> jsonToObject(json: String?, clazz: Class<T>): T? {
        return json?.let {
            try {
                gson.fromJson(it, clazz)
            } catch (e: Exception) {
                null
            }
        }
    }
}
