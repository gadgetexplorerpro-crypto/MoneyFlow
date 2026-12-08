package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.domain.FinancialEngine
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.*
import com.example.util.ExportImportService
import com.example.util.ParsedCsvTransactionRow
import com.example.util.SecurityUtil
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ReceiptManagerScreen(
    prefs: UserPreferencesEntity,
    receipts: List<ReceiptEntity>,
    transactions: List<TransactionEntity>,
    onBack: () -> Unit,
    onSaveReceipt: (String, String, String, String, Long, String?, Long?, String) -> Unit,
    onDeleteReceipt: (ReceiptEntity) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showAddReceiptDialog by remember { mutableStateOf(false) }

    val filteredReceipts = remember(receipts, searchQuery) {
        receipts.filter {
            searchQuery.isBlank() ||
                it.title.contains(searchQuery, ignoreCase = true) ||
                it.merchantName.contains(searchQuery, ignoreCase = true) ||
                it.notes.contains(searchQuery, ignoreCase = true)
        }
    }
    val dateFormatter = remember { SimpleDateFormat("MMM d, yyyy", Locale.US) }

    Scaffold(
        topBar = {
            SubScreenTopBar(
                title = "Receipt & Document Manager",
                subtitle = "Zero-permission Photo Picker & local receipt vault",
                onBack = onBack
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddReceiptDialog = true },
                icon = { Icon(Icons.Default.AddAPhoto, contentDescription = null) },
                text = { Text("Add Receipt") }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search receipts by title, merchant, notes...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 88.dp)
            ) {
                if (filteredReceipts.isEmpty()) {
                    item {
                        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text("No Receipts Stored Yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "Store merchant receipts, attach photos via Android Photo Picker, and link them to transactions.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                items(filteredReceipts, key = { it.id }) { receipt ->
                    Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(receipt.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${receipt.merchantName} • ${dateFormatter.format(Date(receipt.date))}", style = MaterialTheme.typography.bodySmall)
                                if (receipt.notes.isNotBlank()) {
                                    Text(receipt.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (!receipt.imageUri.isNullOrBlank()) {
                                    Text("Image Attached ✓", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(FinancialEngine.formatMinor(receipt.amountMinor, receipt.currency, prefs.hideBalance), fontWeight = FontWeight.Bold)
                                IconButton(onClick = { onDeleteReceipt(receipt) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = ExpenseRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddReceiptDialog) {
        var title by remember { mutableStateOf("") }
        var merchant by remember { mutableStateOf("") }
        var amountInput by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var pickedUri by remember { mutableStateOf<String?>(null) }
        var linkedTxId by remember { mutableStateOf<Long?>(null) }

        val pickerLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri: Uri? ->
            if (uri != null) pickedUri = uri.toString()
        }

        AlertDialog(
            onDismissRequest = { showAddReceiptDialog = false },
            title = { Text("Store Receipt") },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        OutlinedButton(
                            onClick = {
                                pickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (pickedUri == null) "Select Receipt from Gallery / Camera" else "Receipt Photo Selected ✓")
                        }
                    }
                    item {
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Receipt Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(value = merchant, onValueChange = { merchant = it }, label = { Text("Merchant Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(value = amountInput, onValueChange = { amountInput = it }, label = { Text("Amount (${prefs.baseCurrency})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    if (transactions.isNotEmpty()) {
                        item {
                            Text("Attach to Transaction (Optional)", style = MaterialTheme.typography.labelMedium)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(transactions.take(6)) { tx ->
                                    FilterChip(
                                        selected = linkedTxId == tx.id,
                                        onClick = { linkedTxId = if (linkedTxId == tx.id) null else tx.id },
                                        label = { Text(tx.description) }
                                    )
                                }
                            }
                        }
                    }
                    item {
                        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveReceipt(
                        title,
                        merchant,
                        amountInput,
                        prefs.baseCurrency,
                        System.currentTimeMillis(),
                        pickedUri,
                        linkedTxId,
                        notes
                    )
                    showAddReceiptDialog = false
                }) {
                    Text("Save Receipt")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddReceiptDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun ImportExportAndBackupScreen(
    isBackupTabFirst: Boolean,
    prefs: UserPreferencesEntity,
    accounts: List<AccountEntity>,
    transactions: List<TransactionEntity>,
    budgets: List<BudgetEntity>,
    backupHistory: List<BackupHistoryEntity>,
    onBack: () -> Unit,
    onConfirmCsvImport: (List<ParsedCsvTransactionRow>) -> Unit,
    onRestoreJsonBackup: (String) -> Unit,
    onRecordExportEvent: (String, String, Int) -> Unit,
    onNotifyMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var activeSection by remember { mutableIntStateOf(if (isBackupTabFirst) 1 else 0) } // 0 = Import & Export CSV/PDF, 1 = Backup & Restore JSON

    var csvInputText by remember { mutableStateOf("") }
    var jsonBackupText by remember { mutableStateOf("") }
    var encryptBackupToggle by remember { mutableStateOf(true) }

    val csvPreview = remember(csvInputText, transactions, prefs.baseCurrency) {
        if (csvInputText.isBlank()) null
        else ExportImportService.parseCsvForPreview(csvInputText, prefs.baseCurrency, transactions)
    }

    // SAF Document Creators
    var pendingExportBytes by remember { mutableStateOf<ByteArray?>(null) }
    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri: Uri? ->
        val bytes = pendingExportBytes
        if (uri != null && bytes != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                }
                onNotifyMessage("File saved successfully via Android Storage Access Framework.")
            } catch (e: Exception) {
                onNotifyMessage("Export failed: ${e.localizedMessage}")
            }
        }
    }

    val openCsvDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: ""
                if (activeSection == 0) {
                    csvInputText = text
                } else {
                    jsonBackupText = text
                }
            } catch (e: Exception) {
                onNotifyMessage("Could not read file: ${e.localizedMessage}")
            }
        }
    }

    Scaffold(
        topBar = {
            SubScreenTopBar(
                title = "Data Portability, Export & Backup",
                subtitle = "Free essential personal data export (CSV, PDF, Encrypted JSON)",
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
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = activeSection == 0,
                        onClick = { activeSection = 0 },
                        label = { Text("CSV & PDF Export / Import") }
                    )
                    FilterChip(
                        selected = activeSection == 1,
                        onClick = { activeSection = 1 },
                        label = { Text("Backup & Restore") }
                    )
                }
            }

            if (activeSection == 0) {
                item {
                    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Export Your Financial Data (Free & Unlimited)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Export your personal records anytime using Android Storage Access Framework.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    val csv = ExportImportService.exportTransactionsToCsv(transactions)
                                    pendingExportBytes = csv.toByteArray(Charsets.UTF_8)
                                    onRecordExportEvent("CSV_EXPORT", "moneyflow_transactions.csv", transactions.size)
                                    createDocumentLauncher.launch("moneyflow_transactions.csv")
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.TableView, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Export Transactions to CSV (${transactions.size})")
                            }

                            OutlinedButton(
                                onClick = {
                                    val pdfBytes = ExportImportService.generateFinancialReportPdfBytes(
                                        currency = prefs.baseCurrency,
                                        accounts = accounts,
                                        transactions = transactions,
                                        budgets = budgets
                                    )
                                    pendingExportBytes = pdfBytes
                                    onRecordExportEvent("PDF_REPORT", "moneyflow_financial_report.pdf", transactions.size)
                                    createDocumentLauncher.launch("moneyflow_financial_report.pdf")
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Export Financial Report to PDF")
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val csv = ExportImportService.exportAccountsToCsv(accounts, transactions)
                                        pendingExportBytes = csv.toByteArray(Charsets.UTF_8)
                                        onRecordExportEvent("CSV_EXPORT", "moneyflow_accounts.csv", accounts.size)
                                        createDocumentLauncher.launch("moneyflow_accounts.csv")
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("CSV Accounts")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val csv = ExportImportService.exportBudgetsToCsv(budgets, transactions)
                                        pendingExportBytes = csv.toByteArray(Charsets.UTF_8)
                                        onRecordExportEvent("CSV_EXPORT", "moneyflow_budgets.csv", budgets.size)
                                        createDocumentLauncher.launch("moneyflow_budgets.csv")
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("CSV Budgets")
                                }
                            }
                        }
                    }
                }

                // CSV Import with File Preview, Field Mapping & Duplicate Detection
                item {
                    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Import Transactions from CSV", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { openCsvDocumentLauncher.launch(arrayOf("text/*", "*/*")) }
                                ) {
                                    Icon(Icons.Default.FolderOpen, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Choose CSV File")
                                }
                                TextButton(
                                    onClick = {
                                        csvInputText = "Date,Type,Category,Amount,Currency,Description\n2026-12-01 10:00,INCOME,Salary,3200.00,${prefs.baseCurrency},Monthly Salary\n2026-12-02 14:30,EXPENSE,Groceries,145.50,${prefs.baseCurrency},Supermarket"
                                    }
                                ) {
                                    Text("Load Sample Format")
                                }
                            }
                            OutlinedTextField(
                                value = csvInputText,
                                onValueChange = { csvInputText = it },
                                label = { Text("CSV Content Preview (Date,Type,Category,Amount,Currency,Description)") },
                                minLines = 3,
                                maxLines = 6,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (csvPreview != null) {
                                Text(
                                    "Preview: ${csvPreview.validRows.size} valid rows ready • ${csvPreview.duplicateCount} duplicates skipped • ${csvPreview.errorMessages.size} validation errors",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (csvPreview.validRows.isNotEmpty()) IncomeGreen else WarningAmber
                                )
                                csvPreview.errorMessages.take(3).forEach { err ->
                                    Text("• $err", style = MaterialTheme.typography.bodySmall, color = ExpenseRed)
                                }
                                if (csvPreview.validRows.isNotEmpty()) {
                                    Button(
                                        onClick = {
                                            onConfirmCsvImport(csvPreview.validRows)
                                            csvInputText = ""
                                        }
                                    ) {
                                        Text("Confirm Import (${csvPreview.validRows.size} Rows)")
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Backup & Restore with Android Keystore AES-GCM Encryption & Conflict Resolution
                item {
                    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Local & Portable JSON Backup", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            val lastSyncText = prefs.lastSyncedAt?.let {
                                SimpleDateFormat("MMM d, yyyy HH:mm", Locale.US).format(Date(it))
                            } ?: "Never backed up yet"
                            Text("Sync & Backup Status: Local Primary Database • Last Backup: $lastSyncText", style = MaterialTheme.typography.bodySmall)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Encrypt backup with Android Keystore (AES-256-GCM)", style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = encryptBackupToggle, onCheckedChange = { encryptBackupToggle = it })
                            }

                            Button(
                                onClick = {
                                    val rawJson = ExportImportService.exportFullBackupJson(
                                        baseCurrency = prefs.baseCurrency,
                                        accounts = accounts,
                                        transactions = transactions,
                                        budgets = budgets
                                    )
                                    val payload = if (encryptBackupToggle) SecurityUtil.encryptBackupPayload(rawJson) else rawJson
                                    jsonBackupText = payload
                                    pendingExportBytes = payload.toByteArray(Charsets.UTF_8)
                                    onRecordExportEvent("LOCAL_JSON", "moneyflow_backup.json", transactions.size)
                                    createDocumentLauncher.launch("moneyflow_backup.json")
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Backup, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Generate & Save Manual Backup")
                            }

                            OutlinedTextField(
                                value = jsonBackupText,
                                onValueChange = { jsonBackupText = it },
                                label = { Text("Paste or Load MoneyFlow Backup JSON / Encrypted Payload") },
                                minLines = 3,
                                maxLines = 6,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { openCsvDocumentLauncher.launch(arrayOf("application/json", "text/*", "*/*")) }
                                ) {
                                    Text("Load Backup File")
                                }
                                Button(
                                    onClick = {
                                        if (jsonBackupText.isNotBlank()) {
                                            onRestoreJsonBackup(jsonBackupText)
                                        }
                                    }
                                ) {
                                    Text("Restore with Conflict Resolution")
                                }
                            }
                        }
                    }
                }

                if (backupHistory.isNotEmpty()) {
                    item {
                        Text("Backup & Sync Audit History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(backupHistory, key = { it.id }) { item ->
                        val df = SimpleDateFormat("MMM d, yyyy HH:mm", Locale.US)
                        Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("${item.backupType} • ${item.fileName} (${item.status})", fontWeight = FontWeight.Bold)
                                Text("${df.format(Date(item.timestamp))} • ${item.details}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GlobalSearchScreen(
    prefs: UserPreferencesEntity,
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    accounts: List<AccountEntity>,
    bills: List<BillEntity>,
    goals: List<SavingsGoalEntity>,
    debts: List<DebtEntity>,
    receipts: List<ReceiptEntity>,
    onSaveRecentSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onBack: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val recentSearches = remember(prefs.recentSearchesCsv) {
        prefs.recentSearchesCsv.split("|").filter { it.isNotBlank() }
    }

    Scaffold(
        topBar = {
            SubScreenTopBar(
                title = "Global Financial Search",
                subtitle = "Search transactions, categories, accounts, bills, goals, debts & receipts",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search across all MoneyFlow records...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = { onSaveRecentSearch(query) }) {
                    Text("Search")
                }
            }

            if (recentSearches.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Recent Searches", style = MaterialTheme.typography.labelMedium)
                    TextButton(onClick = onClearRecentSearches) { Text("Clear") }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(recentSearches) { item ->
                        AssistChip(onClick = { query = item }, label = { Text(item) })
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val q = query.trim()
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 48.dp)
            ) {
                if (q.isEmpty()) {
                    item {
                        Text(
                            "Type a keyword above to search across your transactions, notes, accounts, bills, savings goals, debts, and receipts.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    val matchedTxs = transactions.filter {
                        it.description.contains(q, true) || it.notes.contains(q, true) || it.categoryName.contains(q, true)
                    }
                    val matchedAccs = accounts.filter { it.name.contains(q, true) || it.type.contains(q, true) }
                    val matchedBills = bills.filter { it.title.contains(q, true) || it.category.contains(q, true) }
                    val matchedGoals = goals.filter { it.name.contains(q, true) || it.description.contains(q, true) }
                    val matchedDebts = debts.filter { it.personName.contains(q, true) || it.notes.contains(q, true) }
                    val matchedReceipts = receipts.filter { it.title.contains(q, true) || it.merchantName.contains(q, true) }

                    item {
                        Text(
                            "Results: ${matchedTxs.size} transactions, ${matchedAccs.size} accounts, ${matchedBills.size} bills, ${matchedGoals.size} goals, ${matchedDebts.size} debts, ${matchedReceipts.size} receipts",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldPrimary
                        )
                    }

                    items(matchedTxs) { tx ->
                        Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Transaction: ${tx.description} (${tx.categoryName})", fontWeight = FontWeight.Bold)
                                Text(FinancialEngine.formatMinor(tx.amountMinor, tx.currency, prefs.hideBalance))
                            }
                        }
                    }
                    items(matchedAccs) { acc ->
                        Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Text("Account: ${acc.name} (${acc.type} - ${acc.currency})", modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Bold)
                        }
                    }
                    items(matchedBills) { b ->
                        Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Text("Bill: ${b.title} (${FinancialEngine.formatMinor(b.amountMinor, b.currency)})", modifier = Modifier.padding(12.dp))
                        }
                    }
                    items(matchedGoals) { g ->
                        Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Text("Savings Goal: ${g.name} (${FinancialEngine.formatMinor(g.currentSavedMinor, g.currency)})", modifier = Modifier.padding(12.dp))
                        }
                    }
                    items(matchedDebts) { d ->
                        Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Text("Debt (${d.type}): ${d.personName} (${FinancialEngine.formatMinor(d.principalMinor, d.currency)})", modifier = Modifier.padding(12.dp))
                        }
                    }
                    items(matchedReceipts) { r ->
                        Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Text("Receipt: ${r.title} • ${r.merchantName}", modifier = Modifier.padding(12.dp))
                        }
                    }
                }
            }
        }
    }
}
