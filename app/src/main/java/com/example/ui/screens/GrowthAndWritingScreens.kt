package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.*
import com.example.ui.components.*
import java.util.Locale

// --- 17. STUDY PLANNER ---
@Composable
fun StudyPlannerScreen(vm: PlannerViewModel) {
    val itemsList by vm.studyItems.collectAsStateWithLifecycle()
    var filterType by remember { mutableStateOf<StudyItemType?>(null) }
    var editingItem by remember { mutableStateOf<StudyItem?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var deletingId by remember { mutableStateOf<String?>(null) }

    val filtered = itemsList.filter { filterType == null || it.itemType == filterType?.name }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeaderCard(
                title = "Study Planner",
                subtitle = "Materias, horarios de estudio, tareas y fechas de exámenes",
                icon = Icons.Outlined.School,
                actionLabel = "Agregar",
                onActionClick = { editingItem = StudyItem(dueDate = DateUtils.todayKey()); showDialog = true },
                actionTestTag = "add_study_button"
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(selected = filterType == null, onClick = { filterType = null }, label = { Text("Todo") }) }
                items(StudyItemType.entries) { st ->
                    FilterChip(selected = filterType == st, onClick = { filterType = st }, label = { Text(st.label) })
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.School,
                    title = "Organiza tus estudios",
                    description = "Lleva el control de tus cursos, entregas, horarios y exámenes en un solo lugar.",
                    actionLabel = "Añadir actividad",
                    onActionClick = { editingItem = StudyItem(dueDate = DateUtils.todayKey()); showDialog = true }
                )
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                PlannerCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = item.completed, onCheckedChange = { vm.toggleStudyCompleted(item) })
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PillTag(item.subject)
                                PillTag(StudyItemType.safeFrom(item.itemType).label, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                item.title,
                                style = MaterialTheme.typography.titleMedium,
                                textDecoration = if (item.completed) TextDecoration.LineThrough else TextDecoration.None
                            )
                            val meta = listOfNotNull(
                                item.dueDate?.takeIf { it.isNotBlank() }?.let { "Fecha: $it" },
                                item.scheduleTime?.takeIf { it.isNotBlank() }?.let { "Horario: $it" },
                                item.grade?.takeIf { it.isNotBlank() }?.let { "Nota: $it" }
                            ).joinToString(" • ")
                            if (meta.isNotBlank()) {
                                Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        ItemActionButtons(onEdit = { editingItem = item; showDialog = true }, onDelete = { deletingId = item.id })
                    }
                }
            }
        }
    }

    if (showDialog && editingItem != null) {
        StudyEditorDialog(
            initial = editingItem!!,
            onDismiss = { showDialog = false },
            onSave = { s -> vm.saveStudyItem(s) { showDialog = false } }
        )
    }
    deletingId?.let { id ->
        ConfirmDeleteDialog("¿Eliminar actividad académica?", { vm.deleteStudyItem(id); deletingId = null }, { deletingId = null })
    }
}

