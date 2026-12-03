package com.example

import com.example.cloud.AppSignatureInspector
import com.example.cloud.DriveAuthErrorKind
import com.example.cloud.DriveAuthOutcome
import com.example.cloud.GoogleDriveBackupManager
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.LoanDueEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.WalletEntity
import com.example.data.model.FeeType
import com.example.data.model.LedgerFlowBackupSnapshot
import com.example.data.model.LoanCategory
import com.example.data.model.LoanDirection
import com.example.data.model.SupportedCurrencies
import com.example.data.model.TransactionType
import com.example.data.model.WalletType
import com.example.export.ReportExporter
import com.example.util.FinanceFormatters
import com.google.android.gms.common.api.CommonStatusCodes
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun `currency formatting, parsing, and transfer fees are accurate`() {
        assertEquals(12550L, FinanceFormatters.parseAmountToCents("125.50"))
        assertEquals(100000L, FinanceFormatters.parseAmountToCents("1,000.00"))
        assertEquals("$ 125.50", FinanceFormatters.formatCents(12550L, "$"))
        assertEquals("+$ 125.50", FinanceFormatters.formatCents(12550L, "$", showPlus = true))
        assertEquals("-$ 42.00", FinanceFormatters.formatCents(-4200L, "$"))
        assertEquals("৳5,000.00", FinanceFormatters.formatCents(500000L, "৳", spaceAfterSymbol = false))

        val pctWallet = WalletEntity(
            name = "bKash",
            type = WalletType.MFS.name,
            balanceCents = 1000_00L,
            colorHex = 0xFFE91E63,
            feeType = FeeType.PERCENT.name,
            feeValue = 1.85
        )
        assertEquals(185L, FinanceFormatters.computeTransferFeeCents(pctWallet, 100_00L))

        val fixedWallet = pctWallet.copy(feeType = FeeType.FIXED.name, feeValue = 5.0)
        assertEquals(500L, FinanceFormatters.computeTransferFeeCents(fixedWallet, 100_00L))
        assertTrue(SupportedCurrencies.all.size >= 30)

        assertEquals(32500L, FinanceFormatters.evaluateAmountExpression("250+75"))
        assertEquals(35000L, FinanceFormatters.evaluateAmountExpression("100+50×5"))
        assertEquals(2500L, FinanceFormatters.evaluateAmountExpression("100÷4"))
        assertEquals(null, FinanceFormatters.evaluateAmountExpression("100÷0"))
    }

    @Test
    fun `csv export and json backup snapshot round trip work`() {
        val monthKey = FinanceFormatters.currentMonthKey()
        val wallet = WalletEntity(id = 1L, name = "Main Bank", type = WalletType.BANK.name, balanceCents = 2500_00L, colorHex = 0xFF0B6E4F)
        val tx = TransactionEntity(
            id = 1L,
            walletId = 1L,
            type = TransactionType.EXPENSE.name,
            category = "Food",
            amountCents = 84_25L,
            feeCents = 0L,
            note = "Weekly market"
        )
        val budget = BudgetEntity(id = 1L, category = "Food", monthKey = monthKey, limitCents = 400_00L)
        val goal = SavingsGoalEntity(id = 1L, name = "Emergency Fund", targetCents = 5000_00L, savedCents = 1200_00L)
        val loan = LoanDueEntity(
            id = 1L,
            direction = LoanDirection.LENT.name,
            category = LoanCategory.PERSONAL.name,
            counterparty = "Sam",
            principalCents = 150_00L,
            affectWallet = true,
            walletId = 1L
        )
        val noWalletLoan = LoanDueEntity(
            id = 2L,
            direction = LoanDirection.BORROWED.name,
            category = LoanCategory.SHOP_DUE.name,
            counterparty = "Corner Store",
            principalCents = 50_00L,
            affectWallet = false,
            walletId = null
        )

        val csv = ReportExporter.buildCsvContent(
            monthKey = monthKey,
            currencySymbol = "$",
            wallets = listOf(wallet),
            transactions = listOf(tx),
            budgets = listOf(budget),
            goals = listOf(goal),
            loans = listOf(loan, noWalletLoan)
        )
        assertTrue(csv.contains("Main Bank"))
        assertTrue(csv.contains("Food"))
        assertTrue(csv.contains("Emergency Fund"))
        assertTrue(csv.contains("Sam"))

        val snapshot = LedgerFlowBackupSnapshot(
            exportedAtMillis = 1700000000000L,
            currencySymbol = "$",
            wallets = listOf(wallet),
            transactions = listOf(tx),
            budgets = listOf(budget),
            savingsGoals = listOf(goal),
            loansDues = listOf(loan, noWalletLoan)
        )
        val encoded = Json.encodeToString(snapshot)
        val decoded = Json.decodeFromString<LedgerFlowBackupSnapshot>(encoded)
        assertEquals(snapshot, decoded)
        assertEquals("Given", LoanDirection.LENT.label)
        assertEquals("Taken", LoanDirection.BORROWED.label)
        assertEquals("P2P", LoanCategory.PERSONAL.label)
        assertEquals("Shop Due", LoanCategory.SHOP_DUE.label)
        assertEquals("Bank/MFS", LoanCategory.BANK.label)
        assertTrue(com.example.ui.components.FinanceIcons.categoryIconKeys.size >= 40)
    }

    @Test
    fun `signing fingerprint formatting and Drive OAuth error classification work`() {
        val sha1 = AppSignatureInspector.formatFingerprint(byteArrayOf(1, 2, 3), "SHA-1")
        assertEquals(20 * 2 + 19, sha1.length)
        assertTrue(sha1.all { it in '0'..'9' || it in 'A'..'F' || it == ':' })

        val sha256 = AppSignatureInspector.formatFingerprint(byteArrayOf(1, 2, 3), "SHA-256")
        assertEquals(32 * 2 + 31, sha256.length)

        val unregistered = GoogleDriveBackupManager.classifyAuthFailure(
            statusCode = CommonStatusCodes.INTERNAL_ERROR,
            rawMessage = "8: [8] Unknown error [status=UNREGISTERED_ON_API_CONSOLE].",
            fallback = "fallback"
        )
        assertTrue(unregistered is DriveAuthOutcome.ConfigurationError)
        assertEquals(
            DriveAuthErrorKind.UNREGISTERED_ON_API_CONSOLE,
            (unregistered as DriveAuthOutcome.ConfigurationError).kind
        )

        val devErr = GoogleDriveBackupManager.classifyAuthFailure(
            statusCode = CommonStatusCodes.DEVELOPER_ERROR,
            rawMessage = "10: ",
            fallback = "fallback"
        )
        assertTrue(devErr is DriveAuthOutcome.ConfigurationError)
        assertEquals(
            DriveAuthErrorKind.UNREGISTERED_ON_API_CONSOLE,
            (devErr as DriveAuthOutcome.ConfigurationError).kind
        )

        val cancelled = GoogleDriveBackupManager.classifyAuthFailure(
            statusCode = CommonStatusCodes.CANCELED,
            rawMessage = "16: Cancelled",
            fallback = "fallback"
        )
        assertTrue(cancelled is DriveAuthOutcome.Failed)
    }
}
