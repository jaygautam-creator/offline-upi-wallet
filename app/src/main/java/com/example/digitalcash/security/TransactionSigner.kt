package com.example.digitalcash.security

import com.example.digitalcash.model.Transaction
import com.example.digitalcash.wallet.WalletIdentityManager
import android.util.Base64
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.security.KeyFactory
import java.security.MessageDigest

class TransactionSigner(private val walletManager: WalletIdentityManager) {

    data class SignedTransaction(
        val transaction: Transaction,
        val signature: String,
        val senderPublicKey: String
    )

    fun createAndSignTransaction(
        toWalletId: String,
        amount: Long
    ): SignedTransaction {

        val transaction = Transaction(
            from = walletManager.getWalletId(),
            to = toWalletId,
            amount = amount
        )

        val transactionHash = transaction.hash()
        val signatureBytes = walletManager.signData(transactionHash)
        val signature = Base64.encodeToString(signatureBytes, Base64.NO_WRAP)

        val publicKey = walletManager.getPublicKey()
        val publicKeyStr =
            Base64.encodeToString(publicKey.encoded, Base64.NO_WRAP)

        return SignedTransaction(
            transaction = transaction,
            signature = signature,
            senderPublicKey = publicKeyStr
        )
    }

    /**
     * Pure signature verification (does NOT depend on local wallet)
     */
    fun verifyTransaction(signedTransaction: SignedTransaction): Boolean {
        return try {
            val keyFactory = KeyFactory.getInstance("RSA")

            val publicKeyBytes =
                Base64.decode(signedTransaction.senderPublicKey, Base64.NO_WRAP)

            val keySpec = X509EncodedKeySpec(publicKeyBytes)
            val publicKey = keyFactory.generatePublic(keySpec)

            val signatureBytes =
                Base64.decode(signedTransaction.signature, Base64.NO_WRAP)

            val transactionHash =
                signedTransaction.transaction.hash()

            val verifier =
                Signature.getInstance("SHA256withRSA")

            verifier.initVerify(publicKey)
            verifier.update(transactionHash)

            verifier.verify(signatureBytes)

        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Verifies that sender public key actually maps to sender wallet ID
     */
    fun verifySenderOwnsWallet(signedTransaction: SignedTransaction): Boolean {
        val transaction = signedTransaction.transaction

        val publicKeyBytes =
            Base64.decode(signedTransaction.senderPublicKey, Base64.NO_WRAP)

        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(publicKeyBytes)

        val derivedWalletId =
            Base64.encodeToString(hashBytes, Base64.NO_WRAP)
                .replace("/", "_")
                .replace("+", "-")
                .substring(0, 32)

        return derivedWalletId == transaction.from
    }
}
