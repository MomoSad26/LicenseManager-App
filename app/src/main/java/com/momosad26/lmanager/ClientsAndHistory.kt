package com.momosad26.lmanager

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.room.withTransaction
import com.momosad26.lmanager.data.*
import kotlinx.coroutines.launch
import java.text.Collator
import java.util.Locale
import java.util.UUID

private fun phone(raw: String): String {
    val digits = raw.filter { it in '0'..'9' }
    return when {
        digits.isEmpty() -> ""
        raw.trim().startsWith("+") -> "+$digits"
        digits.length == 8 -> "+53$digits"
        digits.startsWith("00") -> "+" + digits.drop(2)
        else -> "+$digits"
    }
}

private fun matches(list: List<Client>, query: String): List<Client> {
    val q = query.trim()
    val digits = q.filter(Char::isDigit)
    return list.filter { it.name.contains(q, true) || (digits.isNotEmpty() && it.phone.contains(digits)) }
}

@Composable
internal fun directory(dao: LicenseDao): List<Client> {
    val rows by remember(dao) { dao.clients() }.collectAsState(emptyList())
    return remember(rows) {
        val order = Collator.getInstance(Locale("es"))
        rows.sortedWith { a, b -> order.compare(a.name, b.name) }
    }
}

@Composable
internal fun ClientPicker(people: List<Client>, close: () -> Unit, choose: (Client) -> Unit) {
    var q by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = close, title = { Text("Seleccionar cliente") },
        text = {
            Column {
                SearchField(q) { q = it }
                val found = matches(people, q)
                if (found.isEmpty()) Text("Sin coincidencias")
                LazyColumn(Modifier.heightIn(max = 320.dp)) {
                    items(found, key = { it.id }) { c ->
                        TextButton({ choose(c) }, Modifier.fillMaxWidth()) {
                            Text(c.name + if (c.phone.isBlank()) "" else "\n" + c.phone)
                        }
                    }
                }
            }
        }, confirmButton = { TextButton(close) { Text("Cerrar") } })
}

@Composable
private fun SearchField(q: String, labelText: String = "Nombre o teléfono", update: (String) -> Unit) {
    OutlinedTextField(q, update, Modifier.fillMaxWidth(), singleLine = true,
        label = { Text(labelText) },
        trailingIcon = { if (q.isNotEmpty()) IconButton({ update("") }) { Text("✕") } })
}

@Composable
private fun ClientEditor(original: Client, close: () -> Unit, save: (Client) -> Unit) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(original.name) }
    var number by remember { mutableStateOf(original.phone) }
    val normalized = phone(number)
    fun failed() = Toast.makeText(context, "No se pudo leer el contacto. Puedes escribirlo manualmente.", Toast.LENGTH_LONG).show()
    // ACTION_PICK grants access only to the selected phone row.
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) runCatching {
            val uri = requireNotNull(result.data?.data)
            requireNotNull(context.contentResolver.query(uri, arrayOf(Phone.DISPLAY_NAME, Phone.NUMBER), null, null, null)).use {
                require(it.moveToFirst())
                name = it.getString(0) ?: name
                number = phone(it.getString(1).orEmpty())
            }
        }.onFailure { failed() }
    }
    AlertDialog(onDismissRequest = close, title = { Text(if (original.id.isEmpty()) "Nuevo cliente" else "Editar cliente") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Nombre") }, singleLine = true)
                OutlinedTextField(number, { number = it }, Modifier.fillMaxWidth(), label = { Text("Teléfono opcional") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = {
                            runCatching { picker.launch(Intent(Intent.ACTION_PICK).setType(Phone.CONTENT_TYPE)) }
                                .onFailure { failed() }
                        }) { Text("👤") }
                    })
                Text(if (number.isBlank()) "👤 Seleccionar de Contactos · 8 dígitos usan +53" else "Se guardará $normalized",
                    style = MaterialTheme.typography.bodySmall)
            }
        }, confirmButton = {
            Button(onClick = { save(Client(original.id.ifEmpty { UUID.randomUUID().toString() }, name.trim(), normalized)) },
                enabled = name.isNotBlank() && (number.isBlank() || normalized.matches(Regex("[+][1-9][0-9]{6,14}")))) { Text("Guardar") }
        }, dismissButton = { TextButton(close) { Text("Cancelar") } })
}

