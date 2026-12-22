package es.acompanha.feature.family

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.acompanha.core.design.components.AcompanhaPrimaryButton
import es.acompanha.core.design.components.AcompanhaSecondaryButton

@Composable
fun FamilyHomeRoute(
    onOpenReminders: () -> Unit,
    onOpenMedications: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenHistory: () -> Unit,
    onManageAutonomy: () -> Unit,
    onOpenContacts: () -> Unit,
    onOpenLink: () -> Unit,
    onChangeRole: () -> Unit,
    viewModel: FamilyHomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    FamilyHomeScreen(
        state = state,
        onOpenReminders = onOpenReminders,
        onOpenMedications = onOpenMedications,
        onOpenCalendar = onOpenCalendar,
        onOpenHistory = onOpenHistory,
        onManageAutonomy = onManageAutonomy,
        onOpenContacts = onOpenContacts,
        onOpenLink = onOpenLink,
        onChangeRole = onChangeRole,
    )
}

@Composable
fun FamilyHomeScreen(
    state: FamilyHomeUiState,
    onOpenReminders: () -> Unit,
    onOpenMedications: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenHistory: () -> Unit,
    onManageAutonomy: () -> Unit,
    onOpenContacts: () -> Unit,
    onOpenLink: () -> Unit,
    onChangeRole: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text(
            text = state.title,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = state.summary,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.large,
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = "Resumen diario",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = state.pendingCountLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        AcompanhaPrimaryButton(
            text = "Recordatorios",
            onClick = onOpenReminders,
        )
        AcompanhaSecondaryButton(
            text = "Medicamentos",
            onClick = onOpenMedications,
        )
        AcompanhaSecondaryButton(
            text = "Agenda",
            onClick = onOpenCalendar,
        )
        AcompanhaSecondaryButton(
            text = "Historial",
            onClick = onOpenHistory,
        )
        AcompanhaSecondaryButton(
            text = "Autogestión del usuario",
            onClick = onManageAutonomy,
        )
        AcompanhaSecondaryButton(
            text = "Contactos",
            onClick = onOpenContacts,
        )
        AcompanhaSecondaryButton(
            text = "Vincular persona",
            onClick = onOpenLink,
            contentDescription = "Vincular con una persona mayor",
        )
        AcompanhaSecondaryButton(
            text = "Cambiar perfil",
            onClick = onChangeRole,
            contentDescription = "Volver a la selección de perfil",
        )
    }
}
