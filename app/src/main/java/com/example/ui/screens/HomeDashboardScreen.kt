package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.domain.BudgetAlertLevel
import com.example.domain.FinancialEngine
import com.example.domain.LocalizationManager
import com.example.ui.DashboardPeriodMode
import com.example.ui.MainTab
import com.example.ui.MoneyFlowViewModel
import com.example.ui.SubScreen
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.ChartSlice
import com.example.ui.components.IncomeVsExpenseBarChart
import com.example.ui.components.MoneyFlowLogoBadge
import com.example.ui.components.WeeklyBarChart
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HomeDashboardScreen(
    prefs: UserPreferencesEntity,
    accounts: List<AccountEntity>,
    transactions: List<TransactionEntity>,
    budgets: List<BudgetEntity>,
    savingsGoals: List<SavingsGoalEntity>,
    bills: List<BillEntity>,
    periodMode: DashboardPeriodMode,
    periodBounds: Pair<Long, Long>,
    onChangePeriodMode: (DashboardPeriodMode) -> Unit,
    onToggleHideBalance: () -> Unit,
    onRefreshDashboard: () -> Unit,
    onOpenAddTransaction: () -> Unit,
    onOpenEditTransaction: (TransactionEntity) -> Unit,
    onNavigateTab: (MainTab) -> Unit,
    onOpenSubScreen: (SubScreen) -> Unit
) {
    val activeCurrencies = remember(accounts, prefs.baseCurrency) {
        val list = accounts.filter { !it.isArchived }.map { it.currency }.distinct().toMutableList()
        if (!list.contains(prefs.baseCurrency)) {
            list.add(0, prefs.baseCurrency)
        }
        list
    }
    var selectedCurrency by remember(prefs.baseCurrency) { mutableStateOf(prefs.baseCurrency) }

    val (prevStart, prevEnd) = remember { MoneyFlowViewModel.getPreviousMonthBounds() }
    val overview = remember(selectedCurrency, accounts, transactions, periodBounds) {
        FinancialEngine.calculateCurrencyOverview(
            currency = selectedCurrency,
            accounts = accounts,
            transactions = transactions,
            currentPeriodStart = periodBounds.first,
            currentPeriodEnd = periodBounds.second,
            previousPeriodStart = prevStart,
            previousPeriodEnd = prevEnd
        )
    }

    val periodTransactions = remember(transactions, selectedCurrency, periodBounds) {
        transactions.filter {
            it.currency.equals(selectedCurrency, ignoreCase = true) &&
                it.timestamp in periodBounds.first..periodBounds.second
        }
    }

    val categorySlices = remember(periodTransactions, selectedCurrency, prefs.hideBalance) {
        periodTransactions
            .filter { it.type == "EXPENSE" && !it.isGoalTransfer }
            .groupBy { it.categoryName }
            .map { (catName, list) ->
                val sum = list.sumOf { it.amountMinor }
                ChartSlice(
                    label = catName,
                    valueMinor = sum,
                    formattedValue = FinancialEngine.formatMinor(sum, selectedCurrency, prefs.hideBalance),
                    color = ExpenseRed
                )
            }
            .sortedByDescending { it.valueMinor }
    }

    val weeklyBars = remember(periodTransactions) {
        val cal = Calendar.getInstance()
        val buckets = linkedMapOf(
            "W1" to 0L,
            "W2" to 0L,
            "W3" to 0L,
            "W4" to 0L
        )
        periodTransactions.filter { it.type == "EXPENSE" && !it.isGoalTransfer }.forEach { tx ->
            cal.timeInMillis = tx.timestamp
            val day = cal.get(Calendar.DAY_OF_MONTH)
            val key = when {
                day <= 7 -> "W1"
                day <= 14 -> "W2"
                day <= 21 -> "W3"
                else -> "W4"
            }
            buckets[key] = (buckets[key] ?: 0L) + tx.amountMinor
        }
        buckets.entries.map { it.key to it.value }
    }

    val budgetSummaries = remember(budgets, transactions, selectedCurrency) {
        budgets
            .filter { !it.isPaused && it.currency.equals(selectedCurrency, ignoreCase = true) }
            .map { FinancialEngine.calculateBudgetProgress(it, transactions) }
    }

    val upcomingBills = remember(bills) {
        bills.filter { !it.isPaid }.sortedBy { it.dueDate }.take(4)
    }

    val dateFormatter = remember { SimpleDateFormat("MMM d, yyyy", Locale.US) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MoneyFlowLogoBadge(size = 40.dp)
                    Column {
                        Text(
                            text = "MoneyFlow",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = LocalizationManager.translate("tagline", prefs.languageCode),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = { onOpenSubScreen(SubScreen.GOOGLE_LOGIN) },
                        modifier = Modifier.testTag("dashboard_google_login_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = "Google Login, Privacy & Terms",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = { onOpenSubScreen(SubScreen.GLOBAL_SEARCH) },
                        modifier = Modifier.testTag("dashboard_search_button")
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Global Search")
                    }
                    IconButton(
                        onClick = onToggleHideBalance,
                        modifier = Modifier.testTag("dashboard_hide_balance_button")
                    ) {
                        Icon(
                            imageVector = if (prefs.hideBalance) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "Hide or show balance"
                        )
                    }
                    IconButton(
                        onClick = onRefreshDashboard,
                        modifier = Modifier.testTag("dashboard_refresh_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh dashboard")
                    }
                }
            }
        }

        // Period Selector & Multi-Currency Balance Pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = periodMode == DashboardPeriodMode.CURRENT_MONTH,
                        onClick = { onChangePeriodMode(DashboardPeriodMode.CURRENT_MONTH) },
                        label = { Text("This Month") },
                        modifier = Modifier.testTag("period_current_month")
                    )
                    FilterChip(
                        selected = periodMode == DashboardPeriodMode.PREVIOUS_MONTH,
                        onClick = { onChangePeriodMode(DashboardPeriodMode.PREVIOUS_MONTH) },
                        label = { Text("Last Month") },
                        modifier = Modifier.testTag("period_previous_month")
                    )
                    FilterChip(
                        selected = periodMode == DashboardPeriodMode.CUSTOM_RANGE,
                        onClick = { onChangePeriodMode(DashboardPeriodMode.CUSTOM_RANGE) },
                        label = { Text("30-Day View") },
                        modifier = Modifier.testTag("period_custom_range")
                    )
                }
            }
            if (activeCurrencies.size > 1) {
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(activeCurrencies) { curr ->
                        AssistChip(
                            onClick = { selectedCurrency = curr },
                            label = { Text("$curr Balance") },
                            leadingIcon = {
                                if (selectedCurrency == curr) {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        )
                    }
                }
            }
        }

        // Main Hero Financial Overview Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(NavySlate900, NavySlate800)
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${LocalizationManager.translate("total_balance", prefs.languageCode)} ($selectedCurrency)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Slate400
                                )
                                Text(
                                    text = FinancialEngine.formatMinor(
                                        overview.totalBalanceMinor,
                                        selectedCurrency,
                                        prefs.hideBalance
                                    ),
                                    style = MaterialTheme.typography.displayMedium,
                                    color = if (overview.totalBalanceMinor >= 0L) Color.White else Color(0xFFF87171)
                                )
                            }
                            Surface(
                                color = EmeraldContainerDark,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "Available: ${
                                        FinancialEngine.formatMinor(
                                            overview.availableMoneyMinor,
                                            selectedCurrency,
                                            prefs.hideBalance
                                        )
                                    }",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldLight,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = NavySlate700)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Period Income", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                Text(
                                    text = FinancialEngine.formatMinor(
                                        overview.currentMonthIncomeMinor,
                                        selectedCurrency,
                                        prefs.hideBalance,
                                        includeSign = true
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = IncomeGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column {
                                Text("Period Spending", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                Text(
                                    text = FinancialEngine.formatMinor(
                                        overview.currentMonthExpenseMinor,
                                        selectedCurrency,
                                        prefs.hideBalance
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color(0xFFF87171),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Monthly Savings", style = MaterialTheme.typography.labelSmall, color = Slate400)
                                Text(
                                    text = FinancialEngine.formatMinor(
                                        overview.monthlySavingsMinor,
                                        selectedCurrency,
                                        prefs.hideBalance
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (overview.monthlySavingsMinor >= 0L) EmeraldLight else Color(0xFFF87171),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Previous month comparison & savings rate pill
                        val diffMinor = overview.currentMonthExpenseMinor - overview.previousMonthExpenseMinor
                        val comparisonText = when {
                            overview.previousMonthExpenseMinor == 0L -> "No previous month expenses recorded"
                            diffMinor > 0L -> "Spending up ${FinancialEngine.formatMinor(diffMinor, selectedCurrency, prefs.hideBalance)} vs last month"
                            diffMinor < 0L -> "Saved ${FinancialEngine.formatMinor(kotlin.math.abs(diffMinor), selectedCurrency, prefs.hideBalance)} vs last month"
                            else -> "Spending matches previous month"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = comparisonText,
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate200
                            )
                            Text(
                                text = "Savings Rate: ${overview.savingsRatePercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = ProGoldLight
                            )
                        }
                    }
                }
            }
        }

        // Quick Action Shortcuts to Key Modules
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val quickLinks = listOf(
                    Triple("Accounts", Icons.Default.AccountBalance, SubScreen.ACCOUNTS),
                    Triple("Savings Goals", Icons.Default.Savings, SubScreen.SAVINGS_GOALS),
                    Triple("Bills", Icons.Default.ReceiptLong, SubScreen.BILLS),
                    Triple("Debts & Loans", Icons.Default.Handshake, SubScreen.DEBT_MANAGER),
                    Triple("Credit Cards", Icons.Default.CreditCard, SubScreen.CREDIT_CARDS),
                    Triple("Net Worth", Icons.Default.Assessment, SubScreen.NET_WORTH),
                    Triple("Calculators", Icons.Default.Calculate, SubScreen.CALCULATORS),
                    Triple("Subscriptions", Icons.Default.Autorenew, SubScreen.SUBSCRIPTIONS)
                )
                items(quickLinks) { (label, icon, sub) ->
                    ElevatedCard(
                        onClick = { onOpenSubScreen(sub) },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Text(label, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Empty State for Brand-New Users (No Hardcoded Fake Figures)
        if (transactions.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = LocalizationManager.translate("empty_dashboard_title", prefs.languageCode),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = LocalizationManager.translate("empty_dashboard_subtitle", prefs.languageCode),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onOpenAddTransaction,
                            modifier = Modifier.testTag("empty_state_add_transaction_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(LocalizationManager.translate("add_first_transaction", prefs.languageCode))
                        }
                    }
                }
            }
        }

        // Financial Charts Section (Income vs Expenses, Category Spending Donut, Weekly Expenses)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Income vs. Expenses ($selectedCurrency)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IncomeVsExpenseBarChart(
                        incomeMinor = overview.currentMonthIncomeMinor,
                        expenseMinor = overview.currentMonthExpenseMinor,
                        incomeLabel = FinancialEngine.formatMinor(
                            overview.currentMonthIncomeMinor,
                            selectedCurrency,
                            prefs.hideBalance
                        ),
                        expenseLabel = FinancialEngine.formatMinor(
                            overview.currentMonthExpenseMinor,
                            selectedCurrency,
                            prefs.hideBalance
                        )
                    )
                    HorizontalDivider()
                    Text(
                        text = "Category Spending Breakdown",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    CategoryDonutChart(slices = categorySlices)
                    HorizontalDivider()
                    Text(
                        text = "Weekly Expenses Trend",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    WeeklyBarChart(bars = weeklyBars)
                }
            }
        }

        // Financial Insights & Spending Alerts Widget (100% Calculated from Real Stored Data)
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Insights, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Calculated Financial Insights & Alerts",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    val topCategory = categorySlices.firstOrNull()
                    if (topCategory != null) {
                        Text(
                            text = "• Top Expense Category: ${topCategory.label} (${topCategory.formattedValue}).",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        Text(
                            text = "• No expenses logged in the selected period yet.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    Text(
                        text = "• Net Cash Flow: ${
                            FinancialEngine.formatMinor(
                                overview.monthlySavingsMinor,
                                selectedCurrency,
                                prefs.hideBalance,
                                includeSign = true
                            )
                        } (${overview.savingsRatePercent}% savings rate).",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    val warningBudgets = budgetSummaries.filter { it.alertLevel != BudgetAlertLevel.NORMAL }
                    if (warningBudgets.isNotEmpty()) {
                        warningBudgets.forEach { b ->
                            Text(
                                text = "⚠ Budget Alert: '${b.budget.name}' is at ${b.percentageUsed}% (${
                                    FinancialEngine.formatMinor(b.spentMinor, b.budget.currency, prefs.hideBalance)
                                } / ${FinancialEngine.formatMinor(b.budget.limitMinor, b.budget.currency, prefs.hideBalance)}).",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (b.alertLevel == BudgetAlertLevel.EXCEEDED) ExpenseRed else WarningAmber,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Budget Progress Widget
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Budget Progress", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        TextButton(onClick = { onNavigateTab(MainTab.BUDGETS) }) {
                            Text("Manage Budgets")
                        }
                    }
                    if (budgetSummaries.isEmpty()) {
                        Text(
                            "No active budgets for $selectedCurrency. Tap 'Manage Budgets' to set spending limits.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        budgetSummaries.take(3).forEach { summary ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(summary.budget.name, style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        "${summary.percentageUsed}% (${
                                            FinancialEngine.formatMinor(summary.spentMinor, summary.budget.currency, prefs.hideBalance)
                                        } / ${
                                            FinancialEngine.formatMinor(summary.budget.limitMinor, summary.budget.currency, prefs.hideBalance)
                                        })",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (summary.percentageUsed / 100f).coerceIn(0f, 1f) },
                                    color = when (summary.alertLevel) {
                                        BudgetAlertLevel.EXCEEDED, BudgetAlertLevel.REACHED_90 -> ExpenseRed
                                        BudgetAlertLevel.REACHED_75, BudgetAlertLevel.REACHED_50 -> WarningAmber
                                        BudgetAlertLevel.NORMAL -> EmeraldPrimary
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                            }
                        }
                    }
                }
            }
        }

        // Savings Goals Progress Widget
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Savings Goals", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        TextButton(onClick = { onOpenSubScreen(SubScreen.SAVINGS_GOALS) }) {
                            Text("View Goals")
                        }
                    }
                    if (savingsGoals.isEmpty()) {
                        Text(
                            "No savings goals created yet. Track goals like Emergency Fund, Travel, or Car.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        savingsGoals.take(3).forEach { goal ->
                            val pct = if (goal.targetAmountMinor > 0L) {
                                ((goal.currentSavedMinor.toDouble() / goal.targetAmountMinor.toDouble()) * 100.0).toInt().coerceIn(0, 100)
                            } else 0
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(goal.name, style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        "$pct% • ${
                                            FinancialEngine.formatMinor(goal.currentSavedMinor, goal.currency, prefs.hideBalance)
                                        } / ${
                                            FinancialEngine.formatMinor(goal.targetAmountMinor, goal.currency, prefs.hideBalance)
                                        }",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { pct / 100f },
                                    color = EmeraldPrimary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                            }
                        }
                    }
                }
            }
        }

        // Upcoming Bills Widget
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Upcoming Bills", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        TextButton(onClick = { onOpenSubScreen(SubScreen.BILLS) }) {
                            Text("Manage Bills")
                        }
                    }
                    if (upcomingBills.isEmpty()) {
                        Text(
                            "No unpaid bills due. Schedule electricity, internet, rent, or credit card reminders.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        upcomingBills.forEach { bill ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(bill.title, style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        "Due ${dateFormatter.format(Date(bill.dueDate))} • ${bill.category}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = FinancialEngine.formatMinor(bill.amountMinor, bill.currency, prefs.hideBalance),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ExpenseRed
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent Transactions Widget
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recent Transactions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        TextButton(onClick = { onNavigateTab(MainTab.TRANSACTIONS) }) {
                            Text("See All")
                        }
                    }
                    if (transactions.isEmpty()) {
                        Text(
                            "No transactions recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        transactions.take(5).forEach { tx ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenEditTransaction(tx) }
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when (tx.type) {
                                                    "INCOME" -> IncomeGreenSoft
                                                    "TRANSFER" -> TransferBlueSoft
                                                    else -> ExpenseRedSoft
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = when (tx.type) {
                                                "INCOME" -> Icons.Default.ArrowDownward
                                                "TRANSFER" -> Icons.Default.SwapHoriz
                                                else -> Icons.Default.ArrowUpward
                                            },
                                            contentDescription = null,
                                            tint = when (tx.type) {
                                                "INCOME" -> IncomeGreen
                                                "TRANSFER" -> TransferBlue
                                                else -> ExpenseRed
                                            },
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column {
                                        Text(tx.description, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "${tx.categoryName} • ${tx.accountName} • ${dateFormatter.format(Date(tx.timestamp))}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = FinancialEngine.formatMinor(
                                        if (tx.type == "EXPENSE") -tx.amountMinor else tx.amountMinor,
                                        tx.currency,
                                        prefs.hideBalance,
                                        includeSign = tx.type == "INCOME"
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = when (tx.type) {
                                        "INCOME" -> IncomeGreen
                                        "TRANSFER" -> TransferBlue
                                        else -> ExpenseRed
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
