package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserPreferencesEntity::class,
        AccountEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        BudgetEntity::class,
        BudgetCategoryCrossRef::class,
        SavingsGoalEntity::class,
        SavingsContributionEntity::class,
        BillEntity::class,
        BillPaymentEntity::class,
        RecurringTransactionEntity::class,
        DebtEntity::class,
        DebtPaymentEntity::class,
        CreditCardEntity::class,
        CreditCardPaymentEntity::class,
        AssetEntity::class,
        LiabilityEntity::class,
        NetWorthSnapshotEntity::class,
        SubscriptionEntity::class,
        ReceiptEntity::class,
        TagEntity::class,
        TransactionTagCrossRef::class,
        ExchangeRateEntity::class,
        NotificationEntity::class,
        BackupHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MoneyFlowDatabase : RoomDatabase() {
    abstract fun moneyFlowDao(): MoneyFlowDao

    companion object {
        @Volatile
        private var INSTANCE: MoneyFlowDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Prepared migration support for future schema upgrades
            }
        }

        fun getDatabase(context: Context): MoneyFlowDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MoneyFlowDatabase::class.java,
                    "moneyflow_database.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
