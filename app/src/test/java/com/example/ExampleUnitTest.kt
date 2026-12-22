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
import com.example.data.model.BackupSnapshotValidator
import com.example.data.model.FeeType
import com.example.data.model.LedgerFlowBackupSnapshot
import com.example.data.model.LoanCategory
import com.example.data.model.LoanDirection
import com.example.data.model.SupportedCurrencies
import com.example.data.model.TransactionType
import com.example.data.model.WalletType
import com.example.export.ReportExporter
import com.example.update.GitHubUpdateManager
import com.example.update.UpdateCheckOutcome
import com.example.util.FinanceFormatters
import com.google.android.gms.common.api.CommonStatusCodes
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.roundToLong

class ExampleUnitTest {
    private val lenientJson = Json { ignoreUnknownKeys = true }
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

    @Test
    fun `conflict-aware two-way sync evaluates all device divergence scenarios`() {
        fun sampleRemote(exportedAt: Long, deviceId: String) = LedgerFlowBackupSnapshot(
            exportedAtMillis = exportedAt,
            sourceDeviceId = deviceId,
            sourceDeviceName = "Phone B",
            currencySymbol = "৳",
            wallets = emptyList(),
            transactions = emptyList(),
            budgets = emptyList(),
            savingsGoals = emptyList(),
            loansDues = emptyList()
        )

        // 1. Clean fresh device pulls newer remote from Phone B
        val pullDecision = GoogleDriveBackupManager.evaluateSyncDecision(
            hasLocalUnsyncedChanges = false,
            lastSyncedCloudExportMillis = 0L,
            localDeviceId = "device-a",
            remote = sampleRemote(exportedAt = 2000L, deviceId = "device-b")
        )
        assertTrue(pullDecision is com.example.cloud.SyncDecision.PullRemote)

        // 2. Dirty local + remote unchanged -> UploadLocal
        val uploadDecision = GoogleDriveBackupManager.evaluateSyncDecision(
            hasLocalUnsyncedChanges = true,
            lastSyncedCloudExportMillis = 2000L,
            localDeviceId = "device-a",
            remote = sampleRemote(exportedAt = 2000L, deviceId = "device-b")
        )
        assertEquals(com.example.cloud.SyncDecision.UploadLocal, uploadDecision)

        // 3. Dirty local + newer remote from another device -> Conflict (pauses instead of overwriting)
        val conflictDecision = GoogleDriveBackupManager.evaluateSyncDecision(
            hasLocalUnsyncedChanges = true,
            lastSyncedCloudExportMillis = 1000L,
            localDeviceId = "device-a",
            remote = sampleRemote(exportedAt = 3000L, deviceId = "device-b")
        )
        assertTrue(conflictDecision is com.example.cloud.SyncDecision.Conflict)

        // 4. Dirty local + same device id on remote -> UploadLocal (no self-conflict)
        val sameDeviceUpload = GoogleDriveBackupManager.evaluateSyncDecision(
            hasLocalUnsyncedChanges = true,
            lastSyncedCloudExportMillis = 1000L,
            localDeviceId = "device-a",
            remote = sampleRemote(exportedAt = 3000L, deviceId = "device-a")
        )
        assertEquals(com.example.cloud.SyncDecision.UploadLocal, sameDeviceUpload)

        // 5. Missing remote + explicit Sync Now -> UploadLocal; silent check with clean local -> AlreadyInSync
        assertEquals(
            com.example.cloud.SyncDecision.UploadLocal,
            GoogleDriveBackupManager.evaluateSyncDecision(
                hasLocalUnsyncedChanges = false,
                lastSyncedCloudExportMillis = 0L,
                localDeviceId = "device-a",
                remote = null,
                uploadWhenRemoteMissing = true
            )
        )
        assertEquals(
            com.example.cloud.SyncDecision.AlreadyInSync,
            GoogleDriveBackupManager.evaluateSyncDecision(
                hasLocalUnsyncedChanges = false,
                lastSyncedCloudExportMillis = 0L,
                localDeviceId = "device-a",
                remote = null,
                uploadWhenRemoteMissing = false
            )
        )
    }

