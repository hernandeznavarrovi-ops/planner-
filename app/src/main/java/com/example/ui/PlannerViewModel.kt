package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

sealed interface StreamState<out T> {
    data object Loading : StreamState<Nothing>
    data class Success<T>(val data: T) : StreamState<T>
    data class Error(val message: String) : StreamState<Nothing>
}

class PlannerViewModel(
    private val repository: PlannerRepository,
    val currentUserId: String,
    private val userDisplayName: String = ""
) : ViewModel() {

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private fun <T> Flow<T>.toSafeStateFlow(initial: T, tag: String): StateFlow<T> {
        return this
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("PlannerVM", "Stream error [$tag]", rootError)
                _messages.tryEmit(rootError.localizedMessage ?: "Error al sincronizar $tag")
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = initial
            )
    }

    val profileState: StateFlow<StreamState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, StreamState<UserProfile?>> { StreamState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w("PlannerVM", "Profile stream error", rootError)
            emit(StreamState.Error(rootError.localizedMessage ?: "No se pudo cargar tu perfil"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StreamState.Loading)

    val events = repository.observeEvents(currentUserId).toSafeStateFlow(emptyList(), "calendario")
    val tasks = repository.observeTasks(currentUserId).toSafeStateFlow(emptyList(), "tareas")
    val dailyReflections = repository.observeDailyReflections(currentUserId).toSafeStateFlow(emptyList(), "reflexiones")
    val periodPlans = repository.observePeriodPlans(currentUserId).toSafeStateFlow(emptyList(), "planes")
    val goals = repository.observeGoals(currentUserId).toSafeStateFlow(emptyList(), "metas")
    val visionItems = repository.observeVisionItems(currentUserId).toSafeStateFlow(emptyList(), "vision board")
    val habits = repository.observeHabits(currentUserId).toSafeStateFlow(emptyList(), "hábitos")
    val transactions = repository.observeTransactions(currentUserId).toSafeStateFlow(emptyList(), "finanzas")
    val budgets = repository.observeBudgets(currentUserId).toSafeStateFlow(emptyList(), "presupuestos")
    val selfCareItems = repository.observeSelfCare(currentUserId).toSafeStateFlow(emptyList(), "autocuidado")
    val wellnessLogs = repository.observeWellnessLogs(currentUserId).toSafeStateFlow(emptyList(), "salud")
    val meals = repository.observeMeals(currentUserId).toSafeStateFlow(emptyList(), "comidas")
    val shoppingItems = repository.observeShoppingItems(currentUserId).toSafeStateFlow(emptyList(), "compras")
    val studyItems = repository.observeStudyItems(currentUserId).toSafeStateFlow(emptyList(), "estudios")
    val careerItems = repository.observeCareerItems(currentUserId).toSafeStateFlow(emptyList(), "carrera")
    val trips = repository.observeTrips(currentUserId).toSafeStateFlow(emptyList(), "viajes")
    val books = repository.observeBooks(currentUserId).toSafeStateFlow(emptyList(), "lectura")
    val journalEntries = repository.observeJournalEntries(currentUserId).toSafeStateFlow(emptyList(), "diario")
    val gratitudeEntries = repository.observeGratitudeEntries(currentUserId).toSafeStateFlow(emptyList(), "gratitud")
    val notes = repository.observeNotes(currentUserId).toSafeStateFlow(emptyList(), "notas")

    private fun launchWrite(successMsg: String? = null, action: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            val res = action()
            res.onSuccess {
                if (!successMsg.isNullOrBlank()) _messages.tryEmit(successMsg)
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "No se pudo guardar el cambio.")
            }
        }
    }

    fun saveProfile(displayName: String, welcomeMessage: String, bio: String?, quote: String?, avatarPath: String?) =
        launchWrite("Perfil actualizado") {
            repository.saveUserProfile(displayName, welcomeMessage, bio, quote, avatarPath)
        }

    fun saveEvent(event: PlannerEvent, onDone: () -> Unit = {}) = launchWrite("Evento guardado") {
        val r = repository.saveEvent(event)
        if (r.isSuccess) onDone()
        r
    }

    fun deleteEvent(id: String) = launchWrite("Evento eliminado") { repository.deleteDocument("events", id) }

    fun saveTask(task: PlannerTask, onDone: () -> Unit = {}) = launchWrite("Tarea guardada") {
        val r = repository.saveTask(task)
        if (r.isSuccess) onDone()
        r
    }

    fun toggleTask(task: PlannerTask) = launchWrite(null) { repository.toggleTaskCompleted(task) }

    fun deleteTask(id: String) = launchWrite("Tarea eliminada") { repository.deleteDocument("tasks", id) }

    fun saveDailyReflection(reflection: DailyReflection) =
        launchWrite("Plan del día guardado") { repository.upsertDailyReflection(reflection) }

    fun savePeriodPlan(plan: PeriodPlan, onDone: () -> Unit = {}) = launchWrite("Objetivo guardado") {
        val r = repository.savePeriodPlan(plan)
        if (r.isSuccess) onDone()
        r
    }

    fun deletePeriodPlan(id: String) = launchWrite("Eliminado") { repository.deleteDocument("periodPlans", id) }

    fun saveGoal(goal: GoalItem, onDone: () -> Unit = {}) = launchWrite("Meta guardada") {
        val r = repository.saveGoal(goal)
        if (r.isSuccess) onDone()
        r
    }

    fun toggleGoalStep(goal: GoalItem, index: Int) {
        val idxLong = index.toLong()
        val updatedDone = if (idxLong in goal.doneStepIndices) {
            goal.doneStepIndices - idxLong
        } else {
            goal.doneStepIndices + idxLong
        }
        launchWrite(null) { repository.saveGoal(goal.copy(doneStepIndices = updatedDone)) }
    }

    fun deleteGoal(id: String) = launchWrite("Meta eliminada") { repository.deleteDocument("goals", id) }

    fun saveVisionItem(item: VisionItem, onDone: () -> Unit = {}) = launchWrite("Elemento añadido al Vision Board") {
        val r = repository.saveVisionItem(item)
        if (r.isSuccess) onDone()
        r
    }

    fun deleteVisionItem(id: String) = launchWrite("Elemento eliminado") { repository.deleteDocument("visionItems", id) }

    fun saveHabit(habit: HabitItem, onDone: () -> Unit = {}) = launchWrite("Hábito guardado") {
        val r = repository.saveHabit(habit)
        if (r.isSuccess) onDone()
        r
    }

    fun toggleHabitDate(habit: HabitItem, dateKey: String) = launchWrite(null) {
        repository.toggleHabitDate(habit, dateKey)
    }

    fun deleteHabit(id: String) = launchWrite("Hábito eliminado") { repository.deleteDocument("habits", id) }

    fun saveTransaction(tx: FinanceTransaction, onDone: () -> Unit = {}) = launchWrite("Movimiento guardado") {
        val r = repository.saveTransaction(tx)
        if (r.isSuccess) onDone()
        r
    }

    fun deleteTransaction(id: String) = launchWrite("Movimiento eliminado") { repository.deleteDocument("transactions", id) }

    fun saveBudget(budget: BudgetCategory, onDone: () -> Unit = {}) = launchWrite("Presupuesto guardado") {
        val r = repository.saveBudget(budget)
        if (r.isSuccess) onDone()
        r
    }

    fun deleteBudget(id: String) = launchWrite("Presupuesto eliminado") { repository.deleteDocument("budgets", id) }

    fun saveSelfCare(item: SelfCareItem, onDone: () -> Unit = {}) = launchWrite("Rutina guardada") {
        val r = repository.saveSelfCareItem(item)
        if (r.isSuccess) onDone()
        r
    }

    fun toggleSelfCareDoneToday(item: SelfCareItem, dateKey: String) {
        val updated = if (dateKey in item.completedDates) item.completedDates - dateKey else item.completedDates + dateKey
        launchWrite(null) { repository.saveSelfCareItem(item.copy(completedDates = updated)) }
    }

    fun toggleSelfCareFavorite(item: SelfCareItem) = launchWrite(null) {
        repository.saveSelfCareItem(item.copy(favorite = !item.favorite))
    }

    fun deleteSelfCare(id: String) = launchWrite("Rutina eliminada") { repository.deleteDocument("selfCare", id) }

    fun saveWellnessLog(log: WellnessLog) = launchWrite("Bienestar actualizado") {
        repository.upsertWellnessLog(log)
    }

    fun saveMeal(meal: MealPlanItem, onDone: () -> Unit = {}) = launchWrite("Comida guardada") {
        val r = repository.saveMeal(meal)
        if (r.isSuccess) onDone()
        r
    }

    fun deleteMeal(id: String) = launchWrite("Comida eliminada") { repository.deleteDocument("meals", id) }

    fun sendMealIngredientsToShopping(meal: MealPlanItem) =
        launchWrite("Ingredientes agregados a Lista de Compras") {
            repository.addIngredientsToShoppingList(meal.ingredients)
        }

    fun saveShoppingItem(item: ShoppingItem, onDone: () -> Unit = {}) = launchWrite("Producto guardado") {
        val r = repository.saveShoppingItem(item)
        if (r.isSuccess) onDone()
        r
    }

    fun toggleShoppingPurchased(item: ShoppingItem) = launchWrite(null) {
        repository.saveShoppingItem(item.copy(purchased = !item.purchased))
    }

    fun deleteShoppingItem(id: String) = launchWrite("Producto eliminado") { repository.deleteDocument("shoppingItems", id) }

    fun saveStudyItem(item: StudyItem, onDone: () -> Unit = {}) = launchWrite("Actividad académica guardada") {
        val r = repository.saveStudyItem(item)
        if (r.isSuccess) onDone()
        r
    }

    fun toggleStudyCompleted(item: StudyItem) = launchWrite(null) {
        repository.saveStudyItem(item.copy(completed = !item.completed))
    }

    fun deleteStudyItem(id: String) = launchWrite("Elemento eliminado") { repository.deleteDocument("studyItems", id) }

    fun saveCareerItem(item: CareerItem, onDone: () -> Unit = {}) = launchWrite("Registro profesional guardado") {
        val r = repository.saveCareerItem(item)
        if (r.isSuccess) onDone()
        r
    }

    fun deleteCareerItem(id: String) = launchWrite("Registro eliminado") { repository.deleteDocument("careerItems", id) }

    fun saveTrip(trip: TripPlan, onDone: () -> Unit = {}) = launchWrite("Viaje guardado") {
        val r = repository.saveTrip(trip)
        if (r.isSuccess) onDone()
        r
    }

    fun togglePackingItem(trip: TripPlan, item: String) {
        val updated = if (item in trip.packedItems) trip.packedItems - item else trip.packedItems + item
        launchWrite(null) { repository.saveTrip(trip.copy(packedItems = updated)) }
    }

    fun deleteTrip(id: String) = launchWrite("Viaje eliminado") { repository.deleteDocument("trips", id) }

    fun saveBook(book: BookEntry, onDone: () -> Unit = {}) = launchWrite("Libro guardado") {
        val r = repository.saveBook(book)
        if (r.isSuccess) onDone()
        r
    }

    fun deleteBook(id: String) = launchWrite("Libro eliminado") { repository.deleteDocument("books", id) }

    fun saveJournalEntry(entry: JournalEntry, onDone: () -> Unit = {}) = launchWrite("Entrada guardada") {
        val r = repository.saveJournalEntry(entry)
        if (r.isSuccess) onDone()
        r
    }

    fun deleteJournalEntry(id: String) = launchWrite("Entrada eliminada") { repository.deleteDocument("journalEntries", id) }

    fun saveGratitudeEntry(entry: GratitudeEntry, onDone: () -> Unit = {}) = launchWrite("Gratitud guardada") {
        val r = repository.saveGratitudeEntry(entry)
        if (r.isSuccess) onDone()
        r
    }

    fun deleteGratitudeEntry(id: String) = launchWrite("Registro eliminado") { repository.deleteDocument("gratitudeEntries", id) }

    fun saveNote(note: NoteItem, onDone: () -> Unit = {}) = launchWrite("Nota guardada") {
        val r = repository.saveNote(note)
        if (r.isSuccess) onDone()
        r
    }

    fun toggleNotePinned(note: NoteItem) = launchWrite(null) {
        repository.saveNote(note.copy(pinned = !note.pinned))
    }

    fun deleteNote(id: String) = launchWrite("Nota eliminada") { repository.deleteDocument("notes", id) }

    fun buildFullBackupJson(): String {
        val root = JSONObject()
        root.put("app", "My Life Planner")
        root.put("exportedAt", DateUtils.todayKey())
        root.put("userId", currentUserId)
        val profile = (profileState.value as? StreamState.Success)?.data
        root.put("profile", JSONObject().apply {
            put("displayName", profile?.displayName ?: userDisplayName)
            put("welcomeMessage", profile?.welcomeMessage ?: "")
            put("bio", profile?.bio ?: "")
            put("motivationalQuote", profile?.motivationalQuote ?: "")
        })
        root.put("events", JSONArray(events.value.map { e ->
            JSONObject().apply {
                put("title", e.title); put("date", e.date); put("startTime", e.startTime); put("endTime", e.endTime)
                put("category", e.category); put("important", e.important); put("description", e.description)
            }
        }))
        root.put("tasks", JSONArray(tasks.value.map { t ->
            JSONObject().apply {
                put("title", t.title); put("date", t.date); put("timeSlot", t.timeSlot); put("priority", t.priority)
                put("completed", t.completed); put("scope", t.scope); put("notes", t.notes)
            }
        }))
        root.put("goals", JSONArray(goals.value.map { g ->
            JSONObject().apply {
                put("title", g.title); put("category", g.category); put("deadline", g.deadline)
                put("progressPercent", g.progressPercent); put("steps", JSONArray(g.steps))
            }
        }))
        root.put("habits", JSONArray(habits.value.map { h ->
            JSONObject().apply {
                put("name", h.name); put("category", h.category); put("completedDates", JSONArray(h.completedDates))
            }
        }))
        root.put("transactions", JSONArray(transactions.value.map { tx ->
            JSONObject().apply {
                put("title", tx.title); put("amount", tx.amount); put("txType", tx.txType)
                put("category", tx.category); put("date", tx.date)
            }
        }))
        root.put("budgets", JSONArray(budgets.value.map { b ->
            JSONObject().apply {
                put("category", b.category); put("monthKey", b.monthKey); put("limitAmount", b.limitAmount); put("savingsGoal", b.savingsGoal)
            }
        }))
        root.put("meals", JSONArray(meals.value.map { m ->
            JSONObject().apply {
                put("name", m.name); put("date", m.date); put("mealType", m.mealType); put("ingredients", JSONArray(m.ingredients))
            }
        }))
        root.put("shoppingItems", JSONArray(shoppingItems.value.map { s ->
            JSONObject().apply { put("name", s.name); put("category", s.category); put("listName", s.listName); put("purchased", s.purchased) }
        }))
        root.put("studyItems", JSONArray(studyItems.value.map { s ->
            JSONObject().apply { put("subject", s.subject); put("title", s.title); put("itemType", s.itemType); put("dueDate", s.dueDate); put("completed", s.completed) }
        }))
        root.put("careerItems", JSONArray(careerItems.value.map { c ->
            JSONObject().apply { put("title", c.title); put("itemType", c.itemType); put("status", c.status); put("company", c.companyOrContext) }
        }))
        root.put("trips", JSONArray(trips.value.map { tr ->
            JSONObject().apply { put("destination", tr.destination); put("status", tr.status); put("budget", tr.budget); put("spent", tr.spent) }
        }))
        root.put("books", JSONArray(books.value.map { bk ->
            JSONObject().apply { put("title", bk.title); put("author", bk.author); put("status", bk.status); put("rating", bk.rating) }
        }))
        root.put("journalEntries", JSONArray(journalEntries.value.map { j ->
            JSONObject().apply { put("date", j.date); put("title", j.title); put("mood", j.mood); put("content", j.content) }
        }))
        root.put("gratitudeEntries", JSONArray(gratitudeEntries.value.map { gr ->
            JSONObject().apply { put("date", gr.date); put("item1", gr.item1); put("item2", gr.item2); put("item3", gr.item3) }
        }))
        root.put("notes", JSONArray(notes.value.map { n ->
            JSONObject().apply { put("title", n.title); put("category", n.category); put("content", n.content) }
        }))
        return root.toString(2)
    }
}
