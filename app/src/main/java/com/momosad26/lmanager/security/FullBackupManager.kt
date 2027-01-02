package com.momosad26.lmanager.security

import android.util.Base64
import com.momosad26.lmanager.data.AppProfileEntity
import com.momosad26.lmanager.data.Client
import com.momosad26.lmanager.data.IssuedLicenseEntity
import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.Signature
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
import org.json.JSONArray
import org.json.JSONObject

/**
 * Encrypted portable backup of every app signing identity plus the long-lived trust root.
 * Version 1 backups remain restorable, but do not contain a root authority.
 */
class FullBackupManager(private val keyManager: SigningKeyManager) {

    fun createBackup(profiles: List<AppProfileEntity>, password: String, clients: List<Client>, history: List<IssuedLicenseEntity>): ByteArray {
        validatePassword(password)
        require(profiles.isNotEmpty() || clients.isNotEmpty() || history.isNotEmpty()) { "No hay datos para respaldar." }
        require(profiles.size <= MAX_PROFILES) { "Hay demasiadas aplicaciones para un solo respaldo." }
        require(profiles.map { it.id }.toSet().size == profiles.size) {
            "La lista contiene aplicaciones duplicadas."
        }

        val items = JSONArray()
        profiles.forEach { profile ->
            val privateKey = keyManager.exportPrivateKeyPkcs8(profile.keyAlias)
            val publicKey = keyManager.getPublicKeyEncoded(profile.keyAlias)
            verifyKeyPair(privateKey, publicKey)
            items.put(JSONObject()
                .put("profileId", profile.id)
                .put("name", profile.name)
                .put("packageId", profile.packageId)
                .put("keyAlias", profile.keyAlias)
                .put("createdAt", profile.createdAt)
                .put("algorithm", SIGNING_ALGORITHM)
                .put("privateKeyPkcs8", encode(privateKey))
                .put("publicKeySpki", encode(publicKey)))
        }

        val authority = RootAuthorityManager(keyManager)
        authority.requireRootIdentity()
        val rootPrivateKey = keyManager.exportPrivateKeyPkcs8(RootAuthorityManager.ROOT_KEY_ALIAS)
        val rootPublicKey = keyManager.getPublicKeyEncoded(RootAuthorityManager.ROOT_KEY_ALIAS)
        verifyKeyPair(rootPrivateKey, rootPublicKey)
        val root = JSONObject()
            .put("keyAlias", RootAuthorityManager.ROOT_KEY_ALIAS)
            .put("algorithm", SIGNING_ALGORITHM)
            .put("keyId", RootAuthorityManager.fingerprint(rootPublicKey))
            .put("privateKeyPkcs8", encode(rootPrivateKey))
            .put("publicKeySpki", encode(rootPublicKey))

        val payload = JSONObject()
            .put("profiles", items)
            .put("clients", JSONArray().apply {
                clients.forEach { put(JSONObject().put("id", it.id).put("name", it.name).put("phone", it.phone)) }
            })
            .put("history", JSONArray().apply {
                history.forEach {
                    put(JSONObject().put("licenseId", it.licenseId).put("appId", it.appId)
                        .put("customerName", it.customerName).put("deviceCode", it.deviceCode)
                        .put("issuedAt", it.issuedAt).put("expiresAt", it.expiresAt)
                        .put("isPerpetual", it.isPerpetual).put("licenseJson", it.licenseJson)
                        .put("clientId", it.clientId).put("replacedBy", it.replacedBy)
                        .put("remindedAt", it.remindedAt).put("deletedAt", it.deletedAt).put("annulledAt", it.annulledAt)
                        .put("importedAt", it.importedAt ?: JSONObject.NULL))
                }
            })
            .put("rootAuthority", root)
            .put("createdAt", System.currentTimeMillis() / 1000L)
            .toString().toByteArray(StandardCharsets.UTF_8)

        val salt = ByteArray(SALT_BYTES).also { java.security.SecureRandom().nextBytes(it) }
        val nonce = ByteArray(NONCE_BYTES).also { java.security.SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance(CIPHER)
        cipher.init(Cipher.ENCRYPT_MODE, deriveKey(password, salt), GCMParameterSpec(GCM_TAG_BITS, nonce))
        cipher.updateAAD(aadFor(VERSION))
        val ciphertext = cipher.doFinal(payload)
        return JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("kdf", KDF)
            .put("iterations", ITERATIONS)
            .put("cipher", CIPHER_LABEL)
            .put("salt", encode(salt))
            .put("nonce", encode(nonce))
            .put("ciphertext", encode(ciphertext))
            .toString(2).toByteArray(StandardCharsets.UTF_8).also {
                require(it.size <= MAX_BACKUP_BYTES) { "El respaldo supera el límite de 10 MiB." }
            }
    }

    fun restoreBackup(bytes: ByteArray, password: String): Restored {
        validatePassword(password)
        val decoded = decryptAndValidate(bytes, password)
        // Every key has already been decrypted and validated before any local change.
        decoded.rootAuthority?.let { root ->
            keyManager.importSigningKey(RootAuthorityManager.ROOT_KEY_ALIAS, root.privateKey, root.publicKey)
        }
        decoded.profiles.forEach { profile ->
            keyManager.importSigningKey(profile.profile.keyAlias, profile.privateKey, profile.publicKey)
        }
        return decoded.records
    }

    private fun decryptAndValidate(bytes: ByteArray, password: String): DecodedFullBackup {
        require(bytes.isNotEmpty() && bytes.size <= MAX_BACKUP_BYTES) {
            "El respaldo está vacío o supera el tamaño permitido."
        }
        val envelope = runCatching { JSONObject(String(bytes, StandardCharsets.UTF_8)) }
            .getOrElse { throw IllegalArgumentException("El archivo no es un respaldo completo de LManager válido.") }
        require(envelope.optString("format") == FORMAT) {
            "El formato del respaldo completo no es compatible."
        }
        val backupVersion = envelope.optInt("version", -1)
        require(backupVersion in MIN_SUPPORTED_VERSION..VERSION) {
            "La versión del respaldo completo no es compatible."
        }
        require(envelope.optString("kdf") == KDF &&
            envelope.optInt("iterations", -1) == ITERATIONS &&
            envelope.optString("cipher") == CIPHER_LABEL) {
            "El respaldo utiliza parámetros criptográficos no compatibles."
        }
        val salt = decode(envelope.getString("salt"))
        val nonce = decode(envelope.getString("nonce"))
        val ciphertext = decode(envelope.getString("ciphertext"))
        require(salt.size == SALT_BYTES && nonce.size == NONCE_BYTES && ciphertext.size >= TAG_BYTES) {
            "El archivo de respaldo está incompleto o dañado."
        }
        val plaintext = try {
            Cipher.getInstance(CIPHER).run {
                init(Cipher.DECRYPT_MODE, deriveKey(password, salt), GCMParameterSpec(GCM_TAG_BITS, nonce))
                updateAAD(aadFor(backupVersion))
                doFinal(ciphertext)
            }
        } catch (_: AEADBadTagException) {
            throw IllegalArgumentException("La contraseña es incorrecta o el respaldo fue modificado.")
        }

        val payload = JSONObject(String(plaintext, StandardCharsets.UTF_8))
        val array = payload.getJSONArray("profiles")
        require(array.length() in (if (backupVersion >= 3) 0 else 1)..MAX_PROFILES) { "El respaldo no contiene una cantidad válida de aplicaciones." }
        val result = ArrayList<DecodedProfile>(array.length())
        val ids = HashSet<String>()
        for (index in 0 until array.length()) {
            val item = array.getJSONObject(index)
            require(item.optString("algorithm") == SIGNING_ALGORITHM) { "Algoritmo de firma no compatible." }
            val id = item.getString("profileId")
            val name = item.getString("name").trim()
            val packageId = item.getString("packageId").trim()
            val alias = item.getString("keyAlias")
            val createdAt = item.getLong("createdAt")
            require(runCatching { UUID.fromString(id) }.isSuccess && ids.add(id)) {
                "El respaldo contiene identificadores duplicados o inválidos."
            }
            require(name.isNotBlank() && name.length <= 100) { "Nombre de aplicación inválido." }
            require(PACKAGE_ID.matches(packageId)) { "El respaldo contiene un Package ID inválido." }
            require(alias == "lmanager_sign_${id.replace("-", "")}") {
                "El identificador de clave no corresponde a la aplicación."
            }
            require(createdAt > 0L) { "La fecha de creación de una aplicación no es válida." }
            val privateKey = decode(item.getString("privateKeyPkcs8"))
            val publicKey = decode(item.getString("publicKeySpki"))
            verifyKeyPair(privateKey, publicKey)
            result += DecodedProfile(AppProfileEntity(id, name, packageId, alias, createdAt), privateKey, publicKey)
        }

        val rootAuthority = if (backupVersion >= 2) {
            val root = payload.getJSONObject("rootAuthority")
            require(root.getString("keyAlias") == RootAuthorityManager.ROOT_KEY_ALIAS &&
                root.optString("algorithm") == SIGNING_ALGORITHM) {
                "El respaldo contiene una autoridad raíz no compatible."
            }
            val privateKey = decode(root.getString("privateKeyPkcs8"))
            val publicKey = decode(root.getString("publicKeySpki"))
            verifyKeyPair(privateKey, publicKey)
            require(root.getString("keyId") == RootAuthorityManager.fingerprint(publicKey)) {
                "La huella de la autoridad raíz no coincide con su clave pública."
            }
            DecodedRootAuthority(privateKey, publicKey)
        } else {
            null
        }
        val clients = mutableListOf<Client>()
        val history = mutableListOf<IssuedLicenseEntity>()
        if (backupVersion >= 3) {
            val people = payload.getJSONArray("clients")
            repeat(people.length()) { index ->
                val c = people.getJSONObject(index)
                clients.add(Client(c.getString("id"), c.getString("name"), c.getString("phone")))
            }
            val clientIds = clients.map { it.id }.toSet()
            require(clientIds.size == clients.size && clients.all { it.name.isNotBlank() && it.id.isNotBlank() })
            val rows = payload.getJSONArray("history")
            repeat(rows.length()) { index ->
                val row = rows.getJSONObject(index)
                val id = row.getString("licenseId")
                require(id.matches(Regex("[a-zA-Z0-9_-]{1,128}")))
                val client = row.optString("clientId").ifBlank { null }
                require(client == null || client in clientIds)
                val json = row.getString("licenseJson")
                require(JSONObject(json).getString("format") == "LMANAGER-LICENSE")
                history.add(IssuedLicenseEntity(id, row.getString("appId"), row.getString("customerName"),
                    row.getString("deviceCode"), row.getLong("issuedAt"),
                    if (row.isNull("expiresAt")) null else row.getLong("expiresAt"),
                    row.getBoolean("isPerpetual"), json, client, row.optString("replacedBy").ifBlank { null },
                    if (row.isNull("remindedAt")) null else row.getLong("remindedAt"),
                    if (row.isNull("deletedAt")) null else row.getLong("deletedAt"),
                    if (backupVersion < 4 || row.isNull("annulledAt")) null else row.getLong("annulledAt"),
                    if (backupVersion < 5) row.getLong("issuedAt")
                        else if (row.isNull("importedAt")) null else row.getLong("importedAt")))
            }
            require(history.distinctBy { it.licenseId }.size == history.size)
        }
        return DecodedFullBackup(result, rootAuthority, Restored(result.map { it.profile }, clients, history))
    }

    private fun verifyKeyPair(privateBytes: ByteArray, publicBytes: ByteArray) {
        val factory = KeyFactory.getInstance("EC")
        val privateKey = factory.generatePrivate(PKCS8EncodedKeySpec(privateBytes))
        val publicKey = factory.generatePublic(X509EncodedKeySpec(publicBytes))
        require(isP256((privateKey as? ECPrivateKey)?.params) &&
            isP256((publicKey as? ECPublicKey)?.params)) {
            "El respaldo contiene una clave que no es ECDSA P-256."
        }
        val challenge = "LManager full backup key validation v1".toByteArray(StandardCharsets.UTF_8)
        val signature = Signature.getInstance(SigningKeyManager.SIGNATURE_ALGORITHM).run {
            initSign(privateKey); update(challenge); sign()
        }
        val valid = Signature.getInstance(SigningKeyManager.SIGNATURE_ALGORITHM).run {
            initVerify(publicKey); update(challenge); verify(signature)
        }
        require(valid) { "La clave privada no corresponde a la clave pública." }
    }

    private fun isP256(candidate: ECParameterSpec?): Boolean {
        if (candidate == null) return false
        val expected = AlgorithmParameters.getInstance("EC").apply {
            init(ECGenParameterSpec(SigningKeyManager.EC_CURVE))
        }.getParameterSpec(ECParameterSpec::class.java)
        return candidate.curve == expected.curve &&
            candidate.generator == expected.generator &&
            candidate.order == expected.order && candidate.cofactor == expected.cofactor
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_BITS)
        val raw = try { SecretKeyFactory.getInstance(KDF).generateSecret(spec).encoded }
        finally { spec.clearPassword() }
        return SecretKeySpec(raw, "AES")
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

    private fun aadFor(version: Int): ByteArray =
        "$FORMAT|$version|$KDF|$ITERATIONS|$CIPHER_LABEL".toByteArray(StandardCharsets.UTF_8)

    private data class DecodedProfile(
        val profile: AppProfileEntity,
        val privateKey: ByteArray,
        val publicKey: ByteArray
    )

    private data class DecodedRootAuthority(
        val privateKey: ByteArray,
        val publicKey: ByteArray
    )

    data class Restored(val apps: List<AppProfileEntity>, val clients: List<Client>, val history: List<IssuedLicenseEntity>)

    private data class DecodedFullBackup(
        val profiles: List<DecodedProfile>,
        val rootAuthority: DecodedRootAuthority?,
        val records: Restored
    )

    companion object {
        fun isFullBackup(bytes: ByteArray): Boolean = runCatching {
            JSONObject(String(bytes, StandardCharsets.UTF_8)).optString("format") == FORMAT
        }.getOrDefault(false)

        const val MIN_PASSWORD_LENGTH = 12
        const val BACKUP_FILE_EXTENSION = ".lmbak"
        private const val FORMAT = "LMANAGER-FULL-BACKUP"
        private const val MIN_SUPPORTED_VERSION = 1
        private const val VERSION = 5
        private const val SIGNING_ALGORITHM = "ECDSA-P256-SHA256-DER"
        private const val KDF = "PBKDF2WithHmacSHA256"
        private const val ITERATIONS = 600_000
        private const val CIPHER = "AES/GCM/NoPadding"
        private const val CIPHER_LABEL = "AES-256-GCM"
        private const val SALT_BYTES = 16
        private const val NONCE_BYTES = 12
        private const val GCM_TAG_BITS = 128
        private const val TAG_BYTES = 16
        private const val KEY_BITS = 256
        private const val MAX_PROFILES = 500
        private const val MAX_BACKUP_BYTES = 10 * 1024 * 1024
        private val PACKAGE_ID = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$")
    }
}