    @Test
    fun `wallet entry counts and sortOrder archive serialization work`() {
        val transactions = listOf(
            TransactionEntity(
                id = 1L,
                walletId = 10L,
                type = TransactionType.EXPENSE.name,
                category = "Food",
                amountCents = 500L
            ),
            TransactionEntity(
                id = 2L,
                walletId = 10L,
                destinationWalletId = 20L,
                type = TransactionType.TRANSFER.name,
                category = "Transfer",
                amountCents = 1000L
            ),
            // Self-transfer should only count once for the same wallet
            TransactionEntity(
                id = 3L,
                walletId = 20L,
                destinationWalletId = 20L,
                type = TransactionType.TRANSFER.name,
                category = "Transfer",
                amountCents = 200L
            )
        )
        val loans = listOf(
            LoanDueEntity(
                id = 1L,
                direction = LoanDirection.LENT.name,
                category = LoanCategory.PERSONAL.name,
                counterparty = "Alex",
                principalCents = 2000L,
                affectWallet = true,
                walletId = 10L
            ),
            LoanDueEntity(
                id = 2L,
                direction = LoanDirection.BORROWED.name,
                category = LoanCategory.SHOP_DUE.name,
                counterparty = "Shop",
                principalCents = 800L,
                affectWallet = false,
                walletId = null
            )
        )
        val goals = listOf(
            SavingsGoalEntity(
                id = 1L,
                name = "Trip",
                targetCents = 50000L,
                savedCents = 10000L,
                walletId = 30L
            ),
            SavingsGoalEntity(
                id = 2L,
                name = "Unlinked",
                targetCents = 10000L,
                savedCents = 0L,
                walletId = null
            )
        )

        val counts = com.example.ui.viewmodel.LedgerViewModel.computeWalletEntryCounts(
            transactions = transactions,
            loans = loans,
            goals = goals
        )
        assertEquals(3, counts[10L])
        assertEquals(2, counts[20L])
        assertEquals(1, counts[30L])
        assertEquals(null, counts[40L])

        val orderedActive = WalletEntity(
            id = 10L,
            name = "Cash",
            type = WalletType.CASH.name,
            balanceCents = 5000L,
            colorHex = 0xFF1E88E5,
            sortOrder = 2,
            isArchived = false
        )
        val archivedWallet = WalletEntity(
            id = 20L,
            name = "Old Bank",
            type = WalletType.BANK.name,
            balanceCents = 0L,
            colorHex = 0xFF8E24AA,
            sortOrder = 5,
            isArchived = true
        )
        val snapshot = LedgerFlowBackupSnapshot(
            exportedAtMillis = 1710000000000L,
            currencySymbol = "৳",
            wallets = listOf(orderedActive, archivedWallet),
            transactions = emptyList(),
            budgets = emptyList(),
            savingsGoals = emptyList(),
            loansDues = emptyList()
        )
        val encoded = Json.encodeToString(snapshot)
        val decoded = Json.decodeFromString<LedgerFlowBackupSnapshot>(encoded)
        assertEquals(2, decoded.wallets[0].sortOrder)
        assertEquals(false, decoded.wallets[0].isArchived)
        assertEquals(5, decoded.wallets[1].sortOrder)
        assertEquals(true, decoded.wallets[1].isArchived)

        // Legacy JSON missing sortOrder defaults to 0
        val legacyJson = encoded.replace("\"sortOrder\":2,", "")
        val decodedLegacy = lenientJson
            .decodeFromString<LedgerFlowBackupSnapshot>(legacyJson)
        assertEquals(0, decodedLegacy.wallets[0].sortOrder)
        assertTrue(decodedLegacy.quickLogPresets.isEmpty())
    }

