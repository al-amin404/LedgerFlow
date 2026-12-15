package com.example.cloud

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

object BackupScheduler {
    private const val PENDING_SYNC_WORK = "hisabbee_google_drive_pending_sync"
    private const val LEGACY_PERIODIC_WORK = "ledgerflow_google_drive_backup"

    fun schedulePendingSync(context: Context) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        workManager.cancelUniqueWork(LEGACY_PERIODIC_WORK)

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<DriveBackupWorker>()
            .setConstraints(constraints)
            .build()

        workManager.enqueueUniqueWork(
            PENDING_SYNC_WORK,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelPendingSync(context: Context) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        workManager.cancelUniqueWork(LEGACY_PERIODIC_WORK)
        workManager.cancelUniqueWork(PENDING_SYNC_WORK)
    }
}
