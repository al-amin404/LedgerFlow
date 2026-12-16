package com.example.export

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.LoanDueEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.WalletEntity
import com.example.data.model.BackupSnapshotValidator
import com.example.data.model.LedgerFlowBackupSnapshot
import com.example.data.model.LoanDirection
import com.example.data.model.TransactionType
import com.example.util.FinanceFormatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

object ReportExporter {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private fun exportsDir(context: Context): File {
        return File(context.cacheDir, "exports").apply { mkdirs() }
    }

    private val FORMULA_TRIGGERS = charArrayOf('=', '+', '-', '@', '\t', '\r')

    internal fun sanitizeCsvCell(value: String): String {
        if (value.isEmpty()) return value
        val firstRaw = value[0]
        val firstTrimmed = value.trimStart(' ', '\t', '\r', '\n').firstOrNull()
        val needsGuard = firstRaw in FORMULA_TRIGGERS ||
            (firstTrimmed != null && firstTrimmed in FORMULA_TRIGGERS)
        return if (needsGuard) "'$value" else value
    }

    private fun csvEscape(value: String): String {
        val guarded = sanitizeCsvCell(value)
        val escaped = guarded.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    fun buildCsvContent(
        monthKey: String,
        currencySymbol: String,
        wallets: List<WalletEntity>,
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        goals: List<SavingsGoalEntity>,
        loans: List<LoanDueEntity>
    ): String {
        val walletNames = wallets.associate { it.id to it.name }
        val monthTxs = transactions.filter {
            FinanceFormatters.monthKeyFromMillis(it.timestampMillis) == monthKey
        }
        val income = monthTxs.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amountCents }
        val expense = monthTxs.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amountCents }

