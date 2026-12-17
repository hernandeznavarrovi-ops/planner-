package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TaskPriority(val label: String) {
    HIGH("Alta"),
    MEDIUM("Media"),
    LOW("Baja");

    companion object {
        fun safeFrom(raw: String?): TaskPriority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class TaskScope(val label: String) {
    DAILY("Diario"),
    WEEKLY("Semanal"),
    MONTHLY("Mensual");

    companion object {
        fun safeFrom(raw: String?): TaskScope =
            entries.firstOrNull { it.name == raw } ?: DAILY
    }
}

enum class PeriodType(val label: String) {
    WEEKLY("Semanal"),
    MONTHLY("Mensual"),
    YEARLY("Anual");

    companion object {
        fun safeFrom(raw: String?): PeriodType =
            entries.firstOrNull { it.name == raw } ?: MONTHLY
    }
}

enum class TxType(val label: String) {
    INCOME("Ingreso"),
    EXPENSE("Gasto"),
    SAVING("Ahorro");

    companion object {
        fun safeFrom(raw: String?): TxType =
            entries.firstOrNull { it.name == raw } ?: EXPENSE
    }
}

enum class RoutineType(val label: String) {
    MORNING("Mañana"),
    EVENING("Noche"),
    RITUAL("Ritual"),
    FAVORITE("Favorita");

    companion object {
        fun safeFrom(raw: String?): RoutineType =
            entries.firstOrNull { it.name == raw } ?: RITUAL
    }
}

enum class MealType(val label: String) {
    BREAKFAST("Desayuno"),
    LUNCH("Almuerzo"),
    DINNER("Cena"),
    SNACK("Merienda");

    companion object {
        fun safeFrom(raw: String?): MealType =
            entries.firstOrNull { it.name == raw } ?: BREAKFAST
    }
}

enum class StudyItemType(val label: String) {
    COURSE("Curso / Materia"),
    SCHEDULE("Horario"),
    ASSIGNMENT("Tarea / Trabajo"),
    EXAM("Examen");

    companion object {
        fun safeFrom(raw: String?): StudyItemType =
            entries.firstOrNull { it.name == raw } ?: ASSIGNMENT
    }
}

enum class CareerItemType(val label: String) {
    GOAL("Meta profesional"),
    APPLICATION("Postulación"),
    INTERVIEW("Entrevista"),
    PROJECT("Proyecto");

    companion object {
        fun safeFrom(raw: String?): CareerItemType =
            entries.firstOrNull { it.name == raw } ?: GOAL
    }
}

enum class CareerStatus(val label: String) {
    PENDING("Pendiente"),
    APPLIED("Aplicado"),
    INTERVIEW("Entrevista"),
    OFFER("Oferta"),
    COMPLETED("Completado");

    companion object {
        fun safeFrom(raw: String?): CareerStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class TripStatus(val label: String) {
    DREAM("Soñado"),
    PLANNED("Planeado"),
    COMPLETED("Realizado");

    companion object {
        fun safeFrom(raw: String?): TripStatus =
            entries.firstOrNull { it.name == raw } ?: PLANNED
    }
}

enum class BookStatus(val label: String) {
    TO_READ("Pendiente"),
    READING("Leyendo"),
    FINISHED("Terminado");

    companion object {
        fun safeFrom(raw: String?): BookStatus =
            entries.firstOrNull { it.name == raw } ?: TO_READ
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val welcomeMessage: String = "",
    val bio: String? = null,
    val motivationalQuote: String? = null,
    val avatarPath: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlannerEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String? = null,
    val date: String = "",
    val startTime: String? = null,
    val endTime: String? = null,
    val category: String = "Personal",
    val colorHex: String = "#C58A8D",
    val important: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlannerTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val date: String = "",
    val timeSlot: String? = null,
    val priority: String = TaskPriority.MEDIUM.name,
    val completed: Boolean = false,
    val scope: String = TaskScope.DAILY.name,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyReflection(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "",
    val topPriorities: List<String> = emptyList(),
    val notes: String? = null,
    val gratitude: String? = null,
    val rating: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PeriodPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val periodType: String = PeriodType.WEEKLY.name,
    val periodKey: String = "",
    val title: String = "",
    val category: String? = null,
    val targetDate: String? = null,
    val completed: Boolean = false,
    val achievement: Boolean = false,
    val reflection: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GoalItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "Personal",
    val deadline: String = "",
    val description: String? = null,
    val steps: List<String> = emptyList(),
    val doneStepIndices: List<Long> = emptyList(),
    val progressPercent: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VisionItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val quote: String? = null,
    val category: String = "Sueños",
    val imageSource: String = "preset:vision_placeholder",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HabitItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "Bienestar",
    val targetDaysPerWeek: Long = 7L,
    val completedDates: List<String> = emptyList(),
    val colorHex: String = "#C58A8D",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FinanceTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    val txType: String = TxType.EXPENSE.name,
    val category: String = "General",
    val date: String = "",
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BudgetCategory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "",
    val monthKey: String = "",
    val limitAmount: Double = 0.0,
    val savingsGoal: Double = 0.0,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SelfCareItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val routineType: String = RoutineType.RITUAL.name,
    val favorite: Boolean = false,
    val moodScore: Long = 5L,
    val completedDates: List<String> = emptyList(),
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WellnessLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "",
    val waterGlasses: Long = 0L,
    val waterGoal: Long = 8L,
    val sleepHours: Double = 7.0,
    val exerciseMinutes: Long = 0L,
    val exerciseType: String? = null,
    val healthyHabits: List<String> = emptyList(),
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MealPlanItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "",
    val mealType: String = MealType.BREAKFAST.name,
    val name: String = "",
    val ingredients: List<String> = emptyList(),
    val instructions: String? = null,
    val savedRecipe: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShoppingItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "General",
    val quantity: String? = null,
    val listName: String = "Supermercado",
    val purchased: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "",
    val itemType: String = StudyItemType.ASSIGNMENT.name,
    val title: String = "",
    val dueDate: String? = null,
    val scheduleTime: String? = null,
    val completed: Boolean = false,
    val grade: String? = null,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CareerItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemType: String = CareerItemType.GOAL.name,
    val title: String = "",
    val companyOrContext: String? = null,
    val status: String = CareerStatus.PENDING.name,
    val date: String? = null,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TripPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val destination: String = "",
    val status: String = TripStatus.PLANNED.name,
    val startDate: String? = null,
    val endDate: String? = null,
    val budget: Double = 0.0,
    val spent: Double = 0.0,
    val itinerary: List<String> = emptyList(),
    val packingList: List<String> = emptyList(),
    val packedItems: List<String> = emptyList(),
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BookEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val author: String = "",
    val status: String = BookStatus.TO_READ.name,
    val totalPages: Long = 0L,
    val currentPage: Long = 0L,
    val rating: Long = 0L,
    val review: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JournalEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val date: String = "",
    val mood: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GratitudeEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val date: String = "",
    val item1: String = "",
    val item2: String? = null,
    val item3: String? = null,
    val reflection: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NoteItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val category: String = "Ideas",
    val pinned: Boolean = false,
    val colorHex: String = "#F7E2E3",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