@Composable
private fun StudyEditorDialog(initial: StudyItem, onDismiss: () -> Unit, onSave: (StudyItem) -> Unit) {
    var subject by remember { mutableStateOf(initial.subject) }
    var title by remember { mutableStateOf(initial.title) }
    var itemType by remember { mutableStateOf(StudyItemType.safeFrom(initial.itemType)) }
    var dueDate by remember { mutableStateOf(initial.dueDate ?: "") }
    var scheduleTime by remember { mutableStateOf(initial.scheduleTime ?: "") }
    var grade by remember { mutableStateOf(initial.grade ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Nueva actividad académica" else "Editar actividad") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(StudyItemType.entries) { st ->
                        FilterChip(selected = itemType == st, onClick = { itemType = st }, label = { Text(st.label) })
                    }
                }
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Materia / Curso") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("Fecha") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = scheduleTime, onValueChange = { scheduleTime = it }, label = { Text("Horario") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = grade, onValueChange = { grade = it }, label = { Text("Calificación (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = subject.isNotBlank() && title.isNotBlank(),
                onClick = { onSave(initial.copy(subject = subject, title = title, itemType = itemType.name, dueDate = dueDate.ifBlank { null }, scheduleTime = scheduleTime.ifBlank { null }, grade = grade.ifBlank { null })) }
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

// --- 18. CAREER PLANNER ---
@Composable
fun CareerPlannerScreen(vm: PlannerViewModel) {
    val itemsList by vm.careerItems.collectAsStateWithLifecycle()
    var filterType by remember { mutableStateOf<CareerItemType?>(null) }
    var editingItem by remember { mutableStateOf<CareerItem?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var deletingId by remember { mutableStateOf<String?>(null) }

    val filtered = itemsList.filter { filterType == null || it.itemType == filterType?.name }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeaderCard(
                title = "Career Planner",
                subtitle = "Metas profesionales, postulaciones, entrevistas y proyectos",
                icon = Icons.Outlined.WorkOutline,
                actionLabel = "Agregar",
                onActionClick = { editingItem = CareerItem(date = DateUtils.todayKey()); showDialog = true },
                actionTestTag = "add_career_button"
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(selected = filterType == null, onClick = { filterType = null }, label = { Text("Todo") }) }
                items(CareerItemType.entries) { ct ->
                    FilterChip(selected = filterType == ct, onClick = { filterType = ct }, label = { Text(ct.label) })
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.WorkOutline,
                    title = "Impulsa tu crecimiento profesional",
                    description = "Haz seguimiento a tus postulaciones, entrevistas y proyectos clave.",
                    actionLabel = "Crear registro",
                    onActionClick = { editingItem = CareerItem(date = DateUtils.todayKey()); showDialog = true }
                )
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                PlannerCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.Top) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PillTag(CareerItemType.safeFrom(item.itemType).label)
                                PillTag(CareerStatus.safeFrom(item.status).label, MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                            val sub = listOfNotNull(item.companyOrContext, item.date).filter { it.isNotBlank() }.joinToString(" • ")
                            if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (!item.notes.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(item.notes, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        ItemActionButtons(onEdit = { editingItem = item; showDialog = true }, onDelete = { deletingId = item.id })
                    }
                }
            }
        }
    }

    if (showDialog && editingItem != null) {
        CareerEditorDialog(editingItem!!, { showDialog = false }) { c -> vm.saveCareerItem(c) { showDialog = false } }
    }
    deletingId?.let { id ->
        ConfirmDeleteDialog("¿Eliminar registro profesional?", { vm.deleteCareerItem(id); deletingId = null }, { deletingId = null })
    }
}

