package com.jucha.controlasistencia.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "asistencia",
    foreignKeys = [
        ForeignKey(
            entity = Trabajador::class,
            parentColumns = ["id"],
            childColumns = ["trabajadorId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["trabajadorId"])]
)
data class Asistencia(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trabajadorId: Long,
    val fecha: String, // Format: YYYY-MM-DD (fecha de entrada)
    val horaEntrada: String, // Format: HH:mm
    val fechaSalida: String? = null, // Format: YYYY-MM-DD (puede ser día siguiente)
    val horaSalida: String? = null,
    val horasExtra: Double? = null, // Horas extra trabajadas
    val estado: String // "EN_CURSO", "COMPLETO", "INCOMPLETO"
)