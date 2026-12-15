package com.example.cloud

import android.content.Context
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.local.LedgerFlowDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.LedgerRepository

class DriveBackupWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefsRepo = UserPreferencesRepository(applicationContext)
        val prefs = prefsRepo.getSnapshot()
        if (!prefs.autoSyncEnabled || prefs.connectedDriveEmail.isNullOrBlank()) {
            return Result.success()
        }

        val driveManager = GoogleDriveBackupManager(applicationContext)
        return when (val auth = driveManager.authorizeDrive(applicationContext)) {
            is DriveAuthOutcome.Authorized -> {
                val deviceId = prefsRepo.ensureDeviceId()
                val db = LedgerFlowDatabase.getInstance(applicationContext)
                val repo = LedgerRepository(db)
                val localSnapshot = repo.exportBackupSnapshot(
                    currencySymbol = prefs.currencySymbol,
                    sourceDeviceId = deviceId,
                    sourceDeviceName = Build.MODEL.orEmpty()
                )
                val hasLocalData = localSnapshot.wallets.isNotEmpty() ||
                    localSnapshot.transactions.isNotEmpty() ||
                    localSnapshot.budgets.isNotEmpty() ||
                    localSnapshot.savingsGoals.isNotEmpty() ||
                    localSnapshot.loansDues.isNotEmpty()
                val hasLocalUnsynced = prefs.hasPendingLocalChanges ||
                    (prefs.lastSyncedCloudExportMillis == 0L && hasLocalData)

                val remoteResult = driveManager.fetchLatestBackupOrNull(auth.accessToken)
                val remote = remoteResult.getOrElse { err ->
                    prefsRepo.updateBackupResult(
                        System.currentTimeMillis(),
                        "Sync paused: ${err.localizedMessage ?: "Network error"}"
                    )
                    return Result.retry()
                }

                when (
                    val decision = GoogleDriveBackupManager.evaluateSyncDecision(
                        hasLocalUnsyncedChanges = hasLocalUnsynced,
                        lastSyncedCloudExportMillis = prefs.lastSyncedCloudExportMillis,
                        localDeviceId = deviceId,
                        remote = remote,
                        uploadWhenRemoteMissing = false
                    )
                ) {
                    is SyncDecision.AlreadyInSync -> Result.success()
                    is SyncDecision.UploadLocal -> {
                        driveManager.uploadBackup(auth.accessToken, localSnapshot).fold(
                            onSuccess = {
                                prefsRepo.markSyncCompleted(
                                    cloudExportMillis = localSnapshot.exportedAtMillis,
                                    status = "Synced automatically"
                                )
                                Result.success()
                            },
                            onFailure = { err ->
                                prefsRepo.updateBackupResult(
                                    System.currentTimeMillis(),
                                    "Sync retry queued: ${err.localizedMessage ?: "Network error"}"
                                )
                                Result.retry()
                            }
                        )
                    }
                    is SyncDecision.PullRemote -> {
                        repo.restoreFromBackup(decision.remote)
                        prefsRepo.setCurrencySymbol(decision.remote.currencySymbol)
                        val fromDevice = decision.remote.sourceDeviceName.ifBlank { "other device" }
                        prefsRepo.markSyncCompleted(
                            cloudExportMillis = decision.remote.exportedAtMillis,
                            status = "Updated from $fromDevice"
                        )
                        Result.success()
                    }
                    is SyncDecision.Conflict -> {
                        prefsRepo.updateBackupResult(
                            System.currentTimeMillis(),
                            "Sync conflict detected — review in app"
                        )
                        Result.success()
                    }
                }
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
                    "Auto-sync deferred: ${auth.message}"
                )
                Result.retry()
            }
        }
    }
}
