package com.example.digitalcash.nfc

import android.content.Intent
import android.nfc.NdefMessage
import android.nfc.NfcAdapter
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.digitalcash.R
import com.example.digitalcash.database.AppDatabase
import com.example.digitalcash.database.LedgerEntry
import com.example.digitalcash.security.TransactionSigner
import com.example.digitalcash.wallet.WalletIdentityManager
import com.google.gson.Gson
import kotlinx.coroutines.launch
import com.example.digitalcash.sync.SyncScheduler

class NfcReceiverActivity : AppCompatActivity() {

    private lateinit var walletManager: WalletIdentityManager
    private lateinit var transactionSigner: TransactionSigner
    private lateinit var database: AppDatabase
    private val gson = Gson()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_nfc_receiver)

        walletManager = WalletIdentityManager(this)
        transactionSigner = TransactionSigner(walletManager)
        database = AppDatabase.getInstance(this)

        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        if (intent.action != NfcAdapter.ACTION_NDEF_DISCOVERED) return

        val rawMessages =
            intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES)
                ?: return

        val ndefMessage = rawMessages[0] as NdefMessage
        val record = ndefMessage.records.firstOrNull() ?: return

        val payload = record.payload
        val transactionJson = payload.toString(Charsets.UTF_8)

        processReceivedTransaction(transactionJson)
    }

    private fun processReceivedTransaction(transactionJson: String) {
        lifecycleScope.launch {
            try {
                val signedTransaction = gson.fromJson(
                    transactionJson,
                    TransactionSigner.SignedTransaction::class.java
                )

                if (!transactionSigner.verifyTransaction(signedTransaction)) {
                    toast("Invalid signature")
                    return@launch
                }

                if (!transactionSigner.verifySenderOwnsWallet(signedTransaction)) {
                    toast("Sender wallet mismatch")
                    return@launch
                }

                val transaction = signedTransaction.transaction

                if (database.ledgerDao().getTransaction(transaction.txId) != null) {
                    toast("Transaction already processed")
                    return@launch
                }

                val oneMinuteAgo = System.currentTimeMillis() - 60_000
                val similarCount =
                    database.ledgerDao().countSimilarPendingTransactions(
                        transaction.from,
                        transaction.amount,
                        oneMinuteAgo
                    )

                if (similarCount > 3) {
                    toast("Too many similar pending transactions")
                    return@launch
                }

                val ledgerEntry = LedgerEntry(
                    txId = transaction.txId,
                    fromWallet = transaction.from,
                    toWallet = transaction.to,
                    amount = transaction.amount,
                    signature = signedTransaction.signature,
                    status = "PENDING",
                    timestamp = transaction.timestamp,
                    receivedAt = System.currentTimeMillis()
                )

                database.ledgerDao().insert(ledgerEntry)

                // Schedule sync
                SyncScheduler(this@NfcReceiverActivity)
                    .scheduleSyncWhenOnline()

                // Show status screen instead of toast
                val intent = Intent(this@NfcReceiverActivity, ReceiveStatusActivity::class.java).apply {
                    putExtra("AMOUNT", transaction.amount)
                    putExtra("FROM_WALLET", transaction.from)
                    putExtra("TX_ID", transaction.txId)
                }
                startActivity(intent)
                finish()

            } catch (e: Exception) {
                e.printStackTrace()
                toast("Error processing transaction")
            }
        }
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
    }
}