package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.domain.BudgetAlertLevel
import com.example.domain.FinancialEngine
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.ChartSlice
import com.example.ui.components.IncomeVsExpenseBarChart
import com.example.ui.components.WeeklyBarChart
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun BudgetsScreen(
    prefs: UserPreferencesEntity,
    budgets: List<BudgetEntity>,
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    onSaveBudget: (
        id: Long,
        name: String,
        limitInput: String,
        currency: String,
        periodType: String,
        categoryName: String?,
        startDate: Long,
        endDate: Long,
        isPaused: Boolean
    ) -> Unit,
    onDuplicateBudget: (BudgetEntity) -> Unit,
    onTogglePauseBudget: (BudgetEntity) -> Unit,
    onDeleteBudget: (BudgetEntity) -> Unit
) {
    var showBudgetDialog by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<BudgetEntity?>(null) }
    var showHistorical by remember { mutableStateOf(false) }

    val now = System.currentTimeMillis()
    val displayedBudgets = remember(budgets, showHistorical) {
        if (showHistorical) {
            budgets
        } else {
            budgets.filter { it.endDate >= now - 7L * 24L * 60L * 60L * 1000L }
        }
    }

    val summaries = remember(displayedBudgets, transactions) {
        displayedBudgets.map { FinancialEngine.calculateBudgetProgress(it, transactions) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Budgets", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Monthly, weekly, yearly & category limits with 50/75/90/100% alerts",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = {
                    editingBudget = null
                    showBudgetDialog = true
                },
                modifier = Modifier.testTag("add_budget_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("New Budget")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !showHistorical,
                onClick = { showHistorical = false },
                label = { Text("Active Budgets") }
            )
            FilterChip(
                selected = showHistorical,
                onClick = { showHistorical = true },
                label = { Text("Include Historical") }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (summaries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.PieChart, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("No budgets configured yet", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Create budgets for Food, Shopping, Transport, Fuel, Entertainment, or Household.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = {
                        editingBudget = null
                        showBudgetDialog = true
                    }) {
                        Text("Create Your First Budget")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(summaries, key = { it.budget.id }) { summary ->
                    val b = summary.budget
                    val statusColor = when (summary.alertLevel) {
                        BudgetAlertLevel.EXCEEDED -> ExpenseRed
                        BudgetAlertLevel.REACHED_90 -> ExpenseRed
                        BudgetAlertLevel.REACHED_75, BudgetAlertLevel.REACHED_50 -> WarningAmber
                        BudgetAlertLevel.NORMAL -> EmeraldPrimary
                    }

                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(b.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        if (b.isPaused) {
                                            Surface(
                                                color = WarningAmberSoft,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    "PAUSED",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ProGold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        "${b.periodType} • ${b.categoryName ?: "All Expense Categories"} • ${summary.daysRemaining} days left",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${summary.percentageUsed}%",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor
                                )
                            }

                            LinearProgressIndicator(
                                progress = { (summary.percentageUsed / 100f).coerceIn(0f, 1f) },
                                color = statusColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Spent", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        FinancialEngine.formatMinor(summary.spentMinor, b.currency, prefs.hideBalance),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Column {
                                    Text("Limit", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        FinancialEngine.formatMinor(b.limitMinor, b.currency, prefs.hideBalance),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Remaining", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        FinancialEngine.formatMinor(summary.remainingMinor, b.currency, prefs.hideBalance),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (summary.remainingMinor >= 0L) IncomeGreen else ExpenseRed
                                    )
                                }
                            }

                            if (summary.alertLevel != BudgetAlertLevel.NORMAL) {
                                val warningMessage = when (summary.alertLevel) {
                                    BudgetAlertLevel.EXCEEDED -> "Alert: Budget limit exceeded!"
                                    BudgetAlertLevel.REACHED_90 -> "Warning: Budget has reached 90% capacity."
                                    BudgetAlertLevel.REACHED_75 -> "Notice: Budget has reached 75% capacity."
                                    BudgetAlertLevel.REACHED_50 -> "Milestone: Budget has reached 50% capacity."
                                    else -> ""
                                }
                                Text(
                                    text = warningMessage,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = statusColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { onTogglePauseBudget(b) }) {
                                    Text(if (b.isPaused) "Resume" else "Pause")
                                }
                                TextButton(onClick = { onDuplicateBudget(b) }) {
                                    Text("Duplicate")
                                }
                                TextButton(onClick = {
                                    editingBudget = b
                                    showBudgetDialog = true
                                }) {
                                    Text("Edit")
                                }
                                TextButton(onClick = { onDeleteBudget(b) }) {
                                    Text("Delete", color = ExpenseRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBudgetDialog) {
        val init = editingBudget
        var name by remember { mutableStateOf(init?.name ?: "") }
        var limitInput by remember {
            mutableStateOf(
                if (init != null) {
                    String.format(Locale.US, "%.2f", FinancialEngine.minorToMajorDouble(init.limitMinor, init.currency))
                } else ""
            )
        }
        var periodType by remember { mutableStateOf(init?.periodType ?: "MONTHLY") }
        var selectedCategory by remember { mutableStateOf<String?>(init?.categoryName) }
        var durationDays by remember { mutableStateOf("30") }

        val expenseCats = remember(categories) {
            categories.filter { it.type == "EXPENSE" }
        }

        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = { Text(if (init == null) "Create Budget" else "Edit Budget") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Budget Title") },
                            placeholder = { Text("e.g. Food Budget or Household Budget") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = limitInput,
                            onValueChange = { limitInput = it },
                            label = { Text("Budget Limit (${prefs.baseCurrency})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Text("Period Type", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("WEEKLY", "MONTHLY", "YEARLY", "CUSTOM")) { p ->
                                FilterChip(
                                    selected = periodType == p,
                                    onClick = {
                                        periodType = p
                                        durationDays = when (p) {
                                            "WEEKLY" -> "7"
                                            "YEARLY" -> "365"
                                            else -> "30"
                                        }
                                    },
                                    label = { Text(p) }
                                )
                            }
                        }
                    }
                    if (periodType == "CUSTOM") {
                        item {
                            OutlinedTextField(
                                value = durationDays,
                                onValueChange = { durationDays = it },
                                label = { Text("Custom Duration (Days)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    item {
                        Text("Category Filter (Optional)", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedCategory == null,
                                    onClick = { selectedCategory = null },
                                    label = { Text("All Expenses") }
                                )
                            }
                            items(expenseCats) { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat.name,
                                    onClick = {
                                        selectedCategory = cat.name
                                        if (name.isBlank()) name = "${cat.name} Budget"
                                    },
                                    label = { Text(cat.name) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val days = durationDays.toLongOrNull()?.coerceAtLeast(1L) ?: 30L
                    val start = init?.startDate ?: (System.currentTimeMillis() - 24L * 60L * 60L * 1000L)
                    val end = start + days * 24L * 60L * 60L * 1000L
                    onSaveBudget(
                        init?.id ?: 0L,
                        name.ifBlank { "${selectedCategory ?: "Overall"} Budget" },
                        limitInput,
                        init?.currency ?: prefs.baseCurrency,
                        periodType,
                        selectedCategory,
                        start,
                        end,
                        init?.isPaused ?: false
                    )
                    showBudgetDialog = false
                }) {
                    Text("Save Budget")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun StatisticsAndReportsScreen(
    prefs: UserPreferencesEntity,
    accounts: List<AccountEntity>,
    transactions: List<TransactionEntity>,
    budgets: List<BudgetEntity>,
    debts: List<DebtEntity>,
    onOpenExportScreen: () -> Unit
) {
    var reportPeriod by remember { mutableStateOf("MONTHLY") } // DAILY, WEEKLY, MONTHLY, ANNUAL
    var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }
    var selectedAccountFilter by remember { mutableStateOf<Long?>(null) }

    val now = System.currentTimeMillis()
    val periodMillis = when (reportPeriod) {
        "DAILY" -> 24L * 60L * 60L * 1000L
        "WEEKLY" -> 7L * 24L * 60L * 60L * 1000L
        "ANNUAL" -> 365L * 24L * 60L * 60L * 1000L
        else -> 30L * 24L * 60L * 60L * 1000L
    }

    val filteredTxs = remember(transactions, prefs.baseCurrency, reportPeriod, selectedCategoryFilter, selectedAccountFilter) {
        transactions.filter { tx ->
            tx.currency.equals(prefs.baseCurrency, ignoreCase = true) &&
                !tx.isGoalTransfer &&
                (now - tx.timestamp) <= periodMillis &&
                (selectedCategoryFilter == null || tx.categoryName.equals(selectedCategoryFilter, ignoreCase = true)) &&
                (selectedAccountFilter == null || tx.accountId == selectedAccountFilter)
        }
    }

    val totalIncome = remember(filteredTxs) {
        filteredTxs.filter { it.type == "INCOME" }.sumOf { it.amountMinor }
    }
    val totalExpense = remember(filteredTxs) {
        filteredTxs.filter { it.type == "EXPENSE" }.sumOf { it.amountMinor }
    }
    val netCashFlow = totalIncome - totalExpense
    val savingsRate = FinancialEngine.calculateSavingsRatePercent(netCashFlow, totalIncome)

    val categorySlices = remember(filteredTxs, prefs.baseCurrency, prefs.hideBalance) {
        filteredTxs
            .filter { it.type == "EXPENSE" }
            .groupBy { it.categoryName }
            .map { (cat, list) ->
                val sum = list.sumOf { it.amountMinor }
                ChartSlice(
                    label = cat,
                    valueMinor = sum,
                    formattedValue = FinancialEngine.formatMinor(sum, prefs.baseCurrency, prefs.hideBalance),
                    color = ExpenseRed
                )
            }
            .sortedByDescending { it.valueMinor }
    }

    val monthlyComparisonBars = remember(transactions, prefs.baseCurrency) {
        val cal = Calendar.getInstance()
        val monthFormat = SimpleDateFormat("MMM", Locale.US)
        val result = mutableListOf<Pair<String, Long>>()
        for (i in 5 downTo 0) {
            val c = Calendar.getInstance()
            c.add(Calendar.MONTH, -i)
            val m = c.get(Calendar.MONTH)
            val y = c.get(Calendar.YEAR)
            val label = monthFormat.format(c.time)
            val monthSpend = transactions.filter { tx ->
                tx.type == "EXPENSE" &&
                    !tx.isGoalTransfer &&
                    tx.currency.equals(prefs.baseCurrency, ignoreCase = true) &&
                    run {
                        cal.timeInMillis = tx.timestamp
                        cal.get(Calendar.MONTH) == m && cal.get(Calendar.YEAR) == y
                    }
            }.sumOf { it.amountMinor }
            result.add(label to monthSpend)
        }
        result
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Statistics & Financial Reports", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Real-time analytics from your actual transactions (${prefs.baseCurrency})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onOpenExportScreen,
                    modifier = Modifier.testTag("export_reports_button")
                ) {
                    Icon(Icons.Default.IosShare, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export")
                }
            }
        }

        // Period Range Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "DAILY" to "Daily (24h)",
                    "WEEKLY" to "Weekly (7d)",
                    "MONTHLY" to "Monthly (30d)",
                    "ANNUAL" to "Annual (365d)"
                ).forEach { (code, label) ->
                    item {
                        FilterChip(
                            selected = reportPeriod == code,
                            onClick = { reportPeriod = code },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        // Account Filter Row
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedAccountFilter == null,
                        onClick = { selectedAccountFilter = null },
                        label = { Text("All Accounts") }
                    )
                }
                items(accounts.filter { !it.isArchived }) { acc ->
                    FilterChip(
                        selected = selectedAccountFilter == acc.id,
                        onClick = {
                            selectedAccountFilter = if (selectedAccountFilter == acc.id) null else acc.id
                        },
                        label = { Text(acc.name) }
                    )
                }
            }
        }

        // Cash Flow, Income, Expense & Savings Report Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Cash Flow & Savings Report ($reportPeriod)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IncomeVsExpenseBarChart(
                        incomeMinor = totalIncome,
                        expenseMinor = totalExpense,
                        incomeLabel = FinancialEngine.formatMinor(totalIncome, prefs.baseCurrency, prefs.hideBalance),
                        expenseLabel = FinancialEngine.formatMinor(totalExpense, prefs.baseCurrency, prefs.hideBalance)
                    )
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Net Cash Flow", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                FinancialEngine.formatMinor(netCashFlow, prefs.baseCurrency, prefs.hideBalance, includeSign = true),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (netCashFlow >= 0L) IncomeGreen else ExpenseRed
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Savings Rate", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "$savingsRate%",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Category Report & Donut Chart
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Category Spending Donut Report", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    CategoryDonutChart(slices = categorySlices)
                }
            }
        }

        // 6-Month Comparison Bar Chart
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("6-Month Expense Comparison", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    WeeklyBarChart(bars = monthlyComparisonBars)
                }
            }
        }

        // Account Report & Debt Report Summary
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Account & Debt Summary Report", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    accounts.filter { !it.isArchived }.forEach { acc ->
                        val bal = FinancialEngine.calculateAccountBalance(acc, transactions)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${acc.name} (${acc.type})", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                FinancialEngine.formatMinor(bal.currentBalanceMinor, acc.currency, prefs.hideBalance),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    HorizontalDivider()
                    val totalBorrowedRem = debts.filter { !it.isCompleted && it.type == "BORROWED" && it.currency == prefs.baseCurrency }
                        .sumOf { (it.principalMinor - it.paidOrReceivedMinor).coerceAtLeast(0L) }
                    val totalLentRem = debts.filter { !it.isCompleted && it.type == "LENT" && it.currency == prefs.baseCurrency }
                        .sumOf { (it.principalMinor - it.paidOrReceivedMinor).coerceAtLeast(0L) }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Active Borrowed Debt (${prefs.baseCurrency})", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            FinancialEngine.formatMinor(totalBorrowedRem, prefs.baseCurrency, prefs.hideBalance),
                            style = MaterialTheme.typography.labelLarge,
                            color = ExpenseRed
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Active Money Lent (${prefs.baseCurrency})", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            FinancialEngine.formatMinor(totalLentRem, prefs.baseCurrency, prefs.hideBalance),
                            style = MaterialTheme.typography.labelLarge,
                            color = IncomeGreen
                        )
                    }
                }
            }
        }
    }
}
