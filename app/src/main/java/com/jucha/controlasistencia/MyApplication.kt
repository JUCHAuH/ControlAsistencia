package com.jucha.controlasistencia

import android.app.Application
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.jucha.controlasistencia.data.database.AppDatabase
import com.jucha.controlasistencia.notifications.AlarmScheduler
import com.jucha.controlasistencia.sync.FirebaseSyncManager
import com.jucha.controlasistencia.sync.FirebaseDownloadSync
import com.jucha.controlasistencia.sync.FirestoreListeners
import com.jucha.controlasistencia.iu.login.LoginActivity
import com.jucha.controlasistencia.utils.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MyApplication : Application() {
    companion object {
        @Volatile
        private var accountStatusListener: ListenerRegistration? = null

        fun startAccountStatusGuard(context: Context) {
            val appContext = context.applicationContext
            val sessionManager = SessionManager(appContext)
            val encargadoId = sessionManager.getEncargadoId()

            if (!sessionManager.isLoggedIn() || encargadoId <= 0L) {
                accountStatusListener?.remove()
                accountStatusListener = null
                return
            }

            accountStatusListener?.remove()
            accountStatusListener = Firebase.firestore
                .collection(FirebaseSyncManager.COLLECTION_ENCARGADOS)
                .document(encargadoId.toString())
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.e("MyApplication", "Error validando estado de cuenta: ${error.message}")
                        return@addSnapshotListener
                    }

                    val activo = snapshot?.getBoolean("activo")
                    if (activo == false) {
                        Log.w("MyApplication", "Cuenta inactiva detectada. Cerrando sesión.")
                        sessionManager.logout()

                        val intent = Intent(appContext, LoginActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        }
                        appContext.startActivity(intent)
                    }
                }
        }
    }

    override fun onCreate() {
        super.onCreate()
        try {
            // Inicializar Firebase
            FirebaseApp.initializeApp(this)
            Log.d("MyApplication", "✅ Firebase inicializado")
            
            val database = AppDatabase.getDatabase(this)
            
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    // PASO 1: SIEMPRE descargar datos de Firebase al iniciar
                    // Usa UPSERT seguro (check + update/insert) que NO dispara CASCADE
                    Log.d("MyApplication", "⬇️ Sincronizando datos desde Firebase...")
                    val downloader = FirebaseDownloadSync(database)
                    downloader.downloadAllData()
                    Log.d("MyApplication", "✅ Sincronización completada")
                } catch (e: Exception) {
                    Log.e("MyApplication", "Error sincronizando: ${e.message}")
                }
                
                // PASO 2: Iniciar listeners DESPUÉS de la descarga
                try {
                    val listeners = FirestoreListeners.getInstance(database)
                    listeners.startListening()
                    Log.d("MyApplication", "✅ Listeners iniciados")
                } catch (e: Exception) {
                    Log.e("MyApplication", "Error iniciando listeners: ${e.message}")
                }
            }

            startAccountStatusGuard(this)
            AlarmScheduler.programarProximaAlarma(this)

        } catch (e: Exception) {
            Log.e("MyApplication", "Error inicializando: ${e.message}", e)
        }
    }
}