    @Test
    fun `quick log preset backup snapshot serialization and default seeds work`() {
        assertTrue(com.example.data.model.DefaultQuickLogPresets.seed.size >= 4)
        assertTrue(com.example.data.model.DefaultQuickLogPresets.seed.all { it.amountCents > 0L && it.title.isNotBlank() })

        val customPresets = listOf(
            com.example.data.local.entity.QuickLogPresetEntity(
                id = 1L,
                title = "Rickshaw Fare",
                category = "Transport",
                type = TransactionType.EXPENSE.name,
                amountCents = 40_00L,
                note = "Office commute",
                sortOrder = 0,
                createdAtMillis = 1720000000001L
            ),
            com.example.data.local.entity.QuickLogPresetEntity(
                id = 2L,
                title = "Tutoring Fee",
                category = "Freelance",
                type = TransactionType.INCOME.name,
                amountCents = 1500_00L,
                note = "Session",
                sortOrder = 1,
                createdAtMillis = 1720000000002L
            )
        )
        val snapshot = LedgerFlowBackupSnapshot(
            schemaVersion = 3,
            exportedAtMillis = 1720000000000L,
            currencySymbol = "৳",
            wallets = emptyList(),
            transactions = emptyList(),
            budgets = emptyList(),
            savingsGoals = emptyList(),
            loansDues = emptyList(),
            quickLogPresets = customPresets
        )
        val encoded = Json.encodeToString(snapshot)
        val decoded = Json.decodeFromString<LedgerFlowBackupSnapshot>(encoded)
        assertEquals(3, decoded.schemaVersion)
        assertEquals(customPresets, decoded.quickLogPresets)
    }

    @Test
    fun `savings goal iconKey, note, targetDateMillis and legacy defaults serialize cleanly`() {
        val goal = SavingsGoalEntity(
            id = 7L,
            name = "LASIK",
            targetCents = 100_000_00L,
            savedCents = 25_000_00L,
            targetDateMillis = 1812758400000L,
            walletId = 1L,
            colorHex = 0xFF0B6E4FL,
            iconKey = "TROPHY",
            note = "Vision freedom fund",
            createdAtMillis = 1720000000000L
        )
        val snapshot = LedgerFlowBackupSnapshot(
            schemaVersion = 3,
            exportedAtMillis = 1720000005000L,
            currencySymbol = "৳",
            wallets = emptyList(),
            transactions = emptyList(),
            budgets = emptyList(),
            savingsGoals = listOf(goal),
            loansDues = emptyList()
        )
        val encoded = Json.encodeToString(snapshot)
        val decoded = Json.decodeFromString<LedgerFlowBackupSnapshot>(encoded)
        assertEquals(goal, decoded.savingsGoals.single())

        // Legacy backup JSON missing iconKey and note falls back cleanly
        val legacyJson = encoded
            .replace("\"iconKey\":\"TROPHY\",", "")
            .replace(",\"note\":\"Vision freedom fund\"", "")
        val decodedLegacy = lenientJson
            .decodeFromString<LedgerFlowBackupSnapshot>(legacyJson)
        assertEquals("SAVINGS", decodedLegacy.savingsGoals.single().iconKey)
        assertEquals("", decodedLegacy.savingsGoals.single().note)
    }

