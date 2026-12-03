package com.example.recordatoriosapp

import com.example.recordatoriosapp.data.local.RecordatorioDao
import com.example.recordatoriosapp.data.local.SyncStatus
import com.example.recordatoriosapp.data.remote.AuthRepository
import com.example.recordatoriosapp.data.remote.FirestoreReminderRemoteDataSource
import com.example.recordatoriosapp.data.toCloud
import com.example.recordatoriosapp.data.toDomain
import com.example.recordatoriosapp.data.toEntity
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// Resultado de la sincronizacion
sealed interface SyncOutcome {
    data object Exito : SyncOutcome
    data object SinConexion : SyncOutcome
    data object Timeout : SyncOutcome
    data object SinSesion : SyncOutcome
    data object SinPermiso : SyncOutcome
    data object ErrorDatos : SyncOutcome
}

interface RecordatoriosRepository {
    fun observarRecordatorios(): Flow<List<Recordatorio>>
    fun observarPorId(id: String): Flow<Recordatorio?>
    fun observarPorPrioridad(prioridad: Prioridad): Flow<List<Recordatorio>>
    suspend fun obtenerPorId(id: String): Recordatorio?
    suspend fun guardar(recordatorio: Recordatorio): SyncOutcome
    suspend fun cambiarEstado(id: String, completado: Boolean): SyncOutcome
    suspend fun eliminar(id: String): SyncOutcome
    suspend fun sincronizar(): SyncOutcome
    suspend fun limpiarDatosLocales()
    suspend fun probarAccesoOtraCuenta(otroUid: String): SyncOutcome
}

@OptIn(ExperimentalCoroutinesApi::class)
class LocalFirstRecordatoriosRepository(
    private val dao: RecordatorioDao,
    private val remote: FirestoreReminderRemoteDataSource,
    private val authRepository: AuthRepository
) : RecordatoriosRepository {

    private val syncMutex = Mutex()

    override fun observarRecordatorios(): Flow<List<Recordatorio>> {
        return authRepository.observeAuthState().flatMapLatest { user ->
            if (user == null) {
                flowOf(emptyList())
            } else {
                dao.observeAll(user.uid).map { lista -> lista.map { it.toDomain() } }
            }
        }
    }

    override fun observarPorId(id: String): Flow<Recordatorio?> {
        return dao.observeById(id).map { it?.toDomain() }
    }

    override fun observarPorPrioridad(prioridad: Prioridad): Flow<List<Recordatorio>> {
        return authRepository.observeAuthState().flatMapLatest { user ->
            if (user == null) {
                flowOf(emptyList())
            } else {
                dao.observeByPrioridad(user.uid, prioridad.nombre)
                    .map { lista -> lista.map { it.toDomain() } }
            }
        }
    }

    override suspend fun obtenerPorId(id: String): Recordatorio? {
        return dao.findById(id)?.toDomain()
    }

    override suspend fun guardar(recordatorio: Recordatorio): SyncOutcome {
        val userId = authRepository.currentUserId ?: return SyncOutcome.SinSesion
        val existente = dao.findById(recordatorio.id)
        val entidad = recordatorio.toEntity(
            userId = userId,
            remoteId = existente?.remoteId,
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING
        )
        // Guardado local primero
        dao.save(entidad)
        return sincronizar()
    }

    override suspend fun cambiarEstado(id: String, completado: Boolean): SyncOutcome {
        if (authRepository.currentUserId == null) return SyncOutcome.SinSesion
        dao.updateCompletado(
            id = id,
            completado = completado,
            updatedAt = System.currentTimeMillis()
        )
        return sincronizar()
    }

    override suspend fun eliminar(id: String): SyncOutcome {
        if (authRepository.currentUserId == null) return SyncOutcome.SinSesion
        val existente = dao.findById(id) ?: return SyncOutcome.Exito
        if (existente.remoteId == null) {
            dao.deleteById(id)
            return SyncOutcome.Exito
        }
        dao.save(
            existente.copy(
                syncStatus = SyncStatus.PENDING_DELETE,
                updatedAt = System.currentTimeMillis()
            )
        )
        return sincronizar()
    }

    override suspend fun sincronizar(): SyncOutcome = syncMutex.withLock {
        val userId = authRepository.currentUserId ?: return@withLock SyncOutcome.SinSesion
        val pendientes = dao.findPendingSync(userId)

        // 1. Subir cambios y borrados pendientes
        for (entidad in pendientes) {
            if (entidad.syncStatus == SyncStatus.PENDING_DELETE) {
                val res = remote.deleteReminder(userId, entidad.id)
                if (res.isSuccess) {
                    dao.deleteById(entidad.id)
                } else {
                    return@withLock mapearError(res.exceptionOrNull())
                }
            } else {
                val res = remote.saveReminder(userId, entidad.toCloud(userId))
                if (res.isSuccess) {
                    dao.save(
                        entidad.copy(
                            remoteId = entidad.id,
                            syncStatus = SyncStatus.SYNCED
                        )
                    )
                } else {
                    return@withLock mapearError(res.exceptionOrNull())
                }
            }
        }

        // 2. Traer recordatorios de Firestore sin pisar pendientes locales
        val remoteResult = remote.fetchRemindersOnce(userId)
        return@withLock if (remoteResult.isSuccess) {
            val remotos = remoteResult.getOrDefault(emptyList())
            for (cloud in remotos) {
                val local = dao.findById(cloud.id)
                if (local == null || local.syncStatus == SyncStatus.SYNCED) {
                    dao.save(cloud.toEntity(userId))
                }
            }
            SyncOutcome.Exito
        } else {
            mapearError(remoteResult.exceptionOrNull())
        }
    }

    override suspend fun limpiarDatosLocales() {
        dao.clearAll()
    }

    // Prueba de seguridad: intenta leer recordatorios de otro usuario
    override suspend fun probarAccesoOtraCuenta(otroUid: String): SyncOutcome {
        val res = remote.fetchRemindersOnce(otroUid)
        return if (res.isSuccess) {
            SyncOutcome.Exito
        } else {
            mapearError(res.exceptionOrNull())
        }
    }

    private fun mapearError(error: Throwable?): SyncOutcome {
        val firestoreError = error as? FirebaseFirestoreException
        return when (firestoreError?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED -> SyncOutcome.SinPermiso
            FirebaseFirestoreException.Code.UNAUTHENTICATED -> SyncOutcome.SinSesion
            FirebaseFirestoreException.Code.UNAVAILABLE -> SyncOutcome.SinConexion
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> SyncOutcome.Timeout
            else -> SyncOutcome.ErrorDatos
        }
    }
}