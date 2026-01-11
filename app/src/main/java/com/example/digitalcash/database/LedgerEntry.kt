package com.example.digitalcash.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

@Entity(tableName = "ledger_entries")
data class LedgerEntry(
    @PrimaryKey
    val txId: String,
    val fromWallet: String,
    val toWallet: String,
    val amount: Long,
    val signature: String,
    val status: String, // "PENDING" or "CONFIRMED"
    val timestamp: Long,
    val receivedAt: Long
)