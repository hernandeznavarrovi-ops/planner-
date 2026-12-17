package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.*
import com.example.ui.components.*
import com.example.ui.theme.*
import java.util.Locale

// --- 11. FINANCE TRACKER ---
@Composable
fun FinanceTrackerScreen(vm: PlannerViewModel) {
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    var filterType by remember { mutableStateOf<TxType?>(null) }
    var editingTx by remember { mutableStateOf<FinanceTransaction?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var deletingId by remember { mutableStateOf<String?>(null) }

    val totalIncome = transactions.filter { it.txType == TxType.INCOME.name }.sumOf { it.amount }
    val totalExpense = transactions.filter { it.txType == TxType.EXPENSE.name }.sumOf { it.amount }
    val totalSaving = transactions.filter { it.txType == TxType.SAVING.name }.sumOf { it.amount }
    val balance = totalIncome - totalExpense

    val expenseByCategory = transactions
        .filter { it.txType == TxType.EXPENSE.name }
        .groupBy { it.category }
        .mapValues { (_, list) -> list.sumOf { it.amount } }
        .toList()
        .sortedByDescending { it.second }

    val visibleTx = transactions
        .filter { filterType == null || it.txType == filterType?.name }
        .sortedByDescending { it.date }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeaderCard(
                title = "Finance Tracker",
                subtitle = "Ingresos, gastos, ahorros, gráficos e historial",
                icon = Icons.Outlined.AccountBalanceWallet,
                actionLabel = "Registrar",
                onActionClick = { editingTx = FinanceTransaction(date = DateUtils.todayKey()); showDialog = true },
                actionTestTag = "add_transaction_button"
            )
        }

        item {
            PlannerCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
            ) {
                Text("Balance general", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(String.format(Locale.US, "$%.2f", balance), style = MaterialTheme.typography.displaySmall)
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FinancePill("Ingresos", totalIncome, SageGreen, Modifier.weight(1f))
                    FinancePill("Gastos", totalExpense, RoseTerracotta, Modifier.weight(1f))
                    FinancePill("Ahorros", totalSaving, WarmCaramel, Modifier.weight(1f))
                }
            }
        }

        if (expenseByCategory.isNotEmpty()) {
            item {
                PlannerCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Distribución de gastos por categoría", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(14.dp))
                    val chartColors = listOf(DustyRose, WarmCaramel, SageGreen, LavenderMist, RoseTerracotta, MutedBrown)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Canvas(modifier = Modifier.size(120.dp)) {
                            var startAngle = -90f
                            val stroke = Stroke(width = 26f, cap = StrokeCap.Butt)
                            expenseByCategory.forEachIndexed { idx, (_, amount) ->
                                val sweep = if (totalExpense > 0) ((amount / totalExpense) * 360.0).toFloat() else 0f
                                drawArc(
                                    color = chartColors[idx % chartColors.size],
                                    startAngle = startAngle,
                                    sweepAngle = sweep.coerceAtLeast(2f),
                                    useCenter = false,
                                    topLeft = Offset(14f, 14f),
                                    size = Size(size.width - 28f, size.height - 28f),
                                    style = stroke
                                )
                                startAngle += sweep
                            }
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            expenseByCategory.take(6).forEachIndexed { idx, (cat, amount) ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier.size(10.dp).clip(CircleShape).background(chartColors[idx % chartColors.size])
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(cat, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    Text(String.format(Locale.US, "$%.2f", amount), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = filterType == null, onClick = { filterType = null }, label = { Text("Todos") })
                TxType.entries.forEach { t ->
                    FilterChip(selected = filterType == t, onClick = { filterType = t }, label = { Text(t.label) })
                }
            }
        }

        if (visibleTx.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.ReceiptLong,
                    title = "Sin movimientos registrados",
                    description = "Registra tus ingresos, gastos y depósitos de ahorro para ver tu balance real.",
                    actionLabel = "Agregar movimiento",
                    onActionClick = { editingTx = FinanceTransaction(date = DateUtils.todayKey()); showDialog = true }
                )
            }
        } else {
            items(visibleTx, key = { it.id }) { tx ->
                val type = TxType.safeFrom(tx.txType)
                val accent = when (type) {
                    TxType.INCOME -> SageGreen
                    TxType.EXPENSE -> RoseTerracotta
                    TxType.SAVING -> WarmCaramel
                }
                PlannerCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.title, style = MaterialTheme.typography.titleMedium)
                            Text("${tx.category} • ${tx.date} • ${type.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = (if (type == TxType.EXPENSE) "-" else "+") + String.format(Locale.US, "$%.2f", tx.amount),
                            style = MaterialTheme.typography.titleMedium,
                            color = accent
                        )
                        ItemActionButtons(
                            onEdit = { editingTx = tx; showDialog = true },
                            onDelete = { deletingId = tx.id }
                        )
                    }
                }
            }
        }
    }

    if (showDialog && editingTx != null) {
        TransactionEditorDialog(
            initial = editingTx!!,
            onDismiss = { showDialog = false },
            onSave = { tx -> vm.saveTransaction(tx) { showDialog = false } }
        )
    }

    deletingId?.let { id ->
        ConfirmDeleteDialog(
            title = "¿Eliminar movimiento?",
            onConfirm = { vm.deleteTransaction(id); deletingId = null },
            onDismiss = { deletingId = null }
        )
    }
}

