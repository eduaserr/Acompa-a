package es.acompanha.feature.family

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun AutonomySettingsRoute(
    onBack: () -> Unit,
    viewModel: AutonomySettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        TextButton(onClick = onBack) { Text("Volver") }
        Text("Autogestión", style = MaterialTheme.typography.headlineLarge)
        Text(
            "Elige qué puede gestionar por sí mismo el usuario. El familiar conserva siempre el acceso de administración.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        PermissionRow(
            title = "Recordatorios",
            description = "Crear, editar y eliminar recordatorios.",
            checked = state.permissions.reminders,
            enabled = state.ready,
            onCheckedChange = viewModel::setReminders,
        )
        PermissionRow(
            title = "Medicamentos",
            description = "Gestionar medicamentos y horarios de toma.",
            checked = state.permissions.medications,
            enabled = state.ready,
            onCheckedChange = viewModel::setMedications,
        )
        PermissionRow(
            title = "Agenda",
            description = "Crear, editar y eliminar eventos.",
            checked = state.permissions.calendar,
            enabled = state.ready,
            onCheckedChange = viewModel::setCalendar,
        )
    }
}

@Composable
private fun PermissionRow(
    title: String,
    description: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f).padding(end = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(description, style = MaterialTheme.typography.bodyMedium)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier.semantics { contentDescription = "Permitir autogestión de $title" },
        )
    }
}