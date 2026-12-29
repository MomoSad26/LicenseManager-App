# Formato de licencia LManager

LManager emite documentos JSON con extensión `.lic`. El formato está versionado y no es JWT ni JWS.

## Criptografía común

- Curva: NIST P-256 / secp256r1.
- Firma: SHA256withECDSA.
- Firma DER codificada en Base64URL sin padding.
- Claves públicas: X.509 SubjectPublicKeyInfo (SPKI), codificadas en Base64URL sin padding.
- Tanto el certificado del emisor como la licencia firman exactamente los bytes UTF-8 del texto Base64URL de su campo `payload`.

## Formato v2 (actual)

Ejemplo de estructura:

```json
{
  "format": "LMANAGER-LICENSE",
  "version": 2,
  "algorithm": "ECDSA-P256-SHA256-DER",
  "keyId": "sha256-ISSUER_PUBLIC_KEY_FINGERPRINT",
  "publicKey": "BASE64URL_ISSUER_SPKI",
  "rootKeyId": "sha256-ROOT_PUBLIC_KEY_FINGERPRINT",
  "rootPublicKey": "BASE64URL_ROOT_SPKI",
  "issuerCertificate": {
    "payload": "BASE64URL_CERTIFICATE_JSON",
    "signature": "BASE64URL_ROOT_SIGNATURE"
  },
  "payload": "BASE64URL_LICENSE_JSON",
  "signature": "BASE64URL_ISSUER_SIGNATURE"
}
```

El `keyId` del emisor y el `rootKeyId` son huellas SHA-256 de los bytes SPKI de la clave pública correspondiente:

`sha256-` + Base64URL(SHA-256(publicKeySPKI)), sin padding.

### Certificado de la clave emisora

El campo `issuerCertificate.payload`, una vez decodificado de Base64URL, contiene JSON con:

- `format`: `LMANAGER-ISSUER-CERTIFICATE`.
- `version`: `1`.
- `algorithm`: `ECDSA-P256-SHA256-DER`.
- `rootKeyId`: huella de la autoridad raíz que firma el certificado.
- `issuerKeyId`: huella de la clave pública que firma la licencia.
- `productId`: UUID del perfil de aplicación de LManager.
- `packageId`: identificador Android del producto.
- `publicKey`: clave pública de emisión en SPKI/Base64URL.
- `issuedAt`: fecha de emisión del certificado, Unix epoch seconds.

La firma de `issuerCertificate` se verifica con la clave pública raíz incluida en `rootPublicKey`. La firma del campo superior `signature` se verifica con la clave de emisión indicada por `publicKey`.

El payload de licencia contiene `licenseId`, `productId`, `productName`, `packageId`, `customerName`, `deviceCode`, `issuedAt`, `expiresAt`, `licenseType` y `durationDays`. Las fechas son Unix epoch seconds UTC. Para licencias perpetuas, `expiresAt` y `durationDays` son JSON null.

## Cadena de confianza y validación del cliente

Una aplicación comercial debe incorporar/pinear en su código fuente la clave pública raíz obtenida desde **Clave raíz pública** en LManager. Nunca debe confiar en una raíz desconocida solo porque la licencia la incluya.

Orden de validación recomendado:

1. Validar formato, versión, algoritmo y límites de tamaño.
2. Calcular la huella de `rootPublicKey` y compararla con `rootKeyId`; compararla también con la raíz fijada en el cliente.
3. Verificar la firma del certificado del emisor con la raíz fijada.
4. Comprobar dentro del certificado `rootKeyId`, `issuerKeyId`, `productId`, `packageId` y la clave pública de emisión.
5. Calcular la huella de `publicKey` y comprobar que coincide con ambos `keyId`.
6. Verificar la firma de la licencia con la clave pública de emisión certificada.
7. Validar el producto, Package ID, código de dispositivo, fecha de emisión y vencimiento.

