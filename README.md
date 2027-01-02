# LManager

**LManager** is an Android-first, offline-capable license issuer for managing multiple applications from one phone.

## Features

- Register multiple products/apps in one local catalog.
- Generate an independent ECDSA P-256 signing identity for every registered app.
- Maintain one long-lived ECDSA P-256 root authority that certifies application signing identities.
- Issue device-bound, time-limited or perpetual **LMANAGER-LICENSE v2** files.
- Include the issuer public key, root public key and root-signed issuer certificate in each v2 license.
- Keep imported history and pending licenses in local Room storage.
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

La primera raíz se inicializa explícitamente con **Crear / exportar clave raíz pública**. La emisión y los respaldos completos se detienen si la raíz no está disponible; no la regeneran silenciosamente. Después de reinstalar, restaura el respaldo completo v2, v3, v4 o v5 antes de emitir nuevas licencias.

1. Use **Clave raíz pública** to export the root PEM for pinning in client applications.
2. Create **Respaldo completo** with a separate strong password (at least 12 characters) and save the resulting `.lmbak` outside the phone.
3. Restore that full backup after reinstalling LManager or changing devices. It restores the root authority and all product signing identities.
4. Keep at least two copies of the full backup and store the password separately.

Individual profile backups remain available for recovering one product key, but they do not contain the root authority. They are not a substitute for a full backup when preserving the trust root.

See [docs/FORMATO_RESPALDO.md](docs/FORMATO_RESPALDO.md) for backup formats and [docs/FORMATO_LICENCIA.md](docs/FORMATO_LICENCIA.md) for the v2 license contract, compatibility, and client verification requirements.

## Compatibility

- Newly issued licenses use v2.
- Older v1 licenses remain documented. They do not contain their public key or a root-signed issuer certificate.
- Full backup v5 adds manual import states to v4. Full backup v4 adds administrative annulments; v3 adds clients, license history, links, renewals and reminder timestamps. Full backup v2 includes the root authority. Existing full backup v1 files remain restorable, but do not contain a root authority.

## Build

The GitHub Actions workflow currently supports a manual signed release build. It requires the repository signing secrets documented in `manual_contexto_LManagerApp.md`. The project uses Android Gradle Plugin 8.7.3, Gradle 8.9 and JDK 17.

## Android client integration

Use the [offline license clock](android-license-sdk/README.md) in every Android client. Updating the issuer alone does not update installed clients. The v2 format and signing keys remain compatible.

Para integrar LManager en una nueva aplicación, consulta el [prompt maestro de integración de licencias](docs/PROMPT_MAESTRO_INTEGRACION_LICENCIAS.md).

## Clientes, emisión y renovaciones · 1.2.1

- En **Clientes → Nuevo cliente**, escribe el nombre obligatorio y, si quieres, el teléfono. 👤 abre el selector de Android para elegir un número y rellenar ambos campos. La app solo solicita el contacto elegido. Ocho dígitos locales reciben +53. Para otros países escribe el prefijo internacional.
- Busca por nombre o teléfono y pulsa una ficha para consultar aplicaciones, dispositivos y vigencia, editarla o eliminarla. Eliminar desvincula las licencias sin cambiar los documentos firmados. La vigencia se calcula con la fecha de emisión y el vencimiento de las licencias cuya importación confirmaste. LManager no detecta la importación: la confirmas manualmente.
- En **Clientes → Sin vincular**, revisa los nombres históricos y sus dispositivos. Pulsa **Vincular** para elegir una ficha o **Crear cliente y vincular** para registrar al titular de esa licencia. Repite para cada registro. El sistema no fusiona nombres iguales. Puedes corregir la asociación en **Cambiar ficha**.
- En **Emitir**, la lupa permite elegir una ficha. Escribir o editar el nombre manualmente deja la emisión sin vincular. El teléfono y el identificador interno no se incluyen en el archivo .lic. Después de firmar, la emisión se guarda en **Pendientes** y pregunta si el cliente ya importó la licencia. **Sí** la pasa a Historial; **No** la deja en Pendientes. Desde Pendientes puedes volver a compartir el mismo archivo y confirmar su importación después. El vencimiento empieza al firmar y no cambia al moverla entre estados. Tras una emisión correcta hay una espera global de 30 segundos.
- **Historial** muestra diez resultados por página. Filtra por aplicación, nombre o teléfono. **Por vencer** incluye los próximos diez días, en orden de urgencia. El botón **Recordatorio** requiere una ficha con teléfono y prepara el mensaje de WhatsApp. Confirma tú el envío. La fecha de preparación no acredita entrega.
- Usa **Renovar** para precargar los datos. Revisa la duración antes de firmar. Para el mismo perfil de aplicación y código de dispositivo se toma el mayor vencimiento entre licencias importadas, no anuladas ni eliminadas, incluso si el nombre o la ficha cambian. Las pendientes no cuentan para renovaciones, vigencia del cliente, Por vencer ni recordatorios. No se suman licencias solapadas entre sí. Antes de firmar comprueba el desglose de días pendientes y nuevos. Si falta historial, recupera el respaldo completo v3 antes de renovar. Si sigue vigente, los días se añaden al vencimiento anterior. Si ya venció, se cuentan desde ahora. La fecha de emisión sigue siendo la real y durationDays refleja el plazo añadido. Las anteriores vigentes de esa instalación se conservan como renovadas y deja de generar avisos. Entrega el nuevo archivo al cliente para que lo importe. LManager no revoca archivos ya entregados.
- La base Room migra de 1, 2, 3 o 4 a 5 conservando las licencias originales. Crea un **Respaldo completo v5** nuevo después de actualizar y guarda el archivo y su contraseña por separado. Los respaldos completos v1–v4 siguen siendo importables; sus licencias se consideran parte del Historial.

