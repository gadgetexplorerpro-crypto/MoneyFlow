package com.example.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AccountEntity
import com.example.data.local.BudgetEntity
import com.example.data.local.TransactionEntity
import com.example.domain.FinancialEngine
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.security.KeyStore
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object SecurityUtil {
    private const val KEYSTORE_ALIAS = "MoneyFlowMasterKey"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(pin.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(inputPin: String, storedHash: String?): Boolean {
        if (storedHash.isNullOrBlank()) return true
        return hashPin(inputPin) == storedHash
    }

    private fun getOrCreateSecretKey(): SecretKey? {
        return try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = keyStore.getEntry(KEYSTORE_ALIAS, null) as? KeyStore.SecretKeyEntry
            if (existing != null) return existing.secretKey

            val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                KEYSTORE_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGenerator.init(spec)
            keyGenerator.generateKey()
        } catch (e: Exception) {
            null
        }
    }

    fun encryptBackupPayload(plainText: String): String {
        val key = getOrCreateSecretKey() ?: return plainText
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + encrypted.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
            "ENC_GCM:" + Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (e: Exception) {
            plainText
        }
    }

    fun decryptBackupPayload(payload: String): String {
        if (!payload.startsWith("ENC_GCM:")) return payload
        val key = getOrCreateSecretKey() ?: return payload
        return try {
            val raw = Base64.decode(payload.removePrefix("ENC_GCM:"), Base64.NO_WRAP)
            val iv = raw.copyOfRange(0, 12)
            val cipherBytes = raw.copyOfRange(12, raw.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        } catch (e: Exception) {
            payload
        }
    }
}

object LocalNotificationHelper {
    const val CHANNEL_ID = "moneyflow_alerts_channel"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "MoneyFlow Financial Reminders & Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Local reminders for bills, budgets, goals, debts, credit cards, and subscriptions"
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(channel)
        }
    }

    fun postLocalNotification(context: Context, id: Int, title: String, message: String) {
        try {
            ensureChannel(context)
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                id,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.notify(id, notification)
        } catch (_: SecurityException) {
            // Permission not granted yet
        } catch (_: Exception) {
        }
    }
}

data class CsvImportPreview(
    val validRows: List<ParsedCsvTransactionRow>,
    val duplicateCount: Int,
    val errorMessages: List<String>
)

data class ParsedCsvTransactionRow(
    val dateMillis: Long,
    val type: String,
    val categoryName: String,
    val amountMinor: Long,
    val currency: String,
    val accountName: String,
    val description: String,
    val paymentMethod: String
)

object ExportImportService {

    private val dateFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

