package com.example.digitalcash.model

import com.google.gson.Gson
import java.util.*
import java.security.MessageDigest
data class Transaction(
    val txId: String = UUID.randomUUID().toString(),
    val from: String,
    val to: String,
    val amount: Long,
    val timestamp: Long = System.currentTimeMillis(),
    val nonce: Long = System.currentTimeMillis()
) {

    companion object {
        private val gson = Gson()

        fun fromJson(json: String): Transaction {
            return gson.fromJson(json, Transaction::class.java)
        }
    }

    fun toJson(): String {
        return gson.toJson(this)
    }

    fun toCanonicalString(): String {
        return "txId=$txId|from=$from|to=$to|amount=$amount|timestamp=$timestamp|nonce=$nonce"
    }

    fun hash(): ByteArray {
        val canonical = toCanonicalString()
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest(canonical.toByteArray(Charsets.UTF_8))
    }
}