package es.acompanha.feature.family

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.acompanha.core.design.components.AcompanhaPrimaryButton

@Composable
fun FamilyLinkRoute(
    onBack: () -> Unit,
    viewModel: FamilyLinkViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var code by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TextButton(onClick = onBack) { Text("Volver") }
        Text("Vincular persona", style = MaterialTheme.typography.headlineLarge)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.large,
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Estado local", style = MaterialTheme.typography.titleMedium)
                Text(
                    state.link?.let {
                        if (it.status.name == "ACCEPTED") "Vínculo aceptado"
                        else "Código pendiente: ${it.inviteCode}"
                    } ?: "Sin vínculo generado",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }

        if (state.link == null) {
            AcompanhaPrimaryButton(
                text = "Generar código",
                onClick = viewModel::createLink,
                contentDescription = "Generar código local de vinculación familiar",
            )
        }

        Text("Aceptar código", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            value = code,
            onValueChange = { code = it.filter(Char::isDigit).take(6) },
            label = { Text("Código de 6 dígitos") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        AcompanhaPrimaryButton(
            text = "Aceptar vínculo",
            onClick = { viewModel.acceptLink(code) },
            contentDescription = "Aceptar código de vinculación",
        )

        state.message?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        Text(
            "La vinculación remota entre teléfonos no está activa. Firebase necesita configuración externa antes de intercambiar datos.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
