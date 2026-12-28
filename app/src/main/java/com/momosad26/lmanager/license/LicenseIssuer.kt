package com.momosad26.lmanager.license

import android.util.Base64
import com.momosad26.lmanager.data.AppProfileEntity
import com.momosad26.lmanager.data.IssuedLicenseEntity
import com.momosad26.lmanager.security.RootAuthorityManager
import com.momosad26.lmanager.security.SigningKeyManager
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.util.UUID

object LicenseIssuer {
    const val FORMAT = "LMANAGER-LICENSE"
    const val FORMAT_VERSION = 2
    const val ALGORITHM = "ECDSA-P256-SHA256-DER"

    fun issue(
        profile: AppProfileEntity,
        customerName: String,
        deviceCode: String,
        durationDays: Int?,
        perpetual: Boolean,
        keyManager: SigningKeyManager,
        carryUntil: Long? = null
    ): IssuedLicenseEntity {
        require(customerName.isNotBlank()) { "Escribe el nombre del cliente." }
        require(deviceCode.isNotBlank()) { "Escribe el código del dispositivo." }
        require(perpetual || (durationDays != null && durationDays > 0)) {
            "La duración debe ser mayor que cero."
        }

        val now = System.currentTimeMillis() / 1000L
        val expiresAt = if (perpetual) null else maxOf(now, carryUntil ?: now) + requireNotNull(durationDays).toLong() * SECONDS_PER_DAY
        val licenseId = UUID.randomUUID().toString()
        val authority = RootAuthorityManager(keyManager)
        val issuerCertificate = authority.createIssuerCertificate(profile, now)

        val payloadJson = JSONObject()
            .put("licenseId", licenseId)
            .put("productId", profile.id)
            .put("productName", profile.name)
            .put("packageId", profile.packageId)
            .put("customerName", customerName.trim())
            .put("deviceCode", deviceCode.trim())
            .put("issuedAt", now)
            .put("expiresAt", expiresAt ?: JSONObject.NULL)
            .put("licenseType", if (perpetual) "PERPETUAL" else "TIME_LIMITED")
            .put("durationDays", if (perpetual) JSONObject.NULL else durationDays)
            .toString()

        // The exact Base64URL payload text is the signed message.
        val payloadBase64 = encode(payloadJson.toByteArray(StandardCharsets.UTF_8))
        val signature = keyManager.sign(
            profile.keyAlias,
            payloadBase64.toByteArray(StandardCharsets.UTF_8)
        )

        val licenseFile = JSONObject()
            .put("format", FORMAT)
            .put("version", FORMAT_VERSION)
            .put("algorithm", ALGORITHM)
            .put("keyId", issuerCertificate.issuerKeyId)
            .put("publicKey", RootAuthorityManager.encode(issuerCertificate.issuerPublicKey))
            .put("rootKeyId", issuerCertificate.rootKeyId)
            .put("rootPublicKey", RootAuthorityManager.encode(issuerCertificate.rootPublicKey))
            .put("issuerCertificate", issuerCertificate.certificate)
            .put("payload", payloadBase64)
            .put("signature", encode(signature))
            .toString(2)

        return IssuedLicenseEntity(
            licenseId = licenseId,
            appId = profile.id,
            customerName = customerName.trim(),
            deviceCode = deviceCode.trim(),
            issuedAt = now,
            expiresAt = expiresAt,
            isPerpetual = perpetual,
            licenseJson = licenseFile
        )
    }

    private fun encode(bytes: ByteArray): String =
        Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

    private const val SECONDS_PER_DAY = 86_400L
}
