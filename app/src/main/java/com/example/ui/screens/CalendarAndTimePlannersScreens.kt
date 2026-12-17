package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.*
import com.example.ui.components.*

// --- 3. CALENDAR ---
@Composable
fun CalendarScreen(vm: PlannerViewModel) {
    val events by vm.events.collectAsStateWithLifecycle()
    var viewMode by remember { mutableStateOf("MONTH") } // MONTH, WEEK, DAY
    var selectedDate by remember { mutableStateOf(DateUtils.todayKey()) }
    var currentMonth by remember { mutableStateOf(DateUtils.currentMonthKey()) }
    var editingEvent by remember { mutableStateOf<PlannerEvent?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deletingId by remember { mutableStateOf<String?>(null) }

    val dayEvents = events
        .filter { it.date == selectedDate }
        .sortedBy { it.startTime ?: "99:99" }

    val importantEvents = events
        .filter { it.important && it.date >= DateUtils.todayKey() }
        .sortedBy { it.date }
        .take(5)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeaderCard(
                title = "Calendar",
                subtitle = "Vista mensual, semanal y diaria con eventos por color",
                icon = Icons.Outlined.CalendarMonth,
                actionLabel = "Nuevo evento",
                onActionClick = {
                    editingEvent = PlannerEvent(date = selectedDate)
                    showEditor = true
                },
                actionTestTag = "add_event_button"
            )
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("MONTH" to "Mensual", "WEEK" to "Semanal", "DAY" to "Diaria").forEachIndexed { idx, (key, label) ->
                    SegmentedButton(
                        selected = viewMode == key,
                        onClick = { viewMode = key },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3)
                    ) { Text(label) }
                }
            }
        }

        if (viewMode == "MONTH") {
            item {
                DateNavigatorBar(
                    label = DateUtils.formatMonthTitle(currentMonth),
                    onPrev = { currentMonth = DateUtils.shiftMonth(currentMonth, -1) },
                    onNext = { currentMonth = DateUtils.shiftMonth(currentMonth, 1) },
                    onToday = {
                        currentMonth = DateUtils.currentMonthKey()
                        selectedDate = DateUtils.todayKey()
                    }
                )
            }
            item {
                val cells = remember(currentMonth) { DateUtils.monthCalendarGrid(currentMonth) }
                PlannerCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("L", "M", "X", "J", "V", "S", "D").forEach { d ->
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    cells.chunked(7).forEach { week ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            week.forEach { dateKey ->
                                if (dateKey == null) {
                                    Spacer(modifier = Modifier.weight(1f).height(44.dp))
                                } else {
                                    val dayEvs = events.filter { it.date == dateKey }
                                    val isSelected = dateKey == selectedDate
                                    val isToday = dateKey == DateUtils.todayKey()
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .padding(2.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                when {
                                                    isSelected -> MaterialTheme.colorScheme.primaryContainer
                                                    isToday -> MaterialTheme.colorScheme.surfaceVariant
                                                    else -> MaterialTheme.colorScheme.surface
                                                }
                                            )
                                            .clickable { selectedDate = dateKey },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = DateUtils.dayNumber(dateKey),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal
                                        )
                                        if (dayEvs.isNotEmpty()) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                dayEvs.take(3).forEach { ev ->
                                                    Box(
                                                        modifier = Modifier
                                                            .size(5.dp)
                                                            .clip(CircleShape)
                                                            .background(parseHexColor(ev.colorHex))
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else if (viewMode == "WEEK") {
            item {
                val weekDates = remember(selectedDate) { DateUtils.weekDatesMonToSun(selectedDate) }
                DateNavigatorBar(
                    label = "Semana ${DateUtils.formatShortDate(weekDates.first())} – ${DateUtils.formatShortDate(weekDates.last())}",
                    onPrev = { selectedDate = DateUtils.shiftDate(selectedDate, -7) },
                    onNext = { selectedDate = DateUtils.shiftDate(selectedDate, 7) },
                    onToday = { selectedDate = DateUtils.todayKey() }
                )
            }
            item {
                val weekDates = remember(selectedDate) { DateUtils.weekDatesMonToSun(selectedDate) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    weekDates.forEach { dateKey ->
                        val isSelected = dateKey == selectedDate
                        val count = events.count { it.date == dateKey }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surface
                                )
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { selectedDate = dateKey }
                                .padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(DateUtils.dayShortName(dateKey), style = MaterialTheme.typography.labelSmall)
                            Text(DateUtils.dayNumber(dateKey), style = MaterialTheme.typography.titleMedium)
                            if (count > 0) {
                                Text("$count", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        } else {
            item {
                DateNavigatorBar(
                    label = DateUtils.formatDisplayDate(selectedDate),
                    onPrev = { selectedDate = DateUtils.shiftDate(selectedDate, -1) },
                    onNext = { selectedDate = DateUtils.shiftDate(selectedDate, 1) },
                    onToday = { selectedDate = DateUtils.todayKey() }
                )
            }
        }

        item {
            Text(
                text = "Eventos del ${DateUtils.formatShortDate(selectedDate)}",
                style = MaterialTheme.typography.titleMedium
            )
        }

        if (dayEvents.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.EventAvailable,
                    title = "Día libre de eventos",
                    description = "Añade citas, recordatorios o fechas especiales para este día.",
                    actionLabel = "Agregar evento",
                    onActionClick = {
                        editingEvent = PlannerEvent(date = selectedDate)
                        showEditor = true
                    }
                )
            }
        } else {
            items(dayEvents, key = { it.id }) { ev ->
                PlannerCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .height(46.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(parseHexColor(ev.colorHex))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(ev.title, style = MaterialTheme.typography.titleMedium)
                                if (ev.important) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(Icons.Rounded.Star, contentDescription = "Importante", tint = parseHexColor(ev.colorHex), modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(
                                text = listOfNotNull(
                                    ev.startTime?.takeIf { it.isNotBlank() }?.let { st ->
                                        ev.endTime?.takeIf { it.isNotBlank() }?.let { "$st - $it" } ?: st
                                    },
                                    ev.category
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!ev.description.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(ev.description, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        ItemActionButtons(
                            onEdit = {
                                editingEvent = ev
                                showEditor = true
                            },
                            onDelete = { deletingId = ev.id }
                        )
                    }
                }
            }
        }

        if (importantEvents.isNotEmpty()) {
            item {
                PlannerCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Próximas fechas importantes", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    importantEvents.forEach { ev ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedDate = ev.date }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = parseHexColor(ev.colorHex), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(ev.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            PillTag(DateUtils.formatShortDate(ev.date))
                        }
                    }
                }
            }
        }
    }

    if (showEditor && editingEvent != null) {
        EventEditorDialog(
            initial = editingEvent!!,
            onDismiss = { showEditor = false },
            onSave = { ev -> vm.saveEvent(ev) { showEditor = false } }
        )
    }

    deletingId?.let { id ->
        ConfirmDeleteDialog(
            title = "¿Eliminar evento?",
            onConfirm = { vm.deleteEvent(id); deletingId = null },
            onDismiss = { deletingId = null }
        )
    }
}

@Composable
private fun EventEditorDialog(
    initial: PlannerEvent,
    onDismiss: () -> Unit,
    onSave: (PlannerEvent) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var date by remember { mutableStateOf(initial.date.ifBlank { DateUtils.todayKey() }) }
    var startTime by remember { mutableStateOf(initial.startTime ?: "09:00") }
    var endTime by remember { mutableStateOf(initial.endTime ?: "10:00") }
    var category by remember { mutableStateOf(initial.category) }
    var description by remember { mutableStateOf(initial.description ?: "") }
    var colorHex by remember { mutableStateOf(initial.colorHex) }
    var important by remember { mutableStateOf(initial.important) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Nuevo evento" else "Editar evento") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Fecha (AAAA-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("Inicio") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = endTime, onValueChange = { endTime = it }, label = { Text("Fin") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Categoría") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Notas / Descripción") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                Text("Color", style = MaterialTheme.typography.labelMedium)
                ColorSwatchRow(PlannerPaletteHexes, colorHex) { colorHex = it }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = important, onCheckedChange = { important = it })
                    Text("Marcar como fecha importante", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() && date.length == 10,
                onClick = {
                    onSave(
                        initial.copy(
                            title = title,
                            date = date,
                            startTime = startTime.ifBlank { null },
                            endTime = endTime.ifBlank { null },
                            category = category,
                            description = description.ifBlank { null },
                            colorHex = colorHex,
                            important = important
                        )
                    )
                }
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

// --- 4. DAILY PLANNER ---
@Composable
fun DailyPlannerScreen(vm: PlannerViewModel) {
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val reflections by vm.dailyReflections.collectAsStateWithLifecycle()
    var selectedDate by remember { mutableStateOf(DateUtils.todayKey()) }
    var editingTask by remember { mutableStateOf<PlannerTask?>(null) }
    var showTaskDialog by remember { mutableStateOf(false) }
    var deletingTaskId by remember { mutableStateOf<String?>(null) }

    val dayTasks = tasks
        .filter { it.date == selectedDate }
        .sortedWith(compareBy({ it.completed }, { it.timeSlot ?: "99:99" }))

    val existingReflection = reflections.firstOrNull { it.date == selectedDate }
    var priority1 by remember(selectedDate, existingReflection) { mutableStateOf(existingReflection?.topPriorities?.getOrNull(0) ?: "") }
    var priority2 by remember(selectedDate, existingReflection) { mutableStateOf(existingReflection?.topPriorities?.getOrNull(1) ?: "") }
    var priority3 by remember(selectedDate, existingReflection) { mutableStateOf(existingReflection?.topPriorities?.getOrNull(2) ?: "") }
    var notes by remember(selectedDate, existingReflection) { mutableStateOf(existingReflection?.notes ?: "") }
    var gratitude by remember(selectedDate, existingReflection) { mutableStateOf(existingReflection?.gratitude ?: "") }
    var rating by remember(selectedDate, existingReflection) { mutableStateOf((existingReflection?.rating ?: 0L).toInt()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeaderCard(
                title = "Daily Planner",
                subtitle = "Prioridades, horario por horas, tareas, gratitud y evaluación",
                icon = Icons.Outlined.CalendarToday,
                actionLabel = "Nueva tarea",
                onActionClick = {
                    editingTask = PlannerTask(date = selectedDate, scope = TaskScope.DAILY.name)
                    showTaskDialog = true
                },
                actionTestTag = "add_daily_task_button"
            )
        }

        item {
            DateNavigatorBar(
                label = DateUtils.formatDisplayDate(selectedDate),
                onPrev = { selectedDate = DateUtils.shiftDate(selectedDate, -1) },
                onNext = { selectedDate = DateUtils.shiftDate(selectedDate, 1) },
                onToday = { selectedDate = DateUtils.todayKey() }
            )
        }

        // Top 3 Priorities
        item {
            PlannerCard(modifier = Modifier.fillMaxWidth()) {
                Text("Prioridades del día (Top 3)", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(value = priority1, onValueChange = { priority1 = it }, label = { Text("Prioridad 1") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = priority2, onValueChange = { priority2 = it }, label = { Text("Prioridad 2") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = priority3, onValueChange = { priority3 = it }, label = { Text("Prioridad 3") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        }

        // Tasks & Hourly Schedule
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Horario y Tareas (${dayTasks.count { it.completed }}/${dayTasks.size})", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = {
                    editingTask = PlannerTask(date = selectedDate, timeSlot = "09:00", scope = TaskScope.DAILY.name)
                    showTaskDialog = true
                }) { Text("+ Agregar") }
            }
        }

        if (dayTasks.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Checklist,
                    title = "Sin tareas para este día",
                    description = "Agrega tus actividades con hora estimada y prioridad.",
                    actionLabel = "Agregar tarea",
                    onActionClick = {
                        editingTask = PlannerTask(date = selectedDate, timeSlot = "09:00", scope = TaskScope.DAILY.name)
                        showTaskDialog = true
                    }
                )
            }
        } else {
            items(dayTasks, key = { it.id }) { task ->
                PlannerCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = task.completed, onCheckedChange = { vm.toggleTask(task) })
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyLarge,
                                textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (!task.timeSlot.isNullOrBlank()) {
                                    PillTag(task.timeSlot, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                PillTag(TaskPriority.safeFrom(task.priority).label)
                            }
                        }
                        ItemActionButtons(
                            onEdit = { editingTask = task; showTaskDialog = true },
                            onDelete = { deletingTaskId = task.id }
                        )
                    }
                }
            }
        }

        // Notes, Gratitude & Rating
        item {
            PlannerCard(modifier = Modifier.fillMaxWidth()) {
                Text("Notas, Gratitud y Evaluación", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notas del día") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(value = gratitude, onValueChange = { gratitude = it }, label = { Text("Hoy agradezco por...") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(12.dp))
                Text("Evaluación del día", style = MaterialTheme.typography.labelLarge)
                RatingBar(rating = rating, onRatingChange = { rating = it })
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        vm.saveDailyReflection(
                            DailyReflection(
                                date = selectedDate,
                                topPriorities = listOf(priority1, priority2, priority3).filter { it.isNotBlank() },
                                notes = notes.ifBlank { null },
                                gratitude = gratitude.ifBlank { null },
                                rating = rating.toLong()
                            )
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("save_daily_reflection_button")
                ) {
                    Text("Guardar reflexión diaria")
                }
            }
        }
    }

    if (showTaskDialog && editingTask != null) {
        TaskEditorDialog(
            initial = editingTask!!,
            onDismiss = { showTaskDialog = false },
            onSave = { t -> vm.saveTask(t) { showTaskDialog = false } }
        )
    }

    deletingTaskId?.let { id ->
        ConfirmDeleteDialog(
            title = "¿Eliminar tarea?",
            onConfirm = { vm.deleteTask(id); deletingTaskId = null },
            onDismiss = { deletingTaskId = null }
        )
    }
}

@Composable
fun TaskEditorDialog(
    initial: PlannerTask,
    onDismiss: () -> Unit,
    onSave: (PlannerTask) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var date by remember { mutableStateOf(initial.date.ifBlank { DateUtils.todayKey() }) }
    var timeSlot by remember { mutableStateOf(initial.timeSlot ?: "") }
    var priority by remember { mutableStateOf(TaskPriority.safeFrom(initial.priority)) }
    var notes by remember { mutableStateOf(initial.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Nueva tarea" else "Editar tarea") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Fecha") }, singleLine = true, modifier = Modifier.weight(1.4f))
                    OutlinedTextField(value = timeSlot, onValueChange = { timeSlot = it }, label = { Text("Hora (ej. 09:30)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Text("Prioridad", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.label) }
                        )
                    }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notas") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() && date.length == 10,
                onClick = {
                    onSave(
                        initial.copy(
                            title = title,
                            date = date,
                            timeSlot = timeSlot.ifBlank { null },
                            priority = priority.name,
                            notes = notes.ifBlank { null }
                        )
                    )
                }
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

// --- 5. WEEKLY PLANNER ---
@Composable
fun WeeklyPlannerScreen(vm: PlannerViewModel) {
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val periodPlans by vm.periodPlans.collectAsStateWithLifecycle()
    var anchorDate by remember { mutableStateOf(DateUtils.todayKey()) }
    val weekDates = remember(anchorDate) { DateUtils.weekDatesMonToSun(anchorDate) }
    val weekKey = remember(anchorDate) { DateUtils.weekKey(anchorDate) }

    var editingTask by remember { mutableStateOf<PlannerTask?>(null) }
    var showTaskDialog by remember { mutableStateOf(false) }
    var showObjectiveDialog by remember { mutableStateOf(false) }
    var newObjectiveTitle by remember { mutableStateOf("") }
    var weeklyReflection by remember(weekKey, periodPlans) {
        mutableStateOf(
            periodPlans.firstOrNull { it.periodType == PeriodType.WEEKLY.name && it.periodKey == weekKey && it.title == "REFLEXIÓN" }?.reflection
                ?: ""
        )
    }

    val weekObjectives = periodPlans.filter {
        it.periodType == PeriodType.WEEKLY.name && it.periodKey == weekKey && it.title != "REFLEXIÓN"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeaderCard(
                title = "Weekly Planner",
                subtitle = "Objetivos semanales, tareas de lunes a domingo y reflexión",
                icon = Icons.Outlined.DateRange,
                actionLabel = "Objetivo",
                onActionClick = { showObjectiveDialog = true },
                actionTestTag = "add_weekly_objective_button"
            )
        }

        item {
            DateNavigatorBar(
                label = "Semana ${DateUtils.formatShortDate(weekDates.first())} – ${DateUtils.formatShortDate(weekDates.last())}",
                onPrev = { anchorDate = DateUtils.shiftDate(anchorDate, -7) },
                onNext = { anchorDate = DateUtils.shiftDate(anchorDate, 7) },
                onToday = { anchorDate = DateUtils.todayKey() }
            )
        }

        // Weekly Objectives & Priorities
        item {
            PlannerCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Objetivos y prioridades semanales", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { showObjectiveDialog = true }) { Text("+ Añadir") }
                }
                if (weekObjectives.isEmpty()) {
                    Text("Define tus 3 prioridades principales para esta semana.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    weekObjectives.forEach { obj ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Checkbox(
                                checked = obj.completed,
                                onCheckedChange = { vm.savePeriodPlan(obj.copy(completed = !obj.completed)) }
                            )
                            Text(
                                text = obj.title,
                                style = MaterialTheme.typography.bodyMedium,
                                textDecoration = if (obj.completed) TextDecoration.LineThrough else TextDecoration.None,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { vm.deletePeriodPlan(obj.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Mon - Sun Cards
        items(weekDates, key = { it }) { dateKey ->
            val dayTasks = tasks.filter { it.date == dateKey }
            PlannerCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(DateUtils.formatDisplayDate(dateKey), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                    FilledTonalButton(
                        onClick = {
                            editingTask = PlannerTask(date = dateKey, scope = TaskScope.WEEKLY.name)
                            showTaskDialog = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text("+ Tarea", style = MaterialTheme.typography.labelSmall)
                    }
                }
                if (dayTasks.isEmpty()) {
                    Text("Sin tareas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Spacer(modifier = Modifier.height(6.dp))
                    dayTasks.forEach { t ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Checkbox(checked = t.completed, onCheckedChange = { vm.toggleTask(t) })
                            Text(
                                text = t.title,
                                style = MaterialTheme.typography.bodyMedium,
                                textDecoration = if (t.completed) TextDecoration.LineThrough else TextDecoration.None,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { vm.deleteTask(t.id) }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Eliminar", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // Weekly Reflection
        item {
            PlannerCard(modifier = Modifier.fillMaxWidth()) {
                Text("Reflexión semanal", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = weeklyReflection,
                    onValueChange = { weeklyReflection = it },
                    label = { Text("¿Qué funcionó bien? ¿Qué quiero mejorar?") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        val existing = periodPlans.firstOrNull {
                            it.periodType == PeriodType.WEEKLY.name && it.periodKey == weekKey && it.title == "REFLEXIÓN"
                        }
                        vm.savePeriodPlan(
                            (existing ?: PeriodPlan(periodType = PeriodType.WEEKLY.name, periodKey = weekKey, title = "REFLEXIÓN"))
                                .copy(reflection = weeklyReflection)
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Guardar reflexión semanal") }
            }
        }
    }

    if (showTaskDialog && editingTask != null) {
        TaskEditorDialog(
            initial = editingTask!!,
            onDismiss = { showTaskDialog = false },
            onSave = { t -> vm.saveTask(t) { showTaskDialog = false } }
        )
    }

    if (showObjectiveDialog) {
        AlertDialog(
            onDismissRequest = { showObjectiveDialog = false },
            title = { Text("Nuevo objetivo semanal") },
            text = {
                OutlinedTextField(
                    value = newObjectiveTitle,
                    onValueChange = { newObjectiveTitle = it },
                    label = { Text("Objetivo") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = newObjectiveTitle.isNotBlank(),
                    onClick = {
                        vm.savePeriodPlan(
                            PeriodPlan(periodType = PeriodType.WEEKLY.name, periodKey = weekKey, title = newObjectiveTitle)
                        ) {
                            newObjectiveTitle = ""
                            showObjectiveDialog = false
                        }
                    }
                ) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { showObjectiveDialog = false }) { Text("Cancelar") } }
        )
    }
}

// --- 6. MONTHLY PLANNER ---
@Composable
fun MonthlyPlannerScreen(vm: PlannerViewModel) {
    val periodPlans by vm.periodPlans.collectAsStateWithLifecycle()
    val events by vm.events.collectAsStateWithLifecycle()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    var monthKey by remember { mutableStateOf(DateUtils.currentMonthKey()) }
    var showAddDialog by remember { mutableStateOf(false) }
    var titleInput by remember { mutableStateOf("") }
    var dateInput by remember { mutableStateOf("") }

    val monthObjectives = periodPlans.filter { it.periodType == PeriodType.MONTHLY.name && it.periodKey == monthKey }
    val monthEvents = events.filter { it.date.startsWith(monthKey) }.sortedBy { it.date }
    val monthTasks = tasks.filter { it.date.startsWith(monthKey) }

    val completedCount = monthObjectives.count { it.completed }
    val progress = if (monthObjectives.isEmpty()) 0f else completedCount.toFloat() / monthObjectives.size

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeaderCard(
                title = "Monthly Planner",
                subtitle = "Objetivos, fechas importantes y seguimiento mensual",
                icon = Icons.Outlined.EventNote,
                actionLabel = "Nuevo objetivo",
                onActionClick = { showAddDialog = true },
                actionTestTag = "add_monthly_objective_button"
            )
        }

        item {
            DateNavigatorBar(
                label = DateUtils.formatMonthTitle(monthKey),
                onPrev = { monthKey = DateUtils.shiftMonth(monthKey, -1) },
                onNext = { monthKey = DateUtils.shiftMonth(monthKey, 1) },
                onToday = { monthKey = DateUtils.currentMonthKey() }
            )
        }

        item {
            PlannerCard(modifier = Modifier.fillMaxWidth()) {
                Text("Seguimiento del mes", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "$completedCount de ${monthObjectives.size} objetivos cumplidos • ${monthEvents.size} eventos • ${monthTasks.count { !it.completed }} pendientes",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Mini Month Calendar Overview
        item {
            val cells = remember(monthKey) { DateUtils.monthCalendarGrid(monthKey) }
            PlannerCard(modifier = Modifier.fillMaxWidth()) {
                Text("Calendario del mes", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                cells.chunked(7).forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        week.forEach { d ->
                            if (d == null) {
                                Spacer(modifier = Modifier.weight(1f).height(32.dp))
                            } else {
                                val hasEvents = monthEvents.any { it.date == d }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp)
                                        .padding(2.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (hasEvents) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(DateUtils.dayNumber(d), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Monthly Objectives
        item {
            PlannerCard(modifier = Modifier.fillMaxWidth()) {
                Text("Objetivos del mes", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                if (monthObjectives.isEmpty()) {
                    Text("Aún no has añadido objetivos para este mes.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    monthObjectives.forEach { item ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Checkbox(checked = item.completed, onCheckedChange = { vm.savePeriodPlan(item.copy(completed = !item.completed)) })
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.bodyMedium, textDecoration = if (item.completed) TextDecoration.LineThrough else TextDecoration.None)
                                if (!item.targetDate.isNullOrBlank()) {
                                    Text("Fecha clave: ${item.targetDate}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            IconButton(onClick = { vm.deletePeriodPlan(item.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Pending Tasks of the Month
        item {
            PlannerCard(modifier = Modifier.fillMaxWidth()) {
                Text("Lista de pendientes del mes", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                val pending = monthTasks.filter { !it.completed }
                if (pending.isEmpty()) {
                    Text("¡Todo al día este mes!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    pending.take(10).forEach { t ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = t.completed, onCheckedChange = { vm.toggleTask(t) })
                            Text("${t.title} (${DateUtils.formatShortDate(t.date)})", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Nuevo objetivo mensual") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = titleInput, onValueChange = { titleInput = it }, label = { Text("Objetivo del mes") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = dateInput, onValueChange = { dateInput = it }, label = { Text("Fecha importante (opcional)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    enabled = titleInput.isNotBlank(),
                    onClick = {
                        vm.savePeriodPlan(
                            PeriodPlan(
                                periodType = PeriodType.MONTHLY.name,
                                periodKey = monthKey,
                                title = titleInput,
                                targetDate = dateInput.ifBlank { null }
                            )
                        ) {
                            titleInput = ""
                            dateInput = ""
                            showAddDialog = false
                        }
                    }
                ) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancelar") } }
        )
    }
}

// --- 7. YEARLY PLANNER ---
@Composable
fun YearlyPlannerScreen(vm: PlannerViewModel) {
    val periodPlans by vm.periodPlans.collectAsStateWithLifecycle()
    var yearInt by remember { mutableStateOf(DateUtils.currentYearKey().toIntOrNull() ?: 2026) }
    val yearKey = yearInt.toString()
    var showAddDialog by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Crecimiento") }
    var targetDate by remember { mutableStateOf("") }
    var isAchievement by remember { mutableStateOf(false) }

    val yearlyItems = periodPlans.filter { it.periodType == PeriodType.YEARLY.name && it.periodKey == yearKey }
    val achievements = yearlyItems.filter { it.achievement || it.completed }
    val grouped = yearlyItems.groupBy { it.category?.ifBlank { "General" } ?: "General" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeaderCard(
                title = "Yearly Planner",
                subtitle = "Metas anuales por categoría, fechas clave y logros",
                icon = Icons.Outlined.AutoAwesome,
                actionLabel = "Agregar meta",
                onActionClick = { showAddDialog = true },
                actionTestTag = "add_yearly_goal_button"
            )
        }

        item {
            DateNavigatorBar(
                label = "Año $yearKey",
                onPrev = { yearInt-- },
                onNext = { yearInt++ }
            )
        }

        item {
            PlannerCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
            ) {
                Text("Resumen de logros $yearKey", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "${achievements.size} logros alcanzados de ${yearlyItems.size} metas anuales.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        if (yearlyItems.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.EmojiEvents,
                    title = "Diseña tu año $yearKey",
                    description = "Organiza tus grandes objetivos por áreas de vida y registra tus logros.",
                    actionLabel = "Añadir meta anual",
                    onActionClick = { showAddDialog = true }
                )
            }
        } else {
            grouped.forEach { (cat, itemsInCat) ->
                item {
                    PlannerCard(modifier = Modifier.fillMaxWidth()) {
                        PillTag(cat)
                        Spacer(modifier = Modifier.height(8.dp))
                        itemsInCat.forEach { item ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Checkbox(
                                    checked = item.completed,
                                    onCheckedChange = {
                                        vm.savePeriodPlan(item.copy(completed = !item.completed, achievement = !item.completed))
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        item.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        textDecoration = if (item.completed) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                    if (!item.targetDate.isNullOrBlank()) {
                                        Text("Fecha: ${item.targetDate}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                IconButton(onClick = { vm.deletePeriodPlan(item.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Meta o logro de $yearKey") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Categoría (Salud, Finanzas, Viajes...)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = targetDate, onValueChange = { targetDate = it }, label = { Text("Fecha importante (opcional)") }, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isAchievement, onCheckedChange = { isAchievement = it })
                        Text("Marcar como logro ya cumplido")
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank(),
                    onClick = {
                        vm.savePeriodPlan(
                            PeriodPlan(
                                periodType = PeriodType.YEARLY.name,
                                periodKey = yearKey,
                                title = title,
                                category = category,
                                targetDate = targetDate.ifBlank { null },
                                completed = isAchievement,
                                achievement = isAchievement
                            )
                        ) {
                            title = ""; targetDate = ""; isAchievement = false; showAddDialog = false
                        }
                    }
                ) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancelar") } }
        )
    }
}
