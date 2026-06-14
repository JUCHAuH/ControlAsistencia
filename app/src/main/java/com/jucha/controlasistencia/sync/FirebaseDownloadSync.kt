package com.jucha.controlasistencia.sync

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.jucha.controlasistencia.data.database.AppDatabase
import com.jucha.controlasistencia.data.entity.*
import kotlinx.coroutines.tasks.await

/**
 * Descarga datos de Firebase y los sincroniza con Room local
 */
class FirebaseDownloadSync(private val database: AppDatabase) {
    private val db: FirebaseFirestore = Firebase.firestore
    private val TAG = "FirebaseDownload"

    suspend fun downloadAllData() {
        try {
            Log.d(TAG, "Iniciando descarga de datos desde Firebase...")
            
            // ORDEN IMPORTANTE: primero las tablas padre, luego las hijas
            // 1. Sucursales (sin FK)
            downloadSucursales()
            // 2. Encargados (sin FK)
            downloadEncargados()
            // 3. Encargado-Sucursal (FK: encargado + sucursal)
            downloadEncargadoSucursales()
            // 4. Trabajadores (FK: sucursal)
            downloadTrabajadores()
            // 5. Asistencias (FK: trabajador)
            downloadAsistencias()
            
            Log.d(TAG, "✅ Descarga completada")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error descargando datos: ${e.message}")
        }
    }

    private suspend fun downloadSucursales() {
        try {
            val snapshot = db.collection(FirebaseSyncManager.COLLECTION_SUCURSALES).get().await()
            var count = 0
            
            snapshot.documents.forEach { doc ->
                try {
                    val data = doc.data ?: return@forEach
                    val sucursal = Sucursal(
                        id = (data["id"] as? Number)?.toLong() ?: 0L,
                        nombre = data["nombre"] as? String ?: "",
                        direccion = data["direccion"] as? String
                    )
                    // UPSERT SEGURO: no usar REPLACE porque CASCADE borra trabajadores y asistencias
                    val existing = database.sucursalDao().getSucursalById(sucursal.id)
                    if (existing != null) {
                        database.sucursalDao().updateSucursal(sucursal)
                    } else {
                        database.sucursalDao().insertSucursal(sucursal)
                    }
                    count++
                } catch (e: Exception) {
                    Log.e(TAG, "Error procesando sucursal: ${e.message}")
                }
            }
            Log.d(TAG, "Descargadas $count sucursales")
        } catch (e: Exception) {
            Log.e(TAG, "Error descargando sucursales: ${e.message}")
        }
    }

