package com.example.digitalcash.audio

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.digitalcash.R
import com.example.digitalcash.security.TransactionSigner
import com.example.digitalcash.wallet.WalletIdentityManager
import com.google.gson.Gson

class SendAudioActivity : AppCompatActivity() {

    private lateinit var walletManager: WalletIdentityManager
    private lateinit var transactionSigner: TransactionSigner
    private lateinit var audioManager: ChirpAudioManager
    private val gson = Gson()

    private lateinit var etAmount: EditText
    private lateinit var etToWallet: EditText
    private lateinit var tvStatus: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var btnGenerateAudio: Button
    private lateinit var btnStopAudio: Button

    private var isTransmitting = false
    private var toneGenerator: ToneGenerator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_audio_send)

        walletManager = WalletIdentityManager(this)
        transactionSigner = TransactionSigner(walletManager)
        audioManager = ChirpAudioManager(this)

        etAmount = findViewById(R.id.etAmount)
        etToWallet = findViewById(R.id.etToWallet)
        tvStatus = findViewById(R.id.tvStatus)
        progressBar = findViewById(R.id.progressBar)
        btnGenerateAudio = findViewById(R.id.btnGenerateAudio)
        btnStopAudio = findViewById(R.id.btnStopAudio)

        btnGenerateAudio.setOnClickListener {
            if (isTransmitting) return@setOnClickListener

            val amount = etAmount.text.toString().toLongOrNull() ?: 0L
            val toWallet = etToWallet.text.toString().trim()

            if (amount <= 0 || toWallet.isEmpty()) {
                Toast.makeText(
                    this,
                    "Enter valid amount and wallet ID",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            startTransmission(toWallet, amount)
        }

        btnStopAudio.setOnClickListener {
            stopTransmission("Transmission stopped")
        }
    }

    private fun startTransmission(toWallet: String, amount: Long) {
        try {
            isTransmitting = true
            btnGenerateAudio.isEnabled = false
            progressBar.isIndeterminate = true

            val signedTx =
                transactionSigner.createAndSignTransaction(toWallet, amount)
            val txJson = gson.toJson(signedTx)

            tvStatus.text = "Transmitting audio signal… 🔊"

            // 🔊 Audible demo beep
            playBeep()

            audioManager.transmitData(txJson) {
                runOnUiThread {
                    isTransmitting = false
                    btnGenerateAudio.isEnabled = true
                    progressBar.isIndeterminate = false

                    tvStatus.text =
                        "Audio sent ✅\nAsk receiver to tap “Start Listening”"

                    Toast.makeText(
                        this@SendAudioActivity,
                        "₹$amount sent via audio",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }

        } catch (e: Exception) {
            e.printStackTrace()
            stopTransmission("Audio transmission failed ❌")
        }
    }

    // 🔊 Audible confirmation sound (demo realism)
    private fun playBeep() {
        try {
            toneGenerator?.release()
            toneGenerator = ToneGenerator(
                AudioManager.STREAM_MUSIC,
                100
            )
            toneGenerator?.startTone(
                ToneGenerator.TONE_PROP_BEEP,
                400
            )
        } catch (_: Exception) {
        }
    }

    private fun stopTransmission(message: String) {
        try {
            audioManager.stop()
            toneGenerator?.release()
            toneGenerator = null
        } catch (_: Exception) {
        }

        isTransmitting = false
        btnGenerateAudio.isEnabled = true
        progressBar.isIndeterminate = false
        tvStatus.text = message
    }

    override fun onDestroy() {
        stopTransmission("Transmission stopped")
        super.onDestroy()
    }
}
