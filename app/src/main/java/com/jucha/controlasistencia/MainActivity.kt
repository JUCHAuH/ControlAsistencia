package com.jucha.controlasistencia

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.core.content.ContextCompat
import com.jucha.controlasistencia.iu.login.LoginActivity
import com.jucha.controlasistencia.iu.sucursal.DashboardActivity
import com.jucha.controlasistencia.iu.sucursal.SucursalListActivity
import com.jucha.controlasistencia.utils.SessionManager

class MainActivity : ComponentActivity() {
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        continuarFlujoInicio()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        solicitarPermisoNotificacionesSiAplica()
    }

    private fun solicitarPermisoNotificacionesSiAplica() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (!hasPermission) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }

        continuarFlujoInicio()
    }

    private fun continuarFlujoInicio() {
        try {
            val sessionManager = SessionManager(this)
            
            // Redirigir según estado de sesión
            val nextActivity = when {
                !sessionManager.isLoggedIn() -> LoginActivity::class.java
                !sessionManager.haySucursalActiva() -> SucursalListActivity::class.java
                else -> DashboardActivity::class.java
            }
            
            startActivity(Intent(this, nextActivity))
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "Error al iniciar: ${e.message}", e)
            // En caso de error, ir al login
            startActivity(Intent(this, LoginActivity::class.java))
        }
        finish()
    }
}