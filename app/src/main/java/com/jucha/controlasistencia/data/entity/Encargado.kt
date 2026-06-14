package com.jucha.controlasistencia.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "encargado")
data class Encargado(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val username: String,
    val nombreCompleto: String,
    val passwordHash: String,
    val rol: String, // "ADMIN" or "ENCARGADO"
    val activo: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
