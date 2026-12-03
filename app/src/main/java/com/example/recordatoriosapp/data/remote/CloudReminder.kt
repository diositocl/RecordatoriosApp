package com.example.recordatoriosapp.data.remote

data class CloudReminder(
    val id: String = "",
    val userId: String = "",
    val titulo: String = "",
    val descripcion: String = "",
    val categoria: String = "",
    val prioridad: String = "",
    val completado: Boolean = false,
    val fechaCreacion: Long = 0L,
    val updatedAt: Long = 0L
)