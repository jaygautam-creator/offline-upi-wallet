package com.example.digitalcash.sync

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.digitalcash.database.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return withContext(Dispatchers.IO) {
            try {
                Log.d("SyncWorker", "SyncWorker started")

                val database = AppDatabase.getInstance(applicationContext)

                val pendingTransactions =
                    database.ledgerDao().getPendingTransactions()

                Log.d(
                    "SyncWorker",
                    "Pending tx count = ${pendingTransactions.size}"
                )

                pendingTransactions.forEach { tx ->
                    database.ledgerDao().update(
                        tx.copy(status = "CONFIRMED")
                    )

                    Log.d(
                        "SyncWorker",
                        "Transaction confirmed: ${tx.txId}"
                    )
                }

                Log.d("SyncWorker", "SyncWorker finished")
                Result.success()

            } catch (e: Exception) {
                Log.e("SyncWorker", "Sync failed", e)
                Result.retry()
            }
        }
    }
}
