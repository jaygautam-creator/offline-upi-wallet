package com.example.digitalcash.validation

object BalanceLockRepository {

    private val locks = mutableMapOf<String, LocalBalanceLock>()

    fun getLock(walletId: String): LocalBalanceLock? =
        locks[walletId]

    fun upsertLock(lock: LocalBalanceLock) {
        locks[lock.walletId] = lock
    }

    fun removeLock(walletId: String) {
        locks.remove(walletId)
    }

    fun getSpendableBalance(
        totalBalance: Long,
        walletId: String
    ): Long {
        val locked = locks[walletId]?.lockedAmount ?: 0L
        return totalBalance - locked
    }
}
