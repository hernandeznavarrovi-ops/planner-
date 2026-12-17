package com.example.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.ui.graphics.vector.ImageVector

enum class PlannerGroup(val label: String) {
    HOME("Inicio"),
    PLANNING("Planificación"),
    GOALS_HABITS("Metas y Hábitos"),
    FINANCE("Finanzas"),
    WELLNESS_HOME("Bienestar y Hogar"),
    GROWTH_TRAVEL("Crecimiento y Viajes"),
    WRITING("Diario y Notas")
}

enum class PlannerSection(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val group: PlannerGroup
) {
    DASHBOARD(
        title = "Dashboard",
        subtitle = "Resumen de tu día, metas, hábitos y finanzas",
        icon = Icons.Outlined.Dashboard,
        group = PlannerGroup.HOME
    ),
    MY_PROFILE(
        title = "My Profile",
        subtitle = "Personalización, respaldo y cuenta",
        icon = Icons.Outlined.PersonOutline,
        group = PlannerGroup.HOME
    ),
    CALENDAR(
        title = "Calendar",
        subtitle = "Eventos y fechas importantes",
        icon = Icons.Outlined.CalendarMonth,
        group = PlannerGroup.PLANNING
    ),
    DAILY_PLANNER(
        title = "Daily Planner",
        subtitle = "Prioridades, horario, notas y evaluación",
        icon = Icons.Outlined.CalendarToday,
        group = PlannerGroup.PLANNING
    ),
    WEEKLY_PLANNER(
        title = "Weekly Planner",
        subtitle = "Planificación de lunes a domingo",
        icon = Icons.Outlined.DateRange,
        group = PlannerGroup.PLANNING
    ),
    MONTHLY_PLANNER(
        title = "Monthly Planner",
        subtitle = "Objetivos, fechas y pendientes del mes",
        icon = Icons.Outlined.EventNote,
        group = PlannerGroup.PLANNING
    ),
    YEARLY_PLANNER(
        title = "Yearly Planner",
        subtitle = "Visión anual, logros y metas por categoría",
        icon = Icons.Outlined.AutoAwesome,
        group = PlannerGroup.PLANNING
    ),
    GOALS_DREAMS(
        title = "Goals & Dreams",
        subtitle = "Metas personales con pasos y progreso",
        icon = Icons.Outlined.Flag,
        group = PlannerGroup.GOALS_HABITS
    ),
    VISION_BOARD(
        title = "Vision Board",
        subtitle = "Tablero visual de sueños e inspiración",
        icon = Icons.Outlined.AutoStories,
        group = PlannerGroup.GOALS_HABITS
    ),
    HABIT_TRACKER(
        title = "Habit Tracker",
        subtitle = "Seguimiento diario, mensual y rachas",
        icon = Icons.Outlined.CheckCircle,
        group = PlannerGroup.GOALS_HABITS
    ),
    FINANCE_TRACKER(
        title = "Finance Tracker",
        subtitle = "Ingresos, gastos, ahorros y gráficos",
        icon = Icons.Outlined.AccountBalanceWallet,
        group = PlannerGroup.FINANCE
    ),
    BUDGET_PLANNER(
        title = "Budget Planner",
        subtitle = "Límites mensuales vs. gastos reales",
        icon = Icons.Outlined.Savings,
        group = PlannerGroup.FINANCE
    ),
    SELF_CARE(
        title = "Self Care",
        subtitle = "Rutinas de autocuidado y bienestar",
        icon = Icons.Outlined.Spa,
        group = PlannerGroup.WELLNESS_HOME
    ),
    HEALTH_WELLNESS(
        title = "Health & Wellness",
        subtitle = "Agua, sueño, ejercicio y hábitos sanos",
        icon = Icons.Outlined.MonitorHeart,
        group = PlannerGroup.WELLNESS_HOME
    ),
    MEAL_PLANNER(
        title = "Meal Planner",
        subtitle = "Menú diario, recetario e ingredientes",
        icon = Icons.Outlined.RestaurantMenu,
        group = PlannerGroup.WELLNESS_HOME
    ),
    SHOPPING_LIST(
        title = "Shopping List",
        subtitle = "Listas de compras por categoría",
        icon = Icons.Outlined.ShoppingBag,
        group = PlannerGroup.WELLNESS_HOME
    ),
    STUDY_PLANNER(
        title = "Study Planner",
        subtitle = "Cursos, horarios, tareas y exámenes",
        icon = Icons.Outlined.School,
        group = PlannerGroup.GROWTH_TRAVEL
    ),
    CAREER_PLANNER(
        title = "Career Planner",
        subtitle = "Metas, postulaciones, entrevistas y proyectos",
        icon = Icons.Outlined.WorkOutline,
        group = PlannerGroup.GROWTH_TRAVEL
    ),
    TRAVEL_PLANNER(
        title = "Travel Planner",
        subtitle = "Destinos, itinerarios, presupuesto y equipaje",
        icon = Icons.Outlined.FlightTakeoff,
        group = PlannerGroup.GROWTH_TRAVEL
    ),
    BOOKS_READING(
        title = "Books & Reading",
        subtitle = "Biblioteca personal y progreso de lectura",
        icon = Icons.Outlined.MenuBook,
        group = PlannerGroup.GROWTH_TRAVEL
    ),
    MY_JOURNAL(
        title = "My Journal",
        subtitle = "Diario personal por fechas",
        icon = Icons.Outlined.EditNote,
        group = PlannerGroup.WRITING
    ),
    GRATITUDE_JOURNAL(
        title = "Gratitude Journal",
        subtitle = "Tres agradecimientos y reflexión diaria",
        icon = Icons.Outlined.FavoriteBorder,
        group = PlannerGroup.WRITING
    ),
    NOTES_IDEAS(
        title = "Notes & Ideas",
        subtitle = "Notas rápidas e ideas por categoría",
        icon = Icons.Outlined.Lightbulb,
        group = PlannerGroup.WRITING
    )
}
