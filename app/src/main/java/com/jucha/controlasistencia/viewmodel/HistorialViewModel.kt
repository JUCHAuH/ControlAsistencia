package com.jucha.controlasistencia.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.asLiveData
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import com.jucha.controlasistencia.data.database.AppDatabase
import com.jucha.controlasistencia.data.entity.Asistencia
import com.jucha.controlasistencia.data.entity.Trabajador
import com.jucha.controlasistencia.data.repository.AsistenciaRepository
import com.jucha.controlasistencia.data.repository.TrabajadorRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar as JavaCalendar
import java.util.Date
import java.util.Locale
import android.widget.Toast
import android.content.Intent
import androidx.core.content.FileProvider
import com.itextpdf.kernel.pdf.PdfWriter
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.layout.Document
import com.itextpdf.layout.element.Paragraph
import com.itextpdf.layout.element.Table
import com.itextpdf.layout.element.Cell
import com.itextpdf.layout.properties.TextAlignment
import com.itextpdf.layout.properties.UnitValue
import com.itextpdf.kernel.font.PdfFontFactory
import com.itextpdf.io.font.constants.StandardFonts
import com.itextpdf.kernel.colors.ColorConstants

data class FiltrosHistorial(
    val trabajadorId: Long? = null,
    val tipoFiltro: TipoFiltroFecha = TipoFiltroFecha.TODOS
)

enum class TipoFiltroFecha {
    TODOS,
    ULTIMA_QUINCENA
}

class HistorialViewModel(application: Application) : AndroidViewModel(application) {
    private val asistenciaRepository: AsistenciaRepository
    private val trabajadorRepository: TrabajadorRepository
    
    // Estado de la sucursal activa
    private val _sucursalId = MutableLiveData<Long>()
    
    // Estado de filtros
    private val _filtros = MutableLiveData<FiltrosHistorial>().apply {
        value = FiltrosHistorial()
    }
    val filtros: LiveData<FiltrosHistorial> = _filtros

    // Lista de trabajadores de la sucursal activa para el dropdown
    val allTrabajadores: LiveData<List<Trabajador>> = _sucursalId.switchMap { sucursalId ->
        if (sucursalId != null) {
            trabajadorRepository.getTrabajadoresBySucursal(sucursalId).asLiveData()
        } else {
            // Si no hay sucursal, retornar lista vacía
            kotlinx.coroutines.flow.flowOf(emptyList<Trabajador>()).asLiveData()
        }
    }

    // Asistencias filtradas según los criterios  
    val asistenciasFiltradas: LiveData<List<Asistencia>>

    init {
        val database = AppDatabase.getDatabase(application)
        asistenciaRepository = AsistenciaRepository(database.asistenciaDao())
        trabajadorRepository = TrabajadorRepository(
            database.trabajadorDao(),
            database.asistenciaDao()
        )
        
        // Inicializar asistenciasFiltradas de forma segura
        asistenciasFiltradas = _filtros.switchMap { filtros ->
            try {
                obtenerAsistenciasConFiltros(filtros).asLiveData()
            } catch (e: Exception) {
                // En caso de error, retornar lista vacía
                kotlinx.coroutines.flow.flowOf(emptyList<Asistencia>()).asLiveData()
            }
        }
    }

    fun setSucursalId(id: Long) {
        _sucursalId.value = id
    }

    fun cargarTrabajadoresPorSucursal(sucursalId: Long) {
        setSucursalId(sucursalId)
    }

    fun aplicarFiltros(nuevosFiltros: FiltrosHistorial) {
        _filtros.value = nuevosFiltros
    }

    fun limpiarFiltros() {
        _filtros.value = FiltrosHistorial()
    }

    fun filtrarPorTrabajador(trabajadorId: Long?) {
        val filtrosActuales = _filtros.value ?: FiltrosHistorial()
        _filtros.value = filtrosActuales.copy(trabajadorId = trabajadorId)
    }

