package com.example.recordatoriosapp

data class CrearRecordatorioUiState(
    val titulo: String = "",
    val descripcion: String = "",
    val prioridad: Prioridad = Prioridad.Media,
    val errorTitulo: String? = null,
    val enviando: Boolean = false,
    val guardado: Boolean = false,
    val errorGeneral: String? = null
)

sealed interface ListaRecordatoriosUiState {
    object Cargando : ListaRecordatoriosUiState
    object Vacia : ListaRecordatoriosUiState
    data class ConDatos(val recordatorios: List<Recordatorio>) : ListaRecordatoriosUiState
    data class Error(val mensaje: String) : ListaRecordatoriosUiState
}

// Estado de sincronizacion con Firebase
data class SyncUiState(
    val sincronizando: Boolean = false,
    val mensaje: String? = null,
    val esError: Boolean = false
)

// Estado de autenticacion
data class AuthUiState(
    val email: String = "",
    val password: String = "",
    val esRegistro: Boolean = false,
    val cargando: Boolean = false,
    val usuarioEmail: String? = null,
    val usuarioUid: String? = null,
    val error: String? = null
) {
    val sesionActiva: Boolean get() = usuarioUid != null
}