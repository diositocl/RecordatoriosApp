package com.example.recordatoriosapp.data

import com.example.recordatoriosapp.Estado
import com.example.recordatoriosapp.Prioridad
import com.example.recordatoriosapp.Recordatorio
import com.example.recordatoriosapp.data.local.RecordatorioEntity
import com.example.recordatoriosapp.data.local.SyncStatus
import com.example.recordatoriosapp.data.remote.CloudReminder
import com.example.recordatoriosapp.data.remote.RecordatorioDto

// Texto a Prioridad
private fun String.toPrioridad(): Prioridad = when (this) {
    Prioridad.Alta.nombre -> Prioridad.Alta
    Prioridad.Baja.nombre -> Prioridad.Baja
    else -> Prioridad.Media
}

// Entity -> Dominio
fun RecordatorioEntity.toDomain(): Recordatorio {
    return Recordatorio(
        id = id,
        titulo = titulo,
        categoria = categoria,
        prioridad = prioridad.toPrioridad(),
        estado = if (completado) Estado.Completada else Estado.Pendiente,
        descripcion = descripcion.ifBlank { null },
        fechaCreacion = fechaCreacion,
        syncStatus = syncStatus
    )
}

// Dominio -> Entity
fun Recordatorio.toEntity(
    userId: String = "",
    remoteId: String? = null,
    updatedAt: Long = System.currentTimeMillis(),
    syncStatus: SyncStatus = this.syncStatus
): RecordatorioEntity {
    return RecordatorioEntity(
        id = id,
        userId = userId,
        remoteId = remoteId,
        titulo = titulo,
        descripcion = descripcion.orEmpty(),
        categoria = categoria,
        prioridad = prioridad.nombre,
        completado = estado is Estado.Completada,
        fechaCreacion = fechaCreacion,
        updatedAt = updatedAt,
        syncStatus = syncStatus
    )
}

// Entity -> Firestore
fun RecordatorioEntity.toCloud(userId: String): CloudReminder {
    return CloudReminder(
        id = id,
        userId = userId,
        titulo = titulo,
        descripcion = descripcion,
        categoria = categoria,
        prioridad = prioridad,
        completado = completado,
        fechaCreacion = fechaCreacion,
        updatedAt = updatedAt
    )
}

// Firestore -> Entity
fun CloudReminder.toEntity(userId: String): RecordatorioEntity {
    return RecordatorioEntity(
        id = id,
        userId = userId,
        remoteId = id,
        titulo = titulo,
        descripcion = descripcion,
        categoria = categoria,
        prioridad = prioridad,
        completado = completado,
        fechaCreacion = fechaCreacion,
        updatedAt = updatedAt,
        syncStatus = SyncStatus.SYNCED
    )
}

// Entity -> DTO
fun RecordatorioEntity.toDto(): RecordatorioDto {
    return RecordatorioDto(
        id = id,
        titulo = titulo,
        descripcion = descripcion,
        categoria = categoria,
        prioridad = prioridad,
        completado = completado,
        fechaCreacion = fechaCreacion,
        updatedAt = updatedAt
    )
}

// DTO -> Entity
fun RecordatorioDto.toEntity(userId: String = ""): RecordatorioEntity {
    return RecordatorioEntity(
        id = id,
        userId = userId,
        remoteId = id,
        titulo = titulo,
        descripcion = descripcion,
        categoria = categoria,
        prioridad = prioridad,
        completado = completado,
        fechaCreacion = fechaCreacion,
        updatedAt = updatedAt,
        syncStatus = SyncStatus.SYNCED
    )
}