package com.momosad26.lmanager

import androidx.room.withTransaction
import com.momosad26.lmanager.data.IssueGuard
import com.momosad26.lmanager.data.reconcileEntitlement
import com.momosad26.lmanager.data.updateImportStatus
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.IconButton
import kotlinx.coroutines.delay
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.momosad26.lmanager.data.AppProfileEntity
import com.momosad26.lmanager.data.IssuedLicenseEntity
import com.momosad26.lmanager.data.LicenseDatabase
import com.momosad26.lmanager.license.LicenseIssuer
import com.momosad26.lmanager.security.SigningKeyManager
import com.momosad26.lmanager.security.RootAuthorityManager
import com.momosad26.lmanager.security.IdentityBackupManager
import com.momosad26.lmanager.security.FullBackupManager
import com.momosad26.lmanager.security.BackupVerification
import com.momosad26.lmanager.security.LocalPasswordStore
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                LManagerRoot(LicenseDatabase.get(applicationContext), SigningKeyManager(applicationContext))
            }
        }
    }
}

@Composable
private fun LManagerRoot(database: LicenseDatabase, keyManager: SigningKeyManager) {
    val context = LocalContext.current
    val store = remember { LocalPasswordStore(context) }
    val scope = rememberCoroutineScope()
    var configured by remember { mutableStateOf(store.isConfigured()) }
    var unlocked by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    if (configured && unlocked) {
        LManagerApp(database, keyManager)
    } else {
        val setupMode = !configured
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Default.Key, contentDescription = null,
                tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(12.dp))
            Text(
                if (setupMode) "Protege LManager" else "Desbloquear LManager",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                if (setupMode) "Crea una contraseña maestra para acceder a tu emisor de licencias."
                else "Introduce tu contraseña maestra para continuar.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(18.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it; error = null },
                label = { Text("Contraseña maestra") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (setupMode) {
                OutlinedTextField(
                    value = confirmation,
                    onValueChange = { confirmation = it; error = null },
                    label = { Text("Repetir contraseña") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (error != null) {
                Text(error.orEmpty(), color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 8.dp))
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    when {
                        password.isBlank() -> error = "Escribe la contraseña."
                        setupMode && password.length < LocalPasswordStore.MIN_PASSWORD_LENGTH ->
                            error = "Usa al menos 10 caracteres."
                        setupMode && password != confirmation ->
                            error = "Las contraseñas no coinciden."
                        else -> {
                            busy = true
                            scope.launch {
                                val result = runCatching {
                                    withContext(Dispatchers.Default) {
                                        if (setupMode) {
                                            store.savePassword(password)
                                            true
                                        } else {
                                            store.verifyPassword(password)
                                        }
                                    }
                                }.getOrDefault(false)
                                if (result) {
                                    configured = true
                                    unlocked = true
                                    password = ""
                                    confirmation = ""
                                } else {
                                    error = if (setupMode) "No se pudo guardar la contraseña."
                                    else "La contraseña no es correcta."
                                }
                                busy = false
                            }
                        }
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (busy) "Comprobando..." else if (setupMode) "Crear contraseña" else "Desbloquear")
            }
            if (setupMode) {
                Spacer(Modifier.height(12.dp))
                Text(
                    "Guárdala en un lugar seguro. Esta primera versión no incluye recuperación de contraseña; borrar los datos de LManager también puede eliminar las claves de firma.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

private enum class LManagerTab(val label: String) {
    APPS("Aplicaciones"), CLIENTS("Clientes"), ISSUE("Emitir"), HISTORY("Historial")
}

private enum class IdentityBackupAction { CREATE, VERIFY, RESTORE, FULL_CREATE }

private data class BackupDialogRequest(
    val action: IdentityBackupAction,
    val profile: AppProfileEntity? = null,
    val uri: Uri? = null
)

private sealed interface BackupOperationResult {
    data class Created(val profileName: String, val file: File) : BackupOperationResult
    data class Verified(val verification: BackupVerification) : BackupOperationResult
    data class Restored(val profile: AppProfileEntity) : BackupOperationResult
    data class FullRestored(val profiles: List<AppProfileEntity>) : BackupOperationResult
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LManagerApp(database: LicenseDatabase, keyManager: SigningKeyManager) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dao = database.licenseDao()
    val profiles by remember(dao) { dao.observeApps() }.collectAsState(initial = emptyList())
    var selectedProfileId by remember { mutableStateOf<String?>(null) }
    var selectedTab by remember { mutableStateOf(LManagerTab.APPS) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var backupDialogRequest by remember { mutableStateOf<BackupDialogRequest?>(null) }
    var backupPassword by remember { mutableStateOf("") }
    var backupPasswordConfirmation by remember { mutableStateOf("") }
    var pendingPickerAction by remember { mutableStateOf(IdentityBackupAction.RESTORE) }
    var pendingPickerProfile by remember { mutableStateOf<AppProfileEntity?>(null) }
    val backupFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            backupDialogRequest = BackupDialogRequest(pendingPickerAction, pendingPickerProfile, uri)
            backupPassword = ""
            backupPasswordConfirmation = ""
        }
    }
    var customerName by remember { mutableStateOf("") }
    var deviceCode by remember { mutableStateOf("") }
    var durationText by remember { mutableStateOf("365") }
    var perpetual by remember { mutableStateOf(false) }
    var generatedLicense by remember { mutableStateOf<IssuedLicenseEntity?>(null) }
    var showImportPrompt by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(profiles) {
        if (selectedProfileId == null || profiles.none { it.id == selectedProfileId }) {
            selectedProfileId = profiles.firstOrNull()?.id
        }
    }

    val selectedProfile = profiles.firstOrNull { it.id == selectedProfileId }
    var historyProfileId by remember { mutableStateOf<String?>(null) }
    val people = directory(dao)
    var clientId by remember { mutableStateOf<String?>(null) }
    var choosing by remember { mutableStateOf(false) }
    var historyMode by remember { mutableStateOf(0) }
    var now by remember { mutableStateOf(System.currentTimeMillis() / 1000L) }
    var waitSeconds by remember { mutableStateOf(30) }
    val boot = remember { android.provider.Settings.Global.getInt(context.contentResolver,
        android.provider.Settings.Global.BOOT_COUNT, -1) }
    LaunchedEffect(selectedTab) {
        while (true) {
            now = System.currentTimeMillis() / 1000L
            delay(30_000)
        }
    }
    LaunchedEffect(busy, generatedLicense?.licenseId) {
        val guard = dao.guard()
        do {
            waitSeconds = guard?.remaining(boot) ?: 0
            if (waitSeconds > 0) delay(250)
        } while (waitSeconds > 0)
    }
    LaunchedEffect(people) {
        if (clientId != null) {
            val person = people.find { it.id == clientId }
            clientId = person?.id
            customerName = person?.name.orEmpty()
        }
    }
    if (choosing) ClientPicker(people, { choosing = false }) {
        clientId = it.id
        customerName = it.name
        choosing = false
    }
    var confirmedBaseId by remember { mutableStateOf<String?>(null) }
    var choosingBase by remember { mutableStateOf(false) }
    val loaded: List<IssuedLicenseEntity>? by remember(selectedProfileId, deviceCode.trim()) {
        dao.licensesForDevice(selectedProfileId.orEmpty(), deviceCode.trim())
    }.collectAsState(initial = null)
    val candidates = loaded.orEmpty().filter {
        it.appId == selectedProfileId && it.deviceCode == deviceCode.trim() &&
            it.annulledAt == null && it.deletedAt == null && it.importedAt != null
    }
    val pendingDuplicate = loaded.orEmpty().any {
        it.appId == selectedProfileId && it.deviceCode == deviceCode.trim() &&
            it.annulledAt == null && it.deletedAt == null && it.importedAt == null
    }
    val live = candidates.filter { it.isPerpetual || (it.expiresAt ?: 0L) > now }
    val best = live.firstOrNull()
    val confirmedBase = live.find { it.licenseId == confirmedBaseId }
    val renewal = confirmedBase ?: best
    val conflict = confirmedBase != null && best != null &&
        ((!confirmedBase.isPerpetual && best.isPerpetual) ||
         (!best.isPerpetual && !confirmedBase.isPerpetual &&
          (best.expiresAt ?: 0L) > (confirmedBase.expiresAt ?: 0L)))
    if (choosingBase) RenewalBasePicker(live, now, { choosingBase = false }) {
        confirmedBaseId = it.licenseId
        generatedLicense = null
        choosingBase = false
    }
    LaunchedEffect(selectedProfileId, customerName, deviceCode, durationText, perpetual) {
        generatedLicense = null
        showImportPrompt = false
    }

    Scaffold(
        topBar = {
            TopAppBar(title = {
                Column {
                    Text("LManager", fontWeight = FontWeight.Bold)
                    Text("Centro de licencias", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            })
        },
        bottomBar = {
            NavigationBar {
                LManagerTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab; notice = null },
                        icon = {
                            Icon(
                                when (tab) {
                                    LManagerTab.APPS -> Icons.Default.Apps
                                    LManagerTab.CLIENTS -> Icons.Default.People
                                    LManagerTab.ISSUE -> Icons.Default.Add
                                    LManagerTab.HISTORY -> Icons.Default.History
                                },
                                contentDescription = tab.label
                            )
                        },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { insets ->
        Column(
            modifier = Modifier.fillMaxSize().padding(insets).padding(horizontal = 16.dp)
        ) {
            if (notice != null) {
                Text(notice.orEmpty(), color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(vertical = 8.dp))
            }
            when (selectedTab) {
                LManagerTab.APPS -> AppsScreen(
                    profiles = profiles,
                    onExportRootKey = {
                        runCatching { RootAuthorityManager(keyManager).exportRootPublicKeyPem() }
                            .onSuccess { shareText(context, "Clave pública raíz de LManager", it) }
                            .onFailure { notice = it.message ?: "No se pudo exportar la clave raíz." }
                    },
                    onAdd = { showCreateDialog = true },
                    onSelect = { selectedProfileId = it.id; selectedTab = LManagerTab.ISSUE },
                    onDelete = { profile ->
                        busy = true
                        scope.launch {
                            runCatching { withContext(Dispatchers.IO) { dao.deleteApp(profile.id) } }
                                .onSuccess {
                                    if (historyProfileId == profile.id) historyProfileId = null
                                    if (selectedProfileId == profile.id) selectedProfileId = null
                                    generatedLicense = null
                                    notice = "Aplicación eliminada del catálogo. Se conserva el historial y la clave local."
                                }.onFailure { notice = it.message ?: "No se pudo eliminar la aplicación." }
                            busy = false
                        }
                    },
                    onExportKey = { profile ->
                        runCatching { keyManager.exportPublicKeyPem(profile.keyAlias) }
                            .onSuccess { shareText(context, "Clave pública de ${profile.name}", it) }
                            .onFailure { notice = it.message ?: "No se pudo exportar la clave pública." }
                    },
                    onCreateBackup = { profile ->
                        backupDialogRequest = BackupDialogRequest(IdentityBackupAction.CREATE, profile)
                        backupPassword = ""
                        backupPasswordConfirmation = ""
                    },
                    onVerifyBackup = { profile ->
                        pendingPickerAction = IdentityBackupAction.VERIFY
                        pendingPickerProfile = profile
                        backupFilePicker.launch(arrayOf("*/*"))
                    },
                    onRestoreBackup = {
                        pendingPickerAction = IdentityBackupAction.RESTORE
                        pendingPickerProfile = null
                        backupFilePicker.launch(arrayOf("*/*"))
                    },
                    onCreateFullBackup = {
                        backupDialogRequest = BackupDialogRequest(IdentityBackupAction.FULL_CREATE)
                        backupPassword = ""
                        backupPasswordConfirmation = ""
                    },
                )
                LManagerTab.CLIENTS -> ClientsScreen(database, people, profiles, now) {
                    historyMode = 2
                    notice = null
                    historyProfileId = null
                    selectedTab = LManagerTab.HISTORY
                }
                LManagerTab.ISSUE -> IssueScreen(
                    pick = { choosing = true },
                    waitSeconds = waitSeconds,
                    renewal = renewal,
                    baseConfirmed = confirmedBase != null,
                    baseConflict = conflict,
                    historyLoaded = loaded != null,
                    pendingDuplicate = pendingDuplicate && generatedLicense == null,
                    chooseBase = { choosingBase = true },
                    reviewHistory = {
                        historyProfileId = selectedProfileId
                        historyMode = 0
                        selectedTab = LManagerTab.HISTORY
                    },
                    now = now,
                    profiles = profiles,
                    selectedProfileId = selectedProfileId,
                    onSelectProfile = { selectedProfileId = it; confirmedBaseId = null },
                    customerName = customerName,
                    onCustomerChange = { clientId = null; customerName = it },
                    deviceCode = deviceCode,
                    onDeviceChange = { deviceCode = it; confirmedBaseId = null },
                    durationText = durationText,
                    onDurationChange = { durationText = it.filter(Char::isDigit).take(6) },
                    perpetual = perpetual,
                    onPerpetualChange = { perpetual = it },
                    generatedLicense = generatedLicense,
                    showImportPrompt = showImportPrompt,
                    busy = busy,
                    onKeepPending = {
                        showImportPrompt = false
                        notice = "Licencia guardada en Pendientes."
                    },
                    onConfirmImported = { id ->
                        scope.launch {
                            val stamp = System.currentTimeMillis() / 1000L
                            runCatching { database.updateImportStatus(id, stamp) }
                                .onSuccess { changed ->
                                    if (changed) {
                                        generatedLicense = generatedLicense?.copy(importedAt = stamp)
                                        showImportPrompt = false
                                        notice = "Importación confirmada y licencia añadida al Historial."
                                    } else notice = "No se pudo confirmar la importación de esta licencia."
                                }
                                .onFailure { notice = it.message ?: "No se pudo confirmar la importación." }
                        }
                    },
                    onGenerate = {
                        val profile = selectedProfile
                        val days = durationText.toIntOrNull()
                        when {
                            busy || waitSeconds > 0 -> Unit
                            loaded == null -> notice = "Espera a que se cargue el historial."
                            best != null && confirmedBase == null -> notice = "Confirma la licencia instalada en el cliente antes de firmar."
                            conflict -> notice = "Anula primero las emisiones no entregadas que tienen mayor vigencia."
                            profile == null -> notice = "Primero registra una aplicación."
                            customerName.isBlank() || deviceCode.isBlank() ->
                                notice = "Completa el cliente y el código del dispositivo."
                            !perpetual && (days == null || days <= 0) ->
                                notice = "Introduce una duración válida en días."
                            else -> {
                                val personId = clientId
                                val name = customerName.trim()
                                val device = deviceCode.trim()
                                val forever = perpetual
                                val baseId = confirmedBase?.licenseId
                                generatedLicense = null
                                showImportPrompt = false
                                busy = true
                                notice = null
                                scope.launch {
                                    runCatching {
                                        withContext(Dispatchers.IO) {
                                            database.withTransaction {
                                                check((dao.guard()?.remaining(boot) ?: 0) == 0) { "Espera 30 segundos entre emisiones." }
                                                // The bound installation identifies the entitlement. Display names
                                                // and optional address-book links may change between purchases.
                                                val currentTime = System.currentTimeMillis() / 1000L
                                                val maximum = dao.current(profile.id, device)?.takeIf {
                                                    it.isPerpetual || (it.expiresAt ?: 0L) > currentTime
                                                }
                                                val old = baseId?.let { dao.byId(it) }
                                                if (baseId != null) require(old != null && old.deletedAt == null && old.annulledAt == null &&
                                                    old.importedAt != null && old.appId == profile.id && old.deviceCode == device) {
                                                    "La licencia base cambió. Selecciónala nuevamente."
                                                }
                                                if (maximum != null) require(old != null &&
                                                    (old.isPerpetual || (!maximum.isPerpetual &&
                                                     (old.expiresAt ?: 0L) >= (maximum.expiresAt ?: 0L)))) {
                                                    "Confirma la licencia instalada y anula primero cualquier emisión no entregada de mayor vigencia."
                                                }
                                                require(maximum?.isPerpetual != true || forever) {
                                                    "Este dispositivo ya tiene una licencia permanente."
                                                }
                                                val carry = old?.expiresAt?.takeIf { it > currentTime }
                                                val signed = LicenseIssuer.issue(profile, name, device, days, forever,
                                                    keyManager, carry).copy(clientId = personId)
                                                dao.insertLicense(signed)
                                                dao.saveGuard(IssueGuard(boot = boot, elapsed = android.os.SystemClock.elapsedRealtime(),
                                                    wall = System.currentTimeMillis()))
                                                signed
                                            }

                                        }
                                    }.onSuccess {
                                        waitSeconds = 30
                                        generatedLicense = it
                                        showImportPrompt = true
                                        confirmedBaseId = null
                                        notice = "Licencia generada y guardada en Pendientes."
                                    }.onFailure {
                                        notice = it.message ?: "No se pudo generar la licencia."
                                    }
                                    busy = false
                                }
                            }
                        }
                    },
                    onCopy = { license ->
                        scope.launch {
                            val current = dao.byId(license.licenseId)
                            if (current != null && current.annulledAt == null && current.deletedAt == null) {
                                copyText(context, "LManager license", current.licenseJson)
                                notice = "Archivo de licencia copiado."
                            } else notice = "Esta emisión ya no está disponible para compartir."
                        }
                    },
                    onShare = { license ->
                        scope.launch {
                            val current = dao.byId(license.licenseId)
                            if (current != null && current.annulledAt == null && current.deletedAt == null) shareLicenseFile(context, current)
                            else notice = "Esta emisión ya no está disponible para compartir."
                        }
                    }
                )
                LManagerTab.HISTORY -> LicenseHistory(
                    db = database, people = people, now = now, mode = historyMode, change = { historyMode = it },
                    onStatusChanged = { id, importedAt ->
                        if (generatedLicense?.licenseId == id) generatedLicense = generatedLicense?.copy(importedAt = importedAt)
                        confirmedBaseId = null
                        notice = if (importedAt == null) "Licencia movida a Pendientes."
                            else "Importación confirmada y licencia añadida al Historial."
                    },
                    onTrashed = { id ->
                        if (generatedLicense?.licenseId == id) generatedLicense = null
                        if (confirmedBaseId == id) confirmedBaseId = null
                        notice = null
                    },
                    renew = { row ->
                        val linked = people.find { it.id == row.clientId }
                        selectedProfileId = row.appId
                        customerName = linked?.name ?: row.customerName
                        clientId = linked?.id
                        deviceCode = row.deviceCode
                        confirmedBaseId = null
                        generatedLicense = null
                        perpetual = false
                        notice = "Revisa la duración antes de firmar."
                        selectedTab = LManagerTab.ISSUE
                    },
                    profiles = profiles,
                    selectedProfileId = historyProfileId,
                    onSelectProfile = { historyProfileId = it },

                    onShare = { row ->
                        scope.launch {
                            val current = dao.byId(row.licenseId)
                            if (current != null && current.annulledAt == null && current.deletedAt == null) shareLicenseFile(context, current)
                            else notice = "Esta emisión ya no está disponible para compartir."
                        }
                    },
                    onCopy = { row ->
                        scope.launch {
                            val current = dao.byId(row.licenseId)
                            if (current != null && current.annulledAt == null && current.deletedAt == null) {
                                copyText(context, "LManager license", current.licenseJson)
                                notice = "Licencia copiada."
                            } else notice = "Esta emisión ya no está disponible para compartir."
                        }
                    }
                )
            }
        }
    }

    if (showCreateDialog) {
        CreateAppDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name, packageId ->
                showCreateDialog = false
                busy = true
                scope.launch {
                    runCatching {
                        withContext(Dispatchers.IO) {
                            val id = UUID.randomUUID().toString()
                            val alias = "lmanager_sign_${id.replace("-", "")}"
                            keyManager.createSigningKey(alias)
                            AppProfileEntity(
                                id, name.trim(), packageId.trim(), alias,
                                System.currentTimeMillis() / 1000L
                            ).also { dao.insertApp(it) }
                        }
                    }.onSuccess {
                        selectedProfileId = it.id
                        selectedTab = LManagerTab.APPS
                        notice = "Aplicación registrada y clave de firma creada."
                    }.onFailure {
                        notice = it.message ?: "No se pudo registrar la aplicación."
                    }
                    busy = false
                }
            }
        )
    }

    backupDialogRequest?.let { request ->
        BackupPasswordDialog(
            request = request,
            password = backupPassword,
            confirmation = backupPasswordConfirmation,
            onPasswordChange = { backupPassword = it },
            onConfirmationChange = { backupPasswordConfirmation = it },
            onDismiss = {
                backupDialogRequest = null
                backupPassword = ""
                backupPasswordConfirmation = ""
            },
            onConfirm = {
                val selectedRequest = request
                val passwordValue = backupPassword
                backupDialogRequest = null
                backupPassword = ""
                backupPasswordConfirmation = ""
                busy = true
                scope.launch {
                    val result = runCatching {
                        withContext(Dispatchers.IO) {
                            val backupManager = IdentityBackupManager(keyManager)
                            when (selectedRequest.action) {
                                IdentityBackupAction.CREATE -> {
                                    val profile = requireNotNull(selectedRequest.profile)
                                    val backupBytes = backupManager.createBackup(profile, passwordValue)
                                    val directory = File(context.cacheDir, "backups").apply { mkdirs() }
                                    val safeName = profile.name
                                        .replace(Regex("[^A-Za-z0-9_-]"), "_")
                                        .take(40)
                                        .ifBlank { "app" }
                                    val file = File(
                                        directory,
                                        "LManager-$safeName-${System.currentTimeMillis()}.lmbak"
                                    )
                                    file.writeBytes(backupBytes)
                                    BackupOperationResult.Created(profile.name, file)
                                }
                                IdentityBackupAction.VERIFY -> {
                                    val uri = requireNotNull(selectedRequest.uri)
                                    val bytes = readIdentityBackup(context, uri)
                                    val verification = backupManager.verifyBackup(
                                        bytes,
                                        passwordValue,
                                        selectedRequest.profile
                                    )
                                    BackupOperationResult.Verified(verification)
                                }
                                IdentityBackupAction.RESTORE -> {
                                    val uri = requireNotNull(selectedRequest.uri)
                                    val bytes = readIdentityBackup(context, uri)
                                    if (FullBackupManager.isFullBackup(bytes)) {
                                        val restored = FullBackupManager(keyManager).restoreBackup(bytes, passwordValue)
                                        database.withTransaction {
                                            dao.restoreApps(restored.apps)
                                            dao.importClients(restored.clients)
                                            dao.importHistory(restored.history)
                                            // Preserve annulments when a backup is merged with existing data.
                                            restored.history.filter { it.annulledAt != null }.forEach { row ->
                                                val local = dao.byId(row.licenseId)
                                                if (local?.licenseJson == row.licenseJson) {
                                                    dao.annulLicense(row.licenseId, requireNotNull(row.annulledAt))
                                                }
                                            }
                                            val stamp = System.currentTimeMillis() / 1000L
                                            restored.history.map { it.appId to it.deviceCode }.distinct().forEach { (app, device) ->
                                                dao.reconcileEntitlement(app, device, stamp)
                                            }
                                        }
                                        BackupOperationResult.FullRestored(restored.apps)

                                    } else {
                                        val restoredProfile = backupManager.restoreBackup(bytes, passwordValue)
                                        dao.restoreApp(restoredProfile)
                                        BackupOperationResult.Restored(restoredProfile)
                                    }
                                }
                                IdentityBackupAction.FULL_CREATE -> {
                                    val snapshot = database.withTransaction {
                                        Triple(dao.allApps(), dao.allClients(), dao.exportHistory())
                                    }
                                    val backupBytes = FullBackupManager(keyManager).createBackup(
                                        snapshot.first, passwordValue, snapshot.second, snapshot.third)
                                    val directory = File(context.cacheDir, "backups").apply { mkdirs() }
                                    val file = File(directory, "LManager-Completo-${System.currentTimeMillis()}.lmbak")
                                    file.writeBytes(backupBytes)
                                    BackupOperationResult.Created("${profiles.size} aplicaciones", file)
                                }
                            }
                        }
                    }
                    result.onSuccess { operation ->
                        when (operation) {
                            is BackupOperationResult.Created -> {
                                shareIdentityBackup(context, operation.file)
                                notice = "Respaldo cifrado creado para ${operation.profileName}."
                            }
                            is BackupOperationResult.Verified -> {
                                val detail = if (operation.verification.keyMatchesCurrentProfile) {
                                    "La clave coincide con la identidad instalada."
                                } else {
                                    "El archivo es válido, pero usa una clave distinta de la identidad local."
                                }
                                notice = "Respaldo verificado: ${operation.verification.profileName}. $detail"
                            }
                            is BackupOperationResult.Restored -> {
                                selectedProfileId = operation.profile.id
                                selectedTab = LManagerTab.APPS
                                notice = "Identidad restaurada para ${operation.profile.name}. Ya puedes emitir con la clave recuperada."
                            }
                            is BackupOperationResult.FullRestored -> {
                                generatedLicense = null
                                confirmedBaseId = null
                                selectedProfileId = operation.profiles.firstOrNull()?.id
                                selectedTab = LManagerTab.APPS
                                notice = "Respaldo completo restaurado: ${operation.profiles.size} aplicaciones y sus identidades originales."
                            }
                        }
                    }.onFailure {
                        notice = it.message ?: "No se pudo completar la operación de respaldo."
                    }
                    busy = false
                }
            }
        )
    }
}

@Composable
private fun AppsScreen(
    profiles: List<AppProfileEntity>,
    onExportRootKey: () -> Unit,
    onAdd: () -> Unit,
    onSelect: (AppProfileEntity) -> Unit,
    onDelete: (AppProfileEntity) -> Unit,
    onExportKey: (AppProfileEntity) -> Unit,
    onCreateBackup: (AppProfileEntity) -> Unit,
    onVerifyBackup: (AppProfileEntity) -> Unit,
    onRestoreBackup: () -> Unit,
    onCreateFullBackup: () -> Unit
) {
    var deleting by remember { mutableStateOf<AppProfileEntity?>(null) }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tus aplicaciones", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("${profiles.size} registradas", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text("Añadir aplicación") }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onCreateFullBackup) { Text("Respaldo completo") }
                    TextButton(onClick = onRestoreBackup) { Text("Restaurar") }
                }
                TextButton(onClick = onExportRootKey) { Text("Crear / exportar clave raíz pública") }
                HorizontalDivider()
            }
        }
        if (profiles.isEmpty()) {
            item { EmptyState("Sin aplicaciones", "Añade una aplicación para comenzar.") }
        }
        items(profiles, key = { it.id }) { profile ->
            var expanded by remember { mutableStateOf(false) }
            Card(Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Apps, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                            Text(profile.name, fontWeight = FontWeight.SemiBold)
                            Text(profile.packageId, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Box {
                            TextButton(onClick = { expanded = true }) { Text("Opciones") }
                            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                DropdownMenuItem(text = { Text("Emitir licencia") }, onClick = { expanded = false; onSelect(profile) })
                                DropdownMenuItem(text = { Text("Clave pública de emisión") }, onClick = { expanded = false; onExportKey(profile) })
                                DropdownMenuItem(text = { Text("Crear respaldo") }, onClick = { expanded = false; onCreateBackup(profile) })
                                DropdownMenuItem(text = { Text("Verificar respaldo") }, onClick = { expanded = false; onVerifyBackup(profile) })
                                DropdownMenuItem(text = { Text("Eliminar aplicación", color = MaterialTheme.colorScheme.error) },
                                    onClick = { expanded = false; deleting = profile })
                            }
                        }
                    }
                }
            }
        }
        item {
            Text("El respaldo completo incluye las identidades y la autoridad raíz. Guárdalo fuera del teléfono.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    deleting?.let { profile ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("¿Eliminar ${profile.name}?") },
            text = { Text("Se quitará del catálogo de emisión. Se conservarán el historial y la clave local. Los próximos respaldos completos omitirán su clave, pero conservarán el historial. Guarda un respaldo antes de eliminarla. Las licencias entregadas seguirán siendo válidas.") },
            confirmButton = { TextButton(onClick = { deleting = null; onDelete(profile) }) {
                Text("Eliminar", color = MaterialTheme.colorScheme.error)
            } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
internal fun ProfileDropdown(
    label: String,
    profiles: List<AppProfileEntity>,
    selectedId: String?,
    onSelect: (String?) -> Unit,
    allowAll: Boolean = false
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        androidx.compose.material3.OutlinedButton(
            onClick = { expanded = true }, modifier = Modifier.fillMaxWidth(),
            enabled = profiles.isNotEmpty() || allowAll
        ) {
            Text("$label: ${profiles.firstOrNull { it.id == selectedId }?.name ?: if (allowAll) "Todas" else "Seleccionar"} ▾")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (allowAll) DropdownMenuItem(text = { Text("Todas las aplicaciones") },
                onClick = { expanded = false; onSelect(null) })
            profiles.forEach { profile ->
                DropdownMenuItem(text = { Text(profile.name) },
                    onClick = { expanded = false; onSelect(profile.id) })
            }
        }
    }
}

@Composable
private fun IssueScreen(
    pick: () -> Unit,
    waitSeconds: Int,
    renewal: IssuedLicenseEntity?,
    baseConfirmed: Boolean,
    baseConflict: Boolean,
    historyLoaded: Boolean,
    pendingDuplicate: Boolean,
    chooseBase: () -> Unit,
    reviewHistory: () -> Unit,
    now: Long,
    profiles: List<AppProfileEntity>,
    selectedProfileId: String?,
    onSelectProfile: (String) -> Unit,
    customerName: String,
    onCustomerChange: (String) -> Unit,
    deviceCode: String,
    onDeviceChange: (String) -> Unit,
    durationText: String,
    onDurationChange: (String) -> Unit,
    perpetual: Boolean,
    onPerpetualChange: (Boolean) -> Unit,
    generatedLicense: IssuedLicenseEntity?,
    showImportPrompt: Boolean,
    busy: Boolean,
    onKeepPending: () -> Unit,
    onConfirmImported: (String) -> Unit,
    onGenerate: () -> Unit,
    onCopy: (IssuedLicenseEntity) -> Unit,
    onShare: (IssuedLicenseEntity) -> Unit
) {
    Column(Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Emitir licencia", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (profiles.isEmpty()) {
            EmptyState("Todavía no hay aplicaciones",
                "Ve a Aplicaciones y registra el primer producto.")
        } else {
            ProfileDropdown("Aplicación destino", profiles, selectedProfileId, { it?.let(onSelectProfile) })
            OutlinedTextField(customerName, onCustomerChange, label = { Text("Nombre del cliente") },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                trailingIcon = {
                    Row {
                        IconButton(pick) { Icon(Icons.Default.Search, contentDescription = "Buscar cliente") }
                        if (customerName.isNotEmpty()) IconButton({ onCustomerChange("") }) { Text("✕") }
                    }
                })
            OutlinedTextField(deviceCode, onDeviceChange, label = { Text("Código del dispositivo") },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                trailingIcon = { if (deviceCode.isNotEmpty()) TextButton(onClick = { onDeviceChange("") }) { Text("✕") } })
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Licencia perpetua", fontWeight = FontWeight.Medium)
                    Text("Sin fecha de vencimiento", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = perpetual, onCheckedChange = onPerpetualChange)
            }
            if (!perpetual) {
                OutlinedTextField(durationText, onDurationChange, label = { Text("Duración en días") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true)
            }
            if (deviceCode.isNotBlank()) {
                if (!historyLoaded) Text("Consultando historial...")
                if (historyLoaded && pendingDuplicate) Text(
                    "Ya hay una licencia pendiente para esta aplicación y dispositivo. Puedes continuar, pero revisa antes de generar otra.",
                    color = MaterialTheme.colorScheme.tertiary
                )
                if (renewal != null) {
                    Text(if (baseConfirmed) "Licencia base confirmada" else "Confirma la licencia que tiene instalada el cliente",
                        fontWeight = FontWeight.Bold)
                    TextButton(onClick = chooseBase, enabled = !busy) {
                        Text(if (baseConfirmed) "Cambiar licencia base" else "Seleccionar licencia base")
                    }
                    if (baseConflict) {
                        Text("Hay otra emisión con mayor vigencia. Si fue un error y no se entregó, anúlala en Historial antes de firmar.",
                            color = MaterialTheme.colorScheme.error)
                        TextButton(reviewHistory) { Text("Revisar historial") }
                    }
                    if (renewal.isPerpetual) Text("Licencia base permanente")
                }
            }
            if (!perpetual && generatedLicense == null && deviceCode.isNotBlank()) {
                val until = renewal?.expiresAt
                val extra = durationText.toLongOrNull() ?: 0L
                if (renewal != null && until != null && until > now) {
                    val left = (until - now + 86399L) / 86400L
                    Text("Renovación · ${renewal.customerName} · vence el ${formatDate(until)}",
                        fontWeight = FontWeight.Medium)
                    Text("$left días pendientes + $extra nuevos = ${left + extra} días · hasta ${formatDate(until + extra * 86400L)}",
                        color = MaterialTheme.colorScheme.primary)
                } else if (renewal?.isPerpetual != true) {
                    Text("Sin plazo temporal vigente en este historial. Si estás renovando, revisa la aplicación y el código antes de firmar.",
                        style = MaterialTheme.typography.bodySmall)
                }
            }
            Button(onClick = onGenerate, enabled = !busy && waitSeconds == 0 && historyLoaded && !baseConflict &&
                (renewal == null || baseConfirmed) && (renewal?.isPerpetual != true || perpetual),
                modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Verified, contentDescription = null)
                Text(when {
                    busy -> " Procesando..."
                    waitSeconds > 0 -> " Espera $waitSeconds s"
                    else -> " Firmar y generar archivo .lic"
                })
            }
            generatedLicense?.let { license ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Licencia generada", fontWeight = FontWeight.Bold)
                        Text("ID: ${license.licenseId}", style = MaterialTheme.typography.bodySmall)
                        Text(if (license.isPerpetual) "Perpetua" else "Vence: ${formatDate(license.expiresAt)} · ${((license.expiresAt ?: now) - now + 86399L).coerceAtLeast(0L) / 86400L} días restantes")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onShare(license) }) { Text("Compartir .lic") }
                            TextButton(onClick = { onCopy(license) }) { Text("Copiar") }
                        }
                        if (showImportPrompt && license.importedAt == null) {
                            Text("¿La licencia fue importada por ${license.customerName}?")
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = onKeepPending) { Text("NO") }
                                Button(onClick = { onConfirmImported(license.licenseId) }) { Text("SÍ") }
                            }
                        } else {
                            Text(if (license.importedAt == null) "Estado: Pendiente de importación"
                                else "Importación confirmada el ${formatDate(license.importedAt)}",
                                style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun CreateAppDialog(onDismiss: () -> Unit, onCreate: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var packageId by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar aplicación") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Se creará una clave de firma exclusiva para esta aplicación.")
                OutlinedTextField(name, { name = it; error = null },
                    label = { Text("Nombre (ej. Peter Services)") }, singleLine = true)
                OutlinedTextField(packageId, { packageId = it; error = null },
                    label = { Text("Package ID (ej. com.empresa.app)") }, singleLine = true)
                if (error != null) Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
                Text(
                    "Después de registrar tus aplicaciones, crea un respaldo completo cifrado y guárdalo fuera del teléfono. Incluye la autoridad raíz, que no debe regenerarse al reinstalar LManager.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                when {
                    name.isBlank() -> error = "Escribe el nombre de la aplicación."
                    !PACKAGE_ID.matches(packageId.trim()) -> error = "El Package ID no tiene un formato válido."
                    else -> onCreate(name, packageId)
                }
            }) { Text("Crear") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun BackupPasswordDialog(
    request: BackupDialogRequest,
    password: String,
    confirmation: String,
    onPasswordChange: (String) -> Unit,
    onConfirmationChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val isCreate = request.action == IdentityBackupAction.CREATE ||
        request.action == IdentityBackupAction.FULL_CREATE
    val title = when (request.action) {
        IdentityBackupAction.CREATE -> "Crear respaldo cifrado"
        IdentityBackupAction.VERIFY -> "Verificar respaldo"
        IdentityBackupAction.RESTORE -> "Restaurar identidad"
        IdentityBackupAction.FULL_CREATE -> "Crear respaldo completo"
    }
    val canContinue = password.length >= IdentityBackupManager.MIN_PASSWORD_LENGTH &&
        (!isCreate || password == confirmation)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    when (request.action) {
                        IdentityBackupAction.CREATE ->
                            "Crea una contraseña independiente de al menos 12 caracteres. La necesitarás para verificar o restaurar este archivo."
                        IdentityBackupAction.VERIFY ->
                            "Introduce la contraseña usada al crear el archivo .lmbak. Se comprobarán su integridad, la pareja de claves y la aplicación a la que pertenece."
                        IdentityBackupAction.RESTORE ->
                            "LManager reconocerá si el archivo es un respaldo individual o completo. Si es completo, recuperará las aplicaciones, sus identidades y los clientes e historial incluidos; si es individual, recuperará solo ese perfil."
                        IdentityBackupAction.FULL_CREATE ->
                            "Se incluirán todas las aplicaciones, sus identidades, la raíz, los clientes y el historial con sus vínculos, papelera, anulaciones y recordatorios en un solo archivo cifrado. Este respaldo es el que debes conservar para reinstalar LManager sin perder la confianza de tus aplicaciones cliente. Usa una contraseña independiente de al menos 12 caracteres."
                    }
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    label = { Text("Contraseña del respaldo") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isCreate) {
                    OutlinedTextField(
                        value = confirmation,
                        onValueChange = onConfirmationChange,
                        label = { Text("Repetir contraseña") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (isCreate) {
                    Text(
                        "LManager no puede recuperar esta contraseña. Guarda el archivo y la contraseña en lugares seguros y separados.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirm, enabled = canContinue) {
                Text(
                    when (request.action) {
                        IdentityBackupAction.CREATE -> "Crear y compartir"
                        IdentityBackupAction.VERIFY -> "Verificar"
                        IdentityBackupAction.RESTORE -> "Restaurar"
                        IdentityBackupAction.FULL_CREATE -> "Crear y compartir"
                    }
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

private fun readIdentityBackup(context: Context, uri: Uri): ByteArray {
    val input = context.contentResolver.openInputStream(uri)
        ?: throw IllegalArgumentException("No se pudo abrir el archivo seleccionado.")
    val output = ByteArrayOutputStream()
    input.use { stream ->
        val buffer = ByteArray(8_192)
        var total = 0
        while (true) {
            val count = stream.read(buffer)
            if (count < 0) break
            total += count
            require(total <= 10_485_760) { "El respaldo supera el tamaño máximo permitido de 10 MB." }
            output.write(buffer, 0, count)
        }
    }
    return output.toByteArray()
}

private fun shareIdentityBackup(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/octet-stream"
        putExtra(Intent.EXTRA_SUBJECT, "Respaldo de identidad LManager")
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newUri(context.contentResolver, "Respaldo LManager", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Guardar respaldo .lmbak"))
}

@Composable
private fun EmptyState(title: String, body: String) {
    Card(Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(body, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun copyText(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "Copiado al portapapeles", Toast.LENGTH_SHORT).show()
}

private fun shareText(context: Context, title: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, title))
}

private fun shareLicenseFile(context: Context, license: IssuedLicenseEntity) {
    runCatching {
        val directory = File(context.cacheDir, "licenses").apply { mkdirs() }
        val file = File(directory, "LManager-${license.licenseId}.lic")
        file.writeText(license.licenseJson, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Compartir licencia"))
    }.onFailure {
        Toast.makeText(context, it.message ?: "No se pudo compartir el archivo.", Toast.LENGTH_LONG).show()
    }
}

internal fun formatDate(epochSeconds: Long?): String {
    if (epochSeconds == null) return "Sin vencimiento"
    return SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(epochSeconds * 1000L))
}

private val PACKAGE_ID = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$")
