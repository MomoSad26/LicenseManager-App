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
- Copia del contenido de una licencia y posibilidad de compartir el archivo.
- Acceso inicial protegido por contraseña maestra local.

### Fuera del alcance actual

- Panel web privado.
- Servidor, API o sincronización en la nube.
- Emisión desde una computadora como requisito.
- Revocación remota instantánea de licencias offline.
- Gestión de renovaciones o aprobaciones remotas.
- Importación, restauración o migración de claves privadas entre teléfonos.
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
| Versión inicial | `1.0.0` |
| Version code | `1` |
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

La variante `debug` agrega el sufijo `.debug` al Application ID y `-debug` al nombre de versión. El APK generado por el flujo actual es un APK de depuración; no es todavía un paquete release preparado para distribución pública.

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
│       │       ├── LocalPasswordStore.kt
│       │       └── SigningKeyManager.kt
│       └── res/
│           ├── values/styles.xml
│           └── xml/file_paths.xml
├── docs/
│   └── FORMATO_LICENCIA.md
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
├── README.md
└── manual_contexto_LManagerApp.md
```

### Responsabilidad de los archivos

- `MainActivity.kt`: punto de entrada, control de acceso mediante contraseña, navegación inferior y pantallas de Aplicaciones, Emitir e Historial. Contiene actualmente gran parte de la interfaz y de la coordinación de acciones.
- `data/LicenseDatabase.kt`: entidades Room, DAO, base de datos y singleton de acceso.
- `security/SigningKeyManager.kt`: creación y uso de pares de claves en Android Keystore y exportación PEM de la clave pública.
- `security/LocalPasswordStore.kt`: generación de sal, derivación PBKDF2 y verificación de la contraseña maestra.
- `license/LicenseIssuer.kt`: creación del payload, serialización, firma y envoltura JSON del archivo `.lic`.
- `docs/FORMATO_LICENCIA.md`: contrato técnico de la licencia v1 y ejemplo inicial de verificación Kotlin para aplicaciones cliente.
- `.github/workflows/android.yml`: compilación automática y publicación del artefacto APK en GitHub Actions.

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
2. Se forma un alias único para Android Keystore.
3. Se crea una clave ECDSA P-256.
4. Se guarda el perfil en Room.
5. El perfil aparece en el catálogo.

Cada perfil tiene una clave de firma distinta. La aplicación permite seleccionar el perfil y compartir/exportar su clave pública en formato PEM.

La interfaz muestra la advertencia de que perder el acceso a la clave privada puede impedir nuevas emisiones con esa identidad.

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

El DAO permite observar perfiles, insertar perfiles, observar licencias por aplicación e insertar licencias. No existen operaciones de edición o eliminación de perfiles/licencias ni migraciones versionadas de la base de datos.

---

## 7. Seguridad y administración de claves

### 7.1 Algoritmo y almacenamiento

Cada aplicación obtiene un par de claves:

- Curva elíptica: `secp256r1` / NIST P-256.
- Uso: firmar y verificar.
- Digest: SHA-256.
- API de firma: `SHA256withECDSA`.
- Proveedor de almacenamiento: `AndroidKeyStore`.

La clave privada se genera dentro de Android Keystore y LManager no implementa una función para exportarla. La clave pública se puede recuperar desde el certificado del alias y exportarse como PEM SubjectPublicKeyInfo.

La implementación no solicita explícitamente StrongBox ni comprueba si la clave está respaldada por hardware. Por tanto, no se debe afirmar que todas las claves están siempre dentro de hardware seguro: eso depende del dispositivo y de la implementación Android.

La configuración actual no requiere autenticación biométrica o PIN de usuario para cada firma (`setUserAuthenticationRequired(false)`).

### 7.2 Regla de separación por aplicación

Cada perfil tiene su propio alias y par de claves. No reutilizar una única clave privada para todos los productos. La aplicación cliente debe recibir e incorporar solamente la clave pública que corresponde a su perfil.

### 7.3 Riesgo de pérdida y recuperación

La arquitectura elegida prioriza que la clave privada no sea exportable. Eso tiene una consecuencia operativa esencial:

- Si el teléfono se pierde, se restaura o la clave deja de estar disponible, LManager puede no poder volver a firmar licencias con esa identidad.
- Desinstalar la aplicación o borrar sus datos puede dejar inaccesible la clave de Android Keystore y/o eliminar el perfil local que contiene el alias.
- La exportación PEM conserva la parte pública, pero no permite volver a firmar.
- No existe todavía mecanismo de recuperación, migración, rotación asistida o copia de seguridad de claves privadas.

**Antes de usar LManager como emisor de producción, se debe definir y probar un procedimiento de recuperación/rotación de identidades.** No se debe confiar la continuidad de una línea de producto a una única copia de una clave sin un plan de contingencia.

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

## 10. Compilación automática y estado verificado

El archivo `.github/workflows/android.yml` ejecuta la compilación en:

- Push a `main`.
- Pull request hacia `main`.
- Ejecución manual mediante `workflow_dispatch`.

El workflow actual:

1. Usa Ubuntu.
2. Configura JDK 17.
3. Configura Android SDK con platform-tools, Android 35 y Build Tools 35.0.0.
4. Instala Gradle 8.9.
5. Ejecuta `gradle --no-daemon assembleDebug`.
6. Sube `app/build/outputs/apk/debug/*.apk` como artefacto `LManager-debug-apk`.
7. Conserva el artefacto durante 14 días.

Se actualizó el workflow a versiones recientes de las acciones porque el setup anterior intentaba instalar el paquete retirado `tools` del Android SDK.

### Última compilación verificada al redactar este documento

| Dato | Valor |
|---|---|
| Resultado | Correcto / success |
| Workflow run | `50653685511` |
| Commit compilado | `fdd8ea90be913aa58c8a6bc306a0f2798bb1cf3a` |
| Artefacto | `LManager-debug-apk` |
| Tamaño reportado | 16.083.116 bytes |
| Expiración del artefacto | 3 de enero de 2027 |
| Enlace de ejecución | [Ver GitHub Actions](https://github.com/MomoSad26/LicenseManager-App/actions/runs/50653685511) |

Esta compilación confirma que `assembleDebug` y la subida del artefacto finalizaron correctamente. No equivale a una prueba funcional en teléfono físico, prueba criptográfica completa de extremo a extremo, ni a una compilación release firmada para producción.

Los artefactos de GitHub Actions son temporales. Si ya expiraron, se debe ejecutar nuevamente el workflow para obtener otro APK.

---

## 11. Funciones implementadas y funciones pendientes

### Implementado en el código actual

- [x] Proyecto Android con Kotlin y Jetpack Compose.
- [x] Nombre visible LManager.
- [x] Contraseña maestra inicial.
- [x] Persistencia local de perfiles mediante Room.
- [x] Perfil independiente por aplicación.
- [x] Clave ECDSA P-256 por perfil en Android Keystore.
- [x] Exportación de clave pública PEM.
- [x] Emisión de licencias temporales.
- [x] Emisión de licencias perpetuas.
- [x] Vinculación de licencia a un código de dispositivo introducido por el operador.
- [x] Firma criptográfica del payload.
- [x] Persistencia local del historial.
- [x] Copiar licencia al portapapeles.
- [x] Compartir licencia como archivo `.lic`.
- [x] CI para construir y subir APK debug.

### Pendiente de desarrollo o validación

- [ ] Probar instalación y primer inicio en teléfono Android físico.
- [ ] Probar registro de varias aplicaciones y confirmar separación real de claves.
- [ ] Probar exportación PEM y verificar la firma con un verificador independiente.
- [ ] Probar emisión temporal, perpetua, fechas y errores de entrada.
- [ ] Integrar el verificador v1 en una aplicación cliente de prueba.
- [ ] Probar una licencia real de extremo a extremo con Peter Services antes de declarar compatibilidad.
- [ ] Definir recuperación, migración y rotación de identidades criptográficas.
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
6. **Clave privada no exportable desde LManager.** Actualmente reside en Android Keystore; la exportación prevista y disponible es solamente de la clave pública.
7. **Formato actual: LMANAGER-LICENSE v1 / ECDSA P-256 / SHA256withECDSA.** No cambiarlo de manera silenciosa.
8. **Activación offline.** El archivo se firma en el teléfono y puede verificarse localmente en la aplicación cliente cuando esta tenga la clave pública correspondiente.
9. **No prometer recuperación de claves todavía.** Es una limitación real que debe resolverse antes del uso crítico o comercial.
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


## 15. Firma Android release (configuración añadida)

La compilación release utiliza una identidad de firma Android independiente de las claves ECDSA que LManager crea para emitir licencias.

- El keystore de distribución se mantiene fuera del repositorio.
- GitHub Actions recibe el keystore mediante el secreto `ANDROID_KEYSTORE_BASE64` y las credenciales mediante `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` y `ANDROID_KEY_PASSWORD`.
- El workflow reconstruye el archivo temporalmente dentro de `$RUNNER_TEMP`, limita sus permisos y lo elimina al finalizar.
- Gradle lee las credenciales desde variables de entorno; no hay contraseñas escritas en los archivos versionados.
- Push a `main` y ejecución manual generan APK debug y, cuando están disponibles los secretos, APK release firmado. Los pull requests generan solamente debug, para no exponer secretos a código de PR.
- El artefacto release se publica como `LManager-release-signed-apk` con retención de 30 días.
- `.gitignore` excluye archivos `.jks` y `.keystore`.

**Estado:** configuración preparada en el repositorio; no declarar el APK firmado hasta que GitHub Actions complete con éxito el paso `assembleRelease` y se verifique el artefacto resultante.
