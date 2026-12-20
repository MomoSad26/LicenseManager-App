package com.momosad26.lmanager.security

import android.util.Base64
import com.momosad26.lmanager.data.AppProfileEntity
import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.interfaces.ECPrivateKey
import java.security.interfaces.ECPublicKey
import java.security.AlgorithmParameters
import java.security.spec.ECGenParameterSpec
import java.security.spec.ECParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import java.util.UUID
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import org.json.JSONObject

data class BackupVerification(
    val profileName: String,
    val packageId: String,
    val keyMatchesCurrentProfile: Boolean
)

/**
 * Password-encrypted portable identity backups (.lmbak).
 *
 * Envelope: PBKDF2-HMAC-SHA256 (600,000 iterations) + AES-256-GCM.
 * Profile metadata and both encoded EC keys remain inside the authenticated ciphertext.
 */
class IdentityBackupManager(private val keyManager: SigningKeyManager) {

    fun createBackup(profile: AppProfileEntity, password: String): ByteArray {
        validatePassword(password)
        val privateKey = keyManager.exportPrivateKeyPkcs8(profile.keyAlias)
        val publicKey = keyManager.getPublicKeyEncoded(profile.keyAlias)

        val payload = JSONObject()
            .put("profileId", profile.id)
            .put("name", profile.name)
            .put("packageId", profile.packageId)
            .put("keyAlias", profile.keyAlias)
            .put("createdAt", profile.createdAt)
            .put("algorithm", SIGNING_ALGORITHM)
            .put("privateKeyPkcs8", Base64.encodeToString(privateKey, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING))
            .put("publicKeySpki", Base64.encodeToString(publicKey, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING))
            .toString()
            .toByteArray(StandardCharsets.UTF_8)

        val salt = ByteArray(SALT_BYTES).also { java.security.SecureRandom().nextBytes(it) }
        val nonce = ByteArray(NONCE_BYTES).also { java.security.SecureRandom().nextBytes(it) }
        val encryptionKey = deriveKey(password, salt)
        val cipher = Cipher.getInstance(CIPHER)
        cipher.init(Cipher.ENCRYPT_MODE, encryptionKey, GCMParameterSpec(GCM_TAG_BITS, nonce))
        cipher.updateAAD(AUTHENTICATED_HEADER)

        val ciphertext = cipher.doFinal(payload)
        return JSONObject()
            .put("format", BACKUP_FORMAT)
            .put("version", BACKUP_VERSION)
            .put("kdf", KDF)
            .put("iterations", PBKDF2_ITERATIONS)
            .put("cipher", CIPHER_LABEL)
            .put("salt", encode(salt))
            .put("nonce", encode(nonce))
            .put("ciphertext", encode(ciphertext))
            .toString(2)
            .toByteArray(StandardCharsets.UTF_8)
    }

    fun verifyBackup(
        backupBytes: ByteArray,
        password: String,
        expectedProfile: AppProfileEntity? = null
    ): BackupVerification {
        validatePassword(password)
        val decoded = decryptAndValidate(backupBytes, password)
        if (expectedProfile != null) {
            require(decoded.profile.id == expectedProfile.id) {
                "El respaldo pertenece a otra aplicación registrada."
            }
            require(decoded.profile.packageId == expectedProfile.packageId) {
                "El Package ID del respaldo no coincide con la aplicación seleccionada."
            }
        }

        val matchesCurrent = expectedProfile?.let { profile ->
            keyManager.hasLocalIdentity(profile.keyAlias) &&
                runCatching {
                    MessageDigest.isEqual(
                        keyManager.getPublicKeyEncoded(profile.keyAlias),
                        decoded.publicKey
                    )
                }.getOrDefault(false)
        } ?: false

        return BackupVerification(
            profileName = decoded.profile.name,
            packageId = decoded.profile.packageId,
            keyMatchesCurrentProfile = matchesCurrent
        )
    }

    fun restoreBackup(backupBytes: ByteArray, password: String): AppProfileEntity {
        validatePassword(password)
        val decoded = decryptAndValidate(backupBytes, password)
        keyManager.importSigningKey(
            decoded.profile.keyAlias,
            decoded.privateKey,
            decoded.publicKey
        )
        return decoded.profile
    }

