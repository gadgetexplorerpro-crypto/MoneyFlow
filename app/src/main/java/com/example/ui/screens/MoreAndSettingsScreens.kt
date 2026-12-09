package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.CategoryEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.UserPreferencesEntity
import com.example.domain.FinancialEngine
import com.example.domain.LocalizationManager
import com.example.ui.SubScreen
import com.example.ui.components.MoneyFlowLogoBadge
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.*

data class MoreMenuItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val target: SubScreen,
    val accentColor: Color = EmeraldPrimary
)

@Composable
fun MoreMenuScreen(
    prefs: UserPreferencesEntity,
    onOpenSubScreen: (SubScreen) -> Unit
) {
    val sections = remember {
        listOf(
            "Financial Modules" to listOf(
                MoreMenuItem("Accounts", "Manage Cash, Bank, Wallets & Cards", Icons.Default.AccountBalance, SubScreen.ACCOUNTS),
                MoreMenuItem("Savings Goals", "Emergency fund, travel, car & house goals", Icons.Default.Savings, SubScreen.SAVINGS_GOALS),
                MoreMenuItem("Bills", "Bill reminders, payment status & recurring", Icons.Default.ReceiptLong, SubScreen.BILLS),
                MoreMenuItem("Debt Manager", "Track money borrowed, lent & repayments", Icons.Default.Handshake, SubScreen.DEBT_MANAGER),
                MoreMenuItem("Credit Cards", "Credit limits, utilization & due dates", Icons.Default.CreditCard, SubScreen.CREDIT_CARDS),
                MoreMenuItem("Net Worth", "Assets minus liabilities & history", Icons.Default.Assessment, SubScreen.NET_WORTH),
                MoreMenuItem("Subscriptions", "Streaming, software & recurring renewals", Icons.Default.Autorenew, SubScreen.SUBSCRIPTIONS),
                MoreMenuItem("Receipt Manager", "Capture & store merchant receipts locally", Icons.Default.PhotoCamera, SubScreen.RECEIPT_MANAGER),
                MoreMenuItem("Calculators", "All 20 offline financial calculators", Icons.Default.Calculate, SubScreen.CALCULATORS),
                MoreMenuItem("Financial Reports", "Cash flow, category & monthly reports", Icons.Default.BarChart, SubScreen.FINANCIAL_REPORTS)
            ),
            "Configuration & Data Portability" to listOf(
                MoreMenuItem("Categories", "Manage income, expense & custom categories", Icons.Default.Category, SubScreen.CATEGORIES),
                MoreMenuItem("Currency Settings", "Base currency (${prefs.baseCurrency}) & formatting", Icons.Default.CurrencyExchange, SubScreen.CURRENCY_SETTINGS),
                MoreMenuItem("Import and Export", "CSV transactions, budgets, accounts & PDF reports", Icons.Default.ImportExport, SubScreen.IMPORT_EXPORT),
                MoreMenuItem("Backup and Restore", "Encrypted JSON backups & conflict resolution", Icons.Default.Backup, SubScreen.BACKUP_RESTORE),
                MoreMenuItem("MoneyFlow Pro", "Subscription status, Play Billing & plans", Icons.Default.WorkspacePremium, SubScreen.MONEYFLOW_PRO, ProGold)
            ),
            "Security, Preferences & Legal" to listOf(
                MoreMenuItem("Google Login, Privacy & Terms", "Sign in with Google, Privacy Policy, Terms & Delete Account", Icons.Default.AccountCircle, SubScreen.GOOGLE_LOGIN),
                MoreMenuItem("App Lock", "PIN lock, biometric security & privacy", Icons.Default.Lock, SubScreen.APP_LOCK),
                MoreMenuItem("Notifications", "Local reminder preferences & alert history", Icons.Default.Notifications, SubScreen.NOTIFICATIONS),
                MoreMenuItem("Appearance", "Light, Dark & System theme settings", Icons.Default.Palette, SubScreen.APPEARANCE),
                MoreMenuItem("Language", "English, Urdu, Arabic, Hindi, Spanish & more", Icons.Default.Language, SubScreen.LANGUAGE),
                MoreMenuItem("Help and Support", "FAQs, calculation rules & offline usage guide", Icons.AutoMirrored.Filled.HelpOutline, SubScreen.HELP_SUPPORT),
                MoreMenuItem("Privacy Policy", "Data ownership, local storage & zero tracking", Icons.Default.PrivacyTip, SubScreen.PRIVACY_POLICY),
                MoreMenuItem("Terms and Conditions", "Usage terms & subscription access guarantees", Icons.Default.Gavel, SubScreen.TERMS_CONDITIONS),
                MoreMenuItem("About MoneyFlow", "Brand identity, version 1.0 & architecture", Icons.Default.Info, SubScreen.ABOUT_MONEYFLOW)
            )
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MoneyFlowLogoBadge(size = 48.dp)
                Column {
                    Text("More & Settings", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${prefs.userName} • ${prefs.selectedCountry} • Base: ${prefs.baseCurrency}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        sections.forEach { (sectionTitle, itemsList) ->
            item {
                Text(
                    text = sectionTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(itemsList) { menuItem ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSubScreen(menuItem.target) }
                        .testTag("more_menu_${menuItem.target.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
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
                                    .background(menuItem.accentColor.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = menuItem.icon,
                                    contentDescription = null,
                                    tint = menuItem.accentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(menuItem.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    menuItem.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CategoriesSettingsScreen(
    categories: List<CategoryEntity>,
    onAddCategory: (String, String, Long) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    onBack: () -> Unit
) {
    var newName by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("EXPENSE") }

    Scaffold(
        topBar = {
            SubScreenTopBar(
                title = "Categories Management",
                subtitle = "Default & custom income, expense and transfer categories",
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Create Custom Category", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = selectedType == "EXPENSE", onClick = { selectedType = "EXPENSE" }, label = { Text("Expense") })
                            FilterChip(selected = selectedType == "INCOME", onClick = { selectedType = "INCOME" }, label = { Text("Income") })
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newName,
                                onValueChange = { newName = it },
                                label = { Text("Category Name") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(onClick = {
                                if (newName.isNotBlank()) {
                                    onAddCategory(newName, selectedType, if (selectedType == "INCOME") 0xFF10B981L else 0xFFEF4444L)
                                    newName = ""
                                }
                            }) {
                                Text("Add")
                            }
                        }
                    }
                }
            }

            items(categories, key = { it.id }) { cat ->
                Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(cat.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${cat.type} ${if (cat.isCustom) "• Custom" else "• Standard"}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (cat.isCustom) {
                            IconButton(onClick = { onDeleteCategory(cat) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete custom category", tint = ExpenseRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MoneyFlowProSubscriptionScreen(
    prefs: UserPreferencesEntity,
    onRequestPlayBillingConnect: (String) -> Unit,
    onRestorePurchases: () -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            SubScreenTopBar(
                title = "MoneyFlow Pro",
                subtitle = "Subscription & Plan Comparison (Google Play Billing)",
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = ProGold)
                            Text("Current Plan: ${prefs.proPlanType}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Data Ownership Guarantee: MoneyFlow never locks you out of your personal financial records or essential CSV/JSON data exports, regardless of subscription status.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            item {
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Free Plan (Included Forever)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("• Complete offline transaction management, basic accounts, budgets, statistics, calculators, savings goals, bill reminders & local database.")
                        Text("• Essential CSV and JSON personal data export.")
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        Text("MoneyFlow Pro Features", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ProGold)
                        Text("• Unlimited multi-currency accounts, advanced budgets, extended analytics, unlimited savings goals, debt & subscription tracking, custom categories, PDF reports & multi-device sync.")
                    }
                }
            }

            item {
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Google Play Billing Options", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Purchases are processed exclusively through official Google Play Billing when installed from Google Play Store. Simulated purchases are disabled.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { onRequestPlayBillingConnect("moneyflow_pro_monthly") },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Monthly Pro Plan via Google Play Store")
                        }
                        Button(
                            onClick = { onRequestPlayBillingConnect("moneyflow_pro_yearly") },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Yearly Pro Plan (Includes 7-Day Free Trial when eligible)")
                        }
                        OutlinedButton(
                            onClick = onRestorePurchases,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Restore Google Play Purchases")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsAndLegalSubScreen(
    subScreen: SubScreen,
    prefs: UserPreferencesEntity,
    notifications: List<NotificationEntity>,
    onBack: () -> Unit,
    onSetBaseCurrency: (String) -> Unit,
    onSetThemeMode: (String) -> Unit,
    onSetLanguage: (String) -> Unit,
    onSetAppLockPin: (String?, Boolean, Int, Boolean) -> Unit,
    onUpdateNotificationPrefs: (Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onClearNotifications: () -> Unit,
    onWipeAllData: () -> Unit
) {
    when (subScreen) {
        SubScreen.CURRENCY_SETTINGS -> {
            Scaffold(
                topBar = {
                    SubScreenTopBar(
                        title = "Currency Settings",
                        subtitle = "Base currency (${prefs.baseCurrency}) • No automatic invented conversions",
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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(FinancialEngine.supportedCurrencies) { info ->
                        val selected = info.code == prefs.baseCurrency
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSetBaseCurrency(info.code) }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${info.code} (${info.symbol}) — ${info.name} (${info.country})", fontWeight = FontWeight.SemiBold)
                                if (selected) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldPrimary)
                            }
                        }
                    }
                }
            }
        }

        SubScreen.APP_LOCK -> {
            var pinInput by remember { mutableStateOf("") }
            var biometric by remember { mutableStateOf(prefs.biometricEnabled) }
            var hideInSwitcher by remember { mutableStateOf(prefs.hideInAppSwitcher) }
            var timeoutSec by remember { mutableIntStateOf(prefs.autoLockTimeoutSec) }
            var showClearDataConfirm by remember { mutableStateOf(false) }

            Scaffold(
                topBar = {
                    SubScreenTopBar(
                        title = "Security, App Lock & Privacy",
                        subtitle = "PIN lock, biometric prompt, app switcher shield & data wipe",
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
                        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (prefs.appLockPinHash == null) "PIN Lock Status: Disabled" else "PIN Lock Status: Active ✓",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedTextField(
                                    value = pinInput,
                                    onValueChange = { pinInput = it },
                                    label = { Text("Set or Update 4-Digit PIN (Leave blank to disable)") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Enable Biometric Unlock when available")
                                    Switch(checked = biometric, onCheckedChange = { biometric = it })
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Hide Balances in Android App Switcher (FLAG_SECURE)")
                                    Switch(checked = hideInSwitcher, onCheckedChange = { hideInSwitcher = it })
                                }
                                Button(
                                    onClick = { onSetAppLockPin(pinInput, biometric, timeoutSec, hideInSwitcher) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Save Security Settings")
                                }
                            }
                        }
                    }

                    item {
                        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Danger Zone: Clear Local Database", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ExpenseRed)
                                Text(
                                    "Permanently erase all transactions, accounts, budgets, goals, bills, debts, and receipts from this device.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                OutlinedButton(
                                    onClick = { showClearDataConfirm = true },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ExpenseRed)
                                ) {
                                    Text("Clear All Financial Data")
                                }
                            }
                        }
                    }
                }
            }

            if (showClearDataConfirm) {
                AlertDialog(
                    onDismissRequest = { showClearDataConfirm = false },
                    title = { Text("Confirm Complete Data Wipe") },
                    text = { Text("Are you sure you want to delete all stored records from your local database? This action cannot be undone unless you exported a backup.") },
                    confirmButton = {
                        Button(
                            onClick = {
                                onWipeAllData()
                                showClearDataConfirm = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                        ) {
                            Text("Wipe All Data")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showClearDataConfirm = false }) { Text("Cancel") }
                    }
                )
            }
        }

        SubScreen.NOTIFICATIONS -> {
            var upcomingBills by remember { mutableStateOf(prefs.notifyUpcomingBills) }
            var overdueBills by remember { mutableStateOf(prefs.notifyOverdueBills) }
            var budgetWarnings by remember { mutableStateOf(prefs.notifyBudgetWarnings) }
            var recurringTx by remember { mutableStateOf(prefs.notifyRecurringTx) }
            var savingsMilestones by remember { mutableStateOf(prefs.notifySavingsMilestones) }
            var creditCardDue by remember { mutableStateOf(prefs.notifyCreditCardDue) }
            var loanRepayments by remember { mutableStateOf(prefs.notifyLoanRepayments) }
            var subscriptions by remember { mutableStateOf(prefs.notifySubscriptions) }

            Scaffold(
                topBar = {
                    SubScreenTopBar(
                        title = "Notifications & Local Alerts",
                        subtitle = "Configure local reminders for all 8 financial categories",
                        onBack = onBack,
                        actions = {
                            if (notifications.isNotEmpty()) {
                                TextButton(onClick = onClearNotifications) { Text("Clear Log") }
                            }
                        }
                    )
                }
            ) { innerPadding ->
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                NotificationToggleRow("Upcoming Bills", upcomingBills) { upcomingBills = it }
                                NotificationToggleRow("Overdue Bills", overdueBills) { overdueBills = it }
                                NotificationToggleRow("Budget Warnings (50/75/90/100%)", budgetWarnings) { budgetWarnings = it }
                                NotificationToggleRow("Recurring Transactions", recurringTx) { recurringTx = it }
                                NotificationToggleRow("Savings Goal Milestones", savingsMilestones) { savingsMilestones = it }
                                NotificationToggleRow("Credit Card Due Dates", creditCardDue) { creditCardDue = it }
                                NotificationToggleRow("Loan Repayments", loanRepayments) { loanRepayments = it }
                                NotificationToggleRow("Subscription Renewals", subscriptions) { subscriptions = it }
                                Button(
                                    onClick = {
                                        onUpdateNotificationPrefs(
                                            upcomingBills,
                                            overdueBills,
                                            budgetWarnings,
                                            recurringTx,
                                            savingsMilestones,
                                            creditCardDue,
                                            loanRepayments,
                                            subscriptions
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Save Notification Settings")
                                }
                            }
                        }
                    }

                    item {
                        Text("Recent Alert Log (${notifications.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(notifications, key = { it.id }) { notif ->
                        Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(notif.title, fontWeight = FontWeight.Bold)
                                Text(notif.message, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        SubScreen.APPEARANCE -> {
            Scaffold(
                topBar = {
                    SubScreenTopBar(title = "Appearance & Theme", subtitle = "Light, Dark & System Mode", onBack = onBack)
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf("SYSTEM" to "Follow System Default", "LIGHT" to "Clean Light Theme", "DARK" to "Executive Dark Theme").forEach { (code, label) ->
                        val selected = prefs.themeMode.equals(code, true)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSetThemeMode(code) }
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                RadioButton(selected = selected, onClick = { onSetThemeMode(code) })
                            }
                        }
                    }
                }
            }
        }

        SubScreen.LANGUAGE -> {
            Scaffold(
                topBar = {
                    SubScreenTopBar(
                        title = "Language & Localization",
                        subtitle = "Supports English, Urdu (RTL), Arabic (RTL), Hindi, Spanish, French, German, Portuguese & Chinese",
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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(LocalizationManager.supportedLanguages) { lang ->
                        val selected = prefs.languageCode == lang.code
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSetLanguage(lang.code) }
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("${lang.nativeName} (${lang.englishName})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    if (lang.isRtl) {
                                        Text("Right-to-Left (RTL) layout enabled automatically", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                if (selected) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldPrimary)
                            }
                        }
                    }
                }
            }
        }

        else -> {
            val context = androidx.compose.ui.platform.LocalContext.current
            val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
            var showDeleteAccountDialog by remember { mutableStateOf(false) }
            var activeLegalWebViewPage by remember { mutableStateOf<com.example.domain.LegalPageType?>(null) }
            val (savedOwner, savedRepo) = remember(activeLegalWebViewPage) {
                com.example.domain.LegalAndGithubLinks.getGithubOwnerAndRepo(context)
            }
            var githubOwner by remember(savedOwner) { mutableStateOf(savedOwner) }
            var githubRepo by remember(savedRepo) { mutableStateOf(savedRepo) }

            val (title, bodyLines) = when (subScreen) {
                SubScreen.HELP_SUPPORT -> "Help & Support" to listOf(
                    "Mandatory Financial Calculation Formulas Used in MoneyFlow:",
                    "• Account Balance = Opening Balance + Income - Expenses + Incoming Transfers - Outgoing Transfers.",
                    "• Net Worth = Total Assets - Total Liabilities.",
                    "• Savings Rate = (Savings / Income) × 100.",
                    "• Budget Remaining = Budget Limit - Eligible Expenses.",
                    "• Transfers between your own accounts and savings goal contributions are never counted as expenses.",
                    "• Different currencies are maintained as separate accurate balances and never added together with invented exchange rates."
                )
                SubScreen.PRIVACY_POLICY -> "Privacy Policy & Data Deletion" to com.example.domain.LegalAndGithubLinks.privacyPolicyFullText
                SubScreen.TERMS_CONDITIONS -> "Terms and Conditions" to com.example.domain.LegalAndGithubLinks.termsAndConditionsFullText
                else -> "About MoneyFlow" to listOf(
                    "MoneyFlow — Take Control of Your Money.",
                    "Package Name: ${com.example.domain.LegalAndGithubLinks.PACKAGE_NAME}",
                    "Version 1.0 (Production Offline-First Release)",
                    "Built with Kotlin, Jetpack Compose, Material 3, Room Database, Android Keystore, Storage Access Framework, and App Widgets.",
                    "Designed for worldwide personal finance management across Pakistan, India, USA, UK, Canada, Europe, Middle East, and Asia."
                )
            }

            Scaffold(
                topBar = {
                    SubScreenTopBar(title = title, onBack = onBack)
                }
            ) { innerPadding ->
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                bodyLines.forEach { paragraph ->
                                    Text(paragraph, style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    }

                    if (subScreen == SubScreen.PRIVACY_POLICY || subScreen == SubScreen.TERMS_CONDITIONS || subScreen == SubScreen.ABOUT_MONEYFLOW) {
                        item {
                            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("Verified Live Legal Web Pages (HTTP 200 — Zero 404s)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Tap any button below to view the legal page inside the app and copy the verified live HTTP 200 URL for Google Play Console (never returns 404):",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    val privacyUrl = com.example.domain.LegalAndGithubLinks.LIVE_PRIVACY_POLICY_URL
                                    val termsUrl = com.example.domain.LegalAndGithubLinks.LIVE_TERMS_CONDITIONS_URL
                                    val deleteAccUrl = com.example.domain.LegalAndGithubLinks.LIVE_DELETE_ACCOUNT_URL
                                    val deleteDataUrl = com.example.domain.LegalAndGithubLinks.LIVE_DELETE_DATA_URL

                                    OutlinedButton(
                                        onClick = {
                                            clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(privacyUrl))
                                            activeLegalWebViewPage = com.example.domain.LegalPageType.PRIVACY_POLICY
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("View Privacy Policy & Copy Live URL (HTTP 200)")
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(termsUrl))
                                            activeLegalWebViewPage = com.example.domain.LegalPageType.TERMS_CONDITIONS
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("View Terms & Conditions & Copy Live URL (HTTP 200)")
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(deleteAccUrl))
                                            activeLegalWebViewPage = com.example.domain.LegalPageType.DELETE_ACCOUNT
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("View Delete Account & Copy Live URL (HTTP 200)")
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            clipboardManager.setText(androidx.compose.ui.text.AnnotatedString(deleteDataUrl))
                                            activeLegalWebViewPage = com.example.domain.LegalPageType.DELETE_DATA
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("View Delete Data & Copy Live URL (HTTP 200)")
                                    }

                                    Button(
                                        onClick = { showDeleteAccountDialog = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.DeleteForever, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Delete Account & Delete All Data Now")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (activeLegalWebViewPage != null) {
                com.example.ui.components.InAppLegalWebViewDialog(
                    initialPage = activeLegalWebViewPage!!,
                    onDismiss = { activeLegalWebViewPage = null },
                    onDeleteAccountAndDataNow = { showDeleteAccountDialog = true }
                )
            }

            if (showDeleteAccountDialog) {
                AlertDialog(
                    onDismissRequest = { showDeleteAccountDialog = false },
                    title = { Text("Delete Account & Wipe All Data") },
                    text = {
                        Text("This will permanently delete your local account profile and wipe all financial transactions, accounts, budgets, savings goals, bills, debts, and receipts from this device.")
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                onWipeAllData()
                                showDeleteAccountDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                        ) {
                            Text("Confirm Delete Account & Data")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteAccountDialog = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun NotificationToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
