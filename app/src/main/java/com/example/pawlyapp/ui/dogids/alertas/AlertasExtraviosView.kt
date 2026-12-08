package com.example.pawlyapp.ui.dogids.alertas

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun AlertasExtraviosView(onBack: () -> Unit, viewModel: AlertasExtraviosViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TextButton(onClick = onBack) { Text("Volver") }
        Text("Alertas de extravío", style = MaterialTheme.typography.headlineSmall)
        state.bandeja?.let { bandeja ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Recibir alertas de otros usuarios", modifier = Modifier.weight(1f))
                Switch(
                    checked = bandeja.habilitadas,
                    enabled = !state.loading,
                    onCheckedChange = { enabled ->
                        viewModel.cambiarConsentimiento(enabled)
                        if (enabled && Build.VERSION.SDK_INT >= 33 &&
                            !NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                            permissions.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )
            }
            if (bandeja.habilitadas && bandeja.alertas.isEmpty()) Text("No hay alertas activas.")
        }
        TextButton(onClick = viewModel::cargar, enabled = !state.loading) { Text("Actualizar") }
        if (state.loading) Text("Cargando alertas…")
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        LazyColumn {
            items(state.bandeja?.alertas.orEmpty(), key = { it.id }) { alerta ->
                val enlace = alerta.enlace()
                Text(alerta.nombre, style = MaterialTheme.typography.titleMedium)
                if (enlace != null) TextButton(onClick = { runCatching { uriHandler.openUri(enlace) } }) {
                    Text("Abrir ficha pública")
                }
            }
        }
    }
}
