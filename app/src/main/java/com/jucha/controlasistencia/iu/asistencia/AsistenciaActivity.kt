package com.jucha.controlasistencia.iu.asistencia

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.jucha.controlasistencia.data.entity.Asistencia
import com.jucha.controlasistencia.data.entity.Trabajador
import com.jucha.controlasistencia.ui.theme.ControlAsistenciaTheme
import com.jucha.controlasistencia.utils.SessionManager
import com.jucha.controlasistencia.viewmodel.AsistenciaViewModel
import com.jucha.controlasistencia.viewmodel.TrabajadorViewModel
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.launch

class AsistenciaActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val sessionManager = SessionManager(this)
        val sucursalId = sessionManager.getSucursalActivaId()
        val sucursalNombre = sessionManager.getSucursalActivaNombre()
        
        if (sucursalId == -1L) {
            finish()
            return
        }
        
        val trabajadorViewModel = ViewModelProvider(this)[TrabajadorViewModel::class.java]
        val asistenciaViewModel = ViewModelProvider(this)[AsistenciaViewModel::class.java]
        
        trabajadorViewModel.cargarTrabajadoresPorSucursal(sucursalId)
        
        setContent {
            ControlAsistenciaTheme {
                AsistenciaScreen(
                    trabajadorViewModel = trabajadorViewModel,
                    asistenciaViewModel = asistenciaViewModel,
                    sucursalNombre = sucursalNombre,
                    onBackClick = { finish() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsistenciaScreen(
    trabajadorViewModel: TrabajadorViewModel,
    asistenciaViewModel: AsistenciaViewModel,
    sucursalNombre: String,
    onBackClick: () -> Unit
) {
    val trabajadores by trabajadorViewModel.trabajadores.observeAsState(emptyList())
    val scope = rememberCoroutineScope()
    
    // Estados para diálogos - SIMPLIFICADO
    var showEntradaDialog by remember { mutableStateOf(false) }
    var showSalidaDialog by remember { mutableStateOf(false) }
    var trabajadorSeleccionado by remember { mutableStateOf<Trabajador?>(null) }
    
    // Estados para confirmación
    var showConfirmacionEntrada by remember { mutableStateOf(false) }
    var showConfirmacionSalida by remember { mutableStateOf(false) }
    var horaAConfirmar by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Control de Asistencia",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = sucursalNombre,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {

            if (trabajadores.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "No hay trabajadores registrados",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Agrega trabajadores desde el Dashboard",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = trabajadores,
                        key = { it.id }
                    ) { trabajador ->
                        // Observar asistencia actual como Flow reactivo
                        val asistencia by asistenciaViewModel.getAsistenciaActualFlow(trabajador.id)
                            .collectAsState(initial = null)
                        val tieneCompletas by asistenciaViewModel.tieneAsistenciasCompletasFlow(trabajador.id)
                            .collectAsState(initial = false)

                        TrabajadorAsistenciaCard(
                            trabajador = trabajador,
                            asistencia = asistencia,
                            tieneAsistenciasCompletas = tieneCompletas,
                            onMarcarEntrada = {
                                trabajadorSeleccionado = trabajador
                                showEntradaDialog = true
                            },
                            onMarcarSalida = {
                                trabajadorSeleccionado = trabajador
                                showSalidaDialog = true
                            }
                        )
                    }
                }
            }
        }

        // Diálogo para marcar entrada
        if (showEntradaDialog && trabajadorSeleccionado != null) {
            HoraEntradaDialogFixed(
                trabajadorNombre = trabajadorSeleccionado!!.nombreCompleto,
                onConfirmar = { hora ->
                    horaAConfirmar = hora
                    showEntradaDialog = false
                    showConfirmacionEntrada = true
                },
                onCancelar = {
                    showEntradaDialog = false
                    trabajadorSeleccionado = null
                }
            )
        }

        // Diálogo para marcar salida  
        if (showSalidaDialog && trabajadorSeleccionado != null) {
            HoraSalidaDialogFixed(
                trabajadorNombre = trabajadorSeleccionado!!.nombreCompleto,
                onConfirmar = { hora ->
                    horaAConfirmar = hora
                    showSalidaDialog = false
                    showConfirmacionSalida = true
                },
                onCancelar = {
                    showSalidaDialog = false
                    trabajadorSeleccionado = null
                }
            )
        }
        
        // Diálogo de confirmación entrada
        if (showConfirmacionEntrada && trabajadorSeleccionado != null) {
            ConfirmacionEntradaDialog(
                trabajadorNombre = trabajadorSeleccionado!!.nombreCompleto,
                hora = horaAConfirmar,
                onConfirmarDefinitivo = {
                    val trabajadorId = trabajadorSeleccionado!!.id
                    showConfirmacionEntrada = false
                    trabajadorSeleccionado = null
                    scope.launch {
                        asistenciaViewModel.marcarEntradaConHora(trabajadorId, horaAConfirmar)
                    }
                },
                onCambiarHora = {
                    showConfirmacionEntrada = false
                    showEntradaDialog = true
                },
                onCancelar = {
                    showConfirmacionEntrada = false
                    trabajadorSeleccionado = null
                    horaAConfirmar = ""
                }
            )
        }
        
        // Diálogo de confirmación salida
        if (showConfirmacionSalida && trabajadorSeleccionado != null) {
            ConfirmacionSalidaDialog(
                trabajadorNombre = trabajadorSeleccionado!!.nombreCompleto,
                hora = horaAConfirmar,
                onConfirmarDefinitivo = {
                    val trabajadorId = trabajadorSeleccionado!!.id
                    showConfirmacionSalida = false
                    trabajadorSeleccionado = null
                    scope.launch {
                        asistenciaViewModel.marcarSalidaConHora(trabajadorId, horaAConfirmar)
                    }
                },
                onCambiarHora = {
                    showConfirmacionSalida = false
                    showSalidaDialog = true
                },
                onCancelar = {
                    showConfirmacionSalida = false
                    trabajadorSeleccionado = null
                    horaAConfirmar = ""
                }
            )
        }
    }
}

