package com.example.digitalcash.validation

data class LocalBalanceLock(
    val walletId: String,
    val lockedAmount: Long,
    val timestamp: Long
)
