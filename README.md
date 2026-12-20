# LManager

**LManager** is an Android-first, offline-capable license issuer for managing multiple applications from one phone.

## Features

- Register multiple products/apps in one local catalog.
- Generate an independent ECDSA P-256 signing identity for every registered app.
- Issue device-bound, time-limited or perpetual license files.
- Keep a local issue history in Room.
- Copy or share license files directly from Android.
- Export each app's public key as PEM for integration into the corresponding client app.
- Create, verify and restore password-encrypted `.lmbak` identity backups.
- Protect access to the LManager interface with a local master password.

## Security model

- Each product has its own ECDSA P-256 signing key.
- Private keys are software-generated so they can be included in a portable backup, but they are encrypted at rest with AES-256-GCM using a per-install AES key protected by Android Keystore.
- A portable `.lmbak` file encrypts the identity metadata, PKCS#8 private key and X.509 SubjectPublicKeyInfo public key with AES-256-GCM. Its encryption key is derived from a separate user-supplied backup password using PBKDF2-HMAC-SHA256 (600,000 iterations).
- The backup password is never stored by LManager. Losing both the local identity and the backup password/file makes the identity unrecoverable.
- Public keys are safe to distribute to the matching client application.
- License signing works offline after an app profile has been created or restored.
- A local master password gates the app interface. It is an additional access-control layer, not a replacement for Android device security.
- **Beta migration:** the previous beta used non-exportable EC keys directly in Android Keystore. Those keys cannot be exported; on first use after this update, LManager replaces them with new recoverable identities. Previously issued beta licenses signed by the old key will no longer verify. Export the new PEM public key and update each test client.

## Identity recovery workflow

1. In **Aplicaciones**, choose **Crear respaldo** for each app.
2. Create a separate strong backup passphrase (at least 12 characters) and save the generated `.lmbak` file outside the phone.
3. Use **Verificar respaldo** to check the password, file integrity, app identity and key-pair correspondence.
4. After reinstalling LManager or moving to another phone, choose **Restaurar respaldo**, select the `.lmbak` file and enter its password. The app profile and signing identity are restored.

See [docs/FORMATO_RESPALDO.md](docs/FORMATO_RESPALDO.md) for the file contract and recovery cautions.

## License contract

Version 1 uses a custom JSON `.lic` envelope with ECDSA P-256 / SHA-256. The signature format remains unchanged by this key-storage update. See [docs/FORMATO_LICENCIA.md](docs/FORMATO_LICENCIA.md) before implementing verification in a client app. Do not mix this format with Ed25519/JWS or earlier experimental license formats.

## Build

The GitHub Actions workflow is currently manual and builds a signed release APK. It requires the repository signing secrets documented in `manual_contexto_LManagerApp.md`. The project uses Android Gradle Plugin 8.7.3, Gradle 8.9 and JDK 17.
