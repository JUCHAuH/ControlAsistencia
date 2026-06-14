package com.jucha.controlasistencia.iu.trabajador

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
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

class AgregarTrabajadoresExistentesActivity : ComponentActivity() {
    private val viewModel: TrabajadorViewModel by viewModels()
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sessionManager = SessionManager(this)

        // Cargar trabajadores de otras sucursales
        val sucursalId = sessionManager.getSucursalActivaId()
        viewModel.setSucursalId(sucursalId)

        setContent {
            ControlAsistenciaTheme {
                AgregarTrabajadoresExistentesScreen(
                    viewModel = viewModel,
                    sucursalNombre = sessionManager.getSucursalActivaNombre(),
                    onBackClick = { finish() },
                    onConfirm = { trabajadores ->
                        viewModel.copiarTrabajadoresASucursal(trabajadores, sucursalId)
                        Toast.makeText(
                            this,
                            "${trabajadores.size} trabajador(es) agregado(s) al proyecto",
                            Toast.LENGTH_SHORT
                        ).show()
                        finish()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgregarTrabajadoresExistentesScreen(
    viewModel: TrabajadorViewModel,
    sucursalNombre: String,
    onBackClick: () -> Unit,
    onConfirm: (List<Trabajador>) -> Unit
) {
    val trabajadores by viewModel.trabajadoresDeOtrasSucursales.observeAsState(emptyList())
    var selectedTrabajadores by remember { mutableStateOf(setOf<Long>()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text("Agregar Trabajadores")
                        Text(
                            text = "A: $sucursalNombre",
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        floatingActionButton = {
            if (selectedTrabajadores.isNotEmpty()) {
                FloatingActionButton(
                    onClick = {
                        val trabajadoresSeleccionados = trabajadores.filter { it.id in selectedTrabajadores }
                        onConfirm(trabajadoresSeleccionados)
                    }
                ) {
                    Icon(Icons.Default.Check, contentDescription = "Confirmar")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Contador de selección
            if (selectedTrabajadores.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${selectedTrabajadores.size} trabajador(es) seleccionado(s)",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            if (trabajadores.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "No hay trabajadores en otros proyectos",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            "Crea trabajadores en otros proyectos para agregarlos aquí",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(trabajadores) { trabajador ->
                        TrabajadorCheckboxCard(
                            trabajador = trabajador,
                            isSelected = trabajador.id in selectedTrabajadores,
                            onToggle = { isChecked ->
                                selectedTrabajadores = if (isChecked) {
                                    selectedTrabajadores + trabajador.id
                                } else {
                                    selectedTrabajadores - trabajador.id
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TrabajadorCheckboxCard(
    trabajador: Trabajador,
    isSelected: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) 
                MaterialTheme.colorScheme.primaryContainer 
            else 
                MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = trabajador.nombreCompleto,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggle(it) }
            )
        }
    }
}
