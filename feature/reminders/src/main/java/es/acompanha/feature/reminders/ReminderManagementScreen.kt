package es.acompanha.feature.reminders

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.acompanha.domain.model.RecurrenceType
import es.acompanha.domain.model.Reminder
import es.acompanha.domain.scheduler.OccurrenceGenerator
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ReminderManagementRoute(
    familyMode: Boolean,
    onBack: () -> Unit,
    viewModel: ReminderViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var notificationsGranted by remember { mutableStateOf(hasNotificationPermission(context)) }
    val exactAlarmsGranted = remember(Build.VERSION.SDK_INT) { hasExactAlarmPermission(context) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        notificationsGranted = hasNotificationPermission(context)
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsGranted) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    ReminderManagementScreen(
        state = state,
        editable = familyMode || state.canSelfManage,
        notificationsGranted = notificationsGranted,
        onBack = onBack,
        exactAlarmsGranted = exactAlarmsGranted,
        onRequestNotifications = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onOpenExactAlarmSettings = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
            }
        },
        onCreate = viewModel::createReminder,
        onEdit = viewModel::editReminder,
        onDelete = viewModel::removeReminder,
        onEditorChange = viewModel::updateEditor,
        onDismissEditor = viewModel::dismissEditor,
        onSave = viewModel::saveReminder,
        onSetAlarm = viewModel::setAlarm,
    )
}

@Composable
fun ReminderManagementScreen(
    state: ReminderUiState,
    editable: Boolean,
    notificationsGranted: Boolean,
    exactAlarmsGranted: Boolean,
    onBack: () -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onCreate: () -> Unit,
    onEdit: (Reminder) -> Unit,
    onDelete: (Reminder) -> Unit,
    onEditorChange: (ReminderEditorState) -> Unit,
    onDismissEditor: () -> Unit,
    onSave: () -> Unit,
    onSetAlarm: (es.acompanha.domain.model.Occurrence, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onBack) { Text("Volver") }
            if (editable) TextButton(onClick = onCreate) { Text("Añadir") }
        }
        Text("Recordatorios", style = MaterialTheme.typography.headlineLarge)
        if (!exactAlarmsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Las alarmas exactas están desactivadas. Acompaña usará una alarma aproximada hasta que se conceda el permiso.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    TextButton(onClick = onOpenExactAlarmSettings) { Text("Abrir ajustes de alarmas") }
                }
            }
        }
        if (!notificationsGranted) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Las notificaciones están desactivadas. Las alarmas locales seguirán registrándose, pero no verás sus avisos.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    TextButton(onClick = onRequestNotifications) { Text("Activar notificaciones") }
                }
            }
        }
        if (state.occurrences.isNotEmpty()) {
            Text("Próximos eventos", style = MaterialTheme.typography.titleLarge)
            state.occurrences.take(30).forEach { occurrence ->
                val date = Instant.ofEpochMilli(occurrence.scheduledAtEpochMillis)
                    .atZone(ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofPattern("EEE d MMM, HH:mm", Locale.forLanguageTag("es-ES")))
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(occurrence.title, style = MaterialTheme.typography.titleMedium)
                            Text(date, style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(
                            checked = occurrence.notificationEnabled,
                            onCheckedChange = { onSetAlarm(occurrence, it) },
                            modifier = Modifier.semantics { contentDescription = "Notificar ${occurrence.title}" },
                        )
                    }
                }
            }
        }
        Text(
            "Los avisos se gestionan en Acompaña y funcionan sin conexión. Android puede ajustar su puntualidad según los permisos y el ahorro de batería.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.error != null && state.editor == null) {
            Text(state.error, color = MaterialTheme.colorScheme.error)
        }
        if (!state.loaded) {
            Text("Cargando recordatorios…", style = MaterialTheme.typography.bodyLarge)
        } else if (state.reminders.isEmpty()) {
            Text(
                "Todavía no hay recordatorios. Añade uno para empezar.",
                style = MaterialTheme.typography.bodyLarge,
            )
        } else {
            val now = System.currentTimeMillis()
            val future = state.reminders.filter { it.scheduledAtEpochMillis >= now }.sortedBy { it.scheduledAtEpochMillis }
            val past = state.reminders.filter { it.scheduledAtEpochMillis < now }.sortedByDescending { it.scheduledAtEpochMillis }
            if (future.isNotEmpty()) {
                Text("Próximos y futuros", style = MaterialTheme.typography.titleLarge)
                future.forEach { reminder ->
                    ReminderItem(reminder, editable, { onEdit(reminder) }, { onDelete(reminder) })
                }
            }
            if (past.isNotEmpty()) {
                Text("Pasados", style = MaterialTheme.typography.titleLarge)
                past.forEach { reminder ->
                    ReminderItem(reminder, editable, { onEdit(reminder) }, { onDelete(reminder) })
                }
            }
        }
    }

    state.editor?.let { editor ->
        ReminderEditorDialog(
            editor = editor,
            error = state.error,
            isSaving = state.isSaving,
            onChange = onEditorChange,
            onDismiss = onDismissEditor,
            onSave = onSave,
        )
        if (!editable) {
            Text("La gestión de estos recordatorios está configurada por el familiar.", style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ReminderItem(
    reminder: Reminder,
    editable: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var confirmDelete by remember(reminder.id) { mutableStateOf(false) }
    var detailsOpen by remember(reminder.id) { mutableStateOf(false) }
    val locale = Locale.forLanguageTag("es-ES")
    val date = Instant.ofEpochMilli(reminder.scheduledAtEpochMillis)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("EEE d MMM, HH:mm", locale))
    Card(modifier = Modifier.fillMaxWidth().clickable { detailsOpen = true }) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(reminder.title, style = MaterialTheme.typography.titleLarge)
            Text(date, style = MaterialTheme.typography.bodyLarge)
            Text(recurrenceLabel(reminder.recurrence), style = MaterialTheme.typography.bodyMedium)
            if (editable) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onEdit) { Text("Editar") }
                    TextButton(onClick = { confirmDelete = true }) { Text("Eliminar") }
                }
            }
        }
    }
    if (detailsOpen) {
        AlertDialog(
            onDismissRequest = { detailsOpen = false },
            title = { Text(reminder.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Fecha y hora: $date")
                    Text("Frecuencia: ${recurrenceLabel(reminder.recurrence)}")
                    reminder.description?.let { Text("Nota: $it") }
                    Text(if (reminder.scheduledAtEpochMillis >= System.currentTimeMillis()) "Estado: pendiente/futuro" else "Estado: pasado")
                }
            },
            confirmButton = { TextButton(onClick = { detailsOpen = false }) { Text("Cerrar") } },
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Eliminar recordatorio") },
            text = { Text("¿Quieres eliminar «${reminder.title}»?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") }
            },
        )
    }
}