@Composable
private fun FinancePill(label: String, amount: Double, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(String.format(Locale.US, "$%.2f", amount), style = MaterialTheme.typography.titleSmall, color = color, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TransactionEditorDialog(
    initial: FinanceTransaction,
    onDismiss: () -> Unit,
    onSave: (FinanceTransaction) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var amountText by remember { mutableStateOf(if (initial.amount > 0) initial.amount.toString() else "") }
    var txType by remember { mutableStateOf(TxType.safeFrom(initial.txType)) }
    var category by remember { mutableStateOf(initial.category) }
    var date by remember { mutableStateOf(initial.date.ifBlank { DateUtils.todayKey() }) }
    var notes by remember { mutableStateOf(initial.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Nuevo movimiento" else "Editar movimiento") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TxType.entries.forEach { t ->
                        FilterChip(selected = txType == t, onClick = { txType = t }, label = { Text(t.label) })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Concepto") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Monto") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Fecha") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Categoría") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notas") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            val amt = amountText.toDoubleOrNull()
            Button(
                enabled = title.isNotBlank() && amt != null && amt >= 0 && date.length == 10,
                onClick = {
                    onSave(
                        initial.copy(
                            title = title,
                            amount = amt ?: 0.0,
                            txType = txType.name,
                            category = category,
                            date = date,
                            notes = notes.ifBlank { null }
                        )
                    )
                }
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

// --- 12. BUDGET PLANNER ---
@Composable
fun BudgetPlannerScreen(vm: PlannerViewModel) {
    val budgets by vm.budgets.collectAsStateWithLifecycle()
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    var monthKey by remember { mutableStateOf(DateUtils.currentMonthKey()) }
    var editingBudget by remember { mutableStateOf<BudgetCategory?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var deletingId by remember { mutableStateOf<String?>(null) }

    val monthBudgets = budgets.filter { it.monthKey == monthKey }
    val monthExpenses = transactions.filter { it.txType == TxType.EXPENSE.name && it.date.startsWith(monthKey) }
    val monthSavings = transactions.filter { it.txType == TxType.SAVING.name && it.date.startsWith(monthKey) }.sumOf { it.amount }

    val totalLimit = monthBudgets.sumOf { it.limitAmount }
    val totalSpent = monthExpenses.sumOf { it.amount }
    val totalSavingsGoal = monthBudgets.sumOf { it.savingsGoal }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeaderCard(
                title = "Budget Planner",
                subtitle = "Límites por categoría vs. gastos reales y metas de ahorro",
                icon = Icons.Outlined.Savings,
                actionLabel = "Nuevo límite",
                onActionClick = { editingBudget = BudgetCategory(monthKey = monthKey); showDialog = true },
                actionTestTag = "add_budget_button"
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
            PlannerCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ) {
                Text("Comparación del mes", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    String.format(Locale.US, "Gastado: $%.2f / Presupuesto: $%.2f", totalSpent, totalLimit),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(6.dp))
                val ratio = if (totalLimit > 0) (totalSpent / totalLimit).toFloat().coerceIn(0f, 1f) else 0f
                LinearProgressIndicator(
                    progress = { ratio },
                    color = if (totalSpent > totalLimit && totalLimit > 0) RoseTerracotta else DustyRose,
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    String.format(Locale.US, "Meta de ahorro del mes: $%.2f • Ahorrado: $%.2f", totalSavingsGoal, monthSavings),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (monthBudgets.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.Savings,
                    title = "Configura tu presupuesto mensual",
                    description = "Asigna un límite a cada categoría (Alimentación, Hogar, Ocio...) y compáralo automáticamente con tus gastos.",
                    actionLabel = "Crear presupuesto",
                    onActionClick = { editingBudget = BudgetCategory(monthKey = monthKey); showDialog = true }
                )
            }
        } else {
            items(monthBudgets, key = { it.id }) { budget ->
                val spentInCat = monthExpenses
                    .filter { it.category.equals(budget.category, ignoreCase = true) }
                    .sumOf { it.amount }
                val pct = if (budget.limitAmount > 0) (spentInCat / budget.limitAmount).toFloat().coerceIn(0f, 1f) else 0f
                val overBudget = budget.limitAmount > 0 && spentInCat > budget.limitAmount

                PlannerCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(budget.category, style = MaterialTheme.typography.titleMedium)
                            Text(
                                String.format(Locale.US, "Real: $%.2f • Límite: $%.2f", spentInCat, budget.limitAmount),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (overBudget) RoseTerracotta else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (budget.savingsGoal > 0) {
                            PillTag(String.format(Locale.US, "Ahorro: $%.0f", budget.savingsGoal))
                        }
                        ItemActionButtons(
                            onEdit = { editingBudget = budget; showDialog = true },
                            onDelete = { deletingId = budget.id }
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { pct },
                        color = if (overBudget) RoseTerracotta else SageGreen,
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50))
                    )
                }
            }
        }
    }

    if (showDialog && editingBudget != null) {
        BudgetEditorDialog(
            initial = editingBudget!!,
            onDismiss = { showDialog = false },
            onSave = { b -> vm.saveBudget(b) { showDialog = false } }
        )
    }

    deletingId?.let { id ->
        ConfirmDeleteDialog(
            title = "¿Eliminar categoría de presupuesto?",
            onConfirm = { vm.deleteBudget(id); deletingId = null },
            onDismiss = { deletingId = null }
        )
    }
}

@Composable
private fun BudgetEditorDialog(
    initial: BudgetCategory,
    onDismiss: () -> Unit,
    onSave: (BudgetCategory) -> Unit
) {
    var category by remember { mutableStateOf(initial.category) }
    var limitText by remember { mutableStateOf(if (initial.limitAmount > 0) initial.limitAmount.toString() else "") }
    var savingsText by remember { mutableStateOf(if (initial.savingsGoal > 0) initial.savingsGoal.toString() else "0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Nuevo presupuesto" else "Editar presupuesto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Categoría") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it },
                    label = { Text("Límite mensual ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = savingsText,
                    onValueChange = { savingsText = it },
                    label = { Text("Meta de ahorro ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val lim = limitText.toDoubleOrNull()
            val sav = savingsText.toDoubleOrNull() ?: 0.0
            Button(
                enabled = category.isNotBlank() && lim != null && lim >= 0,
                onClick = { onSave(initial.copy(category = category, limitAmount = lim ?: 0.0, savingsGoal = sav)) }
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
