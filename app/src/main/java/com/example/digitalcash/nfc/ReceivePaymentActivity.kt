package com.example.digitalcash.nfc

import android.graphics.Bitmap
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.digitalcash.R
import com.example.digitalcash.database.AppDatabase
import com.example.digitalcash.database.LedgerEntry
import com.example.digitalcash.wallet.WalletIdentityManager
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix
import kotlinx.coroutines.launch

class ReceivePaymentActivity : AppCompatActivity() {

    private lateinit var walletManager: WalletIdentityManager
    private lateinit var database: AppDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_receive_payment)

        walletManager = WalletIdentityManager(this)
        database = AppDatabase.getInstance(this)

        val amountInput = findViewById<EditText>(R.id.etAmount)
        val qrImage = findViewById<ImageView>(R.id.ivQr)
        val btnGenerate = findViewById<Button>(R.id.btnGenerateQr)
        val btnConfirm = findViewById<Button>(R.id.btnConfirmReceived)

        btnConfirm.visibility = Button.GONE

        btnGenerate.setOnClickListener {
            val amount = amountInput.text.toString().toLongOrNull()
            if (amount == null || amount <= 0) {
                Toast.makeText(this, "Enter valid amount", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val payload =
                "wallet=${walletManager.getWalletId()}&amount=$amount"

            qrImage.setImageBitmap(generateQr(payload))
            btnConfirm.visibility = Button.VISIBLE
        }

        btnConfirm.setOnClickListener {
            val amount = amountInput.text.toString().toLongOrNull() ?: return@setOnClickListener

            lifecycleScope.launch {
                val entry = LedgerEntry(
                    txId = "rx_${System.currentTimeMillis()}",
                    fromWallet = "OFFLINE_SENDER",
                    toWallet = walletManager.getWalletId(),
                    amount = amount,
                    signature = "OFFLINE_QR",
                    status = "PENDING",
                    timestamp = System.currentTimeMillis(),
                    receivedAt = System.currentTimeMillis()
                )

                database.ledgerDao().insert(entry)

                Toast.makeText(
                    this@ReceivePaymentActivity,
                    "Payment received (offline)",
                    Toast.LENGTH_LONG
                ).show()

                finish()
            }
        }
    }

    // ✅ Reuse your existing QR logic (NO new utils)
    private fun generateQr(data: String): Bitmap {
        val matrix: BitMatrix =
            MultiFormatWriter().encode(data, BarcodeFormat.QR_CODE, 600, 600)

        val bmp = Bitmap.createBitmap(600, 600, Bitmap.Config.RGB_565)
        for (x in 0 until 600) {
            for (y in 0 until 600) {
                bmp.setPixel(
                    x,
                    y,
                    if (matrix[x, y]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
                )
            }
        }
        return bmp
    }
}
