# Manual de contexto — LManager App

> **Documento de referencia del proyecto.** Mantenerlo actualizado cuando cambien la arquitectura, el formato de licencia, las decisiones de seguridad, las dependencias, el flujo de emisión o el proceso de compilación.
>
> **Fecha de referencia:** 20 de diciembre de 2026  
> **Repositorio:** [MomoSad26/LicenseManager-App](https://github.com/MomoSad26/LicenseManager-App)  
> **Rama principal:** `main`  
> **Nombre de la aplicación:** LManager

---

## 1. Propósito y alcance

LManager es una aplicación Android nativa cuyo objetivo es permitir que el propietario administre y emita licencias para **múltiples aplicaciones propias desde un teléfono**, sin depender de una computadora para la operación cotidiana.

No es una aplicación exclusiva de Peter Services. Peter Services puede ser uno de los productos registrados, pero el diseño permite agregar otras aplicaciones futuras, cada una con su propio perfil, identificador de paquete, identidad criptográfica e historial de licencias.

La aplicación está diseñada para trabajar sin conexión una vez instalada y configurados los perfiles. La licencia se genera y firma localmente en el teléfono y se puede entregar como archivo `.lic`.

### Alcance actual

- Aplicación Android instalada mediante APK.
- Catálogo local de aplicaciones administradas.
- Una identidad de firma ECDSA P-256 independiente por aplicación registrada.
- Emisión de licencias asociadas a un código de dispositivo.
- Licencias temporales por número de días o perpetuas.
- Historial local de licencias emitidas.
- Exportación de la clave pública de cada aplicación.
- Almacenamiento local cifrado de claves privadas.
- Creación, verificación y restauración de respaldos portátiles `.lmbak` individuales.
- Respaldo completo cifrado de todos los perfiles de aplicación y sus identidades criptográficas en un único `.lmbak`.
- Copia del contenido de una licencia y posibilidad de compartir el archivo.
- Acceso inicial protegido por contraseña maestra local.

### Fuera del alcance actual

- Panel web privado.
- Servidor, API o sincronización en la nube.
- Emisión desde una computadora como requisito.
- Revocación remota instantánea de licencias offline.
- Gestión de renovaciones o aprobaciones remotas.
- Sincronización automática de respaldos en la nube.
- SDK cliente empaquetado como biblioteca reutilizable.
- Integración automática con el código de Peter Services u otras aplicaciones.
- Licencias Ed25519/JWS.

El futuro panel web y el sistema de licencias definido anteriormente son trabajos separados y quedan aplazados. No deben incorporarse a este proyecto sin una decisión expresa.

---

## 2. Identidad y configuración Android

| Propiedad | Valor actual |
|---|---|
| Nombre visible | LManager |
| Repositorio | `MomoSad26/LicenseManager-App` |
| Rama principal | `main` |
| Namespace | `com.momosad26.lmanager` |
| Application ID de release | `com.momosad26.lmanager` |
| Application ID de debug | `com.momosad26.lmanager.debug` |
| Versión actual | `1.1.0` |
| Version code | `2` |
| minSdk | API 26 (Android 8.0) |
| compileSdk | 35 |
| targetSdk | 35 |
| Lenguaje | Kotlin |
| Interfaz | Jetpack Compose + Material 3 |
| Base de datos | Room |
| JDK | 17 |
| Android Gradle Plugin | 8.7.3 |
| Gradle usado por CI | 8.9 |
| Kotlin | 2.0.21 |

La variante `debug` agrega el sufijo `.debug` al Application ID y `-debug` al nombre de versión. El workflow vigente compila la variante `release` firmada; no se debe considerar lista para distribución hasta verificar el resultado de una ejecución exitosa y probar el APK.

El manifiesto declara `allowBackup=false` y un `FileProvider` no exportado para compartir archivos de licencia desde el directorio de caché.

---

## 3. Tecnologías y dependencias

- **Kotlin 2.0.21** y plugin Compose de Kotlin.
- **Android Gradle Plugin 8.7.3**.
- **Jetpack Compose BOM 2024.12.01**.
- Compose UI, Material 3 e iconos Material.
- **Room 2.6.1** para persistencia local.
- AndroidX Core 1.15.0.
- Activity Compose 1.10.0.
- Lifecycle Runtime KTX 2.8.7.
- Coroutines usadas desde las dependencias AndroidX y Room.
- APIs criptográficas de Java/Android: `KeyStore`, `KeyPairGenerator`, `Signature`, `PBKDF2WithHmacSHA256`.

No hay backend ni permiso de Internet declarado en el manifiesto actual.

### Nota sobre Gradle

El flujo de GitHub Actions instala Gradle 8.9 mediante `gradle/actions/setup-gradle`. En el árbol actual del repositorio no se ha añadido todavía el Gradle Wrapper (`gradlew`, `gradlew.bat` y `gradle/wrapper`). Conviene añadirlo y probar compilaciones locales reproducibles en una futura tarea.

---

## 4. Organización del código

Estructura principal actual:

```text
.
├── .github/
│   └── workflows/
│       └── android.yml
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/momosad26/lmanager/
│       │   ├── MainActivity.kt
│       │   ├── data/
│       │   │   └── LicenseDatabase.kt
│       │   ├── license/
│       │   │   └── LicenseIssuer.kt
│       │   └── security/
│       │       ├── FullBackupManager.kt
│       │       ├── IdentityBackupManager.kt
│       │       ├── LocalPasswordStore.kt
│       │       └── SigningKeyManager.kt
│       └── res/
│           ├── values/styles.xml
│           └── xml/file_paths.xml
├── docs/
│   ├── FORMATO_LICENCIA.md
│   └── FORMATO_RESPALDO.md
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
├── README.md
└── manual_contexto_LManagerApp.md
```

### Responsabilidad de los archivos

- `MainActivity.kt`: punto de entrada, control de acceso mediante contraseña, navegación inferior y pantallas de Aplicaciones, Emitir e Historial. Contiene actualmente gran parte de la interfaz y de la coordinación de acciones.
- `data/LicenseDatabase.kt`: entidades Room, DAO, base de datos y singleton de acceso.
- `security/SigningKeyManager.kt`: generación ECDSA P-256, almacenamiento cifrado local de claves PKCS#8 y firma de licencias. El archivo privado se cifra con AES-GCM y una clave local protegida por Android Keystore.
- `security/IdentityBackupManager.kt`: creación, descifrado, verificación y restauración de archivos `.lmbak` individuales con PBKDF2-HMAC-SHA256 y AES-256-GCM.
- `security/FullBackupManager.kt`: creación y restauración de un único respaldo cifrado con todos los perfiles y sus identidades ECDSA. Detecta y valida el formato completo, verifica todas las parejas de claves y usa PBKDF2-HMAC-SHA256 (600.000 iteraciones) más AES-256-GCM.
- `security/LocalPasswordStore.kt`: generación de sal, derivación PBKDF2 y verificación de la contraseña maestra.
- `license/LicenseIssuer.kt`: creación del payload, serialización, firma y envoltura JSON del archivo `.lic`.
- `docs/FORMATO_LICENCIA.md`: contrato técnico de la licencia v1 y ejemplo inicial de verificación Kotlin para aplicaciones cliente.
- `.github/workflows/android.yml`: compilación manual de la variante release firmada y publicación del APK como artefacto en GitHub Actions.

La aplicación no usa actualmente Hilt ni otra capa de inyección de dependencias.

---

## 5. Experiencia y flujo de uso

### 5.1 Primer inicio: contraseña maestra

Al entrar por primera vez, LManager solicita crear una contraseña maestra y repetirla.

Reglas implementadas:

- Longitud mínima: 10 caracteres.
- Se genera una sal aleatoria de 16 bytes.
- Se deriva un hash de 256 bits con `PBKDF2WithHmacSHA256` y 210.000 iteraciones.
- Se comparan los verificadores con `MessageDigest.isEqual`.
- La contraseña original no se guarda.
- Sal y hash se guardan en preferencias privadas de la aplicación.

La contraseña maestra es una barrera de acceso a la interfaz. No cifra la base de datos ni sustituye la seguridad de bloqueo del teléfono o la protección de Android Keystore. No existe recuperación de contraseña en esta versión.

### 5.2 Aplicaciones

Desde la pestaña **Aplicaciones** se puede registrar un producto proporcionando:

- Nombre visible de la aplicación.
- Package ID, por ejemplo `com.empresa.app`.

El Package ID se comprueba mediante una expresión regular básica. Al registrar el perfil:

1. Se genera un UUID para identificar el perfil.
2. Se deriva un alias estable a partir del UUID.
3. Se crea un par de claves ECDSA P-256 exportable en memoria.
4. La clave privada se guarda cifrada con AES-GCM en el directorio interno no respaldado por Android; la clave AES local reside en Android Keystore.
5. Se guarda el perfil en Room.

Cada perfil tiene una clave de firma distinta. La aplicación permite exportar la clave pública en PEM, crear un archivo `.lmbak` individual por aplicación y crear un respaldo completo de todos los perfiles en un único archivo. Ambos tipos de respaldo usan una contraseña independiente. La clave privada nunca se guarda en claro en el almacenamiento de la aplicación.

### 5.3 Emitir

La pestaña **Emitir** permite seleccionar la aplicación destino e introducir:

- Nombre del cliente.
- Código del dispositivo.
- Duración en días, o activar la opción de licencia perpetua.

Validaciones implementadas:

- Debe existir un perfil de aplicación.
- Nombre del cliente obligatorio.
- Código del dispositivo obligatorio.
- Para licencias temporales, duración entera mayor que cero.

Al generar:

1. Se toma el tiempo actual del teléfono en Unix epoch segundos.
2. Se calcula la fecha de expiración sumando los días elegidos.
3. Se genera un UUID de licencia.
4. Se crea el payload JSON.
5. Se codifica el payload en Base64URL sin padding.
6. Se firma el texto Base64URL con la clave privada del perfil.
7. Se crea el JSON exterior con formato, versión, algoritmo, keyId, payload y firma.
8. La licencia queda guardada en Room y se muestra al usuario.

La licencia puede copiarse al portapapeles o compartirse como archivo `.lic`.

### 5.4 Historial

La pestaña **Historial** muestra las licencias guardadas para el perfil seleccionado. Cada registro muestra:

- Cliente.
- Código de dispositivo.
- Fecha de emisión.
- Fecha de vencimiento o condición perpetua.

Desde el registro se puede volver a compartir el archivo o copiar el JSON de la licencia.

El historial es local a la instalación. No hay sincronización en la nube ni exportación global de la base de datos en esta versión.

---

## 6. Modelo de datos local

Room utiliza actualmente la base de datos `lmanager.db`.

### Entidad `AppProfileEntity` — tabla `app_profiles`

| Campo | Tipo lógico | Uso |
|---|---|---|
| `id` | String / Primary Key | UUID del perfil y valor utilizado como keyId |
| `name` | String | Nombre visible de la aplicación |
| `packageId` | String | Identificador de paquete Android de la app cliente |
| `keyAlias` | String | Alias de la identidad de firma en Android Keystore |
| `createdAt` | Long | Fecha de creación en Unix epoch segundos |

### Entidad `IssuedLicenseEntity` — tabla `issued_licenses`

| Campo | Tipo lógico | Uso |
|---|---|---|
| `licenseId` | String / Primary Key | UUID de la licencia |
| `appId` | String | ID del perfil que emitió la licencia |
| `customerName` | String | Nombre del cliente |
| `deviceCode` | String | Código de dispositivo al que se vincula |
| `issuedAt` | Long | Fecha de emisión en Unix epoch segundos |
| `expiresAt` | Long nullable | Vencimiento; null para perpetuas |
| `isPerpetual` | Boolean | Indica si no tiene vencimiento |
| `licenseJson` | String | Contenido íntegro del archivo de licencia |

El DAO permite observar perfiles, insertar un perfil o restaurar una lista de perfiles, observar licencias por aplicación e insertar licencias. La restauración masiva de perfiles utiliza inserción con reemplazo por ID. No existen operaciones de edición o eliminación de perfiles/licencias ni migraciones versionadas de la base de datos.

---

## 7. Seguridad y administración de claves

### 7.1 Algoritmo y almacenamiento

Cada aplicación obtiene un par de claves:

- Curva elíptica: `secp256r1` / NIST P-256.
- Uso: firmar y verificar.
- Digest: SHA-256.
- API de firma: `SHA256withECDSA`.
- Formato de clave privada: PKCS#8.
- Formato de clave pública: X.509 SubjectPublicKeyInfo.
- Cifrado local: AES-256-GCM con una clave AES no exportable guardada en Android Keystore.
- La firma sigue usando `SHA256withECDSA`; el contrato del archivo `.lic` no cambia.

La clave ECDSA se genera en software para permitir el respaldo portátil. Su representación PKCS#8 se cifra inmediatamente antes de persistirse en `noBackupFilesDir/signing-identities`. La clave AES local que protege esos archivos permanece en Android Keystore y no forma parte del archivo exportado.

El hecho de que la clave de firma sea exportable para generar respaldos implica que ya no tiene la misma garantía de no exportabilidad que una clave EC generada dentro del hardware seguro. La protección depende del cifrado local, del bloqueo del dispositivo y de la contraseña del respaldo.

### 7.2 Regla de separación por aplicación

Cada perfil tiene su propio alias y par de claves. No reutilizar una única clave privada para todos los productos. La aplicación cliente debe recibir e incorporar solamente la clave pública que corresponde a su perfil.

### 7.3 Riesgo de pérdida y recuperación

La continuidad de una identidad depende de conservar un archivo `.lmbak` válido y su contraseña.

- **Crear respaldo individual:** desde la tarjeta de cada aplicación, se elige **Crear respaldo**, se define una contraseña independiente de al menos 12 caracteres y LManager genera/ comparte el archivo `.lmbak`.
- **Respaldo completo:** en el encabezado de Aplicaciones, el botón **Respaldo completo** crea un único `.lmbak` cifrado con todos los perfiles y sus identidades ECDSA originales. Se solicita y confirma una contraseña independiente de al menos 12 caracteres.
- **Verificar respaldo:** desde la misma tarjeta, se elige **Verificar respaldo**, se selecciona el archivo y se introduce su contraseña. Se verifica el formato, el descifrado autenticado, los metadatos y que la clave privada firme correctamente frente a la clave pública incluida. También se compara la clave pública con la identidad local cuando está disponible.
- **Restaurar respaldo:** el botón **Restaurar respaldo** permite seleccionar un `.lmbak`. LManager detecta si es un respaldo individual v1 o un respaldo completo. El individual restaura un perfil; el completo restaura todos los perfiles e identidades incluidos. Los perfiles con el mismo ID se reemplazan; los perfiles locales que no estén en el archivo se conservan.
- El respaldo completo usa el formato independiente `LMANAGER-FULL-BACKUP` v1, PBKDF2-HMAC-SHA256 (600.000 iteraciones) y AES-256-GCM. El límite de lectura es 10 MiB y admite hasta 500 perfiles. El archivo contiene metadatos y claves dentro del ciphertext autenticado; usa sal aleatoria de 16 bytes, nonce de 12 bytes y AAD ligado al formato/parámetros criptográficos.
- El respaldo completo **no incluye el historial de licencias emitidas**, la contraseña maestra, preferencias ni credenciales de firma del APK. El respaldo individual tampoco incluye historial.
- Antes de importar, `FullBackupManager` descifra y valida la lista completa, comprueba UUID únicos, Package ID, alias esperado y que cada clave privada PKCS#8 corresponda a su clave pública X.509/SPKI mediante una firma de prueba ECDSA P-256.
- La restauración conserva los perfiles locales que no estén en el archivo y reemplaza por ID los que coincidan. Las identidades se importan en Android Keystore/almacenamiento cifrado local y después se guardan los perfiles en Room. Aunque los datos se validan antes de empezar, no existe todavía una transacción atómica conjunta entre Keystore y Room: si ocurre un fallo del sistema durante la importación, debe revisarse el estado antes de repetirla.
- La acción **Restaurar respaldo** detecta el formato completo automáticamente; no hay un segundo botón de restauración separado.
- El archivo usa PBKDF2-HMAC-SHA256 con 600.000 iteraciones para derivar una clave AES-256 y AES-256-GCM para cifrar/autenticar el contenido.
- El perfil, el identificador, el Package ID, el alias y ambas claves permanecen dentro del texto cifrado. El archivo no contiene la contraseña.
- LManager no almacena ni puede recuperar la contraseña del respaldo. Se recomienda guardar el archivo y la contraseña en ubicaciones separadas y tener dos copias seguras del archivo.
- El archivo local cifrado y la clave AES de Android Keystore no se respaldan por Android. Tras desinstalar o borrar datos, se debe restaurar desde `.lmbak`.

**Migración beta incompatible:** las claves ECDSA antiguas generadas directamente en Android Keystore no son exportables. En el primer uso de una identidad antigua después de esta actualización, LManager crea una identidad recuperable nueva y elimina el alias antiguo. Las licencias beta firmadas con la clave anterior dejarán de verificarse con la nueva clave pública. Hay que volver a exportar el PEM y actualizar los verificadores de las aplicaciones cliente.

### 7.4 Contraseña maestra: límites actuales

- El hash PBKDF2 y la sal se guardan en SharedPreferences privadas de la aplicación.
- La contraseña es un bloqueo de interfaz, no una llave de cifrado de la base de datos ni de Android Keystore.
- No hay recuperación si se olvida.
- No hay límite de intentos ni espera progresiva después de contraseñas incorrectas.
- No está implementado el bloqueo automático al pasar a segundo plano o tras un período de inactividad.
- No se ha implementado una pantalla de cierre de sesión/cierre manual.

Estas limitaciones deben tenerse presentes y formar parte del trabajo de fortalecimiento de seguridad.

---

## 8. Formato técnico de licencia LManager v1

La especificación detallada está en [`docs/FORMATO_LICENCIA.md`](docs/FORMATO_LICENCIA.md).

LManager v1 utiliza un formato JSON propio con extensión `.lic`. No es JWT ni JWS.

### 8.1 Algoritmo

| Elemento | Valor |
|---|---|
| Curva | NIST P-256 / secp256r1 |
| Firma | SHA256withECDSA |
| Formato de firma | DER |
| Codificación de firma | Base64URL sin padding |
| Clave pública | PEM SubjectPublicKeyInfo |
| Mensaje firmado | Bytes UTF-8 del texto Base64URL exacto del campo `payload` |

### 8.2 Envoltura JSON

La envoltura tiene esta forma:

```json
{
  "format": "LMANAGER-LICENSE",
  "version": 1,
  "algorithm": "ECDSA-P256-SHA256-DER",
  "keyId": "application-profile-id",
  "payload": "BASE64URL_OF_JSON",
  "signature": "BASE64URL_OF_DER_SIGNATURE"
}
```

El campo `payload` contiene el JSON codificado en Base64URL. Los bytes UTF-8 del **texto Base64URL** son los que se firman. No se debe reconstruir el JSON para verificar la firma: el verificador tiene que usar exactamente el contenido original de `payload`.

### 8.3 Campos del payload

- `licenseId`: UUID único de la licencia.
- `productId`: UUID del perfil de aplicación.
- `productName`: nombre del perfil.
- `packageId`: Package ID de la aplicación cliente.
- `customerName`: cliente.
- `deviceCode`: código del dispositivo autorizado.
- `issuedAt`: emisión en Unix epoch segundos UTC.
- `expiresAt`: expiración en Unix epoch segundos UTC; null para perpetua.
- `licenseType`: `PERPETUAL` o `TIME_LIMITED`.
- `durationDays`: días de duración o null para perpetua.

Para licencias temporales, la expiración se calcula como tiempo de emisión más `durationDays * 86400`. El emisor obtiene el tiempo desde el reloj del teléfono.

### 8.4 Requisitos de verificación del lado cliente

Cada aplicación cliente que acepte este formato debe:

1. Tener incorporada la clave pública PEM del perfil que le corresponde.
2. Comprobar `format`, `version` y `algorithm`.
3. Comprobar que `keyId` sea exactamente el esperado para esa aplicación.
4. Decodificar `signature` y verificar ECDSA sobre el texto exacto de `payload`.
5. Decodificar el payload solamente después de verificar la firma.
6. Comprobar `packageId`, `productId` y `deviceCode` contra los valores esperados.
7. Comprobar expiración y política de reloj.
8. Manejar con seguridad archivo inexistente, JSON inválido, firma incorrecta, clave incorrecta, producto incorrecto, dispositivo diferente y licencia vencida.

El ejemplo de verificación en `docs/FORMATO_LICENCIA.md` es un punto de partida, no un SDK terminado ni una integración ya validada en Peter Services.

### 8.5 Compatibilidad: no mezclar formatos

Este formato es independiente del diseño anterior de licencias Ed25519/JWS y de otros prototipos experimentales (por ejemplo, formatos ECDSA anteriores). No asumir compatibilidad entre ellos.

Cualquier cambio incompatible debe introducir una versión nueva del formato y actualizar simultáneamente:
- Emisor de LManager.
- Documentación del formato.
- Verificadores de todas las aplicaciones cliente.

---

## 9. Archivo y distribución de licencias

El archivo generado tiene extensión `.lic` y su contenido es JSON.

Al compartirlo:

- Se escribe temporalmente en el directorio de caché `cache/licenses/`.
- El nombre usa el UUID de la licencia, por ejemplo `LManager-<licenseId>.lic`.
- Se comparte mediante Android `FileProvider` con MIME `application/json`.
- El chooser de Android permite seleccionar el medio de envío disponible.
- No hay integración propia con WhatsApp, SMS, correo o nube; se utiliza el mecanismo general de compartir del sistema.

La opción Copiar coloca el JSON completo de la licencia en el portapapeles; no crea un archivo independiente.

---

## 10. Compilación manual y estado del workflow

El archivo `.github/workflows/android.yml` está configurado actualmente **solo con `workflow_dispatch`**. Esto significa que la compilación no se inicia automáticamente al hacer push a `main` ni al abrir/actualizar un pull request. El propietario decide cuándo iniciar cada ejecución desde GitHub Actions.

### Cómo iniciar una compilación

1. Abrir el repositorio en GitHub.
2. Entrar en la pestaña **Actions**.
3. Seleccionar el workflow **Android build**.
4. Pulsar **Run workflow**.
5. Elegir la rama que se desea compilar (normalmente `main`).
6. Confirmar con **Run workflow**.

### Qué genera el workflow actual

1. Usa Ubuntu.
2. Configura JDK 17.
3. Configura Android SDK con platform-tools, Android 35 y Build Tools 35.0.0.
4. Instala Gradle 8.9.
5. Comprueba y decodifica el keystore de distribución desde el secreto `ANDROID_KEYSTORE_BASE64`.
6. Ejecuta `gradle --no-daemon assembleRelease`, proporcionando las credenciales de firma mediante secretos/variables de entorno.
7. Publica `app/build/outputs/apk/release/*.apk` como artefacto `LManager-release-signed-apk`, con retención de 30 días.
8. Elimina el keystore temporal al finalizar, incluso si ocurre un error.

### Secretos requeridos

Para que la ejecución pueda firmar el APK, deben existir en la configuración de secretos del repositorio:

- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

El keystore de distribución debe mantenerse fuera del repositorio. El workflow lo reconstruye temporalmente en `$RUNNER_TEMP`, restringe sus permisos y lo elimina al terminar. No se deben escribir contraseñas ni incluir el keystore en archivos versionados.

### Control del momento de compilación

- **Estado actual: manual.** Solo se compila cuando alguien inicia el workflow mediante **Run workflow**.
- Un push a `main` no inicia una compilación.
- Un pull request tampoco inicia una compilación.
- La ejecución manual permite seleccionar la rama.
- El workflow actual no ofrece una selección entre Debug y Release: genera únicamente el APK Release firmado.
- Si falta alguno de los secretos de firma o el keystore no es válido, la ejecución falla; no se genera un APK firmado válido.

Para cambiar este comportamiento en el futuro, habrá que modificar los disparadores `on:` del workflow. Por ejemplo, se podrían añadir `push` o `pull_request` si se desea volver a compilar automáticamente, o agregar entradas manuales para elegir entre Debug y Release.

### Estado verificado y cautelas

La configuración del archivo fue revisada en la rama `main` y contiene únicamente `workflow_dispatch`, además de los pasos para construir y subir el APK Release firmado. Esta revisión confirma la configuración, **no** que una ejecución reciente haya terminado correctamente.

No declarar una compilación release firmada como validada hasta comprobar que GitHub Actions finalizó correctamente, que el artefacto `LManager-release-signed-apk` existe y que el APK se instala y funciona en un dispositivo de prueba. Una compilación exitosa no sustituye las pruebas funcionales ni las verificaciones criptográficas de extremo a extremo.

Los artefactos de GitHub Actions son temporales y caducan según el período de retención configurado.

---

## 11. Funciones implementadas y funciones pendientes

### Implementado en el código actual

- [x] Proyecto Android con Kotlin y Jetpack Compose.
- [x] Nombre visible LManager.
- [x] Contraseña maestra inicial.
- [x] Persistencia local de perfiles mediante Room.
- [x] Perfil independiente por aplicación.
- [x] Clave ECDSA P-256 independiente por perfil.
- [x] Almacenamiento local cifrado de claves privadas.
- [x] Exportación de clave pública PEM.
- [x] Crear, verificar y restaurar respaldos cifrados `.lmbak` individuales.
- [x] Crear un respaldo completo cifrado con todas las aplicaciones e identidades.
- [x] Restaurar desde la opción común de restauración, detectando automáticamente respaldo individual o completo.
- [x] Documentar el formato completo en `docs/FORMATO_RESPALDO.md`.
- [x] Emisión de licencias temporales.
- [x] Emisión de licencias perpetuas.
- [x] Vinculación de licencia a un código de dispositivo introducido por el operador.
- [x] Firma criptográfica del payload.
- [x] Persistencia local del historial.
- [x] Copiar licencia al portapapeles.
- [x] Compartir licencia como archivo `.lic`.
- [x] Workflow manual de GitHub Actions para construir y subir APK Release firmado (la ejecución real debe comprobarse antes de considerar validada la distribución).

### Pendiente de desarrollo o validación

- [ ] Probar instalación y primer inicio en teléfono Android físico.
- [ ] Probar registro de varias aplicaciones y confirmar separación real de claves.
- [ ] Probar exportación PEM y verificar la firma con un verificador independiente.
- [ ] Probar emisión temporal, perpetua, fechas y errores de entrada.
- [ ] Integrar el verificador v1 en una aplicación cliente de prueba.
- [ ] Probar una licencia real de extremo a extremo con Peter Services antes de declarar compatibilidad.
- [ ] Probar crear, verificar, restaurar y compartir archivos `.lmbak` individuales y completos en un dispositivo Android físico.
- [ ] Probar restauración del respaldo completo después de desinstalar/borrar datos y en un segundo teléfono; comprobar que cada Key ID y clave pública coincidan con los originales.
- [ ] Probar archivos completos con contraseña incorrecta, contenido alterado, archivo truncado, perfiles duplicados y un perfil local preexistente con el mismo ID.
- [ ] Probar restauración después de desinstalar/borrar datos y en un segundo teléfono.
- [ ] Crear flujo de bloqueo al volver del segundo plano e inactividad.
- [ ] Definir recuperación segura de acceso cuando se olvida la contraseña maestra.
- [ ] Establecer límite de intentos y protección contra intentos reiterados.
- [ ] Añadir pruebas unitarias de serialización, emisión y verificación criptográfica.
- [ ] Añadir pruebas instrumentadas de Room y Android Keystore.
- [ ] Añadir Gradle Wrapper.
- [ ] Separar interfaz, ViewModel, repositorios y servicios de dominio: actualmente buena parte está concentrada en `MainActivity.kt`.
- [ ] Añadir migraciones de Room antes de cambiar el esquema de datos.
- [ ] Permitir editar metadatos de perfiles, y definir cuidadosamente qué ocurre al eliminar un perfil.
- [ ] Tratar claves huérfanas si falla el guardado del perfil después de crear el alias en Keystore.
- [ ] Diseñar versión release, firma de distribución y gestión segura de la clave de firma Android.
- [ ] Revisar y reforzar validación de campos, límites de duración y mensajes de error.
- [ ] Añadir exportación/respaldo de historial que no exponga material privado.
- [ ] Validar el comportamiento de archivos compartidos en diferentes versiones de Android.

---

## 12. Decisiones que deben conservarse en futuras sesiones

1. **LManager es multiaplicación.** No cambiar el diseño para hacerlo exclusivo de Peter Services.
2. **El uso principal es desde el teléfono.** No debe requerir PC para registrar aplicaciones ni emitir licencias.
3. **El panel web es posterior.** No mezclar su backend o modelo de licencias con este desarrollo móvil sin decisión explícita.
4. **El sistema anterior de licencias también queda aplazado.** Este repositorio es un proyecto separado.
5. **Una clave por aplicación.** Evitar compartir la misma clave privada entre productos.
6. **Identidades de licencia recuperables mediante respaldo cifrado.** La clave privada ECDSA de cada perfil se genera para poder respaldarse: se cifra localmente con AES-GCM y una clave AES protegida por Android Keystore. La clave privada no se exporta en claro; el archivo `.lmbak` la protege con contraseña independiente. Esta arquitectura no ofrece la misma garantía de no exportabilidad que una clave ECDSA generada directamente dentro del hardware seguro.
7. **Formato actual: LMANAGER-LICENSE v1 / ECDSA P-256 / SHA256withECDSA.** No cambiarlo de manera silenciosa.
8. **Activación offline.** El archivo se firma en el teléfono y puede verificarse localmente en la aplicación cliente cuando esta tenga la clave pública correspondiente.
9. **La recuperación depende de `.lmbak`.** Se puede crear un respaldo individual por perfil o un respaldo completo con todas las aplicaciones e identidades. Guardar los archivos fuera del teléfono y sus contraseñas por separado. Una clave antigua no exportable que ya se haya perdido no puede reconstruirse desde la clave pública ni desde el keystore de firma Android.
10. **No declarar una compilación como prueba funcional.** Después de cada cambio importante, verificar CI y probar en un dispositivo real cuando el flujo dependa de Android.

---

## 13. Guía para continuar el trabajo

Antes de implementar una modificación futura:

1. Leer este manual y el `README.md`.
2. Revisar la versión actual del código en `main`; este manual puede quedar desactualizado.
3. Identificar si el cambio afecta el contrato de licencia. Si lo afecta, actualizar `docs/FORMATO_LICENCIA.md` y planificar compatibilidad con clientes.
4. Mantener separadas las claves de cada perfil y evitar cualquier registro de claves privadas en logs, archivos compartidos o la base de datos.
5. Implementar cambios pequeños y coherentes, preferiblemente con pruebas.
6. Confirmar el resultado de GitHub Actions.
7. Probar en teléfono las operaciones criptográficas, el almacenamiento y el intercambio de archivos.
8. Actualizar este documento en el mismo cambio cuando cambien las funciones, decisiones o limitaciones.

### Regla de documentación

Este archivo describe lo que existe y lo que se ha decidido, no lo que se espera implementar como si ya estuviera hecho. Marcar las funciones como implementadas solamente después de comprobarlas en el código; marcar como probadas solamente después de ejecutar la prueba correspondiente.

---

## 14. Enlaces del proyecto

- [Repositorio LManager-App](https://github.com/MomoSad26/LicenseManager-App)
- [Rama main](https://github.com/MomoSad26/LicenseManager-App/tree/main)
- [README](README.md)
- [Formato de licencia v1](docs/FORMATO_LICENCIA.md)
- [Workflow Android](.github/workflows/android.yml)
- [Última compilación verificada](https://github.com/MomoSad26/LicenseManager-App/actions/runs/50653685511)


## 15. Firma Android release

La compilación release utiliza una identidad de firma Android independiente de las claves ECDSA que LManager crea para emitir licencias.

- El keystore de distribución se mantiene fuera del repositorio.
- GitHub Actions recibe el keystore mediante el secreto `ANDROID_KEYSTORE_BASE64` y las credenciales mediante `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` y `ANDROID_KEY_PASSWORD`.
- El workflow reconstruye el archivo temporalmente dentro de `$RUNNER_TEMP`, limita sus permisos y lo elimina al finalizar.
- Gradle lee las credenciales desde variables de entorno; no hay contraseñas escritas en los archivos versionados.
- El workflow actual se ejecuta únicamente de forma manual y genera el APK Release firmado. No tiene disparadores de push ni de pull request.
- El artefacto se publica como `LManager-release-signed-apk` con retención de 30 días.
- `.gitignore` excluye archivos `.jks` y `.keystore`.

### 15.1 Diferencia entre el keystore Android y el respaldo de licencias

No confundir estos dos archivos: cumplen funciones distintas y ninguno sustituye al otro.

| Archivo | Qué protege | Para qué se utiliza |
|---|---|---|
| `lmanager-release.jks` (si es el keystore configurado para release) | La identidad de firma Android de la aplicación LManager | Firmar el APK para publicar actualizaciones que Android reconozca como procedentes del mismo desarrollador |
| `.lmbak` | La identidad ECDSA de un perfil de aplicación registrado dentro de LManager | Recuperar la capacidad de emitir licencias para ese producto |

El archivo `.jks` es un almacén binario; es normal que no se pueda leer como texto. Puede contener una entrada de clave privada, pero eso no significa que contenga las claves ECDSA usadas para firmar las licencias de los productos. La clave privada Android tampoco se debe compartir ni subir al repositorio.

Para inspeccionar el almacén desde Windows:

1. Abrir la carpeta donde está `lmanager-release.jks`.
2. Escribir `cmd` en la barra de direcciones del Explorador y pulsar Enter.
3. Ejecutar:

```bash
keytool -list -v -keystore lmanager-release.jks
```

4. Introducir la contraseña cuando la solicite. La consola no muestra los caracteres mientras se escriben; es normal.
5. Revisar `Alias name` y `Entry type`. Una entrada `PrivateKeyEntry` indica que existe una entrada de clave privada asociada a un certificado.

Si Windows indica que `keytool` no se reconoce, hay que instalar/configurar un JDK y agregar su carpeta `bin` al PATH, o ejecutar `keytool.exe` usando su ruta completa. No pegar contraseñas, claves privadas ni el archivo JKS en chats o incidencias.

**Estado:** configuración del workflow revisada en `main`. La firma y el artefacto release deben considerarse verificados solamente después de una ejecución exitosa de `assembleRelease` y de comprobar e instalar el APK generado.


## 16. Actualización — respaldo completo (20-12-2026)

Se añadió a `main` la función de respaldo completo. El botón **Respaldo completo** aparece en el encabezado de la pantalla Aplicaciones, junto al botón **Restaurar respaldo**. El usuario puede generar un único archivo `.lmbak` que contiene todos los perfiles registrados y sus identidades ECDSA originales.

### Comportamiento actual

- Crear solicita contraseña y confirmación; la contraseña debe tener al menos 12 caracteres.
- El archivo se genera con nombre `LManager-Completo-<timestamp>.lmbak` y se comparte mediante el flujo de compartir de Android.
- Restaurar usa el mismo selector de archivo para respaldos individuales y completos. El código reconoce `LMANAGER-FULL-BACKUP` y dirige el archivo a `FullBackupManager`; los respaldos individuales siguen usando `IdentityBackupManager`.
- Un respaldo completo restaura todos los perfiles incluidos. Si un ID ya existe localmente, la fila Room correspondiente se reemplaza; perfiles no incluidos se conservan.
- La restauración recupera las claves originales, por lo que el `keyId` (UUID del perfil) y la clave pública permanecen iguales a los que tenían las licencias previamente emitidas.

### Límites y precauciones

- No se incluyen licencias del historial, contraseña maestra, preferencias ni keystore de firma del APK.
- El archivo y su contraseña deben guardarse fuera del teléfono y por separado. Mantener al menos dos copias.
- No se debe prometer recuperación automática sin el archivo y su contraseña.
- La validación criptográfica previa reduce errores de formato y de parejas de claves, pero la importación al Keystore y la escritura Room no son todavía una única operación atómica.
- La implementación está publicada en `main`, pero **no debe considerarse probada** hasta compilar el APK, instalarlo y probar creación/restauración en un dispositivo físico y en un segundo teléfono.

### Commits de implementación

- `09741c4` — detección del formato de respaldo completo.
- `0d6c653` — restauración común para archivos individuales y completos.
- `7197f93` — documentación técnica del formato completo.
- `f33b98f` — actualización previa del manual para el respaldo completo.

Los commits anteriores se encuentran en el historial de `main`. Consultar siempre el código más reciente antes de hacer cambios posteriores.
