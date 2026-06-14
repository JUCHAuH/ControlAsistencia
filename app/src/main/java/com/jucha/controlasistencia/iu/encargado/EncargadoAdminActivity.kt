package com.jucha.controlasistencia.iu.encargado

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jucha.controlasistencia.ui.theme.ControlAsistenciaTheme
import com.jucha.controlasistencia.viewmodel.EncargadoAdminViewModel

class EncargadoAdminActivity : ComponentActivity() {
    private val viewModel: EncargadoAdminViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ControlAsistenciaTheme {
                EncargadoAdminScreen(viewModel, onBackPressed = { finish() })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EncargadoAdminScreen(viewModel: EncargadoAdminViewModel, onBackPressed: () -> Unit) {
    val encargados by viewModel.encargados.observeAsState(emptyList())
    val sucursales by viewModel.sucursales.observeAsState(emptyList())
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedEncargado by remember { mutableStateOf<com.jucha.controlasistencia.data.entity.Encargado?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var encargadoToDelete by remember { mutableStateOf<com.jucha.controlasistencia.data.entity.Encargado?>(null) }
    var showEstadoDialog by remember { mutableStateOf(false) }
    var encargadoEstadoPendiente by remember { mutableStateOf<com.jucha.controlasistencia.data.entity.Encargado?>(null) }
    var nuevoEstadoActivo by remember { mutableStateOf(true) }
    
    // Mapa para guardar las sucursales de cada encargado
    val encargadoSucursalesMap = remember { mutableStateMapOf<Long, List<com.jucha.controlasistencia.data.entity.Sucursal>>() }
    
    // Cargar sucursales para cada encargado
    LaunchedEffect(encargados, sucursales) {
        encargados.forEach { enc ->
            val ids = viewModel.getSucursalIdsForEncargado(enc.id)
            encargadoSucursalesMap[enc.id] = sucursales.filter { ids.contains(it.id) }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Encargados") },
                navigationIcon = {
                    IconButton(onClick = onBackPressed) {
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
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Agregar")
            }
        }
    ) { padding ->
        if (encargados.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("No hay encargados. Presiona + para agregar uno.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(encargados) { enc ->
                    val sucursalesAsignadas = encargadoSucursalesMap[enc.id] ?: emptyList()
                    Card(modifier = Modifier.fillMaxWidth(), onClick = { selectedEncargado = enc }) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(40.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(enc.nombreCompleto, fontWeight = FontWeight.Bold)
                                Text("Usuario: ${enc.username}", style = MaterialTheme.typography.bodySmall)
                                Text("Rol: ${enc.rol}", style = MaterialTheme.typography.bodySmall, color = if (enc.rol == "ADMIN") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = if (enc.activo) "Estado: Activo" else "Estado: Inactivo",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (enc.activo) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (sucursalesAsignadas.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Sucursales: ${sucursalesAsignadas.joinToString(", ") { it.nombre }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (enc.activo) "Activo" else "Inactivo",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Switch(
                                        checked = enc.activo,
                                        onCheckedChange = { checked ->
                                            nuevoEstadoActivo = checked
                                            encargadoEstadoPendiente = enc
                                            showEstadoDialog = true
                                        }
                                    )
                                }

                                IconButton(onClick = {
                                    encargadoToDelete = enc
                                    showDeleteDialog = true
                                }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Eliminar",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showAddDialog) {
            AddEncargadoDialog(
                sucursales = sucursales,
                onDismiss = { showAddDialog = false },
                onCreate = { username, nombre, password, rol, sucursalIds ->
                    viewModel.crearEncargado(username, nombre, password, rol)
                    showAddDialog = false
                }
            )
        }

        if (selectedEncargado != null) {
            val encargadoId = selectedEncargado!!.id
            val sucursalesAsignadasActuales = encargadoSucursalesMap[encargadoId] ?: emptyList()
            val idsAsignados = sucursalesAsignadasActuales.map { it.id }
            
            AsignarSucursalesDialog(
                encargado = selectedEncargado!!,
                sucursales = sucursales,
                sucursalesAsignadas = idsAsignados,
                onDismiss = { selectedEncargado = null },
                onAsignar = { ids ->
                    viewModel.asignarSucursales(encargadoId, ids)
                    // Actualizar el mapa inmediatamente
                    encargadoSucursalesMap[encargadoId] = sucursales.filter { ids.contains(it.id) }
                    selectedEncargado = null
                }
            )
        }
        
        if (showDeleteDialog && encargadoToDelete != null) {
            AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                title = { Text("Eliminar Encargado") },
                text = { Text("¿Está seguro que desea eliminar a ${encargadoToDelete!!.nombreCompleto}? Esta acción no se puede deshacer.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.eliminarEncargado(encargadoToDelete!!)
                            showDeleteDialog = false
                            encargadoToDelete = null
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Eliminar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { 
                        showDeleteDialog = false
                        encargadoToDelete = null
                    }) {
                        Text("Cancelar")
                    }
                }
            )
        }

        if (showEstadoDialog && encargadoEstadoPendiente != null) {
            val encargado = encargadoEstadoPendiente!!
            val accion = if (nuevoEstadoActivo) "activar" else "desactivar"
            val advertencia = if (nuevoEstadoActivo) {
                "Al activar esta cuenta, el usuario podrá volver a iniciar sesión y usar la app."
            } else {
                "Al desactivar esta cuenta, su sesión se cerrará y no podrá ingresar hasta que vuelva a activarse."
            }

            AlertDialog(
                onDismissRequest = {
                    showEstadoDialog = false
                    encargadoEstadoPendiente = null
                },
                title = { Text("Confirmar cambio de estado") },
                text = {
                    Text("¿Deseas $accion a ${encargado.nombreCompleto}?\n\n$advertencia")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.cambiarEstadoCuenta(encargado, nuevoEstadoActivo)
                            showEstadoDialog = false
                            encargadoEstadoPendiente = null
                        }
                    ) {
                        Text("Confirmar")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showEstadoDialog = false
                            encargadoEstadoPendiente = null
                        }
                    ) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEncargadoDialog(
    sucursales: List<com.jucha.controlasistencia.data.entity.Sucursal>,
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String, List<Long>) -> Unit
) {
    var username by remember { mutableStateOf("") }
    var nombre by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var rol by remember { mutableStateOf("ENCARGADO") }

    var passwordVisible by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nuevo Encargado") },
        text = {
            Column {
                OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Usuario") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = nombre, onValueChange = { nombre = it }, label = { Text("Nombre Completo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Contraseña") },
                    singleLine = true,
                    visualTransformation = if (passwordVisible) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = if (passwordVisible) "Ocultar contraseña" else "Mostrar contraseña"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("Rol:", fontWeight = FontWeight.Bold)
                Row {
                    FilterChip(selected = rol == "ADMIN", onClick = { rol = "ADMIN" }, label = { Text("ADMIN") })
                    Spacer(modifier = Modifier.width(8.dp))
                    FilterChip(selected = rol == "ENCARGADO", onClick = { rol = "ENCARGADO" }, label = { Text("ENCARGADO") })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (username.isNotBlank() && nombre.isNotBlank() && password.isNotBlank()) onCreate(username.trim(), nombre.trim(), password, rol, emptyList()) }, enabled = username.isNotBlank() && nombre.isNotBlank() && password.isNotBlank()) {
                Text("Crear")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsignarSucursalesDialog(
    encargado: com.jucha.controlasistencia.data.entity.Encargado,
    sucursales: List<com.jucha.controlasistencia.data.entity.Sucursal>,
    sucursalesAsignadas: List<Long>,
    onDismiss: () -> Unit,
    onAsignar: (List<Long>) -> Unit
) {
    val selectedIds = remember { 
        mutableStateMapOf<Long, Boolean>().apply { 
            sucursales.forEach { this[it.id] = sucursalesAsignadas.contains(it.id) } 
        } 
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Asignar Sucursales a ${encargado.nombreCompleto}") },
        text = {
            LazyColumn {
                items(sucursales) { suc ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = selectedIds[suc.id] == true, onCheckedChange = { selectedIds[suc.id] = it })
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(suc.nombre)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onAsignar(selectedIds.filter { it.value }.keys.toList()) }) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
