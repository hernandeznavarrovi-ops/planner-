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
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.*
import com.example.ui.components.*

// --- 13. SELF CARE ---
@Composable
fun SelfCareScreen(vm: PlannerViewModel) {
    val itemsList by vm.selfCareItems.collectAsStateWithLifecycle()
    val today = remember { DateUtils.todayKey() }
    var selectedFilter by remember { mutableStateOf<String>("ALL") }
    var editingItem by remember { mutableStateOf<SelfCareItem?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var deletingId by remember { mutableStateOf<String?>(null) }

    val filtered = when (selectedFilter) {
        "ALL" -> itemsList
        "FAVORITES" -> itemsList.filter { it.favorite }
        else -> itemsList.filter { it.routineType == selectedFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeaderCard(
                title = "Self Care",
                subtitle = "Rutinas de autocuidado, actividades favoritas y bienestar",
                icon = Icons.Outlined.Spa,
                actionLabel = "Nueva rutina",
                onActionClick = { editingItem = SelfCareItem(); showDialog = true },
                actionTestTag = "add_selfcare_button"
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(selected = selectedFilter == "ALL", onClick = { selectedFilter = "ALL" }, label = { Text("Todas") })
                }
                item {
                    FilterChip(selected = selectedFilter == "FAVORITES", onClick = { selectedFilter = "FAVORITES" }, label = { Text("Favoritas") })
                }
                items(RoutineType.entries) { rt ->
                    FilterChip(selected = selectedFilter == rt.name, onClick = { selectedFilter = rt.name }, label = { Text(rt.label) })
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Spa,
                    title = "Regálate momentos de calma",
                    description = "Guarda tus rituales de skincare, lectura, baños relajantes o caminatas favoritas.",
                    actionLabel = "Agregar ritual",
                    onActionClick = { editingItem = SelfCareItem(); showDialog = true }
                )
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                val doneToday = today in item.completedDates
                PlannerCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = doneToday, onCheckedChange = { vm.toggleSelfCareDoneToday(item, today) })
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                PillTag(RoutineType.safeFrom(item.routineType).label)
                                Text("Bienestar: ${item.moodScore}/5", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (!item.notes.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(item.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { vm.toggleSelfCareFavorite(item) }) {
                            Icon(
                                imageVector = if (item.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favorita",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        ItemActionButtons(
                            onEdit = { editingItem = item; showDialog = true },
                            onDelete = { deletingId = item.id }
                        )
                    }
                }
            }
        }
    }

    if (showDialog && editingItem != null) {
        SelfCareEditorDialog(
            initial = editingItem!!,
            onDismiss = { showDialog = false },
            onSave = { item -> vm.saveSelfCare(item) { showDialog = false } }
        )
    }

    deletingId?.let { id ->
        ConfirmDeleteDialog(
            title = "¿Eliminar rutina?",
            onConfirm = { vm.deleteSelfCare(id); deletingId = null },
            onDismiss = { deletingId = null }
        )
    }
}

@Composable
private fun SelfCareEditorDialog(
    initial: SelfCareItem,
    onDismiss: () -> Unit,
    onSave: (SelfCareItem) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var routineType by remember { mutableStateOf(RoutineType.safeFrom(initial.routineType)) }
    var favorite by remember { mutableStateOf(initial.favorite) }
    var moodScore by remember { mutableStateOf(initial.moodScore.toInt()) }
    var notes by remember { mutableStateOf(initial.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Nueva rutina de autocuidado" else "Editar rutina") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Actividad o ritual") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RoutineType.entries.forEach { rt ->
                        FilterChip(selected = routineType == rt, onClick = { routineType = rt }, label = { Text(rt.label) })
                    }
                }
                Text("Sensación de bienestar", style = MaterialTheme.typography.labelMedium)
                RatingBar(rating = moodScore, onRatingChange = { moodScore = it })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = favorite, onCheckedChange = { favorite = it })
                    Text("Agregar a actividades favoritas")
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notas") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    onSave(
                        initial.copy(
                            title = title,
                            routineType = routineType.name,
                            favorite = favorite,
                            moodScore = moodScore.toLong(),
                            notes = notes.ifBlank { null }
                        )
                    )
                }
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