    private suspend fun downloadEncargados() {
        try {
            val snapshot = db.collection(FirebaseSyncManager.COLLECTION_ENCARGADOS).get().await()
            var count = 0
            
            snapshot.documents.forEach { doc ->
                try {
                    val data = doc.data ?: return@forEach
                    val encargado = Encargado(
                        id = (data["id"] as? Number)?.toLong() ?: 0L,
                        username = data["username"] as? String ?: "",
                        nombreCompleto = data["nombreCompleto"] as? String ?: "",
                        passwordHash = data["passwordHash"] as? String ?: "",
                        rol = data["rol"] as? String ?: "ENCARGADO",
                        activo = data["activo"] as? Boolean ?: true,
                        createdAt = (data["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
                    )
                    // UPSERT SEGURO: no usar REPLACE para encargados
                    val existing = database.encargadoDao().getById(encargado.id)
                    if (existing != null) {
                        database.encargadoDao().update(encargado)
                    } else {
                        database.encargadoDao().insert(encargado)
                    }
                    count++
                } catch (e: Exception) {
                    Log.e(TAG, "Error procesando encargado: ${e.message}")
                }
            }
            Log.d(TAG, "Descargados $count encargados")
        } catch (e: Exception) {
            Log.e(TAG, "Error descargando encargados: ${e.message}")
        }
    }

    private suspend fun downloadEncargadoSucursales() {
        try {
            val snapshot = db.collection(FirebaseSyncManager.COLLECTION_ENCARGADO_SUCURSALES).get().await()
            var count = 0
            var skipped = 0
            
            snapshot.documents.forEach { doc ->
                try {
                    val data = doc.data ?: return@forEach
                    val encargadoId = (data["encargadoId"] as? Number)?.toLong() ?: 0L
                    val sucursalId = (data["sucursalId"] as? Number)?.toLong() ?: 0L
                    
                    // Verificar que encargado y sucursal existen
                    val encargadoExiste = database.encargadoDao().getById(encargadoId) != null
                    val sucursalExiste = database.sucursalDao().getSucursalById(sucursalId) != null
                    
                    if (!encargadoExiste || !sucursalExiste) {
                        skipped++
                        Log.w(TAG, "Asignación E$encargadoId-S$sucursalId omitida: encargado=$encargadoExiste sucursal=$sucursalExiste")
                        return@forEach
                    }
                    
                    val asignacion = EncargadoSucursal(
                        encargadoId = encargadoId,
                        sucursalId = sucursalId
                    )
                    database.encargadoSucursalDao().insertAll(asignacion)
                    count++
                } catch (e: Exception) {
                    Log.e(TAG, "Error procesando asignación: ${e.message}")
                }
            }
            Log.d(TAG, "Descargadas $count asignaciones (omitidas $skipped sin FK válida)")
        } catch (e: Exception) {
            Log.e(TAG, "Error descargando asignaciones: ${e.message}")
        }
    }

    private suspend fun downloadTrabajadores() {
        try {
            val snapshot = db.collection(FirebaseSyncManager.COLLECTION_TRABAJADORES).get().await()
            var count = 0
            var skipped = 0
            
            // Obtener IDs de sucursales existentes
            val sucursalesExistentes = database.sucursalDao().getAllSucursalesList().map { it.id }.toSet()
            
            snapshot.documents.forEach { doc ->
                try {
                    val data = doc.data ?: return@forEach
                    val sucursalId = (data["sucursalId"] as? Number)?.toLong() ?: 0L
                    
                    // Verificar que la sucursal existe
                    if (sucursalId !in sucursalesExistentes) {
                        skipped++
                        return@forEach
                    }
                    
                    val trabajador = Trabajador(
                        id = (data["id"] as? Number)?.toLong() ?: 0L,
                        nombreCompleto = data["nombreCompleto"] as? String ?: "",
                        sucursalId = sucursalId
                    )
                    // UPSERT SEGURO: no usar REPLACE porque CASCADE borra asistencias
                    val existing = database.trabajadorDao().getTrabajadorById(trabajador.id)
                    if (existing != null) {
                        database.trabajadorDao().updateTrabajador(trabajador)
                    } else {
                        database.trabajadorDao().insertTrabajador(trabajador)
                    }
                    count++
                } catch (e: Exception) {
                    Log.e(TAG, "Error procesando trabajador: ${e.message}")
                }
            }
            Log.d(TAG, "Descargados $count trabajadores (omitidos $skipped sin sucursal válida)")
        } catch (e: Exception) {
            Log.e(TAG, "Error descargando trabajadores: ${e.message}")
        }
    }

    private suspend fun downloadAsistencias() {
        try {
            val snapshot = db.collection(FirebaseSyncManager.COLLECTION_ASISTENCIAS).get().await()
            var count = 0
            var skipped = 0
            
            // Obtener IDs de trabajadores existentes
            val trabajadoresExistentes = database.trabajadorDao().getAllTrabajadoresList().map { it.id }.toSet()
            
            snapshot.documents.forEach { doc ->
                try {
                    val data = doc.data ?: return@forEach
                    val trabajadorId = (data["trabajadorId"] as? Number)?.toLong() ?: 0L
                    
                    // Verificar que el trabajador existe
                    if (trabajadorId !in trabajadoresExistentes) {
                        skipped++
                        return@forEach
                    }
                    
                    val asistencia = Asistencia(
                        id = (data["id"] as? Number)?.toLong() ?: 0L,
                        trabajadorId = trabajadorId,
                        fecha = data["fecha"] as? String ?: "",
                        horaEntrada = data["horaEntrada"] as? String ?: "",
                        fechaSalida = data["fechaSalida"] as? String,
                        horaSalida = data["horaSalida"] as? String,
                        horasExtra = (data["horasExtra"] as? Number)?.toDouble(),
                        estado = data["estado"] as? String ?: "EN_CURSO"
                    )
                    // UPSERT SEGURO para asistencias
                    val existing = database.asistenciaDao().getAsistenciaById(asistencia.id)
                    if (existing != null) {
                        database.asistenciaDao().updateAsistencia(asistencia)
                    } else {
                        database.asistenciaDao().insertAsistencia(asistencia)
                    }
                    count++
                } catch (e: Exception) {
                    Log.e(TAG, "Error procesando asistencia: ${e.message}")
                }
            }
            Log.d(TAG, "Descargadas $count asistencias (omitidas $skipped sin trabajador válido)")
        } catch (e: Exception) {
            Log.e(TAG, "Error descargando asistencias: ${e.message}")
        }
    }
}
