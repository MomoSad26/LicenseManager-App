# PROMPT MAESTRO — INTEGRACIÓN OBLIGATORIA DE LICENCIAS LMANAGER

**Versión 2.3 — Activación, protección del reloj y renovación con licencia base confirmada**

Quiero que esta aplicación incluya un sistema de licencias obligatorio, integrado desde el principio, compatible con mi infraestructura existente de LManager.

Si la aplicación ya está desarrollada, integra el sistema respetando su arquitectura, identidad, diseño, funcionalidades, datos existentes y compatibilidad con futuras actualizaciones.

La aplicación estará destinada a distribución comercial y deberá funcionar completamente offline.

## 1. REPOSITORIOS OFICIALES DE REFERENCIA

Antes de escribir o modificar código, revisa los siguientes repositorios de mi propiedad y sus versiones actuales.

### 1. EMISOR OFICIAL DE LICENCIAS

https://github.com/MomoSad26/LicenseManager-App

Es la autoridad oficial del formato de licencias, las firmas criptográficas, los certificados, las claves públicas y las políticas de seguridad.

Revisa especialmente:

- AGENTS.md
- README.md
- manual_contexto_LManagerApp.md
- docs/FORMATO_LICENCIA.md
- android-license-sdk/README.md
- El código fuente de emisión de licencias.
- El componente común de protección del reloj.

### 2. COMPONENTE OFICIAL DE SEGURIDAD TEMPORAL

https://github.com/MomoSad26/LicenseManager-App/tree/main/android-license-sdk

Utiliza la versión más reciente de este componente como fuente oficial de las políticas de protección contra manipulación de fecha y hora.

Revisa especialmente:

- LicenseClock.java
- ClockMonitor.java

Incorpora estos componentes en la nueva aplicación. Adáptalos únicamente cuando sea necesario por razones de compatibilidad tecnológica.

### 3. PROBADOR OFICIAL DE LICENCIAS

https://github.com/MomoSad26/Probando_licencias-1.0

Utilízalo para contrastar la validación criptográfica, el procesamiento de licencias, la importación de archivos, la activación mediante texto y las comprobaciones temporales.

Ten presente que es una herramienta privada de pruebas. Las aplicaciones comerciales deben utilizar una raíz pública oficial fijada previamente.

### 4. APLICACIÓN COMERCIAL DE REFERENCIA PRINCIPAL

https://github.com/MomoSad26/RemesasconLicencia

Nombre actual de la aplicación: Remesa Pro (antes RemLicenciada). El repositorio sigue siendo RemesasconLicencia.

Utiliza este repositorio como modelo principal de integración del sistema de licencias en una aplicación real.

Revisa especialmente:

- LicenseManager.java
- MainActivity.java
- LicenseClock.java
- ClockMonitor.java
- Pantalla de activación.
- Activación mediante archivo y texto.
- Información de licencia en Ajustes.
- Configuración de Gradle.
- AndroidManifest.xml.
- Configuración de compilación y firma.
- Workflows de GitHub Actions.
- Documentación y políticas del repositorio.

### 5. SEGUNDA APLICACIÓN COMERCIAL DE REFERENCIA

https://github.com/MomoSad26/EntreguitaApp

Para la renovación desde Ajustes usa Entreguita como referencia principal. Revisa también LicenseRenewal.java, js/app.js y styles.css. No presupongas que Remesa Pro ya incluye este procedimiento.

Utiliza este repositorio como segunda referencia para contrastar la integración en otra aplicación comercial con arquitectura e interfaz diferentes.

Revisa especialmente:

- LicenseManager.java
- LicenseActivationActivity.java
- MainActivity.java
- LicenseClock.java
- ClockMonitor.java

No copies funcionalidades comerciales de remesas, entregas ni otras áreas ajenas a la nueva aplicación.

Los repositorios anteriores son referencias de lectura. No los modifiques salvo que te lo solicite expresamente.

Si no tienes acceso a alguno de los repositorios necesarios, infórmame antes de inventar o sustituir su implementación.

Si encuentras diferencias entre implementaciones, utiliza LicenseManager-App como autoridad del contrato y de las políticas oficiales de seguridad.

## 2. OBJETIVO GENERAL

La aplicación debe permanecer completamente bloqueada hasta que el usuario disponga de una licencia válida emitida desde mi aplicación oficial LManager.

La licencia deberá estar vinculada a:

- La aplicación correspondiente.
- Su Package ID.
- El producto autorizado.
- El dispositivo o instalación correspondiente.
- La autoridad raíz oficial.
- Las condiciones de vigencia de la licencia.

No debe existir ningún modo de demostración, acceso invitado, periodo de prueba, botón para omitir la activación ni mecanismo alternativo de acceso, salvo autorización expresa de mi parte.

La aplicación debe funcionar sin necesidad de conexión a Internet para activar, comprobar y utilizar la licencia.

## 3. IDENTIDAD DE LA APLICACIÓN

Antes de implementar el sistema:

1. Identifica el nombre comercial de la aplicación.
2. Identifica su Package ID o applicationId actual.
3. Si ya tiene un Package ID válido y único, consérvalo.
4. Si todavía no existe, genera uno único siguiendo la estructura de mis aplicaciones Android. Ejemplo: `com.momosad26.nombreaplicacion`
5. Comprueba que no coincida con el Package ID de otra aplicación de mi propiedad.
6. Conserva la identidad de la aplicación durante todas las futuras actualizaciones.
7. Documenta el nombre comercial, Package ID y producto que debo registrar en LManager.

Nunca reutilices el Package ID de las aplicaciones tomadas como referencia.

## 4. CONTRATO OFICIAL DE LICENCIAS

Implementa exactamente el contrato vigente de **LMANAGER-LICENSE v2**.

Respeta la estructura, codificación y reglas establecidas por LicenseManager-App.

Características obligatorias:

- Firma ECDSA.
- Curva P-256.
- SHA-256.
- Firma en formato DER.
- Codificación Base64URL según el contrato oficial.
- Certificado de la clave emisora.
- Autoridad raíz de confianza.
- Identificadores y huellas de claves.
- Vinculación con producto, aplicación y dispositivo.

No inventes un nuevo formato de licencia.

No modifiques la estructura de las licencias existentes.

No sustituyas el sistema criptográfico por comparaciones de texto, contraseñas locales, códigos estáticos o mecanismos de seguridad improvisados.

