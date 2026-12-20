# LManager

**LManager** is an Android-first, offline-capable license issuer for managing multiple applications from one phone.

## First version

- Register multiple products/apps in one local catalog.
- Generate an independent ECDSA P-256 signing identity for every registered app.
- Issue device-bound, time-limited or perpetual license files.
- Keep a local issue history in Room.
- Copy or share license files directly from Android.
- Export each app's public key as PEM for integration into the corresponding client app.
- Protect access to the LManager interface with a local master password.

## Security model

- Each product has its own signing key.
- Private signing keys are generated and retained in Android Keystore; they are not exported by LManager.
- Public keys are safe to distribute to the matching client application.
- License signing works offline after an app profile has been created.
- A local master password gates the app interface. It is an additional access-control layer, not a replacement for Android device security.
- **Important recovery limitation:** Android Keystore keys may become unavailable after uninstalling LManager, clearing its data, resetting the phone, or losing the device. In that case, the old signing identity cannot issue new licenses. Keep the public key with the client release and plan key rotation before changing devices.

## License contract

Version 1 uses a custom JSON .lic envelope with ECDSA P-256 / SHA-256. It is intentionally separate from the future web-panel license system. See docs/FORMATO_LICENCIA.md before implementing verification in a client app. Do not mix this format with Ed25519/JWS or earlier experimental license formats.

## Build

The GitHub Actions workflow builds a debug APK on pushes and pull requests to main. The artifact is available under Actions for 14 days. The project uses Android Gradle Plugin 8.7.3, Gradle 8.9 and JDK 17.
