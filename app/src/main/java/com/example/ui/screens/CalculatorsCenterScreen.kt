package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.ExchangeRateEntity
import com.example.domain.FinancialEngine
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.pow

data class CalculatorSpec(
    val id: Int,
    val title: String,
    val subtitle: String,
    val labelA: String,
    val defaultA: String,
    val labelB: String,
    val defaultB: String,
    val labelC: String? = null,
    val defaultC: String = "0"
)

@Composable
fun FinancialCalculatorsCenterScreen(
    baseCurrency: String,
    savedExchangeRates: List<ExchangeRateEntity>,
    onSaveExchangeRate: (String, String, String) -> Unit,
    onBack: () -> Unit
) {
    val all20Calculators = remember {
        listOf(
            CalculatorSpec(1, "1. Basic Calculator", "Add, subtract, multiply & divide two numbers", "First Number (A)", "1250", "Second Number (B)", "350", "Operation (1=Add, 2=Sub, 3=Mul, 4=Div)", "1"),
            CalculatorSpec(2, "2. Percentage Calculator", "Calculate X% of Y and percentage changes", "Percentage (X%)", "15", "Base Amount (Y)", "2400"),
            CalculatorSpec(3, "3. Discount Calculator", "Final price & money saved after discount %", "Original Price", "450", "Discount (%)", "20", "Extra Tax (%)", "0"),
            CalculatorSpec(4, "4. Tax Calculator", "Calculate income or sales tax & net/gross amount", "Amount", "5000", "Tax Rate (%)", "18"),
            CalculatorSpec(5, "5. VAT Calculator", "Add or extract Value Added Tax (VAT)", "Net Price", "1000", "VAT Rate (%)", "15"),
            CalculatorSpec(6, "6. Loan Calculator", "Monthly installment, total repayment & total interest", "Loan Principal", "15000", "Annual Interest (%)", "8.5", "Duration (Months)", "36"),
            CalculatorSpec(7, "7. EMI Calculator", "Equated Monthly Installment for home, car or personal loan", "Loan Amount", "25000", "Interest Rate (% p.a.)", "9.2", "Tenure (Months)", "48"),
            CalculatorSpec(8, "8. Compound Interest Calculator", "Growth with compound frequency", "Principal", "10000", "Annual Rate (%)", "7.5", "Years", "10"),
            CalculatorSpec(9, "9. Simple Interest Calculator", "Standard simple interest I = P × R × T", "Principal", "10000", "Annual Rate (%)", "6.0", "Years", "5"),
            CalculatorSpec(10, "10. Savings Calculator", "Future value of monthly recurring savings", "Monthly Contribution", "300", "Annual Return (%)", "6.5", "Years", "10"),
            CalculatorSpec(11, "11. Investment Growth Calculator", "Lump-sum + monthly contribution portfolio projection", "Initial Lump Sum", "5000", "Monthly Addition", "250", "Annual Return (%) over 10 yrs", "8.0"),
            CalculatorSpec(12, "12. Retirement Savings Calculator", "Projected retirement corpus at target age", "Current Age", "30", "Retirement Age", "60", "Monthly Investment", "500"),
            CalculatorSpec(13, "13. Profit and Loss Calculator", "Gross profit/loss and profit margin %", "Cost Price", "800", "Selling Price", "1120"),
            CalculatorSpec(14, "14. Currency Conversion Calculator", "Manual/stored exchange rate converter (no invented rates)", "Amount to Convert", "100", "Manual Exchange Rate", "278.50"),
            CalculatorSpec(15, "15. Tip Calculator", "Calculate gratuity & total bill", "Bill Amount", "85", "Tip (%)", "15"),
            CalculatorSpec(16, "16. Split Bill Calculator", "Divide bill & tip evenly among friends", "Total Bill", "180", "Tip (%)", "10", "Number of People", "4"),
            CalculatorSpec(17, "17. Budget Calculator (50/30/20 Rule)", "Allocate income into Needs (50%), Wants (30%) & Savings (20%)", "Monthly After-Tax Income", "3500", "Custom Savings Target (%)", "20"),
            CalculatorSpec(18, "18. Net Worth Calculator", "Total Assets minus Total Liabilities", "Total Assets", "125000", "Total Liabilities", "38000"),
            CalculatorSpec(19, "19. Debt Payoff Calculator", "Months to pay off debt & interest cost", "Total Debt Balance", "6000", "Annual APR (%)", "14.0", "Monthly Payment", "300"),
            CalculatorSpec(20, "20. Salary Calculator", "Convert annual/monthly/hourly gross & net pay", "Monthly Gross Salary", "4200", "Deductions & Tax (%)", "15", "Hours Worked per Week", "40")
        )
    }

    var selectedCalc by remember { mutableStateOf(all20Calculators.first()) }
    var inputA by remember(selectedCalc) { mutableStateOf(selectedCalc.defaultA) }
    var inputB by remember(selectedCalc) { mutableStateOf(selectedCalc.defaultB) }
    var inputC by remember(selectedCalc) { mutableStateOf(selectedCalc.defaultC) }

    var fromCurr by remember { mutableStateOf(baseCurrency) }
    var toCurr by remember { mutableStateOf(if (baseCurrency == "USD") "PKR" else "USD") }

    Scaffold(
        topBar = {
            SubScreenTopBar(
                title = "Financial Calculator Center",
                subtitle = "All 20 calculators operate 100% locally offline",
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
                Text("Select a Calculator (1–20)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(all20Calculators) { spec ->
                        FilterChip(
                            selected = selectedCalc.id == spec.id,
                            onClick = { selectedCalc = spec },
                            label = { Text(spec.title) }
                        )
                    }
                }
            }

            // Active Calculator Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Default.Calculate, contentDescription = null, tint = EmeraldPrimary)
                            Column {
                                Text(selectedCalc.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(selectedCalc.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        if (selectedCalc.id == 14) {
                            // Currency Conversion Special UI with saved exchange rates & timestamp
                            Text(
                                "MoneyFlow never invents exchange rates. Enter your verified rate or choose a saved rate below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = fromCurr,
                                    onValueChange = { fromCurr = it.uppercase() },
                                    label = { Text("From Currency") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = toCurr,
                                    onValueChange = { toCurr = it.uppercase() },
                                    label = { Text("To Currency") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = inputA,
                            onValueChange = { inputA = it },
                            label = { Text(selectedCalc.labelA) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = inputB,
                            onValueChange = { inputB = it },
                            label = { Text(selectedCalc.labelB) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        val thirdLabel = selectedCalc.labelC
                        if (thirdLabel != null) {
                            OutlinedTextField(
                                value = inputC,
                                onValueChange = { inputC = it },
                                label = { Text(thirdLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (selectedCalc.id == 14) {
                            Button(
                                onClick = { onSaveExchangeRate(fromCurr, toCurr, inputB) }
                            ) {
                                Text("Save Rate (1 $fromCurr = $inputB $toCurr)")
                            }
                            if (savedExchangeRates.isNotEmpty()) {
                                val df = SimpleDateFormat("MMM d, yyyy HH:mm", Locale.US)
                                Text("Saved Exchange Rates:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                savedExchangeRates.forEach { rateObj ->
                                    Text(
                                        text = "• 1 ${rateObj.fromCurrency} = ${rateObj.rate} ${rateObj.toCurrency} (Last updated: ${df.format(Date(rateObj.updatedAt))})",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.clickable {
                                            fromCurr = rateObj.fromCurrency
                                            toCurr = rateObj.toCurrency
                                            inputB = rateObj.rate.toString()
                                        }
                                    )
                                }
                            }
                        }

                        HorizontalDivider()

                        val a = inputA.toDoubleOrNull() ?: 0.0
                        val b = inputB.toDoubleOrNull() ?: 0.0
                        val c = inputC.toDoubleOrNull() ?: 0.0

                        val calculationSummary = remember(selectedCalc.id, a, b, c, fromCurr, toCurr) {
                            computeCalculatorOutput(selectedCalc.id, a, b, c, baseCurrency, fromCurr, toCurr)
                        }

                        Text("Calculated Results", style = MaterialTheme.typography.labelLarge, color = EmeraldPrimary)
                        calculationSummary.forEach { line ->
                            Text(line, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Directory of All 20 Calculators for instant jumping
            item {
                Text("All 20 Calculators Directory", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(all20Calculators) { spec ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selectedCalc.id == spec.id) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedCalc = spec }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(spec.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(spec.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

private fun computeCalculatorOutput(
    calcId: Int,
    a: Double,
    b: Double,
    c: Double,
    baseCurrency: String,
    fromCurr: String,
    toCurr: String
): List<String> {
    fun fmt(v: Double) = String.format(Locale.US, "%,.2f", v)
    return when (calcId) {
        1 -> {
            val sum = a + b
            val diff = a - b
            val prod = a * b
            val quot = if (b != 0.0) fmt(a / b) else "Undefined (division by 0)"
            listOf(
                "Addition (A + B): ${fmt(sum)}",
                "Subtraction (A - B): ${fmt(diff)}",
                "Multiplication (A × B): ${fmt(prod)}",
                "Division (A ÷ B): $quot"
            )
        }
        2 -> {
            val pctOf = (a / 100.0) * b
            val increased = b + pctOf
            val decreased = b - pctOf
            listOf(
                "${fmt(a)}% of ${fmt(b)} = ${fmt(pctOf)}",
                "After +${fmt(a)}% increase = ${fmt(increased)}",
                "After -${fmt(a)}% decrease = ${fmt(decreased)}"
            )
        }
        3 -> {
            val savings = a * (b / 100.0)
            val discounted = a - savings
            val tax = discounted * (c / 100.0)
            val finalPay = discounted + tax
            listOf(
                "You Save: $baseCurrency ${fmt(savings)}",
                "Discounted Price: $baseCurrency ${fmt(discounted)}",
                "Final Payable (with ${fmt(c)}% tax): $baseCurrency ${fmt(finalPay)}"
            )
        }
        4 -> {
            val taxAmt = a * (b / 100.0)
            listOf(
                "Tax Amount (${fmt(b)}%): $baseCurrency ${fmt(taxAmt)}",
                "Gross Total (Tax Added): $baseCurrency ${fmt(a + taxAmt)}",
                "Net Take-Home (Tax Deducted): $baseCurrency ${fmt(a - taxAmt)}"
            )
        }
        5 -> {
            val vatAdded = a * (b / 100.0)
            val gross = a + vatAdded
            val vatExtracted = a - (a / (1.0 + (b / 100.0)))
            listOf(
                "VAT Added (+${fmt(b)}%): $baseCurrency ${fmt(vatAdded)} → Total: $baseCurrency ${fmt(gross)}",
                "If $baseCurrency ${fmt(a)} is VAT-inclusive, Embedded VAT = $baseCurrency ${fmt(vatExtracted)}"
            )
        }
        6, 7 -> {
            val res = FinancialEngine.calculateLoanAmortization(a, b, c.toInt().coerceAtLeast(1))
            listOf(
                "Monthly Installment (EMI): $baseCurrency ${res.monthlyInstallment}",
                "Total Interest Payable: $baseCurrency ${res.totalInterest}",
                "Total Repayment Amount: $baseCurrency ${res.totalRepayment}",
                "Note: Estimate based on reducing-balance monthly schedule."
            )
        }
        8 -> {
            val years = c.coerceAtLeast(1.0)
            val maturity = a * (1.0 + (b / 100.0) / 12.0).pow(12.0 * years)
            val compoundEarned = maturity - a
            listOf(
                "Maturity Value (Monthly Compounding): $baseCurrency ${fmt(maturity)}",
                "Total Compound Interest Earned: $baseCurrency ${fmt(compoundEarned)}"
            )
        }
        9 -> {
            val interest = a * (b / 100.0) * c
            val total = a + interest
            listOf(
                "Simple Interest Earned: $baseCurrency ${fmt(interest)}",
                "Total Final Value: $baseCurrency ${fmt(total)}"
            )
        }
        10 -> {
            val months = (c * 12.0).coerceAtLeast(1.0)
            val r = (b / 100.0) / 12.0
            val fv = if (r > 0.0) a * (((1.0 + r).pow(months) - 1.0) / r) else a * months
            val contributed = a * months
            listOf(
                "Projected Savings Balance: $baseCurrency ${fmt(fv)}",
                "Total Principal Contributed: $baseCurrency ${fmt(contributed)}",
                "Investment Growth Earned: $baseCurrency ${fmt(fv - contributed)}"
            )
        }
        11 -> {
            val years = 10.0
            val months = years * 12.0
            val r = (c / 100.0) / 12.0
            val lumpFv = a * (1.0 + r).pow(months)
            val sipFv = if (r > 0.0) b * (((1.0 + r).pow(months) - 1.0) / r) else b * months
            val totalFv = lumpFv + sipFv
            listOf(
                "10-Year Portfolio Value: $baseCurrency ${fmt(totalFv)}",
                "From Initial Lump Sum: $baseCurrency ${fmt(lumpFv)}",
                "From Monthly Contributions: $baseCurrency ${fmt(sipFv)}"
            )
        }
        12 -> {
            val yearsToRetire = (b - a).coerceAtLeast(1.0)
            val months = yearsToRetire * 12.0
            val r = 0.07 / 12.0 // 7% standard conservative annual return
            val corpus = c * (((1.0 + r).pow(months) - 1.0) / r)
            val monthly4PctRule = (corpus * 0.04) / 12.0
            listOf(
                "Years to Retirement: ${yearsToRetire.toInt()} years",
                "Projected Retirement Corpus (at 7% p.a.): $baseCurrency ${fmt(corpus)}",
                "Estimated Safe Monthly Withdrawal (4% rule): $baseCurrency ${fmt(monthly4PctRule)}"
            )
        }
        13 -> {
            val diff = b - a
            val pct = if (a > 0.0) (diff / a) * 100.0 else 0.0
            val margin = if (b > 0.0) (diff / b) * 100.0 else 0.0
            if (diff >= 0.0) {
                listOf(
                    "Gross Profit: $baseCurrency ${fmt(diff)}",
                    "Markup on Cost: ${fmt(pct)}%",
                    "Gross Margin on Revenue: ${fmt(margin)}%"
                )
            } else {
                listOf(
                    "Net Loss: $baseCurrency ${fmt(kotlin.math.abs(diff))}",
                    "Loss Percentage: ${fmt(kotlin.math.abs(pct))}%"
                )
            }
        }
        14 -> {
            val converted = a * b
            val inverse = if (b > 0.0) 1.0 / b else 0.0
            listOf(
                "${fmt(a)} $fromCurr = ${fmt(converted)} $toCurr",
                "Applied Rate: 1 $fromCurr = ${fmt(b)} $toCurr (1 $toCurr = ${String.format(Locale.US, "%.4f", inverse)} $fromCurr)"
            )
        }
        15 -> {
            val tip = a * (b / 100.0)
            listOf(
                "Tip Amount (${fmt(b)}%): $baseCurrency ${fmt(tip)}",
                "Total Bill with Tip: $baseCurrency ${fmt(a + tip)}"
            )
        }
        16 -> {
            val people = c.coerceAtLeast(1.0)
            val tip = a * (b / 100.0)
            val total = a + tip
            val perPerson = total / people
            listOf(
                "Each Person Pays (${people.toInt()} people): $baseCurrency ${fmt(perPerson)}",
                "Total Bill Including Tip: $baseCurrency ${fmt(total)}"
            )
        }
        17 -> {
            val savingsPct = b.coerceIn(0.0, 100.0)
            val needs = a * 0.50
            val wants = a * (1.0 - 0.50 - savingsPct / 100.0).coerceAtLeast(0.0)
            val savings = a * (savingsPct / 100.0)
            listOf(
                "Essential Needs (50%): $baseCurrency ${fmt(needs)}",
                "Lifestyle Wants: $baseCurrency ${fmt(wants)}",
                "Target Savings (${fmt(savingsPct)}%): $baseCurrency ${fmt(savings)}"
            )
        }
        18 -> {
            val netWorth = a - b
            val debtToAsset = if (a > 0.0) (b / a) * 100.0 else 0.0
            listOf(
                "Net Worth (Assets - Liabilities): $baseCurrency ${fmt(netWorth)}",
                "Debt-to-Asset Ratio: ${fmt(debtToAsset)}%"
            )
        }
        19 -> {
            val monthlyRate = (b / 100.0) / 12.0
            val minInterest = a * monthlyRate
            if (c <= minInterest || c <= 0.0) {
                listOf("Monthly payment ($baseCurrency ${fmt(c)}) must exceed monthly interest ($baseCurrency ${fmt(minInterest)}) to pay off debt.")
            } else {
                var balance = a
                var months = 0
                var totalInterest = 0.0
                while (balance > 0.0 && months < 600) {
                    val interest = balance * monthlyRate
                    totalInterest += interest
                    balance = balance + interest - c
                    months++
                }
                listOf(
                    "Estimated Payoff Time: $months months (${String.format(Locale.US, "%.1f", months / 12.0)} years)",
                    "Total Interest Paid: $baseCurrency ${fmt(totalInterest)}",
                    "Total Payoff Amount: $baseCurrency ${fmt(a + totalInterest)}"
                )
            }
        }
        else -> {
            val annualGross = a * 12.0
            val monthlyNet = a * (1.0 - b / 100.0)
            val annualNet = monthlyNet * 12.0
            val hoursPerYear = (c.coerceAtLeast(1.0)) * 52.0
            val hourlyNet = annualNet / hoursPerYear
            listOf(
                "Monthly Net Take-Home: $baseCurrency ${fmt(monthlyNet)}",
                "Annual Gross Salary: $baseCurrency ${fmt(annualGross)}",
                "Annual Net Take-Home: $baseCurrency ${fmt(annualNet)}",
                "Effective Net Hourly Rate: $baseCurrency ${fmt(hourlyNet)}/hr"
            )
        }
    }
}