Verifica exactamente los datos firmados por LManager, respetando su representación original.

La aplicación debe aceptar las licencias v2 compatibles emitidas desde mi LManager actual.

No implementes compatibilidad con formatos antiguos salvo que exista una necesidad real y esté autorizada.

## 5. CLAVE PÚBLICA RAÍZ OFICIAL

Todas las aplicaciones comerciales deben confiar únicamente en mi autoridad raíz oficial de LManager.

Comprueba primero si la nueva aplicación ya tiene configurados:

- La clave pública raíz oficial.
- El identificador de la clave raíz (Root Key ID).

Si todavía no están configurados, solicítame exclusivamente los valores públicos necesarios exportados desde LManager.

Puedo proporcionarlos mediante el archivo o contenido generado por la opción de exportar clave raíz pública.

Comprueba que la huella de la clave pública coincida con el identificador configurado.

Siempre que sea compatible con la arquitectura, utiliza la configuración de compilación y las variables del repositorio siguiendo el modelo de Remesa Pro.

Variables de referencia:

- `LMANAGER_ROOT_PUBLIC_KEY_B64`
- `LMANAGER_ROOT_KEY_ID`

**REGLAS OBLIGATORIAS**

- Nunca solicitar la clave privada raíz.
- Nunca solicitar las claves privadas de emisión.
- Nunca incluir claves privadas de LManager en la APK.
- Nunca generar una autoridad raíz diferente por iniciativa propia.
- Nunca confiar automáticamente en la raíz incluida en una licencia importada.
- Nunca utilizar TOFU en aplicaciones comerciales.
- Nunca utilizar una raíz de prueba en una APK comercial.
- Nunca permitir al usuario cambiar la raíz de confianza desde la interfaz de la aplicación.

Si falta la raíz pública oficial, la aplicación debe fallar de forma segura y permanecer bloqueada.

La compilación comercial debe detectar una configuración de raíz incompleta o incorrecta.

## 6. CÓDIGO ESTABLE DEL DISPOSITIVO

Genera el código de forma determinista a partir de SSAID (Android ID) y del Package ID de esta aplicación. No generes un UUID aleatorio por instalación ni dependas de preferencias privadas para conservar el valor.

Contrato común entre LManager y apps cliente:
1. Leer `Settings.Secure.ANDROID_ID`. Si no está disponible o está vacío, fallar de forma segura y explicar que no se pudo obtener el código; no crear un UUID sustituto.
2. Formar la entrada UTF-8 exacta: `LMANAGER-DEVICE-CODE-V1`, byte NUL, Package ID exacto de la app, byte NUL, SSAID.
3. Calcular SHA-256 y tomar los primeros 16 bytes como 32 caracteres hexadecimales en mayúsculas.
4. Añadir el prefijo legible propio de esa aplicación (por ejemplo PL-, EN- o RL-). Mantener el mismo algoritmo, normalización y formato en todas las pantallas y versiones.

El Package ID separa los códigos por aplicación; no usar el mismo código entre apps distintas. El SSAID está limitado por Android según aplicación, certificado de firma y usuario. El código no es una prueba criptográfica de hardware ni impide clonar una instalación. Puede cambiar tras restablecimiento de fábrica, cambio de usuario o cambio de certificado de firma. Conservar la firma de cada app para actualizaciones.

Mostrarlo antes de activar, permitir copiarlo y utilizar exactamente el mismo valor para validación e importación tanto por archivo como por texto. No uses IMEI, número de teléfono, MAC, Advertising ID ni identificadores personales.

El cálculo no requiere persistencia local y no se debe transferir mediante backups. Documentar sus límites. La decisión del usuario de no conservar licencias ya emitidas se aplica durante la migración al algoritmo nuevo.

## 7. PANTALLA DE ACTIVACIÓN OBLIGATORIA

Cuando la aplicación no disponga de una licencia válida, deberá mostrar exclusivamente la pantalla de activación.

Esta pantalla debe diseñarse específicamente para la nueva aplicación y respetar completamente su identidad visual.

Utiliza:

- Su logotipo.
- Sus colores.
- Su tipografía.
- Sus componentes visuales.
- Sus estilos de botones.
- Su diseño de tarjetas.
- Su estilo de iconos.
- Su tema claro u oscuro, cuando corresponda.

La pantalla de activación debe parecer una parte natural de la aplicación.

No copies literalmente la interfaz de Remesa Pro o Entreguita si la nueva aplicación tiene otro diseño.

La pantalla debe ser profesional, organizada, compacta, intuitiva y adaptable a diferentes tamaños de pantalla.

Debe incluir:

1. Logotipo y nombre de la aplicación.
2. Título de activación.
3. Una explicación breve y comprensible del procedimiento.
4. Código del dispositivo visible y seleccionable.
5. Botón para copiar el código del dispositivo.
6. Botón para solicitar licencia por WhatsApp.
7. Opción para importar un archivo .lic.
8. Opción para pegar el contenido completo de la licencia.
9. Botón para pegar desde el portapapeles.
10. Botón para borrar todo el contenido del campo de texto.
11. Botón para validar, guardar y activar.
12. Mensajes claros de éxito o error.

Evita mostrar información técnica innecesaria al usuario.

Una vez validada correctamente la licencia, la aplicación debe habilitar automáticamente todas sus funciones.

## 8. SOLICITUD DE LICENCIA POR WHATSAPP

Incluye un botón visible para solicitar una licencia mediante WhatsApp.

Número de contacto oficial: **+53 59200851**

El mensaje deberá generarse automáticamente incluyendo la información necesaria para que pueda emitir la licencia desde LManager.

Ejemplo:

> Hola, deseo solicitar una licencia para [Nombre de la app].
>
> Aplicación: [Nombre]  
> Package ID: [Package ID]  
> Código del dispositivo: [Código]

El mensaje debe abrirse preparado en WhatsApp.

El usuario será quien confirme su envío.

No enviar mensajes automáticamente.

Si WhatsApp no está instalado, ofrecer una alternativa para copiar la información o abrir el enlace correspondiente.

## 9. MÉTODOS DE ACTIVACIÓN

La aplicación deberá admitir obligatoriamente los dos métodos siguientes.

### MÉTODO A — IMPORTAR ARCHIVO .LIC

