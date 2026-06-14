package com.jucha.controlasistencia.data.dao

import androidx.room.*
import com.jucha.controlasistencia.data.entity.EncargadoSucursal
import kotlinx.coroutines.flow.Flow

@Dao
interface EncargadoSucursalDao {
    @Query("SELECT * FROM encargado_sucursal WHERE encargadoId = :encargadoId")
    fun getByEncargado(encargadoId: Long): Flow<List<EncargadoSucursal>>

    @Query("SELECT sucursalId FROM encargado_sucursal WHERE encargadoId = :encargadoId")
    suspend fun getSucursalIdsForEncargado(encargadoId: Long): List<Long>

    @Query("DELETE FROM encargado_sucursal WHERE encargadoId = :encargadoId")
    suspend fun deleteByEncargado(encargadoId: Long)

    @Query("DELETE FROM encargado_sucursal WHERE encargadoId = :encargadoId AND sucursalId = :sucursalId")
    suspend fun deleteByEncargadoAndSucursal(encargadoId: Long, sucursalId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(vararg relaciones: EncargadoSucursal): List<Long>
}
