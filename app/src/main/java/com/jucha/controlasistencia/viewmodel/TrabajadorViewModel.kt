package com.jucha.controlasistencia.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.asLiveData
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import com.jucha.controlasistencia.data.database.AppDatabase
import com.jucha.controlasistencia.data.entity.Trabajador
import com.jucha.controlasistencia.data.repository.TrabajadorRepository
import kotlinx.coroutines.launch

class TrabajadorViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: TrabajadorRepository
    private val _sucursalId = MutableLiveData<Long>()

    // Lista de trabajadores que cambia automáticamente cuando cambia la sucursal
    val trabajadores: LiveData<List<Trabajador>> = _sucursalId.switchMap { sucursalId ->
        repository.getTrabajadoresBySucursal(sucursalId).asLiveData()
    }

    // Lista de trabajadores de otras sucursales
    val trabajadoresDeOtrasSucursales: LiveData<List<Trabajador>> = _sucursalId.switchMap { sucursalId ->
        repository.getTrabajadoresDeOtrasSucursales(sucursalId).asLiveData()
    }

    init {
        val database = AppDatabase.getDatabase(application)
        repository = TrabajadorRepository(
            database.trabajadorDao(),
            database.asistenciaDao()
        )
    }

    fun setSucursalId(id: Long) {
        _sucursalId.value = id
    }

    fun cargarTrabajadoresPorSucursal(sucursalId: Long) {
        setSucursalId(sucursalId)
    }

    fun insert(trabajador: Trabajador) = viewModelScope.launch {
        repository.insert(trabajador)
    }

    fun update(trabajador: Trabajador) = viewModelScope.launch {
        repository.update(trabajador)
    }

    fun delete(trabajador: Trabajador) = viewModelScope.launch {
        repository.delete(trabajador)
    }

    suspend fun getTrabajadorById(id: Long): Trabajador? {
        return repository.getTrabajadorById(id)
    }

    fun copiarTrabajadoresASucursal(trabajadores: List<Trabajador>, sucursalId: Long) = viewModelScope.launch {
        repository.copiarTrabajadoresASucursal(trabajadores, sucursalId)
    }
}
