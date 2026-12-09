package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.data.repository.MoneyFlowRepository
import com.example.domain.FinancialEngine
import com.example.util.ExportImportService
import com.example.util.ParsedCsvTransactionRow
import com.example.util.SecurityUtil
import com.example.widget.MoneyFlowWidgetProvider
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.Calendar

enum class MainTab {
    HOME,
    TRANSACTIONS,
    BUDGETS,
    STATISTICS,
    MORE
}

enum class SubScreen {
    NONE,
    ACCOUNTS,
    SAVINGS_GOALS,
    BILLS,
    RECURRING_TX,
    DEBT_MANAGER,
    CREDIT_CARDS,
    NET_WORTH,
    SUBSCRIPTIONS,
    RECEIPT_MANAGER,
    CALCULATORS,
    FINANCIAL_REPORTS,
    CATEGORIES,
    CURRENCY_SETTINGS,
    IMPORT_EXPORT,
    BACKUP_RESTORE,
    MONEYFLOW_PRO,
    APP_LOCK,
    NOTIFICATIONS,
    APPEARANCE,
    LANGUAGE,
    GLOBAL_SEARCH,
    GOOGLE_LOGIN,
    HELP_SUPPORT,
    PRIVACY_POLICY,
    TERMS_CONDITIONS,
    ABOUT_MONEYFLOW
}

enum class DashboardPeriodMode {
    CURRENT_MONTH,
    PREVIOUS_MONTH,
    CUSTOM_RANGE
}

