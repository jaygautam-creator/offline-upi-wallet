package com.example.digitalcash.nfc

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.digitalcash.R
import com.example.digitalcash.database.AppDatabase
import com.example.digitalcash.database.LedgerEntry
import com.example.digitalcash.security.TransactionSigner
import com.example.digitalcash.wallet.WalletIdentityManager
import com.example.digitalcash.wallet.WalletBalanceManager
import com.journeyapps.barcodescanner.BarcodeCallback
import com.journeyapps.barcodescanner.BarcodeResult
import com.journeyapps.barcodescanner.DecoratedBarcodeView
import kotlinx.coroutines.launch

class SendPaymentActivity : AppCompatActivity() {

    private lateinit var scanner: DecoratedBarcodeView
    private lateinit var walletManager: WalletIdentityManager
    private lateinit var signer: TransactionSigner
    private lateinit var database: AppDatabase
    private lateinit var balanceManager: WalletBalanceManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_send_payment)

        walletManager = WalletIdentityManager(this)
        signer = TransactionSigner(walletManager)
        database = AppDatabase.getInstance(this)

        scanner = findViewById(R.id.barcodeScanner)

        scanner.decodeContinuous(object : BarcodeCallback {
            override fun barcodeResult(result: BarcodeResult) {
                scanner.pause()
                handleScannedData(result.text)
            }
        })
        balanceManager = WalletBalanceManager(this)
    }

    private fun handleScannedData(data: String) {
        // Expected format: wallet=XXXX&amount=100
        try {
            val parts = data.split("&")
            val toWallet = parts[0].substringAfter("=")
            val amount = parts[1].substringAfter("=").toLong()

            // 🔥 ADD THIS - DEBIT CHECK BEFORE SIGNING
            val success = balanceManager.debit(amount)
            if (!success) {
                Toast.makeText(
                    this,
                    "❌ Insufficient balance",
                    Toast.LENGTH_LONG
                ).show()
                finish()
                return
            }

            val signedTx = signer.createAndSignTransaction(toWallet, amount)

            lifecycleScope.launch {
                val ledgerEntry = LedgerEntry(
                    txId = signedTx.transaction.txId,
                    fromWallet = signedTx.transaction.from,
                    toWallet = signedTx.transaction.to,
                    amount = signedTx.transaction.amount,
                    signature = signedTx.signature,
                    status = "PENDING",
                    timestamp = signedTx.transaction.timestamp,
                    receivedAt = System.currentTimeMillis()
                )

                database.ledgerDao().insert(ledgerEntry)

                val intent = Intent(
                    this@SendPaymentActivity,
                    PaymentStatusActivity::class.java
                ).apply {
                    putExtra("txId", ledgerEntry.txId)
                    putExtra("amount", ledgerEntry.amount)
                    putExtra("toWallet", ledgerEntry.toWallet)
                }

                startActivity(intent)
                finish()
            }

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Invalid QR data", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        scanner.resume()
    }

    override fun onPause() {
        super.onPause()
        scanner.pause()
    }
}