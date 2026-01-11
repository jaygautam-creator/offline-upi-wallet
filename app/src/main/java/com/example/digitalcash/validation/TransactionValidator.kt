package com.example.digitalcash.validation

class TransactionValidator {

    fun canSpend(
        walletId: String,
        amount: Long,
        totalBalance: Long
    ): Boolean {

        val spendable = BalanceLockRepository.getSpendableBalance(
            totalBalance,
            walletId
        )

        if (spendable < amount) return false

        val lock = LocalBalanceLock(
            walletId = walletId,
            lockedAmount = amount,
            timestamp = System.currentTimeMillis()
        )

        BalanceLockRepository.upsertLock(lock)
        return true
    }

    fun confirmTransaction(walletId: String) {
        BalanceLockRepository.removeLock(walletId)
    }

    fun cancelTransaction(walletId: String) {
        BalanceLockRepository.removeLock(walletId)
    }
}