## Eliminar una entrada del historial · 1.2.2

En **Historial**, pulsa **Eliminar** en la licencia y revisa el cliente, la aplicación, el dispositivo y la emisión antes de confirmar. Solo se mueve esa entrada. Sale de **Todas**, **Por vencer** y **Sin vincular** y deja de generar recordatorios. Para recuperarla, abre **Historial → Papelera → Restaurar**. Se aplican los filtros de nombre, teléfono y aplicación. Si no la encuentras, borra la búsqueda y selecciona todas las aplicaciones.

El borrado es reversible. La ficha del cliente conserva el historial, pero una licencia en la papelera queda excluida del cálculo de renovaciones y no puede usarse como licencia base. El archivo `.lic` ya entregado al cliente sigue funcionando: mover el registro a la papelera en LManager no revoca licencias offline. Al restaurar el registro, vuelve a estar disponible para futuras renovaciones, siempre respetando su vencimiento firmado. No utilices la papelera para anular una emisión equivocada o revocar una licencia. Restaurar tampoco amplía el plazo ni vuelve a activar una emisión sustituida.

Los respaldos completos nuevos incluyen la papelera. Al reinstalar con un respaldo anterior a la eliminación, la entrada puede aparecer de nuevo. Al combinar datos, prevalece el estado local de cada licencia ya existente.

## Anular una emisión y confirmar la base · 1.2.3

**Eliminar** mueve la fila a una papelera recuperable y la excluye de futuras renovaciones mientras permanezca allí. **Anular emisión** es una exclusión administrativa irreversible en LManager. Úsala solo para emisiones erróneas que no entregaste. Esta acción no revoca licencias offline ni cambia ningún vencimiento ya firmado.

1. En Historial (o Papelera), busca por dispositivo y aplicación. Identifica la emisión equivocada por su fecha, cliente y vencimiento. Pulsa **Anular emisión**, lee la confirmación y confirma que no se entregó.
2. Se registra la fecha de anulación y se deshabilita copiar/compartir esa emisión. Sale de las licencias vigentes del cliente, de Por vencer y de las candidatas a renovación. La fila y su documento firmado se conservan para auditoría.
3. La vigencia local se recalcula para ese perfil y dispositivo usando el mayor vencimiento no anulado, incluso si la licencia anterior figuraba como renovada. Se recuperan los vínculos de vigencia y los recordatorios si corresponde. Una emisión posterior no anulada conserva todo su plazo firmado.
4. En Emitir, selecciona el perfil y el código del dispositivo, y confirma en **Seleccionar licencia base** cuál tiene realmente instalada el cliente. Se muestran fecha y hora, vencimiento, días restantes e identificador. Si hay otra emisión no anulada de mayor vigencia, revisa el historial y anula la equivocada antes de continuar. No se descuenta tiempo de una licencia legítima sin confirmación. Si no queda una licencia vigente, el plazo nuevo comienza al emitir.
5. Revisa el desglose antes de firmar. Ejemplo: una emisión errónea de 27 días no entregada se anula, quedan los 20 días legítimos, compras 7, el nuevo vencimiento es el anterior + 7 días. El archivo v2 y las claves siguen siendo compatibles.

**Respaldos.** Crea un respaldo completo v5 nuevo tras actualizar. Contiene los estados de importación, registros anulados y papelera, además de la raíz, perfiles, clientes e historial. Los respaldos v1–v4 siguen siendo importables; sus registros históricos se consideran importados. El archivo firmado y el estado local se conservan por separado.


### Regla de la papelera y renovaciones

Las licencias con `deletedAt` quedan fuera de la selección de licencia base y del cálculo de renovaciones. Restaurar limpia `deletedAt` y permite considerarlas otra vez según su vigencia firmada. Esto solo cambia el estado local del emisor; no revoca archivos `.lic` ya entregados. La eliminación automática a los 30 días aún no está implementada.

### Código de dispositivo y hora

El código se calcula de forma determinista a partir del SSAID de Android y el Package ID de esta app. Es específico por aplicación y normalmente se conserva tras reinstalar con la misma firma y usuario. Puede cambiar tras restablecer el teléfono de fábrica, cambiar usuario o cambiar la firma. La hora automática no es condición para usar la aplicación. El control offline compara UTC con tiempo monotónico y bloquea ante desvíos de 24 horas o más; no puede confirmar completamente el tiempo transcurrido durante un apagado.