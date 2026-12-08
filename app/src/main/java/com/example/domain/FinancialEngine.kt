package com.example.domain

import com.example.data.local.AccountEntity
import com.example.data.local.AssetEntity
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.CreditCardEntity
import com.example.data.local.DebtEntity
import com.example.data.local.LiabilityEntity
import com.example.data.local.SubscriptionEntity
import com.example.data.local.TransactionEntity
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.pow

data class CurrencyInfo(
    val code: String,
    val name: String,
    val symbol: String,
    val country: String,
    val decimalDigits: Int = 2
)

data class AccountBalanceSummary(
    val account: AccountEntity,
    val incomeMinor: Long,
    val expenseMinor: Long,
    val incomingTransferMinor: Long,
    val outgoingTransferMinor: Long,
    val currentBalanceMinor: Long
)

data class CurrencyOverview(
    val currency: String,
    val totalBalanceMinor: Long,
    val totalIncomeMinor: Long,
    val totalExpenseMinor: Long,
    val currentMonthIncomeMinor: Long,
    val currentMonthExpenseMinor: Long,
    val previousMonthExpenseMinor: Long,
    val monthlySavingsMinor: Long,
    val savingsRatePercent: Int,
    val availableMoneyMinor: Long
)

data class BudgetProgressSummary(
    val budget: BudgetEntity,
    val spentMinor: Long,
    val remainingMinor: Long,
    val percentageUsed: Int,
    val daysRemaining: Int,
    val alertLevel: BudgetAlertLevel
)

enum class BudgetAlertLevel {
    NORMAL,
    REACHED_50,
    REACHED_75,
    REACHED_90,
    EXCEEDED
}

data class LoanAmortizationResult(
    val monthlyInstallment: BigDecimal,
    val totalRepayment: BigDecimal,
    val totalInterest: BigDecimal
)

object FinancialEngine {

    val supportedCurrencies: List<CurrencyInfo> = listOf(
        CurrencyInfo("USD", "US Dollar", "$", "United States", 2),
        CurrencyInfo("PKR", "Pakistani Rupee", "Rs", "Pakistan", 2),
        CurrencyInfo("INR", "Indian Rupee", "₹", "India", 2),
        CurrencyInfo("GBP", "British Pound", "£", "United Kingdom", 2),
        CurrencyInfo("EUR", "Euro", "€", "Europe", 2),
        CurrencyInfo("CAD", "Canadian Dollar", "CA$", "Canada", 2),
        CurrencyInfo("AUD", "Australian Dollar", "A$", "Australia", 2),
        CurrencyInfo("AED", "UAE Dirham", "AED", "United Arab Emirates", 2),
        CurrencyInfo("SAR", "Saudi Riyal", "SAR", "Saudi Arabia", 2),
        CurrencyInfo("BDT", "Bangladeshi Taka", "৳", "Bangladesh", 2),
        CurrencyInfo("JPY", "Japanese Yen", "¥", "Japan", 0),
        CurrencyInfo("CNY", "Chinese Yuan", "¥", "China", 2),
        CurrencyInfo("CHF", "Swiss Franc", "CHF", "Switzerland", 2),
        CurrencyInfo("SGD", "Singapore Dollar", "S$", "Singapore", 2),
        CurrencyInfo("MYR", "Malaysian Ringgit", "RM", "Malaysia", 2),
        CurrencyInfo("TRY", "Turkish Lira", "₺", "Turkey", 2),
        CurrencyInfo("BRL", "Brazilian Real", "R$", "Brazil", 2),
        CurrencyInfo("ZAR", "South African Rand", "R", "South Africa", 2)
    )

    val supportedCountries: List<String> = listOf(
        "Pakistan",
        "India",
        "United States",
        "United Kingdom",
        "Canada",
        "Germany (Europe)",
        "France (Europe)",
        "Spain (Europe)",
        "United Arab Emirates",
        "Saudi Arabia",
        "Bangladesh",
        "Australia",
        "Japan",
        "China",
        "Malaysia",
        "Singapore",
        "Turkey",
        "Brazil"
    )

