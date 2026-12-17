package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.screens.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlannerShell(
    vm: PlannerViewModel
) {
    var currentSection by remember { mutableStateOf(PlannerSection.DASHBOARD) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(vm) {
        vm.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = currentSection != PlannerSection.DASHBOARD) {
        currentSection = PlannerSection.DASHBOARD
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 820.dp

        val drawerContent: @Composable () -> Unit = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.width(280.dp)
            ) {
                PlannerDrawerMenu(
                    currentSection = currentSection,
                    onSelect = { section ->
                        currentSection = section
                        if (!isWideScreen) {
                            scope.launch { drawerState.close() }
                        }
                    }
                )
            }
        }

        val mainContent: @Composable () -> Unit = {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = currentSection.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "My Life Planner",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        navigationIcon = {
                            if (!isWideScreen) {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("open_drawer_button")
                                ) {
                                    Icon(Icons.Outlined.Menu, contentDescription = "Abrir menú")
                                }
                            }
                        },
                        actions = {
                            if (currentSection != PlannerSection.DASHBOARD) {
                                IconButton(onClick = { currentSection = PlannerSection.DASHBOARD }) {
                                    Icon(Icons.Outlined.Home, contentDescription = "Ir al Dashboard")
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            titleContentColor = MaterialTheme.colorScheme.onBackground
                        )
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 1040.dp)
                            .fillMaxSize()
                    ) {
                        Crossfade(targetState = currentSection, label = "section_crossfade") { section ->
                            when (section) {
                                PlannerSection.DASHBOARD -> DashboardScreen(vm = vm, onNavigate = { currentSection = it })
                                PlannerSection.MY_PROFILE -> ProfileScreen(vm = vm, onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } })
                                PlannerSection.CALENDAR -> CalendarScreen(vm = vm)
                                PlannerSection.DAILY_PLANNER -> DailyPlannerScreen(vm = vm)
                                PlannerSection.WEEKLY_PLANNER -> WeeklyPlannerScreen(vm = vm)
                                PlannerSection.MONTHLY_PLANNER -> MonthlyPlannerScreen(vm = vm)
                                PlannerSection.YEARLY_PLANNER -> YearlyPlannerScreen(vm = vm)
                                PlannerSection.GOALS_DREAMS -> GoalsScreen(vm = vm)
                                PlannerSection.VISION_BOARD -> VisionBoardScreen(vm = vm)
                                PlannerSection.HABIT_TRACKER -> HabitTrackerScreen(vm = vm)
                                PlannerSection.FINANCE_TRACKER -> FinanceTrackerScreen(vm = vm)
                                PlannerSection.BUDGET_PLANNER -> BudgetPlannerScreen(vm = vm)
                                PlannerSection.SELF_CARE -> SelfCareScreen(vm = vm)
                                PlannerSection.HEALTH_WELLNESS -> HealthWellnessScreen(vm = vm)
                                PlannerSection.MEAL_PLANNER -> MealPlannerScreen(vm = vm)
                                PlannerSection.SHOPPING_LIST -> ShoppingListScreen(vm = vm)
                                PlannerSection.STUDY_PLANNER -> StudyPlannerScreen(vm = vm)
                                PlannerSection.CAREER_PLANNER -> CareerPlannerScreen(vm = vm)
                                PlannerSection.TRAVEL_PLANNER -> TravelPlannerScreen(vm = vm)
                                PlannerSection.BOOKS_READING -> BooksReadingScreen(vm = vm)
                                PlannerSection.MY_JOURNAL -> MyJournalScreen(vm = vm)
                                PlannerSection.GRATITUDE_JOURNAL -> GratitudeJournalScreen(vm = vm)
                                PlannerSection.NOTES_IDEAS -> NotesIdeasScreen(vm = vm)
                            }
                        }
                    }
                }
            }
        }

        if (isWideScreen) {
            PermanentNavigationDrawer(
                drawerContent = {
                    PermanentDrawerSheet(
                        drawerContainerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.width(276.dp)
                    ) {
                        PlannerDrawerMenu(
                            currentSection = currentSection,
                            onSelect = { currentSection = it }
                        )
                    }
                },
                content = mainContent
            )
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = drawerContent,
                content = mainContent
            )
        }
    }
}

@Composable
private fun PlannerDrawerMenu(
    currentSection: PlannerSection,
    onSelect: (PlannerSection) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "MY LIFE PLANNER",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Organiza tu vida con calma y estilo",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        val grouped = remember { PlannerSection.entries.groupBy { it.group } }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            grouped.forEach { (group, sections) ->
                item(key = "header_${group.name}") {
                    Text(
                        text = group.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 6.dp)
                    )
                }
                items(sections, key = { it.name }) { section ->
                    val selected = section == currentSection
                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = section.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        icon = {
                            Icon(
                                imageVector = section.icon,
                                contentDescription = section.title,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        selected = selected,
                        onClick = { onSelect(section) },
                        shape = RoundedCornerShape(14.dp),
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            unselectedContainerColor = MaterialTheme.colorScheme.surface,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("nav_${section.name.lowercase()}")
                    )
                }
            }
        }
    }
}