    @Test
    fun `drive auth error classification covers access denied, network, and fallback`() {
        val accessDenied = GoogleDriveBackupManager.classifyAuthFailure(
            statusCode = 12500,
            rawMessage = "",
            fallback = "fallback"
        )
        assertTrue(accessDenied is DriveAuthOutcome.ConfigurationError)
        assertEquals(
            DriveAuthErrorKind.API_ACCESS_DENIED,
            (accessDenied as DriveAuthOutcome.ConfigurationError).kind
        )

        val driveApiBlocked = GoogleDriveBackupManager.classifyAuthFailure(
            statusCode = null,
            rawMessage = "Google Drive API has not been used in project",
            fallback = "fallback"
        )
        assertTrue(driveApiBlocked is DriveAuthOutcome.ConfigurationError)
        assertEquals(
            DriveAuthErrorKind.API_ACCESS_DENIED,
            (driveApiBlocked as DriveAuthOutcome.ConfigurationError).kind
        )

        val networkErr = GoogleDriveBackupManager.classifyAuthFailure(
            statusCode = CommonStatusCodes.NETWORK_ERROR,
            rawMessage = "",
            fallback = "fallback"
        )
        assertTrue(networkErr is DriveAuthOutcome.Failed)
        assertTrue((networkErr as DriveAuthOutcome.Failed).message.contains("Network error"))

        val fallbackErr = GoogleDriveBackupManager.classifyAuthFailure(
            statusCode = null,
            rawMessage = "   ",
            fallback = "Custom fallback"
        )
        assertEquals(DriveAuthOutcome.Failed("Custom fallback"), fallbackErr)
    }

    @Test
    fun `sync decision handles clean state and blank remote device id`() {
        val remote = LedgerFlowBackupSnapshot(
            exportedAtMillis = 2000L,
            sourceDeviceId = "",
            sourceDeviceName = "Other Phone",
            currencySymbol = "$",
            wallets = emptyList(),
            transactions = emptyList(),
            budgets = emptyList(),
            savingsGoals = emptyList(),
            loansDues = emptyList()
        )

        assertEquals(
            com.example.cloud.SyncDecision.AlreadyInSync,
            GoogleDriveBackupManager.evaluateSyncDecision(
                hasLocalUnsyncedChanges = false,
                lastSyncedCloudExportMillis = 2000L,
                localDeviceId = "device-a",
                remote = remote
            )
        )

        val blankDeviceConflict = GoogleDriveBackupManager.evaluateSyncDecision(
            hasLocalUnsyncedChanges = true,
            lastSyncedCloudExportMillis = 1000L,
            localDeviceId = "device-a",
            remote = remote
        )
        assertTrue(blankDeviceConflict is com.example.cloud.SyncDecision.Conflict)
    }

    @Test
    fun `csv export escapes quotes and filters by monthKey`() {
        val janCal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.JANUARY, 15, 10, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val febCal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.FEBRUARY, 2, 10, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val wallet = WalletEntity(id = 1L, name = "Wallet \"Primary\"", type = WalletType.CASH.name, balanceCents = 100_00L, colorHex = 0xFF0B6E4F)
        val janTx = TransactionEntity(
            id = 1L,
            walletId = 1L,
            type = TransactionType.EXPENSE.name,
            category = "Food",
            amountCents = 25_00L,
            note = "Lunch, \"special\"",
            timestampMillis = janCal.timeInMillis
        )
        val febTx = TransactionEntity(
            id = 2L,
            walletId = 1L,
            type = TransactionType.EXPENSE.name,
            category = "Travel",
            amountCents = 99_00L,
            note = "February only",
            timestampMillis = febCal.timeInMillis
        )
        val janBudget = BudgetEntity(id = 1L, category = "Food", monthKey = "2026-01", limitCents = 200_00L)
        val febBudget = BudgetEntity(id = 2L, category = "Travel", monthKey = "2026-02", limitCents = 300_00L)

        val csv = ReportExporter.buildCsvContent(
            monthKey = "2026-01",
            currencySymbol = "$",
            wallets = listOf(wallet),
            transactions = listOf(janTx, febTx),
            budgets = listOf(janBudget, febBudget),
            goals = emptyList(),
            loans = emptyList()
        )
        assertTrue(csv.contains("\"Wallet \"\"Primary\"\"\""))
        assertTrue(csv.contains("\"Lunch, \"\"special\"\"\""))
        assertTrue(!csv.contains("February only"))
        assertTrue(!csv.contains("Travel"))
    }

