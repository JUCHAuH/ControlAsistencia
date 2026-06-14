package com.jucha.controlasistencia.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "encargado_sucursal",
    primaryKeys = ["encargadoId", "sucursalId"],
    foreignKeys = [
        ForeignKey(
            entity = Encargado::class,
            parentColumns = ["id"],
            childColumns = ["encargadoId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Sucursal::class,
            parentColumns = ["id"],
            childColumns = ["sucursalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["encargadoId"]), Index(value = ["sucursalId"])]
)
data class EncargadoSucursal(
    val encargadoId: Long,
    val sucursalId: Long
)
