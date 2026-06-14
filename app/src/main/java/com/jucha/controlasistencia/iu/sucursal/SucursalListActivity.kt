package com.jucha.controlasistencia.iu.sucursal

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jucha.controlasistencia.data.entity.Sucursal
import com.jucha.controlasistencia.iu.login.LoginActivity
import com.jucha.controlasistencia.ui.theme.ControlAsistenciaTheme
import com.jucha.controlasistencia.utils.SessionManager
import com.jucha.controlasistencia.viewmodel.SucursalViewModel

class SucursalListActivity : ComponentActivity() {
    private val viewModel: SucursalViewModel by viewModels()
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sessionManager = SessionManager(this)
        
        // Los listeners de Firestore ya se inician en MyApplication (singleton)
        
        setContent {
            ControlAsistenciaTheme {
                val encargadoId = sessionManager.getEncargadoId()
                val userRole = sessionManager.getUserRole()
                
                // Si es ADMIN, ve todas las sucursales. Si es ENCARGADO, solo las asignadas
                val sucursales = if (userRole == "ADMIN" || encargadoId == -1L) {
                    viewModel.allSucursales.observeAsState(emptyList())
                } else {
                    viewModel.getSucursalesByEncargado(encargadoId).observeAsState(emptyList())
                }
                
                SucursalListScreen(
                    sucursales = sucursales.value,
                    userRole = userRole,
                    onSucursalSelected = { sucursal ->
                        // Guardar sucursal activa
                        sessionManager.setSucursalActiva(sucursal.id, sucursal.nombre)
                        
                        // Ir al Dashboard
                        val intent = Intent(this, DashboardActivity::class.java)
                        startActivity(intent)
                        finish()
                    },
                    onAddSucursal = {
                        val intent = Intent(this, SucursalFormActivity::class.java)
                        startActivity(intent)
                    },
                    onEditSucursal = { sucursal ->
                        val intent = Intent(this, SucursalFormActivity::class.java).apply {
                            putExtra("SUCURSAL_ID", sucursal.id)
                            putExtra("SUCURSAL_NOMBRE", sucursal.nombre)
                        }
                        startActivity(intent)
                    },
                    onDeleteSucursal = { sucursal ->
                        viewModel.delete(sucursal)
                    },
                    onLogout = {
                        sessionManager.logout()
                        val intent = Intent(this, LoginActivity::class.java)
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
fun SucursalListScreen(
    sucursales: List<Sucursal>,
    userRole: String,
    onSucursalSelected: (Sucursal) -> Unit,
    onAddSucursal: () -> Unit,
    onEditSucursal: (Sucursal) -> Unit,
    onDeleteSucursal: (Sucursal) -> Unit,
    onLogout: () -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    var sucursalToDelete by remember { mutableStateOf<Sucursal?>(null) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Proyectos") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                actions = {
                    IconButton(onClick = { showLogoutDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Logout,
                            contentDescription = "Cerrar Sesión",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (userRole == "ADMIN") {
                FloatingActionButton(
                    onClick = onAddSucursal,
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Agregar Proyecto")
                }
            }
        }
    ) { padding ->
        if (sucursales.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No hay proyectos registrados",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Presiona + para agregar el primer proyecto",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(sucursales) { sucursal ->
                    SucursalCard(
                        sucursal = sucursal,
                        userRole = userRole,
                        onSelect = { onSucursalSelected(sucursal) },
                        onEdit = { onEditSucursal(sucursal) },
                        onDelete = {
                            sucursalToDelete = sucursal
                            showDeleteDialog = true
                        }
                    )
                }
            }
        }

        // Diálogo de confirmación para eliminar
        if (showDeleteDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                title = { Text("Eliminar Proyecto") },
                text = {
                    Text("¿Estás seguro de eliminar '${sucursalToDelete?.nombre}'? Se eliminarán también todos sus trabajadores y registros de asistencia.")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            sucursalToDelete?.let { onDeleteSucursal(it) }
                            showDeleteDialog = false
                            sucursalToDelete = null
                        }
                    ) {
                        Text("Eliminar", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteDialog = false }) {
                        Text("Cancelar")
                    }
                }
            )
        }

        // Diálogo de confirmación para cerrar sesión
        if (showLogoutDialog) {
            AlertDialog(
                onDismissRequest = { showLogoutDialog = false },
                title = { Text("Cerrar Sesión") },
                text = {
                    Text("¿Está seguro que desea cerrar sesión?")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showLogoutDialog = false
                            onLogout()
                        }
                    ) {
                        Text("Sí, cerrar sesión")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLogoutDialog = false }) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}

@Composable
fun SucursalCard(
    sucursal: Sucursal,
    userRole: String,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = sucursal.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (!sucursal.direccion.isNullOrEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = sucursal.direccion,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (userRole == "ADMIN") {
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Editar",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Eliminar",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}