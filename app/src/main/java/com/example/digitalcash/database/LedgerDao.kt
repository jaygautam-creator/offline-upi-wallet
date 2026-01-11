package com.example.digitalcash.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface LedgerDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entry: LedgerEntry)

    @Update
    suspend fun update(entry: LedgerEntry)

    @Query("SELECT * FROM ledger_entries WHERE txId = :txId")
    suspend fun getTransaction(txId: String): LedgerEntry?

    @Query("SELECT * FROM ledger_entries WHERE status = 'PENDING'")
    suspend fun getPendingTransactions(): List<LedgerEntry>

    @Query(
        "SELECT * FROM ledger_entries " +
                "WHERE fromWallet = :walletId OR toWallet = :walletId " +
                "ORDER BY timestamp DESC"
    )
    suspend fun getAllTransactions(walletId: String): List<LedgerEntry>

    @Query(
        "SELECT COUNT(*) FROM ledger_entries " +
                "WHERE fromWallet = :fromWallet " +
                "AND amount = :amount " +
                "AND timestamp > :since " +
                "AND status = 'PENDING'"
    )
    suspend fun countSimilarPendingTransactions(
        fromWallet: String,
        amount: Long,
        since: Long
    ): Int

    @Query(
        "SELECT SUM(amount) FROM ledger_entries " +
                "WHERE toWallet = :walletId " +
                "AND status = 'CONFIRMED'"
    )
    suspend fun getConfirmedIncoming(walletId: String): Long?

    @Query(
        "SELECT SUM(amount) FROM ledger_entries " +
                "WHERE fromWallet = :walletId " +
                "AND status = 'CONFIRMED'"
    )
    suspend fun getConfirmedOutgoing(walletId: String): Long?
}
