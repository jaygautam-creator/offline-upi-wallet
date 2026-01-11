package com.example.digitalcash.nfc

import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.digitalcash.R
import com.example.digitalcash.database.AppDatabase
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PaymentStatusActivity : AppCompatActivity() {

    private lateinit var database: AppDatabase
    private lateinit var statusTextView: TextView

    private var txId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_payment_status)

        database = AppDatabase.getInstance(this)
        statusTextView = findViewById(R.id.tvStatus)

        txId = intent.getStringExtra("txId") ?: ""
        val amount = intent.getLongExtra("amount", 0L)
        val toWallet = intent.getStringExtra("toWallet") ?: ""

        if (txId.isEmpty()) {
            statusTextView.text = "Invalid transaction ❌"
            return
        }

        statusTextView.text = formatPending(amount, toWallet)

        startStatusCheck(amount, toWallet)
    }

    private fun startStatusCheck(amount: Long, toWallet: String) {
        lifecycleScope.launch {
            var checks = 0
            val maxChecks = 60 // ~5 minutes

            while (isActive && checks < maxChecks) {

                // 🔁 Check immediately first, then wait
                val transaction = database.ledgerDao().getTransaction(txId)

                if (transaction != null && transaction.status == "CONFIRMED") {

                    statusTextView.text =
                        formatConfirmed(transaction.amount, transaction.toWallet)

                    Toast.makeText(
                        this@PaymentStatusActivity,
                        "Payment confirmed successfully",
                        Toast.LENGTH_LONG
                    ).show()

                    return@launch
                }

                delay(5000)
                checks++
            }

            statusTextView.append(
                "\n\n⏳ Still waiting for confirmation.\nPlease check internet connection."
            )
        }
    }

    private fun formatPending(amount: Long, toWallet: String): String {
        return """
            💸 Payment Sent
            
            Amount: ₹$amount
            To: ${toWallet.take(6)}••••${toWallet.takeLast(4)}
            
            Status: PENDING ⏳
        """.trimIndent()
    }

    private fun formatConfirmed(amount: Long, toWallet: String): String {
        return """
            ✅ Payment Successful
            
            Amount: ₹$amount
            To: ${toWallet.take(6)}••••${toWallet.takeLast(4)}
            
            Status: CONFIRMED
        """.trimIndent()
    }
}
