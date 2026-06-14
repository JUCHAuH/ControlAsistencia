package com.jucha.controlasistencia.data.repository

import com.jucha.controlasistencia.data.dao.EncargadoDao
import com.jucha.controlasistencia.data.dao.EncargadoSucursalDao
import com.jucha.controlasistencia.data.entity.Encargado
import com.jucha.controlasistencia.data.entity.EncargadoSucursal
import com.jucha.controlasistencia.sync.FirebaseSyncManager
import kotlinx.coroutines.flow.Flow

class EncargadoRepository(
    private val encargadoDao: EncargadoDao,
    private val encargadoSucursalDao: EncargadoSucursalDao
) {
    private val firebaseSync = FirebaseSyncManager()
    
    fun getAllEncargados(): Flow<List<Encargado>> = encargadoDao.getAll()

    suspend fun getByUsername(username: String): Encargado? = encargadoDao.getByUsername(username)

    suspend fun insert(encargado: Encargado): Long {
        val id = encargadoDao.insert(encargado)
        firebaseSync.uploadEncargado(encargado.copy(id = id))
        return id
    }

    suspend fun update(encargado: Encargado) {
        encargadoDao.update(encargado)
        firebaseSync.uploadEncargado(encargado)
    }

    suspend fun delete(encargado: Encargado) {
        encargadoDao.delete(encargado)
        firebaseSync.deleteEncargado(encargado.id)
    }

    fun getAsignaciones(encargadoId: Long): Flow<List<EncargadoSucursal>> = encargadoSucursalDao.getByEncargado(encargadoId)

    suspend fun reemplazarAsignaciones(encargadoId: Long, sucursalIds: List<Long>) {
        encargadoSucursalDao.deleteByEncargado(encargadoId)
        firebaseSync.deleteEncargadoSucursalesByEncargado(encargadoId)
        
        if (sucursalIds.isNotEmpty()) {
            val relaciones = sucursalIds.map { EncargadoSucursal(encargadoId = encargadoId, sucursalId = it) }
            encargadoSucursalDao.insertAll(*relaciones.toTypedArray())
            relaciones.forEach { relacion ->
                firebaseSync.uploadEncargadoSucursal(relacion)
            }
        }
    }

    suspend fun getSucursalIdsForEncargado(encargadoId: Long): List<Long> {
        return encargadoSucursalDao.getSucursalIdsForEncargado(encargadoId)
    }
}
