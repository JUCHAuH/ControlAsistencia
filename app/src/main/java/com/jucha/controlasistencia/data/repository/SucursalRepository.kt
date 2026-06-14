package com.jucha.controlasistencia.data.repository

import com.jucha.controlasistencia.data.dao.SucursalDao
import com.jucha.controlasistencia.data.entity.Sucursal
import com.jucha.controlasistencia.sync.FirebaseSyncManager
import kotlinx.coroutines.flow.Flow

class SucursalRepository(private val sucursalDao: SucursalDao) {
    private val firebaseSync = FirebaseSyncManager()
    val allSucursales: Flow<List<Sucursal>> = sucursalDao.getAllSucursales()

    fun getSucursalesByEncargado(encargadoId: Long): Flow<List<Sucursal>> = sucursalDao.getSucursalesByEncargado(encargadoId)

    suspend fun getSucursalesByEncargadoSync(encargadoId: Long): List<Sucursal> = sucursalDao.getSucursalesByEncargadoSync(encargadoId)

    suspend fun getSucursalById(id: Long): Sucursal? {
        return sucursalDao.getSucursalById(id)
    }

    suspend fun insert(sucursal: Sucursal) {
        val newId = sucursalDao.insertSucursal(sucursal)
        val sucursalWithId = sucursal.copy(id = newId)
        firebaseSync.uploadSucursal(sucursalWithId)
    }

    suspend fun update(sucursal: Sucursal) {
        sucursalDao.updateSucursal(sucursal)
        firebaseSync.uploadSucursal(sucursal)
    }

    suspend fun delete(sucursal: Sucursal) {
        sucursalDao.deleteSucursal(sucursal)
        firebaseSync.deleteSucursal(sucursal.id)
    }
}