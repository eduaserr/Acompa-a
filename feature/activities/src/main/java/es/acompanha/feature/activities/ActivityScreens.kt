package es.acompanha.feature.activities

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.acompanha.domain.model.Event
import es.acompanha.domain.model.Medication
import es.acompanha.domain.model.RecurrenceType
import es.acompanha.domain.model.Occurrence
import es.acompanha.domain.model.OccurrenceSourceType
import es.acompanha.domain.model.OccurrenceStatus
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun MedicationManagementRoute(
    editable: Boolean,
    onBack: () -> Unit,
    viewModel: MedicationViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    MedicationManagementScreen(
        state = state,
        editable = editable || state.canSelfManage,
        onBack = onBack,
        onCreate = viewModel::create,
        onEdit = viewModel::edit,
        onDelete = viewModel::delete,
        onConfirmDose = viewModel::confirmDose,
        onChange = viewModel::change,
        onDismiss = viewModel::dismiss,
        onSave = viewModel::save,
    )
}

@Composable
private fun MedicationManagementScreen(
    state: MedicationUiState,
    editable: Boolean,
    onBack: () -> Unit,
    onCreate: () -> Unit,
    onEdit: (MedicationItem) -> Unit,
    onDelete: (MedicationItem) -> Unit,
    onConfirmDose: (Occurrence) -> Unit,
    onChange: (MedicationEditor) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ActivityHeader("Medicamentos", editable, onBack, onCreate)
        Text(
            "Las tomas permanecen pendientes hasta que se confirmen. Acompaña no modifica las pautas prescritas.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.error != null && state.editor == null) {
            Text(state.error, color = MaterialTheme.colorScheme.error)
        }
        if (!state.loaded) {
            Text("Cargando medicamentos…", style = MaterialTheme.typography.bodyLarge)
        } else if (state.items.isEmpty()) {
            Text("Todavía no hay medicamentos registrados.", style = MaterialTheme.typography.bodyLarge)
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.large,
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth()) {
                        Text("Medicamento", modifier = Modifier.weight(1.2f), style = MaterialTheme.typography.labelLarge)
                        Text("Horarios", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                        Text("Vigencia", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                    }
                    state.items.forEach { item ->
                        val times = item.schedules.filter { it.isActive }.joinToString(" · ") {
                            LocalTime.of(it.timeMinutesFromMidnight / 60, it.timeMinutesFromMidnight % 60).toString().take(5)
                        }
                        val end = item.medication.endDateEpochDay?.let { " hasta ${LocalDate.ofEpochDay(it)}" }.orEmpty()
                        Row(Modifier.fillMaxWidth()) {
                            Text(item.medication.name, modifier = Modifier.weight(1.2f), style = MaterialTheme.typography.bodyMedium)
                            Text(times.ifEmpty { "Sin horario" }, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Text("Desde ${LocalDate.ofEpochDay(item.medication.startDateEpochDay)}$end", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
        state.items.forEach { item ->
            MedicationCard(
                item,
                editable,
                state.todayOccurrences,
                { onEdit(item) },
                { onDelete(item) },
                onConfirmDose,
            )
        }
    }
    state.editor?.let { editor ->
        MedicationDialog(editor, state.error, state.saving, onChange, onDismiss, onSave)
    }
}

@Composable
private fun MedicationCard(
    item: MedicationItem,
    editable: Boolean,
    todayOccurrences: List<Occurrence>,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onConfirmDose: (Occurrence) -> Unit,
) {
    var confirmDelete by remember(item.medication.id) { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(item.medication.name, style = MaterialTheme.typography.titleLarge)
            item.medication.instructions?.let {
                Text(it, style = MaterialTheme.typography.bodyLarge)
            }
            val times = item.schedules.filter { it.isActive }.map {
                LocalTime.of(it.timeMinutesFromMidnight / 60, it.timeMinutesFromMidnight % 60).toString().take(5)
            }
            Text("Horarios: ${times.joinToString().ifEmpty { "Sin horarios" }}", style = MaterialTheme.typography.bodyLarge)
            Text(
                "Desde ${LocalDate.ofEpochDay(item.medication.startDateEpochDay)}" +
                    (item.medication.endDateEpochDay?.let { " hasta ${LocalDate.ofEpochDay(it)}" } ?: ""),
                style = MaterialTheme.typography.bodyMedium,
            )
            val doseOccurrences = todayOccurrences.filter {
                it.sourceType == OccurrenceSourceType.MEDICATION && it.sourceId == item.medication.id
            }.sortedBy { it.scheduledAtEpochMillis }
            doseOccurrences.forEach { occurrence ->
                val time = Instant.ofEpochMilli(occurrence.scheduledAtEpochMillis)
                    .atZone(ZoneId.systemDefault()).toLocalTime()
                val pending = occurrence.status == OccurrenceStatus.PENDING || occurrence.status == OccurrenceStatus.DUE
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("${periodLabel(time)} · ${time.toString().take(5)}", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (occurrence.status == OccurrenceStatus.COMPLETED) "Confirmada" else if (pending) "Pendiente de confirmar" else occurrence.status.name,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (pending) TextButton(onClick = { onConfirmDose(occurrence) }) { Text("Ya la he tomado") }
                }
            }
            if (editable) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onEdit) { Text("Editar") }
                    TextButton(onClick = { confirmDelete = true }) { Text("Eliminar") }
                }
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Eliminar medicamento") },
            text = { Text("¿Quieres eliminar ${item.medication.name} y sus horarios?") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun MedicationDialog(
    editor: MedicationEditor,
    error: String?,
    saving: Boolean,
    onChange: (MedicationEditor) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editor.id == null) "Añadir medicamento" else "Editar medicamento") },
        text = {
            Column(
                Modifier.fillMaxWidth().height(480.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(editor.name, { onChange(editor.copy(name = it)) }, label = { Text("Nombre") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(editor.description, { onChange(editor.copy(description = it)) }, label = { Text("Descripción (opcional)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(editor.instructions, { onChange(editor.copy(instructions = it)) }, label = { Text("Instrucciones prescritas") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    editor.startDate,
                    { onChange(editor.copy(startDate = it)) },
                    label = { Text("Fecha de inicio · AAAA-MM-DD") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    editor.endDate,
                    { onChange(editor.copy(endDate = it)) },
                    label = { Text("Fecha final (opcional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    editor.times,
                    { onChange(editor.copy(times = it)) },
                    label = { Text("Horas · 09:00, 21:00") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                WeekdaySelector(editor.weekDaysMask) { onChange(editor.copy(weekDaysMask = it)) }
                if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = { TextButton(onClick = onSave, enabled = !saving) { Text(if (saving) "Guardando…" else "Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancelar") } },
    )
}

@Composable
fun CalendarManagementRoute(
    editable: Boolean,
    onBack: () -> Unit,
    viewModel: CalendarViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CalendarManagementScreen(
        state, editable || state.canSelfManage, onBack, viewModel::create, viewModel::edit, viewModel::delete,
        viewModel::change, viewModel::dismiss, viewModel::save,
    )
}

@Composable
private fun CalendarManagementScreen(
    state: CalendarUiState,
    editable: Boolean,
    onBack: () -> Unit,
    onCreate: () -> Unit,
    onEdit: (Event) -> Unit,
    onDelete: (Event) -> Unit,
    onChange: (EventEditor) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ActivityHeader("Agenda", editable, onBack, onCreate)
        CalendarWeekStrip(state.events)
        if (state.error != null && state.editor == null) Text(state.error, color = MaterialTheme.colorScheme.error)
        if (!state.loaded) {
            Text("Cargando agenda…", style = MaterialTheme.typography.bodyLarge)
        } else if (state.events.isEmpty()) {
            Text("Todavía no hay eventos en la agenda.", style = MaterialTheme.typography.bodyLarge)
        } else {
            state.events.sortedBy { it.startAtEpochMillis }.groupBy { event ->
                Instant.ofEpochMilli(event.startAtEpochMillis).atZone(ZoneId.systemDefault()).toLocalDate()
            }.forEach { (date, events) ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.large,
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            date.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.forLanguageTag("es-ES"))),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        events.forEach { event -> EventCard(event, editable, { onEdit(event) }, { onDelete(event) }) }
                    }
                }
            }
        }
    }
    state.editor?.let { editor -> EventDialog(editor, state.error, state.saving, onChange, onDismiss, onSave) }
}

@Composable
private fun EventCard(event: Event, editable: Boolean, onEdit: () -> Unit, onDelete: () -> Unit) {
    var confirmDelete by remember(event.id) { mutableStateOf(false) }
    val date = Instant.ofEpochMilli(event.startAtEpochMillis).atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("EEE d MMM, HH:mm", Locale.forLanguageTag("es-ES")))
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(event.title, style = MaterialTheme.typography.titleLarge)
            Text(date, style = MaterialTheme.typography.bodyLarge)
            event.description?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            Text("Aviso: ${event.advanceNoticeMinutes ?: 0} min antes", style = MaterialTheme.typography.bodyMedium)
            if (editable) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onEdit) { Text("Editar") }
                TextButton(onClick = { confirmDelete = true }) { Text("Eliminar") }
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Eliminar evento") },
            text = { Text("¿Quieres eliminar ${event.title} de la agenda?") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("Eliminar") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun EventDialog(
    editor: EventEditor,
    error: String?,
    saving: Boolean,
    onChange: (EventEditor) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    var recurrenceExpanded by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editor.id == null) "Añadir evento" else "Editar evento") },
        text = {
            Column(
                Modifier.fillMaxWidth().height(480.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(editor.title, { onChange(editor.copy(title = it)) }, label = { Text("Evento") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(editor.description, { onChange(editor.copy(description = it)) }, label = { Text("Detalles (opcional)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(editor.date, { onChange(editor.copy(date = it)) }, label = { Text("Fecha · AAAA-MM-DD") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(editor.time, { onChange(editor.copy(time = it)) }, label = { Text("Hora · HH:MM") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text), singleLine = true, modifier = Modifier.fillMaxWidth())
                Box {
                    OutlinedButton(onClick = { recurrenceExpanded = true }) { Text("Frecuencia: ${recurrenceLabel(editor.recurrence)}") }
                    DropdownMenu(expanded = recurrenceExpanded, onDismissRequest = { recurrenceExpanded = false }) {
                        RecurrenceType.entries.forEach { recurrence ->
                            DropdownMenuItem(
                                text = { Text(recurrenceLabel(recurrence)) },
                                onClick = { onChange(editor.copy(recurrence = recurrence)); recurrenceExpanded = false },
                            )
                        }
                    }
                }
                if (editor.recurrence == RecurrenceType.WEEKDAYS) {
                    WeekdaySelector(editor.weekDaysMask) { onChange(editor.copy(weekDaysMask = it)) }
                }
                OutlinedTextField(
                    editor.advanceNoticeMinutes,
                    { onChange(editor.copy(advanceNoticeMinutes = it)) },
                    label = { Text("Avisar antes · minutos") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = { TextButton(onClick = onSave, enabled = !saving) { Text(if (saving) "Guardando…" else "Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancelar") } },
    )
}

@Composable
fun HistoryRoute(onBack: () -> Unit, viewModel: HistoryViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ActivityHeader("Historial", false, onBack, {})
        if (state.entries.isEmpty()) Text("Todavía no hay acciones registradas.", style = MaterialTheme.typography.bodyLarge)
        state.entries.forEach { item ->
            val entry = item.entry
            val date = Instant.ofEpochMilli(entry.createdAtEpochMillis).atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.forLanguageTag("es-ES")))
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(entry.detail ?: entry.sourceId ?: "Actividad", style = MaterialTheme.typography.titleMedium)
                    Text("${entry.action.displayLabel()} · $date", style = MaterialTheme.typography.bodyLarge)
                    Text("Creado por: ${item.actorName}", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun CalendarWeekStrip(events: List<Event>) {
    val today = LocalDate.now()
    val locale = Locale.forLanguageTag("es-ES")
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        (-3..3).forEach { offset ->
            val date = today.plusDays(offset.toLong())
            val count = events.count { event ->
                Instant.ofEpochMilli(event.startAtEpochMillis)
                    .atZone(ZoneId.systemDefault()).toLocalDate() == date
            }
            Surface(
                modifier = Modifier,
                color = if (offset == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium,
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                    Text(
                        date.format(DateTimeFormatter.ofPattern("EEE", locale)).replace(".", "").uppercase(locale),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (offset == 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleLarge,
                        color = if (offset == 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    )
                    Text("${count}", style = MaterialTheme.typography.labelSmall, color = if (offset == 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ActivityHeader(title: String, editable: Boolean, onBack: () -> Unit, onCreate: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        TextButton(onClick = onBack) { Text("Volver") }
        if (editable) TextButton(onClick = onCreate) { Text("Añadir") }
    }
    Text(title, style = MaterialTheme.typography.headlineLarge)
}

@Composable
private fun WeekdaySelector(mask: Int, onMaskChange: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Días de administración", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("L", "M", "X", "J", "V", "S", "D").forEachIndexed { index, label ->
                val bit = 1 shl index
                FilterChip(
                    selected = mask and bit != 0,
                    onClick = { onMaskChange(mask xor bit) },
                    label = { Text(label) },
                )
            }
        }
    }
}

private fun periodLabel(time: LocalTime): String = when (time.hour) {
    in 0..4 -> "Madrugada"
    in 5..11 -> "Mañana"
    12 -> "Mediodía"
    in 13..19 -> "Tarde"
    else -> "Noche"
}

private fun recurrenceLabel(recurrence: RecurrenceType): String = when (recurrence) {
    RecurrenceType.ONCE -> "Una vez"
    RecurrenceType.DAILY -> "Cada día"
    RecurrenceType.WEEKLY -> "Cada semana"
    RecurrenceType.WEEKDAYS -> "Días concretos"
    RecurrenceType.MONTHLY -> "Cada mes"
}