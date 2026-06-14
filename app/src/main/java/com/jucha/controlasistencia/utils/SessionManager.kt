package com.jucha.controlasistencia.utils

import android.content.Context
import android.content.SharedPreferences

/**
 * Gestiona la sesión del usuario y mantiene la sucursal activa
 * durante toda la sesión de trabajo
 */
class SessionManager(context: Context) {
    
    private val prefs: SharedPreferences = context.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    companion object {
        private const val PREFS_NAME = "ControlAsistenciaSession"
        private const val KEY_SUCURSAL_ID = "sucursal_id"
        private const val KEY_SUCURSAL_NOMBRE = "sucursal_nombre"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_ROLE = "user_role"
        private const val KEY_ENCARGADO_ID = "encargado_id"
    }

    /**
     * Guarda la sucursal activa en la sesión
     */
    fun setSucursalActiva(sucursalId: Long, sucursalNombre: String) {
        prefs.edit().apply {
            putLong(KEY_SUCURSAL_ID, sucursalId)
            putString(KEY_SUCURSAL_NOMBRE, sucursalNombre)
            apply()
        }
    }

    /**
     * Obtiene el ID de la sucursal activa
     * Retorna -1 si no hay sucursal seleccionada
     */
    fun getSucursalActivaId(): Long {
        return prefs.getLong(KEY_SUCURSAL_ID, -1)
    }

    /**
     * Obtiene el nombre de la sucursal activa
     */
    fun getSucursalActivaNombre(): String {
        return prefs.getString(KEY_SUCURSAL_NOMBRE, "") ?: ""
    }

    /**
     * Verifica si hay una sucursal seleccionada
     */
    fun haySucursalActiva(): Boolean {
        return getSucursalActivaId() != -1L
    }

    /**
     * Limpia la sucursal activa (al cerrar sesión o cambiar)
     */
    fun clearSucursalActiva() {
        prefs.edit().apply {
            remove(KEY_SUCURSAL_ID)
            remove(KEY_SUCURSAL_NOMBRE)
            apply()
        }
    }

    /**
     * Guarda el estado de login
     */
    fun setLoggedIn(isLoggedIn: Boolean, userName: String = "", role: String = "", encargadoId: Long = -1L) {
        prefs.edit().apply {
            putBoolean(KEY_IS_LOGGED_IN, isLoggedIn)
            putString(KEY_USER_NAME, userName)
            putString(KEY_USER_ROLE, role)
            putLong(KEY_ENCARGADO_ID, encargadoId)
            apply()
        }
    }

    /**
     * Verifica si el usuario está logueado
     */
    fun isLoggedIn(): Boolean {
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false)
    }

    /**
     * Obtiene el nombre del usuario logueado
     */
    fun getUserName(): String {
        return prefs.getString(KEY_USER_NAME, "") ?: ""
    }

    fun getUserRole(): String {
        return prefs.getString(KEY_USER_ROLE, "") ?: ""
    }

    fun getEncargadoId(): Long {
        return prefs.getLong(KEY_ENCARGADO_ID, -1L)
    }

    /**
     * Cierra la sesión completamente
     */
    fun logout() {
        prefs.edit().clear().apply()
    }
}
