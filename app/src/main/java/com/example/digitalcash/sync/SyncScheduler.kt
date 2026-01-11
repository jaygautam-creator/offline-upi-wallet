package com.example.digitalcash.sync

import android.content.Context
import androidx.work.*
import java.util.concurrent.TimeUnit

class SyncScheduler(private val context: Context) {

    fun scheduleSyncWhenOnline() {

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val workRequest = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                10,
                TimeUnit.SECONDS
            )
            .addTag(SYNC_WORK_TAG)
            .build()

        WorkManager.getInstance(context)
            .enqueueUniqueWork(
                UNIQUE_SYNC_NAME,
                ExistingWorkPolicy.KEEP, // 🔥 IMPORTANT: do not replace running sync
                workRequest
            )
    }

    companion object {
        const val UNIQUE_SYNC_NAME = "offline_transaction_sync"
        const val SYNC_WORK_TAG = "offline_sync_tag"
    }
}
