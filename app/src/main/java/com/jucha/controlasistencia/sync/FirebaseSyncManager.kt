
package com.jucha.controlasistencia.sync

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.jucha.controlasistencia.data.entity.*
import kotlinx.coroutines.tasks.await

/**
 * Gestor de sincronización entre Room (local) y Firestore (nube)
 * Permite sincronización bidireccional en tiempo real
 */
class FirebaseSyncManager {
    private val db: FirebaseFirestore = Firebase.firestore
    private val TAG = "FirebaseSync"

    companion object {
        // Nombres de colecciones en Firestore
        const val COLLECTION_SUCURSALES = "sucursales"
        const val COLLECTION_TRABAJADORES = "trabajadores"
        const val COLLECTION_ASISTENCIAS = "asistencias"
        const val COLLECTION_ENCARGADOS = "encargados"
        const val COLLECTION_ENCARGADO_SUCURSALES = "encargado_sucursales"
    }

    // ==================== SUCURSALES ====================
    
    suspend fun uploadSucursal(sucursal: Sucursal) {
        try {
            db.collection(COLLECTION_SUCURSALES)
                .document(sucursal.id.toString())
                .set(sucursal.toMap())
                .await()
            Log.d(TAG, "Sucursal ${sucursal.nombre} subida a Firestore")
        } catch (e: Exception) {
            Log.e(TAG, "Error al subir sucursal: ${e.message}")
        }
    }