    fun filtrarPorUltimaQuincena() {
        val filtrosActuales = _filtros.value ?: FiltrosHistorial()
        _filtros.value = filtrosActuales.copy(
            tipoFiltro = TipoFiltroFecha.ULTIMA_QUINCENA
        )
    }

    fun mostrarTodos() {
        val filtrosActuales = _filtros.value ?: FiltrosHistorial()
        _filtros.value = filtrosActuales.copy(
            tipoFiltro = TipoFiltroFecha.TODOS
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun obtenerAsistenciasConFiltros(filtros: FiltrosHistorial): Flow<List<Asistencia>> {
        val sucursalId = _sucursalId.value ?: return kotlinx.coroutines.flow.flowOf(emptyList())
        
        return when {
            // Solo filtro de trabajador
            filtros.trabajadorId != null && filtros.tipoFiltro == TipoFiltroFecha.TODOS -> {
                asistenciaRepository.getHistorialAsistencias(filtros.trabajadorId)
            }
            
            // Filtro de última quincena con trabajador específico
            filtros.trabajadorId != null && filtros.tipoFiltro == TipoFiltroFecha.ULTIMA_QUINCENA -> {
                val (fechaInicio, fechaFin) = obtenerFechasUltimaQuincena()
                asistenciaRepository.getAsistenciasByTrabajadorAndRangoFecha(filtros.trabajadorId, fechaInicio, fechaFin)
            }
            
            // Sin filtro de trabajador - filtrar por sucursal
            filtros.tipoFiltro == TipoFiltroFecha.ULTIMA_QUINCENA -> {
                val (fechaInicio, fechaFin) = obtenerFechasUltimaQuincena()
                // Obtener trabajadores de la sucursal y filtrar asistencias
                trabajadorRepository.getTrabajadoresBySucursal(sucursalId)
                    .flatMapLatest { trabajadores ->
                        val trabajadorIds = trabajadores.map { it.id }
                        asistenciaRepository.getAsistenciasByRangoFecha(fechaInicio, fechaFin)
                            .map { asistencias -> asistencias.filter { it.trabajadorId in trabajadorIds } }
                    }
            }
            
            // Mostrar todas las asistencias de la sucursal
            else -> {
                // Obtener trabajadores de la sucursal y filtrar asistencias
                trabajadorRepository.getTrabajadoresBySucursal(sucursalId)
                    .flatMapLatest { trabajadores ->
                        val trabajadorIds = trabajadores.map { it.id }
                        asistenciaRepository.getAllAsistencias()
                            .map { asistencias -> asistencias.filter { it.trabajadorId in trabajadorIds } }
                    }
            }
        }
    }

    // Utilidades para generar opciones de meses
    fun obtenerMesesDisponibles(): List<String> {
        return try {
            val calendar = JavaCalendar.getInstance()
            val sdf = SimpleDateFormat("yyyy-MM", Locale.getDefault())
            val meses = mutableListOf<String>()
            
            // Generar últimos 12 meses
            for (i in 0..11) {
                meses.add(sdf.format(calendar.time))
                calendar.add(JavaCalendar.MONTH, -1)
            }
            
            meses.sorted().reversed()
        } catch (e: Exception) {
            // En caso de error, retornar lista con el mes actual
            listOf("2026-01")
        }
    }

    // Obtener fechas de la última quincena (últimos 15 días)
    private fun obtenerFechasUltimaQuincena(): Pair<String, String> {
        return try {
            val calendar = JavaCalendar.getInstance()
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            
            // Fecha fin: hoy
            val fechaFin = sdf.format(calendar.time)
            
            // Fecha inicio: hace 15 días
            calendar.add(JavaCalendar.DAY_OF_MONTH, -15)
            val fechaInicio = sdf.format(calendar.time)
            
            Pair(fechaInicio, fechaFin)
        } catch (e: Exception) {
            // Fallback: última semana
            Pair("2026-01-03", "2026-01-18")
        }
    }

    fun obtenerNombreMes(yearMonth: String): String {
        return try {
            if (yearMonth.isBlank()) return "Mes inválido"
            
            val sdf = SimpleDateFormat("yyyy-MM", Locale.getDefault())
            val date = sdf.parse(yearMonth)
            val displaySdf = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
            displaySdf.format(date ?: Date()).replaceFirstChar { it.uppercase() }
        } catch (e: Exception) {
            yearMonth
        }
    }

    // Helper para formatear fechas
    fun formatearFecha(fecha: String): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val date = sdf.parse(fecha)
            val displaySdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            displaySdf.format(date ?: Date())
        } catch (e: Exception) {
            fecha
        }
    }

