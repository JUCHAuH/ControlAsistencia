
package com.jucha.controlasistencia.iu.historial

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jucha.controlasistencia.data.entity.Trabajador
import com.jucha.controlasistencia.viewmodel.FiltrosHistorial
import com.jucha.controlasistencia.viewmodel.TipoFiltroFecha

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FiltrosHistorialPanel(
    filtrosActuales: FiltrosHistorial,
    trabajadores: List<Trabajador>,
    mesesDisponibles: List<String>,
    onFiltrosChange: (FiltrosHistorial) -> Unit,
    onLimpiarFiltros: () -> Unit,
    obtenerNombreMes: (String) -> String,
    modifier: Modifier = Modifier
) {
    var expandedTipoFiltro by remember { mutableStateOf(false) }

    Card(
        modifier = modifier.padding(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.FilterList,
                    contentDescription = "Filtros",
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Período de Planilla",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Solo filtro de fecha (Todos o Última Quincena)
            ExposedDropdownMenuBox(
                expanded = expandedTipoFiltro,
                onExpandedChange = { expandedTipoFiltro = !expandedTipoFiltro }
            ) {
                OutlinedTextField(
                    readOnly = true,
                    value = when (filtrosActuales.tipoFiltro) {
                        TipoFiltroFecha.TODOS -> "Todos los registros"
                        TipoFiltroFecha.ULTIMA_QUINCENA -> "Última quincena"
                    },
                    onValueChange = { },
                    label = { Text("Seleccionar período") },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Expandir"
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
                )
                
                ExposedDropdownMenu(
                    expanded = expandedTipoFiltro,
                    onDismissRequest = { expandedTipoFiltro = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Todos los registros") },
                        onClick = {
                            onFiltrosChange(filtrosActuales.copy(tipoFiltro = TipoFiltroFecha.TODOS))
                            expandedTipoFiltro = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Última quincena") },
                        onClick = {
                            onFiltrosChange(filtrosActuales.copy(tipoFiltro = TipoFiltroFecha.ULTIMA_QUINCENA))
                            expandedTipoFiltro = false
                        }
                    )
                }
            }
            
            // Mostrar info cuando está en modo quincena
            if (filtrosActuales.tipoFiltro == TipoFiltroFecha.ULTIMA_QUINCENA) {
                Spacer(modifier = Modifier.height(12.dp))
                
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    )
                ) {
                    Text(
                        text = "Últimos 15 días",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
