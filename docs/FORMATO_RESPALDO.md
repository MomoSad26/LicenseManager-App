# LManager identity backup format v1

LManager exports one registered application's signing identity as a JSON file with the `.lmbak` extension. The backup is intended to survive app uninstall, app-data deletion and migration to another Android device.

The `.lmbak` file is independent of the local Android Keystore wrapping key. It can be restored on a fresh LManager installation using only the file and the backup password.

## Cryptography

| Field | Value |
|---|---|
| Signing key | ECDSA P-256 / secp256r1 |
| Private-key encoding | PKCS#8 DER |
| Public-key encoding | X.509 SubjectPublicKeyInfo DER |
| KDF | PBKDF2-HMAC-SHA256 |
| PBKDF2 iterations | 600,000 |
| Salt | 16 random bytes |
| Derived key | 256 bits |
| Encryption/authentication | AES-256-GCM |
| Nonce | 12 random bytes |
| Authentication tag | 128 bits |
| Binary encoding | Base64URL without padding |

The backup password must contain at least 12 characters. LManager does not store it and cannot reset or recover it. Use a unique passphrase that is not the LManager master password.

## Outer envelope

The outer JSON contains only the format/version, cryptographic parameters, salt, nonce and authenticated ciphertext:

```json
{
  "format": "LMANAGER-IDENTITY-BACKUP",
  "version": 1,
  "kdf": "PBKDF2WithHmacSHA256",
  "iterations": 600000,
  "cipher": "AES-256-GCM",
  "salt": "BASE64URL",
  "nonce": "BASE64URL",
  "ciphertext": "BASE64URL"
}
```

The fixed authenticated additional data (AAD) is the UTF-8 string:

```text
LMANAGER-IDENTITY-BACKUP|1|PBKDF2WithHmacSHA256|600000|AES-256-GCM
```

The salt and nonce are supplied to the KDF and AES-GCM respectively. Any wrong password or modified encrypted contents causes authenticated decryption to fail.

## Encrypted payload

After successful decryption, the payload is JSON with these fields:

- `profileId`: UUID of the Room application profile.
- `name`: visible app name.
- `packageId`: Android package ID.
- `keyAlias`: local alias derived from `profileId`.
- `createdAt`: profile creation time in Unix epoch seconds.
- `algorithm`: `ECDSA-P256-SHA256-DER`.
- `privateKeyPkcs8`: private key bytes, Base64URL without padding.
- `publicKeySpki`: public key bytes, Base64URL without padding.

The profile ID, application metadata and key material are all encrypted. The password is never written into the file.

## Verification and restore requirements

Before accepting a backup, LManager:

1. Checks the outer format and exact supported cryptographic parameters.
2. Authenticates and decrypts using the supplied password.
3. Validates the profile ID, package ID, alias and metadata.
4. Decodes the private/public keys using the EC KeyFactory.
5. Signs a fixed validation challenge with the private key and verifies it with the included public key.
6. When verifying for an existing profile, also compares the backup public key with the currently installed identity.

Restoration stores the recovered private/public pair in the app's private `noBackupFilesDir`, encrypted with AES-GCM. The local AES wrapping key is generated and retained in Android Keystore. It is not exported and is not included in `.lmbak`.

Restoring a profile with an ID that already exists replaces that profile's local row and signing identity. The Room history is not included in this backup format.

## User workflow

- **Create:** Applications → app card → Create backup → enter and confirm a separate password → share/save the `.lmbak` file.
- **Verify:** app card → Verify backup → choose the file → enter its password.
- **Restore:** Applications → Restore backup → choose the file → enter its password.

Store at least two copies of each `.lmbak` file outside the phone. Keep the password in a separate protected location. Verify a newly created backup before relying on it.

## Beta migration warning

Earlier beta builds generated non-exportable ECDSA keys directly in Android Keystore. Those private keys cannot be extracted or converted to this backup format. This beta update replaces an old identity with a new ECDSA P-256 pair on its first use. Licenses signed by the old pair will no longer verify against the new PEM public key; re-export the public key and update the relevant client app. Create a new `.lmbak` backup immediately after migration.

## Limitations

- The backup does not include issued-license history, master-password verifier, app settings or Android distribution-signing credentials.
- Losing the `.lmbak` file and its password means the identity cannot be recovered.
- PBKDF2 and AES-GCM protect the portable copy, but a weak password can still be guessed offline. Use a long, unique passphrase.
- The current UI limits imported backup files to 1 MiB.
- This is a beta format. A future incompatible change must increment the backup version and retain explicit version handling.


## Full backup: all registered applications

LManager also supports a single full-backup file containing all registered application profiles and their signing identities. This is a separate envelope and payload format; existing individual identity backups (`LMANAGER-IDENTITY-BACKUP` v1) remain compatible and unchanged.

### Full-backup envelope

The file uses the same `.lmbak` extension and the same cryptographic protection:

- Format: `LMANAGER-FULL-BACKUP`
- Version: `1`
- KDF: PBKDF2-HMAC-SHA256, 600,000 iterations
- Encryption/authentication: AES-256-GCM
- Random 16-byte salt and 12-byte nonce
- Minimum password length: 12 characters
- Maximum supported file size: 10 MiB
- Maximum number of profiles: 500

The authenticated additional data is:

```text
LMANAGER-FULL-BACKUP|1|PBKDF2WithHmacSHA256|600000|AES-256-GCM
```

### Encrypted payload

The payload contains a `profiles` array. Each item stores the profile UUID, display name, package ID, key alias, creation timestamp, signing algorithm, private key PKCS#8 and public key X.509/SPKI. All profile metadata and key material remain inside the AES-GCM ciphertext.

Before restoration, LManager decrypts and validates the complete list, checks unique profile IDs and metadata, and verifies every ECDSA P-256 private/public key pair. It then imports the identities and restores the profile rows. Existing rows with matching IDs are replaced; unrelated profiles already on the device are retained.

### What is and is not included

The full backup contains all registered application profiles and their signing identities. It does **not** include issued-license history, the master-password verifier, app preferences, or Android APK distribution-signing credentials. Those items remain local or require separate backup procedures.

### User workflow

- **Create full backup:** Applications → **Respaldo completo** → enter and confirm a separate password → share/save the single `.lmbak` file.
- **Restore:** Applications → **Restaurar respaldo** → select the `.lmbak` file → enter its password. LManager detects whether the file contains one identity or a full set and restores accordingly.

Keep at least two copies of the full backup outside the phone and store its password separately. Test restoration on a second device before relying on it as the only recovery copy.
