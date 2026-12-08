package com.example.data.repository

import android.content.Context
import com.example.data.local.*
import com.example.domain.BudgetAlertLevel
import com.example.domain.FinancialEngine
import com.example.util.LocalNotificationHelper
import kotlinx.coroutines.flow.Flow

class MoneyFlowRepository(
    private val dao: MoneyFlowDao,
    private val appContext: Context
) {
    val userPreferences: Flow<UserPreferencesEntity?> = dao.getUserPreferences()
    val accounts: Flow<List<AccountEntity>> = dao.getAllAccounts()
    val categories: Flow<List<CategoryEntity>> = dao.getAllCategories()
    val transactions: Flow<List<TransactionEntity>> = dao.getAllTransactions()
    val budgets: Flow<List<BudgetEntity>> = dao.getAllBudgets()
    val savingsGoals: Flow<List<SavingsGoalEntity>> = dao.getAllSavingsGoals()
    val savingsContributions: Flow<List<SavingsContributionEntity>> = dao.getAllSavingsContributions()
    val bills: Flow<List<BillEntity>> = dao.getAllBills()
    val billPayments: Flow<List<BillPaymentEntity>> = dao.getAllBillPayments()
    val recurringTransactions: Flow<List<RecurringTransactionEntity>> = dao.getAllRecurringTransactions()
    val debts: Flow<List<DebtEntity>> = dao.getAllDebts()
    val debtPayments: Flow<List<DebtPaymentEntity>> = dao.getAllDebtPayments()
    val creditCards: Flow<List<CreditCardEntity>> = dao.getAllCreditCards()
    val creditCardPayments: Flow<List<CreditCardPaymentEntity>> = dao.getAllCreditCardPayments()
    val assets: Flow<List<AssetEntity>> = dao.getAllAssets()
    val liabilities: Flow<List<LiabilityEntity>> = dao.getAllLiabilities()
    val netWorthSnapshots: Flow<List<NetWorthSnapshotEntity>> = dao.getAllNetWorthSnapshots()
    val subscriptions: Flow<List<SubscriptionEntity>> = dao.getAllSubscriptions()
    val receipts: Flow<List<ReceiptEntity>> = dao.getAllReceipts()
    val tags: Flow<List<TagEntity>> = dao.getAllTags()
    val exchangeRates: Flow<List<ExchangeRateEntity>> = dao.getAllExchangeRates()
    val notifications: Flow<List<NotificationEntity>> = dao.getAllNotifications()
    val backupHistory: Flow<List<BackupHistoryEntity>> = dao.getAllBackupHistory()

    suspend fun ensureSeeded() {
        val existingPrefs = dao.getUserPreferencesSync()
        if (existingPrefs == null) {
            dao.upsertUserPreferences(UserPreferencesEntity())
        }
        val existingCats = dao.getAllCategoriesSync()
        if (existingCats.isEmpty()) {
            dao.insertCategories(FinancialEngine.defaultCategories())
        }
    }

    suspend fun completeOnboarding(
        accountMode: String,
        userName: String,
        country: String,
        currency: String,
        goalsCsv: String,
        monthlyIncomeMinor: Long,
        monthlyBudgetMinor: Long,
        themeMode: String
    ) {
        val current = dao.getUserPreferencesSync() ?: UserPreferencesEntity()
        dao.upsertUserPreferences(
            current.copy(
                isOnboardingCompleted = true,
                accountMode = accountMode,
                userName = userName.ifBlank { "MoneyFlow User" },
                selectedCountry = country,
                baseCurrency = currency,
                selectedGoalsCsv = goalsCsv,
                monthlyIncomeMinor = monthlyIncomeMinor,
                monthlyBudgetMinor = monthlyBudgetMinor,
                themeMode = themeMode
            )
        )
        val existingAccounts = dao.getAllAccountsSync()
        if (existingAccounts.isEmpty()) {
            dao.insertAccount(
                AccountEntity(
                    name = "Cash Wallet",
                    type = "Cash",
                    currency = currency,
                    openingBalanceMinor = 0L,
                    colorHex = 0xFF059669L,
                    iconName = "account_balance_wallet"
                )
            )
            dao.insertAccount(
                AccountEntity(
                    name = "Primary Bank Account",
                    type = "Bank account",
                    currency = currency,
                    openingBalanceMinor = 0L,
                    colorHex = 0xFF2563EBL,
                    iconName = "account_balance"
                )
            )
        }
        if (monthlyBudgetMinor > 0L) {
            val existingBudgets = dao.getAllBudgetsSync()
            if (existingBudgets.isEmpty()) {
                val now = System.currentTimeMillis()
                val thirtyDaysLater = now + 30L * 24L * 60L * 60L * 1000L
                dao.insertBudget(
                    BudgetEntity(
                        name = "Monthly Overall Budget",
                        limitMinor = monthlyBudgetMinor,
                        currency = currency,
                        periodType = "MONTHLY",
                        categoryName = null,
                        startDate = now - 7L * 24L * 60L * 60L * 1000L,
                        endDate = thirtyDaysLater
                    )
                )
            }
        }
    }

    suspend fun updatePreferences(transform: (UserPreferencesEntity) -> UserPreferencesEntity) {
        val current = dao.getUserPreferencesSync() ?: UserPreferencesEntity()
        dao.upsertUserPreferences(transform(current))
    }

    /**
     * Inserts a transaction after checking duplicate rules within 60 seconds and triggers budget threshold notifications.
     */
    suspend fun addTransactionSafely(
        transaction: TransactionEntity,
        allowDuplicateOverride: Boolean = false
    ): Result<Long> {
        if (transaction.amountMinor <= 0L) {
            return Result.failure(IllegalArgumentException("Transaction amount must be greater than zero."))
        }
        if (!allowDuplicateOverride) {
            val dupCount = dao.countDuplicateTransactions(
                accountId = transaction.accountId,
                amountMinor = transaction.amountMinor,
                type = transaction.type,
                categoryName = transaction.categoryName,
                description = transaction.description,
                timestamp = transaction.timestamp
            )
            if (dupCount > 0) {
                return Result.failure(IllegalStateException("Duplicate transaction detected within 1 minute."))
            }
        }
        val id = dao.insertTransaction(transaction)
        if (transaction.tagsCsv.isNotBlank()) {
            transaction.tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { tagStr ->
                val tagId = dao.insertTag(TagEntity(name = tagStr))
                if (tagId > 0L) {
                    dao.insertTransactionTag(TransactionTagCrossRef(transactionId = id, tagId = tagId))
                }
            }
        }
        checkAndDispatchBudgetAlerts()
        return Result.success(id)
    }

    suspend fun updateTransaction(tx: TransactionEntity) {
        dao.updateTransaction(tx)
        checkAndDispatchBudgetAlerts()
    }

    suspend fun deleteTransaction(tx: TransactionEntity) {
        dao.deleteTransaction(tx)
    }

    suspend fun bulkDeleteTransactions(ids: List<Long>) {
        if (ids.isNotEmpty()) {
            dao.deleteTransactionsByIds(ids)
        }
    }

    suspend fun upsertAccount(account: AccountEntity): Long {
        return if (account.id == 0L) dao.insertAccount(account) else {
            dao.updateAccount(account)
            account.id
        }
    }

    suspend fun deleteAccount(account: AccountEntity) = dao.deleteAccount(account)

    suspend fun insertCustomCategory(name: String, type: String, colorHex: Long): Long {
        return dao.insertCategory(
            CategoryEntity(
                name = name.trim(),
                type = type,
                iconName = "category",
                colorHex = colorHex,
                isCustom = true
            )
        )
    }

    suspend fun deleteCategory(cat: CategoryEntity) = dao.deleteCategory(cat)

    suspend fun upsertBudget(budget: BudgetEntity): Long {
        return if (budget.id == 0L) dao.insertBudget(budget) else {
            dao.updateBudget(budget)
            budget.id
        }
    }

    suspend fun deleteBudget(budget: BudgetEntity) = dao.deleteBudget(budget)

    suspend fun upsertSavingsGoal(goal: SavingsGoalEntity): Long {
        return if (goal.id == 0L) dao.insertSavingsGoal(goal) else {
            dao.updateSavingsGoal(goal)
            goal.id
        }
    }

    suspend fun contributeOrWithdrawSavingsGoal(
        goal: SavingsGoalEntity,
        amountMinor: Long,
        isWithdrawal: Boolean,
        note: String
    ) {
        dao.recordGoalContributionAtomically(goal, amountMinor, isWithdrawal, note)
        val prefs = dao.getUserPreferencesSync()
        val updatedSaved = if (isWithdrawal) (goal.currentSavedMinor - amountMinor).coerceAtLeast(0L) else goal.currentSavedMinor + amountMinor
        if (!isWithdrawal && updatedSaved >= goal.targetAmountMinor && goal.targetAmountMinor > 0L) {
            val title = "Savings Goal Completed! 🎉"
            val msg = "Congratulations! You reached 100% of your '${goal.name}' goal."
            dao.insertNotification(NotificationEntity(title = title, message = msg, category = "SAVINGS"))
            if (prefs?.notifySavingsMilestones != false) {
                LocalNotificationHelper.postLocalNotification(appContext, (goal.id + 5000).toInt(), title, msg)
            }
        }
    }

    suspend fun deleteSavingsGoal(goal: SavingsGoalEntity) = dao.deleteSavingsGoal(goal)

    suspend fun upsertBill(bill: BillEntity): Long {
        return if (bill.id == 0L) dao.insertBill(bill) else {
            dao.updateBill(bill)
            bill.id
        }
    }

    suspend fun markBillPaid(bill: BillEntity) {
        dao.markBillPaidAtomically(bill)
    }

    suspend fun deleteBill(bill: BillEntity) = dao.deleteBill(bill)

    suspend fun upsertRecurringTransaction(item: RecurringTransactionEntity): Long {
        return if (item.id == 0L) dao.insertRecurringTransaction(item) else {
            dao.updateRecurringTransaction(item)
            item.id
        }
    }

    suspend fun deleteRecurringTransaction(item: RecurringTransactionEntity) =
        dao.deleteRecurringTransaction(item)

    /**
     * Executes due recurring transactions safely without creating duplicates when run multiple times.
     */
    suspend fun processDueRecurringTransactionsAndReminders(nowMillis: Long = System.currentTimeMillis()) {
        val activeRecurrences = dao.getActiveRecurringTransactionsSync()
        val prefs = dao.getUserPreferencesSync()
        for (rec in activeRecurrences) {
            if (rec.endDate != null && nowMillis > rec.endDate) continue
            if (nowMillis >= rec.nextExecutionDate) {
                // Prevent duplicate execution within the same scheduled cycle
                val lastExec = rec.lastExecutedDate ?: 0L
                if (lastExec < rec.nextExecutionDate) {
                    dao.insertTransaction(
                        TransactionEntity(
                            amountMinor = rec.amountMinor,
                            currency = rec.currency,
                            type = rec.type,
                            categoryId = rec.categoryId,
                            categoryName = rec.categoryName,
                            accountId = rec.accountId,
                            accountName = rec.accountName,
                            timestamp = rec.nextExecutionDate,
                            description = "${rec.title} (Auto Recurring)",
                            notes = "Scheduled ${rec.frequency} transaction",
                            recurringSourceId = rec.id
                        )
                    )
                    val intervalMs = when (rec.frequency.uppercase()) {
                        "DAILY" -> 24L * 60L * 60L * 1000L
                        "WEEKLY" -> 7L * 24L * 60L * 60L * 1000L
                        "YEARLY" -> 365L * 24L * 60L * 60L * 1000L
                        "CUSTOM" -> rec.customIntervalDays.coerceAtLeast(1) * 24L * 60L * 60L * 1000L
                        else -> 30L * 24L * 60L * 60L * 1000L // MONTHLY
                    }
                    val nextDate = rec.nextExecutionDate + intervalMs
                    dao.updateRecurringTransaction(
                        rec.copy(
                            lastExecutedDate = rec.nextExecutionDate,
                            nextExecutionDate = nextDate
                        )
                    )
                    val title = "Recurring Transaction Recorded"
                    val msg = "${rec.title} (${FinancialEngine.formatMinor(rec.amountMinor, rec.currency)}) was logged."
                    dao.insertNotification(NotificationEntity(title = title, message = msg, category = "RECURRING"))
                    if (prefs?.notifyRecurringTx != false) {
                        LocalNotificationHelper.postLocalNotification(appContext, (rec.id + 3000).toInt(), title, msg)
                    }
                }
            }
        }
    }

    suspend fun upsertDebt(debt: DebtEntity): Long {
        return if (debt.id == 0L) dao.insertDebt(debt) else {
            dao.updateDebt(debt)
            debt.id
        }
    }

    suspend fun recordDebtRepayment(debt: DebtEntity, amountMinor: Long, note: String) {
        dao.recordDebtRepaymentAtomically(debt, amountMinor, note)
    }

    suspend fun deleteDebt(debt: DebtEntity) = dao.deleteDebt(debt)

    suspend fun upsertCreditCard(card: CreditCardEntity): Long {
        return if (card.id == 0L) dao.insertCreditCard(card) else {
            dao.updateCreditCard(card)
            card.id
        }
    }

    suspend fun recordCreditCardPayment(card: CreditCardEntity, amountMinor: Long, note: String) {
        dao.recordCreditCardPaymentAtomically(card, amountMinor, note)
    }

    suspend fun deleteCreditCard(card: CreditCardEntity) = dao.deleteCreditCard(card)

    suspend fun upsertAsset(asset: AssetEntity): Long {
        return if (asset.id == 0L) dao.insertAsset(asset) else {
            dao.updateAsset(asset)
            asset.id
        }
    }

    suspend fun deleteAsset(asset: AssetEntity) = dao.deleteAsset(asset)

    suspend fun upsertLiability(liability: LiabilityEntity): Long {
        return if (liability.id == 0L) dao.insertLiability(liability) else {
            dao.updateLiability(liability)
            liability.id
        }
    }

    suspend fun deleteLiability(liability: LiabilityEntity) = dao.deleteLiability(liability)

    suspend fun recordNetWorthSnapshot(snapshot: NetWorthSnapshotEntity) {
        dao.insertNetWorthSnapshot(snapshot)
    }

    suspend fun upsertSubscription(subscription: SubscriptionEntity): Long {
        return if (subscription.id == 0L) dao.insertSubscription(subscription) else {
            dao.updateSubscription(subscription)
            subscription.id
        }
    }

    suspend fun deleteSubscription(subscription: SubscriptionEntity) = dao.deleteSubscription(subscription)

    suspend fun insertReceipt(receipt: ReceiptEntity): Long = dao.insertReceipt(receipt)

    suspend fun deleteReceipt(receipt: ReceiptEntity) = dao.deleteReceipt(receipt)

    suspend fun upsertExchangeRate(fromCurrency: String, toCurrency: String, rate: Double) {
        dao.upsertExchangeRate(
            ExchangeRateEntity(
                fromCurrency = fromCurrency.uppercase(),
                toCurrency = toCurrency.uppercase(),
                rate = rate,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun insertNotification(notification: NotificationEntity) = dao.insertNotification(notification)

    suspend fun markNotificationRead(id: Long) = dao.markNotificationRead(id)

    suspend fun clearAllNotifications() = dao.clearAllNotifications()

    suspend fun logBackupEvent(type: String, fileName: String, count: Int, status: String, details: String) {
        dao.insertBackupHistory(
            BackupHistoryEntity(
                backupType = type,
                fileName = fileName,
                recordCount = count,
                status = status,
                details = details
            )
        )
    }

    suspend fun wipeAllData() {
        dao.wipeAllFinancialData()
    }

    private suspend fun checkAndDispatchBudgetAlerts() {
        val allBudgets = dao.getAllBudgetsSync().filter { !it.isPaused }
        val allTxs = dao.getAllTransactionsSync()
        val prefs = dao.getUserPreferencesSync()

        for (budget in allBudgets) {
            val summary = FinancialEngine.calculateBudgetProgress(budget, allTxs)
            var updated = budget
            var alertTitle: String? = null
            var alertMsg: String? = null

            when (summary.alertLevel) {
                BudgetAlertLevel.EXCEEDED -> {
                    if (!budget.alert100Sent) {
                        updated = updated.copy(alert100Sent = true, alert90Sent = true, alert75Sent = true, alert50Sent = true)
                        alertTitle = "Budget Exceeded: ${budget.name}"
                        alertMsg = "You have used ${summary.percentageUsed}% of your ${budget.name} limit."
                    }
                }
                BudgetAlertLevel.REACHED_90 -> {
                    if (!budget.alert90Sent) {
                        updated = updated.copy(alert90Sent = true, alert75Sent = true, alert50Sent = true)
                        alertTitle = "90% Budget Warning: ${budget.name}"
                        alertMsg = "You have reached ${summary.percentageUsed}% of your ${budget.name} budget."
                    }
                }
                BudgetAlertLevel.REACHED_75 -> {
                    if (!budget.alert75Sent) {
                        updated = updated.copy(alert75Sent = true, alert50Sent = true)
                        alertTitle = "75% Budget Milestone: ${budget.name}"
                        alertMsg = "You have used ${summary.percentageUsed}% of your ${budget.name} budget."
                    }
                }
                BudgetAlertLevel.REACHED_50 -> {
                    if (!budget.alert50Sent) {
                        updated = updated.copy(alert50Sent = true)
                        alertTitle = "50% Budget Milestone: ${budget.name}"
                        alertMsg = "Halfway through your ${budget.name} budget (${summary.percentageUsed}%)."
                    }
                }
                BudgetAlertLevel.NORMAL -> {}
            }

            if (updated != budget) {
                dao.updateBudget(updated)
            }
            if (alertTitle != null && alertMsg != null) {
                dao.insertNotification(
                    NotificationEntity(
                        title = alertTitle,
                        message = alertMsg,
                        category = "BUDGET"
                    )
                )
                if (prefs?.notifyBudgetWarnings != false) {
                    LocalNotificationHelper.postLocalNotification(
                        appContext,
                        (budget.id + 1000).toInt(),
                        alertTitle,
                        alertMsg
                    )
                }
            }
        }
    }
}
