package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "user_preferences")
data class UserPreferencesEntity(
    @PrimaryKey val id: Int = 1,
    val isOnboardingCompleted: Boolean = false,
    val accountMode: String = "LOCAL", // LOCAL or GUEST
    val userName: String = "MoneyFlow User",
    val selectedCountry: String = "United States",
    val baseCurrency: String = "USD",
    val selectedGoalsCsv: String = "",
    val monthlyIncomeMinor: Long = 0L,
    val monthlyBudgetMinor: Long = 0L,
    val themeMode: String = "SYSTEM", // LIGHT, DARK, SYSTEM
    val languageCode: String = "en", // en, ur, ar, hi, es, fr, de, pt, zh
    val hideBalance: Boolean = false,
    val hideInAppSwitcher: Boolean = false,
    val isProSubscriber: Boolean = false,
    val proPlanType: String = "FREE", // FREE, MONTHLY_PRO, YEARLY_PRO, TRIAL_PRO
    val proExpiresAt: Long? = null,
    val appLockPinHash: String? = null,
    val biometricEnabled: Boolean = false,
    val autoLockTimeoutSec: Int = 60,
    val notifyUpcomingBills: Boolean = true,
    val notifyOverdueBills: Boolean = true,
    val notifyBudgetWarnings: Boolean = true,
    val notifyRecurringTx: Boolean = true,
    val notifySavingsMilestones: Boolean = true,
    val notifyCreditCardDue: Boolean = true,
    val notifyLoanRepayments: Boolean = true,
    val notifySubscriptions: Boolean = true,
    val lastSyncedAt: Long? = null,
    val recentSearchesCsv: String = ""
)

@Entity(
    tableName = "accounts",
    indices = [Index(value = ["currency"]), Index(value = ["isArchived"])]
)
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String, // Cash, Bank account, Savings account, Credit card, Debit card, Mobile wallet, Digital wallet, Other accounts
    val currency: String,
    val openingBalanceMinor: Long,
    val colorHex: Long = 0xFF059669L,
    val iconName: String = "account_balance_wallet",
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "categories",
    indices = [Index(value = ["type"]), Index(value = ["name"])]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String, // INCOME, EXPENSE, TRANSFER
    val iconName: String,
    val colorHex: Long,
    val isCustom: Boolean = false
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["accountId"]),
        Index(value = ["toAccountId"]),
        Index(value = ["categoryId"]),
        Index(value = ["timestamp"]),
        Index(value = ["type"])
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountMinor: Long,
    val currency: String,
    val type: String, // INCOME, EXPENSE, TRANSFER
    val categoryId: Long?,
    val categoryName: String,
    val accountId: Long,
    val accountName: String,
    val toAccountId: Long? = null,
    val toAccountName: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val description: String,
    val notes: String = "",
    val paymentMethod: String = "Cash", // Cash, Card, Bank Transfer, Mobile Wallet, Digital Wallet, Other
    val attachmentUri: String? = null,
    val tagsCsv: String = "",
    val isGoalTransfer: Boolean = false,
    val recurringSourceId: Long? = null
)

@Entity(
    tableName = "budgets",
    indices = [Index(value = ["categoryId"]), Index(value = ["periodType"])]
)
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val limitMinor: Long,
    val currency: String,
    val periodType: String, // WEEKLY, MONTHLY, YEARLY, CUSTOM
    val categoryId: Long? = null,
    val categoryName: String? = null,
    val startDate: Long,
    val endDate: Long,
    val isPaused: Boolean = false,
    val alert50Sent: Boolean = false,
    val alert75Sent: Boolean = false,
    val alert90Sent: Boolean = false,
    val alert100Sent: Boolean = false
)

@Entity(
    tableName = "budget_categories",
    primaryKeys = ["budgetId", "categoryId"],
    indices = [Index(value = ["budgetId"]), Index(value = ["categoryId"])]
)
data class BudgetCategoryCrossRef(
    val budgetId: Long,
    val categoryId: Long
)

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val targetAmountMinor: Long,
    val currentSavedMinor: Long = 0L,
    val currency: String,
    val targetDate: Long,
    val description: String = "",
    val iconName: String = "savings",
    val colorHex: Long = 0xFF059669L,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "savings_contributions",
    foreignKeys = [
        ForeignKey(
            entity = SavingsGoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["goalId"])]
)
data class SavingsContributionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val goalId: Long,
    val amountMinor: Long,
    val isWithdrawal: Boolean = false,
    val sourceAccountId: Long? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val note: String = ""
)

@Entity(
    tableName = "bills",
    indices = [Index(value = ["dueDate"]), Index(value = ["isPaid"])]
)
data class BillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String, // Electricity, Gas, Water, Internet, Mobile, Rent, Insurance, Credit card payments, Education fees, Subscriptions, Loans, Other bills
    val amountMinor: Long,
    val currency: String,
    val dueDate: Long,
    val repeatSchedule: String, // NONE, DAILY, WEEKLY, MONTHLY, QUARTERLY, YEARLY, CUSTOM
    val customIntervalDays: Int = 30,
    val reminderHour: Int = 9,
    val isPaid: Boolean = false,
    val paidDate: Long? = null,
    val notes: String = ""
)

