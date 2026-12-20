# LManager

LManager is an Android-first, offline-capable license issuer for managing multiple applications from one phone.

## Project status

Initial project scaffold. The Android app uses Jetpack Compose, Room, and Android Keystore. Each managed application receives an independent ECDSA P-256 signing key pair. Private keys remain non-exportable in Android Keystore; public keys can be exported for client-side license verification.

## Security model

- One signing identity per managed application.
- ECDSA P-256 with SHA-256 signatures.
- Private keys are generated and retained by Android Keystore.
- Signed license files can be shared offline.
- The corresponding public key is exported for embedding in the target application.
- Losing or uninstalling the app/device can make the corresponding private key unavailable. Plan key rotation and preserve the public key in your client releases.

## Build

Open the project in Android Studio, or run the GitHub Actions workflow to build the debug APK.

Minimum Android version: API 26 (Android 8.0).
