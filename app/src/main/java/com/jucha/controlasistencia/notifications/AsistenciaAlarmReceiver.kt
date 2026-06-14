package com.jucha.controlasistencia.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.WorkManager
import com.jucha.controlasistencia.MainActivity
import com.jucha.controlasistencia.R
import com.jucha.controlasistencia.data.database.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AsistenciaAlarmReceiver : BroadcastReceiver() {

    companion object {
        const val CHANNEL_ID_ALERTA = "asistencia_alerta_v2"
        const val CHANNEL_NAME_ALERTA = "Alertas de asistencia"
        const val CHANNEL_ID_ESTADO = "asistencia_estado_v2"
        const val CHANNEL_NAME_ESTADO = "Estado de asistencia"
        private const val NOTIF_ID_TODO_EN_ORDEN = 8888
        private val VIBRACION_ALERTA = longArrayOf(0, 400, 150, 400, 150, 600)
    }

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Cancelar el antiguo job de WorkManager si aún existiera
                WorkManager.getInstance(context).cancelUniqueWork("registros_abiertos_reminder")

                if (tienePermisoNotificaciones(context)) {
                    crearCanalesSiEsNecesario(context)
                    mostrarNotificaciones(context)
                }
            } finally {
                // Programar la siguiente alarma exacta antes de terminar
                AlarmScheduler.programarProximaAlarma(context)
                pendingResult.finish()
            }
        }
    }

    private suspend fun mostrarNotificaciones(context: Context) {
        val database = AppDatabase.getDatabase(context)
        val asistenciaDao = database.asistenciaDao()
        val sucursalDao = database.sucursalDao()

        val sucursalesConAbiertos = asistenciaDao.getSucursalesConRegistrosAbiertos().toSet()
        val notificationManager = NotificationManagerCompat.from(context)

        if (sucursalesConAbiertos.isEmpty()) {
            notificationManager.cancel(NOTIF_ID_TODO_EN_ORDEN)
            notificationManager.notify(NOTIF_ID_TODO_EN_ORDEN, buildNotifTodoEnOrden(context))
        } else {
            notificationManager.cancel(NOTIF_ID_TODO_EN_ORDEN)
            sucursalesConAbiertos.forEach { sucursalId ->
                val sucursal = sucursalDao.getSucursalById(sucursalId)
                val nombre = sucursal?.nombre ?: "Proyecto $sucursalId"
                val cantidad = asistenciaDao.countRegistrosAbiertosPorSucursal(sucursalId)
                val notif = buildNotifAlerta(context, sucursalId, nombre, cantidad)
                notificationManager.notify(notificationId(sucursalId), notif)
            }
        }
    }

    private fun buildNotifAlerta(
        context: Context,
        sucursalId: Long,
        nombre: String,
        cantidad: Int
    ): android.app.Notification {
        val pendingIntent = buildAppIntent(context, sucursalId.toInt())
        val titulo = "Registros sin cerrar"
        val resumen = if (cantidad == 1)
            "$nombre — 1 registro sin cerrar"
        else
            "$nombre — $cantidad registros sin cerrar"
        val detalle = if (cantidad == 1)
            "El proyecto \"$nombre\" tiene 1 turno abierto. Recuerda marcar la salida antes de que se haga tarde."
        else
            "El proyecto \"$nombre\" tiene $cantidad turnos abiertos. Revísalos y marca las salidas pendientes."

        return NotificationCompat.Builder(context, CHANNEL_ID_ALERTA)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(titulo)
            .setContentText(resumen)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(titulo)
                    .bigText(detalle)
                    .setSummaryText("Control de Asistencia")
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setColor(Color.parseColor("#E53935"))
            .setColorized(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setVibrate(VIBRACION_ALERTA)
            .setLights(Color.RED, 800, 400)
            .setContentIntent(pendingIntent)
            .addAction(R.drawable.ic_notification, "Abrir app", pendingIntent)
            .setAutoCancel(false)
            .build()
    }

    private fun buildNotifTodoEnOrden(context: Context): android.app.Notification {
        val pendingIntent = buildAppIntent(context, 0)
        return NotificationCompat.Builder(context, CHANNEL_ID_ESTADO)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Control de Asistencia")
            .setContentText("No hay registros abiertos en este momento.")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle("Todo en orden")
                    .bigText("No hay registros abiertos. Si alguien quedó con el turno activo, este es tu recordatorio de verificar.")
                    .setSummaryText("Control de Asistencia")
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setColor(Color.parseColor("#43A047"))
            .setColorized(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
    }

    private fun buildAppIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun tienePermisoNotificaciones(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun crearCanalesSiEsNecesario(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (manager.getNotificationChannel(CHANNEL_ID_ALERTA) == null) {
            NotificationChannel(CHANNEL_ID_ALERTA, CHANNEL_NAME_ALERTA, NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Alertas urgentes por registros de asistencia sin cerrar"
                enableLights(true)
                lightColor = Color.RED
                enableVibration(true)
                vibrationPattern = VIBRACION_ALERTA
            }.also { manager.createNotificationChannel(it) }
        }

        if (manager.getNotificationChannel(CHANNEL_ID_ESTADO) == null) {
            NotificationChannel(CHANNEL_ID_ESTADO, CHANNEL_NAME_ESTADO, NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Recordatorio de estado cuando no hay registros abiertos"
            }.also { manager.createNotificationChannel(it) }
        }
    }

    private fun notificationId(sucursalId: Long) = (10000 + (sucursalId % Int.MAX_VALUE)).toInt()
}
