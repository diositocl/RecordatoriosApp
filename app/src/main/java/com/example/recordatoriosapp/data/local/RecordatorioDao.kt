package com.example.recordatoriosapp.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface RecordatorioDao {

    // Listado completo por usuario
    @Query("SELECT * FROM recordatorios WHERE user_id = :userId AND sync_status != 'PENDING_DELETE' ORDER BY fecha_creacion DESC")
    fun observeAll(userId: String): Flow<List<RecordatorioEntity>>

    // Detalle por ID
    @Query("SELECT * FROM recordatorios WHERE id = :id")
    fun observeById(id: String): Flow<RecordatorioEntity?>

    // Filtro por prioridad y usuario
    @Query("SELECT * FROM recordatorios WHERE user_id = :userId AND prioridad = :prioridad AND sync_status != 'PENDING_DELETE' ORDER BY fecha_creacion DESC")
    fun observeByPrioridad(userId: String, prioridad: String): Flow<List<RecordatorioEntity>>

    // Consultas para sincronizacion
    @Query("SELECT * FROM recordatorios WHERE id = :id")
    suspend fun findById(id: String): RecordatorioEntity?

    @Query("SELECT * FROM recordatorios WHERE user_id = :userId AND (sync_status = 'PENDING' OR sync_status = 'PENDING_DELETE') ORDER BY updated_at ASC")
    suspend fun findPendingSync(userId: String): List<RecordatorioEntity>

    @Upsert
    suspend fun save(recordatorio: RecordatorioEntity)

    @Upsert
    suspend fun saveAll(recordatorios: List<RecordatorioEntity>)

    @Query("UPDATE recordatorios SET completado = :completado, updated_at = :updatedAt, sync_status = 'PENDING' WHERE id = :id")
    suspend fun updateCompletado(id: String, completado: Boolean, updatedAt: Long)

    @Query("DELETE FROM recordatorios WHERE id = :id")
    suspend fun deleteById(id: String)

    @Delete
    suspend fun delete(recordatorio: RecordatorioEntity)

    // Limpia datos locales al cerrar sesion
    @Query("DELETE FROM recordatorios")
    suspend fun clearAll()
}