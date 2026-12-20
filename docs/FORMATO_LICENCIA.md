# LManager License Format v1

LManager emits a JSON document with the .lic extension. This is a custom versioned format, not JWT or JWS.

## Cryptography

- Curve: NIST P-256 / secp256r1.
- Signature: SHA256withECDSA.
- Signature encoding: DER, encoded as Base64URL without padding.
- Public key: PEM SubjectPublicKeyInfo.
- Signed message: the exact UTF-8 bytes of the Base64URL text in the payload field.

## Envelope

    {
      "format": "LMANAGER-LICENSE",
      "version": 1,
      "algorithm": "ECDSA-P256-SHA256-DER",
      "keyId": "application-profile-id",
      "payload": "BASE64URL_OF_JSON",
      "signature": "BASE64URL_OF_DER_SIGNATURE"
    }

The decoded payload contains licenseId, productId, productName, packageId, customerName, deviceCode, issuedAt, expiresAt, licenseType and durationDays. Dates are Unix epoch seconds in UTC. For perpetual licenses, expiresAt and durationDays are JSON null.

## Kotlin verification example

The client must embed the PEM public key that belongs to its product. Export it from the matching app profile in LManager.

    import android.util.Base64
    import org.json.JSONObject
    import java.security.KeyFactory
    import java.security.Signature
    import java.security.spec.X509EncodedKeySpec

    fun verifyLManagerLicense(
        licenseJson: String,
        publicKeyPem: String,
        expectedPackageId: String,
        expectedDeviceCode: String,
        nowEpochSeconds: Long = System.currentTimeMillis() / 1000L
    ): Boolean {
        return runCatching {
            val envelope = JSONObject(licenseJson)
            require(envelope.getString("format") == "LMANAGER-LICENSE")
            require(envelope.getInt("version") == 1)
            require(envelope.getString("algorithm") == "ECDSA-P256-SHA256-DER")

            val payloadBase64 = envelope.getString("payload")
            val signatureBytes = Base64.decode(
                envelope.getString("signature"),
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
            )
            val payloadBytes = Base64.decode(
                payloadBase64,
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
            )

            val pemBody = publicKeyPem
                .replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replace("\\s".toRegex(), "")
            val publicKeyBytes = Base64.decode(pemBody, Base64.DEFAULT)
            val publicKey = KeyFactory.getInstance("EC")
                .generatePublic(X509EncodedKeySpec(publicKeyBytes))

            val verifier = Signature.getInstance("SHA256withECDSA")
            verifier.initVerify(publicKey)
            verifier.update(payloadBase64.toByteArray(Charsets.UTF_8))
            require(verifier.verify(signatureBytes))

            val payload = JSONObject(String(payloadBytes, Charsets.UTF_8))
            require(payload.getString("packageId") == expectedPackageId)
            require(payload.getString("deviceCode") == expectedDeviceCode)

            val expiry = payload.opt("expiresAt")
            expiry == JSONObject.NULL || nowEpochSeconds <= payload.getLong("expiresAt")
        }.getOrDefault(false)
    }

This example is a starting integration point. A production client must also pin the expected keyId, handle malformed or missing licenses explicitly, and apply its own clock-tampering policy. An offline app cannot guarantee an accurate current time if the device clock is controlled by the user.

## Compatibility warning

Do not mix this format with Ed25519/JWS or another experimental license structure. The algorithm, payload serialization and signature encoding are part of the verification contract. A format change requires a new version.


## Beta signing-key migration

The current beta stores recoverable ECDSA P-256 signing identities encrypted locally and supports password-encrypted `.lmbak` backups. Earlier beta builds generated non-exportable keys directly inside Android Keystore. Those old private keys cannot be exported.

On first use of an old profile after the recovery update, LManager replaces its old key with a new ECDSA P-256 identity. This is intentionally incompatible: any license previously signed by the old identity will fail verification against the new public key. After migration, export the profile's new PEM public key and update/pin it in the corresponding client application before testing new licenses.

The `.lic` envelope, payload fields, keyId and signature algorithm remain v1; only the profile's key pair changes during this beta migration. See [FORMATO_RESPALDO.md](FORMATO_RESPALDO.md) for the portable backup contract.
