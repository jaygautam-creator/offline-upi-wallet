package com.example.digitalcash.nfc

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.digitalcash.database.AppDatabase
import com.example.digitalcash.database.LedgerEntry
import com.example.digitalcash.security.TransactionSigner
import com.example.digitalcash.wallet.WalletIdentityManager
import com.google.gson.Gson
import com.journeyapps.barcodescanner.BarcodeCallback
import com.journeyapps.barcodescanner.BarcodeResult
import com.journeyapps.barcodescanner.DecoratedBarcodeView
import kotlinx.coroutines.launch
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.digitalcash.sync.SyncScheduler

class QrReceiverActivity : AppCompatActivity() {

    private lateinit var barcodeView: DecoratedBarcodeView
    private lateinit var walletManager: WalletIdentityManager
    private lateinit var transactionSigner: TransactionSigner
    private lateinit var database: AppDatabase
    private val gson = Gson()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.CAMERA),
                100
            )
        } else {
            startScanner()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == 100 && grantResults.isNotEmpty()
            && grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            startScanner()
        } else {
            Toast.makeText(this, "Camera permission required", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun startScanner() {
        barcodeView = DecoratedBarcodeView(this)
        setContentView(barcodeView)

        walletManager = WalletIdentityManager(this)
        transactionSigner = TransactionSigner(walletManager)
        database = AppDatabase.getInstance(this)

        barcodeView.decodeContinuous(callback)
    }

    private val callback = BarcodeCallback { result: BarcodeResult ->
        barcodeView.pause()

        val transactionJson = result.text
        processReceivedTransaction(transactionJson)
    }

    // In your existing QrReceiverActivity.kt, change this part:

    private fun processReceivedTransaction(transactionJson: String) {
        lifecycleScope.launch {
            try {
                val signedTransaction = gson.fromJson(
                    transactionJson,
                    TransactionSigner.SignedTransaction::class.java
                )

                // ... existing validation code ...

                val tx = signedTransaction.transaction

                // ... existing duplicate check code ...

                val entry = LedgerEntry(
                    txId = tx.txId,
                    fromWallet = tx.from,
                    toWallet = tx.to,
                    amount = tx.amount,
                    signature = signedTransaction.signature,
                    status = "PENDING",
                    timestamp = tx.timestamp,
                    receivedAt = System.currentTimeMillis()
                )

                database.ledgerDao().insert(entry)

                // Schedule sync
                SyncScheduler(this@QrReceiverActivity)
                    .scheduleSyncWhenOnline()

                // 🔥 CHANGE: Show status screen instead of toast
                val intent = Intent(this@QrReceiverActivity, ReceiveStatusActivity::class.java).apply {
                    putExtra("AMOUNT", tx.amount)
                    putExtra("FROM_WALLET", tx.from)
                    putExtra("TX_ID", tx.txId)
                }
                startActivity(intent)
                finish()

            } catch (e: Exception) {
                e.printStackTrace()
                toast("Invalid QR")
                finish()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        barcodeView.resume()
    }

    override fun onPause() {
        super.onPause()
        barcodeView.pause()
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
    }
}