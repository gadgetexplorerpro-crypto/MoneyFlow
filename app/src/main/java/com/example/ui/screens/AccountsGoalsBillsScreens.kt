package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.domain.FinancialEngine
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AccountsManagerScreen(
    prefs: UserPreferencesEntity,
    accounts: List<AccountEntity>,
    transactions: List<TransactionEntity>,
    onBack: () -> Unit,
    onSaveAccount: (Long, String, String, String, String, Long, Boolean) -> Unit,
    onDeleteAccount: (AccountEntity) -> Unit,
    onOpenTransfer: () -> Unit
) {
    var showAccountDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<AccountEntity?>(null) }

    val accountTypes = listOf(
        "Cash",
        "Bank account",
        "Savings account",
        "Credit card",
        "Debit card",
        "Mobile wallet",
        "Digital wallet",
        "Other accounts"
    )

    val accountSummaries = remember(accounts, transactions) {
        accounts.map { FinancialEngine.calculateAccountBalance(it, transactions) }
    }

    val groupedByCurrency = remember(accountSummaries) {
        accountSummaries.filter { !it.account.isArchived }
            .groupBy { it.account.currency }
            .mapValues { (_, list) -> list.sumOf { it.currentBalanceMinor } }
    }

    Scaffold(
        topBar = {
            SubScreenTopBar(
                title = "Accounts Management",
                subtitle = "Separate multi-currency balances • Formula: Opening + Income - Expense ± Transfers",
                onBack = onBack,
                actions = {
                    TextButton(onClick = onOpenTransfer) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Transfer")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingAccount = null
                    showAccountDialog = true
                },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add Account") },
                modifier = Modifier.testTag("add_account_fab")
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Multi-Currency Separate Totals Header
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "Verified Balances by Currency (Never Mixed Without Conversion)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        groupedByCurrency.forEach { (curr, totalMinor) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("$curr Total:", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    FinancialEngine.formatMinor(totalMinor, curr, prefs.hideBalance),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            items(accountSummaries, key = { it.account.id }) { summary ->
                val acc = summary.account
                Card(
                    shape = RoundedCornerShape(16.dp),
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Color(acc.colorHex)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = if (acc.isArchived) "${acc.name} (Archived)" else acc.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${acc.type} • ${acc.currency}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = FinancialEngine.formatMinor(summary.currentBalanceMinor, acc.currency, prefs.hideBalance),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (summary.currentBalanceMinor >= 0L) EmeraldPrimary else ExpenseRed
                            )
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Opening: ${FinancialEngine.formatMinor(acc.openingBalanceMinor, acc.currency, prefs.hideBalance)}",
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                "+Inc: ${FinancialEngine.formatMinor(summary.incomeMinor, acc.currency, prefs.hideBalance)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = IncomeGreen
                            )
                            Text(
                                "-Exp: ${FinancialEngine.formatMinor(summary.expenseMinor, acc.currency, prefs.hideBalance)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ExpenseRed
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    onSaveAccount(
                                        acc.id,
                                        acc.name,
                                        acc.type,
                                        acc.currency,
                                        String.format(Locale.US, "%.2f", FinancialEngine.minorToMajorDouble(acc.openingBalanceMinor, acc.currency)),
                                        acc.colorHex,
                                        !acc.isArchived
                                    )
                                }
                            ) {
                                Text(if (acc.isArchived) "Unarchive" else "Archive")
                            }
                            TextButton(
                                onClick = {
                                    editingAccount = acc
                                    showAccountDialog = true
                                }
                            ) {
                                Text("Edit")
                            }
                            TextButton(onClick = { onDeleteAccount(acc) }) {
                                Text("Delete", color = ExpenseRed)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAccountDialog) {
        val init = editingAccount
        var name by remember { mutableStateOf(init?.name ?: "") }
        var selectedType by remember { mutableStateOf(init?.type ?: accountTypes.first()) }
        var selectedCurrency by remember { mutableStateOf(init?.currency ?: prefs.baseCurrency) }
        var openingInput by remember {
            mutableStateOf(
                if (init != null) {
                    String.format(Locale.US, "%.2f", FinancialEngine.minorToMajorDouble(init.openingBalanceMinor, init.currency))
                } else "0.00"
            )
        }
        var selectedColor by remember { mutableStateOf(init?.colorHex ?: AccountColors.first()) }

        AlertDialog(
            onDismissRequest = { showAccountDialog = false },
            title = { Text(if (init == null) "Add Financial Account" else "Edit Account") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Account Name") },
                            placeholder = { Text("e.g. Standard Chartered Bank or JazzCash") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Text("Account Type", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(accountTypes) { t ->
                                FilterChip(
                                    selected = selectedType == t,
                                    onClick = { selectedType = t },
                                    label = { Text(t) }
                                )
                            }
                        }
                    }
                    item {
                        Text("Currency", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(FinancialEngine.supportedCurrencies) { c ->
                                FilterChip(
                                    selected = selectedCurrency == c.code,
                                    onClick = { selectedCurrency = c.code },
                                    label = { Text("${c.code} (${c.symbol})") }
                                )
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = openingInput,
                            onValueChange = { openingInput = it },
                            label = { Text("Opening Balance ($selectedCurrency)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Text("Account Color", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(AccountColors) { hex ->
                                FilterChip(
                                    selected = selectedColor == hex,
                                    onClick = { selectedColor = hex },
                                    label = { Text(if (selectedColor == hex) "Selected" else "Color") },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(Color(hex))
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveAccount(
                        init?.id ?: 0L,
                        name.ifBlank { selectedType },
                        selectedType,
                        selectedCurrency,
                        openingInput,
                        selectedColor,
                        init?.isArchived ?: false
                    )
                    showAccountDialog = false
                }) {
                    Text("Save Account")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccountDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun SavingsGoalsScreen(
    prefs: UserPreferencesEntity,
    goals: List<SavingsGoalEntity>,
    contributions: List<SavingsContributionEntity>,
    onBack: () -> Unit,
    onSaveGoal: (Long, String, String, String, String, Long, String, Long) -> Unit,
    onContributeOrWithdraw: (SavingsGoalEntity, String, Boolean, String) -> Unit,
    onDeleteGoal: (SavingsGoalEntity) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var activeContributionGoal by remember { mutableStateOf<Pair<SavingsGoalEntity, Boolean>?>(null) } // Goal + isWithdrawal

    val presetGoalTemplates = listOf(
        "Buy a phone",
        "Buy a car",
        "Buy a house",
        "Education",
        "Travel",
        "Emergency fund",
        "Wedding",
        "Business investment",
        "Personal savings"
    )
    val dateFormatter = remember { SimpleDateFormat("MMM d, yyyy", Locale.US) }

    Scaffold(
        topBar = {
            SubScreenTopBar(
                title = "Savings Goals",
                subtitle = "Internal goal contributions are never counted as expenses",
                onBack = onBack
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingGoal = null
                    showCreateDialog = true
                },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New Goal") },
                modifier = Modifier.testTag("add_savings_goal_fab")
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (goals.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Savings, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(44.dp))
                            Text("Start Your First Savings Goal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Create goals for Emergency Fund, Buy a Phone, Car, House, Wedding, Travel, or Education.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(goals, key = { it.id }) { goal ->
                val pct = if (goal.targetAmountMinor > 0L) {
                    ((goal.currentSavedMinor.toDouble() / goal.targetAmountMinor.toDouble()) * 100.0).toInt().coerceIn(0, 100)
                } else 0
                val remainingMinor = (goal.targetAmountMinor - goal.currentSavedMinor).coerceAtLeast(0L)
                val goalHistory = contributions.filter { it.goalId == goal.id }.take(3)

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
                                    Text(goal.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    if (goal.isCompleted || pct >= 100) {
                                        Surface(
                                            color = EmeraldContainerLight,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                "🎉 COMPLETED",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EmeraldDark,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    "Target Date: ${dateFormatter.format(Date(goal.targetDate))}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (goal.description.isNotBlank()) {
                                    Text(goal.description, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Text(
                                "$pct%",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldPrimary
                            )
                        }

                        LinearProgressIndicator(
                            progress = { pct / 100f },
                            color = EmeraldPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Saved: ${FinancialEngine.formatMinor(goal.currentSavedMinor, goal.currency, prefs.hideBalance)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = IncomeGreen
                            )
                            Text(
                                "Remaining: ${FinancialEngine.formatMinor(remainingMinor, goal.currency, prefs.hideBalance)}",
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                "Target: ${FinancialEngine.formatMinor(goal.targetAmountMinor, goal.currency, prefs.hideBalance)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (goalHistory.isNotEmpty()) {
                            HorizontalDivider()
                            Text("Recent Goal Activity:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            goalHistory.forEach { entry ->
                                val sign = if (entry.isWithdrawal) "-" else "+"
                                Text(
                                    "$sign${FinancialEngine.formatMinor(entry.amountMinor, goal.currency, prefs.hideBalance)} • ${dateFormatter.format(Date(entry.timestamp))} ${entry.note}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalButton(
                                    onClick = { activeContributionGoal = goal to false }
                                ) {
                                    Text("+ Add Money")
                                }
                                OutlinedButton(
                                    onClick = { activeContributionGoal = goal to true }
                                ) {
                                    Text("Withdraw")
                                }
                            }
                            Row {
                                IconButton(onClick = {
                                    editingGoal = goal
                                    showCreateDialog = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit Goal")
                                }
                                IconButton(onClick = { onDeleteGoal(goal) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Goal", tint = ExpenseRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        val init = editingGoal
        var name by remember { mutableStateOf(init?.name ?: "") }
        var targetInput by remember {
            mutableStateOf(
                if (init != null) String.format(Locale.US, "%.2f", FinancialEngine.minorToMajorDouble(init.targetAmountMinor, init.currency)) else ""
            )
        }
        var currentSavedInput by remember {
            mutableStateOf(
                if (init != null) String.format(Locale.US, "%.2f", FinancialEngine.minorToMajorDouble(init.currentSavedMinor, init.currency)) else "0.00"
            )
        }
        var description by remember { mutableStateOf(init?.description ?: "") }
        var monthsToTarget by remember { mutableStateOf("6") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(if (init == null) "Create Savings Goal" else "Edit Savings Goal") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Text("Quick Goal Presets", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(presetGoalTemplates) { template ->
                                AssistChip(
                                    onClick = { name = template },
                                    label = { Text(template) }
                                )
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Goal Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = targetInput,
                            onValueChange = { targetInput = it },
                            label = { Text("Target Amount (${prefs.baseCurrency})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = currentSavedInput,
                            onValueChange = { currentSavedInput = it },
                            label = { Text("Already Saved (${prefs.baseCurrency})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = monthsToTarget,
                            onValueChange = { monthsToTarget = it },
                            label = { Text("Months until target date") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Description / Notes") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val m = monthsToTarget.toLongOrNull()?.coerceAtLeast(1L) ?: 6L
                    val targetDate = System.currentTimeMillis() + m * 30L * 24L * 60L * 60L * 1000L
                    onSaveGoal(
                        init?.id ?: 0L,
                        name.ifBlank { "Emergency Fund" },
                        targetInput,
                        currentSavedInput,
                        init?.currency ?: prefs.baseCurrency,
                        targetDate,
                        description,
                        AccountColors.first()
                    )
                    showCreateDialog = false
                }) {
                    Text("Save Goal")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (activeContributionGoal != null) {
        val (goal, isWithdrawal) = activeContributionGoal!!
        var amountInput by remember { mutableStateOf("") }
        var noteInput by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { activeContributionGoal = null },
            title = { Text(if (isWithdrawal) "Withdraw from ${goal.name}" else "Add Money to ${goal.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Internal goal transfers update your goal progress without inflating your monthly expense statistics.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = { Text("Amount (${goal.currency})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { Text("Note (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onContributeOrWithdraw(goal, amountInput, isWithdrawal, noteInput)
                    activeContributionGoal = null
                }) {
                    Text(if (isWithdrawal) "Confirm Withdrawal" else "Add Contribution")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeContributionGoal = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun BillsAndRecurringScreen(
    prefs: UserPreferencesEntity,
    bills: List<BillEntity>,
    recurringTransactions: List<RecurringTransactionEntity>,
    accounts: List<AccountEntity>,
    onBack: () -> Unit,
    onSaveBill: (Long, String, String, String, String, Long, String, String) -> Unit,
    onMarkBillPaid: (BillEntity) -> Unit,
    onDeleteBill: (BillEntity) -> Unit,
    onSaveRecurring: (Long, String, String, String, String, String, Long, String, String, Long, Long?) -> Unit,
    onTogglePauseRecurring: (RecurringTransactionEntity) -> Unit,
    onCancelRecurring: (RecurringTransactionEntity) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Bills, 1 = Recurring Transactions
    var showAddBillDialog by remember { mutableStateOf(false) }
    var showAddRecurringDialog by remember { mutableStateOf(false) }

    val billCategories = listOf(
        "Electricity",
        "Gas",
        "Water",
        "Internet",
        "Mobile",
        "Rent",
        "Insurance",
        "Credit card payments",
        "Education fees",
        "Subscriptions",
        "Loans",
        "Other bills"
    )
    val dateFormatter = remember { SimpleDateFormat("MMM d, yyyy", Locale.US) }

    Scaffold(
        topBar = {
            SubScreenTopBar(
                title = "Bills & Recurring Scheduler",
                subtitle = "MoneyFlow tracks local payment records & scheduled reminders",
                onBack = onBack
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    if (selectedTab == 0) showAddBillDialog = true else showAddRecurringDialog = true
                },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(if (selectedTab == 0) "Add Bill" else "Add Recurring") }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    label = { Text("Bill Reminders (${bills.size})") },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    label = { Text("Auto Recurring (${recurringTransactions.size})") },
                    modifier = Modifier.weight(1f)
                )
            }

            if (selectedTab == 0) {
                Text(
                    "Note: Marking a bill as paid records the payment history locally in MoneyFlow; it does not send an external payment to a utility provider.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(bills, key = { it.id }) { bill ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(bill.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${bill.category} • Due ${dateFormatter.format(Date(bill.dueDate))} • ${bill.repeatSchedule}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        FinancialEngine.formatMinor(bill.amountMinor, bill.currency, prefs.hideBalance),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (bill.isPaid) IncomeGreen else ExpenseRed
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (bill.isPaid) "Status: Paid ✓" else "Status: Pending Due",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (bill.isPaid) IncomeGreen else WarningAmber
                                    )
                                    Row {
                                        if (!bill.isPaid) {
                                            FilledTonalButton(onClick = { onMarkBillPaid(bill) }) {
                                                Text("Mark as Paid")
                                            }
                                        }
                                        IconButton(onClick = { onDeleteBill(bill) }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = ExpenseRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(recurringTransactions, key = { it.id }) { item ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${item.frequency} • ${item.categoryName} • ${item.accountName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            "Next Run: ${dateFormatter.format(Date(item.nextExecutionDate))}",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    Text(
                                        FinancialEngine.formatMinor(item.amountMinor, item.currency, prefs.hideBalance),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (item.type == "INCOME") IncomeGreen else ExpenseRed
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(onClick = { onTogglePauseRecurring(item) }) {
                                        Text(if (item.isPaused) "Resume" else "Pause")
                                    }
                                    TextButton(onClick = { onCancelRecurring(item) }) {
                                        Text("Cancel Schedule", color = ExpenseRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddBillDialog) {
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(billCategories.first()) }
        var amountInput by remember { mutableStateOf("") }
        var repeatSchedule by remember { mutableStateOf("MONTHLY") }
        var daysUntilDue by remember { mutableStateOf("7") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddBillDialog = false },
            title = { Text("Add Bill Reminder") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Bill Title") },
                            placeholder = { Text("e.g. Home Electricity or Fiber Internet") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Text("Bill Category", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(billCategories) { cat ->
                                FilterChip(
                                    selected = category == cat,
                                    onClick = { category = cat },
                                    label = { Text(cat) }
                                )
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = amountInput,
                            onValueChange = { amountInput = it },
                            label = { Text("Amount (${prefs.baseCurrency})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = daysUntilDue,
                            onValueChange = { daysUntilDue = it },
                            label = { Text("Due in (Days)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Text("Repeat Schedule", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("DAILY", "WEEKLY", "MONTHLY", "QUARTERLY", "YEARLY", "CUSTOM")) { sched ->
                                FilterChip(
                                    selected = repeatSchedule == sched,
                                    onClick = { repeatSchedule = sched },
                                    label = { Text(sched) }
                                )
                            }
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Notes") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val d = daysUntilDue.toLongOrNull() ?: 7L
                    val dueMillis = System.currentTimeMillis() + d * 24L * 60L * 60L * 1000L
                    onSaveBill(0L, title.ifBlank { category }, category, amountInput, prefs.baseCurrency, dueMillis, repeatSchedule, notes)
                    showAddBillDialog = false
                }) {
                    Text("Save Bill")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddBillDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showAddRecurringDialog) {
        var title by remember { mutableStateOf("") }
        var amountInput by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("EXPENSE") }
        var frequency by remember { mutableStateOf("MONTHLY") }
        val defaultAcc = accounts.firstOrNull()

        AlertDialog(
            onDismissRequest = { showAddRecurringDialog = false },
            title = { Text("Schedule Recurring Transaction") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = type == "EXPENSE", onClick = { type = "EXPENSE" }, label = { Text("Recurring Expense") })
                        FilterChip(selected = type == "INCOME", onClick = { type = "INCOME" }, label = { Text("Recurring Income") })
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Title (e.g. Monthly Salary or Rent)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = { Text("Amount (${prefs.baseCurrency})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("DAILY", "WEEKLY", "MONTHLY", "YEARLY", "CUSTOM")) { f ->
                            FilterChip(
                                selected = frequency == f,
                                onClick = { frequency = f },
                                label = { Text(f) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val accId = defaultAcc?.id ?: 1L
                    val accName = defaultAcc?.name ?: "Cash Wallet"
                    onSaveRecurring(
                        0L,
                        title.ifBlank { if (type == "INCOME") "Monthly Salary" else "Monthly Rent" },
                        amountInput,
                        prefs.baseCurrency,
                        type,
                        if (type == "INCOME") "Salary" else "Rent",
                        accId,
                        accName,
                        frequency,
                        System.currentTimeMillis() + 24L * 60L * 60L * 1000L,
                        null
                    )
                    showAddRecurringDialog = false
                }) {
                    Text("Schedule")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddRecurringDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