La clave privada raíz permanece exclusivamente en LManager y en respaldos completos cifrados. No se incluye en las licencias ni debe distribuirse a las aplicaciones cliente. Las claves privadas de emisión por aplicación tampoco se incluyen en el archivo `.lic`.

### Probador privado

El Probador de licencias usa confianza inicial TOFU (*Trust On First Use*): después de validar una primera licencia v2 completa, guarda la huella de esa raíz y rechaza licencias posteriores de otra raíz. Esto es apropiado para la herramienta privada de pruebas cuando la primera licencia se recibe directamente del emisor legítimo. No sustituye al pinning de raíz previo requerido por aplicaciones comerciales.

## Compatibilidad v1

Las licencias v1 anteriores contienen `keyId`, `payload` y `signature`, pero no incluyen una clave pública ni un certificado raíz. El Probador conserva una ruta de verificación v1 únicamente para instalaciones que ya tenían guardada la clave pública y el Key ID antiguos. Las nuevas emisiones se realizan en v2.

## Recuperación de la autoridad raíz

La autoridad raíz se crea explícitamente desde la acción **Crear / exportar clave raíz pública**. Las operaciones de emisión y respaldo completo exigen que esa identidad ya exista; no generan silenciosamente una raíz nueva cuando falta. En una instalación posterior, restaura primero el respaldo completo v2 antes de emitir licencias.


La raíz debe conservarse durante toda la vida de las aplicaciones cliente. License Manager genera la autoridad raíz una vez, la almacena cifrada localmente y la incluye en los respaldos completos v2. Tras reinstalar LManager, restaura el **respaldo completo** para recuperar la misma raíz y las identidades de emisión de las aplicaciones.

Los respaldos individuales de perfil no contienen la autoridad raíz. Si se pierde la clave privada raíz y no existe un respaldo completo recuperable, una raíz nueva no será reconocida por aplicaciones que tengan fijada la raíz anterior; esas aplicaciones necesitarán una migración de confianza deliberada.

La clave pública raíz se puede exportar desde LManager y distribuir o fijar dentro del código de las aplicaciones cliente. La clave pública no es secreta; la clave privada raíz sí es crítica.

## Validación temporal en Android

Usar el [reloj de licencias](../android-license-sdk/README.md) para todos los campos temporales y el cálculo de días. El reloj pertenece a la instalación. Su estado nunca se obtiene del archivo .lic. Esta regla mantiene el formato firmado v2.

## Renovación anticipada

Para una licencia temporal, durationDays expresa los días adicionales comprados. El emisor suma esos días al mayor vencimiento vigente no anulado del mismo perfil y dispositivo o al instante actual si ya venció. El nombre y la ficha son editables y no determinan la vigencia. Siete días pendientes más veinte adicionales dan veintisiete días si se importa inmediatamente.

El receptor debe conservar la licencia vigente si el nuevo expiresAt no cubre su vencimiento más durationDays × 86400 segundos. Nunca modificar el vencimiento firmado localmente. Para subsanar una renovación ya importada que perdió tiempo, emitir únicamente el tiempo que falta sobre la última licencia y comprobar la fecha final antes de firmar.

El emisor 1.2.3 exige confirmar la licencia instalada cuando existe vigencia en su historial. Las emisiones anuladas administrativamente quedan excluidas de futuras renovaciones. Las entradas en papelera se excluyen de futuras renovaciones y no pueden servir como licencia base. Restaurar una entrada vuelve a hacerla disponible para el cálculo, sin alterar el documento ni su vencimiento firmado. Moverla a la papelera no revoca offline una licencia ya entregada. Una anulación no modifica el contrato v2 ni revoca offline el documento firmado. Consulta [el manual de LManager](../manual_contexto_LManagerApp.md#anular-una-emisión-y-confirmar-la-base--123).


La política de papelera del emisor no altera el formato ni la validación criptográfica LMANAGER-LICENSE v2: se excluyen del cálculo local las emisiones cuyo `deletedAt` está definido. La purga automática tras 30 días aún no está implementada.