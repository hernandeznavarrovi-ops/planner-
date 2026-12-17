package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.*
import com.example.ui.*
import com.example.ui.components.*
import java.io.File

// --- 8. GOALS & DREAMS ---
@Composable
fun GoalsScreen(vm: PlannerViewModel) {
    val goals by vm.goals.collectAsStateWithLifecycle()
    val categories = remember(goals) { listOf("Todas") + goals.map { it.category }.distinct() }
    var selectedCategory by remember { mutableStateOf("Todas") }
    var editingGoal by remember { mutableStateOf<GoalItem?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var deletingId by remember { mutableStateOf<String?>(null) }

    val filtered = if (selectedCategory == "Todas") goals else goals.filter { it.category == selectedCategory }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeaderCard(
                title = "Goals & Dreams",
                subtitle = "Metas personales con pasos accionables y progreso real",
                icon = Icons.Outlined.Flag,
                actionLabel = "Nueva meta",
                onActionClick = { editingGoal = GoalItem(deadline = DateUtils.shiftDate(DateUtils.todayKey(), 30)); showDialog = true },
                actionTestTag = "add_goal_button"
            )
        }

        if (categories.size > 1) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Flag,
                    title = "Tus metas y sueños empiezan aquí",
                    description = "Divide un sueño grande en pequeños pasos y observa cómo crece tu progreso.",
                    actionLabel = "Crear primera meta",
                    onActionClick = { editingGoal = GoalItem(deadline = DateUtils.shiftDate(DateUtils.todayKey(), 30)); showDialog = true }
                )
            }
        } else {
            items(filtered, key = { it.id }) { goal ->
                PlannerCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PillTag(goal.category)
                                if (goal.deadline.isNotBlank()) {
                                    PillTag("Límite: ${goal.deadline}", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(goal.title, style = MaterialTheme.typography.titleLarge)
                            if (!goal.description.isNullOrBlank()) {
                                Text(goal.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        ItemActionButtons(
                            onEdit = { editingGoal = goal; showDialog = true },
                            onDelete = { deletingId = goal.id }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LinearProgressIndicator(
                            progress = { (goal.progressPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(50))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("${goal.progressPercent}%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    if (goal.steps.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Pasos:", style = MaterialTheme.typography.labelMedium)
                        goal.steps.forEachIndexed { idx, step ->
                            val isDone = idx.toLong() in goal.doneStepIndices
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { vm.toggleGoalStep(goal, idx) }
                            ) {
                                Checkbox(checked = isDone, onCheckedChange = { vm.toggleGoalStep(goal, idx) })
                                Text(
                                    text = step,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog && editingGoal != null) {
        GoalEditorDialog(
            initial = editingGoal!!,
            onDismiss = { showDialog = false },
            onSave = { g -> vm.saveGoal(g) { showDialog = false } }
        )
    }

    deletingId?.let { id ->
        ConfirmDeleteDialog(
            title = "¿Eliminar meta?",
            onConfirm = { vm.deleteGoal(id); deletingId = null },
            onDismiss = { deletingId = null }
        )
    }
}

@Composable
private fun GoalEditorDialog(
    initial: GoalItem,
    onDismiss: () -> Unit,
    onSave: (GoalItem) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var category by remember { mutableStateOf(initial.category) }
    var deadline by remember { mutableStateOf(initial.deadline) }
    var description by remember { mutableStateOf(initial.description ?: "") }
    var stepsText by remember { mutableStateOf(initial.steps.joinToString("\n")) }
    var manualProgress by remember { mutableStateOf(initial.progressPercent.toFloat()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Nueva meta" else "Editar meta") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Meta o sueño") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Categoría") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text("Fecha límite") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Descripción") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = stepsText,
                    onValueChange = { stepsText = it },
                    label = { Text("Pasos (uno por línea)") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                if (stepsText.isBlank()) {
                    Text("Avance manual: ${manualProgress.toInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(value = manualProgress, onValueChange = { manualProgress = it }, valueRange = 0f..100f)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    val steps = stepsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                    onSave(
                        initial.copy(
                            title = title,
                            category = category,
                            deadline = deadline,
                            description = description.ifBlank { null },
                            steps = steps,
                            progressPercent = manualProgress.toLong()
                        )
                    )
                }
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

// --- 9. VISION BOARD ---
@Composable
fun VisionBoardScreen(vm: PlannerViewModel) {
    val context = LocalContext.current
    val items by vm.visionItems.collectAsStateWithLifecycle()
    var editingItem by remember { mutableStateOf<VisionItem?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var deletingId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeaderCard(
                title = "Vision Board",
                subtitle = "Fotografías, frases inspiradoras y visualización de sueños",
                icon = Icons.Outlined.AutoStories,
                actionLabel = "Agregar tarjeta",
                onActionClick = { editingItem = VisionItem(); showDialog = true },
                actionTestTag = "add_vision_button"
            )
        }

        if (items.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.PhotoLibrary,
                    title = "Crea tu tablero de visión",
                    description = "Agrega imágenes desde tu galería o usa nuestras láminas estéticas junto con tus frases inspiradoras.",
                    actionLabel = "Añadir inspiración",
                    onActionClick = { editingItem = VisionItem(); showDialog = true }
                )
            }
        } else {
            items(items.chunked(2)) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { card ->
                        VisionCardItem(
                            item = card,
                            onEdit = { editingItem = card; showDialog = true },
                            onDelete = { deletingId = card.id },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    if (showDialog && editingItem != null) {
        VisionEditorDialog(
            initial = editingItem!!,
            onDismiss = { showDialog = false },
            onSave = { v -> vm.saveVisionItem(v) { showDialog = false } }
        )
    }

    deletingId?.let { id ->
        ConfirmDeleteDialog(
            title = "¿Eliminar del Vision Board?",
            onConfirm = { vm.deleteVisionItem(id); deletingId = null },
            onDismiss = { deletingId = null }
        )
    }
}

@Composable
private fun VisionCardItem(
    item: VisionItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    PlannerCard(modifier = modifier) {
        VisionImageView(
            imageSource = item.imageSource,
            contentDescription = item.title,
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp)
                .clip(RoundedCornerShape(14.dp))
        )
        Spacer(modifier = Modifier.height(10.dp))
        PillTag(item.category)
        Spacer(modifier = Modifier.height(6.dp))
        Text(item.title, style = MaterialTheme.typography.titleMedium)
        if (!item.quote.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "\"${item.quote}\"",
                style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            ItemActionButtons(onEdit = onEdit, onDelete = onDelete)
        }
    }
}

@Composable
private fun VisionImageView(
    imageSource: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    when (imageSource) {
        "preset:vision_placeholder" -> Image(
            painter = painterResource(R.drawable.img_vision_placeholder),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
        "preset:dashboard_banner" -> Image(
            painter = painterResource(R.drawable.img_dashboard_banner),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
        "preset:auth_hero" -> Image(
            painter = painterResource(R.drawable.img_auth_hero),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
        else -> {
            val file = File(imageSource)
            AsyncImage(
                model = if (file.exists()) file else imageSource,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                placeholder = painterResource(R.drawable.img_vision_placeholder),
                error = painterResource(R.drawable.img_vision_placeholder),
                modifier = modifier
            )
        }
    }
}

@Composable
private fun VisionEditorDialog(
    initial: VisionItem,
    onDismiss: () -> Unit,
    onSave: (VisionItem) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(initial.title) }
    var quote by remember { mutableStateOf(initial.quote ?: "") }
    var category by remember { mutableStateOf(initial.category) }
    var imageSource by remember { mutableStateOf(initial.imageSource) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            ImageStorageHelper.copyPickedImageToInternalStorage(context, uri)?.let { path ->
                imageSource = path
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Nueva tarjeta de visión" else "Editar tarjeta") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VisionImageView(
                    imageSource = imageSource,
                    contentDescription = "Vista previa",
                    modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(12.dp))
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Elegir foto") }
                    OutlinedButton(
                        onClick = {
                            imageSource = when (imageSource) {
                                "preset:vision_placeholder" -> "preset:dashboard_banner"
                                "preset:dashboard_banner" -> "preset:auth_hero"
                                else -> "preset:vision_placeholder"
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Lámina estética") }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título / Sueño") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = quote, onValueChange = { quote = it }, label = { Text("Frase inspiradora") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Categoría") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = { onSave(initial.copy(title = title, quote = quote.ifBlank { null }, category = category, imageSource = imageSource)) }
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

// --- 10. HABIT TRACKER ---
@Composable
fun HabitTrackerScreen(vm: PlannerViewModel) {
    val habits by vm.habits.collectAsStateWithLifecycle()
    val today = remember { DateUtils.todayKey() }
    val monthKey = remember { DateUtils.currentMonthKey() }
    val last14Days = remember(today) { DateUtils.lastNDays(14, today) }
    var editingHabit by remember { mutableStateOf<HabitItem?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var deletingId by remember { mutableStateOf<String?>(null) }

    val totalDoneToday = habits.count { today in it.completedDates }
    val overallPct = if (habits.isEmpty()) 0 else (totalDoneToday * 100) / habits.size

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeaderCard(
                title = "Habit Tracker",
                subtitle = "Seguimiento diario, vista mensual, porcentajes y rachas",
                icon = Icons.Outlined.CheckCircle,
                actionLabel = "Nuevo hábito",
                onActionClick = { editingHabit = HabitItem(); showDialog = true },
                actionTestTag = "add_habit_button"
            )
        }

        item {
            PlannerCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Cumplimiento de hoy", style = MaterialTheme.typography.titleMedium)
                        Text("$totalDoneToday de ${habits.size} hábitos completados", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("$overallPct%", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        if (habits.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.CheckCircle,
                    title = "Construye hábitos que ames",
                    description = "Registra tus rutinas diarias y sigue tu racha día a día.",
                    actionLabel = "Crear hábito",
                    onActionClick = { editingHabit = HabitItem(); showDialog = true }
                )
            }
        } else {
            items(habits, key = { it.id }) { habit ->
                val doneToday = today in habit.completedDates
                val streak = DateUtils.calculateHabitStreak(habit.completedDates, today)
                val monthCount = habit.completedDates.count { it.startsWith(monthKey) }
                val habitColor = parseHexColor(habit.colorHex)

                PlannerCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = doneToday,
                            onCheckedChange = { vm.toggleHabitDate(habit, today) }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(habit.name, style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PillTag(habit.category)
                                PillTag("Racha: $streak días", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
                                PillTag("$monthCount días este mes", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        ItemActionButtons(
                            onEdit = { editingHabit = habit; showDialog = true },
                            onDelete = { deletingId = habit.id }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Últimos 14 días (toca para marcar):", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        last14Days.forEach { dKey ->
                            val isDone = dKey in habit.completedDates
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(if (isDone) habitColor else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { vm.toggleHabitDate(habit, dKey) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = DateUtils.dayNumber(dKey),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isDone) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog && editingHabit != null) {
        HabitEditorDialog(
            initial = editingHabit!!,
            onDismiss = { showDialog = false },
            onSave = { h -> vm.saveHabit(h) { showDialog = false } }
        )
    }

    deletingId?.let { id ->
        ConfirmDeleteDialog(
            title = "¿Eliminar hábito?",
            onConfirm = { vm.deleteHabit(id); deletingId = null },
            onDismiss = { deletingId = null }
        )
    }
}

@Composable
private fun HabitEditorDialog(
    initial: HabitItem,
    onDismiss: () -> Unit,
    onSave: (HabitItem) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var category by remember { mutableStateOf(initial.category) }
    var targetDays by remember { mutableStateOf(initial.targetDaysPerWeek.toFloat()) }
    var colorHex by remember { mutableStateOf(initial.colorHex) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Nuevo hábito" else "Editar hábito") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre del hábito") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Categoría") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Meta semanal: ${targetDays.toInt()} días", style = MaterialTheme.typography.labelMedium)
                Slider(value = targetDays, onValueChange = { targetDays = it }, valueRange = 1f..7f, steps = 5)
                ColorSwatchRow(PlannerPaletteHexes, colorHex) { colorHex = it }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = { onSave(initial.copy(name = name, category = category, targetDaysPerWeek = targetDays.toLong(), colorHex = colorHex)) }
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
