package com.example.digitalcash.wallet

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import java.security.KeyPairGenerator
import java.security.KeyPair
import java.security.PrivateKey
import java.security.PublicKey
import android.util.Base64
import java.security.Signature

class WalletIdentityManager(context: Context) {

    private val keyStore: KeyStore
    private val sharedPrefs: SharedPreferences
    private val alias = "digital_cash_wallet_key"

    init {
        keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        sharedPrefs = context.getSharedPreferences("wallet_prefs", Context.MODE_PRIVATE)

        if (!keyStore.containsAlias(alias)) {
            generateKeyPair()
        }
    }

    private fun generateKeyPair() {
        val keyPairGenerator = KeyPairGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_RSA,
            "AndroidKeyStore"
        )

        val keyGenParameterSpec = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
        )
            .setDigests(KeyProperties.DIGEST_SHA256)
            .setSignaturePaddings(KeyProperties.SIGNATURE_PADDING_RSA_PKCS1)
            .setKeySize(2048)
            .build()

        keyPairGenerator.initialize(keyGenParameterSpec)
        keyPairGenerator.generateKeyPair()

        getWalletId()
    }

    fun getPublicKey(): PublicKey {
        val entry = keyStore.getEntry(alias, null) as KeyStore.PrivateKeyEntry
        return entry.certificate.publicKey
    }

    fun getPrivateKey(): PrivateKey {
        val entry = keyStore.getEntry(alias, null) as KeyStore.PrivateKeyEntry
        return entry.privateKey
    }

    fun getWalletId(): String {
        val storedWalletId = sharedPrefs.getString("wallet_id", null)
        if (storedWalletId != null) {
            return storedWalletId
        }

        val publicKey = getPublicKey()
        val publicKeyBytes = publicKey.encoded

        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(publicKeyBytes)

        val walletId = Base64.encodeToString(hashBytes, Base64.NO_WRAP)
            .replace("/", "_")
            .replace("+", "-")
            .substring(0, 32)

        sharedPrefs.edit()
            .putString("wallet_id", walletId)
            .apply()

        return walletId
    }

    fun signData(data: ByteArray): ByteArray {
        val signature = Signature.getInstance("SHA256withRSA")
        signature.initSign(getPrivateKey())
        signature.update(data)
        return signature.sign()
    }

    fun verifySignature(data: ByteArray, signatureBytes: ByteArray, publicKey: PublicKey): Boolean {
        val signature = Signature.getInstance("SHA256withRSA")
        signature.initVerify(publicKey)
        signature.update(data)
        return signature.verify(signatureBytes)
    }
}