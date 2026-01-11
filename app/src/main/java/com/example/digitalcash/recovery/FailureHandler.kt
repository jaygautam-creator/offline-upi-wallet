package com.example.digitalcash.recovery

import com.example.digitalcash.database.AppDatabase
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class FailureHandler(private val database: AppDatabase) {

    suspend fun cleanupStaleLocks() {
        // Remove locks older than 30 minutes
        val thirtyMinutesAgo = System.currentTimeMillis() - TimeUnit.MINUTES.toMillis(30)

        // In a real implementation, you would query and remove old locks
        // This is simplified
    }

    suspend fun recoverFromMidTransaction() {
        // Check for transactions that were being sent but might have failed
        // This could involve:
        // 1. Checking for unsigned transactions
        // 2. Verifying NFC transfer completion
        // 3. Cleaning up orphaned transactions

        val pendingTransactions = database.ledgerDao().getPendingTransactions()

        pendingTransactions.forEach { tx ->
            // If a transaction is pending for too long, mark for review
            val oneHourAgo = System.currentTimeMillis() - TimeUnit.HOURS.toMillis(1)
            if (tx.timestamp < oneHourAgo) {
                // Could update status to "STALE" or trigger re-validation
            }
        }
    }

    suspend fun detectAndPreventReplayAttacks(): Boolean {
        val pendingTransactions = database.ledgerDao().getPendingTransactions()

        // Check for duplicate transaction IDs
        val txIdSet = mutableSetOf<String>()
        val duplicates = pendingTransactions.filter { !txIdSet.add(it.txId) }

        if (duplicates.isNotEmpty()) {
            // Mark all but first as duplicate
            duplicates.forEachIndexed { index, tx ->
                if (index > 0) {
                    database.ledgerDao().update(
                        tx.copy(status = "REJECTED_DUPLICATE")
                    )
                }
            }
            return true
        }

        return false
    }

    suspend fun validateTransactionConsistency(): List<String> {
        val issues = mutableListOf<String>()

        // Check for negative balances
        val allTransactions = database.ledgerDao().getAllTransactions("dummy") // Need proper query

        // Group by wallet and calculate running balance
        val walletBalances = mutableMapOf<String, Long>()

        allTransactions.sortedBy { it.timestamp }.forEach { tx ->
            if (tx.status == "CONFIRMED") {
                // Subtract from sender
                walletBalances[tx.fromWallet] =
                    (walletBalances[tx.fromWallet] ?: 0L) - tx.amount

                // Add to receiver
                walletBalances[tx.toWallet] =
                    (walletBalances[tx.toWallet] ?: 0L) + tx.amount
            }
        }

        // Check for negative balances (shouldn't happen with proper validation)
        walletBalances.forEach { (walletId, balance) ->
            if (balance < 0) {
                issues.add("Wallet $walletId has negative balance: $balance")
            }
        }

        return issues
    }
}