package com.jucha.controlasistencia.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sucursal")
data class Sucursal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val direccion: String? = null
)