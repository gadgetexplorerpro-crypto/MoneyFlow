package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AccountEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.UserPreferencesEntity
import com.example.domain.FinancialEngine
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TransactionsScreen(
    prefs: UserPreferencesEntity,
    transactions: List<TransactionEntity>,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    onOpenAddTransaction: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDuplicateTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onBulkDeleteTransactions: (List<Long>) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf("ALL") } // ALL, INCOME, EXPENSE, TRANSFER
    var selectedAccountFilter by remember { mutableStateOf<Long?>(null) }
    var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }
    var selectedDateRangeDays by remember { mutableStateOf<Int?>(null) } // null = All, 7, 30, 90
    var sortOrder by remember { mutableStateOf("NEWEST") } // NEWEST, OLDEST, AMOUNT_HIGH, AMOUNT_LOW

    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    var showBulkDeleteConfirm by remember { mutableStateOf(false) }
    var detailTransaction by remember { mutableStateOf<TransactionEntity?>(null) }

    val filteredTransactions = remember(
        transactions,
        searchQuery,
        selectedTypeFilter,
        selectedAccountFilter,
        selectedCategoryFilter,
        selectedDateRangeDays,
        sortOrder
    ) {
        val now = System.currentTimeMillis()
        transactions.filter { tx ->
            val matchesQuery = searchQuery.isBlank() ||
                tx.description.contains(searchQuery, ignoreCase = true) ||
                tx.categoryName.contains(searchQuery, ignoreCase = true) ||
                tx.notes.contains(searchQuery, ignoreCase = true) ||
                tx.tagsCsv.contains(searchQuery, ignoreCase = true) ||
                tx.accountName.contains(searchQuery, ignoreCase = true)

            val matchesType = selectedTypeFilter == "ALL" || tx.type.equals(selectedTypeFilter, ignoreCase = true)
            val matchesAccount = selectedAccountFilter == null || tx.accountId == selectedAccountFilter || tx.toAccountId == selectedAccountFilter
            val matchesCategory = selectedCategoryFilter == null || tx.categoryName.equals(selectedCategoryFilter, ignoreCase = true)
            val matchesDate = selectedDateRangeDays == null || (now - tx.timestamp) <= selectedDateRangeDays!! * 24L * 60L * 60L * 1000L

            matchesQuery && matchesType && matchesAccount && matchesCategory && matchesDate
        }.let { list ->
            when (sortOrder) {
                "OLDEST" -> list.sortedBy { it.timestamp }
                "AMOUNT_HIGH" -> list.sortedByDescending { it.amountMinor }
                "AMOUNT_LOW" -> list.sortedBy { it.amountMinor }
                else -> list.sortedByDescending { it.timestamp }
            }
        }
    }

    val dateFormatter = remember { SimpleDateFormat("MMM d, yyyy • HH:mm", Locale.US) }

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
                Text("Transactions", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    "${filteredTransactions.size} records • Long-press for bulk selection",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selectedIds.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { selectedIds = emptySet() }) {
                        Text("Clear (${selectedIds.size})")
                    }
                    Button(
                        onClick = { showBulkDeleteConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed),
                        modifier = Modifier.testTag("bulk_delete_button")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search description, category, notes, tags...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("transactions_search_input")
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Filter & Sort Chips Row
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val types = listOf("ALL" to "All Types", "INCOME" to "Income", "EXPENSE" to "Expenses", "TRANSFER" to "Transfers")
            items(types) { (code, label) ->
                FilterChip(
                    selected = selectedTypeFilter == code,
                    onClick = { selectedTypeFilter = code },
                    label = { Text(label) }
                )
            }
            item {
                AssistChip(
                    onClick = {
                        sortOrder = when (sortOrder) {
                            "NEWEST" -> "OLDEST"
                            "OLDEST" -> "AMOUNT_HIGH"
                            "AMOUNT_HIGH" -> "AMOUNT_LOW"
                            else -> "NEWEST"
                        }
                    },
                    label = {
                        Text(
                            when (sortOrder) {
                                "OLDEST" -> "Sort: Oldest"
                                "AMOUNT_HIGH" -> "Sort: Highest Amount"
                                "AMOUNT_LOW" -> "Sort: Lowest Amount"
                                else -> "Sort: Newest"
                            }
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Sort, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }
            item {
                AssistChip(
                    onClick = {
                        selectedDateRangeDays = when (selectedDateRangeDays) {
                            null -> 7
                            7 -> 30
                            30 -> 90
                            else -> null
                        }
                    },
                    label = {
                        Text(
                            when (selectedDateRangeDays) {
                                7 -> "Date: Last 7d"
                                30 -> "Date: Last 30d"
                                90 -> "Date: Last 90d"
                                else -> "Date: All Time"
                            }
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }
        }

        // Account & Category Filter Row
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
            if (selectedCategoryFilter != null) {
                item {
                    InputChip(
                        selected = true,
                        onClick = { selectedCategoryFilter = null },
                        label = { Text("Category: $selectedCategoryFilter ✕") }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (filteredTransactions.isEmpty()) {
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
                    Icon(
                        imageVector = Icons.Default.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(48.dp)
                    )
                    Text("No matching transactions found", style = MaterialTheme.typography.titleMedium)
                    Button(onClick = onOpenAddTransaction) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Transaction")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredTransactions, key = { it.id }) { tx ->
                    val isSelected = selectedIds.contains(tx.id)
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = {
                                    if (selectedIds.isNotEmpty()) {
                                        selectedIds = if (isSelected) selectedIds - tx.id else selectedIds + tx.id
                                    } else {
                                        detailTransaction = tx
                                    }
                                },
                                onLongClick = {
                                    selectedIds = if (isSelected) selectedIds - tx.id else selectedIds + tx.id
                                }
                            )
                            .testTag("transaction_card_${tx.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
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
                                        .size(42.dp)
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
                                            "INCOME" -> Icons.Default.TrendingUp
                                            "TRANSFER" -> Icons.Default.SwapHoriz
                                            else -> Icons.Default.TrendingDown
                                        },
                                        contentDescription = null,
                                        tint = when (tx.type) {
                                            "INCOME" -> IncomeGreen
                                            "TRANSFER" -> TransferBlue
                                            else -> ExpenseRed
                                        }
                                    )
                                }
                                Column {
                                    Text(tx.description, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    val accDesc = if (tx.type == "TRANSFER" && !tx.toAccountName.isNullOrBlank()) {
                                        "${tx.accountName} → ${tx.toAccountName}"
                                    } else {
                                        "${tx.categoryName} • ${tx.accountName}"
                                    }
                                    Text(
                                        text = accDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${dateFormatter.format(Date(tx.timestamp))} • ${tx.paymentMethod}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (tx.tagsCsv.isNotBlank()) {
                                        Text(
                                            text = "Tags: ${tx.tagsCsv}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = FinancialEngine.formatMinor(
                                        if (tx.type == "EXPENSE") -tx.amountMinor else tx.amountMinor,
                                        tx.currency,
                                        prefs.hideBalance,
                                        includeSign = tx.type == "INCOME"
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = when (tx.type) {
                                        "INCOME" -> IncomeGreen
                                        "TRANSFER" -> TransferBlue
                                        else -> ExpenseRed
                                    }
                                )
                                Row {
                                    IconButton(
                                        onClick = { onEditTransaction(tx) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { onDuplicateTransaction(tx) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { onDeleteTransaction(tx) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = ExpenseRed, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBulkDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showBulkDeleteConfirm = false },
            title = { Text("Confirm Bulk Deletion") },
            text = { Text("Are you sure you want to permanently delete ${selectedIds.size} selected transactions? Account balances and budgets will update automatically.") },
            confirmButton = {
                Button(
                    onClick = {
                        onBulkDeleteTransactions(selectedIds.toList())
                        selectedIds = emptySet()
                        showBulkDeleteConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                ) {
                    Text("Delete ${selectedIds.size} Records")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (detailTransaction != null) {
        val tx = detailTransaction!!
        AlertDialog(
            onDismissRequest = { detailTransaction = null },
            title = { Text(tx.description) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Amount: ${FinancialEngine.formatMinor(tx.amountMinor, tx.currency)}", fontWeight = FontWeight.Bold)
                    Text("Type: ${tx.type}")
                    Text("Category: ${tx.categoryName}")
                    Text("Account: ${tx.accountName}")
                    if (!tx.toAccountName.isNullOrBlank()) {
                        Text("Destination Account: ${tx.toAccountName}")
                    }
                    Text("Payment Method: ${tx.paymentMethod}")
                    Text("Date & Time: ${dateFormatter.format(Date(tx.timestamp))}")
                    if (tx.notes.isNotBlank()) {
                        Text("Notes: ${tx.notes}")
                    }
                    if (tx.tagsCsv.isNotBlank()) {
                        Text("Tags: ${tx.tagsCsv}")
                    }
                    if (!tx.attachmentUri.isNullOrBlank()) {
                        Text("Attachment URI: ${tx.attachmentUri}")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    detailTransaction = null
                    onEditTransaction(tx)
                }) {
                    Text("Edit")
                }
            },
            dismissButton = {
                TextButton(onClick = { detailTransaction = null }) {
                    Text("Close")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTransactionDialog(
    initialTransaction: TransactionEntity?,
    baseCurrency: String,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onCreateCustomCategory: (String, String) -> Unit,
    onSave: (
        existingId: Long,
        amountInput: String,
        currency: String,
        type: String,
        categoryId: Long?,
        categoryName: String,
        accountId: Long,
        accountName: String,
        toAccountId: Long?,
        toAccountName: String?,
        timestamp: Long,
        description: String,
        notes: String,
        paymentMethod: String,
        attachmentUri: String?,
        tagsCsv: String
    ) -> Unit
) {
    val activeAccounts = remember(accounts) { accounts.filter { !it.isArchived } }
    var txType by remember { mutableStateOf(initialTransaction?.type ?: "EXPENSE") }
    var selectedAccount by remember(activeAccounts) {
        val match = activeAccounts.find { it.id == initialTransaction?.accountId }
        mutableStateOf(match ?: activeAccounts.firstOrNull())
    }
    var selectedToAccount by remember(activeAccounts) {
        val match = activeAccounts.find { it.id == initialTransaction?.toAccountId }
        mutableStateOf(match ?: activeAccounts.drop(1).firstOrNull())
    }

    val typeCategories = remember(categories, txType) {
        categories.filter { it.type.equals(txType, ignoreCase = true) }
    }
    var selectedCategoryName by remember(txType, typeCategories) {
        mutableStateOf(
            initialTransaction?.categoryName?.takeIf { initialTransaction.type == txType }
                ?: typeCategories.firstOrNull()?.name
                ?: if (txType == "INCOME") "Salary" else if (txType == "TRANSFER") "Account-to-account transfer" else "Food"
        )
    }

    var amountInput by remember {
        mutableStateOf(
            if (initialTransaction != null) {
                String.format(Locale.US, "%.2f", FinancialEngine.minorToMajorDouble(initialTransaction.amountMinor, initialTransaction.currency))
            } else ""
        )
    }
    var descriptionInput by remember { mutableStateOf(initialTransaction?.description ?: "") }
    var notesInput by remember { mutableStateOf(initialTransaction?.notes ?: "") }
    var paymentMethod by remember { mutableStateOf(initialTransaction?.paymentMethod ?: "Cash") }
    var tagsInput by remember { mutableStateOf(initialTransaction?.tagsCsv ?: "") }
    var attachmentUri by remember { mutableStateOf<String?>(initialTransaction?.attachmentUri) }
    var newCustomCategoryInput by remember { mutableStateOf("") }
    var showAddCategoryField by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            attachmentUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialTransaction == null) "Add Transaction" else "Edit Transaction",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("EXPENSE" to "Expense", "INCOME" to "Income", "TRANSFER" to "Transfer").forEach { (code, label) ->
                            FilterChip(
                                selected = txType == code,
                                onClick = { txType = code },
                                label = { Text(label) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tx_type_chip_$code")
                            )
                        }
                    }
                }

                item {
                    val currency = selectedAccount?.currency ?: baseCurrency
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        label = { Text("Amount ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tx_amount_input")
                    )
                }

                // Account Selection
                item {
                    Text(
                        text = if (txType == "TRANSFER") "From Account" else "Account",
                        style = MaterialTheme.typography.labelLarge
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(activeAccounts) { acc ->
                            FilterChip(
                                selected = selectedAccount?.id == acc.id,
                                onClick = { selectedAccount = acc },
                                label = { Text("${acc.name} (${acc.currency})") }
                            )
                        }
                    }
                }

                if (txType == "TRANSFER") {
                    item {
                        Text("To Account", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(activeAccounts) { acc ->
                                FilterChip(
                                    selected = selectedToAccount?.id == acc.id,
                                    onClick = { selectedToAccount = acc },
                                    label = { Text("${acc.name} (${acc.currency})") }
                                )
                            }
                        }
                    }
                }

                // Category Selection + Custom Category Creator
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Category", style = MaterialTheme.typography.labelLarge)
                        TextButton(onClick = { showAddCategoryField = !showAddCategoryField }) {
                            Text("+ Custom Category")
                        }
                    }
                    if (showAddCategoryField) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newCustomCategoryInput,
                                onValueChange = { newCustomCategoryInput = it },
                                label = { Text("New Category Name") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(onClick = {
                                if (newCustomCategoryInput.isNotBlank()) {
                                    onCreateCustomCategory(newCustomCategoryInput, txType)
                                    selectedCategoryName = newCustomCategoryInput.trim()
                                    newCustomCategoryInput = ""
                                    showAddCategoryField = false
                                }
                            }) {
                                Text("Add")
                            }
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(typeCategories) { cat ->
                            FilterChip(
                                selected = selectedCategoryName.equals(cat.name, ignoreCase = true),
                                onClick = { selectedCategoryName = cat.name },
                                label = { Text(cat.name) }
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = descriptionInput,
                        onValueChange = { descriptionInput = it },
                        label = { Text("Description") },
                        placeholder = { Text("e.g. Weekly grocery shopping") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tx_description_input")
                    )
                }

                item {
                    Text("Payment Method", style = MaterialTheme.typography.labelLarge)
                    val methods = listOf("Cash", "Debit Card", "Credit Card", "Bank Transfer", "Mobile Wallet", "Digital Wallet")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(methods) { method ->
                            FilterChip(
                                selected = paymentMethod == method,
                                onClick = { paymentMethod = method },
                                label = { Text(method) }
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = tagsInput,
                        onValueChange = { tagsInput = it },
                        label = { Text("Tags (comma separated)") },
                        placeholder = { Text("e.g. household, essential, tax") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    OutlinedTextField(
                        value = notesInput,
                        onValueChange = { notesInput = it },
                        label = { Text("Notes (Optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            Icon(Icons.Default.AttachFile, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (attachmentUri == null) "Attach Receipt Photo" else "Receipt Attached ✓")
                        }
                        if (attachmentUri != null) {
                            TextButton(onClick = { attachmentUri = null }) {
                                Text("Remove")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val acc = selectedAccount
                    val accId = acc?.id ?: 1L
                    val accName = acc?.name ?: "Cash Wallet"
                    val curr = acc?.currency ?: baseCurrency
                    val matchedCat = typeCategories.find { it.name.equals(selectedCategoryName, ignoreCase = true) }
                    onSave(
                        initialTransaction?.id ?: 0L,
                        amountInput,
                        curr,
                        txType,
                        matchedCat?.id,
                        selectedCategoryName,
                        accId,
                        accName,
                        if (txType == "TRANSFER") selectedToAccount?.id else null,
                        if (txType == "TRANSFER") selectedToAccount?.name else null,
                        initialTransaction?.timestamp ?: System.currentTimeMillis(),
                        descriptionInput.ifBlank { selectedCategoryName },
                        notesInput,
                        paymentMethod,
                        attachmentUri,
                        tagsInput
                    )
                },
                modifier = Modifier.testTag("tx_save_button")
            ) {
                Text("Save Transaction")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
