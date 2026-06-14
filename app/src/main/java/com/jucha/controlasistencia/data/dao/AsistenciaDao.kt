package com.jucha.controlasistencia.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.jucha.controlasistencia.data.entity.Asistencia
import kotlinx.coroutines.flow.Flow

@Dao
interface AsistenciaDao {
    @Query("SELECT * FROM asistencia WHERE trabajadorId = :trabajadorId AND fecha = :fecha")
    suspend fun getAsistenciaByTrabajadorAndFecha(trabajadorId: Long, fecha: String): Asistencia?

    // Obtener TODAS las asistencias de un trabajador en una fecha (para múltiples turnos)
    @Query("SELECT * FROM asistencia WHERE trabajadorId = :trabajadorId AND fecha = :fecha ORDER BY horaEntrada DESC")
    suspend fun getAsistenciasByTrabajadorAndFecha(trabajadorId: Long, fecha: String): List<Asistencia>

    // Verificar si hay asistencia sin cerrar (estado EN_CURSO) - SIN FILTRAR POR FECHA para turnos nocturnos
    @Query("SELECT * FROM asistencia WHERE trabajadorId = :trabajadorId AND estado = 'EN_CURSO' ORDER BY fecha DESC, horaEntrada DESC LIMIT 1")
    suspend fun getAsistenciaEnCurso(trabajadorId: Long): Asistencia?

    // Obtener asistencia actual (EN_CURSO) o la última COMPLETA del día - como Flow reactivo
    @Query("SELECT * FROM asistencia WHERE trabajadorId = :trabajadorId AND (estado = 'EN_CURSO' OR fecha = :fecha) ORDER BY CASE WHEN estado = 'EN_CURSO' THEN 0 ELSE 1 END, fecha DESC, horaEntrada DESC LIMIT 1")
    fun getAsistenciaActualFlow(trabajadorId: Long, fecha: String): Flow<Asistencia?>
    
    // Verificar si hay asistencias completas en una fecha específica
    @Query("SELECT COUNT(*) > 0 FROM asistencia WHERE trabajadorId = :trabajadorId AND fecha = :fecha AND estado = 'COMPLETO'")
    suspend fun tieneAsistenciasCompletas(trabajadorId: Long, fecha: String): Boolean

    // Verificar si hay asistencias completas - como Flow reactivo
    @Query("SELECT COUNT(*) > 0 FROM asistencia WHERE trabajadorId = :trabajadorId AND fecha = :fecha AND estado = 'COMPLETO'")
    fun tieneAsistenciasCompletasFlow(trabajadorId: Long, fecha: String): Flow<Boolean>

    @Query("SELECT * FROM asistencia WHERE trabajadorId = :trabajadorId ORDER BY fecha DESC")
    fun getHistorialAsistencias(trabajadorId: Long): Flow<List<Asistencia>>

    @Query("SELECT DISTINCT t.sucursalId FROM asistencia a INNER JOIN trabajador t ON t.id = a.trabajadorId WHERE a.estado = 'EN_CURSO'")
    suspend fun getSucursalesConRegistrosAbiertos(): List<Long>

    @Query("SELECT COUNT(*) FROM asistencia a INNER JOIN trabajador t ON t.id = a.trabajadorId WHERE a.estado = 'EN_CURSO' AND t.sucursalId = :sucursalId")
    suspend fun countRegistrosAbiertosPorSucursal(sucursalId: Long): Int

    // Obtener todas las asistencias ordenadas por fecha descendente
    @Query("SELECT * FROM asistencia ORDER BY fecha DESC, horaEntrada DESC")
    fun getAllAsistencias(): Flow<List<Asistencia>>

    // Filtrar por rango de fechas
    @Query("SELECT * FROM asistencia WHERE fecha BETWEEN :fechaInicio AND :fechaFin ORDER BY fecha DESC, horaEntrada DESC")
    fun getAsistenciasByRangoFecha(fechaInicio: String, fechaFin: String): Flow<List<Asistencia>>

    // Filtrar por trabajador en rango de fechas
    @Query("SELECT * FROM asistencia WHERE trabajadorId = :trabajadorId AND fecha BETWEEN :fechaInicio AND :fechaFin ORDER BY fecha DESC, horaEntrada DESC")
    fun getAsistenciasByTrabajadorAndRangoFecha(trabajadorId: Long, fechaInicio: String, fechaFin: String): Flow<List<Asistencia>>

    // Filtrar por mes específico (formato: 2024-01)
    @Query("SELECT * FROM asistencia WHERE substr(fecha, 1, 7) = :yearMonth ORDER BY fecha DESC, horaEntrada DESC")
    fun getAsistenciasByMes(yearMonth: String): Flow<List<Asistencia>>

    // Filtrar por trabajador y mes específico
    @Query("SELECT * FROM asistencia WHERE trabajadorId = :trabajadorId AND substr(fecha, 1, 7) = :yearMonth ORDER BY fecha DESC, horaEntrada DESC")
    fun getAsistenciasByTrabajadorAndMes(trabajadorId: Long, yearMonth: String): Flow<List<Asistencia>>

    @Query("SELECT * FROM asistencia WHERE id = :id LIMIT 1")
    suspend fun getAsistenciaById(id: Long): Asistencia?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAsistenciaIgnore(asistencia: Asistencia): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAsistencia(asistencia: Asistencia): Long

    @Update
    suspend fun updateAsistencia(asistencia: Asistencia)
    
    @Query("DELETE FROM asistencia WHERE trabajadorId = :trabajadorId")
    suspend fun deleteByTrabajadorId(trabajadorId: Long)

    @Query("DELETE FROM asistencia WHERE id = :asistenciaId")
    suspend fun deleteById(asistenciaId: Long)
}