- Abrir el selector de archivos de Android.
- Permitir seleccionar el archivo recibido.
- Leer su contenido de manera segura.
- Limitar el tamaño del archivo.
- Validar el contenido completo.
- Guardarlo únicamente si es válido.

### MÉTODO B — PEGAR LICENCIA COMO TEXTO

- Permitir pegar el JSON completo enviado por LManager.
- Incluir un botón para pegar desde el portapapeles.
- Permitir introducir el texto manualmente.
- Permitir borrar todo el contenido con un clic.
- Validar el contenido completo.
- Guardarlo únicamente si es válido.

Los dos métodos deben utilizar exactamente el mismo verificador criptográfico y las mismas políticas de seguridad.

No debe existir ninguna diferencia de seguridad entre importar un archivo y pegar una licencia.

Una licencia incorrecta nunca deberá reemplazar una licencia válida existente.

## 10. VALIDACIÓN CRIPTOGRÁFICA OBLIGATORIA

Antes de aceptar una licencia, comprobar como mínimo:

1. Formato correcto de la licencia.
2. Versión compatible.
3. Algoritmo criptográfico autorizado.
4. Integridad de la estructura JSON.
5. Clave pública raíz oficial configurada.
6. Coincidencia de la huella de la clave raíz.
7. Certificado de la clave emisora firmado correctamente por la autoridad raíz oficial.
8. Integridad y huella de la clave pública emisora.
9. Firma criptográfica de la licencia.
10. Correspondencia del producto autorizado.
11. Correspondencia del Package ID.
12. Correspondencia del código del dispositivo.
13. Fecha de emisión de la licencia.
14. Fecha de emisión del certificado.
15. Fecha de vencimiento, cuando corresponda.
16. Tipo de licencia.
17. Coherencia entre los campos firmados de la licencia y el certificado del emisor.
18. Cumplimiento de las políticas de seguridad temporal.

Utiliza bibliotecas criptográficas estándar y las reglas exactas del contrato oficial.

Rechaza cualquier licencia alterada, incompleta, incompatible, emitida para otra aplicación, emitida para otro dispositivo o firmada por una autoridad diferente.

Ante errores inesperados de validación, deniega el acceso.

## 11. PROTECCIÓN CONTRA MANIPULACIÓN DE FECHA Y HORA

Este apartado es obligatorio para todas mis aplicaciones comerciales.

Utiliza el componente oficial disponible en:

https://github.com/MomoSad26/LicenseManager-App/tree/main/android-license-sdk

Mantén la implementación sincronizada con las políticas oficiales de LManager.

### 11.1. HORA AUTOMÁTICA OPCIONAL

No bloquear porque «Fecha y hora automáticas» esté desactivada. No exigir habilitarla para activar o usar la app y no mostrar instrucciones que la presenten como condición de acceso. Se puede ofrecer el ajuste como opción voluntaria, sin depender de él para recuperar acceso.

El control se mantiene offline: comparar UTC del sistema y tiempo monotónico con la referencia protegida. Al alcanzar un desvío de 24 horas hacia adelante o atrás, bloquear temporalmente; restaurar el acceso cuando el reloj vuelva a ser coherente, siempre que la licencia siga vigente. Conservar estado y datos durante el bloqueo. No cambiar la configuración del teléfono.

### 11.2. DETECCIÓN DE MANIPULACIÓN DEL RELOJ

Persistir en el almacenamiento privado excluido de copias una marca de tiempo efectiva protegida con Android Keystore y AES-GCM. Esta marca conserva el último tiempo efectivo aceptado y nunca debe retroceder al reimportar, renovar ni restaurar una licencia.

En cada apertura, reanudación y cambio de hora, comparar la hora UTC del teléfono con la referencia proyectada mediante `SystemClock.elapsedRealtime()` y el contador de arranques. Si hay una discrepancia de 24 horas o más hacia adelante o atrás, bloquear la app hasta que la hora vuelva a ser coherente y revalidar la vigencia firmada.

Ejemplo obligatorio: si la app registró el 5 de enero, el teléfono se reinicia y vuelve indicando el 3 de enero, detectar el retroceso de dos días y bloquear. Tras reiniciar, no se puede medir el intervalo apagado; usar el tiempo monotónico desde el nuevo arranque como mínimo. Si la app no observó la fecha posterior antes de que ocurriera la alteración, no afirmar que puede detectarla.

No bloquear por el paso natural de horas, días o medianoche. Un cambio exclusivo de zona horaria no altera UTC ni cuenta como manipulación. Mantener el control offline y no añadir dependencia de servidor.

### 11.3. PREVENCIÓN DE CAMBIOS PEQUEÑOS ACUMULADOS

La referencia temporal no debe reiniciarse con cada comprobación del reloj.

Debe detectarse cuando varias modificaciones pequeñas acumulan una discrepancia igual o superior a 24 horas.

Ejemplo:

- Primera alteración de 6 horas.
- Segunda alteración de 6 horas.
- Tercera alteración de 6 horas.
- Cuarta alteración de 6 horas.

Al alcanzar 24 horas acumuladas de desviación respecto a la referencia esperada, deberá activarse el bloqueo.

### 11.4. PROTECCIÓN DE LOS DÍAS RESTANTES

La cantidad de días restantes de una misma licencia no debe aumentar por atrasar el reloj del teléfono.

Utiliza una hora efectiva protegida que conserve el mayor tiempo aceptado y avance con el tiempo transcurrido.

Una renovación legítima podrá ampliar la vigencia.

No recalcular la fecha de vencimiento a partir del momento en que se vuelve a importar la licencia.

Respetar siempre el vencimiento firmado por LManager.

### 11.5. PROTECCIÓN DEL REGISTRO TEMPORAL

Guardar el registro de seguridad utilizando:

- Android Keystore.
- Cifrado autenticado AES-GCM.
- Escritura atómica.
- Almacenamiento privado excluido de respaldos.
- Protección contra modificaciones o corrupción.

El registro debe ser común a la instalación y conservarse independientemente de las licencias que se importen.

Debe incluir la información temporal y de seguridad establecida por el componente oficial.

No reiniciar el registro al:

- Importar una licencia.
- Pegar una licencia.
- Renovar una licencia.
- Actualizar la aplicación.
- Restaurar datos comerciales.
- Cerrar la aplicación.
- Reiniciar el teléfono.