private fun openChat(context: Context, client: Client, message: String = ""): Boolean {
    val url = Uri.parse("https://wa.me/" + client.phone.removePrefix("+")).buildUpon()
        .apply { if (message.isNotBlank()) appendQueryParameter("text", message) }.build()
    return runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url)); true }.getOrElse {
        Toast.makeText(context, "No se pudo abrir WhatsApp.", Toast.LENGTH_LONG).show()
        false
    }
}

private fun IssuedLicenseEntity.days(now: Long) = ((expiresAt ?: now) - now + 86399L).coerceAtLeast(0L) / 86400L

private fun IssuedLicenseEntity.status(now: Long): String = when {
    annulledAt != null -> "Anulada"
    importedAt == null -> "Pendiente de importación"
    replacedBy != null -> "Renovada"
    isPerpetual -> "Permanente"
    expiresAt == null || expiresAt <= now -> "Vencida"
    formatDate(expiresAt) == formatDate(now) -> "Vence hoy"
    days(now) == 1L -> "Queda 1 día"
    else -> "Quedan ${days(now)} días"
}

private fun IssuedLicenseEntity.product(apps: List<AppProfileEntity>) =
    apps.firstOrNull { it.id == appId }?.name ?: "Aplicación eliminada"

@Composable
internal fun ClientsScreen(db: LicenseDatabase, people: List<Client>, apps: List<AppProfileEntity>, now: Long,
    review: () -> Unit) {
    val dao = db.licenseDao()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var q by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf<String?>(null) }
    var edit by remember { mutableStateOf<Client?>(null) }
    var remove by remember { mutableStateOf<Client?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Button({ edit = Client("", "", "") }) { Text("+ Nuevo cliente") }
            TextButton(review) { Text("Sin vincular") }
        }
        SearchField(q) { q = it }
        val found = matches(people, q)
        if (found.isEmpty()) Text(if (people.isEmpty()) "Agrega un cliente o revisa licencias sin vincular." else "Sin coincidencias")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(found, key = { it.id }) { c ->
                Card(onClick = { expanded = if (expanded == c.id) null else c.id }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(c.name, fontWeight = FontWeight.Bold)
                        Text(c.phone.ifBlank { "Sin teléfono" } + if (expanded == c.id) "  ▴" else "  ▾")
                        if (expanded == c.id) {
                            val rows by remember(c.id) { dao.licenses(c.id) }.collectAsState(emptyList())
                            Text("Vigentes · " + rows.count { it.deletedAt == null && it.importedAt != null && it.annulledAt == null && it.replacedBy == null && (it.isPerpetual || (it.expiresAt ?: 0L) > now) })
                            rows.filter { it.deletedAt == null && it.annulledAt == null && it.replacedBy == null }.forEach {
                                HorizontalDivider()
                                Text(it.product(apps) + " · " + it.status(now))
                                Text(it.deviceCode + " · " + formatDate(it.expiresAt), style = MaterialTheme.typography.bodySmall)
                            }
                            Row {
                                if (c.phone.isNotBlank()) TextButton({ openChat(context, c) }) { Text("WhatsApp") }
                                TextButton({ edit = c }) { Text("Editar") }
                                TextButton({ remove = c }) { Text("Eliminar") }
                            }
                        }
                    }
                }
            }
        }
    }
    edit?.let { c -> ClientEditor(c, { edit = null }) { value ->
        edit = null
        scope.launch { dao.saveClient(value) }
    } }
    remove?.let { c ->
        AlertDialog(onDismissRequest = { remove = null }, title = { Text("¿Eliminar a ${c.name}?") },
            text = { Text("Se borrará la ficha y su teléfono. Se conservan las licencias y el nombre original firmado.") },
            confirmButton = { TextButton({
                remove = null
                scope.launch { db.withTransaction { dao.unlink(c.id); dao.removeClient(c.id) } }
            }) { Text("Eliminar") } }, dismissButton = { TextButton({ remove = null }) { Text("Cancelar") } })
    }
}

