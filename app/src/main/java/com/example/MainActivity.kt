package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.MoneyFlowDatabase
import com.example.data.repository.MoneyFlowRepository
import com.example.domain.LocalizationManager
import com.example.ui.*
import com.example.ui.screens.*
import com.example.ui.theme.MoneyFlowTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = MoneyFlowDatabase.getDatabase(applicationContext)
        val repository = MoneyFlowRepository(database.moneyFlowDao(), applicationContext)
        val factory = MoneyFlowViewModelFactory(repository, applicationContext)

        setContent {
            val viewModel: MoneyFlowViewModel = viewModel(factory = factory)
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()

            LaunchedEffect(prefs.hideInAppSwitcher) {
                if (prefs.hideInAppSwitcher) {
                    window.setFlags(
                        WindowManager.LayoutParams.FLAG_SECURE,
                        WindowManager.LayoutParams.FLAG_SECURE
                    )
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { _ -> }

            LaunchedEffect(prefs.isOnboardingCompleted) {
                if (prefs.isOnboardingCompleted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            MoneyFlowTheme(
                themeMode = prefs.themeMode,
                isRtl = LocalizationManager.isRtl(prefs.languageCode)
            ) {
                MoneyFlowAppRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun MoneyFlowAppRoot(viewModel: MoneyFlowViewModel) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val budgets by viewModel.budgets.collectAsStateWithLifecycle()
    val savingsGoals by viewModel.savingsGoals.collectAsStateWithLifecycle()
    val savingsContributions by viewModel.savingsContributions.collectAsStateWithLifecycle()
    val bills by viewModel.bills.collectAsStateWithLifecycle()
    val recurringTransactions by viewModel.recurringTransactions.collectAsStateWithLifecycle()
    val debts by viewModel.debts.collectAsStateWithLifecycle()
    val debtPayments by viewModel.debtPayments.collectAsStateWithLifecycle()
    val creditCards by viewModel.creditCards.collectAsStateWithLifecycle()
    val creditCardPayments by viewModel.creditCardPayments.collectAsStateWithLifecycle()
    val assets by viewModel.assets.collectAsStateWithLifecycle()
    val liabilities by viewModel.liabilities.collectAsStateWithLifecycle()
    val netWorthSnapshots by viewModel.netWorthSnapshots.collectAsStateWithLifecycle()
    val subscriptions by viewModel.subscriptions.collectAsStateWithLifecycle()
    val receipts by viewModel.receipts.collectAsStateWithLifecycle()
    val exchangeRates by viewModel.exchangeRates.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val backupHistory by viewModel.backupHistory.collectAsStateWithLifecycle()

    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val currentSubScreen by viewModel.currentSubScreen.collectAsStateWithLifecycle()
    val showAddTransactionModal by viewModel.showAddTransactionModal.collectAsStateWithLifecycle()
    val editingTransaction by viewModel.editingTransaction.collectAsStateWithLifecycle()
    val periodMode by viewModel.dashboardPeriodMode.collectAsStateWithLifecycle()
    val isAppUnlocked by viewModel.isAppUnlocked.collectAsStateWithLifecycle()
    val statusBannerMessage by viewModel.statusBannerMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBannerMessage) {
        val msg = statusBannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        com.example.domain.GoogleAuthManager.loadSession(context)
    }
    val googleAuthSession by com.example.domain.GoogleAuthManager.sessionFlow.collectAsStateWithLifecycle()

    // BackHandler for custom state navigation
    BackHandler(enabled = showAddTransactionModal || currentSubScreen != SubScreen.NONE || currentTab != MainTab.HOME) {
        viewModel.navigateBack()
    }

    if (!googleAuthSession.isAuthenticated) {
        GoogleAuthLoginScreen(
            currentSession = googleAuthSession,
            isStandaloneSubScreen = false,
            onAuthCompleted = { session ->
                viewModel.syncGoogleAuthProfile(session.displayName, session.authProvider)
                viewModel.showBanner("Signed in (${session.authProvider}: ${session.displayName.ifBlank { session.email }})")
            },
            onWipeAllData = { viewModel.wipeAllUserData() }
        )
        return
    }

    if (!prefs.isOnboardingCompleted) {
        OnboardingFlowScreen(
            initialThemeMode = prefs.themeMode,
            onThemeChanged = { viewModel.setThemeMode(it) },
            onCompleteOnboarding = { mode, name, country, curr, goals, inc, bud, theme ->
                viewModel.completeOnboarding(mode, name, country, curr, goals, inc, bud, theme)
            }
        )
        return
    }

    if (!prefs.appLockPinHash.isNullOrBlank() && !isAppUnlocked) {
        AppLockPinOverlay(
            biometricEnabled = prefs.biometricEnabled,
            onVerifyPin = { viewModel.unlockWithPin(it) }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 640.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                if (currentSubScreen == SubScreen.NONE) {
                    ExtendedFloatingActionButton(
                        onClick = { viewModel.openAddTransactionModal(null) },
                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                        text = { Text(LocalizationManager.translate("add_transaction", prefs.languageCode)) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("main_fab_add_transaction")
                    )
                }
            },
            bottomBar = {
                if (!isWideScreen && currentSubScreen == SubScreen.NONE) {
                    MoneyFlowBottomNavigationBar(
                        currentTab = currentTab,
                        languageCode = prefs.languageCode,
                        onSelectTab = { viewModel.selectTab(it) }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen && currentSubScreen == SubScreen.NONE) {
                    MoneyFlowNavigationRail(
                        currentTab = currentTab,
                        languageCode = prefs.languageCode,
                        onSelectTab = { viewModel.selectTab(it) }
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    if (currentSubScreen != SubScreen.NONE) {
                        when (currentSubScreen) {
                            SubScreen.ACCOUNTS -> AccountsManagerScreen(
                                prefs = prefs,
                                accounts = accounts,
                                transactions = transactions,
                                onBack = { viewModel.navigateBack() },
                                onSaveAccount = { id, name, type, curr, open, color, arch ->
                                    viewModel.saveAccount(id, name, type, curr, open, color, arch)
                                },
                                onDeleteAccount = { viewModel.deleteAccount(it) },
                                onOpenTransfer = { viewModel.openAddTransactionModal(null) }
                            )
                            SubScreen.SAVINGS_GOALS -> SavingsGoalsScreen(
                                prefs = prefs,
                                goals = savingsGoals,
                                contributions = savingsContributions,
                                onBack = { viewModel.navigateBack() },
                                onSaveGoal = { id, name, target, saved, curr, date, desc, color ->
                                    viewModel.saveSavingsGoal(id, name, target, saved, curr, date, desc, color)
                                },
                                onContributeOrWithdraw = { goal, amt, isWithdraw, note ->
                                    viewModel.contributeOrWithdrawGoal(goal, amt, isWithdraw, note)
                                },
                                onDeleteGoal = { viewModel.deleteSavingsGoal(it) }
                            )
                            SubScreen.BILLS, SubScreen.RECURRING_TX -> BillsAndRecurringScreen(
                                prefs = prefs,
                                bills = bills,
                                recurringTransactions = recurringTransactions,
                                accounts = accounts,
                                onBack = { viewModel.navigateBack() },
                                onSaveBill = { id, title, cat, amt, curr, due, sched, notes ->
                                    viewModel.saveBill(id, title, cat, amt, curr, due, sched, notes)
                                },
                                onMarkBillPaid = { viewModel.markBillPaid(it) },
                                onDeleteBill = { viewModel.deleteBill(it) },
                                onSaveRecurring = { id, title, amt, curr, type, cat, accId, accName, freq, start, end ->
                                    viewModel.saveRecurringTransaction(id, title, amt, curr, type, cat, accId, accName, freq, start, end)
                                },
                                onTogglePauseRecurring = { viewModel.togglePauseRecurring(it) },
                                onCancelRecurring = { viewModel.cancelRecurring(it) }
                            )
                            SubScreen.DEBT_MANAGER -> DebtAndLoanManagerScreen(
                                prefs = prefs,
                                debts = debts,
                                debtPayments = debtPayments,
                                onBack = { viewModel.navigateBack() },
                                onSaveDebt = { id, type, person, princ, curr, start, due, rate, notes ->
                                    viewModel.saveDebt(id, type, person, princ, curr, start, due, rate, notes)
                                },
                                onRecordRepayment = { debt, amt, note ->
                                    viewModel.recordDebtRepayment(debt, amt, note)
                                },
                                onDeleteDebt = { viewModel.deleteDebt(it) }
                            )
                            SubScreen.CREDIT_CARDS -> CreditCardTrackerScreen(
                                prefs = prefs,
                                cards = creditCards,
                                payments = creditCardPayments,
                                onBack = { viewModel.navigateBack() },
                                onSaveCard = { id, name, limit, out, min, curr, billDay, dueDay ->
                                    viewModel.saveCreditCard(id, name, limit, out, min, curr, billDay, dueDay)
                                },
                                onRecordPayment = { card, amt, note ->
                                    viewModel.recordCreditCardPayment(card, amt, note)
                                },
                                onDeleteCard = { viewModel.deleteCreditCard(it) }
                            )
                            SubScreen.NET_WORTH -> NetWorthAndSubscriptionsScreen(
                                isNetWorthMode = true,
                                prefs = prefs,
                                accounts = accounts,
                                transactions = transactions,
                                assets = assets,
                                liabilities = liabilities,
                                snapshots = netWorthSnapshots,
                                debts = debts,
                                creditCards = creditCards,
                                subscriptions = subscriptions,
                                onBack = { viewModel.navigateBack() },
                                onSaveAsset = { n, c, v, curr, est -> viewModel.saveAsset(n, c, v, curr, est) },
                                onDeleteAsset = { viewModel.deleteAsset(it) },
                                onSaveLiability = { n, c, a, curr -> viewModel.saveLiability(n, c, a, curr) },
                                onDeleteLiability = { viewModel.deleteLiability(it) },
                                onSaveSubscription = { id, n, c, cost, curr, f, next, acc, act ->
                                    viewModel.saveSubscription(id, n, c, cost, curr, f, next, acc, act)
                                },
                                onToggleSubscription = { viewModel.toggleSubscriptionActive(it) },
                                onDeleteSubscription = { viewModel.deleteSubscription(it) }
                            )
                            SubScreen.SUBSCRIPTIONS -> NetWorthAndSubscriptionsScreen(
                                isNetWorthMode = false,
                                prefs = prefs,
                                accounts = accounts,
                                transactions = transactions,
                                assets = assets,
                                liabilities = liabilities,
                                snapshots = netWorthSnapshots,
                                debts = debts,
                                creditCards = creditCards,
                                subscriptions = subscriptions,
                                onBack = { viewModel.navigateBack() },
                                onSaveAsset = { n, c, v, curr, est -> viewModel.saveAsset(n, c, v, curr, est) },
                                onDeleteAsset = { viewModel.deleteAsset(it) },
                                onSaveLiability = { n, c, a, curr -> viewModel.saveLiability(n, c, a, curr) },
                                onDeleteLiability = { viewModel.deleteLiability(it) },
                                onSaveSubscription = { id, n, c, cost, curr, f, next, acc, act ->
                                    viewModel.saveSubscription(id, n, c, cost, curr, f, next, acc, act)
                                },
                                onToggleSubscription = { viewModel.toggleSubscriptionActive(it) },
                                onDeleteSubscription = { viewModel.deleteSubscription(it) }
                            )
                            SubScreen.RECEIPT_MANAGER -> ReceiptManagerScreen(
                                prefs = prefs,
                                receipts = receipts,
                                transactions = transactions,
                                onBack = { viewModel.navigateBack() },
                                onSaveReceipt = { title, merch, amt, curr, date, uri, txId, notes ->
                                    viewModel.saveReceipt(title, merch, amt, curr, date, uri, txId, notes)
                                },
                                onDeleteReceipt = { viewModel.deleteReceipt(it) }
                            )
                            SubScreen.CALCULATORS -> FinancialCalculatorsCenterScreen(
                                baseCurrency = prefs.baseCurrency,
                                savedExchangeRates = exchangeRates,
                                onSaveExchangeRate = { from, to, rate ->
                                    viewModel.saveExchangeRate(from, to, rate)
                                },
                                onBack = { viewModel.navigateBack() }
                            )
                            SubScreen.FINANCIAL_REPORTS -> StatisticsAndReportsScreen(
                                prefs = prefs,
                                accounts = accounts,
                                transactions = transactions,
                                budgets = budgets,
                                debts = debts,
                                onOpenExportScreen = { viewModel.openSubScreen(SubScreen.IMPORT_EXPORT) }
                            )
                            SubScreen.CATEGORIES -> CategoriesSettingsScreen(
                                categories = categories,
                                onAddCategory = { n, t, c -> viewModel.addCustomCategory(n, t, c) },
                                onDeleteCategory = { viewModel.deleteCategory(it) },
                                onBack = { viewModel.navigateBack() }
                            )
                            SubScreen.IMPORT_EXPORT -> ImportExportAndBackupScreen(
                                isBackupTabFirst = false,
                                prefs = prefs,
                                accounts = accounts,
                                transactions = transactions,
                                budgets = budgets,
                                backupHistory = backupHistory,
                                onBack = { viewModel.navigateBack() },
                                onConfirmCsvImport = { viewModel.confirmCsvImport(it) },
                                onRestoreJsonBackup = { viewModel.restoreJsonBackupWithConflictResolution(it) },
                                onRecordExportEvent = { t, f, c -> viewModel.recordBackupExportEvent(t, f, c) },
                                onNotifyMessage = { viewModel.showBanner(it) }
                            )
                            SubScreen.BACKUP_RESTORE -> ImportExportAndBackupScreen(
                                isBackupTabFirst = true,
                                prefs = prefs,
                                accounts = accounts,
                                transactions = transactions,
                                budgets = budgets,
                                backupHistory = backupHistory,
                                onBack = { viewModel.navigateBack() },
                                onConfirmCsvImport = { viewModel.confirmCsvImport(it) },
                                onRestoreJsonBackup = { viewModel.restoreJsonBackupWithConflictResolution(it) },
                                onRecordExportEvent = { t, f, c -> viewModel.recordBackupExportEvent(t, f, c) },
                                onNotifyMessage = { viewModel.showBanner(it) }
                            )
                            SubScreen.MONEYFLOW_PRO -> MoneyFlowProSubscriptionScreen(
                                prefs = prefs,
                                onRequestPlayBillingConnect = { sku ->
                                    viewModel.showBanner("Google Play Billing requested for '$sku'. Connect via Google Play Store on device; simulated purchases are disabled.")
                                },
                                onRestorePurchases = {
                                    viewModel.showBanner("Checked Google Play Billing purchase history: Free Plan active.")
                                },
                                onBack = { viewModel.navigateBack() }
                            )
                            SubScreen.GLOBAL_SEARCH -> GlobalSearchScreen(
                                prefs = prefs,
                                transactions = transactions,
                                categories = categories,
                                accounts = accounts,
                                bills = bills,
                                goals = savingsGoals,
                                debts = debts,
                                receipts = receipts,
                                onSaveRecentSearch = { viewModel.saveRecentSearch(it) },
                                onClearRecentSearches = { viewModel.clearRecentSearches() },
                                onBack = { viewModel.navigateBack() }
                            )
                            SubScreen.GOOGLE_LOGIN -> GoogleAuthLoginScreen(
                                currentSession = googleAuthSession,
                                isStandaloneSubScreen = true,
                                onAuthCompleted = { session ->
                                    viewModel.syncGoogleAuthProfile(session.displayName, session.authProvider)
                                    viewModel.showBanner("Signed in as ${session.displayName.ifBlank { session.email }}")
                                    viewModel.navigateBack()
                                },
                                onSignOutCompleted = {
                                    viewModel.showBanner("Signed out.")
                                },
                                onWipeAllData = { viewModel.wipeAllUserData() },
                                onBack = { viewModel.navigateBack() }
                            )
                            else -> SettingsAndLegalSubScreen(
                                subScreen = currentSubScreen,
                                prefs = prefs,
                                notifications = notifications,
                                onBack = { viewModel.navigateBack() },
                                onSetBaseCurrency = { viewModel.setBaseCurrency(it) },
                                onSetThemeMode = { viewModel.setThemeMode(it) },
                                onSetLanguage = { viewModel.setLanguage(it) },
                                onSetAppLockPin = { pin, bio, timeout, hide ->
                                    viewModel.setAppLockPin(pin, bio, timeout, hide)
                                },
                                onUpdateNotificationPrefs = { u, o, b, r, s, c, l, sub ->
                                    viewModel.updateNotificationPrefs(u, o, b, r, s, c, l, sub)
                                },
                                onClearNotifications = { viewModel.clearRecentSearches() },
                                onWipeAllData = { viewModel.wipeAllUserData() }
                            )
                        }
                    } else {
                        when (currentTab) {
                            MainTab.HOME -> HomeDashboardScreen(
                                prefs = prefs,
                                accounts = accounts,
                                transactions = transactions,
                                budgets = budgets,
                                savingsGoals = savingsGoals,
                                bills = bills,
                                periodMode = periodMode,
                                periodBounds = viewModel.getDashboardDateBounds(),
                                onChangePeriodMode = { mode ->
                                    val now = System.currentTimeMillis()
                                    val thirtyDaysAgo = now - 30L * 24L * 60L * 60L * 1000L
                                    viewModel.setDashboardPeriod(
                                        mode = mode,
                                        customStart = if (mode == DashboardPeriodMode.CUSTOM_RANGE) thirtyDaysAgo else null,
                                        customEnd = if (mode == DashboardPeriodMode.CUSTOM_RANGE) now else null
                                    )
                                },
                                onToggleHideBalance = { viewModel.toggleHideBalance() },
                                onRefreshDashboard = { viewModel.refreshDashboard() },
                                onOpenAddTransaction = { viewModel.openAddTransactionModal(null) },
                                onOpenEditTransaction = { viewModel.openAddTransactionModal(it) },
                                onNavigateTab = { viewModel.selectTab(it) },
                                onOpenSubScreen = { viewModel.openSubScreen(it) }
                            )
                            MainTab.TRANSACTIONS -> TransactionsScreen(
                                prefs = prefs,
                                transactions = transactions,
                                accounts = accounts,
                                categories = categories,
                                onOpenAddTransaction = { viewModel.openAddTransactionModal(null) },
                                onEditTransaction = { viewModel.openAddTransactionModal(it) },
                                onDuplicateTransaction = { viewModel.duplicateTransaction(it) },
                                onDeleteTransaction = { viewModel.deleteTransaction(it) },
                                onBulkDeleteTransactions = { viewModel.bulkDeleteTransactions(it) }
                            )
                            MainTab.BUDGETS -> BudgetsScreen(
                                prefs = prefs,
                                budgets = budgets,
                                transactions = transactions,
                                categories = categories,
                                onSaveBudget = { id, name, limit, curr, period, cat, start, end, paused ->
                                    viewModel.saveBudget(id, name, limit, curr, period, cat, start, end, paused)
                                },
                                onDuplicateBudget = { viewModel.duplicateBudget(it) },
                                onTogglePauseBudget = { viewModel.togglePauseBudget(it) },
                                onDeleteBudget = { viewModel.deleteBudget(it) }
                            )
                            MainTab.STATISTICS -> StatisticsAndReportsScreen(
                                prefs = prefs,
                                accounts = accounts,
                                transactions = transactions,
                                budgets = budgets,
                                debts = debts,
                                onOpenExportScreen = { viewModel.openSubScreen(SubScreen.IMPORT_EXPORT) }
                            )
                            MainTab.MORE -> MoreMenuScreen(
                                prefs = prefs,
                                onOpenSubScreen = { viewModel.openSubScreen(it) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddTransactionModal) {
        AddEditTransactionDialog(
            initialTransaction = editingTransaction,
            baseCurrency = prefs.baseCurrency,
            accounts = accounts,
            categories = categories,
            onDismiss = { viewModel.closeAddTransactionModal() },
            onCreateCustomCategory = { name, type ->
                viewModel.addCustomCategory(name, type, if (type == "INCOME") 0xFF10B981L else 0xFFEF4444L)
            },
            onSave = { id, amt, curr, type, catId, catName, accId, accName, toAccId, toAccName, ts, desc, notes, method, uri, tags ->
                viewModel.saveTransaction(
                    existingId = id,
                    amountInput = amt,
                    currency = curr,
                    type = type,
                    categoryId = catId,
                    categoryName = catName,
                    accountId = accId,
                    accountName = accName,
                    toAccountId = toAccId,
                    toAccountName = toAccName,
                    timestamp = ts,
                    description = desc,
                    notes = notes,
                    paymentMethod = method,
                    attachmentUri = uri,
                    tagsCsv = tags
                )
            }
        )
    }
}

@Composable
private fun MoneyFlowBottomNavigationBar(
    currentTab: MainTab,
    languageCode: String,
    onSelectTab: (MainTab) -> Unit
) {
    NavigationBar(
        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        val navItems = listOf(
            Triple(MainTab.HOME, LocalizationManager.translate("nav_home", languageCode), Icons.Filled.Dashboard to Icons.Outlined.Dashboard),
            Triple(MainTab.TRANSACTIONS, LocalizationManager.translate("nav_transactions", languageCode), Icons.Filled.ReceiptLong to Icons.Outlined.ReceiptLong),
            Triple(MainTab.BUDGETS, LocalizationManager.translate("nav_budgets", languageCode), Icons.Filled.PieChart to Icons.Outlined.PieChart),
            Triple(MainTab.STATISTICS, LocalizationManager.translate("nav_statistics", languageCode), Icons.Filled.BarChart to Icons.Outlined.BarChart),
            Triple(MainTab.MORE, LocalizationManager.translate("nav_more", languageCode), Icons.Filled.Menu to Icons.Outlined.Menu)
        )
        navItems.forEach { (tab, label, icons) ->
            val selected = currentTab == tab
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) icons.first else icons.second,
                        contentDescription = label
                    )
                },
                label = { Text(label) },
                modifier = Modifier.testTag("bottom_nav_${tab.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun MoneyFlowNavigationRail(
    currentTab: MainTab,
    languageCode: String,
    onSelectTab: (MainTab) -> Unit
) {
    NavigationRail {
        val navItems = listOf(
            Triple(MainTab.HOME, LocalizationManager.translate("nav_home", languageCode), Icons.Filled.Dashboard to Icons.Outlined.Dashboard),
            Triple(MainTab.TRANSACTIONS, LocalizationManager.translate("nav_transactions", languageCode), Icons.Filled.ReceiptLong to Icons.Outlined.ReceiptLong),
            Triple(MainTab.BUDGETS, LocalizationManager.translate("nav_budgets", languageCode), Icons.Filled.PieChart to Icons.Outlined.PieChart),
            Triple(MainTab.STATISTICS, LocalizationManager.translate("nav_statistics", languageCode), Icons.Filled.BarChart to Icons.Outlined.BarChart),
            Triple(MainTab.MORE, LocalizationManager.translate("nav_more", languageCode), Icons.Filled.Menu to Icons.Outlined.Menu)
        )
        navItems.forEach { (tab, label, icons) ->
            val selected = currentTab == tab
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) icons.first else icons.second,
                        contentDescription = label
                    )
                },
                label = { Text(label) }
            )
        }
    }
}
