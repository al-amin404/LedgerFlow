package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.cloud.AppSignatureInspector
import com.example.data.local.LedgerFlowDatabase
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.WalletEntity
import com.example.data.model.LedgerFlowBackupSnapshot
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
    assertEquals(3, BuildConfig.VERSION_CODE)
    assertEquals("1.1.0", BuildConfig.VERSION_NAME)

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
}
