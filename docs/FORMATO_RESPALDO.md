# Formato de respaldo de identidades LManager

LManager admite respaldos portátiles cifrados `.lmbak`. Estos archivos permiten recuperar claves después de desinstalar la aplicación, borrar sus datos o cambiar de teléfono.

## Respaldo individual v1

Los respaldos individuales conservan el formato `LMANAGER-IDENTITY-BACKUP` v1. Contienen la identidad de firma de un perfil (metadatos, clave privada PKCS#8 y clave pública SPKI) cifrada con:

- PBKDF2-HMAC-SHA256, 600.000 iteraciones.
- Clave AES de 256 bits.
- AES-256-GCM, nonce de 12 bytes y etiqueta de autenticación de 128 bits.
- Salt aleatorio de 16 bytes.
- Contraseña independiente de al menos 12 caracteres.

La autoridad raíz no se incluye en un respaldo individual.

## Respaldo completo v5 (recomendado)

El respaldo completo usa el formato `LMANAGER-FULL-BACKUP`, versión 5, y contiene en un único archivo cifrado:

- Clientes con teléfonos opcionales, historial íntegro de licencias importadas y pendientes, sus fechas de confirmación, vínculos, sustituciones y última preparación de recordatorio, papelera y anulaciones administrativas.
- Todos los perfiles de aplicaciones registrados.
- La clave privada y pública de emisión de cada perfil.
- La identidad de la autoridad raíz (clave privada PKCS#8, clave pública SPKI y huella).
- Los metadatos necesarios para comprobar las identidades.

Parámetros criptográficos:

| Campo | Valor |
|---|---|
| KDF | PBKDF2-HMAC-SHA256 |
| Iteraciones | 600.000 |
| Clave derivada | 256 bits |
| Cifrado/autenticación | AES-256-GCM |
| Salt | 16 bytes aleatorios |
| Nonce | 12 bytes aleatorios |
| Etiqueta | 128 bits |
| Contraseña | mínimo 12 caracteres |
| Tamaño máximo | 10 MiB |

El AAD es `LMANAGER-FULL-BACKUP|5|PBKDF2WithHmacSHA256|600000|AES-256-GCM`.

Antes de restaurar, LManager descifra el contenido, valida los perfiles y Package IDs, verifica todas las parejas privada/pública ECDSA P-256 y comprueba que la huella de la autoridad raíz corresponda a su clave pública. Solo después importa las identidades.

### Recuperación tras reinstalación

En una primera instalación, inicializa la autoridad raíz desde **Crear / exportar clave raíz pública** antes de emitir licencias o crear el primer respaldo completo. La emisión y el respaldo completo no regeneran una raíz ausente: muestran un error y requieren restaurar el respaldo o inicializar explícitamente una raíz nueva.


1. Antes de desinstalar o cambiar de teléfono, crea **Respaldo completo**.
2. Guarda al menos dos copias fuera del dispositivo.
3. Conserva la contraseña de respaldo en un lugar separado.
4. En la instalación nueva, usa **Restaurar respaldo** e introduce la contraseña.

Restaurar este respaldo completo permite que LManager vuelva a emitir licencias con una clave de emisión recuperada y con la misma autoridad raíz que ya reconocen las aplicaciones cliente.

### Compatibilidad

La versión 5 conserva el contenido de v4 y añade importedAt a cada emisión. Un valor nulo significa pendiente de importación; un timestamp confirma la importación manual. Los respaldos v1–v4 se siguen aceptando y sus emisiones se consideran históricas/importadas. Las fechas firmadas no cambian al restaurar o cambiar el estado local.

La versión 3 añade los arreglos clients e history al contenido cifrado. La versión 2 sigue siendo válida para recuperar raíz y perfiles. Las versiones 1 y 2 no traen agenda ni historial. Cada versión usa su propio número en el AAD. Para abrir v3 usa LManager 1.2.0 o posterior.

Al importar se conservan los clientes y licencias locales con el mismo identificador y se agregan los registros ausentes. No se fusionan personas por nombre. Los perfiles con el mismo identificador se reemplazan. La escritura de Room es transaccional, aunque la importación de claves ocurre por separado. La espera temporal de emisión y la contraseña maestra no se transfieren.

LManager continúa aceptando respaldos completos v1. Estos contienen perfiles e identidades de emisión, pero no la autoridad raíz. Si se restaura un respaldo v1, no se recupera la raíz anterior; para mantener la confianza de clientes existentes se necesita un respaldo completo v2, v3, v4 o v5 de la instalación que creó la raíz.

Los respaldos individuales v1 siguen siendo válidos para recuperar una sola identidad de aplicación, pero no sustituyen al respaldo completo cuando se necesita recuperar la autoridad raíz.

## Protección y límites

- La contraseña no se guarda y no se puede recuperar desde LManager.
- No guardes la contraseña junto al archivo de respaldo.
- No compartas un respaldo completo: contiene claves privadas de emisión y de autoridad raíz.
- La clave raíz pública se puede distribuir a las aplicaciones; la privada nunca debe incluirse en la aplicación cliente.
- Si se pierden el respaldo completo y su contraseña, no será posible recuperar la raíz anterior.

### Papelera del historial

El campo opcional `deletedAt` conserva la fecha de eliminación en segundos UTC en cada registro de history. La ausencia de este campo en un respaldo v3 anterior indica una entrada visible. La restauración conserva el estado local cuando el identificador ya existe. Las licencias en papelera se incluyen en el respaldo cifrado para conservar su estado reversible, pero se excluyen del cálculo de renovaciones mientras `deletedAt` tenga valor. Al restaurarlas, se limpia el estado de papelera y pueden volver a considerarse según las reglas de vigencia. La papelera no revoca archivos `.lic` ya distribuidos. La eliminación automática después de 30 días no forma parte de esta regla y queda pendiente.

### Anulaciones y restauración

La fecha opcional `annulledAt` se guarda dentro del ciphertext autenticado de v4 y se conserva en v5. Si existe, la emisión queda fuera de los cálculos de vigencia y recordatorios, con independencia de deletedAt. Al importar se conservan las anulaciones ya existentes. Se incorporan las del respaldo cuando coincide el identificador y el JSON firmado, y se recalculan las relaciones de vigencia de los dispositivos afectados en la misma transacción Room. Una restauración de una copia antigua en una instalación vacía no puede reconstruir anulaciones posteriores al respaldo. No hay revocación offline de archivos ya distribuidos.


La política del emisor es reversible: los elementos con `deletedAt` se conservan en respaldo, quedan fuera de la selección/cálculo de renovaciones, y vuelven a considerarse al restaurarlos. Las licencias con `importedAt` nulo se conservan como pendientes y se excluyen de vigencia, renovaciones, vencimientos próximos y recordatorios. No hay purga automática a los 30 días implementada.