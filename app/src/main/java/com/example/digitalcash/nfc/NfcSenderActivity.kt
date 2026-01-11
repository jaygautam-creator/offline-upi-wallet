package com.example.digitalcash.nfc

import android.graphics.Bitmap
import android.os.Bundle
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.digitalcash.R
import com.example.digitalcash.security.TransactionSigner
import com.example.digitalcash.wallet.WalletIdentityManager
import com.google.gson.Gson
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix

class NfcSenderActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_nfc_sender)

        val walletManager = WalletIdentityManager(this)
        val signer = TransactionSigner(walletManager)
        val gson = Gson()

        val signedTx = signer.createAndSignTransaction(
            toWalletId = "receiver_wallet",
            amount = 100
        )

        val json = gson.toJson(signedTx)

        val qrBitmap = generateQr(json)
        findViewById<ImageView>(R.id.qrImageView).setImageBitmap(qrBitmap)

        Toast.makeText(
            this,
            "Show this QR to receiver (offline)",
            Toast.LENGTH_LONG
        ).show()
    }

    private fun generateQr(text: String): Bitmap {
        val bitMatrix: BitMatrix = MultiFormatWriter().encode(
            text,
            BarcodeFormat.QR_CODE,
            600,
            600
        )

        val bitmap = Bitmap.createBitmap(600, 600, Bitmap.Config.RGB_565)
        for (x in 0 until 600) {
            for (y in 0 until 600) {
                bitmap.setPixel(
                    x,
                    y,
                    if (bitMatrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
                )
            }
        }
        return bitmap
    }
}
