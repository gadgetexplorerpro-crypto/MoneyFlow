package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MoneyFlowDao {

    // 1. User Preferences
    @Query("SELECT * FROM user_preferences WHERE id = 1")
    fun getUserPreferences(): Flow<UserPreferencesEntity?>

    @Query("SELECT * FROM user_preferences WHERE id = 1")
    suspend fun getUserPreferencesSync(): UserPreferencesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserPreferences(prefs: UserPreferencesEntity)

    // 2. Accounts
    @Query("SELECT * FROM accounts ORDER BY isArchived ASC, createdAt ASC")
    fun getAllAccounts(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts ORDER BY createdAt ASC")
    suspend fun getAllAccountsSync(): List<AccountEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: AccountEntity): Long

    @Update
    suspend fun updateAccount(account: AccountEntity)

    @Delete
    suspend fun deleteAccount(account: AccountEntity)

    // 3. Categories
    @Query("SELECT * FROM categories ORDER BY type ASC, isCustom ASC, name ASC")
    fun getAllCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories")
    suspend fun getAllCategoriesSync(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Delete
    suspend fun deleteCategory(category: CategoryEntity)

    // 4. Transactions
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun getAllTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    suspend fun getAllTransactionsSync(): List<TransactionEntity>

    @Query("""
        SELECT COUNT(*) FROM transactions 
        WHERE accountId = :accountId 
          AND amountMinor = :amountMinor 
          AND type = :type 
          AND categoryName = :categoryName 
          AND description = :description 
          AND ABS(timestamp - :timestamp) < 60000
    """)
    suspend fun countDuplicateTransactions(
        accountId: Long,
        amountMinor: Long,
        type: String,
        categoryName: String,
        description: String,
        timestamp: Long
    ): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Delete
    suspend fun deleteTransaction(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id IN (:ids)")
    suspend fun deleteTransactionsByIds(ids: List<Long>)

    // 5. Budgets & BudgetCategories
    @Query("SELECT * FROM budgets ORDER BY startDate DESC")
    fun getAllBudgets(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets")
    suspend fun getAllBudgetsSync(): List<BudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudget(budget: BudgetEntity): Long

    @Update
    suspend fun updateBudget(budget: BudgetEntity)

    @Delete
    suspend fun deleteBudget(budget: BudgetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudgetCategoryCrossRef(crossRef: BudgetCategoryCrossRef)

    // 6. Savings Goals & Contributions
    @Query("SELECT * FROM savings_goals ORDER BY isCompleted ASC, targetDate ASC")
    fun getAllSavingsGoals(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals")
    suspend fun getAllSavingsGoalsSync(): List<SavingsGoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavingsGoal(goal: SavingsGoalEntity): Long

    @Update
    suspend fun updateSavingsGoal(goal: SavingsGoalEntity)

    @Delete
    suspend fun deleteSavingsGoal(goal: SavingsGoalEntity)

    @Query("SELECT * FROM savings_contributions ORDER BY timestamp DESC")
    fun getAllSavingsContributions(): Flow<List<SavingsContributionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavingsContribution(contribution: SavingsContributionEntity): Long

    @Transaction
    suspend fun recordGoalContributionAtomically(
        goal: SavingsGoalEntity,
        amountDeltaMinor: Long,
        isWithdrawal: Boolean,
        note: String
    ) {
        val updatedSaved = if (isWithdrawal) {
            (goal.currentSavedMinor - amountDeltaMinor).coerceAtLeast(0L)
        } else {
            goal.currentSavedMinor + amountDeltaMinor
        }
        val completed = updatedSaved >= goal.targetAmountMinor && goal.targetAmountMinor > 0L
        updateSavingsGoal(goal.copy(currentSavedMinor = updatedSaved, isCompleted = completed))
        insertSavingsContribution(
            SavingsContributionEntity(
                goalId = goal.id,
                amountMinor = amountDeltaMinor,
                isWithdrawal = isWithdrawal,
                note = note
            )
        )
    }

    // 7. Bills & BillPayments
    @Query("SELECT * FROM bills ORDER BY isPaid ASC, dueDate ASC")
    fun getAllBills(): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills")
    suspend fun getAllBillsSync(): List<BillEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBill(bill: BillEntity): Long

    @Update
    suspend fun updateBill(bill: BillEntity)

    @Delete
    suspend fun deleteBill(bill: BillEntity)

    @Query("SELECT * FROM bill_payments ORDER BY paidAt DESC")
    fun getAllBillPayments(): Flow<List<BillPaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBillPayment(payment: BillPaymentEntity): Long

    @Transaction
    suspend fun markBillPaidAtomically(bill: BillEntity, paidAt: Long = System.currentTimeMillis()) {
        updateBill(bill.copy(isPaid = true, paidDate = paidAt))
        insertBillPayment(
            BillPaymentEntity(
                billId = bill.id,
                amountMinor = bill.amountMinor,
                paidAt = paidAt,
                note = "Marked paid in MoneyFlow"
            )
        )
    }

    // 8. Recurring Transactions
    @Query("SELECT * FROM recurring_transactions WHERE isCancelled = 0 ORDER BY nextExecutionDate ASC")
    fun getAllRecurringTransactions(): Flow<List<RecurringTransactionEntity>>

    @Query("SELECT * FROM recurring_transactions WHERE isCancelled = 0 AND isPaused = 0")
    suspend fun getActiveRecurringTransactionsSync(): List<RecurringTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecurringTransaction(item: RecurringTransactionEntity): Long

    @Update
    suspend fun updateRecurringTransaction(item: RecurringTransactionEntity)

    @Delete
    suspend fun deleteRecurringTransaction(item: RecurringTransactionEntity)

    // 9. Debts & DebtPayments
    @Query("SELECT * FROM debts ORDER BY isCompleted ASC, dueDate ASC")
    fun getAllDebts(): Flow<List<DebtEntity>>

    @Query("SELECT * FROM debts")
    suspend fun getAllDebtsSync(): List<DebtEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDebt(debt: DebtEntity): Long

    @Update
    suspend fun updateDebt(debt: DebtEntity)

    @Delete
    suspend fun deleteDebt(debt: DebtEntity)

    @Query("SELECT * FROM debt_payments ORDER BY timestamp DESC")
    fun getAllDebtPayments(): Flow<List<DebtPaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDebtPayment(payment: DebtPaymentEntity): Long

    @Transaction
    suspend fun recordDebtRepaymentAtomically(debt: DebtEntity, paymentMinor: Long, note: String) {
        val updatedPaid = (debt.paidOrReceivedMinor + paymentMinor).coerceAtMost(debt.principalMinor)
        val completed = updatedPaid >= debt.principalMinor
        updateDebt(debt.copy(paidOrReceivedMinor = updatedPaid, isCompleted = completed))
        insertDebtPayment(
            DebtPaymentEntity(
                debtId = debt.id,
                amountMinor = paymentMinor,
                note = note
            )
        )
    }

    // 10. Credit Cards & CreditCardPayments
    @Query("SELECT * FROM credit_cards ORDER BY dueDayOfMonth ASC")
    fun getAllCreditCards(): Flow<List<CreditCardEntity>>

    @Query("SELECT * FROM credit_cards")
    suspend fun getAllCreditCardsSync(): List<CreditCardEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCreditCard(card: CreditCardEntity): Long

    @Update
    suspend fun updateCreditCard(card: CreditCardEntity)

    @Delete
    suspend fun deleteCreditCard(card: CreditCardEntity)

    @Query("SELECT * FROM credit_card_payments ORDER BY timestamp DESC")
    fun getAllCreditCardPayments(): Flow<List<CreditCardPaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCreditCardPayment(payment: CreditCardPaymentEntity): Long

    @Transaction
    suspend fun recordCreditCardPaymentAtomically(card: CreditCardEntity, paymentMinor: Long, note: String) {
        val newOutstanding = (card.currentOutstandingMinor - paymentMinor).coerceAtLeast(0L)
        updateCreditCard(card.copy(currentOutstandingMinor = newOutstanding))
        insertCreditCardPayment(
            CreditCardPaymentEntity(
                cardId = card.id,
                amountMinor = paymentMinor,
                note = note
            )
        )
    }

    // 11. Net Worth: Assets, Liabilities, Snapshots
    @Query("SELECT * FROM assets ORDER BY updatedAt DESC")
    fun getAllAssets(): Flow<List<AssetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAsset(asset: AssetEntity): Long

    @Update
    suspend fun updateAsset(asset: AssetEntity)

    @Delete
    suspend fun deleteAsset(asset: AssetEntity)

    @Query("SELECT * FROM liabilities ORDER BY updatedAt DESC")
    fun getAllLiabilities(): Flow<List<LiabilityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLiability(liability: LiabilityEntity): Long

    @Update
    suspend fun updateLiability(liability: LiabilityEntity)

    @Delete
    suspend fun deleteLiability(liability: LiabilityEntity)

    @Query("SELECT * FROM net_worth_snapshots ORDER BY recordedAt DESC")
    fun getAllNetWorthSnapshots(): Flow<List<NetWorthSnapshotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNetWorthSnapshot(snapshot: NetWorthSnapshotEntity): Long

    // 12. Subscriptions
    @Query("SELECT * FROM subscriptions ORDER BY isActive DESC, nextRenewalDate ASC")
    fun getAllSubscriptions(): Flow<List<SubscriptionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubscription(subscription: SubscriptionEntity): Long

    @Update
    suspend fun updateSubscription(subscription: SubscriptionEntity)

    @Delete
    suspend fun deleteSubscription(subscription: SubscriptionEntity)

    // 13. Receipts
    @Query("SELECT * FROM receipts ORDER BY date DESC")
    fun getAllReceipts(): Flow<List<ReceiptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReceipt(receipt: ReceiptEntity): Long

    @Delete
    suspend fun deleteReceipt(receipt: ReceiptEntity)

    // 14. Tags & TransactionTags
    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun getAllTags(): Flow<List<TagEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTag(tag: TagEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTransactionTag(crossRef: TransactionTagCrossRef)

    // 15. Exchange Rates
    @Query("SELECT * FROM exchange_rates ORDER BY updatedAt DESC")
    fun getAllExchangeRates(): Flow<List<ExchangeRateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExchangeRate(rate: ExchangeRateEntity): Long

    // 16. Notifications
    @Query("SELECT * FROM notifications ORDER BY createdAt DESC")
    fun getAllNotifications(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity): Long

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markNotificationRead(id: Long)

    @Query("DELETE FROM notifications")
    suspend fun clearAllNotifications()

    // 17. Backup History
    @Query("SELECT * FROM backup_history ORDER BY timestamp DESC")
    fun getAllBackupHistory(): Flow<List<BackupHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBackupHistory(item: BackupHistoryEntity): Long

    // Clear all user records
    @Query("DELETE FROM transactions")
    suspend fun clearAllTransactions()

    @Query("DELETE FROM accounts")
    suspend fun clearAllAccounts()

    @Query("DELETE FROM budgets")
    suspend fun clearAllBudgets()

    @Query("DELETE FROM savings_goals")
    suspend fun clearAllSavingsGoals()

    @Query("DELETE FROM bills")
    suspend fun clearAllBills()

    @Query("DELETE FROM recurring_transactions")
    suspend fun clearAllRecurringTransactions()

    @Query("DELETE FROM debts")
    suspend fun clearAllDebts()

    @Query("DELETE FROM credit_cards")
    suspend fun clearAllCreditCards()

    @Query("DELETE FROM assets")
    suspend fun clearAllAssets()

    @Query("DELETE FROM liabilities")
    suspend fun clearAllLiabilities()

    @Query("DELETE FROM net_worth_snapshots")
    suspend fun clearAllNetWorthSnapshots()

    @Query("DELETE FROM subscriptions")
    suspend fun clearAllSubscriptions()

    @Query("DELETE FROM receipts")
    suspend fun clearAllReceipts()

    @Transaction
    suspend fun wipeAllFinancialData() {
        clearAllTransactions()
        clearAllBudgets()
        clearAllSavingsGoals()
        clearAllBills()
        clearAllRecurringTransactions()
        clearAllDebts()
        clearAllCreditCards()
        clearAllAssets()
        clearAllLiabilities()
        clearAllNetWorthSnapshots()
        clearAllSubscriptions()
        clearAllReceipts()
        clearAllNotifications()
        clearAllAccounts()
    }
}
