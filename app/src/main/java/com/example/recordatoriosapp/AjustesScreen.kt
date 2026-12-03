package com.example.recordatoriosapp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.recordatoriosapp.data.OrdenRecordatorio
import com.example.recordatoriosapp.data.UserPreferences

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AjustesScreen(
    preferences: UserPreferences,
    usuarioEmail: String,
    usuarioUid: String,
    mensajeSync: String?,
    onModoOscuroChange: (Boolean) -> Unit,
    onMostrarCompletadosChange: (Boolean) -> Unit,
    onOrdenChange: (OrdenRecordatorio) -> Unit,
    onProbarOtraCuenta: (String) -> Unit,
    onCerrarSesion: () -> Unit,
    onVolver: () -> Unit
) {
    var otroUid by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ajustes") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(text = "Preferencias", style = MaterialTheme.typography.titleMedium)

            // Modo oscuro
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Modo oscuro")
                Switch(
                    checked = preferences.modoOscuro,
                    onCheckedChange = onModoOscuroChange
                )
            }

            // Mostrar completados
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Mostrar completados")
                Switch(
                    checked = preferences.mostrarCompletados,
                    onCheckedChange = onMostrarCompletadosChange
                )
            }

            // Orden del listado
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Ordenar listado por:", style = MaterialTheme.typography.bodyLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = preferences.ordenListado == OrdenRecordatorio.POR_FECHA,
                        onClick = { onOrdenChange(OrdenRecordatorio.POR_FECHA) },
                        label = { Text("Fecha") }
                    )
                    FilterChip(
                        selected = preferences.ordenListado == OrdenRecordatorio.POR_PRIORIDAD,
                        onClick = { onOrdenChange(OrdenRecordatorio.POR_PRIORIDAD) },
                        label = { Text("Prioridad") }
                    )
                }
            }

            HorizontalDivider()

            // Datos de la cuenta activa
            Text(text = "Cuenta", style = MaterialTheme.typography.titleMedium)
            Text(text = "Correo: $usuarioEmail", style = MaterialTheme.typography.bodyMedium)
            Text(text = "UID: $usuarioUid", style = MaterialTheme.typography.bodySmall)

            Button(
                onClick = onCerrarSesion,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text("Cerrar sesión")
            }

            HorizontalDivider()

            // Prueba de reglas de seguridad de Firestore
            Text(text = "Prueba de seguridad", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = otroUid,
                onValueChange = { otroUid = it },
                label = { Text("UID de otra cuenta") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = {
                    if (otroUid.isNotBlank()) {
                        onProbarOtraCuenta(otroUid.trim())
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Probar acceso a otra cuenta")
            }

            if (mensajeSync != null) {
                Text(
                    text = mensajeSync,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}