package com.jucha.controlasistencia.iu.trabajador

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.jucha.controlasistencia.data.entity.Trabajador
import com.jucha.controlasistencia.ui.theme.ControlAsistenciaTheme
import com.jucha.controlasistencia.utils.SessionManager
import com.jucha.controlasistencia.viewmodel.TrabajadorViewModel

class TrabajadorFormActivity : ComponentActivity() {
    private val viewModel: TrabajadorViewModel by viewModels()
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sessionManager = SessionManager(this)

        val trabajadorId = intent.getLongExtra("TRABAJADOR_ID", 0L)
        val trabajadorNombre = intent.getStringExtra("TRABAJADOR_NOMBRE") ?: ""
        val isEditing = trabajadorId != 0L

        val sucursalId = sessionManager.getSucursalActivaId()

        setContent {
            ControlAsistenciaTheme {
                TrabajadorFormScreen(
                    isEditing = isEditing,
                    initialNombre = trabajadorNombre,
                    onSave = { nombre ->
                        if (isEditing) {
                            viewModel.update(
                                Trabajador(
                                    id = trabajadorId,
                                    nombreCompleto = nombre,
                                    sucursalId = sucursalId
                                )
                            )
                        } else {
                            viewModel.insert(
                                Trabajador(
                                    nombreCompleto = nombre,
                                    sucursalId = sucursalId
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
fun TrabajadorFormScreen(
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
                title = { Text(if (isEditing) "Editar Trabajador" else "Nuevo Trabajador") },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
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
            OutlinedTextField(
                value = nombre,
                onValueChange = {
                    nombre = it
                    nombreError = it.isBlank()
                },
                label = { Text("Nombre Completo *") },
                placeholder = { Text("Ej: Juan Pérez López") },
                isError = nombreError,
                supportingText = {
                    if (nombreError) Text("El nombre es obligatorio")
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.weight(1f))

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
                        nombreError = nombre.isBlank()

                        if (!nombreError) {
                            onSave(nombre.trim())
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
