package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.cloud.AppSignatureInspector
import com.example.data.local.LedgerFlowDatabase
import com.example.data.local.entity.LoanDueEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.WalletEntity
import com.example.data.model.LedgerFlowBackupSnapshot
import com.example.data.model.LoanCategory
import com.example.data.model.LoanDirection
import com.example.data.model.TransactionType
import com.example.data.model.WalletType
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.LedgerRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("HisabBee", appName)
    assertEquals("Unlock HisabBee", context.getString(R.string.biometric_lock_title))
  }

  @Test
  fun `build config and signature inspector reflect HisabBee app identity`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("com.aistudio.ledgerflow.kpxmrv", BuildConfig.APPLICATION_ID)
    assertEquals(5, BuildConfig.VERSION_CODE)
    assertEquals("1.3.0", BuildConfig.VERSION_NAME)

    val info = AppSignatureInspector.inspect(context)
    assertEquals(context.packageName, info.packageName)
    assertTrue(info.versionName.isNotBlank())
    assertTrue(info.sha1.isNotBlank())
    assertTrue(info.sha256.isNotBlank())
  }

  @Test
  fun `invalid backup snapshot is rejected before clearing existing ledger data`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, LedgerFlowDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = LedgerRepository(db)
      val walletId = repo.saveWallet(
        WalletEntity(
          name = "Cash",
          type = WalletType.CASH.name,
          balanceCents = 50_000L,
          colorHex = 0xFF0B6E4FL
        )
      )
      repo.addTransaction(
        TransactionEntity(
          walletId = walletId,
          type = TransactionType.EXPENSE.name,
          category = "Food",
          amountCents = 5_000L
        )
      )

      val corruptedSnapshot = LedgerFlowBackupSnapshot(
        schemaVersion = 3,
        exportedAtMillis = 1720000000000L,
        currencySymbol = "৳",
        wallets = emptyList(),
        transactions = listOf(
          TransactionEntity(
            walletId = walletId,
            type = TransactionType.EXPENSE.name,
            category = "Food",
            amountCents = -999L
          )
        ),
        budgets = emptyList(),
        savingsGoals = emptyList(),
        loansDues = emptyList()
      )

      var rejected = false
      try {
        repo.restoreFromBackup(corruptedSnapshot)
      } catch (_: IllegalArgumentException) {
        rejected = true
      }
      assertTrue(rejected)
      assertEquals(1, db.walletDao().getAllWalletsOnce().size)
      assertEquals(1, db.transactionDao().getAllTransactionsOnce().size)
    } finally {
      db.close()
    }
  }

  @Test
  fun `auto backup defaults offline when disconnected and enables when signed in with Google`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefsRepo = UserPreferencesRepository(context)
    prefsRepo.setConnectedDriveEmail(null)

    val disconnected = prefsRepo.preferencesFlow.first()
    assertFalse(disconnected.autoSyncEnabled)

    prefsRepo.setConnectedDriveEmail("user@example.com")
    val signedInDefault = prefsRepo.preferencesFlow.first()
    assertTrue(signedInDefault.autoSyncEnabled)

    prefsRepo.setAutoSyncEnabled(false)
    val offlineOverride = prefsRepo.preferencesFlow.first()
    assertFalse(offlineOverride.autoSyncEnabled)
  }

  @Test
  fun `hideBalances preference persists in DataStore`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefsRepo = UserPreferencesRepository(context)
    assertFalse(prefsRepo.preferencesFlow.first().hideBalances)

    prefsRepo.setHideBalances(true)
    assertTrue(prefsRepo.preferencesFlow.first().hideBalances)

    prefsRepo.setHideBalances(false)
    assertFalse(prefsRepo.preferencesFlow.first().hideBalances)
  }

  @Test
  fun `recordLoanPayment preserves custom timestamp on generated wallet transaction`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, LedgerFlowDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = LedgerRepository(db)
      val walletId = repo.saveWallet(
        WalletEntity(
          name = "Cash",
          type = WalletType.CASH.name,
          balanceCents = 100_000L,
          colorHex = 0xFF0B6E4FL
        )
      )
      repo.saveLoanDue(
        LoanDueEntity(
          direction = LoanDirection.LENT.name,
          category = LoanCategory.PERSONAL.name,
          counterparty = "Tariq",
          principalCents = 25_000L,
          affectWallet = false,
          walletId = null
        )
      )
      val loan = db.loanDueDao().getAllLoansOnce().single()
      val customTs = 1760000000000L
      repo.recordLoanPayment(
        loanId = loan.id,
        paymentCents = 10_000L,
        walletId = walletId,
        timestampMillis = customTs
      )

      val updatedLoan = db.loanDueDao().getLoanById(loan.id)!!
      assertEquals(10_000L, updatedLoan.settledCents)
      assertEquals("PARTIAL", updatedLoan.status)

      val tx = db.transactionDao().getAllTransactionsOnce().single()
      assertEquals(customTs, tx.timestampMillis)
      assertEquals(10_000L, tx.amountCents)
      assertEquals("Due Collected", tx.category)
      assertEquals(110_000L, db.walletDao().getWalletById(walletId)!!.balanceCents)
    } finally {
      db.close()
    }
  }

  @Test
  fun `editing loan preserves settled amount, wallet link, and recomputes status without double-charging wallet`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = Room.inMemoryDatabaseBuilder(context, LedgerFlowDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    try {
      val repo = LedgerRepository(db)
      val walletId = repo.saveWallet(
        WalletEntity(
          name = "Bank",
          type = WalletType.BANK.name,
          balanceCents = 100_000L,
          colorHex = 0xFF0B6E4FL
        )
      )
      repo.saveLoanDue(
        LoanDueEntity(
          direction = LoanDirection.LENT.name,
          category = LoanCategory.PERSONAL.name,
          counterparty = "Nadia",
          principalCents = 30_000L,
          affectWallet = true,
          walletId = walletId,
          note = "Initial loan"
        )
      )
      val original = db.loanDueDao().getAllLoansOnce().single()
      // Balance decreased by 30,000 when loan was originally created
      assertEquals(70_000L, db.walletDao().getWalletById(walletId)!!.balanceCents)

      // Record partial repayment of 15,000
      repo.recordLoanPayment(original.id, 15_000L, walletId)
      assertEquals(85_000L, db.walletDao().getWalletById(walletId)!!.balanceCents)

      // Edit counterparty, note, and lower principal to match settledCents (15,000 -> SETTLED)
      // Attempt to change affectWallet/walletId must be ignored so ledger stays consistent
      val updatedTs = 1765000000000L
      repo.saveLoanDue(
        LoanDueEntity(
          id = original.id,
          direction = LoanDirection.LENT.name,
          category = LoanCategory.PERSONAL.name,
          counterparty = "Nadia Rahman",
          principalCents = 15_000L,
          settledCents = 0L, // should be preserved as 15_000L
          affectWallet = false, // should remain true
          walletId = null, // should remain walletId
          note = "Adjusted principal",
          createdAtMillis = updatedTs
        )
      )

      val afterSettledEdit = db.loanDueDao().getLoanById(original.id)!!
      assertEquals("Nadia Rahman", afterSettledEdit.counterparty)
      assertEquals("Adjusted principal", afterSettledEdit.note)
      assertEquals(updatedTs, afterSettledEdit.createdAtMillis)
      assertEquals(15_000L, afterSettledEdit.settledCents)
      assertEquals("SETTLED", afterSettledEdit.status)
      assertTrue(afterSettledEdit.affectWallet)
      assertEquals(walletId, afterSettledEdit.walletId)
      // Wallet balance and tx count must remain unchanged
      assertEquals(85_000L, db.walletDao().getWalletById(walletId)!!.balanceCents)
      assertEquals(2, db.transactionDao().getAllTransactionsOnce().size)

      // Raise principal back above settledCents -> status should recompute to PARTIAL
      repo.saveLoanDue(afterSettledEdit.copy(principalCents = 20_000L))
      val afterRaiseEdit = db.loanDueDao().getLoanById(original.id)!!
      assertEquals("PARTIAL", afterRaiseEdit.status)
      assertEquals(15_000L, afterRaiseEdit.settledCents)
    } finally {
      db.close()
    }
  }
}