@Entity(
    tableName = "bill_payments",
    foreignKeys = [
        ForeignKey(
            entity = BillEntity::class,
            parentColumns = ["id"],
            childColumns = ["billId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["billId"])]
)
data class BillPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val billId: Long,
    val amountMinor: Long,
    val paidAt: Long = System.currentTimeMillis(),
    val accountId: Long? = null,
    val note: String = ""
)

@Entity(
    tableName = "recurring_transactions",
    indices = [Index(value = ["nextExecutionDate"]), Index(value = ["isPaused"])]
)
data class RecurringTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amountMinor: Long,
    val currency: String,
    val type: String, // INCOME, EXPENSE
    val categoryId: Long?,
    val categoryName: String,
    val accountId: Long,
    val accountName: String,
    val frequency: String, // DAILY, WEEKLY, MONTHLY, YEARLY, CUSTOM
    val customIntervalDays: Int = 30,
    val startDate: Long,
    val endDate: Long? = null,
    val lastExecutedDate: Long? = null,
    val nextExecutionDate: Long,
    val isPaused: Boolean = false,
    val isCancelled: Boolean = false
)

@Entity(
    tableName = "debts",
    indices = [Index(value = ["type"]), Index(value = ["isCompleted"])]
)
data class DebtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // BORROWED, LENT
    val personName: String,
    val principalMinor: Long,
    val paidOrReceivedMinor: Long = 0L,
    val currency: String,
    val startDate: Long,
    val dueDate: Long,
    val annualInterestRatePercent: Double = 0.0,
    val notes: String = "",
    val isCompleted: Boolean = false
)

@Entity(
    tableName = "debt_payments",
    foreignKeys = [
        ForeignKey(
            entity = DebtEntity::class,
            parentColumns = ["id"],
            childColumns = ["debtId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["debtId"])]
)
data class DebtPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val debtId: Long,
    val amountMinor: Long,
    val timestamp: Long = System.currentTimeMillis(),
    val note: String = ""
)

@Entity(tableName = "credit_cards")
data class CreditCardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cardName: String,
    val creditLimitMinor: Long,
    val currentOutstandingMinor: Long,
    val currency: String,
    val billingDayOfMonth: Int = 1,
    val dueDayOfMonth: Int = 15,
    val minimumPaymentMinor: Long = 0L,
    val reminderEnabled: Boolean = true,
    val colorHex: Long = 0xFF1E293BL
)

@Entity(
    tableName = "credit_card_payments",
    foreignKeys = [
        ForeignKey(
            entity = CreditCardEntity::class,
            parentColumns = ["id"],
            childColumns = ["cardId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["cardId"])]
)
data class CreditCardPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cardId: Long,
    val amountMinor: Long,
    val timestamp: Long = System.currentTimeMillis(),
    val note: String = ""
)

@Entity(tableName = "assets")
data class AssetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String, // Cash, Bank balances, Savings, Property, Vehicles, Investments, Other assets
    val valueMinor: Long,
    val currency: String,
    val isManuallyEstimated: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "liabilities")
data class LiabilityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String, // Loans, Credit cards, Personal debts, Other liabilities
    val amountMinor: Long,
    val currency: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "net_worth_snapshots")
data class NetWorthSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val totalAssetsMinor: Long,
    val totalLiabilitiesMinor: Long,
    val netWorthMinor: Long,
    val currency: String,
    val recordedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "subscriptions",
    indices = [Index(value = ["nextRenewalDate"]), Index(value = ["isActive"])]
)
data class SubscriptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String, // Streaming services, Software subscriptions, Mobile subscriptions, Internet packages, Memberships, Other recurring services
    val costMinor: Long,
    val currency: String,
    val billingFrequency: String, // WEEKLY, MONTHLY, QUARTERLY, YEARLY
    val nextRenewalDate: Long,
    val reminderEnabled: Boolean = true,
    val paymentAccountId: Long? = null,
    val paymentAccountName: String = "Default Account",
    val isActive: Boolean = true
)

@Entity(
    tableName = "receipts",
    indices = [Index(value = ["transactionId"]), Index(value = ["date"])]
)
data class ReceiptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val merchantName: String,
    val amountMinor: Long,
    val currency: String,
    val date: Long = System.currentTimeMillis(),
    val imageUri: String? = null,
    val transactionId: Long? = null,
    val notes: String = ""
)

@Entity(
    tableName = "tags",
    indices = [Index(value = ["name"], unique = true)]
)
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: Long = 0xFF3B82F6L
)

@Entity(
    tableName = "transaction_tags",
    primaryKeys = ["transactionId", "tagId"],
    indices = [Index(value = ["transactionId"]), Index(value = ["tagId"])]
)
data class TransactionTagCrossRef(
    val transactionId: Long,
    val tagId: Long
)

@Entity(
    tableName = "exchange_rates",
    indices = [Index(value = ["fromCurrency", "toCurrency"], unique = true)]
)
data class ExchangeRateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fromCurrency: String,
    val toCurrency: String,
    val rate: Double,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "notifications",
    indices = [Index(value = ["createdAt"]), Index(value = ["isRead"])]
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val message: String,
    val category: String, // BILL, BUDGET, RECURRING, SAVINGS, CREDIT_CARD, LOAN, SUBSCRIPTION
    val createdAt: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)

@Entity(
    tableName = "backup_history",
    indices = [Index(value = ["timestamp"])]
)
data class BackupHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val backupType: String, // LOCAL_JSON, CSV_EXPORT, MANUAL_SYNC, RESTORE
    val fileName: String,
    val recordCount: Int,
    val status: String, // SUCCESS, CONFLICT_RESOLVED, FAILED
    val timestamp: Long = System.currentTimeMillis(),
    val details: String = ""
)