    @Test
    fun `formatter edge cases for amounts, fees, dates, and greetings work`() {
        assertEquals(0L, FinanceFormatters.computeTransferFeeCents(null, 100_00L))
        val wallet = WalletEntity(name = "bKash", type = WalletType.MFS.name, balanceCents = 0L, colorHex = 0L, feeType = FeeType.PERCENT.name, feeValue = 1.5)
        assertEquals(0L, FinanceFormatters.computeTransferFeeCents(wallet, 0L))
        assertEquals(0L, FinanceFormatters.computeTransferFeeCents(wallet, -100L))

        assertEquals(null, FinanceFormatters.parseAmountToCents(""))
        assertEquals(null, FinanceFormatters.parseAmountToCents("-10"))
        assertEquals(null, FinanceFormatters.parseAmountToCents("abc"))
        assertEquals(null, FinanceFormatters.evaluateAmountExpression("10-25"))

        assertEquals("2027-01", FinanceFormatters.shiftMonthKey("2026-12", 1))
        assertEquals("2025-12", FinanceFormatters.shiftMonthKey("2026-01", -1))
        assertEquals(29, FinanceFormatters.daysInMonth("2024-02"))
        assertEquals(28, FinanceFormatters.daysInMonth("2026-02"))

        assertEquals("Good Morning", FinanceFormatters.greetingForHour(8))
        assertEquals("Good Afternoon", FinanceFormatters.greetingForHour(14))
        assertEquals("Good Evening", FinanceFormatters.greetingForHour(19))
        assertEquals("Good Night", FinanceFormatters.greetingForHour(23))

        // Verify fixed fee rounding matches binary float decimals such as 5.10 cleanly
        val decimalFixedWallet = wallet.copy(feeType = FeeType.FIXED.name, feeValue = 5.10)
        assertEquals(510L, FinanceFormatters.computeTransferFeeCents(decimalFixedWallet, 10_000L))
        assertEquals(510L, (decimalFixedWallet.feeValue * 100.0).roundToLong())
    }

    @Test
    fun `csv export neutralizes formula injection payloads across user text fields`() {
        val monthKey = FinanceFormatters.currentMonthKey()
        val now = System.currentTimeMillis()
        val dangerousWallet = WalletEntity(
            id = 1L,
            name = "=cmd|'/C calc'!A0",
            type = WalletType.CASH.name,
            balanceCents = 10_000L,
            colorHex = 0xFF0B6E4FL
        )
        val txs = listOf(
            TransactionEntity(
                id = 1L,
                walletId = 1L,
                type = TransactionType.EXPENSE.name,
                category = "+SUM(1,2)",
                amountCents = 500L,
                note = "  =HYPERLINK(\"http://evil.example\")",
                timestampMillis = now
            ),
            TransactionEntity(
                id = 2L,
                walletId = 1L,
                type = TransactionType.EXPENSE.name,
                category = "@SUM(1,1)",
                amountCents = 500L,
                note = "\t-1+1",
                timestampMillis = now
            )
        )
        val csv = ReportExporter.buildCsvContent(
            monthKey = monthKey,
            currencySymbol = "$",
            wallets = listOf(dangerousWallet),
            transactions = txs,
            budgets = emptyList(),
            goals = listOf(SavingsGoalEntity(id = 1L, name = "-MaliciousGoal", targetCents = 1000L)),
            loans = listOf(
                LoanDueEntity(
                    id = 1L,
                    direction = LoanDirection.BORROWED.name,
                    counterparty = "\r=EvilPerson",
                    principalCents = 1000L
                )
            )
        )
        assertTrue(csv.contains("\"'=cmd|'/C calc'!A0\""))
        assertTrue(csv.contains("\"'+SUM(1,2)\""))
        assertTrue(csv.contains("\"'  =HYPERLINK(\"\"http://evil.example\"\")\""))
        assertTrue(csv.contains("\"'@SUM(1,1)\""))
        assertTrue(csv.contains("\"'\t-1+1\""))
        assertTrue(csv.contains("\"'-MaliciousGoal\""))
        assertTrue(csv.contains("\"'\r=EvilPerson\""))
    }