class MoneyFlowViewModel(
    private val repository: MoneyFlowRepository,
    private val appContext: Context
) : ViewModel() {

    val preferences: StateFlow<UserPreferencesEntity> = repository.userPreferences
        .map { it ?: UserPreferencesEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferencesEntity())

    val accounts: StateFlow<List<AccountEntity>> = repository.accounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<CategoryEntity>> = repository.categories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactions: StateFlow<List<TransactionEntity>> = repository.transactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgets: StateFlow<List<BudgetEntity>> = repository.budgets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savingsGoals: StateFlow<List<SavingsGoalEntity>> = repository.savingsGoals
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savingsContributions: StateFlow<List<SavingsContributionEntity>> = repository.savingsContributions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bills: StateFlow<List<BillEntity>> = repository.bills
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val billPayments: StateFlow<List<BillPaymentEntity>> = repository.billPayments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recurringTransactions: StateFlow<List<RecurringTransactionEntity>> = repository.recurringTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val debts: StateFlow<List<DebtEntity>> = repository.debts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val debtPayments: StateFlow<List<DebtPaymentEntity>> = repository.debtPayments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val creditCards: StateFlow<List<CreditCardEntity>> = repository.creditCards
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val creditCardPayments: StateFlow<List<CreditCardPaymentEntity>> = repository.creditCardPayments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val assets: StateFlow<List<AssetEntity>> = repository.assets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val liabilities: StateFlow<List<LiabilityEntity>> = repository.liabilities
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val netWorthSnapshots: StateFlow<List<NetWorthSnapshotEntity>> = repository.netWorthSnapshots
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subscriptions: StateFlow<List<SubscriptionEntity>> = repository.subscriptions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val receipts: StateFlow<List<ReceiptEntity>> = repository.receipts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tags: StateFlow<List<TagEntity>> = repository.tags
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val exchangeRates: StateFlow<List<ExchangeRateEntity>> = repository.exchangeRates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<NotificationEntity>> = repository.notifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val backupHistory: StateFlow<List<BackupHistoryEntity>> = repository.backupHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentTab = MutableStateFlow(MainTab.HOME)
    val currentTab: StateFlow<MainTab> = _currentTab.asStateFlow()

    private val _currentSubScreen = MutableStateFlow(SubScreen.NONE)
    val currentSubScreen: StateFlow<SubScreen> = _currentSubScreen.asStateFlow()

    private val _showAddTransactionModal = MutableStateFlow(false)
    val showAddTransactionModal: StateFlow<Boolean> = _showAddTransactionModal.asStateFlow()

    private val _editingTransaction = MutableStateFlow<TransactionEntity?>(null)
    val editingTransaction: StateFlow<TransactionEntity?> = _editingTransaction.asStateFlow()

    private val _dashboardPeriodMode = MutableStateFlow(DashboardPeriodMode.CURRENT_MONTH)
    val dashboardPeriodMode: StateFlow<DashboardPeriodMode> = _dashboardPeriodMode.asStateFlow()

    private val _customStartDate = MutableStateFlow(getStartOfCurrentMonthMillis())
    val customStartDate: StateFlow<Long> = _customStartDate.asStateFlow()

    private val _customEndDate = MutableStateFlow(System.currentTimeMillis())
    val customEndDate: StateFlow<Long> = _customEndDate.asStateFlow()

    private val _isAppUnlocked = MutableStateFlow(false)
    val isAppUnlocked: StateFlow<Boolean> = _isAppUnlocked.asStateFlow()

    private val _statusBannerMessage = MutableStateFlow<String?>(null)
    val statusBannerMessage: StateFlow<String?> = _statusBannerMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            repository.processDueRecurringTransactionsAndReminders()
        }
        viewModelScope.launch {
            combine(preferences, accounts, transactions, budgets, bills) { prefs, accs, txs, bds, bls ->
                val (curStart, curEnd) = getCurrentMonthBounds()
                val (prevStart, prevEnd) = getPreviousMonthBounds()
                val overview = FinancialEngine.calculateCurrencyOverview(
                    currency = prefs.baseCurrency,
                    accounts = accs,
                    transactions = txs,
                    currentPeriodStart = curStart,
                    currentPeriodEnd = curEnd,
                    previousPeriodStart = prevStart,
                    previousPeriodEnd = prevEnd
                )
                val totalBalStr = FinancialEngine.formatMinor(overview.totalBalanceMinor, prefs.baseCurrency)
                val monthSpendStr = FinancialEngine.formatMinor(overview.currentMonthExpenseMinor, prefs.baseCurrency)
                val monthIncStr = FinancialEngine.formatMinor(overview.currentMonthIncomeMinor, prefs.baseCurrency)
                val firstBudget = bds.firstOrNull { !it.isPaused && it.currency.equals(prefs.baseCurrency, ignoreCase = true) }
                val budgetStr = if (firstBudget != null) {
                    val prog = FinancialEngine.calculateBudgetProgress(firstBudget, txs)
                    "${firstBudget.name}: ${prog.percentageUsed}% used"
                } else {
                    "No active budgets"
                }
                val nextBill = bls.firstOrNull { !it.isPaid }
                val billStr = if (nextBill != null) {
                    "${nextBill.title}: ${FinancialEngine.formatMinor(nextBill.amountMinor, nextBill.currency)}"
                } else {
                    "No upcoming bills"
                }
                MoneyFlowWidgetProvider.syncWidgetSnapshot(
                    context = appContext,
                    totalBalanceFormatted = totalBalStr,
                    monthlySpendingFormatted = monthSpendStr,
                    monthlyIncomeFormatted = monthIncStr,
                    budgetProgressSummary = budgetStr,
                    upcomingBillsSummary = billStr,
                    hideBalancePref = prefs.hideBalance
                )
            }.collect()
        }
    }

    fun showBanner(message: String) {
        _statusBannerMessage.value = message
    }

    fun clearBanner() {
        _statusBannerMessage.value = null
    }

    fun selectTab(tab: MainTab) {
        _currentSubScreen.value = SubScreen.NONE
        _currentTab.value = tab
    }

    fun openSubScreen(screen: SubScreen) {
        _currentSubScreen.value = screen
    }

    fun navigateBack(): Boolean {
        if (_showAddTransactionModal.value) {
            _showAddTransactionModal.value = false
            _editingTransaction.value = null
            return true
        }
        if (_currentSubScreen.value != SubScreen.NONE) {
            _currentSubScreen.value = SubScreen.NONE
            return true
        }
        if (_currentTab.value != MainTab.HOME) {
            _currentTab.value = MainTab.HOME
            return true
        }
        return false
    }

    fun openAddTransactionModal(txToEdit: TransactionEntity? = null) {
        _editingTransaction.value = txToEdit
        _showAddTransactionModal.value = true
    }

    fun closeAddTransactionModal() {
        _showAddTransactionModal.value = false
        _editingTransaction.value = null
    }

    fun setDashboardPeriod(mode: DashboardPeriodMode, customStart: Long? = null, customEnd: Long? = null) {
        _dashboardPeriodMode.value = mode
        if (customStart != null) _customStartDate.value = customStart
        if (customEnd != null) _customEndDate.value = customEnd
    }

    fun refreshDashboard() {
        viewModelScope.launch {
            repository.processDueRecurringTransactionsAndReminders()
            showBanner("Dashboard recalculated from stored transactions.")
        }
    }

    fun completeOnboarding(
        accountMode: String,
        userName: String,
        country: String,
        currency: String,
        goals: List<String>,
        monthlyIncomeInput: String,
        monthlyBudgetInput: String,
        themeMode: String
    ) {
        viewModelScope.launch {
            val incMinor = FinancialEngine.parseMajorToMinor(monthlyIncomeInput, currency)
            val budMinor = FinancialEngine.parseMajorToMinor(monthlyBudgetInput, currency)
            repository.completeOnboarding(
                accountMode = accountMode,
                userName = userName,
                country = country,
                currency = currency,
                goalsCsv = goals.joinToString(","),
                monthlyIncomeMinor = incMinor,
                monthlyBudgetMinor = budMinor,
                themeMode = themeMode
            )
            _isAppUnlocked.value = true
        }
    }

    fun syncGoogleAuthProfile(displayName: String, authProvider: String) {
        viewModelScope.launch {
            repository.updatePreferences {
                it.copy(
                    userName = displayName.ifBlank { it.userName },
                    accountMode = authProvider
                )
            }
        }
    }

    fun toggleHideBalance() {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(hideBalance = !it.hideBalance) }
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(themeMode = mode) }
        }
    }

    fun setBaseCurrency(code: String) {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(baseCurrency = code) }
            showBanner("Base currency updated to $code. Existing balances remain in their native currency.")
        }
    }

    fun setLanguage(langCode: String) {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(languageCode = langCode) }
            showBanner("Language updated.")
        }
    }

    fun unlockWithPin(pinInput: String): Boolean {
        val hash = preferences.value.appLockPinHash
        val ok = SecurityUtil.verifyPin(pinInput, hash)
        if (ok) {
            _isAppUnlocked.value = true
        }
        return ok
    }

    fun setAppLockPin(newPin: String?, biometric: Boolean, timeoutSec: Int, hideInSwitcher: Boolean) {
        viewModelScope.launch {
            val pinHash = if (newPin.isNullOrBlank()) null else SecurityUtil.hashPin(newPin)
            repository.updatePreferences {
                it.copy(
                    appLockPinHash = pinHash,
                    biometricEnabled = biometric,
                    autoLockTimeoutSec = timeoutSec,
                    hideInAppSwitcher = hideInSwitcher
                )
            }
            _isAppUnlocked.value = true
            showBanner("Security and privacy settings saved.")
        }
    }

    fun updateNotificationPrefs(
        upcomingBills: Boolean,
        overdueBills: Boolean,
        budgetWarnings: Boolean,
        recurringTx: Boolean,
        savingsMilestones: Boolean,
        creditCardDue: Boolean,
        loanRepayments: Boolean,
        subscriptions: Boolean
    ) {
        viewModelScope.launch {
            repository.updatePreferences {
                it.copy(
                    notifyUpcomingBills = upcomingBills,
                    notifyOverdueBills = overdueBills,
                    notifyBudgetWarnings = budgetWarnings,
                    notifyRecurringTx = recurringTx,
                    notifySavingsMilestones = savingsMilestones,
                    notifyCreditCardDue = creditCardDue,
                    notifyLoanRepayments = loanRepayments,
                    notifySubscriptions = subscriptions
                )
            }
            showBanner("Local notification settings updated.")
        }
    }

    fun saveRecentSearch(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            repository.updatePreferences { prefs ->
                val existing = prefs.recentSearchesCsv.split("|").filter { it.isNotBlank() }.toMutableList()
                existing.remove(query.trim())
                existing.add(0, query.trim())
                prefs.copy(recentSearchesCsv = existing.take(8).joinToString("|"))
            }
        }
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(recentSearchesCsv = "") }
        }
    }

    fun saveTransaction(
        existingId: Long = 0L,
        amountInput: String,
        currency: String,
        type: String,
        categoryId: Long?,
        categoryName: String,
        accountId: Long,
        accountName: String,
        toAccountId: Long? = null,
        toAccountName: String? = null,
        timestamp: Long = System.currentTimeMillis(),
        description: String,
        notes: String = "",
        paymentMethod: String = "Cash",
        attachmentUri: String? = null,
        tagsCsv: String = "",
        allowDuplicateOverride: Boolean = false
    ) {
        viewModelScope.launch {
            val minor = FinancialEngine.parseMajorToMinor(amountInput, currency)
            if (minor <= 0L) {
                showBanner("Please enter a valid positive amount.")
                return@launch
            }
            if (type == "TRANSFER" && (toAccountId == null || toAccountId == accountId)) {
                showBanner("Please select a different destination account for the transfer.")
                return@launch
            }
            val entity = TransactionEntity(
                id = existingId,
                amountMinor = minor,
                currency = currency,
                type = type,
                categoryId = categoryId,
                categoryName = categoryName,
                accountId = accountId,
                accountName = accountName,
                toAccountId = if (type == "TRANSFER") toAccountId else null,
                toAccountName = if (type == "TRANSFER") toAccountName else null,
                timestamp = timestamp,
                description = description.ifBlank { categoryName },
                notes = notes,
                paymentMethod = paymentMethod,
                attachmentUri = attachmentUri,
                tagsCsv = tagsCsv
            )
            if (existingId > 0L) {
                repository.updateTransaction(entity)
                closeAddTransactionModal()
                showBanner("Transaction updated.")
            } else {
                val res = repository.addTransactionSafely(entity, allowDuplicateOverride)
                res.onSuccess {
                    closeAddTransactionModal()
                    showBanner("Transaction saved.")
                }.onFailure { err ->
                    showBanner(err.localizedMessage ?: "Could not save transaction.")
                }
            }
        }
    }

    fun duplicateTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            repository.addTransactionSafely(
                tx.copy(
                    id = 0L,
                    timestamp = System.currentTimeMillis(),
                    description = "${tx.description} (Copy)"
                ),
                allowDuplicateOverride = true
            )
            showBanner("Transaction duplicated.")
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(tx)
            showBanner("Transaction deleted.")
        }
    }

    fun bulkDeleteTransactions(ids: List<Long>) {
        viewModelScope.launch {
            repository.bulkDeleteTransactions(ids)
            showBanner("Deleted ${ids.size} transactions.")
        }
    }

    fun saveAccount(
        id: Long = 0L,
        name: String,
        type: String,
        currency: String,
        openingBalanceInput: String,
        colorHex: Long,
        isArchived: Boolean = false
    ) {
        viewModelScope.launch {
            val minor = FinancialEngine.parseMajorToMinor(openingBalanceInput, currency)
            repository.upsertAccount(
                AccountEntity(
                    id = id,
                    name = name.ifBlank { type },
                    type = type,
                    currency = currency,
                    openingBalanceMinor = minor,
                    colorHex = colorHex,
                    isArchived = isArchived
                )
            )
            showBanner("Account '${name.ifBlank { type }}' saved.")
        }
    }

    fun deleteAccount(account: AccountEntity) {
        viewModelScope.launch {
            repository.deleteAccount(account)
            showBanner("Account '${account.name}' deleted.")
        }
    }

    fun addCustomCategory(name: String, type: String, colorHex: Long) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.insertCustomCategory(name, type, colorHex)
            showBanner("Custom category '$name' added.")
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            repository.deleteCategory(category)
        }
    }

    fun saveBudget(
        id: Long = 0L,
        name: String,
        limitInput: String,
        currency: String,
        periodType: String,
        categoryName: String?,
        startDate: Long,
        endDate: Long,
        isPaused: Boolean = false
    ) {
        viewModelScope.launch {
            val limitMinor = FinancialEngine.parseMajorToMinor(limitInput, currency)
            if (limitMinor <= 0L) {
                showBanner("Budget limit must be greater than zero.")
                return@launch
            }
            repository.upsertBudget(
                BudgetEntity(
                    id = id,
                    name = name.ifBlank { categoryName ?: "General Budget" },
                    limitMinor = limitMinor,
                    currency = currency,
                    periodType = periodType,
                    categoryName = categoryName,
                    startDate = startDate,
                    endDate = endDate,
                    isPaused = isPaused
                )
            )
            showBanner("Budget saved.")
        }
    }

    fun duplicateBudget(budget: BudgetEntity) {
        viewModelScope.launch {
            repository.upsertBudget(
                budget.copy(
                    id = 0L,
                    name = "${budget.name} (Copy)",
                    alert50Sent = false,
                    alert75Sent = false,
                    alert90Sent = false,
                    alert100Sent = false
                )
            )
            showBanner("Budget duplicated.")
        }
    }

    fun togglePauseBudget(budget: BudgetEntity) {
        viewModelScope.launch {
            repository.upsertBudget(budget.copy(isPaused = !budget.isPaused))
        }
    }

    fun deleteBudget(budget: BudgetEntity) {
        viewModelScope.launch {
            repository.deleteBudget(budget)
            showBanner("Budget deleted.")
        }
    }

    fun saveSavingsGoal(
        id: Long = 0L,
        name: String,
        targetInput: String,
        currentSavedInput: String,
        currency: String,
        targetDate: Long,
        description: String,
        colorHex: Long
    ) {
        viewModelScope.launch {
            val targetMinor = FinancialEngine.parseMajorToMinor(targetInput, currency)
            val savedMinor = FinancialEngine.parseMajorToMinor(currentSavedInput, currency)
            if (targetMinor <= 0L) {
                showBanner("Goal target amount must be positive.")
                return@launch
            }
            repository.upsertSavingsGoal(
                SavingsGoalEntity(
                    id = id,
                    name = name.ifBlank { "Savings Goal" },
                    targetAmountMinor = targetMinor,
                    currentSavedMinor = savedMinor,
                    currency = currency,
                    targetDate = targetDate,
                    description = description,
                    colorHex = colorHex,
                    isCompleted = savedMinor >= targetMinor
                )
            )
            showBanner("Savings goal saved.")
        }
    }

    fun contributeOrWithdrawGoal(goal: SavingsGoalEntity, amountInput: String, isWithdrawal: Boolean, note: String) {
        viewModelScope.launch {
            val minor = FinancialEngine.parseMajorToMinor(amountInput, goal.currency)
            if (minor <= 0L) return@launch
            repository.contributeOrWithdrawSavingsGoal(goal, minor, isWithdrawal, note)
            showBanner(if (isWithdrawal) "Withdrawn from ${goal.name}." else "Added to ${goal.name} (not counted as expense).")
        }
    }

    fun deleteSavingsGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch {
            repository.deleteSavingsGoal(goal)
        }
    }

    fun saveBill(
        id: Long = 0L,
        title: String,
        category: String,
        amountInput: String,
        currency: String,
        dueDate: Long,
        repeatSchedule: String,
        notes: String
    ) {
        viewModelScope.launch {
            val minor = FinancialEngine.parseMajorToMinor(amountInput, currency)
            if (minor <= 0L) return@launch
            repository.upsertBill(
                BillEntity(
                    id = id,
                    title = title.ifBlank { category },
                    category = category,
                    amountMinor = minor,
                    currency = currency,
                    dueDate = dueDate,
                    repeatSchedule = repeatSchedule,
                    notes = notes
                )
            )
            showBanner("Bill reminder scheduled.")
        }
    }

    fun markBillPaid(bill: BillEntity) {
        viewModelScope.launch {
            repository.markBillPaid(bill)
            showBanner("Recorded '${bill.title}' as paid in MoneyFlow.")
        }
    }

    fun deleteBill(bill: BillEntity) {
        viewModelScope.launch {
            repository.deleteBill(bill)
        }
    }

    fun saveRecurringTransaction(
        id: Long = 0L,
        title: String,
        amountInput: String,
        currency: String,
        type: String,
        categoryName: String,
        accountId: Long,
        accountName: String,
        frequency: String,
        startDate: Long,
        endDate: Long?
    ) {
        viewModelScope.launch {
            val minor = FinancialEngine.parseMajorToMinor(amountInput, currency)
            if (minor <= 0L) return@launch
            repository.upsertRecurringTransaction(
                RecurringTransactionEntity(
                    id = id,
                    title = title.ifBlank { categoryName },
                    amountMinor = minor,
                    currency = currency,
                    type = type,
                    categoryId = null,
                    categoryName = categoryName,
                    accountId = accountId,
                    accountName = accountName,
                    frequency = frequency,
                    startDate = startDate,
                    endDate = endDate,
                    nextExecutionDate = startDate
                )
            )
            repository.processDueRecurringTransactionsAndReminders()
            showBanner("Recurring transaction scheduled.")
        }
    }

    fun togglePauseRecurring(item: RecurringTransactionEntity) {
        viewModelScope.launch {
            repository.upsertRecurringTransaction(item.copy(isPaused = !item.isPaused))
        }
    }

    fun cancelRecurring(item: RecurringTransactionEntity) {
        viewModelScope.launch {
            repository.upsertRecurringTransaction(item.copy(isCancelled = true))
            showBanner("Recurring schedule cancelled.")
        }
    }

    fun saveDebt(
        id: Long = 0L,
        type: String,
        personName: String,
        principalInput: String,
        currency: String,
        startDate: Long,
        dueDate: Long,
        interestRateInput: String,
        notes: String
    ) {
        viewModelScope.launch {
            val minor = FinancialEngine.parseMajorToMinor(principalInput, currency)
            if (minor <= 0L) return@launch
            val rate = interestRateInput.toDoubleOrNull() ?: 0.0
            repository.upsertDebt(
                DebtEntity(
                    id = id,
                    type = type,
                    personName = personName.ifBlank { "Contact" },
                    principalMinor = minor,
                    currency = currency,
                    startDate = startDate,
                    dueDate = dueDate,
                    annualInterestRatePercent = rate,
                    notes = notes
                )
            )
            showBanner("Debt record saved.")
        }
    }

    fun recordDebtRepayment(debt: DebtEntity, amountInput: String, note: String) {
        viewModelScope.launch {
            val minor = FinancialEngine.parseMajorToMinor(amountInput, debt.currency)
            if (minor <= 0L) return@launch
            repository.recordDebtRepayment(debt, minor, note)
            showBanner("Repayment recorded.")
        }
    }

    fun deleteDebt(debt: DebtEntity) {
        viewModelScope.launch {
            repository.deleteDebt(debt)
        }
    }

    fun saveCreditCard(
        id: Long = 0L,
        cardName: String,
        limitInput: String,
        outstandingInput: String,
        minimumPaymentInput: String,
        currency: String,
        billingDay: Int,
        dueDay: Int
    ) {
        viewModelScope.launch {
            val limitMinor = FinancialEngine.parseMajorToMinor(limitInput, currency)
            val outMinor = FinancialEngine.parseMajorToMinor(outstandingInput, currency)
            val minMinor = FinancialEngine.parseMajorToMinor(minimumPaymentInput, currency)
            if (limitMinor <= 0L) return@launch
            repository.upsertCreditCard(
                CreditCardEntity(
                    id = id,
                    cardName = cardName.ifBlank { "Credit Card" },
                    creditLimitMinor = limitMinor,
                    currentOutstandingMinor = outMinor,
                    currency = currency,
                    billingDayOfMonth = billingDay.coerceIn(1, 28),
                    dueDayOfMonth = dueDay.coerceIn(1, 28),
                    minimumPaymentMinor = minMinor
                )
            )
            showBanner("Credit card tracker updated.")
        }
    }

    fun recordCreditCardPayment(card: CreditCardEntity, amountInput: String, note: String) {
        viewModelScope.launch {
            val minor = FinancialEngine.parseMajorToMinor(amountInput, card.currency)
            if (minor <= 0L) return@launch
            repository.recordCreditCardPayment(card, minor, note)
            showBanner("Credit card payment logged.")
        }
    }

    fun deleteCreditCard(card: CreditCardEntity) {
        viewModelScope.launch {
            repository.deleteCreditCard(card)
        }
    }

    fun saveAsset(name: String, category: String, valueInput: String, currency: String, isEstimated: Boolean) {
        viewModelScope.launch {
            val minor = FinancialEngine.parseMajorToMinor(valueInput, currency)
            if (minor <= 0L) return@launch
            repository.upsertAsset(
                AssetEntity(
                    name = name.ifBlank { category },
                    category = category,
                    valueMinor = minor,
                    currency = currency,
                    isManuallyEstimated = isEstimated
                )
            )
            captureNetWorthSnapshot(currency)
            showBanner("Asset saved & net worth snapshot updated.")
        }
    }

    fun deleteAsset(asset: AssetEntity) {
        viewModelScope.launch {
            repository.deleteAsset(asset)
            captureNetWorthSnapshot(asset.currency)
        }
    }

    fun saveLiability(name: String, category: String, amountInput: String, currency: String) {
        viewModelScope.launch {
            val minor = FinancialEngine.parseMajorToMinor(amountInput, currency)
            if (minor <= 0L) return@launch
            repository.upsertLiability(
                LiabilityEntity(
                    name = name.ifBlank { category },
                    category = category,
                    amountMinor = minor,
                    currency = currency
                )
            )
            captureNetWorthSnapshot(currency)
            showBanner("Liability saved & net worth snapshot updated.")
        }
    }

    fun deleteLiability(liability: LiabilityEntity) {
        viewModelScope.launch {
            repository.deleteLiability(liability)
            captureNetWorthSnapshot(liability.currency)
        }
    }

    fun captureNetWorthSnapshot(currency: String) {
        viewModelScope.launch {
            val accBalances = accounts.value.map { FinancialEngine.calculateAccountBalance(it, transactions.value) }
            val (totalAssets, totalLiabilities, netWorth) = FinancialEngine.calculateNetWorthMinor(
                currency = currency,
                accountBalances = accBalances,
                manualAssets = assets.value,
                manualLiabilities = liabilities.value,
                debts = debts.value,
                creditCards = creditCards.value
            )
            repository.recordNetWorthSnapshot(
                NetWorthSnapshotEntity(
                    totalAssetsMinor = totalAssets,
                    totalLiabilitiesMinor = totalLiabilities,
                    netWorthMinor = netWorth,
                    currency = currency
                )
            )
        }
    }

    fun saveSubscription(
        id: Long = 0L,
        name: String,
        category: String,
        costInput: String,
        currency: String,
        frequency: String,
        nextRenewalDate: Long,
        accountName: String,
        isActive: Boolean = true
    ) {
        viewModelScope.launch {
            val minor = FinancialEngine.parseMajorToMinor(costInput, currency)
            if (minor <= 0L) return@launch
            repository.upsertSubscription(
                SubscriptionEntity(
                    id = id,
                    name = name.ifBlank { category },
                    category = category,
                    costMinor = minor,
                    currency = currency,
                    billingFrequency = frequency,
                    nextRenewalDate = nextRenewalDate,
                    paymentAccountName = accountName,
                    isActive = isActive
                )
            )
            showBanner("Subscription saved.")
        }
    }

    fun toggleSubscriptionActive(sub: SubscriptionEntity) {
        viewModelScope.launch {
            repository.upsertSubscription(sub.copy(isActive = !sub.isActive))
        }
    }

    fun deleteSubscription(sub: SubscriptionEntity) {
        viewModelScope.launch {
            repository.deleteSubscription(sub)
        }
    }

    fun saveReceipt(
        title: String,
        merchantName: String,
        amountInput: String,
        currency: String,
        dateMillis: Long,
        imageUri: String?,
        transactionId: Long?,
        notes: String
    ) {
        viewModelScope.launch {
            val minor = FinancialEngine.parseMajorToMinor(amountInput, currency)
            repository.insertReceipt(
                ReceiptEntity(
                    title = title.ifBlank { merchantName.ifBlank { "Receipt" } },
                    merchantName = merchantName.ifBlank { "Merchant" },
                    amountMinor = minor,
                    currency = currency,
                    date = dateMillis,
                    imageUri = imageUri,
                    transactionId = transactionId,
                    notes = notes
                )
            )
            showBanner("Receipt stored locally.")
        }
    }

    fun deleteReceipt(receipt: ReceiptEntity) {
        viewModelScope.launch {
            repository.deleteReceipt(receipt)
        }
    }

    fun saveExchangeRate(fromCurrency: String, toCurrency: String, rateInput: String) {
        val rate = rateInput.toDoubleOrNull()
        if (rate == null || rate <= 0.0) {
            showBanner("Please enter a valid positive exchange rate.")
            return
        }
        viewModelScope.launch {
            repository.upsertExchangeRate(fromCurrency, toCurrency, rate)
            showBanner("Exchange rate 1 $fromCurrency = $rate $toCurrency saved locally.")
        }
    }

    fun confirmCsvImport(rows: List<ParsedCsvTransactionRow>) {
        if (rows.isEmpty()) return
        viewModelScope.launch {
            val currentAccounts = accounts.value
            val fallbackAccount = currentAccounts.firstOrNull() ?: run {
                val id = repository.upsertAccount(
                    AccountEntity(
                        name = "Imported Account",
                        type = "Bank account",
                        currency = preferences.value.baseCurrency,
                        openingBalanceMinor = 0L
                    )
                )
                AccountEntity(
                    id = id,
                    name = "Imported Account",
                    type = "Bank account",
                    currency = preferences.value.baseCurrency,
                    openingBalanceMinor = 0L
                )
            }
            var imported = 0
            for (row in rows) {
                val targetAccount = currentAccounts.find { it.name.equals(row.accountName, ignoreCase = true) }
                    ?: fallbackAccount
                val res = repository.addTransactionSafely(
                    TransactionEntity(
                        amountMinor = row.amountMinor,
                        currency = row.currency,
                        type = row.type,
                        categoryId = null,
                        categoryName = row.categoryName,
                        accountId = targetAccount.id,
                        accountName = targetAccount.name,
                        timestamp = row.dateMillis,
                        description = row.description,
                        paymentMethod = row.paymentMethod
                    ),
                    allowDuplicateOverride = false
                )
                if (res.isSuccess) imported++
            }
            repository.logBackupEvent(
                type = "CSV_IMPORT",
                fileName = "imported_transactions.csv",
                count = imported,
                status = "SUCCESS",
                details = "Imported $imported valid transactions"
            )
            showBanner("Successfully imported $imported transactions.")
        }
    }

    fun restoreJsonBackupWithConflictResolution(rawPayload: String) {
        viewModelScope.launch {
            try {
                val decrypted = SecurityUtil.decryptBackupPayload(rawPayload.trim())
                val root = JSONObject(decrypted)
                val txArr = root.optJSONArray("transactions")
                var importedCount = 0
                var skippedConflictCount = 0
                val defaultAcc = accounts.value.firstOrNull()
                val accId = defaultAcc?.id ?: repository.upsertAccount(
                    AccountEntity(
                        name = "Restored Account",
                        type = "Bank account",
                        currency = root.optString("baseCurrency", preferences.value.baseCurrency),
                        openingBalanceMinor = 0L
                    )
                )
                val accName = defaultAcc?.name ?: "Restored Account"

                if (txArr != null) {
                    for (i in 0 until txArr.length()) {
                        val obj = txArr.getJSONObject(i)
                        val amountMinor = obj.optLong("amountMinor", 0L)
                        val timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                        val desc = obj.optString("description", "Restored")
                        val type = obj.optString("type", "EXPENSE")
                        val cat = obj.optString("categoryName", "Other expenses")
                        val curr = obj.optString("currency", preferences.value.baseCurrency)

                        // Conflict resolution: never overwrite newer local records or insert duplicates
                        val res = repository.addTransactionSafely(
                            TransactionEntity(
                                amountMinor = amountMinor,
                                currency = curr,
                                type = type,
                                categoryId = null,
                                categoryName = cat,
                                accountId = accId,
                                accountName = accName,
                                timestamp = timestamp,
                                description = desc,
                                notes = obj.optString("notes", ""),
                                paymentMethod = obj.optString("paymentMethod", "Cash"),
                                tagsCsv = obj.optString("tagsCsv", "")
                            ),
                            allowDuplicateOverride = false
                        )
                        if (res.isSuccess) importedCount++ else skippedConflictCount++
                    }
                }
                repository.updatePreferences { it.copy(lastSyncedAt = System.currentTimeMillis()) }
                repository.logBackupEvent(
                    type = "RESTORE",
                    fileName = "moneyflow_backup.json",
                    count = importedCount,
                    status = if (skippedConflictCount > 0) "CONFLICT_RESOLVED" else "SUCCESS",
                    details = "Restored $importedCount records, skipped $skippedConflictCount duplicates/newer records."
                )
                showBanner("Backup restored: $importedCount records added ($skippedConflictCount duplicates skipped).")
            } catch (e: Exception) {
                showBanner("Invalid backup JSON: ${e.localizedMessage}")
            }
        }
    }

    fun recordBackupExportEvent(type: String, fileName: String, count: Int) {
        viewModelScope.launch {
            repository.updatePreferences { it.copy(lastSyncedAt = System.currentTimeMillis()) }
            repository.logBackupEvent(
                type = type,
                fileName = fileName,
                count = count,
                status = "SUCCESS",
                details = "Exported $count records locally."
            )
        }
    }

    fun wipeAllUserData() {
        viewModelScope.launch {
            repository.wipeAllData()
            showBanner("All financial records cleared from local database.")
        }
    }

    fun getDashboardDateBounds(): Pair<Long, Long> {
        return when (_dashboardPeriodMode.value) {
            DashboardPeriodMode.CURRENT_MONTH -> getCurrentMonthBounds()
            DashboardPeriodMode.PREVIOUS_MONTH -> getPreviousMonthBounds()
            DashboardPeriodMode.CUSTOM_RANGE -> Pair(_customStartDate.value, _customEndDate.value)
        }
    }

    companion object {
        fun getStartOfCurrentMonthMillis(): Long {
            val cal = Calendar.getInstance()
            cal.set(Calendar.DAY_OF_MONTH, 1)
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            return cal.timeInMillis
        }

        fun getCurrentMonthBounds(): Pair<Long, Long> {
            val start = getStartOfCurrentMonthMillis()
            val cal = Calendar.getInstance()
            cal.timeInMillis = start
            cal.add(Calendar.MONTH, 1)
            cal.add(Calendar.MILLISECOND, -1)
            return Pair(start, cal.timeInMillis)
        }

        fun getPreviousMonthBounds(): Pair<Long, Long> {
            val cal = Calendar.getInstance()
            cal.set(Calendar.DAY_OF_MONTH, 1)
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val endOfPrev = cal.timeInMillis - 1L
            cal.add(Calendar.MONTH, -1)
            val startOfPrev = cal.timeInMillis
            return Pair(startOfPrev, endOfPrev)
        }
    }
}

class MoneyFlowViewModelFactory(
    private val repository: MoneyFlowRepository,
    private val appContext: Context
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MoneyFlowViewModel::class.java)) {
            return MoneyFlowViewModel(repository, appContext) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
