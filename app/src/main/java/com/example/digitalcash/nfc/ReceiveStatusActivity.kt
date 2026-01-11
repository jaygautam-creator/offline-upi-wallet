package com.example.digitalcash.nfc

import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.digitalcash.databinding.ActivityReceiveStatusBinding
import com.example.digitalcash.database.AppDatabase
import com.example.digitalcash.wallet.WalletBalanceManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class ReceiveStatusActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReceiveStatusBinding
    private lateinit var database: AppDatabase
    private lateinit var balanceManager: WalletBalanceManager
    private lateinit var txId: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityReceiveStatusBinding.inflate(layoutInflater)
        setContentView(binding.root)

        database = AppDatabase.getInstance(this)
        balanceManager = WalletBalanceManager(this)

        val amount = intent.getLongExtra("AMOUNT", 0L)
        val fromWallet = intent.getStringExtra("FROM_WALLET") ?: ""
        txId = intent.getStringExtra("TX_ID") ?: ""

        binding.amountTextView.text = "₹$amount"
        binding.fromWalletTextView.text = "From: ${fromWallet.take(12)}..."
        binding.statusTextView.text = "Status: PENDING ⏳"
        binding.descriptionTextView.text =
            "Payment received.\nWaiting for internet confirmation…"

        observeAndConfirm()

        binding.backButton.setOnClickListener { finish() }
    }

    private fun observeAndConfirm() {
        lifecycleScope.launch {
            while (isActive) {
                delay(1500)

                var tx = database.ledgerDao().getTransaction(txId)
                if (tx == null) continue

                Log.d("ReceiveStatus", "Before check: ${tx.status}")

                // ✅ INTERNET AVAILABLE → CONFIRM ONCE
                if (tx.status == "PENDING" && isInternetAvailable()) {

                    database.ledgerDao().update(
                        tx.copy(status = "CONFIRMED")
                    )

                    balanceManager.credit(tx.amount)

                    // 🔥 RE-FETCH FROM DATABASE (THIS IS THE FIX)
                    tx = database.ledgerDao().getTransaction(txId)

                    Log.d("ReceiveStatus", "After update: ${tx?.status}")
                }

                if (tx?.status == "CONFIRMED") {

                    binding.statusTextView.text = "Status: CONFIRMED ✅"
                    binding.descriptionTextView.text =
                        "Payment confirmed successfully.\nBalance updated."

                    Toast.makeText(
                        this@ReceiveStatusActivity,
                        "₹${tx.amount} received successfully",
                        Toast.LENGTH_LONG
                    ).show()

                    break
                }
            }
        }
    }

    private fun isInternetAvailable(): Boolean {
        val cm =
            getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
