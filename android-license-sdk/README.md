# Reloj de licencias Android · versión 1

Este componente de LManager protege el cálculo de vigencia en los clientes Android desde API 24. El emisor sigue firmando el formato v2 habitual. El control se aplica al actualizar la aplicación cliente. Las instalaciones anteriores conservan el código del dispositivo y la licencia si la actualización usa el mismo paquete y la misma firma.

## Integración en otra aplicación

1. Copia la carpeta [licenseclock](src/main/java/com/momosad26/licenseclock/) completa en `app/src/main/java/com/momosad26/` del proyecto Android. Conserva el paquete Java. Mantén las dos clases sincronizadas con esta fuente al actualizar una app.
2. Antes de abrir la interfaz protegida, cargar licencias guardadas o aceptar texto y archivos, llama a `LicenseClock.check(context)`. Si `allowed()` devuelve falso, detén el acceso y presenta `error`. No guardes la licencia importada ni cambies el código de dispositivo durante el bloqueo.
3. Usa `reading.seconds` como hora UTC para validar emisión, certificado, vencimiento y días restantes. Mantén las comprobaciones de [firma, identidad y dispositivo](../docs/FORMATO_LICENCIA.md). En producción fija siempre la raíz pública de LManager en la compilación. El Probador usa confianza inicial únicamente para pruebas.
4. Crea un `ClockMonitor(activity, callback)`. Llama a `start()` al volver al primer plano y a `stop()` al pausarse. El callback revisa el reloj y la licencia, retira el contenido protegido cuando corresponde y muestra `showLock(error)` o su equivalente en Compose. El monitor escucha cambios de hora y del ajuste automático, y revisa cada 60 segundos en primer plano.
5. Al recuperar una hora coherente y automática, valida otra vez la licencia guardada. Restaura las funciones solo si sigue vigente. Si venció, presenta la activación normal. Conserva los datos del usuario.

## Política offline

La primera lectura con hora automática establece la referencia. Los controles siguientes proyectan esa referencia con el tiempo transcurrido de Android, incluido el reposo. La diferencia acumulada se compara con 24 horas en ambas direcciones con precisión de segundos. Una corrección pequeña puede aceptarse con el ajuste automático activo, pero nunca reduce la hora efectiva ya registrada. El bloqueo no pausa el plazo. Una licencia perpetua conserva su condición; la hora automática no es requisito.

El estado es común a toda la instalación. Incluye el contador de arranques, la referencia proyectada, el máximo efectivo, el bloqueo y el adelanto sospechoso. Se escribe de forma atómica en el directorio excluido de copias de Android, cifrado y autenticado con AES-GCM y Android Keystore. Exclúyelo de cualquier exportación propia. Si el registro y la clave no concuerdan, se deniega el acceso. Reimportar, renovar o restaurar datos de negocio nunca reinicia el reloj.

El estado cifrado conserva el último tiempo efectivo aceptado como marca protegida. En cada comprobación, la hora UTC del teléfono se compara con la proyección monotónica desde esa marca. Después de reiniciar, el tiempo monotónico nuevo solo aporta el tiempo encendido desde el arranque; no se intenta calcular el intervalo apagado. Si la app registró el 5 de enero y, tras reiniciar, el teléfono informa el 3 de enero, la diferencia de dos días activa el bloqueo. Si la app no observó previamente una fecha posterior, no puede conocer una alteración ocurrida antes de la siguiente comprobación. No requiere servidor ni permisos de red.


### Código de dispositivo y hora

El código se calcula de forma determinista a partir del SSAID de Android y el Package ID de esta app. Es específico por aplicación y normalmente se conserva tras reinstalar con la misma firma y usuario. Puede cambiar tras restablecer el teléfono de fábrica, cambiar usuario o cambiar la firma. La hora automática no es condición para usar la aplicación. El control offline compara UTC con tiempo monotónico y bloquea ante desvíos de 24 horas o más; no puede confirmar completamente el tiempo transcurrido durante un apagado.