@Composable
private fun CareerEditorDialog(initial: CareerItem, onDismiss: () -> Unit, onSave: (CareerItem) -> Unit) {
    var title by remember { mutableStateOf(initial.title) }
    var company by remember { mutableStateOf(initial.companyOrContext ?: "") }
    var itemType by remember { mutableStateOf(CareerItemType.safeFrom(initial.itemType)) }
    var status by remember { mutableStateOf(CareerStatus.safeFrom(initial.status)) }
    var date by remember { mutableStateOf(initial.date ?: "") }
    var notes by remember { mutableStateOf(initial.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Nuevo registro profesional" else "Editar registro") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CareerItemType.entries) { ct -> FilterChip(selected = itemType == ct, onClick = { itemType = ct }, label = { Text(ct.label) }) }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Puesto / Meta / Proyecto") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = company, onValueChange = { company = it }, label = { Text("Empresa / Contexto") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Fecha") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CareerStatus.entries) { st -> FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.label) }) }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notas") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(enabled = title.isNotBlank(), onClick = {
                onSave(initial.copy(title = title, companyOrContext = company.ifBlank { null }, itemType = itemType.name, status = status.name, date = date.ifBlank { null }, notes = notes.ifBlank { null }))
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

// --- 19. TRAVEL PLANNER ---
@Composable
fun TravelPlannerScreen(vm: PlannerViewModel) {
    val trips by vm.trips.collectAsStateWithLifecycle()
    var filterStatus by remember { mutableStateOf<TripStatus?>(null) }
    var editingTrip by remember { mutableStateOf<TripPlan?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var deletingId by remember { mutableStateOf<String?>(null) }

    val filtered = trips.filter { filterStatus == null || it.status == filterStatus?.name }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeaderCard(
                title = "Travel Planner",
                subtitle = "Destinos soñados, itinerarios, presupuesto y equipaje",
                icon = Icons.Outlined.FlightTakeoff,
                actionLabel = "Nuevo viaje",
                onActionClick = { editingTrip = TripPlan(); showDialog = true },
                actionTestTag = "add_trip_button"
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = filterStatus == null, onClick = { filterStatus = null }, label = { Text("Todos") })
                TripStatus.entries.forEach { st ->
                    FilterChip(selected = filterStatus == st, onClick = { filterStatus = st }, label = { Text(st.label) })
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.FlightTakeoff,
                    title = "Planifica tu próxima aventura",
                    description = "Guarda destinos soñados, organiza tu itinerario, controla el presupuesto y marca tu lista de equipaje.",
                    actionLabel = "Crear viaje",
                    onActionClick = { editingTrip = TripPlan(); showDialog = true }
                )
            }
        } else {
            items(filtered, key = { it.id }) { trip ->
                PlannerCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.Top) {
                        Column(modifier = Modifier.weight(1f)) {
                            PillTag(TripStatus.safeFrom(trip.status).label)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(trip.destination, style = MaterialTheme.typography.titleLarge)
                            val dates = listOfNotNull(trip.startDate, trip.endDate).filter { it.isNotBlank() }.joinToString(" → ")
                            if (dates.isNotBlank()) Text(dates, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        ItemActionButtons(onEdit = { editingTrip = trip; showDialog = true }, onDelete = { deletingId = trip.id })
                    }
                    if (trip.budget > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(String.format(Locale.US, "Presupuesto: $%.2f • Gastado: $%.2f", trip.budget, trip.spent), style = MaterialTheme.typography.bodySmall)
                        LinearProgressIndicator(
                            progress = { (trip.spent / trip.budget).toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50))
                        )
                    }
                    if (trip.itinerary.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Itinerario:", style = MaterialTheme.typography.labelMedium)
                        trip.itinerary.forEach { step -> Text("• $step", style = MaterialTheme.typography.bodySmall) }
                    }
                    if (trip.packingList.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Equipaje (${trip.packedItems.size}/${trip.packingList.size}):", style = MaterialTheme.typography.labelMedium)
                        trip.packingList.forEach { item ->
                            val packed = item in trip.packedItems
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().clickable { vm.togglePackingItem(trip, item) }
                            ) {
                                Checkbox(checked = packed, onCheckedChange = { vm.togglePackingItem(trip, item) })
                                Text(item, style = MaterialTheme.typography.bodySmall, textDecoration = if (packed) TextDecoration.LineThrough else TextDecoration.None)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog && editingTrip != null) {
        TripEditorDialog(editingTrip!!, { showDialog = false }) { t -> vm.saveTrip(t) { showDialog = false } }
    }
    deletingId?.let { id ->
        ConfirmDeleteDialog("¿Eliminar viaje?", { vm.deleteTrip(id); deletingId = null }, { deletingId = null })
    }
}

@Composable
private fun TripEditorDialog(initial: TripPlan, onDismiss: () -> Unit, onSave: (TripPlan) -> Unit) {
    var destination by remember { mutableStateOf(initial.destination) }
    var status by remember { mutableStateOf(TripStatus.safeFrom(initial.status)) }
    var startDate by remember { mutableStateOf(initial.startDate ?: "") }
    var endDate by remember { mutableStateOf(initial.endDate ?: "") }
    var budgetText by remember { mutableStateOf(if (initial.budget > 0) initial.budget.toString() else "0") }
    var spentText by remember { mutableStateOf(if (initial.spent > 0) initial.spent.toString() else "0") }
    var itineraryText by remember { mutableStateOf(initial.itinerary.joinToString("\n")) }
    var packingText by remember { mutableStateOf(initial.packingList.joinToString(", ")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Nuevo viaje" else "Editar viaje") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = destination, onValueChange = { destination = it }, label = { Text("Destino") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TripStatus.entries.forEach { st -> FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.label) }) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { Text("Salida") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = endDate, onValueChange = { endDate = it }, label = { Text("Regreso") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = budgetText, onValueChange = { budgetText = it }, label = { Text("Presupuesto") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = spentText, onValueChange = { spentText = it }, label = { Text("Gastado") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = itineraryText, onValueChange = { itineraryText = it }, label = { Text("Itinerario (uno por línea)") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = packingText, onValueChange = { packingText = it }, label = { Text("Equipaje (separado por coma)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(enabled = destination.isNotBlank(), onClick = {
                onSave(
                    initial.copy(
                        destination = destination,
                        status = status.name,
                        startDate = startDate.ifBlank { null },
                        endDate = endDate.ifBlank { null },
                        budget = budgetText.toDoubleOrNull() ?: 0.0,
                        spent = spentText.toDoubleOrNull() ?: 0.0,
                        itinerary = itineraryText.lines().map { it.trim() }.filter { it.isNotEmpty() },
                        packingList = packingText.split(",", "\n").map { it.trim() }.filter { it.isNotEmpty() }
                    )
                )
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

// --- 20. BOOKS & READING ---
@Composable
fun BooksReadingScreen(vm: PlannerViewModel) {
    val books by vm.books.collectAsStateWithLifecycle()
    var filterStatus by remember { mutableStateOf<BookStatus?>(null) }
    var editingBook by remember { mutableStateOf<BookEntry?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var deletingId by remember { mutableStateOf<String?>(null) }

    val filtered = books.filter { filterStatus == null || it.status == filterStatus?.name }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeaderCard(
                title = "Books & Reading",
                subtitle = "Biblioteca personal, progreso de lectura y reseñas",
                icon = Icons.Outlined.MenuBook,
                actionLabel = "Agregar libro",
                onActionClick = { editingBook = BookEntry(); showDialog = true },
                actionTestTag = "add_book_button"
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = filterStatus == null, onClick = { filterStatus = null }, label = { Text("Todos (${books.size})") })
                BookStatus.entries.forEach { st ->
                    FilterChip(selected = filterStatus == st, onClick = { filterStatus = st }, label = { Text(st.label) })
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.MenuBook,
                    title = "Tu biblioteca personal",
                    description = "Lleva la lista de libros pendientes, tu avance por página y tus reseñas favoritas.",
                    actionLabel = "Añadir libro",
                    onActionClick = { editingBook = BookEntry(); showDialog = true }
                )
            }
        } else {
            items(filtered, key = { it.id }) { book ->
                val pct = if (book.totalPages > 0) (book.currentPage.toFloat() / book.totalPages.toFloat()).coerceIn(0f, 1f) else 0f
                PlannerCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.Top) {
                        Column(modifier = Modifier.weight(1f)) {
                            PillTag(BookStatus.safeFrom(book.status).label)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(book.title, style = MaterialTheme.typography.titleMedium)
                            Text(book.author, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        ItemActionButtons(onEdit = { editingBook = book; showDialog = true }, onDelete = { deletingId = book.id })
                    }
                    if (book.totalPages > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)))
                        Text("${book.currentPage} / ${book.totalPages} páginas (${(pct * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall)
                    }
                    if (book.rating > 0) {
                        Spacer(modifier = Modifier.height(6.dp))
                        RatingBar(rating = book.rating.toInt())
                    }
                    if (!book.review.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(book.review, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    if (showDialog && editingBook != null) {
        BookEditorDialog(editingBook!!, { showDialog = false }) { b -> vm.saveBook(b) { showDialog = false } }
    }
    deletingId?.let { id ->
        ConfirmDeleteDialog("¿Eliminar libro?", { vm.deleteBook(id); deletingId = null }, { deletingId = null })
    }
}

@Composable
private fun BookEditorDialog(initial: BookEntry, onDismiss: () -> Unit, onSave: (BookEntry) -> Unit) {
    var title by remember { mutableStateOf(initial.title) }
    var author by remember { mutableStateOf(initial.author) }
    var status by remember { mutableStateOf(BookStatus.safeFrom(initial.status)) }
    var currentPage by remember { mutableStateOf(initial.currentPage.toString()) }
    var totalPages by remember { mutableStateOf(initial.totalPages.toString()) }
    var rating by remember { mutableStateOf(initial.rating.toInt()) }
    var review by remember { mutableStateOf(initial.review ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Agregar libro" else "Editar libro") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("Autor") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BookStatus.entries.forEach { st -> FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.label) }) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = currentPage, onValueChange = { currentPage = it }, label = { Text("Pág. actual") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = totalPages, onValueChange = { totalPages = it }, label = { Text("Total pág.") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
                Text("Calificación", style = MaterialTheme.typography.labelMedium)
                RatingBar(rating = rating, onRatingChange = { rating = it })
                OutlinedTextField(value = review, onValueChange = { review = it }, label = { Text("Reseña personal") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(enabled = title.isNotBlank() && author.isNotBlank(), onClick = {
                onSave(
                    initial.copy(
                        title = title,
                        author = author,
                        status = status.name,
                        currentPage = currentPage.toLongOrNull() ?: 0L,
                        totalPages = totalPages.toLongOrNull() ?: 0L,
                        rating = rating.toLong(),
                        review = review.ifBlank { null }
                    )
                )
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

// --- 21. MY JOURNAL ---
@Composable
fun MyJournalScreen(vm: PlannerViewModel) {
    val entries by vm.journalEntries.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var editingEntry by remember { mutableStateOf<JournalEntry?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var deletingId by remember { mutableStateOf<String?>(null) }

    val filtered = entries
        .filter {
            query.isBlank() ||
                it.title.contains(query, ignoreCase = true) ||
                it.content.contains(query, ignoreCase = true) ||
                (it.mood?.contains(query, ignoreCase = true) == true)
        }
        .sortedByDescending { it.date }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeaderCard(
                title = "My Journal",
                subtitle = "Tu diario personal por fecha con búsqueda",
                icon = Icons.Outlined.EditNote,
                actionLabel = "Escribir",
                onActionClick = { editingEntry = JournalEntry(date = DateUtils.todayKey()); showDialog = true },
                actionTestTag = "add_journal_button"
            )
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Buscar en entradas anteriores...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.EditNote,
                    title = "Un espacio seguro para tus pensamientos",
                    description = "Escribe libremente sobre tu día, emociones y aprendizajes.",
                    actionLabel = "Nueva entrada",
                    onActionClick = { editingEntry = JournalEntry(date = DateUtils.todayKey()); showDialog = true }
                )
            }
        } else {
            items(filtered, key = { it.id }) { entry ->
                PlannerCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.Top) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PillTag(DateUtils.formatShortDate(entry.date))
                                if (!entry.mood.isNullOrBlank()) {
                                    PillTag(entry.mood, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(entry.title, style = MaterialTheme.typography.titleMedium)
                        }
                        ItemActionButtons(onEdit = { editingEntry = entry; showDialog = true }, onDelete = { deletingId = entry.id })
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(entry.content, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }

    if (showDialog && editingEntry != null) {
        JournalEditorDialog(editingEntry!!, { showDialog = false }) { j -> vm.saveJournalEntry(j) { showDialog = false } }
    }
    deletingId?.let { id ->
        ConfirmDeleteDialog("¿Eliminar entrada del diario?", { vm.deleteJournalEntry(id); deletingId = null }, { deletingId = null })
    }
}

@Composable
private fun JournalEditorDialog(initial: JournalEntry, onDismiss: () -> Unit, onSave: (JournalEntry) -> Unit) {
    var title by remember { mutableStateOf(initial.title) }
    var date by remember { mutableStateOf(initial.date.ifBlank { DateUtils.todayKey() }) }
    var mood by remember { mutableStateOf(initial.mood ?: "Serena") }
    var content by remember { mutableStateOf(initial.content) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Nueva entrada de diario" else "Editar entrada") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Fecha") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = mood, onValueChange = { mood = it }, label = { Text("Estado de ánimo") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Escribe libremente...") }, minLines = 5, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(enabled = title.isNotBlank() && content.isNotBlank() && date.length == 10, onClick = {
                onSave(initial.copy(title = title, date = date, mood = mood.ifBlank { null }, content = content))
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

// --- 22. GRATITUDE JOURNAL ---
@Composable
fun GratitudeJournalScreen(vm: PlannerViewModel) {
    val entries by vm.gratitudeEntries.collectAsStateWithLifecycle()
    val today = remember { DateUtils.todayKey() }
    val todayEntry = entries.firstOrNull { it.date == today }

    var item1 by remember(todayEntry) { mutableStateOf(todayEntry?.item1 ?: "") }
    var item2 by remember(todayEntry) { mutableStateOf(todayEntry?.item2 ?: "") }
    var item3 by remember(todayEntry) { mutableStateOf(todayEntry?.item3 ?: "") }
    var reflection by remember(todayEntry) { mutableStateOf(todayEntry?.reflection ?: "") }
    var deletingId by remember { mutableStateOf<String?>(null) }

    val history = entries.sortedByDescending { it.date }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeaderCard(
                title = "Gratitude Journal",
                subtitle = "Tres cosas por las que agradecer cada día",
                icon = Icons.Outlined.FavoriteBorder
            )
        }

        item {
            PlannerCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            ) {
                Text("Hoy agradezco por... (${DateUtils.formatShortDate(today)})", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(value = item1, onValueChange = { item1 = it }, label = { Text("1. Primer agradecimiento") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = item2, onValueChange = { item2 = it }, label = { Text("2. Segundo agradecimiento") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = item3, onValueChange = { item3 = it }, label = { Text("3. Tercer agradecimiento") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = reflection, onValueChange = { reflection = it }, label = { Text("Reflexión diaria") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    enabled = item1.isNotBlank(),
                    onClick = {
                        vm.saveGratitudeEntry(
                            (todayEntry ?: GratitudeEntry(date = today)).copy(
                                date = today,
                                item1 = item1,
                                item2 = item2.ifBlank { null },
                                item3 = item3.ifBlank { null },
                                reflection = reflection.ifBlank { null }
                            )
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Guardar gratitud de hoy") }
            }
        }

        item { Text("Historial de gratitud", style = MaterialTheme.typography.titleMedium) }

        if (history.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.FavoriteBorder,
                    title = "Comienza tu práctica diaria",
                    description = "Al guardar tus tres agradecimientos de hoy aparecerán aquí como recuerdo."
                )
            }
        } else {
            items(history, key = { it.id }) { gr ->
                PlannerCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PillTag(DateUtils.formatDisplayDate(gr.date))
                        IconButton(onClick = { deletingId = gr.id }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("1. ${gr.item1}", style = MaterialTheme.typography.bodyMedium)
                    if (!gr.item2.isNullOrBlank()) Text("2. ${gr.item2}", style = MaterialTheme.typography.bodyMedium)
                    if (!gr.item3.isNullOrBlank()) Text("3. ${gr.item3}", style = MaterialTheme.typography.bodyMedium)
                    if (!gr.reflection.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(gr.reflection, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    deletingId?.let { id ->
        ConfirmDeleteDialog("¿Eliminar registro de gratitud?", { vm.deleteGratitudeEntry(id); deletingId = null }, { deletingId = null })
    }
}

// --- 23. NOTES & IDEAS ---
@Composable
fun NotesIdeasScreen(vm: PlannerViewModel) {
    val notesList by vm.notes.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Todas") }
    var editingNote by remember { mutableStateOf<NoteItem?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var deletingId by remember { mutableStateOf<String?>(null) }

    val categories = remember(notesList) { listOf("Todas") + notesList.map { it.category }.distinct() }
    val filtered = notesList
        .filter { selectedCategory == "Todas" || it.category == selectedCategory }
        .filter { query.isBlank() || it.title.contains(query, ignoreCase = true) || it.content.contains(query, ignoreCase = true) }
        .sortedByDescending { it.pinned }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeaderCard(
                title = "Notes & Ideas",
                subtitle = "Notas rápidas, ideas creativas y búsqueda por categoría",
                icon = Icons.Outlined.Lightbulb,
                actionLabel = "Nueva nota",
                onActionClick = { editingNote = NoteItem(); showDialog = true },
                actionTestTag = "add_note_button"
            )
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Buscar notas e ideas...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (categories.size > 1) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { cat ->
                        FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat }, label = { Text(cat) })
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Lightbulb,
                    title = "Captura cada idea brillante",
                    description = "Crea notas clasificadas por categoría y fija las más importantes.",
                    actionLabel = "Crear nota",
                    onActionClick = { editingNote = NoteItem(); showDialog = true }
                )
            }
        } else {
            items(filtered, key = { it.id }) { note ->
                PlannerCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = parseHexColor(note.colorHex, MaterialTheme.colorScheme.surface)
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Column(modifier = Modifier.weight(1f)) {
                            PillTag(note.category)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(note.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        }
                        IconButton(onClick = { vm.toggleNotePinned(note) }) {
                            Icon(
                                Icons.Rounded.PushPin,
                                contentDescription = "Fijar nota",
                                tint = if (note.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        }
                        ItemActionButtons(onEdit = { editingNote = note; showDialog = true }, onDelete = { deletingId = note.id })
                    }
                    if (note.content.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(note.content, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }

    if (showDialog && editingNote != null) {
        NoteEditorDialog(editingNote!!, { showDialog = false }) { n -> vm.saveNote(n) { showDialog = false } }
    }
    deletingId?.let { id ->
        ConfirmDeleteDialog("¿Eliminar nota?", { vm.deleteNote(id); deletingId = null }, { deletingId = null })
    }
}

@Composable
private fun NoteEditorDialog(initial: NoteItem, onDismiss: () -> Unit, onSave: (NoteItem) -> Unit) {
    var title by remember { mutableStateOf(initial.title) }
    var category by remember { mutableStateOf(initial.category) }
    var content by remember { mutableStateOf(initial.content) }
    var colorHex by remember { mutableStateOf(initial.colorHex) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Nueva nota" else "Editar nota") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Categoría") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Contenido") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                Text("Color de tarjeta", style = MaterialTheme.typography.labelMedium)
                ColorSwatchRow(NotePastelHexes, colorHex) { colorHex = it }
            }
        },
        confirmButton = {
            Button(enabled = title.isNotBlank(), onClick = {
                onSave(initial.copy(title = title, category = category, content = content, colorHex = colorHex))
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