// --- 14. HEALTH & WELLNESS ---
@Composable
fun HealthWellnessScreen(vm: PlannerViewModel) {
    val logs by vm.wellnessLogs.collectAsStateWithLifecycle()
    var selectedDate by remember { mutableStateOf(DateUtils.todayKey()) }
    val currentLog = logs.firstOrNull { it.date == selectedDate } ?: WellnessLog(date = selectedDate)

    var waterGlasses by remember(selectedDate, currentLog) { mutableStateOf(currentLog.waterGlasses.toInt()) }
    var waterGoal by remember(selectedDate, currentLog) { mutableStateOf(currentLog.waterGoal.toInt().coerceAtLeast(1)) }
    var sleepHours by remember(selectedDate, currentLog) { mutableStateOf(currentLog.sleepHours.toFloat()) }
    var exerciseMinutes by remember(selectedDate, currentLog) { mutableStateOf(currentLog.exerciseMinutes.toString()) }
    var exerciseType by remember(selectedDate, currentLog) { mutableStateOf(currentLog.exerciseType ?: "") }
    var habitsList by remember(selectedDate, currentLog) { mutableStateOf(currentLog.healthyHabits) }
    var newHealthyHabit by remember { mutableStateOf("") }
    var notes by remember(selectedDate, currentLog) { mutableStateOf(currentLog.notes ?: "") }

    val defaultHealthyOptions = listOf("Desayuno nutritivo", "Sin azúcar añadida", "Estiramiento", "Pausa sin pantallas", "Vitaminas")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeaderCard(
                title = "Health & Wellness",
                subtitle = "Agua, descanso, ejercicio y hábitos saludables diarios",
                icon = Icons.Outlined.MonitorHeart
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

        // Water Tracker
        item {
            PlannerCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Hidratación", style = MaterialTheme.typography.titleMedium)
                        Text("$waterGlasses de $waterGoal vasos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FilledTonalIconButton(onClick = { if (waterGlasses > 0) waterGlasses-- }) {
                            Icon(Icons.Outlined.Remove, contentDescription = "Quitar vaso")
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        FilledTonalIconButton(onClick = { if (waterGlasses < 30) waterGlasses++ }) {
                            Icon(Icons.Outlined.Add, contentDescription = "Agregar vaso")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in 1..waterGoal) {
                        Icon(
                            imageVector = Icons.Outlined.WaterDrop,
                            contentDescription = "Vaso $i",
                            tint = if (i <= waterGlasses) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.size(26.dp).clickable { waterGlasses = i }
                        )
                    }
                }
            }
        }

        // Sleep & Exercise
        item {
            PlannerCard(modifier = Modifier.fillMaxWidth()) {
                Text("Sueño: ${String.format(java.util.Locale.US, "%.1f", sleepHours)} horas", style = MaterialTheme.typography.titleMedium)
                Slider(value = sleepHours, onValueChange = { sleepHours = it }, valueRange = 0f..14f, steps = 27)
                Spacer(modifier = Modifier.height(10.dp))
                Text("Actividad física y rutina de ejercicio", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = exerciseType,
                        onValueChange = { exerciseType = it },
                        label = { Text("Tipo (Pilates, Yoga, Cardio...)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.5f)
                    )
                    OutlinedTextField(
                        value = exerciseMinutes,
                        onValueChange = { exerciseMinutes = it },
                        label = { Text("Minutos") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
            }
        }

        // Healthy Habits
        item {
            PlannerCard(modifier = Modifier.fillMaxWidth()) {
                Text("Hábitos saludables de hoy", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                val allOptions = (defaultHealthyOptions + habitsList).distinct()
                allOptions.forEach { h ->
                    val checked = h in habitsList
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable {
                            habitsList = if (checked) habitsList - h else habitsList + h
                        }
                    ) {
                        Checkbox(checked = checked, onCheckedChange = {
                            habitsList = if (checked) habitsList - h else habitsList + h
                        })
                        Text(h, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newHealthyHabit,
                        onValueChange = { newHealthyHabit = it },
                        label = { Text("Añadir otro hábito sano") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        enabled = newHealthyHabit.isNotBlank(),
                        onClick = {
                            habitsList = (habitsList + newHealthyHabit.trim()).distinct()
                            newHealthyHabit = ""
                        }
                    ) { Text("+") }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notas de bienestar") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        vm.saveWellnessLog(
                            WellnessLog(
                                date = selectedDate,
                                waterGlasses = waterGlasses.toLong(),
                                waterGoal = waterGoal.toLong(),
                                sleepHours = sleepHours.toDouble(),
                                exerciseMinutes = exerciseMinutes.toLongOrNull() ?: 0L,
                                exerciseType = exerciseType.ifBlank { null },
                                healthyHabits = habitsList,
                                notes = notes.ifBlank { null }
                            )
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Guardar registro de salud") }
            }
        }
    }
}

// --- 15. MEAL PLANNER ---
@Composable
fun MealPlannerScreen(vm: PlannerViewModel) {
    val meals by vm.meals.collectAsStateWithLifecycle()
    var tab by remember { mutableStateOf(0) } // 0 = Plan del día, 1 = Recetario
    var selectedDate by remember { mutableStateOf(DateUtils.todayKey()) }
    var editingMeal by remember { mutableStateOf<MealPlanItem?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var deletingId by remember { mutableStateOf<String?>(null) }

    val dayMeals = meals.filter { it.date == selectedDate }
    val savedRecipes = meals.filter { it.savedRecipe }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeaderCard(
                title = "Meal Planner",
                subtitle = "Menú diario, recetario personal y envío automático a compras",
                icon = Icons.Outlined.RestaurantMenu,
                actionLabel = "Agregar",
                onActionClick = { editingMeal = MealPlanItem(date = selectedDate, savedRecipe = (tab == 1)); showDialog = true },
                actionTestTag = "add_meal_button"
            )
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("Menú del día", "Recetario personal").forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = tab == idx,
                        onClick = { tab = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2)
                    ) { Text(label) }
                }
            }
        }

        if (tab == 0) {
            item {
                DateNavigatorBar(
                    label = DateUtils.formatDisplayDate(selectedDate),
                    onPrev = { selectedDate = DateUtils.shiftDate(selectedDate, -1) },
                    onNext = { selectedDate = DateUtils.shiftDate(selectedDate, 1) },
                    onToday = { selectedDate = DateUtils.todayKey() }
                )
            }

            items(MealType.entries) { mealType ->
                val slotMeals = dayMeals.filter { it.mealType == mealType.name }
                PlannerCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(mealType.label, style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = {
                            editingMeal = MealPlanItem(date = selectedDate, mealType = mealType.name)
                            showDialog = true
                        }) { Text("+ Planificar") }
                    }
                    if (slotMeals.isEmpty()) {
                        Text("Sin comida planificada", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        slotMeals.forEach { meal ->
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                            Row(verticalAlignment = Alignment.Top) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(meal.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    if (meal.ingredients.isNotEmpty()) {
                                        Text("Ingredientes: ${meal.ingredients.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (!meal.instructions.isNullOrBlank()) {
                                        Text(meal.instructions, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (meal.ingredients.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        OutlinedButton(
                                            onClick = { vm.sendMealIngredientsToShopping(meal) },
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                        ) {
                                            Icon(Icons.Outlined.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Enviar ingredientes a Compras", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                                ItemActionButtons(
                                    onEdit = { editingMeal = meal; showDialog = true },
                                    onDelete = { deletingId = meal.id }
                                )
                            }
                        }
                    }
                }
            }
        } else {
            if (savedRecipes.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.MenuBook,
                        title = "Tu recetario personal está vacío",
                        description = "Guarda tus recetas favoritas con ingredientes y preparación.",
                        actionLabel = "Crear receta",
                        onActionClick = { editingMeal = MealPlanItem(date = selectedDate, savedRecipe = true); showDialog = true }
                    )
                }
            } else {
                items(savedRecipes, key = { it.id }) { recipe ->
                    PlannerCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.Top) {
                            Column(modifier = Modifier.weight(1f)) {
                                PillTag(MealType.safeFrom(recipe.mealType).label)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(recipe.name, style = MaterialTheme.typography.titleMedium)
                                if (recipe.ingredients.isNotEmpty()) {
                                    Text("Ingredientes: ${recipe.ingredients.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                                }
                                if (!recipe.instructions.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(recipe.instructions, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (recipe.ingredients.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedButton(onClick = { vm.sendMealIngredientsToShopping(recipe) }) {
                                        Text("Añadir ingredientes a Lista de Compras", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            ItemActionButtons(
                                onEdit = { editingMeal = recipe; showDialog = true },
                                onDelete = { deletingId = recipe.id }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDialog && editingMeal != null) {
        MealEditorDialog(
            initial = editingMeal!!,
            onDismiss = { showDialog = false },
            onSave = { m -> vm.saveMeal(m) { showDialog = false } }
        )
    }

    deletingId?.let { id ->
        ConfirmDeleteDialog(
            title = "¿Eliminar comida/receta?",
            onConfirm = { vm.deleteMeal(id); deletingId = null },
            onDismiss = { deletingId = null }
        )
    }
}

@Composable
private fun MealEditorDialog(
    initial: MealPlanItem,
    onDismiss: () -> Unit,
    onSave: (MealPlanItem) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var date by remember { mutableStateOf(initial.date.ifBlank { DateUtils.todayKey() }) }
    var mealType by remember { mutableStateOf(MealType.safeFrom(initial.mealType)) }
    var ingredientsText by remember { mutableStateOf(initial.ingredients.joinToString(", ")) }
    var instructions by remember { mutableStateOf(initial.instructions ?: "") }
    var savedRecipe by remember { mutableStateOf(initial.savedRecipe) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Planificar comida / receta" else "Editar comida") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre del plato") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Fecha") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MealType.entries) { mt ->
                        FilterChip(selected = mealType == mt, onClick = { mealType = mt }, label = { Text(mt.label) })
                    }
                }
                OutlinedTextField(value = ingredientsText, onValueChange = { ingredientsText = it }, label = { Text("Ingredientes (separados por coma)") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("Preparación / Notas") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = savedRecipe, onCheckedChange = { savedRecipe = it })
                    Text("Guardar en Recetario Personal")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && date.length == 10,
                onClick = {
                    val ings = ingredientsText.split(",", "\n").map { it.trim() }.filter { it.isNotEmpty() }
                    onSave(initial.copy(name = name, date = date, mealType = mealType.name, ingredients = ings, instructions = instructions.ifBlank { null }, savedRecipe = savedRecipe))
                }
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

// --- 16. SHOPPING LIST ---
@Composable
fun ShoppingListScreen(vm: PlannerViewModel) {
    val itemsList by vm.shoppingItems.collectAsStateWithLifecycle()
    val lists = remember(itemsList) { listOf("Todas") + itemsList.map { it.listName }.distinct() }
    var selectedList by remember { mutableStateOf("Todas") }
    var editingItem by remember { mutableStateOf<ShoppingItem?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var deletingId by remember { mutableStateOf<String?>(null) }

    val filtered = itemsList
        .filter { selectedList == "Todas" || it.listName == selectedList }
        .sortedBy { it.purchased }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeaderCard(
                title = "Shopping List",
                subtitle = "Listas de compras clasificadas por categoría",
                icon = Icons.Outlined.ShoppingBag,
                actionLabel = "Agregar",
                onActionClick = { editingItem = ShoppingItem(); showDialog = true },
                actionTestTag = "add_shopping_button"
            )
        }

        if (lists.size > 1) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(lists) { lName ->
                        FilterChip(selected = selectedList == lName, onClick = { selectedList = lName }, label = { Text(lName) })
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.ShoppingBag,
                    title = "Tu lista de compras está vacía",
                    description = "Agrega productos manualmente o envíalos directo desde tu Meal Planner.",
                    actionLabel = "Añadir producto",
                    onActionClick = { editingItem = ShoppingItem(); showDialog = true }
                )
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                PlannerCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = item.purchased, onCheckedChange = { vm.toggleShoppingPurchased(item) })
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.name + (item.quantity?.let { " ($it)" } ?: ""),
                                style = MaterialTheme.typography.bodyLarge,
                                textDecoration = if (item.purchased) TextDecoration.LineThrough else TextDecoration.None
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PillTag(item.category)
                                PillTag(item.listName, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        ItemActionButtons(
                            onEdit = { editingItem = item; showDialog = true },
                            onDelete = { deletingId = item.id }
                        )
                    }
                }
            }
        }
    }

    if (showDialog && editingItem != null) {
        ShoppingEditorDialog(
            initial = editingItem!!,
            onDismiss = { showDialog = false },
            onSave = { s -> vm.saveShoppingItem(s) { showDialog = false } }
        )
    }

    deletingId?.let { id ->
        ConfirmDeleteDialog(
            title = "¿Eliminar producto?",
            onConfirm = { vm.deleteShoppingItem(id); deletingId = null },
            onDismiss = { deletingId = null }
        )
    }
}

@Composable
private fun ShoppingEditorDialog(
    initial: ShoppingItem,
    onDismiss: () -> Unit,
    onSave: (ShoppingItem) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var category by remember { mutableStateOf(initial.category) }
    var quantity by remember { mutableStateOf(initial.quantity ?: "") }
    var listName by remember { mutableStateOf(initial.listName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Agregar producto" else "Editar producto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Producto") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = quantity, onValueChange = { quantity = it }, label = { Text("Cantidad") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Categoría") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = listName, onValueChange = { listName = it }, label = { Text("Lista (Supermercado, Hogar...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = { onSave(initial.copy(name = name, category = category, quantity = quantity.ifBlank { null }, listName = listName)) }
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
