package com.example.ui.screens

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
fun DebtAndLoanManagerScreen(
    prefs: UserPreferencesEntity,
    debts: List<DebtEntity>,
    debtPayments: List<DebtPaymentEntity>,
    onBack: () -> Unit,
    onSaveDebt: (Long, String, String, String, String, Long, Long, String, String) -> Unit,
    onRecordRepayment: (DebtEntity, String, String) -> Unit,
    onDeleteDebt: (DebtEntity) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Money Borrowed, 1 = Money Lent, 2 = Loan Calculator
    var showAddDebtDialog by remember { mutableStateOf(false) }
    var repaymentTarget by remember { mutableStateOf<DebtEntity?>(null) }

    val dateFormatter = remember { SimpleDateFormat("MMM d, yyyy", Locale.US) }

    Scaffold(
        topBar = {
            SubScreenTopBar(
                title = "Debt & Loan Manager",
                subtitle = "Track borrowed & lent money, partial repayments & loan estimates",
                onBack = onBack
            )
        },
        floatingActionButton = {
            if (selectedTab < 2) {
                ExtendedFloatingActionButton(
                    onClick = { showAddDebtDialog = true },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text(if (selectedTab == 0) "Add Borrowed" else "Add Lent") }
                )
            }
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
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    label = { Text("Borrowed") }
                )
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    label = { Text("Lent") }
                )
                FilterChip(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    label = { Text("Loan Estimator") }
                )
            }

            if (selectedTab < 2) {
                val filterType = if (selectedTab == 0) "BORROWED" else "LENT"
                val list = debts.filter { it.type == filterType }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    if (list.isEmpty()) {
                        item {
                            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(20.dp)) {
                                    Text(
                                        text = if (selectedTab == 0) "No borrowed debt records." else "No money lent records.",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "Tap the button below to track principal, due dates, partial repayments, and remaining balances.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    items(list, key = { it.id }) { debt ->
                        val remainingMinor = (debt.principalMinor - debt.paidOrReceivedMinor).coerceAtLeast(0L)
                        val pct = if (debt.principalMinor > 0L) {
                            ((debt.paidOrReceivedMinor.toDouble() / debt.principalMinor.toDouble()) * 100.0).toInt().coerceIn(0, 100)
                        } else 0
                        val history = debtPayments.filter { it.debtId == debt.id }.take(3)

                        Card(
                            shape = RoundedCornerShape(18.dp),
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
                                        Text(debt.personName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            "Due ${dateFormatter.format(Date(debt.dueDate))} • Interest: ${debt.annualInterestRatePercent}%",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = if (debt.isCompleted) "SETTLED ✓" else "$pct% Paid",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (debt.isCompleted) IncomeGreen else WarningAmber,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                LinearProgressIndicator(
                                    progress = { pct / 100f },
                                    color = if (debt.type == "BORROWED") ExpenseRed else IncomeGreen,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Total: ${FinancialEngine.formatMinor(debt.principalMinor, debt.currency, prefs.hideBalance)}", style = MaterialTheme.typography.labelMedium)
                                    Text("Repaid: ${FinancialEngine.formatMinor(debt.paidOrReceivedMinor, debt.currency, prefs.hideBalance)}", style = MaterialTheme.typography.labelMedium)
                                    Text(
                                        "Remaining: ${FinancialEngine.formatMinor(remainingMinor, debt.currency, prefs.hideBalance)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (history.isNotEmpty()) {
                                    HorizontalDivider()
                                    history.forEach { p ->
                                        Text(
                                            "• ${FinancialEngine.formatMinor(p.amountMinor, debt.currency, prefs.hideBalance)} on ${dateFormatter.format(Date(p.timestamp))} ${p.note}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    if (!debt.isCompleted) {
                                        FilledTonalButton(onClick = { repaymentTarget = debt }) {
                                            Text("Record Partial Repayment")
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    IconButton(onClick = { onDeleteDebt(debt) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = ExpenseRed)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Embedded Loan Estimator
                var principalInput by remember { mutableStateOf("10000") }
                var rateInput by remember { mutableStateOf("8.5") }
                var monthsInput by remember { mutableStateOf("36") }

                val result = remember(principalInput, rateInput, monthsInput) {
                    FinancialEngine.calculateLoanAmortization(
                        principal = principalInput.toDoubleOrNull() ?: 0.0,
                        annualInterestPercent = rateInput.toDoubleOrNull() ?: 0.0,
                        durationMonths = monthsInput.toIntOrNull() ?: 12
                    )
                }

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Loan Repayment & Interest Estimator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Disclaimer: Calculated results are estimates based on standard reducing-balance monthly amortization.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = principalInput,
                            onValueChange = { principalInput = it },
                            label = { Text("Principal Amount (${prefs.baseCurrency})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = rateInput,
                            onValueChange = { rateInput = it },
                            label = { Text("Annual Interest Rate (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = monthsInput,
                            onValueChange = { monthsInput = it },
                            label = { Text("Duration (Months)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        HorizontalDivider()
                        Text("Monthly Installment (EMI): ${prefs.baseCurrency} ${result.monthlyInstallment}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                        Text("Total Interest: ${prefs.baseCurrency} ${result.totalInterest}", style = MaterialTheme.typography.bodyMedium, color = ExpenseRed)
                        Text("Total Repayment: ${prefs.baseCurrency} ${result.totalRepayment}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showAddDebtDialog) {
        val type = if (selectedTab == 0) "BORROWED" else "LENT"
        var personName by remember { mutableStateOf("") }
        var principalInput by remember { mutableStateOf("") }
        var interestInput by remember { mutableStateOf("0.0") }
        var dueInDays by remember { mutableStateOf("30") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDebtDialog = false },
            title = { Text(if (type == "BORROWED") "Record Money Borrowed" else "Record Money Lent") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = personName,
                        onValueChange = { personName = it },
                        label = { Text(if (type == "BORROWED") "Lender / Organization" else "Borrower Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = principalInput,
                        onValueChange = { principalInput = it },
                        label = { Text("Amount (${prefs.baseCurrency})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = interestInput,
                        onValueChange = { interestInput = it },
                        label = { Text("Annual Interest Rate % (Optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = dueInDays,
                        onValueChange = { dueInDays = it },
                        label = { Text("Expected Return / Due in (Days)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val now = System.currentTimeMillis()
                    val days = dueInDays.toLongOrNull() ?: 30L
                    onSaveDebt(
                        0L,
                        type,
                        personName,
                        principalInput,
                        prefs.baseCurrency,
                        now,
                        now + days * 24L * 60L * 60L * 1000L,
                        interestInput,
                        notes
                    )
                    showAddDebtDialog = false
                }) {
                    Text("Save Record")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDebtDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (repaymentTarget != null) {
        val debt = repaymentTarget!!
        var amountInput by remember { mutableStateOf("") }
        var noteInput by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { repaymentTarget = null },
            title = { Text("Record Partial Repayment (${debt.personName})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = { Text("Repayment Amount (${debt.currency})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { Text("Repayment Note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onRecordRepayment(debt, amountInput, noteInput)
                    repaymentTarget = null
                }) {
                    Text("Save Repayment")
                }
            },
            dismissButton = {
                TextButton(onClick = { repaymentTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun CreditCardTrackerScreen(
    prefs: UserPreferencesEntity,
    cards: List<CreditCardEntity>,
    payments: List<CreditCardPaymentEntity>,
    onBack: () -> Unit,
    onSaveCard: (Long, String, String, String, String, String, Int, Int) -> Unit,
    onRecordPayment: (CreditCardEntity, String, String) -> Unit,
    onDeleteCard: (CreditCardEntity) -> Unit
) {
    var showAddCardDialog by remember { mutableStateOf(false) }
    var paymentCardTarget by remember { mutableStateOf<CreditCardEntity?>(null) }

    var calcLimitInput by remember { mutableStateOf("5000") }
    var calcBalanceInput by remember { mutableStateOf("1250") }

    Scaffold(
        topBar = {
            SubScreenTopBar(
                title = "Credit Card Tracker",
                subtitle = "Offline credit utilization & due date tracker (not a bank link)",
                onBack = onBack
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddCardDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add Credit Card") }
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
            items(cards, key = { it.id }) { card ->
                val availableMinor = (card.creditLimitMinor - card.currentOutstandingMinor).coerceAtLeast(0L)
                val utilizationPct = if (card.creditLimitMinor > 0L) {
                    ((card.currentOutstandingMinor.toDouble() / card.creditLimitMinor.toDouble()) * 100.0).toInt()
                } else 0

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
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(card.cardName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Billing Day: ${card.billingDayOfMonth} • Due Day: ${card.dueDayOfMonth}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                "Utilization: $utilizationPct%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (utilizationPct > 30) WarningAmber else EmeraldPrimary
                            )
                        }

                        LinearProgressIndicator(
                            progress = { (utilizationPct / 100f).coerceIn(0f, 1f) },
                            color = if (utilizationPct > 50) ExpenseRed else if (utilizationPct > 30) WarningAmber else EmeraldPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Outstanding", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    FinancialEngine.formatMinor(card.currentOutstandingMinor, card.currency, prefs.hideBalance),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ExpenseRed,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column {
                                Text("Available Credit", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    FinancialEngine.formatMinor(availableMinor, card.currency, prefs.hideBalance),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = IncomeGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Credit Limit", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    FinancialEngine.formatMinor(card.creditLimitMinor, card.currency, prefs.hideBalance),
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalButton(onClick = { paymentCardTarget = card }) {
                                Text("Record Payment")
                            }
                            IconButton(onClick = { onDeleteCard(card) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Card", tint = ExpenseRed)
                            }
                        }
                    }
                }
            }

            // Built-in Credit Utilization Calculator
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Credit Utilization Calculator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = calcLimitInput,
                                onValueChange = { calcLimitInput = it },
                                label = { Text("Total Credit Limit") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = calcBalanceInput,
                                onValueChange = { calcBalanceInput = it },
                                label = { Text("Current Balance") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        val limitD = calcLimitInput.toDoubleOrNull() ?: 0.0
                        val balD = calcBalanceInput.toDoubleOrNull() ?: 0.0
                        val util = if (limitD > 0.0) (balD / limitD) * 100.0 else 0.0
                        Text(
                            text = String.format(Locale.US, "Calculated Utilization: %.1f%% (Recommended < 30%%)", util),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (util <= 30.0) IncomeGreen else WarningAmber
                        )
                    }
                }
            }
        }
    }

    if (showAddCardDialog) {
        var name by remember { mutableStateOf("") }
        var limitInput by remember { mutableStateOf("") }
        var outstandingInput by remember { mutableStateOf("") }
        var minPaymentInput by remember { mutableStateOf("0") }
        var billingDayInput by remember { mutableStateOf("1") }
        var dueDayInput by remember { mutableStateOf("15") }

        AlertDialog(
            onDismissRequest = { showAddCardDialog = false },
            title = { Text("Add Credit Card Tracker") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Card Name (e.g. Visa Platinum)") }, singleLine = true)
                    OutlinedTextField(value = limitInput, onValueChange = { limitInput = it }, label = { Text("Credit Limit (${prefs.baseCurrency})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    OutlinedTextField(value = outstandingInput, onValueChange = { outstandingInput = it }, label = { Text("Current Outstanding (${prefs.baseCurrency})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    OutlinedTextField(value = minPaymentInput, onValueChange = { minPaymentInput = it }, label = { Text("Minimum Due (${prefs.baseCurrency})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = billingDayInput, onValueChange = { billingDayInput = it }, label = { Text("Billing Day") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = dueDayInput, onValueChange = { dueDayInput = it }, label = { Text("Due Day") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveCard(
                        0L,
                        name,
                        limitInput,
                        outstandingInput,
                        minPaymentInput,
                        prefs.baseCurrency,
                        billingDayInput.toIntOrNull() ?: 1,
                        dueDayInput.toIntOrNull() ?: 15
                    )
                    showAddCardDialog = false
                }) {
                    Text("Save Card")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCardDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (paymentCardTarget != null) {
        val card = paymentCardTarget!!
        var amountInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { paymentCardTarget = null },
            title = { Text("Log Payment for ${card.cardName}") },
            text = {
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it },
                    label = { Text("Payment Amount (${card.currency})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    onRecordPayment(card, amountInput, "Card payment")
                    paymentCardTarget = null
                }) {
                    Text("Record")
                }
            },
            dismissButton = {
                TextButton(onClick = { paymentCardTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun NetWorthAndSubscriptionsScreen(
    isNetWorthMode: Boolean,
    prefs: UserPreferencesEntity,
    accounts: List<AccountEntity>,
    transactions: List<TransactionEntity>,
    assets: List<AssetEntity>,
    liabilities: List<LiabilityEntity>,
    snapshots: List<NetWorthSnapshotEntity>,
    debts: List<DebtEntity>,
    creditCards: List<CreditCardEntity>,
    subscriptions: List<SubscriptionEntity>,
    onBack: () -> Unit,
    onSaveAsset: (String, String, String, String, Boolean) -> Unit,
    onDeleteAsset: (AssetEntity) -> Unit,
    onSaveLiability: (String, String, String, String) -> Unit,
    onDeleteLiability: (LiabilityEntity) -> Unit,
    onSaveSubscription: (Long, String, String, String, String, String, Long, String, Boolean) -> Unit,
    onToggleSubscription: (SubscriptionEntity) -> Unit,
    onDeleteSubscription: (SubscriptionEntity) -> Unit
) {
    if (isNetWorthMode) {
        var showAddAssetDialog by remember { mutableStateOf(false) }
        var showAddLiabilityDialog by remember { mutableStateOf(false) }

        val accBalances = remember(accounts, transactions) {
            accounts.filter { !it.isArchived }.map { FinancialEngine.calculateAccountBalance(it, transactions) }
        }
        val (totalAssets, totalLiabilities, netWorth) = remember(
            prefs.baseCurrency,
            accBalances,
            assets,
            liabilities,
            debts,
            creditCards
        ) {
            FinancialEngine.calculateNetWorthMinor(
                currency = prefs.baseCurrency,
                accountBalances = accBalances,
                manualAssets = assets,
                manualLiabilities = liabilities,
                debts = debts,
                creditCards = creditCards
            )
        }

        Scaffold(
            topBar = {
                SubScreenTopBar(
                    title = "Net Worth Tracker",
                    subtitle = "Formula: Net Worth = Total Assets - Total Liabilities (${prefs.baseCurrency})",
                    onBack = onBack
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
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Personal Net Worth (${prefs.baseCurrency})", style = MaterialTheme.typography.labelLarge)
                            Text(
                                FinancialEngine.formatMinor(netWorth, prefs.baseCurrency, prefs.hideBalance),
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Total Assets: ${FinancialEngine.formatMinor(totalAssets, prefs.baseCurrency, prefs.hideBalance)}", color = IncomeGreen, fontWeight = FontWeight.SemiBold)
                                Text("Total Liabilities: ${FinancialEngine.formatMinor(totalLiabilities, prefs.baseCurrency, prefs.hideBalance)}", color = ExpenseRed, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(onClick = { showAddAssetDialog = true }, modifier = Modifier.weight(1f)) {
                            Text("+ Manual Asset")
                        }
                        OutlinedButton(onClick = { showAddLiabilityDialog = true }, modifier = Modifier.weight(1f)) {
                            Text("+ Liability")
                        }
                    }
                }

                item {
                    Text("Verified Financial Balances vs. Manually Estimated Assets", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                items(accBalances.filter { it.account.currency == prefs.baseCurrency }) { bal ->
                    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(bal.account.name, fontWeight = FontWeight.Bold)
                                Text("Verified Account Balance (${bal.account.type})", style = MaterialTheme.typography.bodySmall, color = IncomeGreen)
                            }
                            Text(FinancialEngine.formatMinor(bal.currentBalanceMinor, bal.account.currency, prefs.hideBalance), fontWeight = FontWeight.Bold)
                        }
                    }
                }

                items(assets, key = { it.id }) { asset ->
                    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(asset.name, fontWeight = FontWeight.Bold)
                                Text(
                                    "${asset.category} • ${if (asset.isManuallyEstimated) "Manually Estimated Value" else "Verified Value"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarningAmber
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(FinancialEngine.formatMinor(asset.valueMinor, asset.currency, prefs.hideBalance), fontWeight = FontWeight.Bold, color = IncomeGreen)
                                IconButton(onClick = { onDeleteAsset(asset) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = ExpenseRed)
                                }
                            }
                        }
                    }
                }

                items(liabilities, key = { it.id }) { liab ->
                    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(liab.name, fontWeight = FontWeight.Bold)
                                Text("Liability • ${liab.category}", style = MaterialTheme.typography.bodySmall, color = ExpenseRed)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(FinancialEngine.formatMinor(liab.amountMinor, liab.currency, prefs.hideBalance), fontWeight = FontWeight.Bold, color = ExpenseRed)
                                IconButton(onClick = { onDeleteLiability(liab) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = ExpenseRed)
                                }
                            }
                        }
                    }
                }

                if (snapshots.isNotEmpty()) {
                    item {
                        Text("Historical Net Worth Snapshots", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(snapshots.take(5), key = { it.id }) { snap ->
                        val df = SimpleDateFormat("MMM d, yyyy HH:mm", Locale.US)
                        Text(
                            "• ${df.format(Date(snap.recordedAt))}: ${FinancialEngine.formatMinor(snap.netWorthMinor, snap.currency, prefs.hideBalance)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        if (showAddAssetDialog) {
            var name by remember { mutableStateOf("") }
            var category by remember { mutableStateOf("Property") }
            var valueInput by remember { mutableStateOf("") }
            val assetCats = listOf("Property", "Vehicles", "Investments", "Savings", "Cash", "Bank balances", "Other assets")
            AlertDialog(
                onDismissRequest = { showAddAssetDialog = false },
                title = { Text("Add Asset Value") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Asset Name") }, singleLine = true)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(assetCats) { c ->
                                FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                            }
                        }
                        OutlinedTextField(value = valueInput, onValueChange = { valueInput = it }, label = { Text("Estimated Value (${prefs.baseCurrency})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        onSaveAsset(name, category, valueInput, prefs.baseCurrency, true)
                        showAddAssetDialog = false
                    }) {
                        Text("Save Asset")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddAssetDialog = false }) { Text("Cancel") }
                }
            )
        }

        if (showAddLiabilityDialog) {
            var name by remember { mutableStateOf("") }
            var category by remember { mutableStateOf("Loans") }
            var amountInput by remember { mutableStateOf("") }
            val liabCats = listOf("Loans", "Credit cards", "Personal debts", "Other liabilities")
            AlertDialog(
                onDismissRequest = { showAddLiabilityDialog = false },
                title = { Text("Add Liability") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Liability Name") }, singleLine = true)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(liabCats) { c ->
                                FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                            }
                        }
                        OutlinedTextField(value = amountInput, onValueChange = { amountInput = it }, label = { Text("Amount Owed (${prefs.baseCurrency})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        onSaveLiability(name, category, amountInput, prefs.baseCurrency)
                        showAddLiabilityDialog = false
                    }) {
                        Text("Save Liability")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddLiabilityDialog = false }) { Text("Cancel") }
                }
            )
        }
    } else {
        // Subscriptions Tracker Mode
        var showAddSubDialog by remember { mutableStateOf(false) }
        val monthlyCostMinor = remember(subscriptions, prefs.baseCurrency) {
            FinancialEngine.calculateMonthlySubscriptionCostMinor(subscriptions, prefs.baseCurrency)
        }
        val annualCostMinor = monthlyCostMinor * 12L

        Scaffold(
            topBar = {
                SubScreenTopBar(
                    title = "Subscription Tracker",
                    subtitle = "Streaming, software, internet & memberships",
                    onBack = onBack
                )
            },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = { showAddSubDialog = true },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Add Subscription") }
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
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Monthly Cost", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    FinancialEngine.formatMinor(monthlyCostMinor, prefs.baseCurrency, prefs.hideBalance),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Annual Projected Cost", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    FinancialEngine.formatMinor(annualCostMinor, prefs.baseCurrency, prefs.hideBalance),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                items(subscriptions, key = { it.id }) { sub ->
                    Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sub.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${sub.category} • ${sub.billingFrequency} • ${sub.paymentAccountName}", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = if (sub.isActive) "Status: Active" else "Status: Cancelled",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sub.isActive) IncomeGreen else Slate400
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(FinancialEngine.formatMinor(sub.costMinor, sub.currency, prefs.hideBalance), fontWeight = FontWeight.Bold)
                                Row {
                                    TextButton(onClick = { onToggleSubscription(sub) }) {
                                        Text(if (sub.isActive) "Cancel" else "Reactivate")
                                    }
                                    IconButton(onClick = { onDeleteSubscription(sub) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = ExpenseRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showAddSubDialog) {
            var name by remember { mutableStateOf("") }
            var category by remember { mutableStateOf("Streaming services") }
            var costInput by remember { mutableStateOf("") }
            var frequency by remember { mutableStateOf("MONTHLY") }
            val subCats = listOf(
                "Streaming services",
                "Software subscriptions",
                "Mobile subscriptions",
                "Internet packages",
                "Memberships",
                "Other recurring services"
            )
            AlertDialog(
                onDismissRequest = { showAddSubDialog = false },
                title = { Text("Add Subscription") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Service Name") }, singleLine = true)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(subCats) { c ->
                                FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                            }
                        }
                        OutlinedTextField(value = costInput, onValueChange = { costInput = it }, label = { Text("Cost (${prefs.baseCurrency})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("WEEKLY", "MONTHLY", "QUARTERLY", "YEARLY")) { f ->
                                FilterChip(selected = frequency == f, onClick = { frequency = f }, label = { Text(f) })
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        onSaveSubscription(
                            0L,
                            name,
                            category,
                            costInput,
                            prefs.baseCurrency,
                            frequency,
                            System.currentTimeMillis() + 30L * 24L * 60L * 60L * 1000L,
                            accounts.firstOrNull()?.name ?: "Primary Account",
                            true
                        )
                        showAddSubDialog = false
                    }) {
                        Text("Save Subscription")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddSubDialog = false }) { Text("Cancel") }
                }
            )
        }
    }
}
