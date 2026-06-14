package com.jucha.controlasistencia.data.dao

import androidx.room.*
import com.jucha.controlasistencia.data.entity.Encargado
import kotlinx.coroutines.flow.Flow

@Dao
interface EncargadoDao {
    @Query("SELECT * FROM encargado ORDER BY nombreCompleto")
    fun getAll(): Flow<List<Encargado>>

    @Query("SELECT * FROM encargado WHERE id = :id")
    suspend fun getById(id: Long): Encargado?

    @Query("SELECT * FROM encargado WHERE username = :username LIMIT 1")
    suspend fun getByUsername(username: String): Encargado?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(encargado: Encargado): Long

    @Update
    suspend fun update(encargado: Encargado)

    @Delete
    suspend fun delete(encargado: Encargado)
}
