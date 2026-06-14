package com.jucha.controlasistencia.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object AlarmScheduler {

    private val HORAS_ALARMA = intArrayOf(18, 19, 20, 21, 22)

    fun programarProximaAlarma(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val proximaHora = calcularProximaHora() ?: return
        val pendingIntent = buildPendingIntent(context)

        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP, proximaHora, pendingIntent
                    )
                } else {
                    // Sin permiso de exactitud: usar best-effort (puede llegar ~15 min tarde)
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP, proximaHora, pendingIntent
                    )
                }
            }
            else -> alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP, proximaHora, pendingIntent
            )
        }
    }

    fun cancelarAlarmas(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(buildPendingIntent(context))
    }

    private fun calcularProximaHora(): Long? {
        val ahora = Calendar.getInstance()
        val cal = Calendar.getInstance().apply {
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        for (hora in HORAS_ALARMA) {
            cal.set(Calendar.HOUR_OF_DAY, hora)
            if (cal.timeInMillis > ahora.timeInMillis) {
                return cal.timeInMillis
            }
        }

        // Todas las horas de hoy ya pasaron → mañana a las 18:00
        cal.add(Calendar.DAY_OF_YEAR, 1)
        cal.set(Calendar.HOUR_OF_DAY, 18)
        return cal.timeInMillis
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, AsistenciaAlarmReceiver::class.java)
        return PendingIntent.getBroadcast(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
