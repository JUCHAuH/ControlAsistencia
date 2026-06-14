package com.jucha.controlasistencia.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import com.jucha.controlasistencia.data.database.AppDatabase
import com.jucha.controlasistencia.data.entity.Encargado
import com.jucha.controlasistencia.data.entity.Sucursal
import com.jucha.controlasistencia.data.repository.EncargadoRepository
import com.jucha.controlasistencia.data.repository.SucursalRepository
import com.jucha.controlasistencia.utils.PasswordUtils
import kotlinx.coroutines.launch

class EncargadoAdminViewModel(application: Application) : AndroidViewModel(application) {
    private val encargadoRepo: EncargadoRepository
    private val sucursalRepo: SucursalRepository

    val encargados: LiveData<List<Encargado>>
    val sucursales: LiveData<List<Sucursal>>

    init {
        val db = AppDatabase.getDatabase(application)
        encargadoRepo = EncargadoRepository(db.encargadoDao(), db.encargadoSucursalDao())
        sucursalRepo = SucursalRepository(db.sucursalDao())
        encargados = encargadoRepo.getAllEncargados().asLiveData()
        sucursales = sucursalRepo.allSucursales.asLiveData()
    }

    fun crearEncargado(username: String, nombre: String, password: String, rol: String) = viewModelScope.launch {
        val nuevo = Encargado(
            username = username,
            nombreCompleto = nombre,
            passwordHash = PasswordUtils.sha256(password),
            rol = rol,
            activo = true
        )
        encargadoRepo.insert(nuevo)
    }

    fun asignarSucursales(encargadoId: Long, sucursalIds: List<Long>) = viewModelScope.launch {
        encargadoRepo.reemplazarAsignaciones(encargadoId, sucursalIds)
    }

    suspend fun getSucursalIdsForEncargado(encargadoId: Long): List<Long> {
        return encargadoRepo.getSucursalIdsForEncargado(encargadoId)
    }

    suspend fun getSucursalesForEncargado(encargadoId: Long): List<Sucursal> {
        val ids = encargadoRepo.getSucursalIdsForEncargado(encargadoId)
        return sucursalRepo.allSucursales.asLiveData().value?.filter { ids.contains(it.id) } ?: emptyList()
    }

    fun eliminarEncargado(encargado: Encargado) = viewModelScope.launch {
        encargadoRepo.delete(encargado)
    }

    fun cambiarEstadoCuenta(encargado: Encargado, activo: Boolean) = viewModelScope.launch {
        encargadoRepo.update(encargado.copy(activo = activo))
    }
}
