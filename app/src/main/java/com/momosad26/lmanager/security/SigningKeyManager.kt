package com.momosad26.lmanager.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PublicKey
import java.security.SecureRandom
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import org.json.JSONObject

/**
 * Keeps exportable ECDSA identities encrypted at rest.
 * The local AES wrapping key lives in Android Keystore and is not exported.
 * Portable .lmbak files use an independent password-derived encryption key.
 */
class SigningKeyManager(context: Context) {
    private val appContext = context.applicationContext
    private val identityDirectory = File(appContext.noBackupFilesDir, "signing-identities")

    fun createSigningKey(alias: String): PublicKey {
        validateAlias(alias)
        check(!identityFile(alias).exists()) { "Ya existe una identidad con ese identificador." }
        val keyPair = generateKeyPair()
        persistIdentity(alias, keyPair)
        runCatching {
            val store = keyStore()
            if (store.containsAlias(alias)) store.deleteEntry(alias)
        }
        return keyPair.getPublic()
    }

    fun getPublicKey(alias: String): PublicKey = loadOrMigrateLegacyIdentity(alias).getPublic()

    fun getPublicKeyEncoded(alias: String): ByteArray =
        loadOrMigrateLegacyIdentity(alias).getPublic().encoded.clone()

    fun exportPrivateKeyPkcs8(alias: String): ByteArray =
        loadOrMigrateLegacyIdentity(alias).getPrivate().encoded
            ?: throw IllegalStateException("No se pudo exportar la clave privada.")

    fun hasLocalIdentity(alias: String): Boolean =
        runCatching { identityFile(alias).isFile }.getOrDefault(false)

    fun importSigningKey(alias: String, privateKeyPkcs8: ByteArray, publicKeySpki: ByteArray) {
        validateAlias(alias)
        val keyPair = decodeAndVerifyKeyPair(privateKeyPkcs8, publicKeySpki)
        persistIdentity(alias, keyPair)
        runCatching {
            val store = keyStore()
            if (store.containsAlias(alias)) store.deleteEntry(alias)
        }
    }

    fun sign(alias: String, message: ByteArray): ByteArray {
        val privateKey = loadOrMigrateLegacyIdentity(alias).getPrivate()
        return Signature.getInstance(SIGNATURE_ALGORITHM).run {
            initSign(privateKey)
            update(message)
            sign()
        }
    }

    fun exportPublicKeyPem(alias: String): String {
        val encoded = getPublicKeyEncoded(alias)
        val base64 = Base64.encodeToString(encoded, Base64.DEFAULT).trim()
        return "-----BEGIN PUBLIC KEY-----\n$base64\n-----END PUBLIC KEY-----"
    }

    private fun loadOrMigrateLegacyIdentity(alias: String): KeyPair {
        validateAlias(alias)
        val file = identityFile(alias)
        if (file.isFile) return readIdentity(alias)

        // Existing beta identities were generated as non-exportable Android Keystore
        // EC keys. The beta migration replaces them because they cannot be backed up.
        val store = keyStore()
        check(store.containsAlias(alias)) {
            "No se encontró la identidad de firma. Restaura un respaldo .lmbak para recuperarla."
        }
        val replacement = generateKeyPair()
        persistIdentity(alias, replacement)
        runCatching { store.deleteEntry(alias) }
        return replacement
    }

    private fun generateKeyPair(): KeyPair {
        val generator = KeyPairGenerator.getInstance("EC")
        generator.initialize(ECGenParameterSpec(EC_CURVE), SecureRandom())
        return generator.generateKeyPair()
    }

    private fun decodeAndVerifyKeyPair(privateBytes: ByteArray, publicBytes: ByteArray): KeyPair {
        val factory = KeyFactory.getInstance("EC")
        val privateKey = factory.generatePrivate(PKCS8EncodedKeySpec(privateBytes))
        val publicKey = factory.generatePublic(X509EncodedKeySpec(publicBytes))
        val challenge = "LManager identity pair validation v1".toByteArray(StandardCharsets.UTF_8)
        val signature = Signature.getInstance(SIGNATURE_ALGORITHM).run {
            initSign(privateKey)
            update(challenge)
            sign()
        }
        val matches = Signature.getInstance(SIGNATURE_ALGORITHM).run {
            initVerify(publicKey)
            update(challenge)
            verify(signature)
        }
        check(matches) { "La clave privada no corresponde a la clave pública del respaldo." }
        return KeyPair(publicKey, privateKey)
    }