    // Función para exportar planilla de asistencia
    fun exportarPlanilla(
        asistencias: List<Asistencia>,
        trabajadores: List<Trabajador>,
        filtrosActuales: FiltrosHistorial,
        context: Context
    ) {
        viewModelScope.launch {
            try {
                val archivo = generarArchivoPlanilla(asistencias, trabajadores, filtrosActuales, context)
                if (archivo != null) {
                    compartirArchivo(archivo, context)
                    Toast.makeText(context, "Planilla exportada exitosamente", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(context, "Error al generar la planilla", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun generarArchivoPlanilla(
        asistencias: List<Asistencia>,
        trabajadores: List<Trabajador>,
        filtros: FiltrosHistorial,
        context: Context
    ): File? {
        return try {
            // Obtener rango de fechas
            val (fechaInicio, fechaFin) = when (filtros.tipoFiltro) {
                TipoFiltroFecha.ULTIMA_QUINCENA -> obtenerFechasUltimaQuincena()
                else -> {
                    // Para "TODOS", usar el rango de fechas de las asistencias existentes
                    if (asistencias.isNotEmpty()) {
                        val fechas = asistencias.map { it.fecha }.sorted()
                        Pair(fechas.first(), fechas.last())
                    } else Pair("", "")
                }
            }

            // Generar lista de días del período
            val dias = generarListaDias(fechaInicio, fechaFin)
            
            // Crear archivo PDF
            val nombreArchivo = "planilla_asistencia_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())}.pdf"
            val archivo = File(context.getExternalFilesDir(null), nombreArchivo)
            
            val pdfWriter = PdfWriter(FileOutputStream(archivo))
            val pdfDoc = PdfDocument(pdfWriter)
            val document = Document(pdfDoc)
            
            // Fuentes
            val fontBold = PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD)
            val fontNormal = PdfFontFactory.createFont(StandardFonts.HELVETICA)
            
            // Título principal
            document.add(Paragraph("PLANILLA DE ASISTENCIA - EMPRESA CAMACHO")
                .setFont(fontBold)
                .setFontSize(16f)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginBottom(10f))
            
            // Subtítulo con rango de fechas
            if (dias.isNotEmpty()) {
                val sdfDisplay = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                val sdfParse = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val fechaInicio = try {
                    val date = sdfParse.parse(dias.first())
                    sdfDisplay.format(date ?: Date())
                } catch (e: Exception) { "" }
                
                val fechaFin = try {
                    val date = sdfParse.parse(dias.last())
                    sdfDisplay.format(date ?: Date())
                } catch (e: Exception) { "" }
                
                document.add(Paragraph("Período: $fechaInicio - $fechaFin")
                    .setFont(fontNormal)
                    .setFontSize(11f)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(20f))
            }
            
            // Filtrar trabajadores
            val trabajadoresFiltrados = if (filtros.trabajadorId != null) {
                trabajadores.filter { it.id == filtros.trabajadorId }
            } else {
                trabajadores
            }
            
            val sdfParse = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val sdfDisplay = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val sdfDia = SimpleDateFormat("EEEE", Locale("es", "ES"))
            
            // Generar una sección por trabajador
            trabajadoresFiltrados.forEachIndexed { index, trabajador ->
                if (index > 0) {
                    document.add(Paragraph("\n"))
                }
                
                // Información del trabajador
                document.add(Paragraph(trabajador.nombreCompleto)
                    .setFont(fontBold)
                    .setFontSize(11f)
                    .setMarginBottom(5f))
                
                // Tabla de asistencias diarias
                val detailTable = Table(UnitValue.createPercentArray(floatArrayOf(17f, 17f, 17f, 12f, 13f, 13f, 11f)))
                detailTable.setWidth(UnitValue.createPercentValue(100f))
                
                // Encabezados
                val headers = listOf("Fecha Entrada", "Fecha Salida", "Día", "Entrada", "Salida", "Horas", "Asistió")
                headers.forEach { header ->
                    val cell = Cell().add(Paragraph(header).setFont(fontBold).setFontSize(8f))
                    cell.setBackgroundColor(ColorConstants.LIGHT_GRAY)
                    cell.setTextAlignment(TextAlignment.CENTER)
                    cell.setPadding(3f)
                    detailTable.addHeaderCell(cell)
                }
                
                val asistenciasTrabajador = asistencias.filter { it.trabajadorId == trabajador.id }
                
                // Fila por cada día
                dias.forEach { fecha ->
                    val asistencia = asistenciasTrabajador.find { it.fecha == fecha }
                    
                    // Formatear fecha y día
                    val fechaFormateada = try {
                        val date = sdfParse.parse(fecha)
                        sdfDisplay.format(date ?: Date())
                    } catch (e: Exception) { fecha }
                    
                    val nombreDia = try {
                        val date = sdfParse.parse(fecha)
                        sdfDia.format(date ?: Date()).capitalize()
                    } catch (e: Exception) { "" }
                    
                    detailTable.addCell(Cell().add(Paragraph(fechaFormateada).setFont(fontNormal).setFontSize(7f)).setPadding(3f))
                    
                    if (asistencia != null) {
                        // Fecha de salida
                        val fechaSalidaFormateada = try {
                            if (asistencia.fechaSalida != null) {
                                val date = sdfParse.parse(asistencia.fechaSalida)
                                sdfDisplay.format(date ?: Date())
                            } else {
                                fechaFormateada // Si no hay fechaSalida, usar la misma que entrada
                            }
                        } catch (e: Exception) { fechaFormateada }
                        
                        // Día de entrada (no del loop)
                        val nombreDiaEntrada = try {
                            val date = sdfParse.parse(asistencia.fecha)
                            sdfDia.format(date ?: Date()).capitalize()
                        } catch (e: Exception) { nombreDia }
                        
                        detailTable.addCell(Cell().add(Paragraph(fechaSalidaFormateada).setFont(fontNormal).setFontSize(7f)).setPadding(3f))
                        detailTable.addCell(Cell().add(Paragraph(nombreDiaEntrada).setFont(fontNormal).setFontSize(7f)).setPadding(3f))
                        detailTable.addCell(Cell().add(Paragraph(asistencia.horaEntrada ?: "").setFont(fontNormal).setFontSize(7f)).setTextAlignment(TextAlignment.CENTER).setPadding(3f))
                        detailTable.addCell(Cell().add(Paragraph(asistencia.horaSalida ?: "").setFont(fontNormal).setFontSize(7f)).setTextAlignment(TextAlignment.CENTER).setPadding(3f))
                        
                        // Calcular horas trabajadas usando fechaEntrada y fechaSalida
                        val horas = if (asistencia.horaEntrada != null && asistencia.horaSalida != null) {
                            calcularHorasTrabajadasConFecha(
                                asistencia.fecha, 
                                asistencia.horaEntrada, 
                                asistencia.fechaSalida ?: asistencia.fecha, 
                                asistencia.horaSalida
                            )
                        } else 0.0
                        
                        detailTable.addCell(Cell().add(Paragraph(String.format("%.1f", horas)).setFont(fontNormal).setFontSize(7f)).setTextAlignment(TextAlignment.CENTER).setPadding(3f))
                        detailTable.addCell(Cell().add(Paragraph("SÍ").setFont(fontNormal).setFontSize(7f)).setTextAlignment(TextAlignment.CENTER).setPadding(3f))
                    } else {
                        detailTable.addCell(Cell().add(Paragraph("-").setFont(fontNormal).setFontSize(7f)).setTextAlignment(TextAlignment.CENTER).setPadding(3f))
                        detailTable.addCell(Cell().add(Paragraph(nombreDia).setFont(fontNormal).setFontSize(7f)).setPadding(3f))
                        detailTable.addCell(Cell().add(Paragraph("-").setFont(fontNormal).setFontSize(7f)).setTextAlignment(TextAlignment.CENTER).setPadding(3f))
                        detailTable.addCell(Cell().add(Paragraph("-").setFont(fontNormal).setFontSize(7f)).setTextAlignment(TextAlignment.CENTER).setPadding(3f))
                        detailTable.addCell(Cell().add(Paragraph("-").setFont(fontNormal).setFontSize(7f)).setTextAlignment(TextAlignment.CENTER).setPadding(3f))
                        detailTable.addCell(Cell().add(Paragraph("NO").setFont(fontNormal).setFontSize(7f)).setTextAlignment(TextAlignment.CENTER).setPadding(3f))
                    }
                }
                
                document.add(detailTable)
            }
            document.close()
            
            archivo
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun generarListaDias(fechaInicio: String, fechaFin: String): List<String> {
        val dias = mutableListOf<String>()
        try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val inicio = sdf.parse(fechaInicio) ?: return emptyList()
            val fin = sdf.parse(fechaFin) ?: return emptyList()
            
            val calendar = JavaCalendar.getInstance()
            calendar.time = inicio
            
            while (!calendar.time.after(fin)) {
                dias.add(sdf.format(calendar.time))
                calendar.add(JavaCalendar.DAY_OF_MONTH, 1)
            }
        } catch (e: Exception) {
            // En caso de error, retornar lista vacía
        }
        return dias
    }

    private fun calcularHorasTrabajadas(horaEntrada: String?, horaSalida: String?): Double {
        return try {
            if (horaEntrada == null || horaSalida == null) return 0.0
            
            val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
            val entrada = sdf.parse(horaEntrada) ?: return 0.0
            val salida = sdf.parse(horaSalida) ?: return 0.0
            
            val diferenciaMs = salida.time - entrada.time
            val horas = diferenciaMs / (1000.0 * 60 * 60)
            
            if (horas < 0) 0.0 else horas
        } catch (e: Exception) {
            0.0
        }
    }

    private fun calcularHorasTrabajadasConFecha(
        fechaEntrada: String,
        horaEntrada: String,
        fechaSalida: String,
        horaSalida: String
    ): Double {
        return try {
            val sdfFecha = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            val entrada = sdfFecha.parse("$fechaEntrada $horaEntrada") ?: return 0.0
            val salida = sdfFecha.parse("$fechaSalida $horaSalida") ?: return 0.0
            
            val diferenciaMs = salida.time - entrada.time
            val horas = diferenciaMs / (1000.0 * 60 * 60)
            
            if (horas < 0) 0.0 else horas
        } catch (e: Exception) {
            0.0
        }
    }

    private fun compartirArchivo(archivo: File, context: Context) {
        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                archivo
            )
            
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Planilla de Asistencia")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            
            context.startActivity(Intent.createChooser(intent, "Compartir planilla"))
        } catch (e: Exception) {
            // Fallback: mostrar ubicación del archivo
            Toast.makeText(context, "Archivo guardado en: ${archivo.absolutePath}", Toast.LENGTH_LONG).show()
        }
    }
}