    @Test
    fun `backup snapshot validator rejects corrupted schema, negative values, and invalid enums`() {
        val validSnapshot = LedgerFlowBackupSnapshot(
            schemaVersion = 3,
            exportedAtMillis = 1720000000000L,
            currencySymbol = "৳",
            wallets = listOf(WalletEntity(id = 1L, name = "Cash", type = WalletType.CASH.name, balanceCents = 100L, colorHex = 0L)),
            transactions = listOf(TransactionEntity(id = 1L, walletId = 1L, type = TransactionType.EXPENSE.name, category = "Food", amountCents = 50L)),
            budgets = listOf(BudgetEntity(id = 1L, category = "Food", monthKey = "2026-12", limitCents = 500L)),
            savingsGoals = listOf(SavingsGoalEntity(id = 1L, name = "Goal", targetCents = 1000L, savedCents = 200L)),
            loansDues = listOf(LoanDueEntity(id = 1L, direction = LoanDirection.BORROWED.name, counterparty = "Shop", principalCents = 500L, settledCents = 100L))
        )
        BackupSnapshotValidator.validate(validSnapshot)

        assertThrows(IllegalArgumentException::class.java) {
            BackupSnapshotValidator.validate(validSnapshot.copy(schemaVersion = 99))
        }
        assertThrows(IllegalArgumentException::class.java) {
            BackupSnapshotValidator.validate(
                validSnapshot.copy(transactions = listOf(validSnapshot.transactions.first().copy(amountCents = -1L)))
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            BackupSnapshotValidator.validate(
                validSnapshot.copy(wallets = listOf(validSnapshot.wallets.first().copy(type = "BOGUS_TYPE")))
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            BackupSnapshotValidator.validate(
                validSnapshot.copy(loansDues = listOf(validSnapshot.loansDues.first().copy(settledCents = 9999L)))
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            BackupSnapshotValidator.validate(
                validSnapshot.copy(budgets = listOf(validSnapshot.budgets.first().copy(monthKey = "invalid")))
            )
        }
    }

    @Test
    fun `github updater validates versions, trusted hosts, release assets, and sha256 digests`() {
        // Semantic version comparison
        assertTrue(GitHubUpdateManager.isNewerVersion("v1.3.0", "1.2.0"))
        assertTrue(GitHubUpdateManager.isNewerVersion("1.10.0", "1.2.0"))
        assertTrue(GitHubUpdateManager.isNewerVersion("v1.2.0", "1.2.0-beta"))
        assertFalse(GitHubUpdateManager.isNewerVersion("v1.2.0", "1.2.0"))
        assertFalse(GitHubUpdateManager.isNewerVersion("v1.2.0-rc1", "1.2.0"))
        assertFalse(GitHubUpdateManager.isNewerVersion("v1.1.5", "1.2.0"))

        // Trusted GitHub HTTPS hosts only
        assertTrue(GitHubUpdateManager.isTrustedGitHubUrl("https://api.github.com/repos/al-amin404/LedgerFlow/releases/latest"))
        assertTrue(GitHubUpdateManager.isTrustedGitHubUrl("https://github.com/al-amin404/LedgerFlow/releases/download/v1.3.0/HisabBee-v1.3.0.apk"))
        assertTrue(GitHubUpdateManager.isTrustedGitHubUrl("https://objects.githubusercontent.com/github-production-release-asset/123"))
        assertTrue(GitHubUpdateManager.isTrustedGitHubUrl("https://release-assets.githubusercontent.com/123"))
        assertFalse(GitHubUpdateManager.isTrustedGitHubUrl("http://github.com/al-amin404/LedgerFlow/releases"))
        assertFalse(GitHubUpdateManager.isTrustedGitHubUrl("https://evil.com/HisabBee.apk"))
        assertFalse(GitHubUpdateManager.isTrustedGitHubUrl("https://github.com.evil.com/HisabBee.apk"))

        // SHA-256 parsing and digest calculation
        val expectedHex = "a".repeat(64)
        assertEquals(expectedHex, GitHubUpdateManager.parseSha256Text("$expectedHex  HisabBee-v1.3.0.apk"))
        assertEquals(expectedHex, GitHubUpdateManager.parseSha256Text("sha256:${expectedHex.uppercase()}"))
        assertNull(GitHubUpdateManager.parseSha256Text("not-a-valid-hash"))

        val tempFile = File.createTempFile("hisabbee-update-test", ".apk")
        try {
            tempFile.writeText("hisabbee-apk-payload", Charsets.UTF_8)
            val digest = GitHubUpdateManager.computeSha256(tempFile)
            assertEquals(64, digest.length)
            assertEquals(digest, GitHubUpdateManager.computeSha256(tempFile))
            assertFalse(digest == expectedHex)
        } finally {
            tempFile.delete()
        }

        // Release JSON parsing: UpdateAvailable, UpToDate, and missing APK Error
        val validReleaseJson = """
            {
              "tag_name": "v1.3.0",
              "name": "HisabBee v1.3.0",
              "body": "- Added GitHub self-updater",
              "html_url": "https://github.com/al-amin404/LedgerFlow/releases/tag/v1.3.0",
              "published_at": "2026-12-16T08:00:00Z",
              "draft": false,
              "prerelease": false,
              "assets": [
                {
                  "name": "HisabBee-v1.3.0.apk",
                  "size": 12345678,
                  "browser_download_url": "https://github.com/al-amin404/LedgerFlow/releases/download/v1.3.0/HisabBee-v1.3.0.apk",
                  "digest": "sha256:$expectedHex"
                },
                {
                  "name": "HisabBee-v1.3.0.apk.sha256",
                  "size": 90,
                  "browser_download_url": "https://github.com/al-amin404/LedgerFlow/releases/download/v1.3.0/HisabBee-v1.3.0.apk.sha256"
                }
              ]
            }
        """.trimIndent()

        val available = GitHubUpdateManager.parseLatestRelease(validReleaseJson, "1.2.0")
        assertTrue(available is UpdateCheckOutcome.UpdateAvailable)
        val release = (available as UpdateCheckOutcome.UpdateAvailable).release
        assertEquals("v1.3.0", release.tagName)
        assertEquals("HisabBee-v1.3.0.apk", release.apkName)
        assertEquals(expectedHex, release.inlineSha256)
        assertTrue(release.sha256AssetUrl?.endsWith(".apk.sha256") == true)

        val upToDate = GitHubUpdateManager.parseLatestRelease(validReleaseJson, "1.3.0")
        assertTrue(upToDate is UpdateCheckOutcome.UpToDate)

        val noApkJson = """
            {
              "tag_name": "v1.3.0",
              "name": "HisabBee v1.3.0",
              "body": "Notes",
              "html_url": "https://github.com/al-amin404/LedgerFlow/releases/tag/v1.3.0",
              "assets": []
            }
        """.trimIndent()
        val missingApk = GitHubUpdateManager.parseLatestRelease(noApkJson, "1.2.0")
        assertTrue(missingApk is UpdateCheckOutcome.Error)
    }

    @Test
    fun `balance masking helper formats hidden and visible values cleanly`() {
        assertEquals("$ ••••", FinanceFormatters.formatBalanceCents(1250_50L, "$", hideBalance = true))
        assertEquals("৳••••", FinanceFormatters.formatBalanceCents(-500_00L, "৳", hideBalance = true, spaceAfterSymbol = false))
        assertEquals("$ 1,250.50", FinanceFormatters.formatBalanceCents(1250_50L, "$", hideBalance = false))
        assertEquals("+$ 20.00", FinanceFormatters.formatBalanceCents(20_00L, "$", hideBalance = false, showPlus = true))
        assertEquals("-$ 42.00", FinanceFormatters.formatBalanceCents(-42_00L, "$", hideBalance = false))
    }
}




