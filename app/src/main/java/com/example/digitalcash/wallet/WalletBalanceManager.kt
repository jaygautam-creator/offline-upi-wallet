package com.example.digitalcash.wallet

import android.content.Context
import com.example.digitalcash.database.AppDatabase
import kotlinx.coroutines.runBlocking

class WalletBalanceManager(
    private val context: Context
) {

    private val database = AppDatabase.getInstance(context)
    private val walletIdentityManager = WalletIdentityManager(context)

    companion object {
        private const val INITIAL_BALANCE = 1000L
    }

    /**
     * Ledger-derived balance.
     * Single source of truth.
     */
    fun getBalance(): Long = runBlocking {
        val walletId = walletIdentityManager.getWalletId()

        val incoming =
            database.ledgerDao().getConfirmedIncoming(walletId) ?: 0L

        val outgoing =
            database.ledgerDao().getConfirmedOutgoing(walletId) ?: 0L

        INITIAL_BALANCE + incoming - outgoing
    }

    /**
     * Validation helper.
     * Does NOT mutate state.
     */
    fun debit(amount: Long): Boolean {
        return getBalance() >= amount
    }

    /**
     * Intentionally NO-OP.
     * Balance updates via ledger confirmation only.
     */
    fun credit(amount: Long) {
        // Do nothing
    }
}
