package es.acompanha.feature.family

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun ContactsRoute(
    onBack: () -> Unit,
    editable: Boolean,
    viewModel: ContactsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onBack) { Text("Volver") }
            if (editable) TextButton(onClick = viewModel::create) { Text("Añadir") }
        }
        Text("Contactos", style = MaterialTheme.typography.headlineLarge)
        if (!state.loaded) {
            Text("Cargando contactos…")
        } else if (state.contacts.isEmpty()) {
            Text("Todavía no hay contactos guardados.")
        } else {
            state.contacts.forEach { contact ->
                var confirmDelete by remember(contact.id) { mutableStateOf(false) }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(contact.name, style = MaterialTheme.typography.titleLarge)
                        Text(contact.phoneNumber, style = MaterialTheme.typography.bodyLarge)
                        contact.notes?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(contact.phoneNumber)}")))
                            }) { Text("Llamar") }
                            TextButton(onClick = {
                                val number = contact.phoneNumber.filter { it.isDigit() }
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$number"))
                                context.startActivity(intent)
                            }) { Text("WhatsApp") }
                            if (editable) {
                                TextButton(onClick = { viewModel.edit(contact) }) { Text("Editar") }
                                TextButton(onClick = { confirmDelete = true }) { Text("Eliminar") }
                            }
                        }
                    }
                }
                if (confirmDelete) {
                    AlertDialog(
                        onDismissRequest = { confirmDelete = false },
                        title = { Text("Eliminar contacto") },
                        text = { Text("¿Quieres eliminar a ${contact.name}?") },
                        confirmButton = {
                            TextButton(onClick = { confirmDelete = false; viewModel.delete(contact) }) { Text("Eliminar") }
                        },
                        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
                    )
                }
            }
        }
    }

    state.editor?.let { editor ->
        AlertDialog(
            onDismissRequest = viewModel::dismiss,
            title = { Text(if (editor.id == null) "Nuevo contacto" else "Editar contacto") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(editor.name, { viewModel.change(editor.copy(name = it)) }, label = { Text("Nombre") })
                    OutlinedTextField(editor.phoneNumber, { viewModel.change(editor.copy(phoneNumber = it)) }, label = { Text("Teléfono") })
                    OutlinedTextField(editor.notes, { viewModel.change(editor.copy(notes = it)) }, label = { Text("Notas") })
                    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = { TextButton(onClick = viewModel::save) { Text("Guardar") } },
            dismissButton = { TextButton(onClick = viewModel::dismiss) { Text("Cancelar") } },
        )
    }
}
