package es.acompanha.feature.home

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
fun ElderHomeRoute(
    onOpenReminders: () -> Unit,
    onOpenMedications: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenVoice: () -> Unit,
    onOpenContacts: () -> Unit,
    onChangeRole: () -> Unit,
    viewModel: ElderHomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ElderHomeScreen(
        state = state,
        onOpenReminders = onOpenReminders,
        onOpenMedications = onOpenMedications,
        onOpenCalendar = onOpenCalendar,
        onOpenVoice = onOpenVoice,
        onOpenContacts = onOpenContacts,
        onChangeRole = onChangeRole,
    )
}

@Composable
fun ElderHomeScreen(
    state: ElderHomeUiState,
    onOpenReminders: () -> Unit,
    onOpenMedications: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenVoice: () -> Unit,
    onOpenContacts: () -> Unit,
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
            text = state.greeting,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = state.formattedDate,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primary,
            shape = MaterialTheme.shapes.large,
            tonalElevation = 0.dp,
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = "Próximo recordatorio",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = state.nextReminderTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = state.nextReminderTime,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                )
            }
        }

        Text(
            text = "Hoy",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        if (state.todayActivities.isEmpty()) {
            Text(
                text = "No hay actividades pendientes para hoy.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            state.todayActivities.forEach { activity ->
                Text(
                    text = "• $activity",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }

        AcompanhaPrimaryButton(
            text = "Hablar",
            onClick = onOpenVoice,
            contentDescription = "Abrir interacción por voz",
        )
        AcompanhaSecondaryButton(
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
            text = "Contactos",
            onClick = onOpenContacts,
        )
        AcompanhaSecondaryButton(
            text = "Cambiar perfil",
            onClick = onChangeRole,
            contentDescription = "Volver a la selección de perfil",
        )
    }
}
