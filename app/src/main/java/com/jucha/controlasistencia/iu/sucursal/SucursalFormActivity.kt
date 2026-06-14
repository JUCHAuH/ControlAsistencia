package com.jucha.controlasistencia.iu.sucursal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jucha.controlasistencia.data.entity.Sucursal
import com.jucha.controlasistencia.ui.theme.ControlAsistenciaTheme
import com.jucha.controlasistencia.viewmodel.SucursalViewModel

class SucursalFormActivity : ComponentActivity() {
    private val viewModel: SucursalViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Obtener datos si es edición
        val sucursalId = intent.getLongExtra("SUCURSAL_ID", 0L)
        val sucursalNombre = intent.getStringExtra("SUCURSAL_NOMBRE") ?: ""
        val isEditing = sucursalId != 0L

        setContent {
            ControlAsistenciaTheme {
                SucursalFormScreen(
                    isEditing = isEditing,
                    initialNombre = sucursalNombre,
                    onSave = { nombre ->
                        if (isEditing) {
                            viewModel.update(
                                Sucursal(
                                    id = sucursalId,
                                    nombre = nombre,
                                    direccion = null
                                )
                            )
                        } else {
                            viewModel.insert(
                                Sucursal(
                                    nombre = nombre,
                                    direccion = null
                                )
                            )
                        }
                        finish()
                    },
                    onCancel = { finish() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SucursalFormScreen(
    isEditing: Boolean,
    initialNombre: String = "",
    onSave: (String) -> Unit,
    onCancel: () -> Unit
) {
    var nombre by remember { mutableStateOf(initialNombre) }
    var nombreError by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEditing) "Editar Proyecto" else "Nuevo Proyecto") },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Campo Nombre
            OutlinedTextField(
                value = nombre,
                onValueChange = {
                    nombre = it
                    nombreError = it.isBlank()
                },
                label = { Text("Nombre del Proyecto *") },
                placeholder = { Text("Ej: Carretera Norte, Edificio Central") },
                isError = nombreError,
                supportingText = {
                    if (nombreError) {
                        Text("El nombre es obligatorio")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.weight(1f))

            // Botones
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancelar")
                }
                Button(
                    onClick = {
                        if (nombre.isNotBlank()) {
                            onSave(nombre.trim())
                        } else {
                            nombreError = true
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = nombre.isNotBlank()
                ) {
                    Text(if (isEditing) "Guardar" else "Crear")
                }
            }
        }
    }
}