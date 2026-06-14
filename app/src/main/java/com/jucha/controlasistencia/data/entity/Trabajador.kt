package com.jucha.controlasistencia.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "trabajador",
    foreignKeys = [
        ForeignKey(
            entity = Sucursal::class,
            parentColumns = ["id"],
            childColumns = ["sucursalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sucursalId"])]
)
data class Trabajador(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombreCompleto: String,
    val sucursalId: Long
)