Si el registro está dañado o no puede verificarse, bloquear el acceso de forma segura y mostrar un mensaje de recuperación o soporte.

### 11.6. REINICIOS DEL DISPOSITIVO

Aplicar la política de reinicios implementada en el componente oficial de LManager.

Conservar el último tiempo efectivo aceptado y comprobar el contador de arranques del dispositivo.

Después del reinicio:

- Comprobar la fecha y hora automáticas.
- Recuperar el registro protegido.
- Verificar la coherencia temporal disponible.
- Conservar los bloqueos que sigan siendo aplicables.
- Permitir el acceso cuando se cumplan las condiciones de seguridad y la licencia continúe vigente.

No exigir servidores ni conexión a Internet.

Documentar las limitaciones naturales de la validación temporal completamente offline.

## 12. BLOQUEO TEMPORAL Y RECUPERACIÓN AUTOMÁTICA

El bloqueo por problemas de fecha y hora será temporal y recuperable por el propio usuario.

El bloqueo deberá mantenerse mientras persista la condición de seguridad, aunque el usuario:

- Cierre y abra la aplicación.
- Reinicie el teléfono.
- Importe nuevamente el mismo archivo .lic.
- Pegue nuevamente la misma licencia.
- Intente activar otra licencia.
- Corrija manualmente la fecha manteniendo desactivada la opción de hora automática.
- Restaure un respaldo antiguo de los datos comerciales.

La pantalla de bloqueo deberá respetar el diseño visual de la aplicación e incluir un mensaje equivalente al siguiente:

> **ACCESO TEMPORALMENTE BLOQUEADO**
>
> El reloj del dispositivo presenta una diferencia significativa. Corrige la fecha y hora y vuelve a comprobar.
>
> Corrige la fecha y hora del dispositivo y pulsa Volver a comprobar. No es necesario activar la hora automática. Recuperarás el acceso si la licencia sigue vigente.
>
> [ABRIR CONFIGURACIÓN DE FECHA Y HORA]
>
> [VOLVER A COMPROBAR]

Cuando el reloj vuelva a ser coherente, tanto si el usuario ajustó la hora manualmente como si usó la hora de red:

- Recuperar automáticamente la licencia guardada.
- Volver a validar su firma y vigencia.
- Restablecer todas las funciones disponibles.
- Conservar todos los datos existentes.
- Mantener el vencimiento original.

No exigir una nueva licencia.

No exigir una autorización de desbloqueo del administrador.

No exigir contactar conmigo para recuperar el acceso por una corrección normal del reloj.

El tiempo de vigencia seguirá transcurriendo mientras la aplicación esté bloqueada.

Ejemplo:

Si al bloquearse quedan 30 días de licencia y el usuario corrige el problema 5 días después, deberán quedar aproximadamente 25 días según el vencimiento firmado.

Si la licencia vence durante el bloqueo, mostrar el estado de licencia vencida y solicitar su renovación.

## 13. MOMENTOS OBLIGATORIOS DE COMPROBACIÓN

Comprobar la licencia y la seguridad temporal:

- Al iniciar la aplicación.
- Antes de inicializar las funciones principales.
- Antes de cargar el WebView, si existe.
- Al volver a primer plano.
- Al importar un archivo .lic.
- Al pegar y validar una licencia.
- Al renovar una licencia.
- Al detectar cambios de fecha y hora del sistema.
- Al detectar cambios en el ajuste de hora automática.
- Cada 60 segundos mientras la aplicación esté en uso.
- Al abrir la aplicación después de reiniciar el teléfono.
- Antes de ejecutar operaciones protegidas cuando sea necesario para impedir accesos alternativos.

Si la licencia vence mientras el usuario utiliza la aplicación, bloquear las funciones principales y mostrar la pantalla correspondiente.

Evitar perder datos ya guardados o dejar operaciones comerciales incompletas durante el bloqueo.

No mantener servicios permanentes innecesarios en segundo plano ni realizar comprobaciones que consuman batería excesivamente.

## 14. PROTECCIÓN CONTRA ACCESOS ALTERNATIVOS

Ninguna función principal debe estar disponible sin una licencia válida.

Revisa especialmente:

- Botón Atrás de Android.
- Restauración de actividades.
- Enlaces externos.
- Deep links.
- Notificaciones.
- Accesos directos.
- Intents.
- Apertura de archivos externos.
- Importación de respaldos.
- Actividades exportadas.
- Acceso directo a pantallas internas.
- WebView.
- Puentes JavaScript con Android.
- Servicios y tareas que ejecuten funciones protegidas.

Si la aplicación utiliza HTML, CSS y JavaScript dentro de un WebView, realiza las comprobaciones principales de seguridad en la capa nativa Android.

No dependas exclusivamente de una variable JavaScript, localStorage, una pantalla superpuesta o un indicador booleano de licencia activada.

No inicialices la interfaz comercial protegida antes de completar satisfactoriamente la validación.

## 15. TIPOS DE LICENCIAS

Admite todos los tipos de licencia compatibles con el contrato oficial vigente de LManager.

Como mínimo:

- Licencias temporales.
- Licencias permanentes o perpetuas.

Las licencias temporales deben respetar estrictamente su fecha de vencimiento firmada.

Las licencias permanentes deben mostrar su condición de permanente y continuar sujetas a las políticas de seguridad de la instalación.

No inventes duraciones distintas de las autorizadas por la licencia.

No conviertas una licencia temporal en permanente ante errores de lectura, campos incorrectos o fechas inválidas.

## 16. INFORMACIÓN DE LICENCIA EN AJUSTES

Añade una sección denominada Licencia dentro del menú Ajustes o Configuración de la aplicación.

Debe estar integrada visualmente con el resto de la app.

Mostrar como mínimo:

- Estado de la licencia.
- Nombre del cliente.
- Tipo de licencia.
- Fecha de emisión.
- Fecha de activación, si se registra por separado.
- Fecha de vencimiento.
- Días restantes.
- Código del dispositivo.
- Botón para copiar el código.
- Botón para solicitar renovación.
- Opción para importar o pegar una nueva licencia.

Utilizar fechas en formato DD/MM/AAAA.

Distinguir correctamente entre fecha de emisión y fecha de primera activación.

La fecha de activación local nunca deberá modificar el vencimiento firmado por LManager.

Para licencias permanentes, mostrar:

