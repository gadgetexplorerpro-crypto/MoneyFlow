package com.example

import com.example.data.local.*
import com.example.domain.BudgetAlertLevel
import com.example.domain.FinancialEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun accountBalance_followsMandatoryFormula() {
        // Formula: Opening Balance + Income - Expenses + Incoming Transfers - Outgoing Transfers
        val cashAccount = AccountEntity(
            id = 1L,
            name = "Cash Wallet",
            type = "Cash",
            currency = "USD",
            openingBalanceMinor = 50_000L // $500.00
        )
        val bankAccount = AccountEntity(
            id = 2L,
            name = "Bank Account",
            type = "Bank account",
            currency = "USD",
            openingBalanceMinor = 100_000L // $1,000.00
        )

        val transactions = listOf(
            // Income to Cash: +$200.00
            TransactionEntity(
                id = 10L,
                amountMinor = 20_000L,
                currency = "USD",
                type = "INCOME",
                categoryId = 1L,
                categoryName = "Salary",
                accountId = 1L,
                accountName = "Cash Wallet",
                description = "Bonus"
            ),
            // Expense from Cash: -$150.00
            TransactionEntity(
                id = 11L,
                amountMinor = 15_000L,
                currency = "USD",
                type = "EXPENSE",
                categoryId = 2L,
                categoryName = "Groceries",
                accountId = 1L,
                accountName = "Cash Wallet",
                description = "Groceries"
            ),
            // Outgoing transfer from Cash (1) to Bank (2): -$100.00 from Cash, +$100.00 to Bank
            TransactionEntity(
                id = 12L,
                amountMinor = 10_000L,
                currency = "USD",
                type = "TRANSFER",
                categoryId = 3L,
                categoryName = "Cash-to-bank transfer",
                accountId = 1L,
                accountName = "Cash Wallet",
                toAccountId = 2L,
                toAccountName = "Bank Account",
                description = "Deposit"
            )
        )

        val cashSummary = FinancialEngine.calculateAccountBalance(cashAccount, transactions)
        val bankSummary = FinancialEngine.calculateAccountBalance(bankAccount, transactions)

        // Cash: 500 + 200 - 150 + 0 - 100 = $450.00 (45_000 minor)
        assertEquals(45_000L, cashSummary.currentBalanceMinor)
        // Bank: 1000 + 0 - 0 + 100 - 0 = $1,100.00 (110_000 minor)
        assertEquals(110_000L, bankSummary.currentBalanceMinor)
    }

    @Test
    fun transfersAndGoalContributions_doNotInflateIncomeOrExpense() {
        val now = System.currentTimeMillis()
        val accounts = listOf(
            AccountEntity(id = 1L, name = "Bank", type = "Bank account", currency = "PKR", openingBalanceMinor = 100_000_00L)
        )
        val transactions = listOf(
            TransactionEntity(
                id = 1L,
                amountMinor = 50_000_00L,
                currency = "PKR",
                type = "INCOME",
                categoryId = null,
                categoryName = "Salary",
                accountId = 1L,
                accountName = "Bank",
                timestamp = now,
                description = "Salary"
            ),
            TransactionEntity(
                id = 2L,
                amountMinor = 10_000_00L,
                currency = "PKR",
                type = "EXPENSE",
                categoryId = null,
                categoryName = "Food",
                accountId = 1L,
                accountName = "Bank",
                timestamp = now,
                description = "Dining"
            ),
            // Internal transfer should not count as income or expense
            TransactionEntity(
                id = 3L,
                amountMinor = 25_000_00L,
                currency = "PKR",
                type = "TRANSFER",
                categoryId = null,
                categoryName = "Transfer",
                accountId = 1L,
                accountName = "Bank",
                toAccountId = 1L,
                toAccountName = "Bank",
                timestamp = now,
                description = "Internal transfer"
            )
        )

        val overview = FinancialEngine.calculateCurrencyOverview(
            currency = "PKR",
            accounts = accounts,
            transactions = transactions,
            currentPeriodStart = now - 10_000L,
            currentPeriodEnd = now + 10_000L,
            previousPeriodStart = now - 100_000L,
            previousPeriodEnd = now - 20_000L
        )

        assertEquals(50_000_00L, overview.currentMonthIncomeMinor)
        assertEquals(10_000_00L, overview.currentMonthExpenseMinor)
        // Savings = 50,000 - 10,000 = 40,000 -> Savings Rate = (40,000 / 50,000) * 100 = 80%
        assertEquals(80, overview.savingsRatePercent)
    }

    @Test
    fun budgetProgressAndNetWorth_followMandatoryFormulas() {
        val now = System.currentTimeMillis()
        val budget = BudgetEntity(
            id = 1L,
            name = "Food Budget",
            limitMinor = 100_00L, // $100.00
            currency = "USD",
            periodType = "MONTHLY",
            categoryName = "Food",
            startDate = now - 50_000L,
            endDate = now + 50_000L
        )
        val transactions = listOf(
            TransactionEntity(
                id = 1L,
                amountMinor = 92_00L, // $92.00 -> 92% used
                currency = "USD",
                type = "EXPENSE",
                categoryId = null,
                categoryName = "Food",
                accountId = 1L,
                accountName = "Cash",
                timestamp = now,
                description = "Restaurant"
            )
        )

        val progress = FinancialEngine.calculateBudgetProgress(budget, transactions, now)
        assertEquals(92_00L, progress.spentMinor)
        assertEquals(8_00L, progress.remainingMinor) // Budget Limit - Eligible Expenses
        assertEquals(92, progress.percentageUsed)
        assertEquals(BudgetAlertLevel.REACHED_90, progress.alertLevel)

        // Net Worth = Total Assets - Total Liabilities
        val assets = listOf(AssetEntity(id = 1L, name = "House", category = "Property", valueMinor = 250_000_00L, currency = "USD"))
        val liabilities = listOf(LiabilityEntity(id = 1L, name = "Mortgage", category = "Loans", amountMinor = 100_000_00L, currency = "USD"))
        val (totalA, totalL, netWorth) = FinancialEngine.calculateNetWorthMinor(
            currency = "USD",
            accountBalances = emptyList(),
            manualAssets = assets,
            manualLiabilities = liabilities,
            debts = emptyList(),
            creditCards = emptyList()
        )
        assertEquals(250_000_00L, totalA)
        assertEquals(100_000_00L, totalL)
        assertEquals(150_000_00L, netWorth)
    }
}
