package com.jucha.controlasistencia.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.jucha.controlasistencia.data.entity.Sucursal
import kotlinx.coroutines.flow.Flow

@Dao
interface SucursalDao {
    @Query("SELECT * FROM sucursal")
    fun getAllSucursales(): Flow<List<Sucursal>>

    @Query("SELECT * FROM sucursal")
    suspend fun getAllSucursalesList(): List<Sucursal>

    @Query("SELECT s.* FROM sucursal s INNER JOIN encargado_sucursal es ON s.id = es.sucursalId WHERE es.encargadoId = :encargadoId")
    fun getSucursalesByEncargado(encargadoId: Long): Flow<List<Sucursal>>

    @Query("SELECT s.* FROM sucursal s INNER JOIN encargado_sucursal es ON s.id = es.sucursalId WHERE es.encargadoId = :encargadoId")
    suspend fun getSucursalesByEncargadoSync(encargadoId: Long): List<Sucursal>

    @Query("SELECT * FROM sucursal WHERE id = :id")
    suspend fun getSucursalById(id: Long): Sucursal?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSucursal(sucursal: Sucursal): Long

    @Update
    suspend fun updateSucursal(sucursal: Sucursal)

    @Delete
    suspend fun deleteSucursal(sucursal: Sucursal)
}