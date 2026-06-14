package com.jucha.controlasistencia.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.jucha.controlasistencia.data.dao.AsistenciaDao
import com.jucha.controlasistencia.data.dao.EncargadoDao
import com.jucha.controlasistencia.data.dao.EncargadoSucursalDao
import com.jucha.controlasistencia.data.dao.SucursalDao
import com.jucha.controlasistencia.data.dao.TrabajadorDao
import com.jucha.controlasistencia.data.entity.Asistencia
import com.jucha.controlasistencia.data.entity.Encargado
import com.jucha.controlasistencia.data.entity.EncargadoSucursal
import com.jucha.controlasistencia.data.entity.Sucursal
import com.jucha.controlasistencia.data.entity.Trabajador

@Database(
    entities = [Sucursal::class, Trabajador::class, Asistencia::class, Encargado::class, EncargadoSucursal::class],
    version = 10,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sucursalDao(): SucursalDao
    abstract fun trabajadorDao(): TrabajadorDao
    abstract fun asistenciaDao(): AsistenciaDao
    abstract fun encargadoDao(): EncargadoDao
    abstract fun encargadoSucursalDao(): EncargadoSucursalDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "control_asistencia_database"
                )
                // Firebase es la fuente de verdad: si el esquema cambia y no hay migración,
                // Room se vacía y se repopula desde Firestore al iniciar la app.
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}