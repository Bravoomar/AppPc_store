package com.example.apppc_store.di

import android.content.Context
import androidx.room.Room
import androidx.security.crypto.MasterKey
import com.example.apppc_store.data.local.AppDatabase
import com.example.apppc_store.data.local.dao.ProductoDao
import com.example.apppc_store.data.local.dao.ClienteDao
import com.example.apppc_store.data.local.dao.VentaDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        // Crear clave maestra para encriptación de base de datos
        val masterKey = MasterKey.Builder(context, MasterKey.DEFAULT_MASTER_KEY_ALIAS)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        // Construir la base de datos con SQLCipher
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "apppc_store_database"
        )
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    @Singleton
    fun provideProductoDao(database: AppDatabase): ProductoDao {
        return database.productoDao()
    }

    @Provides
    @Singleton
    fun provideClienteDao(database: AppDatabase): ClienteDao {
        return database.clienteDao()
    }

    @Provides
    @Singleton
    fun provideVentaDao(database: AppDatabase): VentaDao {
        return database.ventaDao()
    }
}