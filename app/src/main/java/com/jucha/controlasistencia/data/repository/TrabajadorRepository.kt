package com.jucha.controlasistencia.data.repository

import com.jucha.controlasistencia.data.dao.AsistenciaDao
import com.jucha.controlasistencia.data.dao.TrabajadorDao
import com.jucha.controlasistencia.data.entity.Trabajador
import com.jucha.controlasistencia.sync.FirebaseSyncManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TrabajadorRepository(
    private val trabajadorDao: TrabajadorDao,
    private val asistenciaDao: AsistenciaDao
) {
    private val firebaseSync = FirebaseSyncManager()

    fun getAllTrabajadores(): Flow<List<Trabajador>> {
        return trabajadorDao.getAllTrabajadores()
    }

    fun getTrabajadoresBySucursal(sucursalId: Long): Flow<List<Trabajador>> {
        return trabajadorDao.getTrabajadoresBySucursal(sucursalId)
    }

    fun getTrabajadoresDeOtrasSucursales(sucursalId: Long): Flow<List<Trabajador>> {
        // Deduplicar por nombre: si un trabajador existe en múltiples sucursales, solo mostrar una vez
        return trabajadorDao.getTrabajadoresDeOtrasSucursales(sucursalId)
            .map { trabajadores -> trabajadores.distinctBy { it.nombreCompleto } }
    }

    suspend fun getTrabajadorById(id: Long): Trabajador? {
        return trabajadorDao.getTrabajadorById(id)
    }

    suspend fun insert(trabajador: Trabajador) {
        val newId = trabajadorDao.insertTrabajador(trabajador)
        val trabajadorWithId = trabajador.copy(id = newId)
        firebaseSync.uploadTrabajador(trabajadorWithId)
    }

    suspend fun update(trabajador: Trabajador) {
        trabajadorDao.updateTrabajador(trabajador)
        firebaseSync.uploadTrabajador(trabajador)
    }

    suspend fun delete(trabajador: Trabajador) {
        // Primero eliminar todas las asistencias del trabajador
        asistenciaDao.deleteByTrabajadorId(trabajador.id)
        
        // Luego eliminar el trabajador
        trabajadorDao.deleteTrabajador(trabajador)
        firebaseSync.deleteTrabajador(trabajador.id)
    }

    /**
     * Copia una lista de trabajadores a una nueva sucursal.
     * Crea nuevos registros con el mismo nombreCompleto pero diferente sucursalId.
     */
    suspend fun copiarTrabajadoresASucursal(trabajadores: List<Trabajador>, nuevaSucursalId: Long) {
        trabajadores.forEach { trabajador ->
            val nuevoTrabajador = Trabajador(
                id = 0, // Room generará nuevo ID
                nombreCompleto = trabajador.nombreCompleto,
                sucursalId = nuevaSucursalId
            )
            
            val newId = trabajadorDao.insertTrabajador(nuevoTrabajador)
            val trabajadorConId = nuevoTrabajador.copy(id = newId)
            
            // Sincronizar con Firebase
            firebaseSync.uploadTrabajador(trabajadorConId)
        }
    }
}