- Tipo: Permanente.
- Vencimiento: Sin vencimiento.
- Días restantes: Ilimitados.

Calcular los días restantes utilizando la misma hora efectiva protegida que utiliza el verificador.

No duplicar el cálculo utilizando directamente la fecha manipulable del teléfono.

Nunca mostrar claves privadas, secretos o información criptográfica innecesaria al usuario.

### 16.1. Orden y presentación de la tarjeta

En **Ajustes → Mi licencia**, presenta primero el título, inmediatamente debajo el código del dispositivo y después el estado de la licencia. El código debe ser completo, seleccionable, de solo lectura y legible incluso en pantallas estrechas. Añade un botón accesible **📋 Copiar** junto al código. Copia la cadena íntegra, sin etiquetas ni saltos de línea, y confirma la acción visualmente. Mantén este acceso para licencias permanentes y en la pantalla de licencia vencida.

Muestra el titular, el tipo, la fecha de emisión, la activación local si se conoce, el vencimiento y los días restantes. No inventes una fecha de activación para instalaciones antiguas. Ofrece **Renovar licencia** durante toda la vigencia de las licencias temporales. Adapta el diseño a los colores, tamaños de pantalla y modos claro y oscuro de la aplicación.

| Estado | Indicador y comportamiento |
|---|---|
| Más de 10 días | Verde, activa |
| De 6 a 10 días | Amarillo, próxima a vencer |
| De 1 a 5 días | Naranja, renovación recomendada |
| Vence hoy | Rojo, el mensaje de hoy tiene prioridad mientras la licencia sea válida |
| Vencida | Acceso comercial bloqueado, código y opciones de renovación en la activación |
| Permanente | Azul, sin vencimiento, sin botón de renovación ni avisos |

Acompaña los colores con texto. Usa la hora efectiva del verificador para decidir la vigencia y la fecha local solo para presentarla.

## 17. RENOVACIÓN DE LICENCIAS

Permitir renovar la licencia desde Ajustes y desde la pantalla de licencia vencida.

La renovación debe:

- Conservar el código del dispositivo.
- Conservar todos los datos del usuario.
- Conservar el registro de seguridad temporal.
- Validar completamente la nueva licencia.
- Respetar el vencimiento firmado de la nueva licencia.
- Sustituir la licencia anterior únicamente cuando la nueva sea válida y se haya guardado correctamente.

Si falla la renovación, conservar la licencia anterior y su vigencia restante.

No permitir que reimportar la misma licencia reinicie su duración.

No permitir que una renovación elimine por sí sola un bloqueo temporal de seguridad.

### 17.1. Ventana de renovación

Al pulsar **Renovar licencia**, muestra el vencimiento actual y los días restantes. Explica que LManager permite conservar el tiempo pendiente al tramitar una renovación anticipada. Ofrece las siguientes acciones:

1. **Solicitar renovación por WhatsApp**. Abre el chat del contacto oficial del apartado 8 con el texto preparado. El cliente confirma el envío. Si no puede abrirse, permite copiar la solicitud.
2. **Pegar nueva licencia**. Muestra un campo multilínea para el JSON completo, una X para vaciarlo, **Pegar desde el portapapeles**, **Validar y renovar licencia** y **Cancelar**. Lee el portapapeles solo a petición del usuario.
3. **Importar archivo .lic**. Usa el selector nativo, limita la lectura a 256 KiB y aplica el mismo límite y verificador que para el texto.
4. **Cancelar**. Cierra la ventana y conserva el estado de la aplicación.

Mensaje propuesto, sustituyendo todos los campos por los datos reales de esta aplicación:

> Hola, deseo renovar mi licencia de [Aplicación].
>
> Cliente: [Titular]  
> Aplicación: [Nombre comercial]  
> Package ID: [Package ID]  
> Código del dispositivo: [Código completo]  
> Vencimiento: [DD/MM/AAAA]  
> Días restantes: [Cantidad]
>
> ¿Me puede indicar cómo proceder con la renovación?

El cliente también puede copiar su código, enviarlo por su cuenta y pegar después la respuesta del emisor. La activación por texto o archivo debe funcionar offline sin depender de WhatsApp.

### 17.2. Sustitución segura y confirmación

- Ejecuta la verificación v2 completa y el control temporal antes de guardar. Utiliza la misma capa nativa que en la activación inicial. Evita escrituras simultáneas.
- Cuando ya haya una licencia temporal vigente, aplica la comprobación del apartado 17.4 antes de sustituirla por otra temporal. Un vencimiento posterior por sí solo es insuficiente.
- Acepta una permanente válida en sustitución de una temporal. Rechaza la misma licencia, un vencimiento igual o anterior y cualquier reducción de permanente a temporal. Conserva la licencia anterior ante un error.
- Confirma el guardado antes de anunciar el éxito. Muestra vencimiento anterior, nuevo vencimiento y días restantes, o la condición de permanente. Actualiza Ajustes de inmediato sin reiniciar manualmente ni perder la sesión o los datos.
- Una licencia vencida solo permite el flujo de activación o renovación. Una anomalía temporal exige primero la recuperación del apartado 12.

### 17.3. Aviso diario durante los últimos diez días

Al abrir o volver a primer plano, si quedan diez días o menos en una licencia temporal válida, presenta un aviso como máximo una vez por día local. Conserva la fecha del último aviso entre cierres y reinicios, fuera de los respaldos comerciales. Abrir el aviso no debe afectar la vigencia.

> **Tu licencia está próxima a vencer**
>
> Te quedan [N] días para continuar utilizando [Aplicación]. Puedes solicitar la renovación sin perder el tiempo restante.
>
> **Renovar ahora** · **Más tarde**

Usa el singular para un día y «Vence hoy» cuando corresponda. **Renovar ahora** abre el mismo flujo de Ajustes. **Más tarde** cierra el aviso sin bloquear el uso ni repetirlo ese día. Si la nueva licencia supera diez días o es permanente, retira el aviso. No superpongas el recordatorio a una pantalla de bloqueo.

### 17.4. Conservación obligatoria de los días pendientes

**Caso de aceptación obligatorio.** Si quedan 7 días y el cliente compra 20 días adicionales, una renovación correcta importada inmediatamente mostrará **27 días**. Si el nuevo archivo solo otorga 20 días desde la emisión, recházalo y conserva la licencia anterior. La aplicación nunca debe inventar un vencimiento local para compensar una emisión incorrecta.

