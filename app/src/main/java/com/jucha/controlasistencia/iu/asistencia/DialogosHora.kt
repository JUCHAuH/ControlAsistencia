package com.jucha.controlasistencia.iu.asistencia

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

@Composable
fun HoraEntradaDialogFixed(
    trabajadorNombre: String,
    onConfirmar: (String) -> Unit,
    onCancelar: () -> Unit
) {
    val horaActual = remember { java.time.LocalTime.now() }
    var horaText by remember(trabajadorNombre) { mutableStateOf(String.format("%02d", horaActual.hour)) }
    var minutoText by remember(trabajadorNombre) { mutableStateOf(String.format("%02d", horaActual.minute)) }
    var mostrarError by remember(trabajadorNombre) { mutableStateOf(false) }
    
    Dialog(onDismissRequest = onCancelar) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Login,
                        contentDescription = "Entrada",
                        tint = Color(0xFF4CAF50)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Marcar Entrada",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = trabajadorNombre,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text("Hora de entrada:")
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = horaText,
                        onValueChange = { value ->
                            if (value.length <= 2 && (value.isEmpty() || value.all { it.isDigit() })) {
                                horaText = value
                            }
                        },
                        label = { Text("Hora") },
                        placeholder = { Text("00-23") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(90.dp),
                        singleLine = true,
                    )
                    
                    Text(
                        text = ":",
                        modifier = Modifier.padding(horizontal = 12.dp),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    
                    OutlinedTextField(
                        value = minutoText,
                        onValueChange = { value ->
                            if (value.length <= 2 && (value.isEmpty() || value.all { it.isDigit() })) {
                                minutoText = value
                            }
                        },
                        label = { Text("Min") },
                        placeholder = { Text("00-59") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(90.dp),
                        singleLine = true,
                    )
                }
                
                Spacer(modifier = Modifier.height(12.dp))
                
                if (mostrarError) {
                    Text(
                        text = "❌ Hora inválida",
                        color = Color.Red,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onCancelar) {
                        Text("Cancelar")
                    }
                    
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    Button(
                        onClick = {
                            val hora = horaText.toIntOrNull() ?: -1
                            val minuto = minutoText.toIntOrNull() ?: -1
                            if (hora in 0..23 && minuto in 0..59) {
                                val horaFormateada = String.format("%02d:%02d", hora, minuto)
                                onConfirmar(horaFormateada)
                            } else {
                                mostrarError = true
                            }
                        }
                    ) {
                        Text("Confirmar")
                    }
                }
            }
        }
    }
}

@Composable
fun HoraSalidaDialogFixed(
    trabajadorNombre: String,
    onConfirmar: (String) -> Unit,
    onCancelar: () -> Unit
) {
    val horaActual = remember { java.time.LocalTime.now() }
    var horaText by remember(trabajadorNombre) { mutableStateOf(String.format("%02d", horaActual.hour)) }
    var minutoText by remember(trabajadorNombre) { mutableStateOf(String.format("%02d", horaActual.minute)) }
    var mostrarError by remember(trabajadorNombre) { mutableStateOf(false) }
    
    Dialog(onDismissRequest = onCancelar) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Logout,
                        contentDescription = "Salida",
                        tint = Color(0xFFF44336)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Marcar Salida",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = trabajadorNombre,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text("Hora de salida:")
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = horaText,
                        onValueChange = { value ->
                            if (value.length <= 2 && (value.isEmpty() || value.all { it.isDigit() })) {
                                horaText = value
                            }
                        },
                        label = { Text("Hora") },
                        placeholder = { Text("00-23") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(90.dp),
                        singleLine = true,
                    )
                    
                    Text(
                        text = ":",
                        modifier = Modifier.padding(horizontal = 12.dp),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    
                    OutlinedTextField(
                        value = minutoText,
                        onValueChange = { value ->
                            if (value.length <= 2 && (value.isEmpty() || value.all { it.isDigit() })) {
                                minutoText = value
                            }
                        },
                        label = { Text("Min") },
                        placeholder = { Text("00-59") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(90.dp),
                        singleLine = true,
                    )
                }

                
                if (mostrarError) {
                    Text(
                        text = "❌ Hora inválida",
                        color = Color.Red,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onCancelar) {
                        Text("Cancelar")
                    }
                    
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    Button(
                        onClick = {
                            val hora = horaText.toIntOrNull() ?: -1
                            val minuto = minutoText.toIntOrNull() ?: -1
                            if (hora in 0..23 && minuto in 0..59) {
                                val horaFormateada = String.format("%02d:%02d", hora, minuto)
                                onConfirmar(horaFormateada)
                            } else {
                                mostrarError = true
                            }
                        }
                    ) {
                        Text("Confirmar")
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmacionEntradaDialog(
    trabajadorNombre: String,
    hora: String,
    onConfirmarDefinitivo: () -> Unit,
    onCambiarHora: () -> Unit,
    onCancelar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Login,
                    contentDescription = "Confirmar Entrada",
                    tint = Color(0xFF4CAF50)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Registro de Entrada",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF4CAF50).copy(alpha = 0.1f)
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF4CAF50))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = trabajadorNombre,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Hora de entrada: " + hora,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF4CAF50)
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = "Una vez confirmado no se puede modificar",
                    color = Color(0xFFF57C00),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmarDefinitivo,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF4CAF50)
                )
            ) {
                Text("Confirmar")
            }
        },
        dismissButton = {
            TextButton(onClick = onCambiarHora) {
                Text("Cambiar Hora")
            }
        }
    )
}

@Composable
fun ConfirmacionSalidaDialog(
    trabajadorNombre: String,
    hora: String,
    onConfirmarDefinitivo: () -> Unit,
    onCambiarHora: () -> Unit,
    onCancelar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Logout,
                    contentDescription = "Confirmar Salida",
                    tint = Color(0xFFF44336)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Registro de Salida",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFF44336).copy(alpha = 0.1f)
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF44336))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = trabajadorNombre,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Hora de salida: " + hora,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF44336)
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = "Una vez confirmado no se puede modificar",
                    color = Color(0xFFF57C00),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmarDefinitivo,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFF44336)
                )
            ) {
                Text("Confirmar")
            }
        },
        dismissButton = {
            TextButton(onClick = onCambiarHora) {
                Text("Cambiar Hora")
            }
        }
    )
}
