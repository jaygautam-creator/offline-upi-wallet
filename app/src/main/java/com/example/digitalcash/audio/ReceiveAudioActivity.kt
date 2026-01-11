package com.example.digitalcash.audio

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.digitalcash.R
import com.example.digitalcash.database.AppDatabase
import com.example.digitalcash.database.LedgerEntry
import com.example.digitalcash.nfc.ReceiveStatusActivity
import com.example.digitalcash.sync.SyncScheduler
import com.example.digitalcash.security.TransactionSigner
import com.example.digitalcash.wallet.WalletIdentityManager
import com.google.gson.Gson
import kotlinx.coroutines.launch

class ReceiveAudioActivity : AppCompatActivity() {

    private lateinit var walletManager: WalletIdentityManager
    private lateinit var database: AppDatabase
    private lateinit var audioManager: ChirpAudioManager
    private lateinit var signer: TransactionSigner

    private lateinit var tvStatus: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var btnStartListening: Button
    private lateinit var btnStopListening: Button

    private val gson = Gson()
    private var isListening = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_audio_receive)

        walletManager = WalletIdentityManager(this)
        signer = TransactionSigner(walletManager)
        database = AppDatabase.getInstance(this)
        audioManager = ChirpAudioManager(this)

        tvStatus = findViewById(R.id.tvStatus)
        progressBar = findViewById(R.id.progressBar)
        btnStartListening = findViewById(R.id.btnStartListening)
        btnStopListening = findViewById(R.id.btnStopListening)

        btnStartListening.setOnClickListener {
            if (isListening) return@setOnClickListener

            isListening = true
            tvStatus.text = "Listening for audio… 🔊"
            progressBar.visibility = ProgressBar.VISIBLE
            btnStartListening.isEnabled = false

            startListening()
        }

        btnStopListening.setOnClickListener {
            resetState("Stopped listening")
        }
    }

    private fun startListening() {
        audioManager.receiveData { receivedData ->
            lifecycleScope.launch {
                try {
                    tvStatus.text = "Processing received data…"

                    val signedTx = gson.fromJson(
                        receivedData,
                        TransactionSigner.SignedTransaction::class.java
                    )

                    if (!signer.verifyTransaction(signedTx)) {
                        resetState("Invalid transaction ❌")
                        Toast.makeText(
                            this@ReceiveAudioActivity,
                            "Invalid transaction signature",
                            Toast.LENGTH_LONG
                        ).show()
                        return@launch
                    }

                    val tx = signedTx.transaction

                    val entry = LedgerEntry(
                        txId = tx.txId,
                        fromWallet = tx.from,
                        toWallet = walletManager.getWalletId(),
                        amount = tx.amount,
                        signature = signedTx.signature,
                        status = "PENDING",
                        timestamp = tx.timestamp,
                        receivedAt = System.currentTimeMillis()
                    )

                    database.ledgerDao().insert(entry)

                    // Schedule auto-sync when internet comes
                    SyncScheduler(this@ReceiveAudioActivity)
                        .scheduleSyncWhenOnline()

                    // Navigate to status screen
                    val intent =
                        Intent(
                            this@ReceiveAudioActivity,
                            ReceiveStatusActivity::class.java
                        ).apply {
                            putExtra("AMOUNT", entry.amount)
                            putExtra("FROM_WALLET", entry.fromWallet)
                            putExtra("TX_ID", entry.txId)
                        }

                    startActivity(intent)
                    finish()

                } catch (e: Exception) {
                    e.printStackTrace()
                    resetState("Failed to receive ❌")
                }
            }
        }
    }

    private fun resetState(message: String) {
        try {
            audioManager.stop()
        } catch (_: Exception) {
        }

        isListening = false
        progressBar.visibility = ProgressBar.GONE
        btnStartListening.isEnabled = true
        tvStatus.text = message
    }

    override fun onDestroy() {
        resetState("Stopped")
        super.onDestroy()
    }
}
