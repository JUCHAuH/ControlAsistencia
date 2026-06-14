package com.jucha.controlasistencia.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jucha.controlasistencia.data.database.AppDatabase
import com.jucha.controlasistencia.data.entity.Encargado
import com.jucha.controlasistencia.data.repository.EncargadoRepository
import com.jucha.controlasistencia.utils.PasswordUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LoginViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: EncargadoRepository

    init {
        val db = AppDatabase.getDatabase(application)
        repository = EncargadoRepository(db.encargadoDao(), db.encargadoSucursalDao())
    }

    suspend fun ensureDefaultAdmin(): Encargado {
        return withContext(Dispatchers.IO) {
            val existing = repository.getByUsername("admin")
            if (existing != null) return@withContext existing
            val admin = Encargado(
                username = "admin",
                nombreCompleto = "Administrador",
                passwordHash = PasswordUtils.sha256("admin123"),
                rol = "ADMIN",
                activo = true
            )
            val id = repository.insert(admin)
            admin.copy(id = id)
        }
    }

    suspend fun login(username: String, password: String): Encargado? {
        return withContext(Dispatchers.IO) {
            val user = repository.getByUsername(username) ?: return@withContext null
            if (!user.activo) return@withContext null
            val hash = PasswordUtils.sha256(password)
            if (hash == user.passwordHash) user else null
        }
    }
}
