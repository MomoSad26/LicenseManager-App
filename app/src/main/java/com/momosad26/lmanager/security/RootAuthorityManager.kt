package com.momosad26.lmanager.security

import android.util.Base64
import com.momosad26.lmanager.data.AppProfileEntity
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

/**
 * Long-lived trust root that certifies each application's rotating signing identity.
 *
 * Keep ROOT_KEY_ALIAS in the encrypted full backup. Client applications pin the public
 * key (never the private key). If the root is lost, clients must be deliberately migrated.
 */
class RootAuthorityManager(private val keyManager: SigningKeyManager) {

    fun ensureRootIdentity() {
        if (keyManager.hasLocalIdentity(ROOT_KEY_ALIAS)) {
            // Force a decrypt/verification now instead of discovering corruption during issuance.
            keyManager.getPublicKeyEncoded(ROOT_KEY_ALIAS)
        } else {
            keyManager.createSigningKey(ROOT_KEY_ALIAS)
        }
    }

    /**
     * Issuance and backup must never silently replace a missing trust root.
     * Initialize a first root only through the explicit public-key export action.
     */
    fun requireRootIdentity() {
        check(keyManager.hasLocalIdentity(ROOT_KEY_ALIAS)) {
            "No se encontró la autoridad raíz. Restaura el respaldo completo de LManager. Si es la primera instalación, usa «Exportar clave raíz pública» para inicializarla."
        }
        keyManager.getPublicKeyEncoded(ROOT_KEY_ALIAS)
    }

    fun rootPublicKeyEncoded(): ByteArray {
        ensureRootIdentity()
        return keyManager.getPublicKeyEncoded(ROOT_KEY_ALIAS)
    }

    fun rootKeyId(): String = fingerprint(rootPublicKeyEncoded())

    fun exportRootPublicKeyPem(): String {
        val encoded = rootPublicKeyEncoded()
        val body = Base64.encodeToString(encoded, Base64.DEFAULT).trim()
        return "-----BEGIN PUBLIC KEY-----\n$body\n-----END PUBLIC KEY-----"
    }

    fun createIssuerCertificate(profile: AppProfileEntity, issuedAt: Long): IssuerCertificate {
        requireRootIdentity()
        val issuerPublicKey = keyManager.getPublicKeyEncoded(profile.keyAlias)
        val issuerKeyId = fingerprint(issuerPublicKey)
        val rootPublicKey = keyManager.getPublicKeyEncoded(ROOT_KEY_ALIAS)
        val rootId = fingerprint(rootPublicKey)

        val certificatePayload = JSONObject()
            .put("format", CERTIFICATE_FORMAT)
            .put("version", CERTIFICATE_VERSION)
            .put("algorithm", SigningKeyManager.ALGORITHM_LABEL)
            .put("rootKeyId", rootId)
            .put("issuerKeyId", issuerKeyId)
            .put("productId", profile.id)
            .put("packageId", profile.packageId)
            .put("publicKey", encode(issuerPublicKey))
            .put("issuedAt", issuedAt)
            .toString()

        val payloadBase64 = encode(certificatePayload.toByteArray(StandardCharsets.UTF_8))
        val signature = keyManager.sign(
            ROOT_KEY_ALIAS,
            payloadBase64.toByteArray(StandardCharsets.UTF_8)
        )
        val certificate = JSONObject()
            .put("payload", payloadBase64)
            .put("signature", encode(signature))

        return IssuerCertificate(
            issuerKeyId = issuerKeyId,
            issuerPublicKey = issuerPublicKey,
            rootKeyId = rootId,
            rootPublicKey = rootPublicKey,
            certificate = certificate
        )
    }

    data class IssuerCertificate(
        val issuerKeyId: String,
        val issuerPublicKey: ByteArray,
        val rootKeyId: String,
        val rootPublicKey: ByteArray,
        val certificate: JSONObject
    )

    companion object {
        const val ROOT_KEY_ALIAS = "lmanager_sign_root_authority_v1"
        const val CERTIFICATE_FORMAT = "LMANAGER-ISSUER-CERTIFICATE"
        const val CERTIFICATE_VERSION = 1

        fun fingerprint(publicKeySpki: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(publicKeySpki)
            return "sha256-" + encode(digest)
        }

        fun encode(bytes: ByteArray): String =
            Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

        fun decode(value: String): ByteArray =
            Base64.decode(value, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }
}
