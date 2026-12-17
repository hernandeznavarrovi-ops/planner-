package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class PlannerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google antes de acceder a tus datos.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> observeSubcollection(
        userId: String,
        subcollection: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Sesión de usuario modificada." }
        val path = "users/$uid/$subcollection"
        emitAll(
            userDoc(uid).collection(subcollection)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Sesión de usuario modificada." }
        val path = "users/$uid"
        emitAll(
            userDoc(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeEvents(userId: String) = observeSubcollection(userId, "events", PlannerEvent::class.java)
    fun observeTasks(userId: String) = observeSubcollection(userId, "tasks", PlannerTask::class.java)
    fun observeDailyReflections(userId: String) = observeSubcollection(userId, "dailyReflections", DailyReflection::class.java)
    fun observePeriodPlans(userId: String) = observeSubcollection(userId, "periodPlans", PeriodPlan::class.java)
    fun observeGoals(userId: String) = observeSubcollection(userId, "goals", GoalItem::class.java)
    fun observeVisionItems(userId: String) = observeSubcollection(userId, "visionItems", VisionItem::class.java)
    fun observeHabits(userId: String) = observeSubcollection(userId, "habits", HabitItem::class.java)
    fun observeTransactions(userId: String) = observeSubcollection(userId, "transactions", FinanceTransaction::class.java)
    fun observeBudgets(userId: String) = observeSubcollection(userId, "budgets", BudgetCategory::class.java)
    fun observeSelfCare(userId: String) = observeSubcollection(userId, "selfCare", SelfCareItem::class.java)
    fun observeWellnessLogs(userId: String) = observeSubcollection(userId, "wellnessLogs", WellnessLog::class.java)
    fun observeMeals(userId: String) = observeSubcollection(userId, "meals", MealPlanItem::class.java)
    fun observeShoppingItems(userId: String) = observeSubcollection(userId, "shoppingItems", ShoppingItem::class.java)
    fun observeStudyItems(userId: String) = observeSubcollection(userId, "studyItems", StudyItem::class.java)
    fun observeCareerItems(userId: String) = observeSubcollection(userId, "careerItems", CareerItem::class.java)
    fun observeTrips(userId: String) = observeSubcollection(userId, "trips", TripPlan::class.java)
    fun observeBooks(userId: String) = observeSubcollection(userId, "books", BookEntry::class.java)
    fun observeJournalEntries(userId: String) = observeSubcollection(userId, "journalEntries", JournalEntry::class.java)
    fun observeGratitudeEntries(userId: String) = observeSubcollection(userId, "gratitudeEntries", GratitudeEntry::class.java)
    fun observeNotes(userId: String) = observeSubcollection(userId, "notes", NoteItem::class.java)

    private suspend inline fun runSafeWrite(
        operation: OperationType,
        path: String,
        crossinline block: suspend (uid: String) -> Unit
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            block(uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, operation, path)
            Result.failure(e)
        }
    }

    private fun Map<String, Any?>.clean(): Map<String, Any> {
        @Suppress("UNCHECKED_CAST")
        return filterValues { it != null } as Map<String, Any>
    }

    // --- Profile ---
    suspend fun saveUserProfile(
        displayName: String,
        welcomeMessage: String,
        bio: String?,
        motivationalQuote: String?,
        avatarPath: String?
    ): Result<Unit> {
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        return runSafeWrite(OperationType.WRITE, "users/$uidPreview") { uid ->
            val ref = userDoc(uid)
            val exists = ref.get().await().exists()
            val safeName = displayName.trim().ifBlank { "Mi Planner" }.take(80)
            val safeWelcome = welcomeMessage.trim().take(200)
            if (!exists) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "welcomeMessage" to safeWelcome,
                    "bio" to bio?.trim()?.take(400),
                    "motivationalQuote" to motivationalQuote?.trim()?.take(300),
                    "avatarPath" to avatarPath?.trim()?.take(1000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).clean()
                ref.set(payload).await()
            } else {
                val payload = mapOf(
                    "displayName" to safeName,
                    "welcomeMessage" to safeWelcome,
                    "bio" to (bio?.trim()?.take(400) ?: ""),
                    "motivationalQuote" to (motivationalQuote?.trim()?.take(300) ?: ""),
                    "avatarPath" to (avatarPath?.trim()?.take(1000) ?: ""),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).clean()
                ref.update(payload).await()
            }
        }
    }

    // --- Generic Subcollection Create/Update/Delete helpers ---
    private suspend fun createInSubcollection(
        subcollection: String,
        fixedDocId: String? = null,
        payloadBuilder: (uid: String) -> Map<String, Any?>
    ): Result<Unit> {
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uidPreview/$subcollection"
        return runSafeWrite(OperationType.CREATE, path) { uid ->
            val col = userDoc(uid).collection(subcollection)
            val ref = if (fixedDocId != null) col.document(fixedDocId) else col.document()
            val payload = payloadBuilder(uid).toMutableMap().apply {
                put("userId", uid)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }.clean()
            ref.set(payload).await()
        }
    }

    private suspend fun updateInSubcollection(
        subcollection: String,
        docId: String,
        payload: Map<String, Any?>
    ): Result<Unit> {
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uidPreview/$subcollection/$docId"
        return runSafeWrite(OperationType.UPDATE, path) { uid ->
            require(docId.isNotBlank()) { "ID inválido" }
            val ref = userDoc(uid).collection(subcollection).document(docId)
            val cleanPayload = payload.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }.clean()
            ref.update(cleanPayload).await()
        }
    }

    suspend fun deleteDocument(subcollection: String, docId: String): Result<Unit> {
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uidPreview/$subcollection/$docId"
        return runSafeWrite(OperationType.DELETE, path) { uid ->
            require(docId.isNotBlank()) { "ID inválido" }
            userDoc(uid).collection(subcollection).document(docId).delete().await()
        }
    }

    // --- Events ---
    suspend fun saveEvent(event: PlannerEvent): Result<Unit> {
        val map = mapOf(
            "title" to event.title.trim().take(160),
            "description" to event.description?.trim()?.take(1000),
            "date" to event.date.take(10),
            "startTime" to event.startTime?.trim()?.take(10),
            "endTime" to event.endTime?.trim()?.take(10),
            "category" to event.category.trim().ifBlank { "Personal" }.take(60),
            "colorHex" to event.colorHex.take(12),
            "important" to event.important
        )
        return if (event.id.isBlank()) createInSubcollection("events") { map }
        else updateInSubcollection("events", event.id, map)
    }

    // --- Tasks ---
    suspend fun saveTask(task: PlannerTask): Result<Unit> {
        val map = mapOf(
            "title" to task.title.trim().take(200),
            "date" to task.date.take(10),
            "timeSlot" to task.timeSlot?.trim()?.take(20),
            "priority" to TaskPriority.safeFrom(task.priority).name,
            "completed" to task.completed,
            "scope" to TaskScope.safeFrom(task.scope).name,
            "notes" to task.notes?.trim()?.take(1000)
        )
        return if (task.id.isBlank()) createInSubcollection("tasks") { map }
        else updateInSubcollection("tasks", task.id, map)
    }

    suspend fun toggleTaskCompleted(task: PlannerTask): Result<Unit> =
        updateInSubcollection("tasks", task.id, mapOf("completed" to !task.completed))

    // --- Daily Reflection ---
    suspend fun upsertDailyReflection(reflection: DailyReflection): Result<Unit> {
        val docId = reflection.date.replace("/", "-")
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        return runSafeWrite(OperationType.WRITE, "users/$uidPreview/dailyReflections/$docId") { uid ->
            val ref = userDoc(uid).collection("dailyReflections").document(docId)
            val exists = ref.get().await().exists()
            val priorities = reflection.topPriorities.map { it.trim() }.filter { it.isNotEmpty() }.take(5)
            val rating = reflection.rating.coerceIn(0L, 5L)
            if (!exists) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "date" to reflection.date.take(10),
                        "topPriorities" to priorities,
                        "notes" to reflection.notes?.trim()?.take(2000),
                        "gratitude" to reflection.gratitude?.trim()?.take(1000),
                        "rating" to rating,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).clean()
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "topPriorities" to priorities,
                        "notes" to (reflection.notes?.trim()?.take(2000) ?: ""),
                        "gratitude" to (reflection.gratitude?.trim()?.take(1000) ?: ""),
                        "rating" to rating,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).clean()
                ).await()
            }
        }
    }

    // --- Period Plans (Weekly, Monthly, Yearly) ---
    suspend fun savePeriodPlan(plan: PeriodPlan): Result<Unit> {
        val map = mapOf(
            "periodType" to PeriodType.safeFrom(plan.periodType).name,
            "periodKey" to plan.periodKey.trim().take(20),
            "title" to plan.title.trim().take(200),
            "category" to plan.category?.trim()?.take(60),
            "targetDate" to plan.targetDate?.trim()?.take(20),
            "completed" to plan.completed,
            "achievement" to plan.achievement,
            "reflection" to plan.reflection?.trim()?.take(2000)
        )
        return if (plan.id.isBlank()) createInSubcollection("periodPlans") { map }
        else updateInSubcollection("periodPlans", plan.id, map)
    }

    // --- Goals ---
    suspend fun saveGoal(goal: GoalItem): Result<Unit> {
        val steps = goal.steps.map { it.trim() }.filter { it.isNotEmpty() }.take(25)
        val validIndices = goal.doneStepIndices.filter { it >= 0 && it < steps.size }.distinct()
        val computedPercent = if (steps.isEmpty()) goal.progressPercent.coerceIn(0L, 100L)
        else ((validIndices.size * 100.0) / steps.size).toLong().coerceIn(0L, 100L)
        val map = mapOf(
            "title" to goal.title.trim().take(160),
            "category" to goal.category.trim().ifBlank { "Personal" }.take(60),
            "deadline" to goal.deadline.trim().take(20),
            "description" to goal.description?.trim()?.take(1000),
            "steps" to steps,
            "doneStepIndices" to validIndices,
            "progressPercent" to computedPercent
        )
        return if (goal.id.isBlank()) createInSubcollection("goals") { map }
        else updateInSubcollection("goals", goal.id, map)
    }

    // --- Vision Board ---
    suspend fun saveVisionItem(item: VisionItem): Result<Unit> {
        val map = mapOf(
            "title" to item.title.trim().take(120),
            "quote" to item.quote?.trim()?.take(300),
            "category" to item.category.trim().ifBlank { "Sueños" }.take(60),
            "imageSource" to item.imageSource.trim().ifBlank { "preset:vision_placeholder" }.take(1500)
        )
        return if (item.id.isBlank()) createInSubcollection("visionItems") { map }
        else updateInSubcollection("visionItems", item.id, map)
    }

    // --- Habits ---
    suspend fun saveHabit(habit: HabitItem): Result<Unit> {
        val map = mapOf(
            "name" to habit.name.trim().take(120),
            "category" to habit.category.trim().ifBlank { "Bienestar" }.take(60),
            "targetDaysPerWeek" to habit.targetDaysPerWeek.coerceIn(1L, 7L),
            "completedDates" to habit.completedDates.distinct().takeLast(400),
            "colorHex" to habit.colorHex.take(12)
        )
        return if (habit.id.isBlank()) createInSubcollection("habits") { map }
        else updateInSubcollection("habits", habit.id, map)
    }

    suspend fun toggleHabitDate(habit: HabitItem, dateKey: String): Result<Unit> {
        val updated = if (dateKey in habit.completedDates) {
            habit.completedDates - dateKey
        } else {
            (habit.completedDates + dateKey).distinct().takeLast(400)
        }
        return updateInSubcollection("habits", habit.id, mapOf("completedDates" to updated))
    }

    // --- Finance & Budget ---
    suspend fun saveTransaction(tx: FinanceTransaction): Result<Unit> {
        val map = mapOf(
            "title" to tx.title.trim().take(160),
            "amount" to tx.amount.coerceAtLeast(0.0),
            "txType" to TxType.safeFrom(tx.txType).name,
            "category" to tx.category.trim().ifBlank { "General" }.take(60),
            "date" to tx.date.take(10),
            "notes" to tx.notes?.trim()?.take(500)
        )
        return if (tx.id.isBlank()) createInSubcollection("transactions") { map }
        else updateInSubcollection("transactions", tx.id, map)
    }

    suspend fun saveBudget(budget: BudgetCategory): Result<Unit> {
        val map = mapOf(
            "category" to budget.category.trim().ifBlank { "General" }.take(60),
            "monthKey" to budget.monthKey.take(7),
            "limitAmount" to budget.limitAmount.coerceAtLeast(0.0),
            "savingsGoal" to budget.savingsGoal.coerceAtLeast(0.0),
            "notes" to budget.notes?.trim()?.take(500)
        )
        return if (budget.id.isBlank()) createInSubcollection("budgets") { map }
        else updateInSubcollection("budgets", budget.id, map)
    }

    // --- Self Care ---
    suspend fun saveSelfCareItem(item: SelfCareItem): Result<Unit> {
        val map = mapOf(
            "title" to item.title.trim().take(140),
            "routineType" to RoutineType.safeFrom(item.routineType).name,
            "favorite" to item.favorite,
            "moodScore" to item.moodScore.coerceIn(1L, 5L),
            "completedDates" to item.completedDates.distinct().takeLast(400),
            "notes" to item.notes?.trim()?.take(800)
        )
        return if (item.id.isBlank()) createInSubcollection("selfCare") { map }
        else updateInSubcollection("selfCare", item.id, map)
    }

    // --- Health & Wellness ---
    suspend fun upsertWellnessLog(log: WellnessLog): Result<Unit> {
        val docId = log.date.replace("/", "-")
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        return runSafeWrite(OperationType.WRITE, "users/$uidPreview/wellnessLogs/$docId") { uid ->
            val ref = userDoc(uid).collection("wellnessLogs").document(docId)
            val exists = ref.get().await().exists()
            val habits = log.healthyHabits.map { it.trim() }.filter { it.isNotEmpty() }.take(20)
            if (!exists) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "date" to log.date.take(10),
                        "waterGlasses" to log.waterGlasses.coerceIn(0L, 30L),
                        "waterGoal" to log.waterGoal.coerceIn(1L, 30L),
                        "sleepHours" to log.sleepHours.coerceIn(0.0, 24.0),
                        "exerciseMinutes" to log.exerciseMinutes.coerceIn(0L, 600L),
                        "exerciseType" to log.exerciseType?.trim()?.take(100),
                        "healthyHabits" to habits,
                        "notes" to log.notes?.trim()?.take(800),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).clean()
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "waterGlasses" to log.waterGlasses.coerceIn(0L, 30L),
                        "waterGoal" to log.waterGoal.coerceIn(1L, 30L),
                        "sleepHours" to log.sleepHours.coerceIn(0.0, 24.0),
                        "exerciseMinutes" to log.exerciseMinutes.coerceIn(0L, 600L),
                        "exerciseType" to (log.exerciseType?.trim()?.take(100) ?: ""),
                        "healthyHabits" to habits,
                        "notes" to (log.notes?.trim()?.take(800) ?: ""),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).clean()
                ).await()
            }
        }
    }

    // --- Meals & Shopping ---
    suspend fun saveMeal(meal: MealPlanItem): Result<Unit> {
        val map = mapOf(
            "date" to meal.date.take(10),
            "mealType" to MealType.safeFrom(meal.mealType).name,
            "name" to meal.name.trim().take(160),
            "ingredients" to meal.ingredients.map { it.trim() }.filter { it.isNotEmpty() }.take(30),
            "instructions" to meal.instructions?.trim()?.take(2500),
            "savedRecipe" to meal.savedRecipe
        )
        return if (meal.id.isBlank()) createInSubcollection("meals") { map }
        else updateInSubcollection("meals", meal.id, map)
    }

    suspend fun saveShoppingItem(item: ShoppingItem): Result<Unit> {
        val map = mapOf(
            "name" to item.name.trim().take(140),
            "category" to item.category.trim().ifBlank { "General" }.take(60),
            "quantity" to item.quantity?.trim()?.take(40),
            "listName" to item.listName.trim().ifBlank { "Supermercado" }.take(80),
            "purchased" to item.purchased
        )
        return if (item.id.isBlank()) createInSubcollection("shoppingItems") { map }
        else updateInSubcollection("shoppingItems", item.id, map)
    }

    suspend fun addIngredientsToShoppingList(ingredients: List<String>, listName: String = "Supermercado"): Result<Unit> {
        val cleanList = ingredients.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(30)
        if (cleanList.isEmpty()) return Result.success(Unit)
        val uidPreview = auth.currentUser?.uid ?: "unauthenticated"
        return runSafeWrite(OperationType.CREATE, "users/$uidPreview/shoppingItems") { uid ->
            val batch = db.batch()
            val col = userDoc(uid).collection("shoppingItems")
            cleanList.forEach { ing ->
                val ref = col.document()
                batch.set(
                    ref,
                    mapOf(
                        "userId" to uid,
                        "name" to ing.take(140),
                        "category" to "Ingredientes",
                        "listName" to listName.take(80),
                        "purchased" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
        }
    }

    // --- Study ---
    suspend fun saveStudyItem(item: StudyItem): Result<Unit> {
        val map = mapOf(
            "subject" to item.subject.trim().ifBlank { "General" }.take(100),
            "itemType" to StudyItemType.safeFrom(item.itemType).name,
            "title" to item.title.trim().take(160),
            "dueDate" to item.dueDate?.trim()?.take(20),
            "scheduleTime" to item.scheduleTime?.trim()?.take(40),
            "completed" to item.completed,
            "grade" to item.grade?.trim()?.take(20),
            "notes" to item.notes?.trim()?.take(1000)
        )
        return if (item.id.isBlank()) createInSubcollection("studyItems") { map }
        else updateInSubcollection("studyItems", item.id, map)
    }

    // --- Career ---
    suspend fun saveCareerItem(item: CareerItem): Result<Unit> {
        val map = mapOf(
            "itemType" to CareerItemType.safeFrom(item.itemType).name,
            "title" to item.title.trim().take(160),
            "companyOrContext" to item.companyOrContext?.trim()?.take(120),
            "status" to CareerStatus.safeFrom(item.status).name,
            "date" to item.date?.trim()?.take(20),
            "notes" to item.notes?.trim()?.take(1000)
        )
        return if (item.id.isBlank()) createInSubcollection("careerItems") { map }
        else updateInSubcollection("careerItems", item.id, map)
    }

    // --- Travel ---
    suspend fun saveTrip(trip: TripPlan): Result<Unit> {
        val map = mapOf(
            "destination" to trip.destination.trim().take(140),
            "status" to TripStatus.safeFrom(trip.status).name,
            "startDate" to trip.startDate?.trim()?.take(20),
            "endDate" to trip.endDate?.trim()?.take(20),
            "budget" to trip.budget.coerceAtLeast(0.0),
            "spent" to trip.spent.coerceAtLeast(0.0),
            "itinerary" to trip.itinerary.map { it.trim() }.filter { it.isNotEmpty() }.take(50),
            "packingList" to trip.packingList.map { it.trim() }.filter { it.isNotEmpty() }.take(60),
            "packedItems" to trip.packedItems.map { it.trim() }.filter { it.isNotEmpty() }.take(60),
            "notes" to trip.notes?.trim()?.take(1500)
        )
        return if (trip.id.isBlank()) createInSubcollection("trips") { map }
        else updateInSubcollection("trips", trip.id, map)
    }

    // --- Books ---
    suspend fun saveBook(book: BookEntry): Result<Unit> {
        val map = mapOf(
            "title" to book.title.trim().take(160),
            "author" to book.author.trim().ifBlank { "Autor" }.take(120),
            "status" to BookStatus.safeFrom(book.status).name,
            "totalPages" to book.totalPages.coerceIn(0L, 20000L),
            "currentPage" to book.currentPage.coerceIn(0L, 20000L),
            "rating" to book.rating.coerceIn(0L, 5L),
            "review" to book.review?.trim()?.take(2000)
        )
        return if (book.id.isBlank()) createInSubcollection("books") { map }
        else updateInSubcollection("books", book.id, map)
    }

    // --- Journal ---
    suspend fun saveJournalEntry(entry: JournalEntry): Result<Unit> {
        val map = mapOf(
            "title" to entry.title.trim().take(160),
            "content" to entry.content.trim().take(10000),
            "date" to entry.date.take(10),
            "mood" to entry.mood?.trim()?.take(40)
        )
        return if (entry.id.isBlank()) createInSubcollection("journalEntries") { map }
        else updateInSubcollection("journalEntries", entry.id, map)
    }

    // --- Gratitude ---
    suspend fun saveGratitudeEntry(entry: GratitudeEntry): Result<Unit> {
        val map = mapOf(
            "date" to entry.date.take(10),
            "item1" to entry.item1.trim().take(300),
            "item2" to entry.item2?.trim()?.take(300),
            "item3" to entry.item3?.trim()?.take(300),
            "reflection" to entry.reflection?.trim()?.take(1500)
        )
        return if (entry.id.isBlank()) createInSubcollection("gratitudeEntries") { map }
        else updateInSubcollection("gratitudeEntries", entry.id, map)
    }

    // --- Notes ---
    suspend fun saveNote(note: NoteItem): Result<Unit> {
        val map = mapOf(
            "title" to note.title.trim().take(160),
            "content" to note.content.trim().take(10000),
            "category" to note.category.trim().ifBlank { "Ideas" }.take(60),
            "pinned" to note.pinned,
            "colorHex" to note.colorHex.take(12)
        )
        return if (note.id.isBlank()) createInSubcollection("notes") { map }
        else updateInSubcollection("notes", note.id, map)
    }
}
