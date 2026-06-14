package com.jucha.controlasistencia.iu.trabajador

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jucha.controlasistencia.data.entity.Trabajador
import com.jucha.controlasistencia.ui.theme.ControlAsistenciaTheme
import com.jucha.controlasistencia.utils.SessionManager
import com.jucha.controlasistencia.viewmodel.TrabajadorViewModel

class TrabajadorListActivity : ComponentActivity() {
    private val viewModel: TrabajadorViewModel by viewModels()
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sessionManager = SessionManager(this)

        // Cargar trabajadores de la sucursal activa
        val sucursalId = sessionManager.getSucursalActivaId()
        viewModel.setSucursalId(sucursalId)

        setContent {
            ControlAsistenciaTheme {
                TrabajadorListScreen(
                    viewModel = viewModel,
                    sucursalNombre = sessionManager.getSucursalActivaNombre(),
                    onBackClick = { finish() },
                    onAddTrabajador = {
                        val intent = Intent(this, TrabajadorFormActivity::class.java)
                        startActivity(intent)
                    },
                    onAddExistingTrabajadores = {
                        val intent = Intent(this, AgregarTrabajadoresExistentesActivity::class.java)
                        startActivity(intent)
                    },
                    onEditTrabajador = { trabajador ->
                        val intent = Intent(this, TrabajadorFormActivity::class.java).apply {
                            putExtra("TRABAJADOR_ID", trabajador.id)
                            putExtra("TRABAJADOR_NOMBRE", trabajador.nombreCompleto)
                        }
                        startActivity(intent)
                    },
                    onDeleteTrabajador = { trabajador ->
                        viewModel.delete(trabajador)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrabajadorListScreen(
    viewModel: TrabajadorViewModel,
    sucursalNombre: String,
    onBackClick: () -> Unit,
    onAddTrabajador: () -> Unit,
    onAddExistingTrabajadores: () -> Unit,
    onEditTrabajador: (Trabajador) -> Unit,
    onDeleteTrabajador: (Trabajador) -> Unit
) {
    val trabajadores by viewModel.trabajadores.observeAsState(emptyList())
    var showDeleteDialog by remember { mutableStateOf(false) }
    var trabajadorToDelete by remember { mutableStateOf<Trabajador?>(null) }
    var showMenu by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text("Trabajadores")
                        Text(
                            text = sucursalNombre,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Más opciones")
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Agregar desde otros proyectos") },
                            onClick = {
                                showMenu = false
                                onAddExistingTrabajadores()
                            }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddTrabajador,
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Agregar Trabajador")
            }
        }
    ) { padding ->
        if (trabajadores.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No hay trabajadores registrados",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Presiona + para agregar el primer trabajador",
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
                items(trabajadores) { trabajador ->
                    TrabajadorCard(
                        trabajador = trabajador,
                        onEdit = { onEditTrabajador(trabajador) },
                        onDelete = {
                            trabajadorToDelete = trabajador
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
                title = { Text("Eliminar Trabajador") },
                text = {
                    Text("¿Estás seguro de eliminar a '${trabajadorToDelete?.nombreCompleto}'? Se eliminarán también todos sus registros de asistencia.")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            trabajadorToDelete?.let { onDeleteTrabajador(it) }
                            showDeleteDialog = false
                            trabajadorToDelete = null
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
    }
}

@Composable
fun TrabajadorCard(
    trabajador: Trabajador,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = trabajador.nombreCompleto,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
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