    suspend fun deleteSucursal(sucursalId: Long) {
        // Cada paso tiene su propio try-catch: un fallo parcial no detiene el resto.

        // 1) Eliminar asignaciones encargado-sucursal
        try {
            val asignacionesSnapshot = db.collection(COLLECTION_ENCARGADO_SUCURSALES)
                .whereEqualTo("sucursalId", sucursalId)
                .get()
                .await()
            asignacionesSnapshot.documents.forEach { doc ->
                try { doc.reference.delete().await() }
                catch (e: Exception) { Log.e(TAG, "Error borrando asignación: ${e.message}") }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error consultando asignaciones de sucursal $sucursalId: ${e.message}")
        }

        // 2) Buscar trabajadores del proyecto
        val trabajadoresSnapshot = try {
            db.collection(COLLECTION_TRABAJADORES)
                .whereEqualTo("sucursalId", sucursalId)
                .get()
                .await()
        } catch (e: Exception) {
            Log.e(TAG, "Error consultando trabajadores de sucursal $sucursalId: ${e.message}")
            null
        }

        // 3) Por cada trabajador: borrar sus asistencias y luego borrarlo
        trabajadoresSnapshot?.documents?.forEach { trabajadorDoc ->
            val trabajadorId = (trabajadorDoc.get("id") as? Number)?.toLong() ?: return@forEach

            try {
                val asistenciasSnapshot = db.collection(COLLECTION_ASISTENCIAS)
                    .whereEqualTo("trabajadorId", trabajadorId)
                    .get()
                    .await()
                asistenciasSnapshot.documents.forEach { asistenciaDoc ->
                    try { asistenciaDoc.reference.delete().await() }
                    catch (e: Exception) { Log.e(TAG, "Error borrando asistencia: ${e.message}") }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error consultando asistencias del trabajador $trabajadorId: ${e.message}")
            }

            try { trabajadorDoc.reference.delete().await() }
            catch (e: Exception) { Log.e(TAG, "Error borrando trabajador $trabajadorId: ${e.message}") }
        }

        // 4) Finalmente eliminar el proyecto
        try {
            db.collection(COLLECTION_SUCURSALES)
                .document(sucursalId.toString())
                .delete()
                .await()
            Log.d(TAG, "Sucursal $sucursalId eliminada en cascada de Firestore")
        } catch (e: Exception) {
            Log.e(TAG, "Error al eliminar sucursal $sucursalId: ${e.message}")
        }
    }

    // ==================== TRABAJADORES ====================
    
    suspend fun uploadTrabajador(trabajador: Trabajador) {
        try {
            db.collection(COLLECTION_TRABAJADORES)
                .document(trabajador.id.toString())
                .set(trabajador.toMap())
                .await()
            Log.d(TAG, "Trabajador ${trabajador.nombreCompleto} subido a Firestore")
        } catch (e: Exception) {
            Log.e(TAG, "Error al subir trabajador: ${e.message}")
        }
    }

    suspend fun deleteTrabajador(trabajadorId: Long) {
        // Primero borrar todas las asistencias del trabajador en Firestore
        try {
            val asistenciasSnapshot = db.collection(COLLECTION_ASISTENCIAS)
                .whereEqualTo("trabajadorId", trabajadorId)
                .get()
                .await()
            asistenciasSnapshot.documents.forEach { doc ->
                try { doc.reference.delete().await() }
                catch (e: Exception) { Log.e(TAG, "Error borrando asistencia del trabajador $trabajadorId: ${e.message}") }
            }
            Log.d(TAG, "Asistencias del trabajador $trabajadorId eliminadas de Firestore")
        } catch (e: Exception) {
            Log.e(TAG, "Error consultando asistencias del trabajador $trabajadorId: ${e.message}")
        }

        // Luego borrar el trabajador
        try {
            db.collection(COLLECTION_TRABAJADORES)
                .document(trabajadorId.toString())
                .delete()
                .await()
            Log.d(TAG, "Trabajador $trabajadorId eliminado de Firestore")
        } catch (e: Exception) {
            Log.e(TAG, "Error al eliminar trabajador $trabajadorId: ${e.message}")
        }
    }

    // ==================== ASISTENCIAS ====================
    
    suspend fun uploadAsistencia(asistencia: Asistencia) {
        try {
            db.collection(COLLECTION_ASISTENCIAS)
                .document(asistencia.id.toString())
                .set(asistencia.toMap())
                .await()
            Log.d(TAG, "Asistencia ${asistencia.id} subida a Firestore")
        } catch (e: Exception) {
            Log.e(TAG, "Error al subir asistencia: ${e.message}")
        }
    }

    suspend fun deleteAsistencia(asistenciaId: Long) {
        try {
            db.collection(COLLECTION_ASISTENCIAS)
                .document(asistenciaId.toString())
                .delete()
                .await()
            Log.d(TAG, "Asistencia $asistenciaId eliminada de Firestore")
        } catch (e: Exception) {
            Log.e(TAG, "Error al eliminar asistencia: ${e.message}")
        }
    }

    // ==================== ENCARGADOS ====================
    
    suspend fun uploadEncargado(encargado: Encargado) {
        try {
            db.collection(COLLECTION_ENCARGADOS)
                .document(encargado.id.toString())
                .set(encargado.toMap())
                .await()
            Log.d(TAG, "Encargado ${encargado.username} subido a Firestore")
        } catch (e: Exception) {
            Log.e(TAG, "Error al subir encargado: ${e.message}")
        }
    }

    suspend fun deleteEncargado(encargadoId: Long) {
        try {
            db.collection(COLLECTION_ENCARGADOS)
                .document(encargadoId.toString())
                .delete()
                .await()
            Log.d(TAG, "Encargado $encargadoId eliminado de Firestore")
        } catch (e: Exception) {
            Log.e(TAG, "Error al eliminar encargado: ${e.message}")
        }
    }

    // ==================== ASIGNACIONES ENCARGADO-SUCURSAL ====================
    
    suspend fun uploadEncargadoSucursal(encargadoSucursal: EncargadoSucursal) {
        try {
            val docId = "${encargadoSucursal.encargadoId}_${encargadoSucursal.sucursalId}"
            db.collection(COLLECTION_ENCARGADO_SUCURSALES)
                .document(docId)
                .set(encargadoSucursal.toMap())
                .await()
            Log.d(TAG, "Asignación encargado-sucursal subida a Firestore")
        } catch (e: Exception) {
            Log.e(TAG, "Error al subir asignación: ${e.message}")
        }
    }

    suspend fun deleteEncargadoSucursalesByEncargado(encargadoId: Long) {
        try {
            val snapshot = db.collection(COLLECTION_ENCARGADO_SUCURSALES)
                .whereEqualTo("encargadoId", encargadoId)
                .get()
                .await()
            
            snapshot.documents.forEach { it.reference.delete().await() }
            Log.d(TAG, "Asignaciones de encargado $encargadoId eliminadas de Firestore")
        } catch (e: Exception) {
            Log.e(TAG, "Error al eliminar asignaciones: ${e.message}")
        }
    }
}

// Extension functions para convertir entidades a Maps (compatibles con Firestore)
fun Sucursal.toMap() = mapOf(
    "id" to id,
    "nombre" to nombre,
    "direccion" to direccion
)

fun Trabajador.toMap() = mapOf(
    "id" to id,
    "nombreCompleto" to nombreCompleto,
    "sucursalId" to sucursalId
)

fun Asistencia.toMap() = mapOf(
    "id" to id,
    "trabajadorId" to trabajadorId,
    "fecha" to fecha,
    "horaEntrada" to horaEntrada,
    "fechaSalida" to fechaSalida,
    "horaSalida" to horaSalida,
    "horasExtra" to horasExtra,
    "estado" to estado
)

fun Encargado.toMap() = mapOf(
    "id" to id,
    "username" to username,
    "nombreCompleto" to nombreCompleto,
    "passwordHash" to passwordHash,
    "rol" to rol,
    "activo" to activo,
    "createdAt" to createdAt
)

fun EncargadoSucursal.toMap() = mapOf(
    "encargadoId" to encargadoId,
    "sucursalId" to sucursalId
)