@Composable
fun TrabajadorAsistenciaCard(
    trabajador: Trabajador,
    asistencia: Asistencia?,
    tieneAsistenciasCompletas: Boolean,
    onMarcarEntrada: () -> Unit,
    onMarcarSalida: () -> Unit
) {
    val estado = asistencia?.estado
    val backgroundColor = when (estado) {
        "COMPLETO" -> Color(0xFF4CAF50).copy(alpha = 0.1f) // Verde claro
        "EN_CURSO" -> Color(0xFFFFC107).copy(alpha = 0.1f) // Amarillo claro
        else -> MaterialTheme.colorScheme.surface // Sin asistencia
    }
    
    val borderColor = when (estado) {
        "COMPLETO" -> Color(0xFF4CAF50)
        "EN_CURSO" -> Color(0xFFFFC107)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .background(backgroundColor),
        colors = CardDefaults.cardColors(
            containerColor = backgroundColor
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Información del trabajador
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = trabajador.nombreCompleto,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                // Estado visual
                when (estado) {
                    "COMPLETO" -> {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = "Asistencia completa",
                            tint = Color(0xFF4CAF50),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    "EN_CURSO" -> {
                        Icon(
                            Icons.Default.Schedule,
                            contentDescription = "En curso",
                            tint = Color(0xFFFFC107),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                    androidx.compose.foundation.shape.CircleShape
                                )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Información de asistencia
            if (asistencia != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Entrada",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = asistencia.horaEntrada,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Salida",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = asistencia.horaSalida ?: "Pendiente",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = if (asistencia.horaSalida == null) Color.Red else Color.Unspecified
                        )
                    }
                }


                Spacer(modifier = Modifier.height(12.dp))
            }

            // Botones de acción
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when {
                    asistencia == null && !tieneAsistenciasCompletas -> {
                        // Sin asistencia: solo mostrar botón de entrada
                        Button(
                            onClick = onMarcarEntrada,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(Icons.Default.Login, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Marcar Entrada")
                        }
                    }
                    asistencia?.estado == "EN_CURSO" -> {
                        // En curso: mostrar botón de salida
                        Button(
                            onClick = onMarcarSalida,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFFC107)
                            )
                        ) {
                            Icon(Icons.Default.Logout, contentDescription = null, tint = Color.Black)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Marcar Salida", color = Color.Black)
                        }
                    }
                    tieneAsistenciasCompletas && asistencia == null -> {
                        // Tiene asistencias completas pero no tiene en curso: permitir nuevo turno
                        Button(
                            onClick = onMarcarEntrada,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary
                            )
                        ) {
                            Icon(Icons.Default.Login, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Registrar Nuevo Turno")
                        }
                    }
                    asistencia?.estado == "COMPLETO" -> {
                        // Completo: permitir registrar otro turno
                        Button(
                            onClick = onMarcarEntrada,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary
                            )
                        ) {
                            Icon(Icons.Default.Login, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Registrar Nuevo Turno")
                        }
                    }
                }
            }
        }
    }
}