package com.jucha.controlasistencia.data.repository

import com.jucha.controlasistencia.data.dao.AsistenciaDao
import com.jucha.controlasistencia.data.entity.Asistencia
import com.jucha.controlasistencia.sync.FirebaseSyncManager
import kotlinx.coroutines.flow.Flow

class AsistenciaRepository(private val asistenciaDao: AsistenciaDao) {
    private val firebaseSync = FirebaseSyncManager()
    
    suspend fun getAsistenciaByTrabajadorAndFecha(trabajadorId: Long, fecha: String): Asistencia? {
        return asistenciaDao.getAsistenciaByTrabajadorAndFecha(trabajadorId, fecha)
    }

    // Obtener TODAS las asistencias de un trabajador en una fecha (para múltiples turnos)
    suspend fun getAsistenciasByTrabajadorAndFecha(trabajadorId: Long, fecha: String): List<Asistencia> {
        return asistenciaDao.getAsistenciasByTrabajadorAndFecha(trabajadorId, fecha)
    }

    // Verificar si hay asistencia sin cerrar - SIN FILTRAR POR FECHA para turnos nocturnos
    suspend fun getAsistenciaEnCurso(trabajadorId: Long): Asistencia? {
        return asistenciaDao.getAsistenciaEnCurso(trabajadorId)
    }

    // Verificar si hay asistencias completas en una fecha
    suspend fun tieneAsistenciasCompletas(trabajadorId: Long, fecha: String): Boolean {
        return asistenciaDao.tieneAsistenciasCompletas(trabajadorId, fecha)
    }

    fun getHistorialAsistencias(trabajadorId: Long): Flow<List<Asistencia>> {
        return asistenciaDao.getHistorialAsistencias(trabajadorId)
    }

    // Obtener todas las asistencias
    fun getAllAsistencias(): Flow<List<Asistencia>> {
        return asistenciaDao.getAllAsistencias()
    }

    // Filtrar por rango de fechas
    fun getAsistenciasByRangoFecha(fechaInicio: String, fechaFin: String): Flow<List<Asistencia>> {
        return asistenciaDao.getAsistenciasByRangoFecha(fechaInicio, fechaFin)
    }

    // Filtrar por trabajador en rango de fechas
    fun getAsistenciasByTrabajadorAndRangoFecha(trabajadorId: Long, fechaInicio: String, fechaFin: String): Flow<List<Asistencia>> {
        return asistenciaDao.getAsistenciasByTrabajadorAndRangoFecha(trabajadorId, fechaInicio, fechaFin)
    }

    // Filtrar por mes específico
    fun getAsistenciasByMes(yearMonth: String): Flow<List<Asistencia>> {
        return asistenciaDao.getAsistenciasByMes(yearMonth)
    }

    // Filtrar por trabajador y mes específico
    fun getAsistenciasByTrabajadorAndMes(trabajadorId: Long, yearMonth: String): Flow<List<Asistencia>> {
        return asistenciaDao.getAsistenciasByTrabajadorAndMes(trabajadorId, yearMonth)
    }

    suspend fun insert(asistencia: Asistencia) {
        val newId = asistenciaDao.insertAsistencia(asistencia)
        val asistenciaWithId = asistencia.copy(id = newId)
        firebaseSync.uploadAsistencia(asistenciaWithId)
    }

    suspend fun update(asistencia: Asistencia) {
        asistenciaDao.updateAsistencia(asistencia)
        firebaseSync.uploadAsistencia(asistencia)
    }
}