    private fun decryptAndValidate(backupBytes: ByteArray, password: String): DecodedBackup {
        require(backupBytes.isNotEmpty() && backupBytes.size <= MAX_BACKUP_BYTES) {
            "El archivo de respaldo está vacío o supera el tamaño permitido."
        }
        val envelope = runCatching {
            JSONObject(String(backupBytes, StandardCharsets.UTF_8))
        }.getOrElse { throw IllegalArgumentException("El archivo no es un respaldo LManager válido.") }

        require(envelope.optString("format") == BACKUP_FORMAT) {
            "El archivo no tiene el formato de respaldo LManager."
        }
        require(envelope.optInt("version", -1) == BACKUP_VERSION) {
            "La versión del respaldo no es compatible."
        }
        require(envelope.optString("kdf") == KDF &&
            envelope.optInt("iterations", -1) == PBKDF2_ITERATIONS &&
            envelope.optString("cipher") == CIPHER_LABEL
        ) { "El respaldo utiliza parámetros criptográficos no compatibles." }

        val salt = decode(envelope.getString("salt"))
        val nonce = decode(envelope.getString("nonce"))
        val ciphertext = decode(envelope.getString("ciphertext"))
        require(salt.size == SALT_BYTES && nonce.size == NONCE_BYTES && ciphertext.size >= GCM_TAG_BYTES) {
            "El archivo de respaldo está incompleto o dañado."
        }

        val plaintext = try {
            val cipher = Cipher.getInstance(CIPHER)
            cipher.init(
                Cipher.DECRYPT_MODE,
                deriveKey(password, salt),
                GCMParameterSpec(GCM_TAG_BITS, nonce)
            )
            cipher.updateAAD(AUTHENTICATED_HEADER)
            cipher.doFinal(ciphertext)
        } catch (error: AEADBadTagException) {
            throw IllegalArgumentException("La contraseña es incorrecta o el respaldo fue modificado.")
        }

        val payload = JSONObject(String(plaintext, StandardCharsets.UTF_8))
        require(payload.optString("algorithm") == SIGNING_ALGORITHM) {
            "El algoritmo de firma del respaldo no es compatible."
        }
        val id = payload.getString("profileId")
        val name = payload.getString("name").trim()
        val packageId = payload.getString("packageId").trim()
        val alias = payload.getString("keyAlias")
        val createdAt = payload.getLong("createdAt")

        require(runCatching { UUID.fromString(id) }.isSuccess) {
            "El respaldo contiene un identificador de aplicación inválido."
        }
        require(name.isNotBlank() && name.length <= 100) {
            "El nombre de aplicación guardado en el respaldo no es válido."
        }
        require(PACKAGE_ID.matches(packageId)) {
            "El respaldo contiene un Package ID inválido."
        }
        require(alias == "lmanager_sign_${id.replace("-", "")}") {
            "El identificador de clave no corresponde a la aplicación del respaldo."
        }
        require(createdAt > 0L) { "La fecha del respaldo no es válida." }

        val privateKey = decode(payload.getString("privateKeyPkcs8"))
        val publicKey = decode(payload.getString("publicKeySpki"))
        verifyKeyPair(privateKey, publicKey)

        return DecodedBackup(
            profile = AppProfileEntity(id, name, packageId, alias, createdAt),
            privateKey = privateKey,
            publicKey = publicKey
        )
    }

    private fun verifyKeyPair(privateBytes: ByteArray, publicBytes: ByteArray) {
        val factory = KeyFactory.getInstance("EC")
        val privateKey = factory.generatePrivate(PKCS8EncodedKeySpec(privateBytes))
        val publicKey = factory.generatePublic(X509EncodedKeySpec(publicBytes))
        val privateParams = (privateKey as? ECPrivateKey)?.params
        val publicParams = (publicKey as? ECPublicKey)?.params
        require(isP256(privateParams) && isP256(publicParams)) {
            "El respaldo no contiene una identidad ECDSA P-256."
        }
        val challenge = "LManager .lmbak key-pair validation v1".toByteArray(StandardCharsets.UTF_8)
        val signed = java.security.Signature.getInstance(SigningKeyManager.SIGNATURE_ALGORITHM).run {
            initSign(privateKey)
            update(challenge)
            sign()
        }
        val valid = java.security.Signature.getInstance(SigningKeyManager.SIGNATURE_ALGORITHM).run {
            initVerify(publicKey)
            update(challenge)
            verify(signed)
        }
        require(valid) { "La clave privada no corresponde a la clave pública del respaldo." }
    }

    private fun isP256(candidate: ECParameterSpec?): Boolean {
        if (candidate == null) return false
        val expectedParameters = AlgorithmParameters.getInstance("EC").apply {
            init(ECGenParameterSpec(SigningKeyManager.EC_CURVE))
        }.getParameterSpec(ECParameterSpec::class.java)
        return candidate.curve == expectedParameters.curve &&
            candidate.generator == expectedParameters.generator &&
            candidate.order == expectedParameters.order &&
            candidate.cofactor == expectedParameters.cofactor
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_BITS)
        val bytes = try {
            SecretKeyFactory.getInstance(KDF).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
        return SecretKeySpec(bytes, "AES")
    }

    private fun validatePassword(password: String) {
        require(password.length >= MIN_PASSWORD_LENGTH) {
            "Usa una contraseña de respaldo de al menos 12 caracteres."
        }
    }

    private fun encode(bytes: ByteArray): String =
        Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

    private fun decode(value: String): ByteArray =
        Base64.decode(value, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

    private data class DecodedBackup(
        val profile: AppProfileEntity,
        val privateKey: ByteArray,
        val publicKey: ByteArray
    )

    companion object {
        const val MIN_PASSWORD_LENGTH = 12
        const val BACKUP_FILE_EXTENSION = ".lmbak"
        private const val BACKUP_FORMAT = "LMANAGER-IDENTITY-BACKUP"
        private const val BACKUP_VERSION = 1
        private const val SIGNING_ALGORITHM = "ECDSA-P256-SHA256-DER"
        private const val KDF = "PBKDF2WithHmacSHA256"
        private const val PBKDF2_ITERATIONS = 600_000
        private const val CIPHER = "AES/GCM/NoPadding"
        private const val CIPHER_LABEL = "AES-256-GCM"
        private const val SALT_BYTES = 16
        private const val NONCE_BYTES = 12
        private const val GCM_TAG_BITS = 128
        private const val GCM_TAG_BYTES = 16
        private const val KEY_BITS = 256
        private const val MAX_BACKUP_BYTES = 1_048_576
        private val AUTHENTICATED_HEADER =
            "$BACKUP_FORMAT|$BACKUP_VERSION|$KDF|$PBKDF2_ITERATIONS|$CIPHER_LABEL"
                .toByteArray(StandardCharsets.UTF_8)
        private val PACKAGE_ID = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$")
    }
}
