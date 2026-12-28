# LManager

**LManager** is an Android-first, offline-capable license issuer for managing multiple applications from one phone.

## Features

- Register multiple products/apps in one local catalog.
- Generate an independent ECDSA P-256 signing identity for every registered app.
- Maintain one long-lived ECDSA P-256 root authority that certifies application signing identities.
- Issue device-bound, time-limited or perpetual **LMANAGER-LICENSE v2** files.
- Include the issuer public key, root public key and root-signed issuer certificate in each v2 license.
- Keep a local issue history in Room.
- Copy license JSON or share license files directly from Android.
- Export the root public key PEM for pinning in future client applications.
- Create, verify and restore password-encrypted identity backups.

## Security model

- Each registered product has its own ECDSA P-256 license-signing key.
- The root authority signs a certificate binding the product ID, Android Package ID, issuer Key ID and issuer public key.
- Key IDs are SHA-256 fingerprints of the SPKI public-key bytes, encoded as Base64URL with a `sha256-` prefix.
- Applications must pin the root public key in their own code. They must not trust an arbitrary root key merely because it is present in a license.
- The root private key and per-product private keys are stored encrypted locally with AES-256-GCM using a wrapping key protected by Android Keystore.
- License files contain public keys and signatures only; they never contain private keys.
- A local master password gates the LManager interface. It is an additional access-control layer, not a replacement for Android device security.

## Identity and root recovery

La primera raíz se inicializa explícitamente con **Crear / exportar clave raíz pública**. La emisión y los respaldos completos se detienen si la raíz no está disponible; no la regeneran silenciosamente. Después de reinstalar, restaura el respaldo completo v2 antes de emitir nuevas licencias.

1. Use **Clave raíz pública** to export the root PEM for pinning in client applications.
2. Create **Respaldo completo** with a separate strong password (at least 12 characters) and save the resulting `.lmbak` outside the phone.
3. Restore that full backup after reinstalling LManager or changing devices. It restores the root authority and all product signing identities.
4. Keep at least two copies of the full backup and store the password separately.

Individual profile backups remain available for recovering one product key, but they do not contain the root authority. They are not a substitute for a full backup when preserving the trust root.

See [docs/FORMATO_RESPALDO.md](docs/FORMATO_RESPALDO.md) for backup formats and [docs/FORMATO_LICENCIA.md](docs/FORMATO_LICENCIA.md) for the v2 license contract, compatibility, and client verification requirements.

## Compatibility

- Newly issued licenses use v2.
- Older v1 licenses remain documented. They do not contain their public key or a root-signed issuer certificate.
- Full backup v2 includes the root authority. Existing full backup v1 files remain restorable, but do not contain a root authority.

## Build

The GitHub Actions workflow currently supports a manual signed release build. It requires the repository signing secrets documented in `manual_contexto_LManagerApp.md`. The project uses Android Gradle Plugin 8.7.3, Gradle 8.9 and JDK 17.

## Android client integration

Use the [offline license clock](android-license-sdk/README.md) in every Android client. Updating the issuer alone does not update installed clients. The v2 format and signing keys remain compatible.

Para integrar LManager en una nueva aplicación, consulta el [prompt maestro de integración de licencias](docs/PROMPT_MAESTRO_INTEGRACION_LICENCIAS.md).