@Composable
private fun ReminderEditorDialog(
    editor: ReminderEditorState,
    error: String?,
    isSaving: Boolean,
    onChange: (ReminderEditorState) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    var recurrenceExpanded by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editor.id == null) "Nuevo recordatorio" else "Editar recordatorio") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = editor.title,
                    onValueChange = { onChange(editor.copy(title = it)) },
                    label = { Text("Qué hay que hacer") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = editor.description,
                    onValueChange = { onChange(editor.copy(description = it)) },
                    label = { Text("Nota (opcional)") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = editor.date,
                    onValueChange = { onChange(editor.copy(date = it)) },
                    label = { Text("Fecha: AAAA-MM-DD") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = editor.time,
                    onValueChange = { onChange(editor.copy(time = it)) },
                    label = { Text("Hora: HH:MM") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Box {
                    OutlinedButton(onClick = { recurrenceExpanded = true }) {
                        Text("Frecuencia: ${recurrenceLabel(editor.recurrence)}")
                    }
                    DropdownMenu(
                        expanded = recurrenceExpanded,
                        onDismissRequest = { recurrenceExpanded = false },
                    ) {
                        RecurrenceType.entries.forEach { recurrence ->
                            DropdownMenuItem(
                                text = { Text(recurrenceLabel(recurrence)) },
                                onClick = {
                                    onChange(editor.copy(recurrence = recurrence))
                                    recurrenceExpanded = false
                                },
                            )
                        }
                    }
                }
                if (editor.recurrence == RecurrenceType.WEEKDAYS) {
                    Text("Repetir estos días", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf("L", "M", "X", "J", "V", "S", "D").forEachIndexed { index, day ->
                            val dayNumber = index + 1
                            val selected = OccurrenceGenerator.isDaySelected(editor.weekDaysMask, dayNumber)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onChange(
                                        editor.copy(
                                            weekDaysMask = OccurrenceGenerator.toggleDay(
                                                editor.weekDaysMask,
                                                dayNumber,
                                            ),
                                        ),
                                    )
                                },
                                label = { Text(day) },
                                modifier = Modifier.semantics {
                                    contentDescription = listOf(
                                        "lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo",
                                    )[index]
                                },
                            )
                        }
                    }
                }
                if (error != null) {
                    Text(error, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSave, enabled = !isSaving) {
                Text(if (isSaving) "Guardando…" else "Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) { Text("Cancelar") }
        },
    )
}

private fun recurrenceLabel(recurrence: RecurrenceType): String = when (recurrence) {
    RecurrenceType.ONCE -> "Una vez"
    RecurrenceType.DAILY -> "Cada día"
    RecurrenceType.WEEKLY -> "Cada semana"
    RecurrenceType.WEEKDAYS -> "Días concretos"
    RecurrenceType.MONTHLY -> "Cada mes"
}

private fun hasExactAlarmPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true

private fun hasNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED