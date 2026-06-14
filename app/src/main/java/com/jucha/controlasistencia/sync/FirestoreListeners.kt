package com.jucha.controlasistencia.sync

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.jucha.controlasistencia.data.database.AppDatabase
import com.jucha.controlasistencia.data.entity.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Escucha cambios en Firestore y actualiza Room local
 * Permite sincronización en tiempo real entre dispositivos
 * SINGLETON: solo se inicia una vez para evitar duplicados
 */
class FirestoreListeners private constructor(private val database: AppDatabase) {
    private val db: FirebaseFirestore = Firebase.firestore
    private val TAG = "FirestoreListeners"
    private val scope = CoroutineScope(Dispatchers.IO)
    private var isListening = false

    companion object {
        @Volatile
        private var INSTANCE: FirestoreListeners? = null

        fun getInstance(database: AppDatabase): FirestoreListeners {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: FirestoreListeners(database).also { INSTANCE = it }
            }
        }
    }

    fun startListening() {
        if (isListening) {
            Log.d(TAG, "Listeners ya están activos, ignorando")
            return
        }
        try {
            listenSucursales()
            listenTrabajadores()
            listenAsistencias()
            listenEncargados()
            listenEncargadoSucursales()
            isListening = true
            Log.d(TAG, "✅ Listeners de Firestore iniciados")
        } catch (e: Exception) {
            Log.e(TAG, "Error iniciando listeners: ${e.message}")
        }
    }

    private fun listenSucursales() {
        db.collection(FirebaseSyncManager.COLLECTION_SUCURSALES)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "Error escuchando sucursales: ${error.message}")
                    return@addSnapshotListener
                }

                snapshot?.documentChanges?.forEach { change ->
                    try {
                        val data = change.document.data
                        if (data.isEmpty()) return@forEach
                        
                        val sucursal = Sucursal(
                            id = (data["id"] as? Number)?.toLong() ?: 0L,
                            nombre = data["nombre"] as? String ?: "",
                            direccion = data["direccion"] as? String
                        )

                        scope.launch {
                            try {
                                when (change.type) {
                                    com.google.firebase.firestore.DocumentChange.Type.ADDED,
                                    com.google.firebase.firestore.DocumentChange.Type.MODIFIED -> {
                                        // UPSERT SEGURO: no usar REPLACE porque CASCADE borra hijos
                                        val existing = database.sucursalDao().getSucursalById(sucursal.id)
                                        if (existing != null) {
                                            database.sucursalDao().updateSucursal(sucursal)
                                        } else {
                                            database.sucursalDao().insertSucursal(sucursal)
                                        }
                                        Log.d(TAG, "✅ Sucursal sincronizada: ${sucursal.nombre} (ID: ${sucursal.id})")
                                    }
                                    com.google.firebase.firestore.DocumentChange.Type.REMOVED -> {
                                        database.sucursalDao().deleteSucursal(sucursal)
                                        Log.d(TAG, "❌ Sucursal eliminada: ${sucursal.nombre}")
                                    }
                                }
                            } catch (e: Exception) {
                                Log.e(TAG, "Error sincronizando sucursal: ${e.message}")
                            }
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error parseando sucursal: ${e.message}")
                    }
                }
            }
    }

    private fun listenTrabajadores() {
        db.collection(FirebaseSyncManager.COLLECTION_TRABAJADORES)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "Error escuchando trabajadores: ${error.message}")
                    return@addSnapshotListener
                }

                snapshot?.documentChanges?.forEach { change ->
                    val data = change.document.data
                    val trabajador = Trabajador(
                        id = (data["id"] as? Number)?.toLong() ?: 0L,
                        nombreCompleto = data["nombreCompleto"] as? String ?: "",
                        sucursalId = (data["sucursalId"] as? Number)?.toLong() ?: 0L
                    )

                    scope.launch {
                        try {
                            when (change.type) {
                                com.google.firebase.firestore.DocumentChange.Type.ADDED,
                                com.google.firebase.firestore.DocumentChange.Type.MODIFIED -> {
                                    // Verificar que la sucursal existe antes de insertar
                                    val sucursalExiste = database.sucursalDao().getSucursalById(trabajador.sucursalId) != null
                                    if (sucursalExiste) {
                                        // UPSERT SEGURO: no usar REPLACE porque CASCADE borra asistencias
                                        val existing = database.trabajadorDao().getTrabajadorById(trabajador.id)
                                        if (existing != null) {
                                            database.trabajadorDao().updateTrabajador(trabajador)
                                        } else {
                                            database.trabajadorDao().insertTrabajador(trabajador)
                                        }
                                        Log.d(TAG, "✅ Trabajador sincronizado: ${trabajador.nombreCompleto}")
                                    } else {
                                        Log.w(TAG, "⚠️ Trabajador ${trabajador.nombreCompleto} ignorado: sucursal ${trabajador.sucursalId} no existe")
                                    }
                                }
                                com.google.firebase.firestore.DocumentChange.Type.REMOVED -> {
                                    database.trabajadorDao().deleteTrabajador(trabajador)
                                    Log.d(TAG, "❌ Trabajador eliminado: ${trabajador.nombreCompleto}")
                                }
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Error sincronizando trabajador: ${e.message}")
                        }
                    }
                }
            }
    }

    private fun listenAsistencias() {
        db.collection(FirebaseSyncManager.COLLECTION_ASISTENCIAS)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "Error escuchando asistencias: ${error.message}")
                    return@addSnapshotListener
                }

                snapshot?.documentChanges?.forEach { change ->
                    val data = change.document.data
                    val asistencia = Asistencia(
                        id = (data["id"] as? Number)?.toLong() ?: 0L,
                        trabajadorId = (data["trabajadorId"] as? Number)?.toLong() ?: 0L,
                        fecha = data["fecha"] as? String ?: "",
                        horaEntrada = data["horaEntrada"] as? String ?: "",
                        fechaSalida = data["fechaSalida"] as? String,
                        horaSalida = data["horaSalida"] as? String,
                        horasExtra = (data["horasExtra"] as? Number)?.toDouble(),
                        estado = data["estado"] as? String ?: "EN_CURSO"
                    )

                    scope.launch {
                        try {
                            when (change.type) {
                                com.google.firebase.firestore.DocumentChange.Type.ADDED,
                                com.google.firebase.firestore.DocumentChange.Type.MODIFIED -> {
                                    // Verificar FK: trabajador debe existir
                                    val trabajadorExiste = database.trabajadorDao().getTrabajadorById(asistencia.trabajadorId) != null
                                    if (trabajadorExiste) {
                                        // UPSERT SEGURO para asistencias
                                        val existing = database.asistenciaDao().getAsistenciaById(asistencia.id)
                                        if (existing != null) {
                                            database.asistenciaDao().updateAsistencia(asistencia)
                                        } else {
                                            database.asistenciaDao().insertAsistencia(asistencia)
                                        }
                                        Log.d(TAG, "✅ Asistencia sincronizada: ${asistencia.id}")
                                    } else {
                                        Log.w(TAG, "⚠️ Asistencia ${asistencia.id} omitida: trabajador ${asistencia.trabajadorId} no existe")
                                    }
                                }
                                com.google.firebase.firestore.DocumentChange.Type.REMOVED -> {
                                    database.asistenciaDao().deleteById(asistencia.id)
                                    Log.d(TAG, "❌ Asistencia eliminada: ${asistencia.id}")
                                }
                            }
                        } catch (e: Exception) {
                            Log.w(TAG, "⚠️ Error sincronizando asistencia: ${e.message}")
                        }
                    }
                }
            }
    }

    private fun listenEncargados() {
        db.collection(FirebaseSyncManager.COLLECTION_ENCARGADOS)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "Error escuchando encargados: ${error.message}")
                    return@addSnapshotListener
                }

                snapshot?.documentChanges?.forEach { change ->
                    val data = change.document.data
                    val encargado = Encargado(
                        id = (data["id"] as? Number)?.toLong() ?: 0L,
                        username = data["username"] as? String ?: "",
                        nombreCompleto = data["nombreCompleto"] as? String ?: "",
                        passwordHash = data["passwordHash"] as? String ?: "",
                        rol = data["rol"] as? String ?: "ENCARGADO",
                        activo = data["activo"] as? Boolean ?: true,
                        createdAt = (data["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
                    )

                    scope.launch {
                        try {
                            when (change.type) {
                                com.google.firebase.firestore.DocumentChange.Type.ADDED,
                                com.google.firebase.firestore.DocumentChange.Type.MODIFIED -> {
                                    // UPSERT SEGURO: no usar REPLACE para encargados
                                    val existing = database.encargadoDao().getById(encargado.id)
                                    if (existing != null) {
                                        database.encargadoDao().update(encargado)
                                    } else {
                                        database.encargadoDao().insert(encargado)
                                    }
                                    Log.d(TAG, "✅ Encargado sincronizado: ${encargado.username}")
                                }
                                com.google.firebase.firestore.DocumentChange.Type.REMOVED -> {
                                    database.encargadoDao().delete(encargado)
                                    Log.d(TAG, "❌ Encargado eliminado: ${encargado.username}")
                                }
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Error sincronizando encargado: ${e.message}")
                        }
                    }
                }
            }
    }

    private fun listenEncargadoSucursales() {
        db.collection(FirebaseSyncManager.COLLECTION_ENCARGADO_SUCURSALES)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "Error escuchando asignaciones: ${error.message}")
                    return@addSnapshotListener
                }

                snapshot?.documentChanges?.forEach { change ->
                    val data = change.document.data
                    val asignacion = EncargadoSucursal(
                        encargadoId = (data["encargadoId"] as? Number)?.toLong() ?: 0L,
                        sucursalId = (data["sucursalId"] as? Number)?.toLong() ?: 0L
                    )

                    scope.launch {
                        try {
                            when (change.type) {
                                com.google.firebase.firestore.DocumentChange.Type.ADDED -> {
                                    // Verificar FK antes de insertar
                                    val encargadoExiste = database.encargadoDao().getById(asignacion.encargadoId) != null
                                    val sucursalExiste = database.sucursalDao().getSucursalById(asignacion.sucursalId) != null
                                    if (encargadoExiste && sucursalExiste) {
                                        database.encargadoSucursalDao().insertAll(asignacion)
                                        Log.d(TAG, "✅ Asignación sincronizada: E${asignacion.encargadoId}-S${asignacion.sucursalId}")
                                    } else {
                                        Log.w(TAG, "⚠️ Asignación omitida E${asignacion.encargadoId}-S${asignacion.sucursalId}: encargado=$encargadoExiste sucursal=$sucursalExiste")
                                    }
                                }
                                com.google.firebase.firestore.DocumentChange.Type.REMOVED -> {
                                    database.encargadoSucursalDao().deleteByEncargadoAndSucursal(
                                        asignacion.encargadoId,
                                        asignacion.sucursalId
                                    )
                                    Log.d(TAG, "❌ Asignación E${asignacion.encargadoId}-S${asignacion.sucursalId} eliminada de Room")
                                }
                                else -> {}
                            }
                        } catch (e: Exception) {
                            // Ignorar errores de foreign key - los datos llegarán eventualmente
                            Log.w(TAG, "⚠️ Error insertando asignación (probablemente faltan encargado/sucursal): ${e.message}")
                        }
                    }
                }
            }
    }
}
