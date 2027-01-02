# Manual de contexto — LManager

> Documento de referencia del emisor de licencias. Describe el código y las decisiones vigentes integradas en la rama principal `main`.
>
> **Fecha de actualización:** 20 de diciembre de 2026  
> **Repositorio:** [MomoSad26/LicenseManager-App](https://github.com/MomoSad26/LicenseManager-App) (privado)  
> **Rama principal:** main  
> **Rama de origen de la arquitectura v2:** feature/license-v2-root-chain (integrada en main)  
> **Pull request integrado:** [#1 — Implement license v2 with root-certified issuer identities](https://github.com/MomoSad26/LicenseManager-App/pull/1) (fusionado el 20 de diciembre de 2026)

---

## 1. Propósito

LManager es una aplicación Android nativa y offline-first para que una única persona autorizada administre y emita licencias para varias aplicaciones propias desde un teléfono.

LManager es el emisor central. Cada aplicación registrada tiene una clave ECDSA P-256 de emisión propia. Una **autoridad raíz permanente** certifica las claves individuales de emisión. Las aplicaciones cliente deben confiar en la clave pública raíz que su desarrollador haya incorporado de forma fija; no deben confiar ciegamente en la clave raíz que aparece dentro de un archivo de licencia.

La herramienta privada Probador de licencias comprueba el intercambio de licencias y usa TOFU (*Trust On First Use*) para fijar la primera raíz válida. Esa política es solo para el Probador privado. Las futuras aplicaciones comerciales deben fijar la raíz pública en su código.

## 2. Estado de integración y validación

La arquitectura de licencias v2 está integrada en `main` mediante el pull request #1. La rama `feature/license-v2-root-chain` queda como rama de origen y conserva el historial de desarrollo.

- Pull request: [#1](https://github.com/MomoSad26/LicenseManager-App/pull/1), cerrado y fusionado en `main` el 20 de diciembre de 2026.
- `main` contiene la arquitectura v2 completa. La integración se realizó mediante un merge commit; la rama de origen no se eliminó.
- Compilación de validación PR: [GitHub Actions run 50675964039](https://github.com/MomoSad26/LicenseManager-App/actions/runs/50675964039), **correcta** (APK Debug compilado).
- El workflow de PR comprueba compilación Debug. No comprueba por sí solo la firma Release ni las pruebas físicas de Android.
- Validación de CI del commit integrado: [GitHub Actions run 50681272987](https://github.com/MomoSad26/LicenseManager-App/actions/runs/50681272987), **correcta** (APK Debug compilado).
- No se ha confirmado todavía una prueba de extremo a extremo en teléfono de emisión de LManager → importación en Probador.
- La compilación correcta no sustituye las pruebas funcionales en un teléfono ni la comprobación de restauración del respaldo completo después de reinstalar.

## 3. Configuración del proyecto

| Propiedad | Valor |
|---|---|
| Nombre | LManager |
| Namespace / Application ID release | com.momosad26.lmanager |
| Application ID debug | com.momosad26.lmanager.debug |
| Versión registrada en el proyecto | 1.1.0 / versionCode 2 |
| minSdk | 26 (Android 8.0) |
| compileSdk / targetSdk | 35 / 35 |
| Lenguaje e interfaz | Kotlin + Jetpack Compose / Material 3 |
| Base de datos | Room |
| JDK | 17 |
| Android Gradle Plugin | 8.7.3 |
| Gradle CI | 8.9 |
| Kotlin | 2.0.21 |

El manifiesto tiene allowBackup=false. El almacenamiento local cifrado de identidades y la clave local de Android Keystore no se recuperan mediante Auto Backup de Android; la recuperación portátil depende de los archivos .lmbak.

## 4. Estructura del código importante

~~~text
app/src/main/java/com/momosad26/lmanager/
├── MainActivity.kt
├── data/
│   └── LicenseDatabase.kt
├── license/
│   └── LicenseIssuer.kt
└── security/
    ├── SigningKeyManager.kt
    ├── RootAuthorityManager.kt
    ├── IdentityBackupManager.kt
    ├── FullBackupManager.kt
    └── LocalPasswordStore.kt

docs/
├── FORMATO_LICENCIA.md
└── FORMATO_RESPALDO.md
~~~

Responsabilidades:

- MainActivity.kt: contraseña maestra, navegación y pantallas Aplicaciones, Clientes, Emitir e Historial; coordina exportación de clave raíz, respaldo, restauración y emisión.
- LicenseDatabase.kt: entidades Room, DAO y base de datos local.
- SigningKeyManager.kt: generación y almacenamiento cifrado de claves ECDSA P-256 de perfil y de la autoridad raíz; firma; importación y exportación de material para respaldos.
- RootAuthorityManager.kt: administra la identidad raíz, calcula fingerprints SHA-256 y emite certificados de claves de aplicación firmados por la raíz.
- LicenseIssuer.kt: crea payloads y licencias LMANAGER-LICENSE v2.
- IdentityBackupManager.kt: respaldos portátiles individuales de identidad v1.
- FullBackupManager.kt: respaldos completos v3 que incluyen agenda, historial, perfiles, claves individuales y la raíz permanente; mantiene restauración de respaldos completos v1.
- LocalPasswordStore.kt: configuración y verificación de contraseña maestra.

## 5. Modelo de identidad y confianza

### 5.1 Autoridad raíz permanente

El alias de la autoridad raíz es:

**lmanager_sign_root_authority_v1**

La clave raíz usa ECDSA P-256 / secp256r1 y SHA256withECDSA, igual que las claves individuales. La raíz firma un certificado que vincula una clave de emisión con el perfil y el Package ID de una aplicación.

La primera creación de la raíz es explícita desde **Crear / exportar clave raíz pública** en la pantalla Aplicaciones. La acción exporta la clave pública PEM; si aún no hay raíz, esta acción inicializa una. La generación de licencias y la creación de respaldos completos usan requireRootIdentity(): si la raíz no existe, se detienen con un mensaje para restaurar el respaldo completo o inicializar conscientemente una raíz nueva. No debe producirse rotación silenciosa de la raíz.

### 5.2 Claves individuales

Cada perfil conserva su propio alias ECDSA, derivado de su UUID:

**lmanager_sign_<UUID sin guiones>**

La clave individual firma el payload de la licencia. La raíz firma el certificado que autoriza esa clave individual. El Key ID de v2 ya no es el UUID del perfil: es la huella SHA-256 de los bytes SPKI de la clave pública individual.

### 5.3 Fingerprint

El identificador se calcula como:

**sha256-** + Base64URL(SHA-256(publicKeySPKI)), sin padding.

El mismo criterio se aplica a keyId del emisor y rootKeyId de la raíz. productId continúa siendo el UUID del perfil Room; no se debe confundir con el fingerprint.

### 5.4 Clave raíz exportada y clientes

La acción **Crear / exportar clave raíz pública** comparte PEM de la clave pública raíz. Esa clave pública es la que debe fijarse dentro del código de cada futura aplicación cliente. La clave privada raíz jamás debe copiarse a una aplicación cliente, a una licencia ni al repositorio.

Una aplicación cliente debe comprobar que el rootKeyId y la clave raíz del certificado coinciden con el valor de confianza que ya trae incorporado. No basta con que la licencia incluya su propia raíz.

## 6. Formato de licencia v2

La especificación normativa está en [docs/FORMATO_LICENCIA.md](docs/FORMATO_LICENCIA.md).

### 6.1 Sobre JSON

Una licencia v2 tiene esta estructura:

~~~json
{
  "format": "LMANAGER-LICENSE",
  "version": 2,
  "algorithm": "ECDSA-P256-SHA256-DER",
  "keyId": "sha256-ISSUER_FINGERPRINT",
  "publicKey": "BASE64URL_ISSUER_SPKI",
  "rootKeyId": "sha256-ROOT_FINGERPRINT",
  "rootPublicKey": "BASE64URL_ROOT_SPKI",
  "issuerCertificate": {
    "payload": "BASE64URL_CERTIFICATE_JSON",
    "signature": "BASE64URL_ROOT_SIGNATURE"
  },
  "payload": "BASE64URL_LICENSE_JSON",
  "signature": "BASE64URL_ISSUER_SIGNATURE"
}
~~~

Las firmas son DER ECDSA codificadas Base64URL sin padding. Tanto el certificado como el payload se firman usando exactamente los bytes UTF-8 del texto Base64URL de su campo payload.

### 6.2 Certificado del emisor

El issuerCertificate.payload decodificado contiene:
- format: LMANAGER-ISSUER-CERTIFICATE.
- version: 1.
- algorithm: ECDSA-P256-SHA256-DER.
- rootKeyId: fingerprint de la raíz.
- issuerKeyId: fingerprint de la clave emisora.
- productId: UUID del perfil de LManager.
- packageId: Package ID Android registrado.
- publicKey: SPKI de la clave emisora, Base64URL.
- issuedAt: fecha del certificado, Unix epoch segundos.

La firma del certificado se verifica con la raíz. La firma superior de la licencia se verifica con la clave emisora certificada.

### 6.3 Payload de licencia

Mantiene los campos:
- licenseId: UUID único de licencia.
- productId: UUID del perfil.
- productName: nombre del producto.
- packageId: Package ID cliente.
- customerName: nombre del cliente.
- deviceCode: código del dispositivo.
- issuedAt: Unix epoch segundos.
- expiresAt: Unix epoch segundos o JSON null.
- licenseType: PERPETUAL o TIME_LIMITED.
- durationDays: días o JSON null.

LManager emite nuevas licencias v2. Las licencias v1 antiguas siguen siendo un formato legado documentado, pero no contienen clave pública ni certificado de raíz.

### 6.4 Verificación en aplicaciones comerciales

Secuencia que deben implementar:
1. Validar formato, versión, algoritmo y tamaño.
2. Comprobar fingerprint de la raíz y compararlo con la raíz pública fijada en el código cliente.
3. Verificar la firma del certificado con esa raíz fija.
4. Comprobar los campos de identidad del certificado, Package ID y perfil.
5. Comprobar que publicKey, issuerKeyId y keyId coincidan.
6. Verificar la firma de licencia con la clave individual certificada.
7. Comprobar productId, packageId, deviceCode, issuedAt y expiresAt.

El Probador privado usa TOFU, pero no debe copiarse esa política como sustituto del pinning en aplicaciones comerciales. La primera clave recibida mediante TOFU no está autenticada independientemente; solo queda fijada para rechazar cambios posteriores.

## 7. Emisión y uso desde la interfaz

### Aplicaciones

Se registra nombre y Package ID. LManager genera UUID y clave individual. En Aplicaciones existen:
- **Crear / exportar clave raíz pública**: inicializa explícitamente la raíz si no existe y comparte su PEM.
- **Clave de emisión**: exporta la clave pública individual del perfil, principalmente para inspección/compatibilidad con v1.
- **Crear respaldo** y **Verificar respaldo** por perfil.
- **Respaldo completo** y **Restaurar respaldo**.

El respaldo completo v5 es el archivo que se debe conservar para reinstalaciones.

### Emitir

Se selecciona el perfil, se introduce nombre de cliente, código de dispositivo y duración, o se marca perpetua. LManager:
1. valida datos;
2. crea UUID de licencia y fechas;
3. solicita a RootAuthorityManager un certificado para la clave individual;
4. construye el payload;
5. firma el texto Base64URL del payload con la clave individual;
6. coloca en el envelope v2 fingerprints, claves públicas, certificado, payload y firma;
7. guarda la licencia completa en Room.

La emisión se guarda primero como pendiente de importación. LManager pregunta manualmente si el cliente ya importó el archivo: Sí la mueve al Historial y No la deja en Pendientes. Desde Pendientes se puede volver a compartir el mismo JSON o archivo. La fecha de vencimiento empieza al firmar y no cambia cuando se mueve entre estados. LManager no detecta la importación.

### Historial

Historial conserva los registros cuya importación se confirmó; Pendientes conserva los registros aún no confirmados. Ambos estados guardan el JSON completo y permiten copiarlo o compartirlo. El estado de importación se conserva en el respaldo completo v5.

## 8. Almacenamiento y respaldos

### 8.1 Almacenamiento local

Las claves privadas individuales y raíz se guardan cifradas en el almacenamiento privado no respaldado por Android. La clave AES que las envuelve se protege con Android Keystore. Las claves ECDSA son exportables en memoria para permitir respaldo portátil; esto no equivale a una clave privada no exportable respaldada por hardware.

### 8.2 Respaldo individual v1

El archivo .lmbak individual conserva el formato LMANAGER-IDENTITY-BACKUP v1. Incluye solo la identidad de un perfil y sus metadatos. No incluye autoridad raíz, otros perfiles ni historial. Sigue siendo útil para recuperar una clave individual, pero no restaura la raíz de confianza.

### 8.3 Respaldo completo v5

Formato: LMANAGER-FULL-BACKUP, versión 5.

Incluye dentro del ciphertext:
- clientes, teléfonos, licencias importadas y pendientes con fecha de confirmación, relaciones y fecha del último aviso preparado;
- todos los perfiles;
- clave privada PKCS#8 y pública SPKI de cada perfil;
- alias, UUID, nombre, Package ID y fecha;
- clave privada PKCS#8 y pública SPKI de la autoridad raíz;
- fingerprint de la raíz.

Protección:
- PBKDF2-HMAC-SHA256, 600.000 iteraciones;
- AES-256-GCM;
- salt aleatorio de 16 bytes;
- nonce de 12 bytes;
- etiqueta GCM de 128 bits;
- contraseña independiente de al menos 12 caracteres;
- máximo 10 MiB y 500 perfiles.

Antes de importar, se descifra y valida el contenido, metadatos, huellas y parejas privada/pública. Se conservan perfiles locales no incluidos; los perfiles con el mismo ID se reemplazan. La importación en almacenamiento local y Room no constituye una transacción atómica conjunta.

### 8.4 Recuperación después de reinstalación

1. Antes de desinstalar, crear **Respaldo completo** v5.
2. Mantener al menos dos copias externas del archivo y almacenar la contraseña por separado.
3. Después de reinstalar, usar **Restaurar respaldo** y seleccionar el respaldo completo.
4. Comprobar que se recuperaron la raíz y los perfiles antes de emitir licencias.

Si no se restaura la raíz, LManager no emitirá ni creará respaldos completos con una raíz nueva automáticamente. Si solo se restaura un respaldo completo v1 o un respaldo individual, no se recupera la raíz anterior. Inicializar una raíz nueva requiere una decisión explícita y las aplicaciones comerciales tendrán que actualizar su raíz fijada o migrar su confianza.

El respaldo completo no incluye contraseña maestra, preferencias ni credenciales de firma Android del APK. No compartirlo: contiene claves privadas de emisión y la clave privada raíz.

## Clientes, emisión y renovaciones

- En **Clientes → Nuevo cliente**, escribe el nombre obligatorio y, si quieres, el teléfono. 👤 abre el selector de Android para elegir un número y rellenar ambos campos. La app solo solicita el contacto elegido. Ocho dígitos locales reciben +53. Para otros países escribe el prefijo internacional.
- Busca por nombre o teléfono y pulsa una ficha para consultar aplicaciones, dispositivos y vigencia, editarla o eliminarla. Eliminar desvincula las licencias sin cambiar los documentos firmados. La vigencia se calcula con la fecha de emisión y el vencimiento de licencias cuya importación confirmaste manualmente. LManager no detecta la importación.
- En **Clientes → Sin vincular**, revisa los nombres históricos y sus dispositivos. Pulsa **Vincular** para elegir una ficha o **Crear cliente y vincular** para registrar al titular de esa licencia. Repite para cada registro. El sistema no fusiona nombres iguales. Puedes corregir la asociación en **Cambiar ficha**.
- En **Emitir**, la lupa permite elegir una ficha. Escribir o editar el nombre manualmente deja la emisión sin vincular. El teléfono y el identificador interno no se incluyen en el archivo .lic. La emisión se guarda primero en Pendientes y pregunta si el cliente importó el archivo. Sí la pasa a Historial; No la deja pendiente. Desde Pendientes puedes volver a compartir el mismo archivo y confirmar la importación después. La fecha de vencimiento empieza al firmar. Tras una emisión correcta hay una espera global de 30 segundos.
- **Historial** muestra diez resultados por página. Filtra por aplicación, nombre o teléfono. **Por vencer** incluye los próximos diez días, en orden de urgencia. El botón **Recordatorio** requiere una ficha con teléfono y prepara el mensaje de WhatsApp. Confirma tú el envío. La fecha de preparación no acredita entrega.
- Usa **Renovar** para precargar los datos. Revisa la duración antes de firmar. Para el mismo perfil de aplicación y código de dispositivo se toma el mayor vencimiento de las licencias importadas, no anuladas ni eliminadas, incluso si el nombre o la ficha cambian. Las pendientes se excluyen de renovaciones, vigencia del cliente, Por vencer y recordatorios. No se suman licencias solapadas entre sí. Antes de firmar comprueba el desglose de días pendientes y nuevos. Si falta historial, recupera el respaldo completo v3 antes de renovar. Si sigue vigente, los días se añaden al vencimiento anterior. Si ya venció, se cuentan desde ahora. La fecha de emisión sigue siendo la real y durationDays refleja el plazo añadido. Las anteriores vigentes de esa instalación se conservan como renovadas y deja de generar avisos. Entrega el nuevo archivo al cliente para que lo importe. LManager no revoca archivos ya entregados.
- La base Room migra de 1, 2, 3 o 4 a 5 conservando las licencias originales. Crea un **Respaldo completo v5** nuevo después de actualizar y guarda el archivo y su contraseña por separado. Los respaldos completos v1–v4 siguen siendo importables y sus registros se consideran del Historial.

## 9. Modelo de datos Room

Base local lmanager.db v5. Client se guarda en clients. IssueGuard en issue_guard controla la pausa entre firmas. issued_licenses incorpora clientId, replacedBy, remindedAt, deletedAt, annulledAt e importedAt opcionales. importedAt nulo indica Pendientes; un timestamp indica importación confirmada. Las copias completas v1 y v2 se siguen admitiendo.

### AppProfileEntity — app_profiles

| Campo | Uso |
|---|---|
| id | UUID del perfil y valor productId |
| name | Nombre visible |
| packageId | Package ID cliente |
| keyAlias | Alias de clave ECDSA individual |
| createdAt | Unix epoch segundos |

### IssuedLicenseEntity — issued_licenses

| Campo | Uso |
|---|---|
| licenseId | UUID de licencia |
| appId | UUID de perfil propietario |
| customerName | Cliente |
| deviceCode | Código de dispositivo |
| issuedAt / expiresAt | Fechas Unix epoch |
| isPerpetual | Indicador de licencia perpetua |
| licenseJson | Envelope JSON completo v2 |

El keyId del envelope v2 es el fingerprint de la clave individual, no AppProfileEntity.id. El productId continúa siendo AppProfileEntity.id.

## 10. Contraseña maestra

La contraseña maestra bloquea la interfaz y no reemplaza el cifrado de las claves. La configuración actual usa sal aleatoria y PBKDF2-HMAC-SHA256 (210.000 iteraciones; hash de 256 bits), con una longitud mínima de 10 caracteres. La contraseña original no se guarda. No existe recuperación implementada; tampoco bloqueo progresivo de intentos ni bloqueo automático por inactividad. No se debe presentar la contraseña maestra como cifrado de Room.

## 11. GitHub Actions y compilación

Workflow: .github/workflows/android.yml.

Disparadores de la rama de trabajo v2:
- workflow_dispatch: compila APK Release firmado, usando los secretos de firma existentes.
- pull_request a main: compila APK Debug sin requerir secretos y sube LManager-pr-debug-apk durante 7 días.

Secretos necesarios para Release manual:
- ANDROID_KEYSTORE_BASE64
- ANDROID_KEYSTORE_PASSWORD
- ANDROID_KEY_ALIAS
- ANDROID_KEY_PASSWORD

El keystore Android de distribución es distinto de las claves ECDSA de licencias y de la raíz. No subir el JKS ni las contraseñas al repositorio.

Una compilación Debug de PR confirma compilación, no firma release ni funcionamiento criptográfico en dispositivo. Confirmar artefacto y probar en hardware antes de distribuir. El workflow elimina el keystore temporal al terminar la tarea Release.

## Protección de hora offline en clientes

El `android-license-sdk` guarda cifrado con Android Keystore el último tiempo efectivo aceptado y lo compara al abrir y reanudar con UTC y `elapsedRealtime`. Si registró el 5 de enero y tras reiniciar el teléfono informa el 3, detecta el retroceso de dos días y bloquea temporalmente. Después del reinicio, el tiempo monotónico solo mide lo encendido; no se mide el intervalo apagado. Si la app no había observado una fecha posterior, no puede detectar alteraciones anteriores a la siguiente comprobación. No requiere servidor.

## 12. Compatibilidad, migración y límites

- LManager emite v2 en esta rama.
- v1 se mantiene documentado para reconocer licencias emitidas anteriormente; v1 no contiene claves ni cadena raíz.
- Los respaldos individuales v1 no cambian.
- Los respaldos completos v1 siguen siendo restaurables, pero no incluyen raíz.
- Un respaldo completo v2 o v3 es necesario para preservar la autoridad permanente.
- No hay revocación instantánea ni servidor de validación: la verificación es offline y el cliente aplica la [política del reloj de licencias](android-license-sdk/README.md). Las actualizaciones conservan las firmas v2. El desbloqueo se realiza en el dispositivo sin intervención del emisor.
- La migración beta anterior de claves Android Keystore no exportables a claves recuperables puede invalidar licencias firmadas con las identidades antiguas. No mezclar ese evento con la renovación de la autoridad raíz.

## 13. Pruebas pendientes

Aunque la compilación Debug de License Manager para el PR fue correcta, todavía deben completarse:
- prueba física de inicialización y exportación de la raíz;
- emisión de una licencia v2 y análisis del JSON generado;
- verificación independiente de la firma raíz del certificado;
- verificación de la firma de licencia con la clave individual;
- prueba de licencia temporal, perpetua, vencida, modificada, de otro producto y de otro dispositivo;
- creación y restauración de respaldo completo v3 después de reinstalar;
- comprobar que el fingerprint de raíz antes/después de la restauración es idéntico;
- comprobar restauración de respaldos completos v1 y respaldos individuales v1;
- probar que emisión y respaldo completo se bloqueen cuando no existe raíz;
- prueba integrada emisor LManager → Probador;
- prueba de cliente comercial que fije una raíz pública conocida.

## 14. Decisiones que deben mantenerse

1. LManager es multiaplicación y el propietario es el único emisor.
2. Una clave individual distinta por perfil.
3. Una autoridad raíz permanente que certifica claves individuales.
4. La raíz pública se fija en cada aplicación comercial; nunca se confía en una raíz auto-presentada sin pinning.
5. La clave privada raíz jamás va en licencias o aplicaciones cliente.
6. Respaldo completo v3, no respaldo individual, es la recuperación obligatoria de la raíz.
7. La ausencia de raíz no debe generar rotación silenciosa.
8. Formato v2 con ECDSA P-256 / SHA256withECDSA / DER / Base64URL sin padding.
9. El valor productId es el UUID perfil; keyId es el fingerprint SHA-256 de la clave SPKI.
10. No declarar prueba funcional por el mero hecho de que CI compile.

## 15. Referencias

- [Repositorio LManager](https://github.com/MomoSad26/LicenseManager-App)
- [Pull request v2 #1](https://github.com/MomoSad26/LicenseManager-App/pull/1)
- [Compilación Debug PR](https://github.com/MomoSad26/LicenseManager-App/actions/runs/50675964039)
- [README](README.md)
- [Contrato de licencia](docs/FORMATO_LICENCIA.md)
- [Contrato de respaldos](docs/FORMATO_RESPALDO.md)
- [Workflow Android](.github/workflows/android.yml)

---

**Regla para futuras sesiones:** revisar primero el código y el estado actual de las ramas en GitHub. La arquitectura v2 descrita en este manual ya está integrada en `main` mediante el PR #1. La rama feature indicada arriba es la rama de origen de esa integración. No marcar como probadas funciones que solo han sido compiladas.

## Eliminar una entrada del historial · 1.2.2

En **Historial**, pulsa **Eliminar** en la licencia y revisa el cliente, la aplicación, el dispositivo y la emisión antes de confirmar. Solo se mueve esa entrada. Sale de **Todas**, **Por vencer** y **Sin vincular** y deja de generar recordatorios. Para recuperarla, abre **Historial → Papelera → Restaurar**. Se aplican los filtros de nombre, teléfono y aplicación. Si no la encuentras, borra la búsqueda y selecciona todas las aplicaciones.

El borrado es reversible. La fila en papelera queda excluida de la selección y el cálculo de la licencia base para renovaciones. La ficha conserva el historial; el archivo `.lic` ya entregado sigue funcionando porque la papelera local no revoca licencias offline. Restaurar vuelve a hacer disponible la fila para futuras renovaciones, sin cambiar su vencimiento firmado. No utilices la papelera para anular una emisión equivocada o revocar una licencia. Restaurar tampoco amplía el plazo ni vuelve a activar una emisión sustituida.

Los respaldos completos nuevos incluyen la papelera. Al reinstalar con un respaldo anterior a la eliminación, la entrada puede aparecer de nuevo. Al combinar datos, prevalece el estado local de cada licencia ya existente.

## Anular una emisión y confirmar la base · 1.2.3

**Eliminar** mueve la fila a una papelera recuperable y la excluye de los cálculos de renovación mientras permanezca allí. **Anular emisión** es una exclusión administrativa irreversible en LManager. Úsala solo para emisiones erróneas que no entregaste. Esta acción no revoca licencias offline ni cambia ningún vencimiento ya firmado.

1. En Historial (o Papelera), busca por dispositivo y aplicación. Identifica la emisión equivocada por su fecha, cliente y vencimiento. Pulsa **Anular emisión**, lee la confirmación y confirma que no se entregó.
2. Se registra la fecha de anulación y se deshabilita copiar/compartir esa emisión. Sale de las licencias vigentes del cliente, de Por vencer y de las candidatas a renovación. La fila y su documento firmado se conservan para auditoría.
3. La vigencia local se recalcula para ese perfil y dispositivo usando el mayor vencimiento no anulado, incluso si la licencia anterior figuraba como renovada. Se recuperan los vínculos de vigencia y los recordatorios si corresponde. Una emisión posterior no anulada conserva todo su plazo firmado.
4. En Emitir, selecciona el perfil y el código del dispositivo, y confirma en **Seleccionar licencia base** cuál tiene realmente instalada el cliente. Se muestran fecha y hora, vencimiento, días restantes e identificador. Si hay otra emisión no anulada de mayor vigencia, revisa el historial y anula la equivocada antes de continuar. No se descuenta tiempo de una licencia legítima sin confirmación. Si no queda una licencia vigente, el plazo nuevo comienza al emitir.
5. Revisa el desglose antes de firmar. Ejemplo: una emisión errónea de 27 días no entregada se anula, quedan los 20 días legítimos, compras 7, el nuevo vencimiento es el anterior + 7 días. El archivo v2 y las claves siguen siendo compatibles.

**Respaldos.** Crea un respaldo completo v5 nuevo tras actualizar. Contiene los estados de importación, anulaciones y papelera, además de la raíz, perfiles y clientes. Al fusionar respaldos se conservan los registros locales ya existentes. Las versiones completas v1–v4 siguen siendo importables; sus licencias se consideran importadas.


### Regla de la papelera y renovaciones

Las licencias con `deletedAt` quedan fuera de la selección de licencia base y del cálculo de renovaciones. Restaurar limpia `deletedAt` y permite considerarlas otra vez según su vigencia firmada. Esto solo cambia el estado local del emisor; no revoca archivos `.lic` ya entregados. La eliminación automática a los 30 días aún no está implementada.

### Código de dispositivo y hora

El código se calcula de forma determinista a partir del SSAID de Android y el Package ID de esta app. Es específico por aplicación y normalmente se conserva tras reinstalar con la misma firma y usuario. Puede cambiar tras restablecer el teléfono de fábrica, cambiar usuario o cambiar la firma. La hora automática no es condición para usar la aplicación. El control offline compara UTC con tiempo monotónico y bloquea ante desvíos de 24 horas o más; no puede confirmar completamente el tiempo transcurrido durante un apagado.