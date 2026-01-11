package com.example.digitalcash.audio

import android.content.Context
import android.util.Log
import kotlinx.coroutines.*

/**
 * DEMO Audio Bridge (Simulation)
 *
 * Acts like:
 * Sender phone emits sound →
 * Receiver phone hears sound →
 * Data is transferred
 *
 * In reality, this simulates the channel safely for demo.
 */
class ChirpAudioManager(private val context: Context) {

    companion object {
        // Shared simulated audio channel (process-wide)
        @Volatile
        private var lastTransmittedData: String? = null
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Simulate sending audio data
     */
    fun transmitData(
        data: String,
        onComplete: () -> Unit = {}
    ) {
        scope.launch {
            try {
                Log.d("ChirpAudio", "🔊 Transmitting audio data (simulated)")

                // Simulate speaker output delay
                delay(1500)

                // Write to shared channel
                lastTransmittedData = data

                withContext(Dispatchers.Main) {
                    onComplete()
                }

            } catch (e: Exception) {
                Log.e("ChirpAudio", "Transmit failed", e)
            }
        }
    }

    /**
     * Simulate receiving audio data
     * Guaranteed to NOT crash
     */
    fun receiveData(
        onDataReceived: (String) -> Unit
    ) {
        scope.launch {
            Log.d("ChirpAudio", "🎧 Listening for audio (simulated)")

            var attempts = 0

            while (attempts < 20) { // ~10 seconds max
                delay(500)

                val data = lastTransmittedData
                if (!data.isNullOrEmpty()) {

                    // Consume once
                    lastTransmittedData = null

                    withContext(Dispatchers.Main) {
                        onDataReceived(data)
                    }
                    return@launch
                }

                attempts++
            }

            Log.d("ChirpAudio", "⚠️ No audio data received")
        }
    }

    /**
     * Stops audio operations safely
     */
    fun stop() {
        try {
            scope.cancel()
        } catch (_: Exception) {
        }
    }
}