#### Qué calcula LManager

Consulta el contrato [FORMATO_LICENCIA.md](https://github.com/MomoSad26/LicenseManager-App/blob/main/docs/FORMATO_LICENCIA.md) y la lógica de emisión de LManager 1.2.3 o posterior. Estas reglas describen el comportamiento esperado del emisor. Para integrar una app cliente, mantén los repositorios de referencia en modo de lectura.

- En licencias temporales, `durationDays` representa los días **adicionales** comprados. `issuedAt` es el instante real de emisión. `expiresAt` contiene el vencimiento final firmado. El contrato sigue siendo LMANAGER-LICENSE v2.
- La vigencia se identifica por el mismo perfil de producto y código de dispositivo. El nombre escrito, el teléfono o la ficha elegida pueden cambiar. No uses esos campos para decidir si se conservan los días.
- Entre varias emisiones temporales de la misma instalación se conserva el mayor vencimiento vigente no anulado, aunque el registro anterior figurara como sustituido. LManager exige confirmar la licencia base instalada y, si hay otra emisión de mayor vigencia no entregada, anularla antes de firmar. La papelera por sí sola no excluye días. No se suman períodos solapados ni se reduce una permanente a temporal. La anulación administrativa no modifica ni revoca documentos ya entregados y queda registrada en el respaldo completo v4.
- Con una licencia temporal vigente, la base es su vencimiento. Sin plazo vigente, la base es el instante de emisión. El emisor calcula `expiresAt = base + durationDays × 86400` en segundos UTC.
- Antes de firmar, el emisor debe permitir comprobar los días pendientes, los adicionales, el total y el vencimiento. Si el cliente tiene una licencia activa y LManager no encuentra plazo pendiente, revisa el perfil, el dispositivo y el historial o respaldo antes de emitir.

#### Qué comprueba la aplicación cliente

Después de validar las firmas, el certificado, la raíz, el producto, el Package ID, el código de dispositivo y el reloj, sigue estos pasos en la capa nativa tanto para texto como para archivo.

1. Lee la licencia guardada y la candidata con la misma hora efectiva protegida. Si el reloj está bloqueado, detén la operación. No borres la licencia guardada.
2. Para una renovación temporal sobre otra temporal vigente, exige un `durationDays` firmado entero positivo y un `expiresAt` firmado válido. Rechaza campos ausentes, tipos incompatibles y valores que provoquen desbordamiento.
3. Compara instantes exactos en segundos UTC, sin redondearlos a días ni convertirlos en fechas de calendario. Aplica la siguiente condición con aritmética entera segura.

```text
nuevoVencimiento > vencimientoActual
Y
(nuevoVencimiento - vencimientoActual) DIV 86400 >= durationDays
```

4. Si falta tiempo, interrumpe la importación antes de escribir. Muestra un mensaje como «La renovación no incluye todos tus días pendientes. Conservamos tu licencia actual. Solicita al emisor que revise el vencimiento». Permite copiar el código del dispositivo y contactar al emisor.
5. Si se cumple la condición, guarda exactamente la licencia firmada. No sumes días al recibirla. El nuevo vencimiento puede ser mayor que el mínimo si el emisor reconoce tiempo adicional ya concedido.
6. Para una primera activación o licencia ya vencida, valida la nueva vigencia sin arrastrar tiempo vencido. Para una permanente válida aplica las reglas del apartado 15.
7. Actualiza la vista con la hora efectiva protegida. Para licencias temporales vigentes muestra `techo((expiresAt − ahoraEfectivo) / 86400)`. Si la importación se retrasa, el tiempo transcurrido se descuenta. No se reinicia el plazo al pegar, reabrir o reinstalar.
8. Si una versión anterior ya reemplazó la licencia y perdió días, el emisor debe contrastar el historial y emitir únicamente el ajuste necesario para alcanzar la fecha correcta. No otorgues días automáticamente desde la aplicación cliente.

## 18. PROTECCIÓN DE DATOS Y RESPALDOS

El sistema de licencias debe ser independiente de los datos comerciales de la aplicación.

No incluir dentro de los respaldos comerciales:

- Licencia de activación.
- Código del dispositivo.
- Claves privadas.
- Claves internas de seguridad.
- Registro temporal protegido.
- Estado de activación.
- Estado de bloqueo de seguridad.

Restaurar un respaldo comercial nunca deberá reemplazar la identidad, licencia o registro de seguridad de la instalación actual.

Un respaldo procedente de otro teléfono no debe permitir activar automáticamente la aplicación en otro dispositivo.

Revisa también:

- Android Auto Backup.
- Transferencia de datos entre dispositivos.
- Reglas de extracción de datos.
- Exportaciones e importaciones propias de la aplicación.

No borrar los datos comerciales cuando:

- Venza la licencia.
- Se detecte una modificación del reloj.
- Se importe una licencia incorrecta.
- Se renueve la licencia.
- Se actualice la APK.
- Se produzca un bloqueo de seguridad.

Una vez recuperado el acceso, el usuario debe encontrar su información intacta.

## 19. FUNCIONAMIENTO OFFLINE Y PRIVACIDAD

Todo el sistema de validación debe funcionar localmente.

No implementar:

- Servidores de validación obligatorios.
- Consultas obligatorias a Internet.
- Dependencia de servicios de Google para validar licencias.
- Envío automático de información del dispositivo.
- Telemetría de licencias sin autorización.
- Permisos innecesarios.
- Recopilación innecesaria de información personal.

El botón de WhatsApp podrá utilizar conexión a Internet cuando el usuario decida solicitar una licencia.

La falta de conexión a Internet no debe impedir utilizar una licencia válida cuando se cumplan las condiciones de seguridad locales.

## 20. FIRMA ANDROID Y FUTURAS ACTUALIZACIONES

Cada aplicación debe tener su propia identidad y una firma Android de producción administrada de forma segura.

Si la aplicación ya tiene una firma de producción, consérvala y utiliza exactamente la misma para todas las futuras actualizaciones.

Si todavía no existe, prepara el procedimiento seguro para crearla y conservarla.

No utilices la firma de otra aplicación por comodidad.

No utilices firmas debug ni claves beta públicas para distribución comercial.

No confundas la clave de firma de la APK con las claves criptográficas de emisión de licencias de LManager.

Protege los archivos de firma y sus contraseñas.

No publiques claves privadas, archivos keystore sensibles ni contraseñas en el código fuente o en GitHub.

Utiliza secretos de GitHub Actions cuando corresponda.

Documenta:

- Nombre y ubicación segura del keystore.
- Alias de firma.
- Secretos que deben configurarse.
- Procedimiento de respaldo.
- Procedimiento de recuperación.
- Procedimiento para futuras actualizaciones.

Las futuras APK deben poder instalarse como actualización, sin desinstalar la aplicación y sin perder datos, licencias ni códigos de dispositivo.

Conserva el Package ID, la firma y aumenta correctamente el versionCode en cada nueva versión distribuida.

## 21. COMPILACIÓN Y GITHUB ACTIONS

Revisa la configuración de compilación existente.

Si es necesario, configura un workflow de GitHub Actions que permita generar una APK Android firmada.

El workflow de compilación y publicación de APK debe ejecutarse manualmente mediante workflow_dispatch.

No configurar compilaciones automáticas de APK por cada push o modificación del repositorio.

No modificar workflows ajenos a esta integración sin necesidad.

La compilación debe comprobar que estén configurados los valores necesarios de la raíz pública y la firma.

No utilizar valores ficticios para aparentar una compilación comercial correcta.

Para esta implementación autorizo la compilación y las pruebas necesarias. No publiques una versión comercial ni distribuyas la APK a terceros sin mi autorización.

## 22. PRUEBAS OBLIGATORIAS

Añade y ejecuta pruebas automatizadas siempre que sea técnicamente posible.

Incluye pruebas de los siguientes escenarios.

### A. VALIDACIÓN DE LICENCIAS

- Licencia válida temporal.
- Licencia válida permanente.
- Licencia alterada.
- Firma incorrecta.
- Certificado incorrecto.
- Autoridad raíz diferente.
- Raíz pública oficial ausente.
- Licencia vencida.
- Licencia de otro dispositivo.
- Licencia de otra aplicación.
- Producto no autorizado.
- Fecha de emisión futura fuera de la tolerancia admitida.
- JSON incompleto o malformado.
- Archivo demasiado grande.
- Importación mediante archivo .lic.
- Activación mediante texto pegado.

### B. PROTECCIÓN TEMPORAL

- Hora automática activada.
- Hora automática desactivada.
- Recuperación al activar la hora automática.
- Adelanto de 24 horas.
- Retroceso de 24 horas.
- Adelanto de 3 días.
- Retroceso de 3 días.
- Modificaciones pequeñas acumuladas.
- Desviaciones inferiores al límite con ambos estados de hora automática.
- Cambio natural de día.
- Cambio de zona horaria.
- Reinicio normal del dispositivo.
- Reinicio durante un bloqueo.
- Corrección del reloj durante un bloqueo.
- Vencimiento de la licencia durante un bloqueo.
- Intento de aumentar los días restantes.
- Reimportación de una licencia durante el bloqueo.
- Registro temporal corrupto o inaccesible.

### C. PERSISTENCIA Y ACTUALIZACIONES

- Cerrar y abrir la aplicación.
- Volver del segundo plano.
- Reiniciar el dispositivo.
- Actualizar la APK conservando los datos.
- Renovar una licencia válida.
- Intentar renovar con una licencia incorrecta.
- Restaurar respaldos comerciales.
- Comprobar que no se pierde el código del dispositivo.
- Comprobar que no se pierden los datos del usuario.
- Comprobar funcionamiento sin Internet.

### D. CONTROL DE ACCESO

- Intentar entrar usando el botón Atrás.
- Abrir enlaces externos.
- Abrir notificaciones.
- Restaurar actividades.
- Abrir archivos y respaldos externos.
- Intentar acceder directamente a funciones protegidas.

### E. RENOVACIÓN DESDE AJUSTES

- Verificar posición del código, copia completa y confirmación en modo claro y oscuro.
- Probar la solicitud de WhatsApp y la alternativa sin WhatsApp, sin enviar mensajes reales automáticamente.
- Probar renovación por texto y por archivo, cancelación, entrada vacía, duplicada, vencimiento igual o menor, permanente y fallo de guardado.
- Confirmar que la misma instalación conserva sus datos, código, reloj protegido y vigencia tras un error o reinicio.
- Comprobar que la suma de días se realiza una sola vez, incluida una renovación que cruce el fin de año.
- Revisar los umbrales de 11, 10, 6, 5 y 1 día, el día del vencimiento y la expiración exacta. Verificar que el aviso aparece una sola vez al día incluso al reabrir, y que desaparece al renovar.
- Verificar que una licencia permanente muestra el código y oculta renovación y avisos. Probar la recuperación de una vencida sin abrir funciones protegidas antes de validar.

### F. Pruebas obligatorias de conservación de vigencia

Usa un reloj controlado y licencias firmadas con claves de prueba. Ejecuta los casos tanto por texto como por archivo. Sea T el instante de emisión y validación inicial. La licencia actual vence en T + 7 días y la candidata declara 20 días adicionales, salvo indicación contraria.

| Caso | Resultado exigido |
|---|---|
| Nueva licencia vence en T + 27 días | Aceptar y mostrar 27 días |
| Nueva licencia vence en T + 20 días | Rechazar aunque vence después de la anterior. Conservar los 7 días y el JSON original |
| Nueva licencia vence un segundo antes de T + 27 días | Rechazar incluso si la interfaz redondea a 27 |
| Nueva licencia válida vence en T + 30 días | Aceptar los 30 días firmados sin añadir otros 7 |
| Importar en T + 2 días una renovación firmada hasta T + 27 días | Mostrar 25 días |
| Reimportar la renovación ya aceptada | Mantener el mismo vencimiento sin sumar días |
| Comprar otros 10 días después de pasar a 27, sin tiempo transcurrido | Mostrar 37 días si el nuevo vencimiento firmado corresponde |
| Duración ausente, cero, negativa, fraccionaria o fuera de rango en renovación temporal | Rechazar sin sustituir la licencia |
| Cambiar nombre o ficha conservando producto y dispositivo | Comprobar que el emisor mantiene el plazo y el cliente acepta la renovación correcta |
| Perfil o dispositivo distinto | Rechazar sin alterar el registro anterior |
| Licencia anterior vencida y nueva por 20 días desde T | Aceptar y mostrar 20 días |
| Cerrar y reabrir después de un rechazo | Conservar la licencia original, el reloj protegido y los datos |

Si el entorno no permite ejecutar la prueba entre LManager y la aplicación cliente, indícala como pendiente. Distingue las pruebas del motor comercial de las pruebas del verificador y la renovación.

Realiza las pruebas criptográficas con claves y licencias exclusivamente de prueba, separadas de las de producción.

Nunca incluyas mecanismos para omitir la validación en la compilación comercial.

No declares una prueba como superada si no fue ejecutada.

Distingue claramente entre:

- Pruebas automatizadas ejecutadas.
- Pruebas superadas.
- Pruebas fallidas.
- Compilaciones realizadas.
- Pruebas pendientes en un teléfono Android físico.
- Limitaciones del entorno de trabajo.

## 23. DOCUMENTACIÓN OBLIGATORIA

Crea o actualiza los archivos de documentación del repositorio según corresponda.

Como mínimo:

- README.md
- AGENTS.md
- Manual de contexto de la aplicación.
- Documentación del sistema de licencias.
- Documentación de seguridad temporal.
- Guía de compilación y firma.
- Guía de pruebas.
- Guía de configuración de LManager.

Si ya existen documentos equivalentes, actualízalos evitando duplicar información innecesariamente.

Documenta paso a paso:

1. Cómo registrar esta aplicación en LManager.
2. Qué nombre de aplicación utilizar.
3. Qué Package ID utilizar.
4. Cómo configurar la clave pública raíz oficial.
5. Cómo emitir una licencia.
6. Cómo activar mediante archivo .lic.
7. Cómo activar mediante texto pegado.
8. Cómo renovar una licencia.
9. Cómo recuperar el acceso ante un bloqueo temporal.
10. Cómo actualizar la APK conservando la activación.
11. Cómo conservar y respaldar la firma de Android.
12. Cómo actualizar el componente común de seguridad cuando existan nuevas versiones en LManager.

El archivo AGENTS.md debe indicar expresamente a cualquier inteligencia artificial que trabaje en este repositorio en el futuro que debe conservar estas políticas.

Ninguna actualización futura debe eliminar, debilitar, omitir o sustituir el sistema de licencias sin mi autorización expresa.

## 24. FORMA DE TRABAJO

Antes de programar:

- Revisa el repositorio completo en las áreas relevantes.
- Lee AGENTS.md y los manuales de contexto existentes.
- Identifica la arquitectura y las tecnologías utilizadas.
- Revisa los repositorios oficiales de referencia.
- Identifica las dependencias y los puntos de integración.
- Comprueba si ya existe algún sistema de licencias.
- Conserva las funcionalidades existentes.

Durante la implementación:

- Trabaja de forma autónoma.
- Toma las decisiones técnicas razonables necesarias.
- Evita interrumpirme con preguntas innecesarias.
- Consúltame únicamente cuando falte información que realmente no puedas obtener.
- No inventes claves, credenciales o configuraciones.
- No realices cambios ajenos al objetivo.
- No elimines funcionalidades existentes.
- No borres información del usuario.
- No modifiques otros repositorios sin autorización.
- Mantén el código organizado, mantenible y reutilizable.

Si la aplicación utiliza una tecnología distinta de las aplicaciones Android de referencia, adapta el sistema a su arquitectura conservando las mismas garantías.

Si alguna característica de seguridad no puede trasladarse de forma equivalente a la nueva tecnología, explícame la diferencia antes de reducir la protección.

## 25. ENTREGA FINAL

Al terminar, proporcióname un informe sencillo en español que incluya:

1. Nombre de la aplicación.
2. Package ID definitivo.
3. Datos exactos que debo registrar en LManager.
4. Estado de configuración de la raíz pública.
5. Estado de la firma Android.
6. Archivos creados y modificados.
7. Métodos de activación implementados.
8. Protecciones de seguridad implementadas.
9. Resultado de las pruebas.
10. Resultado de la compilación.
11. Enlace al commit o Pull Request correspondiente.
12. Instrucciones para obtener e instalar la APK.
13. Instrucciones para emitir mi primera licencia.
14. Pruebas que debo realizar en mi teléfono Android.
15. Cualquier limitación o tarea pendiente.

No consideres terminada la integración únicamente porque el código esté escrito o publicado en GitHub.

Debes compilar la aplicación y ejecutar las pruebas disponibles antes de declarar completada la integración.

Si existe algún impedimento real, indícame exactamente qué falta y qué se ha podido comprobar.

## REGLA FINAL OBLIGATORIA

La aplicación comercial debe permanecer bloqueada siempre que no disponga de una licencia válida emitida desde mi LManager o cuando no cumpla las políticas de seguridad establecidas.

La recuperación de un bloqueo temporal debe ser automática cuando se restablezcan las condiciones correctas de fecha y hora, conservando los datos del usuario y el vencimiento original de su licencia.

Mantén la compatibilidad con mi infraestructura actual de LManager y con las futuras actualizaciones de la app.

Procede con la implementación completa.


## Regla del emisor LManager: licencias en papelera

En LManager, una licencia marcada con `deletedAt` permanece disponible para restauración e historial, pero se excluye de las renovaciones y no debe ser seleccionable como licencia base mientras siga en la papelera. Si se restaura, vuelve a estar disponible según su vencimiento firmado y el resto de las reglas del emisor. Mover un registro a la papelera no revoca el archivo `.lic` que ya recibió el cliente. La purga automática a los 30 días está pendiente y no se debe asumir implementada. Esta regla pertenece al emisor y no cambia el contrato criptográfico LMANAGER-LICENSE v2.

### Papelera en LManager

El emisor excluye las emisiones con `deletedAt` de la selección de licencia base y del cálculo de renovación. Al restaurar, quedan de nuevo disponibles según la vigencia firmada. El movimiento a papelera no revoca archivos offline ya entregados. La purga automática a los 30 días está pendiente y no debe presentarse como implementada. 

### Decisión actual: hora automática

No exigir que Android tenga activada «Fecha y hora automáticas». Su estado puede observarse, pero nunca debe ser por sí solo motivo para bloquear. El usuario puede ajustar la hora manualmente; las verificaciones se basan en el reloj UTC contrastado con elapsedRealtime y el estado protegido.