package com.jucha.controlasistencia.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.asLiveData
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import com.jucha.controlasistencia.data.database.AppDatabase
import com.jucha.controlasistencia.data.entity.Asistencia
import com.jucha.controlasistencia.data.repository.AsistenciaRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AsistenciaViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: AsistenciaRepository
    private val asistenciaDao = AppDatabase.getDatabase(application).asistenciaDao()
    private val _trabajadorId = MutableLiveData<Long>()

    // Historial de asistencias del trabajador seleccionado
    val historialAsistencias: LiveData<List<Asistencia>> = _trabajadorId.switchMap { trabajadorId ->
        repository.getHistorialAsistencias(trabajadorId).asLiveData()
    }

    init {
        repository = AsistenciaRepository(asistenciaDao)
    }

    fun setTrabajadorId(id: Long) {
        _trabajadorId.value = id
    }

    /**
     * Obtiene un Flow reactivo de la asistencia actual de un trabajador
     * Se actualiza automáticamente cuando cambian los datos en Room
     */
    fun getAsistenciaActualFlow(trabajadorId: Long): Flow<Asistencia?> {
        val fechaActual = obtenerFechaActual()
        return asistenciaDao.getAsistenciaActualFlow(trabajadorId, fechaActual)
    }

    /**
     * Obtiene un Flow reactivo de si hay asistencias completas hoy
     */
    fun tieneAsistenciasCompletasFlow(trabajadorId: Long): Flow<Boolean> {
        val fechaActual = obtenerFechaActual()
        return asistenciaDao.tieneAsistenciasCompletasFlow(trabajadorId, fechaActual)
    }

    /**
     * Registra la entrada de un trabajador con hora específica
     * Permite múltiples turnos en el mismo día
     */
    fun marcarEntradaConHora(trabajadorId: Long, hora: String) = viewModelScope.launch {
        val fechaActual = obtenerFechaActual()

        val nuevaAsistencia = Asistencia(
            trabajadorId = trabajadorId,
            fecha = fechaActual,
            horaEntrada = hora,
            fechaSalida = null,
            horaSalida = null,
            estado = "EN_CURSO"
        )
        repository.insert(nuevaAsistencia)
    }

    /**
     * Registra la salida de un trabajador con hora específica
     * Actualiza el registro EN_CURSO más reciente (sin filtrar por fecha para turnos nocturnos)
     */
    fun marcarSalidaConHora(trabajadorId: Long, hora: String) = viewModelScope.launch {
        val fechaActual = obtenerFechaActual()

        val asistencia = repository.getAsistenciaEnCurso(trabajadorId)
        
        asistencia?.let {
            val asistenciaActualizada = it.copy(
                fechaSalida = fechaActual,
                horaSalida = hora,
                estado = "COMPLETO"
            )
            repository.update(asistenciaActualizada)
        }
    }

    /**
     * Registra la entrada de un trabajador
     */
    fun marcarEntrada(trabajadorId: Long) = viewModelScope.launch {
        val fechaActual = obtenerFechaActual()
        val horaActual = obtenerHoraActual()

        val nuevaAsistencia = Asistencia(
            trabajadorId = trabajadorId,
            fecha = fechaActual,
            horaEntrada = horaActual,
            fechaSalida = null,
            horaSalida = null,
            estado = "EN_CURSO"
        )
        repository.insert(nuevaAsistencia)
    }

    /**
     * Registra la salida de un trabajador
     */
    fun marcarSalida(trabajadorId: Long) = viewModelScope.launch {
        val fechaActual = obtenerFechaActual()
        val horaActual = obtenerHoraActual()

        val asistencia = repository.getAsistenciaEnCurso(trabajadorId)
        
        asistencia?.let {
            val asistenciaActualizada = it.copy(
                fechaSalida = fechaActual,
                horaSalida = horaActual,
                estado = "COMPLETO"
            )
            repository.update(asistenciaActualizada)
        }
    }

    /**
     * Obtiene la asistencia EN_CURSO del trabajador 
     * O la última asistencia del día si no hay EN_CURSO
     */
    suspend fun getAsistenciaHoy(trabajadorId: Long): Asistencia? {
        val enCurso = repository.getAsistenciaEnCurso(trabajadorId)
        if (enCurso != null) {
            return enCurso
        }
        
        val fechaActual = obtenerFechaActual()
        return repository.getAsistenciaByTrabajadorAndFecha(trabajadorId, fechaActual)
    }

    /**
     * Verifica si hay asistencias completas hoy
     */
    suspend fun tieneAsistenciasCompletasHoy(trabajadorId: Long): Boolean {
        val fechaActual = obtenerFechaActual()
        return repository.tieneAsistenciasCompletas(trabajadorId, fechaActual)
    }

    private fun obtenerFechaActual(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return sdf.format(Date())
    }

    private fun obtenerHoraActual(): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        return sdf.format(Date())
    }
}
