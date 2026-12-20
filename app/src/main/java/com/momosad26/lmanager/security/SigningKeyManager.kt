package com.momosad26.lmanager.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.PublicKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec

/**
 * Signing identities are generated in Android Keystore. Private key material is never exported.
 */
class SigningKeyManager {
    private fun keyStore(): KeyStore =
        KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }

    fun createSigningKey(alias: String): PublicKey {
        require(alias.isNotBlank()) { "El identificador de clave no puede estar vacío." }
        val store = keyStore()
        check(!store.containsAlias(alias)) { "Ya existe una clave con ese identificador." }

        val generator = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, ANDROID_KEY_STORE)
        val spec = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
        )
            .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
            .setDigests(KeyProperties.DIGEST_SHA256)
            .setUserAuthenticationRequired(false)
            .build()

        generator.initialize(spec)
        return generator.generateKeyPair().public
    }

    fun getPublicKey(alias: String): PublicKey {
        val certificate = keyStore().getCertificate(alias)
            ?: throw IllegalStateException("No se encontró la clave de firma de esta aplicación.")
        return certificate.publicKey
    }

    fun sign(alias: String, message: ByteArray): ByteArray {
        val privateKey = keyStore().getKey(alias, null) as? PrivateKey
            ?: throw IllegalStateException("La clave privada no está disponible en este teléfono.")
        return Signature.getInstance(SIGNATURE_ALGORITHM).run {
            initSign(privateKey)
            update(message)
            sign()
        }
    }

    fun exportPublicKeyPem(alias: String): String {
        val encoded = Base64.encodeToString(getPublicKey(alias).encoded, Base64.DEFAULT)
        return "-----BEGIN PUBLIC KEY-----\n$encoded\n-----END PUBLIC KEY-----"
    }

    companion object {
        const val SIGNATURE_ALGORITHM = "SHA256withECDSA"
        private const val ANDROID_KEY_STORE = "AndroidKeyStore"
    }
}