@Composable
internal fun LicenseHistory(db: LicenseDatabase, people: List<Client>, now: Long, mode: Int, change: (Int) -> Unit,
    profiles: List<AppProfileEntity>, selectedProfileId: String?, onSelectProfile: (String?) -> Unit,
    onStatusChanged: (String, Long?) -> Unit,
    onTrashed: (String) -> Unit,
    renew: (IssuedLicenseEntity) -> Unit,
    onShare: (IssuedLicenseEntity) -> Unit, onCopy: (IssuedLicenseEntity) -> Unit) {
    val dao = db.licenseDao()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var q by remember { mutableStateOf("") }
    var page by remember(mode, q, selectedProfileId) { mutableStateOf(0) }
    var picker by remember { mutableStateOf<IssuedLicenseEntity?>(null) }
    var editor by remember { mutableStateOf<IssuedLicenseEntity?>(null) }
    var pending by remember { mutableStateOf<IssuedLicenseEntity?>(null) }
    var annulPending by remember { mutableStateOf<IssuedLicenseEntity?>(null) }
    var statusChangePending by remember { mutableStateOf<IssuedLicenseEntity?>(null) }
    var saving by remember { mutableStateOf(false) }
    val trash = mode == 3
    fun move(row: IssuedLicenseEntity, restore: Boolean) {
        if (saving) return
        saving = true
        scope.launch {
            try {
                val stamp = System.currentTimeMillis() / 1000L
                val changed = db.withTransaction {
                    val result = if (restore) dao.restoreLicense(row.licenseId)
                        else dao.trashLicense(row.licenseId, stamp)
                    if (result == 1) dao.reconcileEntitlement(row.appId, row.deviceCode, stamp)
                    result
                }
                if (changed == 1) {
                    if (!restore) onTrashed(row.licenseId)
                    Toast.makeText(context, if (restore) "Licencia restaurada en el historial"
                        else "Entrada movida a la papelera", Toast.LENGTH_SHORT).show()
                }
            } catch (error: android.database.SQLException) {
                Toast.makeText(context, "No se pudo actualizar el historial.", Toast.LENGTH_LONG).show()
            } finally {
                saving = false
            }
        }
    }
    fun updateImportState(row: IssuedLicenseEntity, importedAt: Long?) {
        if (saving) return
        saving = true
        scope.launch {
            try {
                val changed = db.updateImportStatus(row.licenseId, importedAt)
                if (changed) {
                    onStatusChanged(row.licenseId, importedAt)
                    Toast.makeText(context,
                        if (importedAt == null) "Licencia movida a Pendientes."
                        else "Importación confirmada y licencia añadida al Historial.",
                        Toast.LENGTH_LONG).show()
                } else Toast.makeText(context, "No se pudo cambiar el estado de la licencia.", Toast.LENGTH_LONG).show()
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                Toast.makeText(context, "No se pudo cambiar el estado de la licencia.", Toast.LENGTH_LONG).show()
            } finally { saving = false }
        }
    }
    fun annul(row: IssuedLicenseEntity) {
        if (saving) return
        saving = true
        scope.launch {
            try {
                if (db.annulEmission(row.licenseId, System.currentTimeMillis() / 1000L)) {
                    onTrashed(row.licenseId)
                    Toast.makeText(context, "Emisión anulada. Vigencia recalculada.", Toast.LENGTH_LONG).show()
                }
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                Toast.makeText(context, "No se pudo anular la emisión.", Toast.LENGTH_LONG).show()
            } finally { saving = false }
        }
    }
    val filter = q.trim()
    val soon by remember(selectedProfileId, filter, now) {
        dao.count(selectedProfileId, filter, 1, now)
    }.collectAsState(0)
    val count by remember(selectedProfileId, filter, mode, now) {
        dao.count(selectedProfileId, filter, mode, now)
    }.collectAsState(0)
    val pages = maxOf(1, (count + 9) / 10)
    LaunchedEffect(pages) { if (page >= pages) page = pages - 1 }
    val rows by remember(selectedProfileId, filter, mode, now, page) {
        dao.page(selectedProfileId, filter, mode, now, page * 10)
    }.collectAsState(emptyList())
    val byId = remember(people) { people.associateBy { it.id } }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                ProfileDropdown("Aplicación", profiles, selectedProfileId, onSelectProfile, true)
            }
            TextButton({ change(if (trash) 0 else 3) }) {
                Text(if (trash) "‹ Historial" else "Papelera")
            }
        }
        SearchField(q, "Nombre, teléfono o dispositivo") { q = it }
        if (trash) Text("Papelera · $count", fontWeight = FontWeight.SemiBold)
        else Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            listOf(
                listOf(0 to "Historial", 1 to "Por vencer ($soon)"),
                listOf(2 to "Sin vincular", 4 to "Pendientes")
            ).forEach { group ->
                Row(Modifier.fillMaxWidth()) {
                    group.forEach { (value, label) ->
                        TextButton({ change(value) }, Modifier.weight(1f),
                            colors = ButtonDefaults.textButtonColors(containerColor =
                                if (mode == value) MaterialTheme.colorScheme.secondaryContainer else androidx.compose.ui.graphics.Color.Transparent)) {
                            Text(label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
        if (rows.isEmpty()) Text("Sin licencias para este filtro.")
        key(page, mode, filter, selectedProfileId) {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(rows.filter { (it.deletedAt != null) == trash }, key = { it.licenseId }) { row ->
                    val client = row.clientId?.let { byId[it] }
                    val app = row.product(profiles)
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text(row.customerName + " · " + row.status(now), fontWeight = FontWeight.Bold,
                                color = when {
                                    row.annulledAt != null -> MaterialTheme.colorScheme.error
                                    row.importedAt == null -> MaterialTheme.colorScheme.tertiary
                                    row.replacedBy != null -> MaterialTheme.colorScheme.onSurfaceVariant
                                    row.isPerpetual -> MaterialTheme.colorScheme.primary
                                    row.days(now) <= 5L -> MaterialTheme.colorScheme.error
                                    row.days(now) <= 10L -> MaterialTheme.colorScheme.tertiary
                                    else -> MaterialTheme.colorScheme.onSurface
                                })
                            if (client != null && client.name != row.customerName) Text("Ficha · " + client.name)
                            Text(app + " · " + row.deviceCode, style = MaterialTheme.typography.bodySmall)
                            Text(formatDate(row.issuedAt) + " → " + formatDate(row.expiresAt),
                                style = MaterialTheme.typography.bodySmall)
                            if (row.importedAt == null) Text(
                                "No cuenta para vigencia, renovaciones ni recordatorios hasta confirmar la importación.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            row.annulledAt?.let {
                                Text("Anulada el ${formatDate(it)} · excluida de renovaciones",
                                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            }
                            if (trash) {
                                Text("Eliminada el ${formatDate(row.deletedAt)}", style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = { move(row, true) }, enabled = !saving) { Text("Restaurar") }
                                if (row.annulledAt == null && row.importedAt != null) TextButton(onClick = { annulPending = row }, enabled = !saving) {
                                    Text("Anular emisión", color = MaterialTheme.colorScheme.error)
                                }
                            } else {
                                if (row.annulledAt == null) {
                                    if (mode == 1) {
                                        Text(client?.phone?.ifBlank { null } ?: "Falta teléfono")
                                        row.remindedAt?.let { Text("Último aviso preparado · " + formatDate(it),
                                            style = MaterialTheme.typography.bodySmall) }
                                        Button(onClick = {
                                            val stamp = System.currentTimeMillis() / 1000L
                                            if (client != null && row.days(stamp) in 1L..10L) {
                                                val remaining = if (row.days(stamp) == 1L) "1 día" else "${row.days(stamp)} días"
                                                val deadline = if (formatDate(row.expiresAt) == formatDate(stamp)) "hoy" else "el ${formatDate(row.expiresAt)} (en $remaining)"
                                                val message = "Hola, ${client.name} 👋 Tu licencia de *$app* vence $deadline. ¿Deseas renovarla ahora? " +
                                                    "Responde Sí o No. ¡Gracias!"
                                                if (openChat(context, client, message)) scope.launch { dao.remind(row.licenseId, stamp) }
                                            }
                                        }, enabled = !client?.phone.isNullOrBlank()) { Text("Recordatorio") }
                                    }
                                    Row {
                                        TextButton({ onShare(row) }) { Text("Compartir") }
                                        TextButton({ onCopy(row) }) { Text("Copiar") }
                                        TextButton({ picker = row }) { Text(if (client == null) "Vincular" else "Cambiar ficha") }
                                    }
                                    if (client == null) TextButton({ editor = row }) { Text("+ Crear cliente y vincular") }
                                }
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    if (row.annulledAt == null && row.importedAt != null && row.replacedBy == null &&
                                        !row.isPerpetual && profiles.any { it.id == row.appId }) {
                                        TextButton({ renew(row) }) { Text("Renovar") }
                                    }
                                    if (row.annulledAt == null) TextButton(
                                        onClick = { statusChangePending = row }, enabled = !saving
                                    ) {
                                        Text(if (row.importedAt == null) "Confirmar importación" else "Mover a Pendientes")
                                    }
                                    Spacer(Modifier.weight(1f))
                                    TextButton(onClick = { pending = row }, enabled = !saving,
                                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = null)
                                        Text(" Eliminar")
                                    }
                                }
                                if (row.annulledAt == null && row.importedAt != null) TextButton(onClick = { annulPending = row }, enabled = !saving) {
                                    Text("Anular emisión", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            TextButton({ page-- }, enabled = page > 0) { Text("‹ Anterior") }
            Text("${page + 1} / $pages · $count")
            TextButton({ page++ }, enabled = page + 1 < pages) { Text("Siguiente ›") }
        }
    }
    statusChangePending?.let { row ->
        val toPending = row.importedAt != null
        AlertDialog(
            onDismissRequest = { statusChangePending = null },
            title = { Text(if (toPending) "¿Mover a Pendientes?" else "¿Confirmar importación?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(row.customerName + " · " + row.product(profiles), fontWeight = FontWeight.Bold)
                    Text(row.deviceCode)
                    Text(if (toPending)
                        "La licencia dejará de contar para la vigencia, las renovaciones, Por vencer y los recordatorios."
                        else "Confirmas que ${row.customerName} importó esta licencia. Pasará al Historial y podrá contar para la vigencia y las renovaciones.")
                    Text("El archivo .lic firmado y su fecha de vencimiento no cambiarán.")
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    statusChangePending = null
                    updateImportState(row, if (toPending) null else System.currentTimeMillis() / 1000L)
                }, enabled = !saving) {
                    Text(if (toPending) "Sí, mover a Pendientes" else "Sí, confirmar importación")
                }
            },
            dismissButton = { TextButton({ statusChangePending = null }) { Text("Cancelar") } }
        )
    }
    annulPending?.let { row ->
        var confirmed by remember(row.licenseId) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { annulPending = null },
            title = { Text("¿Anular emisión?") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(row.customerName + " · " + row.product(profiles), fontWeight = FontWeight.Bold)
                    Text(row.deviceCode)
                    Text("Emitida el ${formatDate(row.issuedAt)} · vence ${formatDate(row.expiresAt)}")
                    Text("Se excluirá esta emisión de los días pendientes y de los recordatorios. Si existe otra licencia anterior vigente, se recuperará su plazo.")
                    Text("La anulación administrativa es permanente. No revoca un archivo entregado ni cambia el vencimiento de emisiones posteriores ya firmadas.")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = confirmed, onCheckedChange = { confirmed = it })
                        Text("Confirmo que esta emisión fue un error y no se entregó al cliente.")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { annulPending = null; annul(row) }, enabled = confirmed && !saving) {
                    Text("Anular emisión", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton({ annulPending = null }) { Text("Cancelar") } }
        )
    }
    pending?.let { row ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("¿Eliminar del historial?") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(row.customerName + " · " + row.product(profiles), fontWeight = FontWeight.Bold)
                    Text(row.deviceCode)
                    Text("Emitida el ${formatDate(row.issuedAt)} · ${row.status(now)}")
                    Text("La entrada pasará a la papelera y dejará de aparecer en los recordatorios. Puedes restaurarla desde Historial.")
                    Text("Eliminar esta entrada no revoca la licencia entregada. Se conservan el cliente y el plazo para renovar.")
                }
            },
            confirmButton = {
                TextButton(onClick = { pending = null; move(row, false) }, enabled = !saving) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton({ pending = null }) { Text("Cancelar") } }
        )
    }
    picker?.let { row -> ClientPicker(people, { picker = null }) { c ->
        picker = null
        scope.launch { dao.link(row.licenseId, c.id) }
    } }
    editor?.let { row -> ClientEditor(Client("", row.customerName, ""), { editor = null }) { c ->
        editor = null
        scope.launch { db.withTransaction { dao.saveClient(c); dao.link(row.licenseId, c.id) } }
    } }
}

@Composable
internal fun RenewalBasePicker(rows: List<IssuedLicenseEntity>, now: Long,
    close: () -> Unit, choose: (IssuedLicenseEntity) -> Unit) {
    AlertDialog(
        onDismissRequest = close,
        title = { Text("Licencia instalada") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Confirma con el cliente la licencia que tiene activada. LManager funciona sin conexión y no puede detectarla automáticamente.")
                LazyColumn(Modifier.heightIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(rows, key = { it.licenseId }) { row ->
                        TextButton(onClick = { choose(row) }, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.fillMaxWidth()) {
                                Text(row.customerName + if (row.isPerpetual) " · Permanente" else " · ${row.days(now)} días",
                                    fontWeight = FontWeight.SemiBold)
                                Text("Emitida ${preciseDate(row.issuedAt)} · vence ${preciseDate(row.expiresAt)}")
                                Text("ID: ${row.licenseId.takeLast(8)}" + if (row.deletedAt != null) " · Papelera" else "",
                                    style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(close) { Text("Cancelar") } }
    )
}

private fun preciseDate(epoch: Long?): String =
    epoch?.let { java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(java.util.Date(it * 1000L)) }
        ?: "Sin vencimiento"
