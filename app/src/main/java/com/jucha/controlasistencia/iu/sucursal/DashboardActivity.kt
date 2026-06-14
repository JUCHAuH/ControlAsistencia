package com.jucha.controlasistencia.iu.sucursal

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jucha.controlasistencia.iu.asistencia.AsistenciaActivity
import com.jucha.controlasistencia.iu.encargado.EncargadoAdminActivity
import com.jucha.controlasistencia.iu.historial.HistorialActivity
import com.jucha.controlasistencia.ui.theme.ControlAsistenciaTheme
import com.jucha.controlasistencia.utils.SessionManager
import java.text.SimpleDateFormat
import java.util.*

class DashboardActivity : ComponentActivity() {
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sessionManager = SessionManager(this)

        // Manejar botón atrás del sistema
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Volver a selección de proyecto
                sessionManager.clearSucursalActiva()
                val intent = Intent(this@DashboardActivity, SucursalListActivity::class.java)
                startActivity(intent)
                finish()
            }
        })

        // Verificar que haya proyecto activo
        if (!sessionManager.haySucursalActiva()) {
            val intent = Intent(this, SucursalListActivity::class.java)
            startActivity(intent)
            finish()
            return
        }

        setContent {
            ControlAsistenciaTheme {
                val userRole = sessionManager.getUserRole()
                DashboardScreen(
                    sucursalNombre = sessionManager.getSucursalActivaNombre(),
                    isAdmin = userRole == "ADMIN",
                    onTrabajadoresClick = {
                        val intent = Intent(this, com.jucha.controlasistencia.iu.trabajador.TrabajadorListActivity::class.java)
                        startActivity(intent)
                    },
                    onAsistenciaClick = {
                        val intent = Intent(this, AsistenciaActivity::class.java)
                        startActivity(intent)
                    },
                    onHistorialClick = {
                        val intent = Intent(this, HistorialActivity::class.java)
                        startActivity(intent)
                    },
                    onEncargadosClick = {
                        val intent = Intent(this, EncargadoAdminActivity::class.java)
                        startActivity(intent)
                    },
                    onCambiarSucursal = {
                        sessionManager.clearSucursalActiva()
                        val intent = Intent(this, SucursalListActivity::class.java)
                        startActivity(intent)
                        finish()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    sucursalNombre: String,
    isAdmin: Boolean,
    onTrabajadoresClick: () -> Unit,
    onAsistenciaClick: () -> Unit,
    onHistorialClick: () -> Unit,
    onEncargadosClick: () -> Unit,
    onCambiarSucursal: () -> Unit
) {
    var showMenuDialog by remember { mutableStateOf(false) }
    
    // Obtener fecha actual
    val fechaActual = remember {
        val sdf = SimpleDateFormat("EEEE, dd 'de' MMMM 'de' yyyy", Locale("es", "ES"))
        sdf.format(Date()).replaceFirstChar { it.uppercase() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Control de Asistencia") },
                actions = {
                    IconButton(onClick = { showMenuDialog = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Menú")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Información del proyecto
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.Business,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = sucursalNombre,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = fechaActual,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Botones principales
            
            // Botón de Registrar Asistencia (visible para todos)
            DashboardButton(
                icon = Icons.Default.AccessTime,
                title = "Registrar Asistencia",
                description = "Marcar entrada y salida de trabajadores",
                onClick = onAsistenciaClick,
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )

            // Botones solo para ADMIN
            if (isAdmin) {
                Spacer(modifier = Modifier.height(16.dp))
                
                DashboardButton(
                    icon = Icons.Default.People,
                    title = "Trabajadores",
                    description = "Añadir, editar o eliminar trabajadores",
                    onClick = onTrabajadoresClick
                )

                Spacer(modifier = Modifier.height(16.dp))

                DashboardButton(
                    icon = Icons.Default.History,
                    title = "Exportar Planilla",
                    description = "Generar planilla de pago quincenal",
                    onClick = onHistorialClick,
                    enabled = true
                )

                Spacer(modifier = Modifier.height(16.dp))

                DashboardButton(
                    icon = Icons.Default.AdminPanelSettings,
                    title = "Encargados",
                    description = "Añadir y asignar encargados",
                    onClick = onEncargadosClick,
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                )
            }
        }

        // Diálogo de menú
        if (showMenuDialog) {
            AlertDialog(
                onDismissRequest = { showMenuDialog = false },
                title = { Text("Opciones") },
                text = {
                    Column {
                        TextButton(
                            onClick = {
                                showMenuDialog = false
                                onCambiarSucursal()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Cambiar de proyecto")
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showMenuDialog = false }) {
                        Text("Cerrar")
                    }
                }
            )
        }
    }
}

@Composable
fun DashboardButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    containerColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.surface
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp),
        onClick = onClick,
        enabled = enabled,
        colors = CardDefaults.cardColors(
            containerColor = if (enabled) containerColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (enabled) description else "Próximamente",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                )
            }
            if (enabled) {
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}