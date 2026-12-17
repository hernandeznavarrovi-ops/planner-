package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.auth.signOut
import com.example.data.TxType
import com.example.ui.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.io.File
import java.util.Locale

@Composable
fun DashboardScreen(
    vm: PlannerViewModel,
    onNavigate: (PlannerSection) -> Unit
) {
    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val profile = (profileState as? StreamState.Success)?.data
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val events by vm.events.collectAsStateWithLifecycle()
    val goals by vm.goals.collectAsStateWithLifecycle()
    val habits by vm.habits.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val gratitude by vm.gratitudeEntries.collectAsStateWithLifecycle()

    val today = remember { DateUtils.todayKey() }
    val displayDate = remember(today) { DateUtils.formatDisplayDate(today) }
    val userName = profile?.displayName?.takeIf { it.isNotBlank() }
        ?: Firebase.auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
        ?: "Amiga"
    val welcome = profile?.welcomeMessage?.takeIf { it.isNotBlank() }
        ?: "Hoy es un hermoso día para avanzar con calma y propósito."
    val quote = profile?.motivationalQuote?.takeIf { it.isNotBlank() }
        ?: "Pequeños pasos diarios construyen la vida que sueñas."

    val todayTasks = tasks.filter { it.date == today }
    val pendingTasksCount = tasks.count { !it.completed }
    val completedTodayCount = todayTasks.count { it.completed }

    val upcomingEvents = events
        .filter { it.date >= today }
        .sortedWith(compareBy({ it.date }, { it.startTime ?: "99:99" }))
        .take(4)

    val avgGoalProgress = if (goals.isEmpty()) 0 else goals.map { it.progressPercent }.average().toInt()
    val habitsCompletedToday = habits.count { today in it.completedDates }

    val totalIncome = transactions.filter { it.txType == TxType.INCOME.name }.sumOf { it.amount }
    val totalExpense = transactions.filter { it.txType == TxType.EXPENSE.name }.sumOf { it.amount }
    val totalSavings = transactions.filter { it.txType == TxType.SAVING.name }.sumOf { it.amount }
    val netBalance = totalIncome - totalExpense

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Welcome Banner
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box {
                    Image(
                        painter = painterResource(id = R.drawable.img_dashboard_banner),
                        contentDescription = "Banner de bienvenida",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(175.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(175.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        SoftBrown.copy(alpha = 0.25f),
                                        SoftBrown.copy(alpha = 0.72f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(175.dp)
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = WarmWhite.copy(alpha = 0.9f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = displayDate,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SoftBrown,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                            FilledTonalIconButton(
                                onClick = { onNavigate(PlannerSection.MY_PROFILE) },
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = WarmWhite.copy(alpha = 0.9f),
                                    contentColor = SoftBrown
                                )
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Personalizar bienvenida")
                            }
                        }
                        Column {
                            Text(
                                text = "Hola, $userName",
                                style = MaterialTheme.typography.headlineLarge,
                                color = WarmWhite
                            )
                            Text(
                                text = welcome,
                                style = MaterialTheme.typography.bodyMedium,
                                color = WarmWhite.copy(alpha = 0.94f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Motivational Quote Card
        item {
            PlannerCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.FormatQuote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "\"$quote\"",
                        style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Quick Access Pills
        item {
            PlannerCard(modifier = Modifier.fillMaxWidth()) {
                Text("Accesos rápidos", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                val quickSections = listOf(
                    PlannerSection.DAILY_PLANNER,
                    PlannerSection.CALENDAR,
                    PlannerSection.HABIT_TRACKER,
                    PlannerSection.GOALS_DREAMS,
                    PlannerSection.FINANCE_TRACKER,
                    PlannerSection.HEALTH_WELLNESS,
                    PlannerSection.GRATITUDE_JOURNAL,
                    PlannerSection.NOTES_IDEAS
                )
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickSections.forEach { sec ->
                        AssistChip(
                            onClick = { onNavigate(sec) },
                            label = { Text(sec.title) },
                            leadingIcon = {
                                Icon(sec.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }
            }
        }

        // Summary KPIs Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DashboardStatCard(
                        title = "Tareas pendientes",
                        value = "$pendingTasksCount",
                        subtitle = "$completedTodayCount completadas hoy",
                        icon = Icons.Outlined.CheckCircle,
                        onClick = { onNavigate(PlannerSection.DAILY_PLANNER) },
                        modifier = Modifier.weight(1f)
                    )
                    DashboardStatCard(
                        title = "Hábitos hoy",
                        value = "$habitsCompletedToday / ${habits.size}",
                        subtitle = if (habits.isEmpty()) "Crea tu primer hábito" else "Sigue tu racha",
                        icon = Icons.Outlined.AutoAwesome,
                        onClick = { onNavigate(PlannerSection.HABIT_TRACKER) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DashboardStatCard(
                        title = "Progreso de metas",
                        value = "$avgGoalProgress%",
                        subtitle = "${goals.size} metas activas",
                        icon = Icons.Outlined.Flag,
                        onClick = { onNavigate(PlannerSection.GOALS_DREAMS) },
                        modifier = Modifier.weight(1f)
                    )
                    DashboardStatCard(
                        title = "Balance neto",
                        value = String.format(Locale.US, "$%.2f", netBalance),
                        subtitle = String.format(Locale.US, "Ahorros: $%.2f", totalSavings),
                        icon = Icons.Outlined.AccountBalanceWallet,
                        onClick = { onNavigate(PlannerSection.FINANCE_TRACKER) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Today's Habits interactive card
        item {
            PlannerCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Hábitos del día", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { onNavigate(PlannerSection.HABIT_TRACKER) }) {
                        Text("Ver todos")
                    }
                }
                if (habits.isEmpty()) {
                    Text(
                        "Aún no tienes hábitos registrados. Toca 'Ver todos' para crear tu rutina.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    habits.take(5).forEach { habit ->
                        val done = today in habit.completedDates
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { vm.toggleHabitDate(habit, today) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = done,
                                onCheckedChange = { vm.toggleHabitDate(habit, today) }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(habit.name, style = MaterialTheme.typography.bodyMedium)
                                Text(habit.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            PillTag("${DateUtils.calculateHabitStreak(habit.completedDates, today)} días")
                        }
                    }
                }
            }
        }

        // Upcoming Events
        item {
            PlannerCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Próximos eventos", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { onNavigate(PlannerSection.CALENDAR) }) {
                        Text("Calendario")
                    }
                }
                if (upcomingEvents.isEmpty()) {
                    Text(
                        "No hay eventos próximos. Agrega tus citas y fechas importantes en Calendar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    upcomingEvents.forEach { ev ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(ev.colorHex))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ev.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    "${DateUtils.formatShortDate(ev.date)} ${ev.startTime?.let { "• $it" } ?: ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            PillTag(ev.category)
                        }
                    }
                }
            }
        }

        // Latest Gratitude snippet
        item {
            val todayGratitude = gratitude.firstOrNull { it.date == today }
            PlannerCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { onNavigate(PlannerSection.GRATITUDE_JOURNAL) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Gratitud de hoy", style = MaterialTheme.typography.titleMedium)
                    Icon(Icons.Outlined.FavoriteBorder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                if (todayGratitude == null) {
                    Text(
                        "Toca para escribir tres cosas por las que estás agradecida hoy.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    listOfNotNull(todayGratitude.item1, todayGratitude.item2, todayGratitude.item3)
                        .filter { it.isNotBlank() }
                        .forEachIndexed { idx, text ->
                            Text("${idx + 1}. $text", style = MaterialTheme.typography.bodyMedium)
                        }
                }
            }
        }
    }
}

@Composable
private fun DashboardStatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    PlannerCard(modifier = modifier, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
        Spacer(modifier = Modifier.height(4.dp))
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun ProfileScreen(
    vm: PlannerViewModel,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val profile = (profileState as? StreamState.Success)?.data
    val user = Firebase.auth.currentUser

    var displayName by remember(profile) {
        mutableStateOf(profile?.displayName ?: user?.displayName ?: "Mi Planner")
    }
    var welcomeMessage by remember(profile) {
        mutableStateOf(profile?.welcomeMessage ?: "Hoy es un hermoso día para avanzar con calma y propósito.")
    }
    var bio by remember(profile) { mutableStateOf(profile?.bio ?: "") }
    var quote by remember(profile) {
        mutableStateOf(profile?.motivationalQuote ?: "Pequeños pasos diarios construyen la vida que sueñas.")
    }
    var avatarPath by remember(profile) { mutableStateOf(profile?.avatarPath ?: "") }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedPath = ImageStorageHelper.copyPickedImageToInternalStorage(context, uri)
            if (savedPath != null) {
                avatarPath = savedPath
                vm.saveProfile(displayName, welcomeMessage, bio, quote, savedPath)
            } else {
                onShowMessage("No se pudo guardar la imagen seleccionada.")
            }
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                val json = vm.buildFullBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                onShowMessage("Respaldo JSON guardado correctamente.")
            } catch (e: Exception) {
                onShowMessage("Error al exportar respaldo: ${e.localizedMessage}")
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeaderCard(
                title = "My Profile",
                subtitle = "Personaliza tu planner, exporta respaldos y gestiona tu cuenta",
                icon = Icons.Outlined.PersonOutline
            )
        }

        item {
            PlannerCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (avatarPath.isNotBlank() && File(avatarPath).exists()) {
                            AsyncImage(
                                model = File(avatarPath),
                                contentDescription = "Foto de perfil",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (user?.photoUrl != null) {
                            AsyncImage(
                                model = user.photoUrl,
                                contentDescription = "Foto de perfil",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                Icons.Outlined.AddAPhoto,
                                contentDescription = "Cambiar foto",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(displayName, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = user?.email ?: "Cuenta conectada",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Cambiar foto", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Nombre visible") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = welcomeMessage,
                    onValueChange = { welcomeMessage = it },
                    label = { Text("Mensaje de bienvenida en Dashboard") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("profile_welcome_input")
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = quote,
                    onValueChange = { quote = it },
                    label = { Text("Frase motivacional favorita") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Sobre mí / Intención del año") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { vm.saveProfile(displayName, welcomeMessage, bio, quote, avatarPath.ifBlank { null }) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("save_profile_button")
                ) {
                    Text("Guardar personalización")
                }
            }
        }

        // Export & Backup Card
        item {
            PlannerCard(modifier = Modifier.fillMaxWidth()) {
                Text("Respaldo y Exportación", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Descarga o comparte una copia completa en JSON de todas tus secciones (tareas, eventos, metas, finanzas, diario y notas).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = { exportBackupLauncher.launch("my-life-planner-backup-${DateUtils.todayKey()}.json") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("export_json_button")
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Guardar JSON")
                    }
                    OutlinedButton(
                        onClick = {
                            val json = vm.buildFullBackupJson()
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Respaldo My Life Planner (${DateUtils.todayKey()})")
                                putExtra(Intent.EXTRA_TEXT, json)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Compartir respaldo"))
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("share_backup_button")
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Compartir")
                    }
                }
            }
        }

        // Sign out
        item {
            PlannerCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Cerrar sesión", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Tus datos permanecen seguros en tu cuenta de Google.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = { signOut(credentialManager, scope) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Salir")
                    }
                }
            }
        }
    }
}
