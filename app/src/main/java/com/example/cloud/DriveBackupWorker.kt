package com.example.cloud

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.LedgerFlowDatabase
import com.example.data.model.BackupFrequency
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.LedgerRepository

class DriveBackupWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefsRepo = UserPreferencesRepository(applicationContext)
        val prefs = prefsRepo.getSnapshot()
        if (prefs.backupFrequency == BackupFrequency.MANUAL || prefs.connectedDriveEmail.isNullOrBlank()) {
            return Result.success()
        }

        val driveManager = GoogleDriveBackupManager(applicationContext)
        return when (val auth = driveManager.authorizeDrive(applicationContext)) {
            is DriveAuthOutcome.Authorized -> {
                val db = LedgerFlowDatabase.getInstance(applicationContext)
                val repo = LedgerRepository(db)
                val snapshot = repo.exportBackupSnapshot(prefs.currencySymbol)
                val upload = driveManager.uploadBackup(auth.accessToken, snapshot)
                upload.fold(
                    onSuccess = {
                        prefsRepo.updateBackupResult(
                            System.currentTimeMillis(),
                            "Auto-backup succeeded"
                        )
                        Result.success()
                    },
                    onFailure = { err ->
                        prefsRepo.updateBackupResult(
                            System.currentTimeMillis(),
                            "Auto-backup failed: ${err.localizedMessage ?: "Network error"}"
                        )
                        Result.retry()
                    }
                )
            }
            is DriveAuthOutcome.NeedsResolution -> {
                prefsRepo.updateBackupResult(
                    System.currentTimeMillis(),
                    "Re-authorization required in Settings"
                )
                Result.success()
            }
            is DriveAuthOutcome.ConfigurationError -> {
                prefsRepo.updateBackupResult(
                    System.currentTimeMillis(),
                    "OAuth setup needed: ${auth.title}"
                )
                Result.success()
            }
            is DriveAuthOutcome.Failed -> {
                prefsRepo.updateBackupResult(
                    System.currentTimeMillis(),
                    "Auto-backup skipped: ${auth.message}"
                )
                Result.retry()
            }
        }
    }
}