    private fun persistIdentity(alias: String, keyPair: KeyPair) {
        val privateBytes = keyPair.getPrivate().encoded
            ?: throw IllegalStateException("La clave privada no se puede exportar.")
        val payload = JSONObject()
            .put("version", LOCAL_FILE_VERSION)
            .put("privateKeyPkcs8", Base64.encodeToString(privateBytes, Base64.NO_WRAP))
            .put("publicKeySpki", Base64.encodeToString(keyPair.getPublic().encoded, Base64.NO_WRAP))
            .toString()
            .toByteArray(StandardCharsets.UTF_8)

        val cipher = Cipher.getInstance(LOCAL_CIPHER)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateVaultKey())
        cipher.updateAAD(localAad(alias))
        val encrypted = cipher.doFinal(payload)
        val envelope = JSONObject()
            .put("version", LOCAL_FILE_VERSION)
            .put("nonce", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .put("ciphertext", Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .toString()

        identityDirectory.mkdirs()
        val target = identityFile(alias)
        val temporary = File(identityDirectory, target.name + ".tmp")
        FileOutputStream(temporary).use { stream ->
            stream.write(envelope.toByteArray(StandardCharsets.UTF_8))
            stream.fd.sync()
        }
        if (target.exists() && !target.delete()) {
            temporary.delete()
            throw IllegalStateException("No se pudo reemplazar el archivo de identidad local.")
        }
        if (!temporary.renameTo(target)) {
            temporary.delete()
            throw IllegalStateException("No se pudo guardar la identidad de firma.")
        }
    }

    private fun readIdentity(alias: String): KeyPair {
        val envelope = JSONObject(identityFile(alias).readText(StandardCharsets.UTF_8))
        require(envelope.getInt("version") == LOCAL_FILE_VERSION) {
            "La identidad local usa una versión no compatible."
        }
        val nonce = Base64.decode(envelope.getString("nonce"), Base64.DEFAULT)
        val encrypted = Base64.decode(envelope.getString("ciphertext"), Base64.DEFAULT)
        val cipher = Cipher.getInstance(LOCAL_CIPHER)
        cipher.init(
            Cipher.DECRYPT_MODE,
            getExistingVaultKey(),
            GCMParameterSpec(GCM_TAG_BITS, nonce)
        )
        cipher.updateAAD(localAad(alias))
        val plaintext = cipher.doFinal(encrypted)
        val payload = JSONObject(String(plaintext, StandardCharsets.UTF_8))
        require(payload.getInt("version") == LOCAL_FILE_VERSION)
        val privateBytes = Base64.decode(payload.getString("privateKeyPkcs8"), Base64.DEFAULT)
        val publicBytes = Base64.decode(payload.getString("publicKeySpki"), Base64.DEFAULT)
        return decodeAndVerifyKeyPair(privateBytes, publicBytes)
    }

    private fun identityFile(alias: String): File {
        validateAlias(alias)
        return File(identityDirectory, "$alias.enc")
    }

    private fun localAad(alias: String): ByteArray =
        "$LOCAL_AAD_PREFIX|$alias".toByteArray(StandardCharsets.UTF_8)

    private fun getOrCreateVaultKey(): SecretKey {
        val store = keyStore()
        if (store.containsAlias(VAULT_KEY_ALIAS)) {
            return store.getKey(VAULT_KEY_ALIAS, null) as? SecretKey
                ?: throw IllegalStateException("No se pudo abrir la clave de cifrado local.")
        }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                VAULT_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setKeySize(256)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private fun getExistingVaultKey(): SecretKey {
        val store = keyStore()
        check(store.containsAlias(VAULT_KEY_ALIAS)) {
            "La clave de cifrado local ya no está disponible. Restaura un respaldo .lmbak."
        }
        return store.getKey(VAULT_KEY_ALIAS, null) as? SecretKey
            ?: throw IllegalStateException(
                "La clave de cifrado local no está disponible. Restaura un respaldo .lmbak."
            )
    }

    private fun keyStore(): KeyStore =
        KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }

    private fun validateAlias(alias: String) {
        require(alias.matches(Regex("^lmanager_sign_[A-Za-z0-9_-]{8,80}$"))) {
            "El identificador de la identidad no es válido."
        }
    }

    companion object {
        const val SIGNATURE_ALGORITHM = "SHA256withECDSA"
        const val ALGORITHM_LABEL = "ECDSA-P256-SHA256-DER"
        const val EC_CURVE = "secp256r1"
        private const val ANDROID_KEY_STORE = "AndroidKeyStore"
        private const val VAULT_KEY_ALIAS = "lmanager_local_identity_vault_v1"
        private const val LOCAL_FILE_VERSION = 1
        private const val LOCAL_CIPHER = "AES/GCM/NoPadding"
        private const val LOCAL_AAD_PREFIX = "LMANAGER-LOCAL-IDENTITY-V1"
        private const val GCM_TAG_BITS = 128
    }
}