    fun exportTransactionsToCsv(transactions: List<TransactionEntity>): String {
        val sb = StringBuilder()
        sb.appendLine("ID,Date,Type,Category,Amount,Currency,Account,ToAccount,Description,PaymentMethod,Tags,Notes")
        for (tx in transactions) {
            val dateStr = dateFormatter.format(Date(tx.timestamp))
            val major = FinancialEngine.minorToMajorDouble(tx.amountMinor, tx.currency)
            sb.appendLine(
                listOf(
                    tx.id.toString(),
                    escapeCsv(dateStr),
                    escapeCsv(tx.type),
                    escapeCsv(tx.categoryName),
                    String.format(Locale.US, "%.2f", major),
                    escapeCsv(tx.currency),
                    escapeCsv(tx.accountName),
                    escapeCsv(tx.toAccountName ?: ""),
                    escapeCsv(tx.description),
                    escapeCsv(tx.paymentMethod),
                    escapeCsv(tx.tagsCsv),
                    escapeCsv(tx.notes)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    fun exportAccountsToCsv(accounts: List<AccountEntity>, transactions: List<TransactionEntity>): String {
        val sb = StringBuilder()
        sb.appendLine("ID,AccountName,Type,Currency,OpeningBalance,CurrentBalance,Archived")
        for (acc in accounts) {
            val summary = FinancialEngine.calculateAccountBalance(acc, transactions)
            val openMajor = FinancialEngine.minorToMajorDouble(acc.openingBalanceMinor, acc.currency)
            val currMajor = FinancialEngine.minorToMajorDouble(summary.currentBalanceMinor, acc.currency)
            sb.appendLine(
                listOf(
                    acc.id.toString(),
                    escapeCsv(acc.name),
                    escapeCsv(acc.type),
                    escapeCsv(acc.currency),
                    String.format(Locale.US, "%.2f", openMajor),
                    String.format(Locale.US, "%.2f", currMajor),
                    acc.isArchived.toString()
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    fun exportBudgetsToCsv(budgets: List<BudgetEntity>, transactions: List<TransactionEntity>): String {
        val sb = StringBuilder()
        sb.appendLine("ID,BudgetName,Period,Category,Currency,Limit,Spent,Remaining,PercentageUsed")
        for (b in budgets) {
            val prog = FinancialEngine.calculateBudgetProgress(b, transactions)
            val limitMajor = FinancialEngine.minorToMajorDouble(b.limitMinor, b.currency)
            val spentMajor = FinancialEngine.minorToMajorDouble(prog.spentMinor, b.currency)
            val remMajor = FinancialEngine.minorToMajorDouble(prog.remainingMinor, b.currency)
            sb.appendLine(
                listOf(
                    b.id.toString(),
                    escapeCsv(b.name),
                    escapeCsv(b.periodType),
                    escapeCsv(b.categoryName ?: "All Categories"),
                    escapeCsv(b.currency),
                    String.format(Locale.US, "%.2f", limitMajor),
                    String.format(Locale.US, "%.2f", spentMajor),
                    String.format(Locale.US, "%.2f", remMajor),
                    "${prog.percentageUsed}%"
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    fun generateFinancialReportPdfBytes(
        currency: String,
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>
    ): ByteArray {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 20f
            isFakeBoldText = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.rgb(5, 150, 105)
            textSize = 13f
            isFakeBoldText = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(51, 65, 85)
            textSize = 11f
        }

        var y = 48f
        canvas.drawText("MoneyFlow — Personal Financial Report", 40f, y, titlePaint)
        y += 20f
        canvas.drawText("Generated: ${dateFormatter.format(Date())} | Base Currency: $currency", 40f, y, bodyPaint)

        y += 28f
        canvas.drawText("1. Account Balances ($currency)", 40f, y, subtitlePaint)
        y += 18f
        val currencyAccounts = accounts.filter { it.currency.equals(currency, ignoreCase = true) }
        if (currencyAccounts.isEmpty()) {
            canvas.drawText("No accounts in $currency.", 48f, y, bodyPaint)
            y += 16f
        } else {
            for (acc in currencyAccounts.take(8)) {
                val bal = FinancialEngine.calculateAccountBalance(acc, transactions)
                val formatted = FinancialEngine.formatMinor(bal.currentBalanceMinor, acc.currency)
                canvas.drawText("• ${acc.name} (${acc.type}): $formatted", 48f, y, bodyPaint)
                y += 16f
            }
        }

        y += 16f
        canvas.drawText("2. Budget Summary ($currency)", 40f, y, subtitlePaint)
        y += 18f
        val currencyBudgets = budgets.filter { it.currency.equals(currency, ignoreCase = true) }
        if (currencyBudgets.isEmpty()) {
            canvas.drawText("No active budgets in $currency.", 48f, y, bodyPaint)
            y += 16f
        } else {
            for (b in currencyBudgets.take(8)) {
                val prog = FinancialEngine.calculateBudgetProgress(b, transactions)
                val spentStr = FinancialEngine.formatMinor(prog.spentMinor, b.currency)
                val limitStr = FinancialEngine.formatMinor(b.limitMinor, b.currency)
                canvas.drawText("• ${b.name}: $spentStr / $limitStr (${prog.percentageUsed}%)", 48f, y, bodyPaint)
                y += 16f
            }
        }

        y += 16f
        canvas.drawText("3. Recent Transactions ($currency)", 40f, y, subtitlePaint)
        y += 18f
        val currencyTxs = transactions.filter { it.currency.equals(currency, ignoreCase = true) }.take(18)
        if (currencyTxs.isEmpty()) {
            canvas.drawText("No transactions recorded in $currency.", 48f, y, bodyPaint)
        } else {
            for (tx in currencyTxs) {
                if (y > 790f) break
                val d = dateFormatter.format(Date(tx.timestamp))
                val amt = FinancialEngine.formatMinor(tx.amountMinor, tx.currency)
                canvas.drawText("$d | ${tx.type} | ${tx.categoryName} | $amt | ${tx.description}", 48f, y, bodyPaint)
                y += 15f
            }
        }

        pdfDocument.finishPage(page)
        val out = ByteArrayOutputStream()
        pdfDocument.writeTo(out)
        pdfDocument.close()
        return out.toByteArray()
    }

    fun exportFullBackupJson(
        baseCurrency: String,
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>
    ): String {
        val root = JSONObject()
        root.put("app", "MoneyFlow")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("baseCurrency", baseCurrency)

        val accArr = JSONArray()
        for (a in accounts) {
            accArr.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("name", a.name)
                    put("type", a.type)
                    put("currency", a.currency)
                    put("openingBalanceMinor", a.openingBalanceMinor)
                    put("colorHex", a.colorHex)
                }
            )
        }
        root.put("accounts", accArr)

        val txArr = JSONArray()
        for (t in transactions) {
            txArr.put(
                JSONObject().apply {
                    put("amountMinor", t.amountMinor)
                    put("currency", t.currency)
                    put("type", t.type)
                    put("categoryName", t.categoryName)
                    put("accountName", t.accountName)
                    put("timestamp", t.timestamp)
                    put("description", t.description)
                    put("notes", t.notes)
                    put("paymentMethod", t.paymentMethod)
                    put("tagsCsv", t.tagsCsv)
                }
            )
        }
        root.put("transactions", txArr)

        val bArr = JSONArray()
        for (b in budgets) {
            bArr.put(
                JSONObject().apply {
                    put("name", b.name)
                    put("limitMinor", b.limitMinor)
                    put("currency", b.currency)
                    put("periodType", b.periodType)
                    put("categoryName", b.categoryName ?: "")
                    put("startDate", b.startDate)
                    put("endDate", b.endDate)
                }
            )
        }
        root.put("budgets", bArr)
        return root.toString(2)
    }

    fun parseCsvForPreview(
        csvContent: String,
        defaultCurrency: String,
        existingTransactions: List<TransactionEntity>
    ): CsvImportPreview {
        val lines = csvContent.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.size <= 1) {
            return CsvImportPreview(emptyList(), 0, listOf("CSV file is empty or missing data rows."))
        }
        val valid = mutableListOf<ParsedCsvTransactionRow>()
        val errors = mutableListOf<String>()
        var duplicates = 0

        for ((index, line) in lines.drop(1).withIndex()) {
            val cols = parseCsvLine(line)
            if (cols.size < 5) {
                errors.add("Row ${index + 2}: Expected at least 5 columns (ID/Date, Date/Type, Category, Amount, Currency).")
                continue
            }
            try {
                // Support both standard exported format (12 cols) or compact 6-col format: Date,Type,Category,Amount,Currency,Description
                val isExportFormat = cols.size >= 9
                val dateStr = if (isExportFormat) cols[1] else cols[0]
                val typeStr = (if (isExportFormat) cols[2] else cols[1]).uppercase()
                val categoryStr = if (isExportFormat) cols[3] else cols[2]
                val amountStr = if (isExportFormat) cols[4] else cols[3]
                val currencyStr = (if (isExportFormat) cols[5] else cols.getOrNull(4) ?: defaultCurrency).uppercase()
                val accountStr = if (isExportFormat) cols[6] else "Main Account"
                val descStr = if (isExportFormat) cols[8] else cols.getOrNull(5) ?: categoryStr
                val methodStr = if (isExportFormat) cols.getOrNull(9) ?: "Cash" else "Cash"

                val parsedDate = try {
                    dateFormatter.parse(dateStr)?.time ?: System.currentTimeMillis()
                } catch (_: Exception) {
                    System.currentTimeMillis()
                }

                val minor = FinancialEngine.parseMajorToMinor(amountStr, currencyStr)
                if (minor <= 0L) {
                    errors.add("Row ${index + 2}: Amount must be positive ($amountStr).")
                    continue
                }

                val isDup = existingTransactions.any { existing ->
                    existing.amountMinor == minor &&
                        existing.type.equals(typeStr, ignoreCase = true) &&
                        existing.categoryName.equals(categoryStr, ignoreCase = true) &&
                        existing.description.equals(descStr, ignoreCase = true) &&
                        kotlin.math.abs(existing.timestamp - parsedDate) < 120_000L
                }
                if (isDup) {
                    duplicates++
                } else {
                    valid.add(
                        ParsedCsvTransactionRow(
                            dateMillis = parsedDate,
                            type = if (typeStr in listOf("INCOME", "EXPENSE", "TRANSFER")) typeStr else "EXPENSE",
                            categoryName = categoryStr.ifBlank { "Other expenses" },
                            amountMinor = minor,
                            currency = currencyStr.ifBlank { defaultCurrency },
                            accountName = accountStr.ifBlank { "Cash" },
                            description = descStr.ifBlank { categoryStr },
                            paymentMethod = methodStr
                        )
                    )
                }
            } catch (e: Exception) {
                errors.add("Row ${index + 2}: ${e.localizedMessage ?: "Invalid format"}")
            }
        }
        return CsvImportPreview(valid, duplicates, errors)
    }

    private fun escapeCsv(value: String): String {
        val cleaned = value.replace("\"", "\"\"")
        return if (cleaned.contains(",") || cleaned.contains("\n") || cleaned.contains("\"")) {
            "\"$cleaned\""
        } else {
            cleaned
        }
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    result.add(current.toString().trim())
                    current.clear()
                }
                else -> current.append(ch)
            }
        }
        result.add(current.toString().trim())
        return result
    }
}
