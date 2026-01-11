package com.example.digitalcash

import android.app.Application
import android.content.Context
import androidx.work.Configuration
import com.example.digitalcash.database.AppDatabase
import com.example.digitalcash.sync.SyncScheduler
import com.example.digitalcash.wallet.WalletIdentityManager

class DigitalCashApplication : Application(), Configuration.Provider {

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(android.util.Log.INFO)
            .build()

    override fun onCreate() {
        super.onCreate()

        // Initialize wallet (creates keys on first launch)
        WalletIdentityManager(this)

        // Schedule background sync
//        SyncScheduler(this).schedulePeriodicSync()
    }

    companion object {
        fun getAppDatabase(context: Context): AppDatabase {
            return AppDatabase.getInstance(context)
        }
    }
}