    val defaultFinancialGoals: List<String> = listOf(
        "Track daily expenses",
        "Build an emergency fund",
        "Save for a major purchase",
        "Pay off debt & loans",
        "Stick to a monthly budget",
        "Grow investments & net worth",
        "Control subscription costs"
    )

    fun currencyForCode(code: String): CurrencyInfo {
        return supportedCurrencies.find { it.code.equals(code, ignoreCase = true) }
            ?: CurrencyInfo(code.uppercase(), code.uppercase(), code.uppercase(), "International", 2)
    }

    fun minorFactor(currencyCode: String): Long {
        val digits = currencyForCode(currencyCode).decimalDigits
        return if (digits == 0) 1L else 100L
    }

    fun parseMajorToMinor(input: String, currencyCode: String = "USD"): Long {
        val cleaned = input.trim().replace(",", "")
        if (cleaned.isEmpty()) return 0L
        return try {
            val bd = BigDecimal(cleaned)
            val digits = currencyForCode(currencyCode).decimalDigits
            if (digits == 0) {
                bd.setScale(0, RoundingMode.HALF_UP).longValueExact()
            } else {
                bd.multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).longValueExact()
            }
        } catch (e: Exception) {
            0L
        }
    }

    fun minorToMajorDouble(amountMinor: Long, currencyCode: String = "USD"): Double {
        val digits = currencyForCode(currencyCode).decimalDigits
        return if (digits == 0) amountMinor.toDouble() else amountMinor.toDouble() / 100.0
    }

    fun formatMinor(
        amountMinor: Long,
        currencyCode: String = "USD",
        hideBalance: Boolean = false,
        includeSign: Boolean = false
    ): String {
        if (hideBalance) {
            val symbol = currencyForCode(currencyCode).symbol
            return "$symbol ••••••"
        }
        val info = currencyForCode(currencyCode)
        val isNegative = amountMinor < 0L
        val absMinor = kotlin.math.abs(amountMinor)
        val numberFormat = NumberFormat.getNumberInstance(Locale.US)
        val formattedNumber = if (info.decimalDigits == 0) {
            numberFormat.maximumFractionDigits = 0
            numberFormat.minimumFractionDigits = 0
            numberFormat.format(absMinor)
        } else {
            val bd = BigDecimal(absMinor).divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
            numberFormat.maximumFractionDigits = 2
            numberFormat.minimumFractionDigits = 2
            numberFormat.format(bd)
        }
        val signPrefix = when {
            isNegative -> "-"
            includeSign && amountMinor > 0L -> "+"
            else -> ""
        }
        return "$signPrefix${info.symbol} $formattedNumber"
    }

    /**
     * Mandatory Rule 30:
     * Account balance = Opening Balance + Income - Expenses + Incoming Transfers - Outgoing Transfers
     */
    fun calculateAccountBalance(
        account: AccountEntity,
        transactions: List<TransactionEntity>
    ): AccountBalanceSummary {
        var income = 0L
        var expense = 0L
        var incomingTransfers = 0L
        var outgoingTransfers = 0L

        for (tx in transactions) {
            when (tx.type.uppercase()) {
                "INCOME" -> {
                    if (tx.accountId == account.id) {
                        income += tx.amountMinor
                    }
                }
                "EXPENSE" -> {
                    if (tx.accountId == account.id) {
                        expense += tx.amountMinor
                    }
                }
                "TRANSFER" -> {
                    if (tx.accountId == account.id) {
                        outgoingTransfers += tx.amountMinor
                    }
                    if (tx.toAccountId == account.id) {
                        incomingTransfers += tx.amountMinor
                    }
                }
            }
        }

        val currentBalance = account.openingBalanceMinor + income - expense + incomingTransfers - outgoingTransfers
        return AccountBalanceSummary(
            account = account,
            incomeMinor = income,
            expenseMinor = expense,
            incomingTransferMinor = incomingTransfers,
            outgoingTransferMinor = outgoingTransfers,
            currentBalanceMinor = currentBalance
        )
    }

    /**
     * Calculates financial overview strictly per currency (never adding different currencies together).
     * Transfers and internal savings goal contributions (isGoalTransfer == true) are never counted as income or expense.
     */
    fun calculateCurrencyOverview(
        currency: String,
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        currentPeriodStart: Long,
        currentPeriodEnd: Long,
        previousPeriodStart: Long,
        previousPeriodEnd: Long
    ): CurrencyOverview {
        val currencyAccounts = accounts.filter { !it.isArchived && it.currency.equals(currency, ignoreCase = true) }
        val accountBalances = currencyAccounts.map { calculateAccountBalance(it, transactions) }
        val totalBalanceMinor = accountBalances.sumOf { it.currentBalanceMinor }

        val currencyTxs = transactions.filter {
            it.currency.equals(currency, ignoreCase = true) && !it.isGoalTransfer
        }

        var totalIncome = 0L
        var totalExpense = 0L
        var currentMonthIncome = 0L
        var currentMonthExpense = 0L
        var prevMonthExpense = 0L

        for (tx in currencyTxs) {
            when (tx.type.uppercase()) {
                "INCOME" -> {
                    totalIncome += tx.amountMinor
                    if (tx.timestamp in currentPeriodStart..currentPeriodEnd) {
                        currentMonthIncome += tx.amountMinor
                    }
                }
                "EXPENSE" -> {
                    totalExpense += tx.amountMinor
                    if (tx.timestamp in currentPeriodStart..currentPeriodEnd) {
                        currentMonthExpense += tx.amountMinor
                    } else if (tx.timestamp in previousPeriodStart..previousPeriodEnd) {
                        prevMonthExpense += tx.amountMinor
                    }
                }
            }
        }

        val monthlySavings = currentMonthIncome - currentMonthExpense
        val savingsRate = calculateSavingsRatePercent(monthlySavings, currentMonthIncome)
        return CurrencyOverview(
            currency = currency,
            totalBalanceMinor = totalBalanceMinor,
            totalIncomeMinor = totalIncome,
            totalExpenseMinor = totalExpense,
            currentMonthIncomeMinor = currentMonthIncome,
            currentMonthExpenseMinor = currentMonthExpense,
            previousMonthExpenseMinor = prevMonthExpense,
            monthlySavingsMinor = monthlySavings,
            savingsRatePercent = savingsRate,
            availableMoneyMinor = totalBalanceMinor
        )
    }

    /**
     * Mandatory Rule 30:
     * Savings Rate = (Savings / Income) * 100
     */
    fun calculateSavingsRatePercent(savingsMinor: Long, incomeMinor: Long): Int {
        if (incomeMinor <= 0L) return 0
        val rate = (savingsMinor.toDouble() / incomeMinor.toDouble()) * 100.0
        return rate.toInt().coerceIn(-100, 100)
    }

    /**
     * Mandatory Rule 30:
     * Net Worth = Total Assets - Total Liabilities
     */
    fun calculateNetWorthMinor(
        currency: String,
        accountBalances: List<AccountBalanceSummary>,
        manualAssets: List<AssetEntity>,
        manualLiabilities: List<LiabilityEntity>,
        debts: List<DebtEntity>,
        creditCards: List<CreditCardEntity>
    ): Triple<Long, Long, Long> {
        val verifiedAccountAssets = accountBalances
            .filter { it.account.currency.equals(currency, ignoreCase = true) && it.currentBalanceMinor > 0L }
            .sumOf { it.currentBalanceMinor }

        val negativeAccountLiabilities = accountBalances
            .filter { it.account.currency.equals(currency, ignoreCase = true) && it.currentBalanceMinor < 0L }
            .sumOf { kotlin.math.abs(it.currentBalanceMinor) }

        val customAssets = manualAssets
            .filter { it.currency.equals(currency, ignoreCase = true) }
            .sumOf { it.valueMinor }

        val lentRemainingAssets = debts
            .filter { !it.isCompleted && it.type == "LENT" && it.currency.equals(currency, ignoreCase = true) }
            .sumOf { (it.principalMinor - it.paidOrReceivedMinor).coerceAtLeast(0L) }

        val customLiabilities = manualLiabilities
            .filter { it.currency.equals(currency, ignoreCase = true) }
            .sumOf { it.amountMinor }

        val borrowedRemainingLiabilities = debts
            .filter { !it.isCompleted && it.type == "BORROWED" && it.currency.equals(currency, ignoreCase = true) }
            .sumOf { (it.principalMinor - it.paidOrReceivedMinor).coerceAtLeast(0L) }

        val creditCardLiabilities = creditCards
            .filter { it.currency.equals(currency, ignoreCase = true) }
            .sumOf { it.currentOutstandingMinor }

        val totalAssets = verifiedAccountAssets + customAssets + lentRemainingAssets
        val totalLiabilities = negativeAccountLiabilities + customLiabilities + borrowedRemainingLiabilities + creditCardLiabilities
        val netWorth = totalAssets - totalLiabilities
        return Triple(totalAssets, totalLiabilities, netWorth)
    }

    /**
     * Mandatory Rule 30:
     * Budget Remaining = Budget Limit - Eligible Expenses
     */
    fun calculateBudgetProgress(
        budget: BudgetEntity,
        transactions: List<TransactionEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): BudgetProgressSummary {
        val eligibleExpenses = transactions.filter { tx ->
            tx.type.equals("EXPENSE", ignoreCase = true) &&
                !tx.isGoalTransfer &&
                tx.currency.equals(budget.currency, ignoreCase = true) &&
                tx.timestamp in budget.startDate..budget.endDate &&
                (budget.categoryName.isNullOrBlank() || tx.categoryName.equals(budget.categoryName, ignoreCase = true))
        }.sumOf { it.amountMinor }

        val remainingMinor = budget.limitMinor - eligibleExpenses
        val percentageUsed = if (budget.limitMinor > 0L) {
            ((eligibleExpenses.toDouble() / budget.limitMinor.toDouble()) * 100.0).toInt()
        } else {
            0
        }

        val alertLevel = when {
            percentageUsed > 100 -> BudgetAlertLevel.EXCEEDED
            percentageUsed >= 90 -> BudgetAlertLevel.REACHED_90
            percentageUsed >= 75 -> BudgetAlertLevel.REACHED_75
            percentageUsed >= 50 -> BudgetAlertLevel.REACHED_50
            else -> BudgetAlertLevel.NORMAL
        }

        val msLeft = (budget.endDate - nowMillis).coerceAtLeast(0L)
        val daysRemaining = (msLeft / (1000L * 60L * 60L * 24L)).toInt()

        return BudgetProgressSummary(
            budget = budget,
            spentMinor = eligibleExpenses,
            remainingMinor = remainingMinor,
            percentageUsed = percentageUsed,
            daysRemaining = daysRemaining,
            alertLevel = alertLevel
        )
    }

    /**
     * Loan & EMI Calculator using exact BigDecimal rounding
     */
    fun calculateLoanAmortization(
        principal: Double,
        annualInterestPercent: Double,
        durationMonths: Int
    ): LoanAmortizationResult {
        if (principal <= 0.0 || durationMonths <= 0) {
            return LoanAmortizationResult(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO)
        }
        if (annualInterestPercent <= 0.0) {
            val monthly = BigDecimal(principal).divide(BigDecimal(durationMonths), 2, RoundingMode.HALF_UP)
            val total = BigDecimal(principal).setScale(2, RoundingMode.HALF_UP)
            return LoanAmortizationResult(monthly, total, BigDecimal.ZERO)
        }
        val monthlyRate = (annualInterestPercent / 100.0) / 12.0
        val factor = (1.0 + monthlyRate).pow(durationMonths.toDouble())
        val emiDouble = principal * monthlyRate * factor / (factor - 1.0)
        val totalRepaymentDouble = emiDouble * durationMonths
        val totalInterestDouble = totalRepaymentDouble - principal

        return LoanAmortizationResult(
            monthlyInstallment = BigDecimal(emiDouble).setScale(2, RoundingMode.HALF_UP),
            totalRepayment = BigDecimal(totalRepaymentDouble).setScale(2, RoundingMode.HALF_UP),
            totalInterest = BigDecimal(totalInterestDouble).setScale(2, RoundingMode.HALF_UP)
        )
    }

    fun calculateMonthlySubscriptionCostMinor(subscriptions: List<SubscriptionEntity>, currency: String): Long {
        return subscriptions
            .filter { it.isActive && it.currency.equals(currency, ignoreCase = true) }
            .sumOf { sub ->
                when (sub.billingFrequency.uppercase()) {
                    "WEEKLY" -> (sub.costMinor * 52L) / 12L
                    "QUARTERLY" -> sub.costMinor / 3L
                    "YEARLY" -> sub.costMinor / 12L
                    else -> sub.costMinor // MONTHLY
                }
            }
    }

    fun defaultCategories(): List<CategoryEntity> {
        val incomeCategories = listOf(
            Triple("Salary", "payments", 0xFF10B981L),
            Triple("Freelancing", "laptop_mac", 0xFF059669L),
            Triple("Business income", "storefront", 0xFF0D9488L),
            Triple("Investments", "trending_up", 0xFF2563EBL),
            Triple("Gifts", "card_giftcard", 0xFF8B5CF6L),
            Triple("Rental income", "apartment", 0xFFD97706L),
            Triple("Other income", "add_circle", 0xFF14B8A6L)
        ).map { (name, icon, color) ->
            CategoryEntity(name = name, type = "INCOME", iconName = icon, colorHex = color, isCustom = false)
        }

        val expenseCategories = listOf(
            Triple("Food", "restaurant", 0xFFEF4444L),
            Triple("Groceries", "shopping_cart", 0xFFF97316L),
            Triple("Transport", "directions_bus", 0xFF3B82F6L),
            Triple("Fuel", "local_gas_station", 0xFFEAB308L),
            Triple("Shopping", "shopping_bag", 0xFFEC4899L),
            Triple("Rent", "home", 0xFF6366F1L),
            Triple("Electricity", "bolt", 0xFFF59E0BL),
            Triple("Internet", "wifi", 0xFF06B6D4L),
            Triple("Mobile bills", "smartphone", 0xFF0EA5E9L),
            Triple("Education", "school", 0xFF8B5CF6L),
            Triple("Healthcare", "medical_services", 0xFFE11D48L),
            Triple("Entertainment", "movie", 0xFFA855F7L),
            Triple("Travel", "flight", 0xFF14B8A6L),
            Triple("Clothing", "checkroom", 0xFFD946EFL),
            Triple("Personal care", "spa", 0xFFF43F5EL),
            Triple("Insurance", "verified_user", 0xFF475569L),
            Triple("Subscriptions", "autorenew", 0xFF7C3AEDL),
            Triple("Family expenses", "family_restroom", 0xFFFB7185L),
            Triple("Other expenses", "more_horiz", 0xFF64748BL)
        ).map { (name, icon, color) ->
            CategoryEntity(name = name, type = "EXPENSE", iconName = icon, colorHex = color, isCustom = false)
        }

        val transferCategories = listOf(
            CategoryEntity(name = "Account-to-account transfer", type = "TRANSFER", iconName = "swap_horiz", colorHex = 0xFF3B82F6L, isCustom = false),
            CategoryEntity(name = "Cash-to-bank transfer", type = "TRANSFER", iconName = "account_balance", colorHex = 0xFF2563EBL, isCustom = false),
            CategoryEntity(name = "Wallet transfer", type = "TRANSFER", iconName = "account_balance_wallet", colorHex = 0xFF0891B2L, isCustom = false)
        )

        return incomeCategories + expenseCategories + transferCategories
    }
}