        return buildString {
            appendLine("HisabBee Financial Report - ${FinanceFormatters.formatMonthLabel(monthKey)}")
            appendLine("Generated At,${csvEscape(FinanceFormatters.formatDateTime(System.currentTimeMillis()))}")
            appendLine("Monthly Income,${csvEscape(FinanceFormatters.formatCents(income, currencySymbol))}")
            appendLine("Monthly Expense,${csvEscape(FinanceFormatters.formatCents(expense, currencySymbol))}")
            appendLine("Monthly Net,${csvEscape(FinanceFormatters.formatCents(income - expense, currencySymbol, showPlus = true))}")
            appendLine()
            appendLine("WALLETS")
            appendLine("Name,Type,Balance")
            wallets.forEach { w ->
                appendLine("${csvEscape(w.name)},${csvEscape(w.type)},${csvEscape(FinanceFormatters.formatCents(w.balanceCents, currencySymbol))}")
            }
            appendLine()
            appendLine("TRANSACTIONS ($monthKey)")
            appendLine("Date,Type,Category,Wallet,Destination Wallet,Amount,Note")
            monthTxs.forEach { tx ->
                val date = FinanceFormatters.formatDateTime(tx.timestampMillis)
                val wallet = walletNames[tx.walletId] ?: "Wallet #${tx.walletId}"
                val dest = tx.destinationWalletId?.let { walletNames[it] ?: "Wallet #$it" } ?: ""
                val amt = FinanceFormatters.formatCents(tx.amountCents, currencySymbol)
                appendLine(
                    listOf(date, tx.type, tx.category, wallet, dest, amt, tx.note)
                        .joinToString(",") { csvEscape(it) }
                )
            }
            appendLine()
            appendLine("BUDGETS ($monthKey)")
            appendLine("Category,Limit,Spent")
            budgets.filter { it.monthKey == monthKey }.forEach { b ->
                val spent = monthTxs
                    .filter { it.type == TransactionType.EXPENSE.name && it.category == b.category }
                    .sumOf { it.amountCents }
                appendLine(
                    "${csvEscape(b.category)},${csvEscape(FinanceFormatters.formatCents(b.limitCents, currencySymbol))},${csvEscape(FinanceFormatters.formatCents(spent, currencySymbol))}"
                )
            }
            appendLine()
            appendLine("SAVINGS GOALS")
            appendLine("Goal,Saved,Target")
            goals.forEach { g ->
                appendLine(
                    "${csvEscape(g.name)},${csvEscape(FinanceFormatters.formatCents(g.savedCents, currencySymbol))},${csvEscape(FinanceFormatters.formatCents(g.targetCents, currencySymbol))}"
                )
            }
            appendLine()
            appendLine("LOANS & DUES")
            appendLine("Direction,Counterparty,Principal,Settled,Remaining,Status,Note")
            loans.forEach { l ->
                val remaining = (l.principalCents - l.settledCents).coerceAtLeast(0L)
                val dirLabel = LoanDirection.fromRaw(l.direction).label
                appendLine(
                    listOf(
                        dirLabel,
                        l.counterparty,
                        FinanceFormatters.formatCents(l.principalCents, currencySymbol),
                        FinanceFormatters.formatCents(l.settledCents, currencySymbol),
                        FinanceFormatters.formatCents(remaining, currencySymbol),
                        l.status,
                        l.note
                    ).joinToString(",") { csvEscape(it) }
                )
            }
        }
    }

    suspend fun exportMonthlyCsvFile(
        context: Context,
        monthKey: String,
        currencySymbol: String,
        wallets: List<WalletEntity>,
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        goals: List<SavingsGoalEntity>,
        loans: List<LoanDueEntity>
    ): Uri = withContext(Dispatchers.IO) {
        val content = buildCsvContent(monthKey, currencySymbol, wallets, transactions, budgets, goals, loans)
        val file = File(exportsDir(context), "HisabBee_Report_$monthKey.csv")
        file.writeText(content)
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    suspend fun writeCsvToUri(
        context: Context,
        uri: Uri,
        monthKey: String,
        currencySymbol: String,
        wallets: List<WalletEntity>,
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        goals: List<SavingsGoalEntity>,
        loans: List<LoanDueEntity>
    ) = withContext(Dispatchers.IO) {
        val content = buildCsvContent(monthKey, currencySymbol, wallets, transactions, budgets, goals, loans)
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
        } ?: error("Unable to open output stream for CSV export")
    }

    suspend fun exportMonthlyPdfFile(
        context: Context,
        monthKey: String,
        currencySymbol: String,
        wallets: List<WalletEntity>,
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        goals: List<SavingsGoalEntity>,
        loans: List<LoanDueEntity>
    ): Uri = withContext(Dispatchers.IO) {
        val file = File(exportsDir(context), "HisabBee_Statement_$monthKey.pdf")
        FileOutputStream(file).use { out ->
            writePdfToStream(out, monthKey, currencySymbol, wallets, transactions, budgets, goals, loans)
        }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    suspend fun writePdfToUri(
        context: Context,
        uri: Uri,
        monthKey: String,
        currencySymbol: String,
        wallets: List<WalletEntity>,
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        goals: List<SavingsGoalEntity>,
        loans: List<LoanDueEntity>
    ) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            writePdfToStream(out, monthKey, currencySymbol, wallets, transactions, budgets, goals, loans)
        } ?: error("Unable to open output stream for PDF export")
    }

    private fun writePdfToStream(
        out: java.io.OutputStream,
        monthKey: String,
        currencySymbol: String,
        wallets: List<WalletEntity>,
        transactions: List<TransactionEntity>,
        budgets: List<BudgetEntity>,
        goals: List<SavingsGoalEntity>,
        loans: List<LoanDueEntity>
    ) {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 40f
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = margin + 10f

        val titlePaint = Paint().apply {
            color = Color.rgb(11, 110, 79)
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(51, 65, 85)
            textSize = 10.5f
            isAntiAlias = true
        }
        val mutedPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 9.5f
            isAntiAlias = true
        }
        val dividerPaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 1f
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - margin) {
                doc.finishPage(page)
                pageNum += 1
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = margin + 10f
            }
        }

        canvas.drawText("HisabBee Financial Statement", margin, y, titlePaint)
        y += 18f
        canvas.drawText(
            "Period: ${FinanceFormatters.formatMonthLabel(monthKey)}   |   Generated: ${FinanceFormatters.formatShortDate(System.currentTimeMillis())}",
            margin,
            y,
            mutedPaint
        )
        y += 14f
        canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
        y += 22f

        val monthTxs = transactions.filter {
            FinanceFormatters.monthKeyFromMillis(it.timestampMillis) == monthKey
        }
        val income = monthTxs.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amountCents }
        val expense = monthTxs.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amountCents }
        val netWorth = wallets.sumOf { it.balanceCents }

        canvas.drawText("Executive Summary", margin, y, sectionPaint)
        y += 18f
        canvas.drawText("Total Net Worth (All Wallets): ${FinanceFormatters.formatCents(netWorth, currencySymbol)}", margin, y, bodyPaint)
        y += 15f
        canvas.drawText(
            "Monthly Income: ${FinanceFormatters.formatCents(income, currencySymbol)}   |   Monthly Expenses: ${FinanceFormatters.formatCents(expense, currencySymbol)}   |   Net Cashflow: ${FinanceFormatters.formatCents(income - expense, currencySymbol, showPlus = true)}",
            margin,
            y,
            bodyPaint
        )
        y += 24f

        canvas.drawText("Wallets (${wallets.size})", margin, y, sectionPaint)
        y += 16f
        if (wallets.isEmpty()) {
            canvas.drawText("No wallets recorded.", margin, y, mutedPaint)
            y += 16f
        } else {
            wallets.forEach { w ->
                ensureSpace(18f)
                canvas.drawText("${w.name} (${w.type})", margin, y, bodyPaint)
                canvas.drawText(FinanceFormatters.formatCents(w.balanceCents, currencySymbol), pageWidth - margin - 110f, y, bodyPaint)
                y += 15f
            }
        }
        y += 14f

        ensureSpace(40f)
        canvas.drawText("Monthly Budgets & Category Spending", margin, y, sectionPaint)
        y += 16f
        val monthBudgets = budgets.filter { it.monthKey == monthKey }
        if (monthBudgets.isEmpty()) {
            canvas.drawText("No budgets configured for this month.", margin, y, mutedPaint)
            y += 16f
        } else {
            monthBudgets.forEach { b ->
                ensureSpace(18f)
                val spent = monthTxs.filter { it.type == TransactionType.EXPENSE.name && it.category == b.category }.sumOf { it.amountCents }
                canvas.drawText(
                    "${b.category}: ${FinanceFormatters.formatCents(spent, currencySymbol)} of ${FinanceFormatters.formatCents(b.limitCents, currencySymbol)}",
                    margin,
                    y,
                    bodyPaint
                )
                y += 15f
            }
        }
        y += 14f

        ensureSpace(40f)
        canvas.drawText("Savings Goals (${goals.size}) & Loans/Dues (${loans.size})", margin, y, sectionPaint)
        y += 16f
        goals.forEach { g ->
            ensureSpace(16f)
            canvas.drawText(
                "Goal • ${g.name}: ${FinanceFormatters.formatCents(g.savedCents, currencySymbol)} / ${FinanceFormatters.formatCents(g.targetCents, currencySymbol)}",
                margin,
                y,
                bodyPaint
            )
            y += 15f
        }
        loans.forEach { l ->
            ensureSpace(16f)
            val rem = (l.principalCents - l.settledCents).coerceAtLeast(0L)
            canvas.drawText(
                "${LoanDirection.fromRaw(l.direction).label} • ${l.counterparty}: Remaining ${FinanceFormatters.formatCents(rem, currencySymbol)} (${l.status})",
                margin,
                y,
                bodyPaint
            )
            y += 15f
        }
        y += 14f

        ensureSpace(40f)
        val walletNames = wallets.associate { it.id to it.name }
        canvas.drawText("Transactions (${monthTxs.size})", margin, y, sectionPaint)
        y += 16f
        if (monthTxs.isEmpty()) {
            canvas.drawText("No transactions recorded in this period.", margin, y, mutedPaint)
        } else {
            monthTxs.forEach { tx ->
                ensureSpace(20f)
                val date = FinanceFormatters.formatShortDate(tx.timestampMillis)
                val wName = walletNames[tx.walletId] ?: "Wallet"
                val amtStr = FinanceFormatters.formatCents(tx.amountCents, currencySymbol)
                val line = "$date  |  ${tx.type}  |  ${tx.category}  |  $wName  |  $amtStr"
                canvas.drawText(line.take(78), margin, y, bodyPaint)
                y += 14f
                if (tx.note.isNotBlank()) {
                    ensureSpace(14f)
                    canvas.drawText("    Note: ${tx.note.take(72)}", margin, y, mutedPaint)
                    y += 13f
                }
            }
        }

        doc.finishPage(page)
        doc.writeTo(out)
        doc.close()
    }

    suspend fun exportJsonBackupFile(
        context: Context,
        snapshot: LedgerFlowBackupSnapshot
    ): Uri = withContext(Dispatchers.IO) {
        val text = json.encodeToString(snapshot)
        val file = File(exportsDir(context), "HisabBee_Backup_${System.currentTimeMillis()}.json")
        file.writeText(text)
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    suspend fun writeJsonBackupToUri(
        context: Context,
        uri: Uri,
        snapshot: LedgerFlowBackupSnapshot
    ) = withContext(Dispatchers.IO) {
        val text = json.encodeToString(snapshot)
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(text.toByteArray(Charsets.UTF_8))
        } ?: error("Unable to open output stream for JSON backup")
    }

    suspend fun readJsonBackupFromUri(
        context: Context,
        uri: Uri
    ): LedgerFlowBackupSnapshot = withContext(Dispatchers.IO) {
        val text = context.contentResolver.openInputStream(uri)?.use { input ->
            val maxBytes = BackupSnapshotValidator.MAX_BACKUP_JSON_BYTES
            val buffer = ByteArray(8192)
            val output = ByteArrayOutputStream()
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                total += read
                if (total > maxBytes) {
                    throw IllegalStateException("Backup file exceeds the 10 MB safety limit.")
                }
                output.write(buffer, 0, read)
            }
            output.toString(Charsets.UTF_8.name())
        } ?: error("Unable to read backup file")

        val snapshot = json.decodeFromString<LedgerFlowBackupSnapshot>(text)
        BackupSnapshotValidator.validate(snapshot)
        snapshot
    }

    fun shareFile(context: Context, uri: Uri, mimeType: String, chooserTitle: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(chooserTitle, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooserIntent = Intent.createChooser(shareIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        try {
            context.startActivity(chooserIntent)
        } catch (_: ActivityNotFoundException) {
            // No compatible share target installed on device
        }
    }
}
