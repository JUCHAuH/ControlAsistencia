package com.jucha.controlasistencia.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.jucha.controlasistencia.data.entity.Trabajador
import kotlinx.coroutines.flow.Flow

@Dao
interface TrabajadorDao {
    @Query("SELECT * FROM trabajador WHERE sucursalId = :sucursalId")
    fun getTrabajadoresBySucursal(sucursalId: Long): Flow<List<Trabajador>>

    @Query("SELECT * FROM trabajador WHERE sucursalId != :sucursalId ORDER BY nombreCompleto ASC")
    fun getTrabajadoresDeOtrasSucursales(sucursalId: Long): Flow<List<Trabajador>>

    @Query("SELECT * FROM trabajador ORDER BY nombreCompleto ASC")
    fun getAllTrabajadores(): Flow<List<Trabajador>>

    @Query("SELECT * FROM trabajador")
    suspend fun getAllTrabajadoresList(): List<Trabajador>

    @Query("SELECT * FROM trabajador WHERE id = :id")
    suspend fun getTrabajadorById(id: Long): Trabajador?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrabajador(trabajador: Trabajador): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrabajadores(trabajadores: List<Trabajador>)

    @Update
    suspend fun updateTrabajador(trabajador: Trabajador)

    @Delete
    suspend fun deleteTrabajador(trabajador: Trabajador)
}