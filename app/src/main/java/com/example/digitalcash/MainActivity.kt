package com.example.digitalcash

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.digitalcash.databinding.ActivityMainBinding
import com.example.digitalcash.nfc.ReceivePaymentActivity
import com.example.digitalcash.nfc.SendPaymentActivity
import com.example.digitalcash.wallet.WalletIdentityManager
import com.example.digitalcash.ledger.LedgerActivity
import com.example.digitalcash.wallet.WalletBalanceManager
import com.example.digitalcash.audio.SendAudioActivity
import com.example.digitalcash.audio.ReceiveAudioActivity

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var walletManager: WalletIdentityManager
    private lateinit var balanceManager: WalletBalanceManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        walletManager = WalletIdentityManager(this)
        balanceManager = WalletBalanceManager(this)

        setupHeader()
        setupButtons()
    }

    private fun setupHeader() {
        val walletId = walletManager.getWalletId()
        val balance = balanceManager.getBalance()

        binding.textView.text = formatHeader(walletId, balance)

        // 📋 Tap to copy wallet ID
        binding.textView.setOnClickListener {
            copyWalletId(walletId)
        }
    }

    private fun setupButtons() {

        binding.btnCreateWallet.setOnClickListener {
            val walletId = walletManager.getWalletId()
            copyWalletId(walletId)

            Toast.makeText(
                this,
                "Wallet ready. ID copied!",
                Toast.LENGTH_SHORT
            ).show()
        }

        binding.btnSendNfc.setOnClickListener {
            startActivity(Intent(this, SendPaymentActivity::class.java))
        }

        binding.btnReceiveNfc.setOnClickListener {
            startActivity(Intent(this, ReceivePaymentActivity::class.java))
        }

        binding.btnViewLedger.setOnClickListener {
            startActivity(Intent(this, LedgerActivity::class.java))
        }

        binding.btnSendAudio.setOnClickListener {
            startActivity(Intent(this, SendAudioActivity::class.java))
        }

        binding.btnReceiveAudio.setOnClickListener {
            startActivity(Intent(this, ReceiveAudioActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()

        val walletId = walletManager.getWalletId()
        val balance = balanceManager.getBalance()

        binding.textView.text = formatHeader(walletId, balance)
    }

    private fun formatHeader(walletId: String, balance: Long): String {
        return """
            💳 DigitalCash Wallet
            
            Wallet ID:
            ${walletId.take(6)}••••${walletId.takeLast(4)}
            
            Balance: ₹$balance
            
            (Tap to copy Wallet ID)
        """.trimIndent()
    }

    private fun copyWalletId(walletId: String) {
        val clipboard =
            getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager

        val clip = ClipData.newPlainText("Wallet ID", walletId)
        clipboard.setPrimaryClip(clip)

        Toast.makeText(
            this,
            "Wallet ID copied to clipboard",
            Toast.LENGTH_SHORT
        ).show()
    }
}
