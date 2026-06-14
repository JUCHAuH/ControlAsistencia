package com.jucha.controlasistencia.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.jucha.controlasistencia.data.database.AppDatabase
import com.jucha.controlasistencia.data.entity.Sucursal
import com.jucha.controlasistencia.data.repository.SucursalRepository
import kotlinx.coroutines.launch

class SucursalViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: SucursalRepository
    val allSucursales: LiveData<List<Sucursal>>

    init {
        val sucursalDao = AppDatabase.getDatabase(application).sucursalDao()
        repository = SucursalRepository(sucursalDao)
        allSucursales = repository.allSucursales.asLiveData()
    }

    fun getSucursalesByEncargado(encargadoId: Long): LiveData<List<Sucursal>> {
        return repository.getSucursalesByEncargado(encargadoId).asLiveData()
    }

    suspend fun getSucursalesByEncargadoSync(encargadoId: Long): List<Sucursal> {
        return repository.getSucursalesByEncargadoSync(encargadoId)
    }

    fun insert(sucursal: Sucursal) = viewModelScope.launch {
        repository.insert(sucursal)
    }

    fun update(sucursal: Sucursal) = viewModelScope.launch {
        repository.update(sucursal)
    }

    fun delete(sucursal: Sucursal) = viewModelScope.launch {
        repository.delete(sucursal)
    }

    suspend fun getSucursalById(id: Long): Sucursal? {
        return repository.getSucursalById(id)
    }
}
