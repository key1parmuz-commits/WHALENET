package com.whale.net

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.database.Cursor
import android.net.Uri
import android.net.VpnService
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.whale.net.core.model.ConnectionCoordinator
import com.whale.net.core.model.ConnectionState
import com.whale.net.platform.ProviderCatalog
import com.whale.net.platform.wireguard.WireGuardProviderAdapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.UUID

private const val PROVIDER_ID = "wireguard"
private const val MAX_CONFIG_BYTES = 1024 * 1024

private data class LocalProfile(
    val id: String,
    val name: String,
    val providerId: String,
    val configUri: String?
)

private object AppPreferences {
    private const val FILE = "whale_net_preferences"
    private const val LANGUAGE = "language"
    private const val PROFILES = "profiles"
    private const val SELECTED_PROFILE = "selected_profile"

    fun language(context: Context): String =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(LANGUAGE, "en") ?: "en"

    fun saveLanguage(context: Context, language: String) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(LANGUAGE, language).apply()
    }

    fun selectedProfile(context: Context): String? =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(SELECTED_PROFILE, null)

    fun saveSelectedProfile(context: Context, id: String?) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(SELECTED_PROFILE, id).apply()
    }

    fun profiles(context: Context): List<LocalProfile> {
        val raw = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(PROFILES, "[]") ?: "[]"
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                LocalProfile(
                    id = item.optString("id"),
                    name = item.optString("name"),
                    providerId = item.optString("providerId", PROVIDER_ID),
                    configUri = item.optString("configUri").takeIf { it.isNotBlank() && it != "null" }
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveProfiles(context: Context, profiles: List<LocalProfile>) {
        val array = JSONArray()
        profiles.forEach { profile ->
            array.put(
                JSONObject()
                    .put("id", profile.id)
                    .put("name", profile.name)
                    .put("providerId", profile.providerId)
                    .put("configUri", profile.configUri ?: JSONObject.NULL)
            )
        }
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(PROFILES, array.toString()).apply()
    }
}

private fun localizedContext(base: Context): Context {
    val locale = Locale.forLanguageTag(AppPreferences.language(base))
    Locale.setDefault(locale)
    val config = Configuration(base.resources.configuration)
    config.setLocale(locale)
    config.setLayoutDirection(locale)
    return base.createConfigurationContext(config)
}

private fun readConfiguration(context: Context, uri: Uri): String {
    val output = ByteArrayOutputStream()
    val input = requireNotNull(context.contentResolver.openInputStream(uri))
    input.use { stream ->
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val count = stream.read(buffer)
            if (count < 0) break
            total += count
            require(total <= MAX_CONFIG_BYTES) { "Configuration file exceeds the allowed size" }
            output.write(buffer, 0, count)
        }
    }
    return String(output.toByteArray(), Charsets.UTF_8)
}

private fun documentName(context: Context, uri: Uri): String {
    var name: String? = null
    var cursor: Cursor? = null
    try {
        cursor = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        if (cursor?.moveToFirst() == true) {
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0) name = cursor.getString(index)
        }
    } finally {
        cursor?.close()
    }
    return name?.substringBeforeLast('.', name)?.takeIf { it.isNotBlank() } ?: "WireGuard profile"
}

private fun releaseReadPermission(context: Context, uriText: String?) {
    if (uriText.isNullOrBlank()) return
    runCatching {
        context.contentResolver.releasePersistableUriPermission(
            Uri.parse(uriText),
            Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
    }
}

private fun releasePermissionIfUnused(context: Context, uriText: String?, remaining: List<LocalProfile>) {
    if (uriText != null && remaining.none { it.configUri == uriText }) {
        releaseReadPermission(context, uriText)
    }
}

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(localizedContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { WhaleNetApp(onLanguageChanged = { recreate() }) } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WhaleNetApp(onLanguageChanged: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var profiles by remember { mutableStateOf(AppPreferences.profiles(context)) }
    var selectedProfileId by remember {
        mutableStateOf(AppPreferences.selectedProfile(context) ?: profiles.firstOrNull()?.id)
    }
    var showAddDialog by remember { mutableStateOf(false) }
    var languageMenu by remember { mutableStateOf(false) }
    val coordinator = remember { ConnectionCoordinator() }
    var connectionState by remember { mutableStateOf(ConnectionState.DISCONNECTED) }
    val connected = connectionState == ConnectionState.CONNECTED
    val transitionInProgress = connectionState == ConnectionState.PREPARING ||
        connectionState == ConnectionState.CONNECTING || connectionState == ConnectionState.DISCONNECTING
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    val wireGuard = remember(context) {
        runCatching {
            ProviderCatalog.get(context).find(WireGuardProviderAdapter.PROVIDER_ID) as? WireGuardProviderAdapter
        }.getOrNull()
    }
    val selectedProfile = profiles.firstOrNull { it.id == selectedProfileId }
    val hasConfiguration = selectedProfile?.providerId == PROVIDER_ID && selectedProfile.configUri != null

    fun updateProfiles(next: List<LocalProfile>, selectedId: String?) {
        profiles = next
        selectedProfileId = selectedId
        AppPreferences.saveProfiles(context, next)
        AppPreferences.saveSelectedProfile(context, selectedId)
    }

    val connectAfterConsent: () -> Unit = {
        val uriText = selectedProfile?.configUri
        val adapter = wireGuard
        if (uriText.isNullOrBlank()) {
            if (coordinator.state == ConnectionState.PREPARING) {
                coordinator.markError()
                connectionState = coordinator.state
            }
            message = context.getString(R.string.import_config_first)
        } else if (adapter == null) {
            if (coordinator.state == ConnectionState.PREPARING) {
                coordinator.markError()
                connectionState = coordinator.state
            }
            message = context.getString(R.string.engine_unavailable)
        } else if (!busy) {
            if (coordinator.state == ConnectionState.PREPARING) {
                coordinator.beginConnecting()
                connectionState = coordinator.state
            }
            busy = true
            message = null
            scope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        val config = readConfiguration(context, Uri.parse(uriText))
                        adapter.validateConfiguration(config)
                        adapter.connect(config)
                    }
                }
                result.onSuccess { isUp ->
                    if (isUp) coordinator.markConnected() else coordinator.markError()
                    connectionState = coordinator.state
                    message = context.getString(if (isUp) R.string.connection_established else R.string.connection_failed)
                }.onFailure {
                    coordinator.markError()
                    connectionState = coordinator.state
                    message = context.getString(R.string.connection_failed)
                }
                busy = false
            }
        }
    }

    val vpnConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) connectAfterConsent()
        else {
            coordinator.markError()
            connectionState = coordinator.state
            message = context.getString(R.string.vpn_permission_denied)
        }
    }

    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            busy = true
            message = null
            scope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                        val config = readConfiguration(context, uri)
                        requireNotNull(wireGuard).validateConfiguration(config)
                        documentName(context, uri)
                    }
                }
                result.onSuccess { name ->
                    val oldProfile = profiles.firstOrNull { it.id == selectedProfileId && it.providerId == PROVIDER_ID }
                    val oldUri = oldProfile?.configUri
                    val next = if (oldProfile != null) {
                        profiles.map { if (it.id == oldProfile.id) it.copy(configUri = uri.toString()) else it }
                    } else {
                        val created = LocalProfile(UUID.randomUUID().toString(), name, PROVIDER_ID, uri.toString())
                        profiles + created
                    }
                    val newSelectedId = oldProfile?.id ?: next.last().id
                    updateProfiles(next, newSelectedId)
                    if (oldUri != uri.toString()) releasePermissionIfUnused(context, oldUri, next)
                    message = context.getString(R.string.config_loaded)
                }.onFailure {
                    releaseReadPermission(context, uri.toString())
                    message = context.getString(R.string.invalid_config)
                }
                busy = false
            }
        }
    }

    LaunchedEffect(wireGuard) {
        val adapter = wireGuard ?: return@LaunchedEffect
        while (true) {
            val backendIsUp = runCatching {
                withContext(Dispatchers.IO) { adapter.isConnected() }
            }.getOrDefault(false)
            if (backendIsUp && coordinator.state != ConnectionState.CONNECTED) {
                when (coordinator.state) {
                    ConnectionState.DISCONNECTED, ConnectionState.ERROR -> {
                        coordinator.beginPreparation()
                        coordinator.beginConnecting()
                        coordinator.markConnected()
                    }
                    ConnectionState.PREPARING -> {
                        coordinator.beginConnecting()
                        coordinator.markConnected()
                    }
                    ConnectionState.CONNECTING -> coordinator.markConnected()
                    else -> Unit
                }
            } else if (!backendIsUp && coordinator.state == ConnectionState.CONNECTED) {
                coordinator.beginDisconnect()
                coordinator.markDisconnected()
            }
            connectionState = coordinator.state
            delay(1800)
        }
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.app_name)) },
            actions = {
                TextButton(enabled = !connected && !busy && !transitionInProgress, onClick = { languageMenu = true }) {
                    Text(stringResource(R.string.language))
                }
                DropdownMenu(expanded = languageMenu, onDismissRequest = { languageMenu = false }) {
                    listOf("en" to "English", "fa" to "فارسی", "ckb" to "کوردی سۆرانی").forEach { (code, label) ->
                        DropdownMenuItem(text = { Text(label) }, onClick = {
                            languageMenu = false
                            AppPreferences.saveLanguage(context, code)
                            onLanguageChanged()
                        })
                    }
                }
            }
        )
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.connection_status), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(when (connectionState) {
                                ConnectionState.CONNECTED -> R.string.connected
                                ConnectionState.PREPARING, ConnectionState.CONNECTING, ConnectionState.RECONNECTING -> R.string.connecting
                                ConnectionState.DISCONNECTING -> R.string.disconnecting
                                ConnectionState.ERROR -> R.string.connection_error
                                else -> R.string.not_connected
                            }),
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            selectedProfile?.name ?: stringResource(R.string.no_profile_selected),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (hasConfiguration) Text(stringResource(R.string.config_loaded), style = MaterialTheme.typography.bodySmall)
                        Button(
                            enabled = !busy && !transitionInProgress && (connected || hasConfiguration),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                if (connected) {
                                    val adapter = wireGuard
                                    if (adapter == null) {
                                        message = context.getString(R.string.engine_unavailable)
                                    } else {
                                        if (coordinator.state == ConnectionState.CONNECTED) coordinator.beginDisconnect()
                                        connectionState = coordinator.state
                                        busy = true
                                        message = null
                                        scope.launch {
                                            val result = runCatching {
                                                withContext(Dispatchers.IO) { adapter.disconnect() }
                                            }
                                            result.onSuccess { isDown ->
                                                if (isDown) coordinator.markDisconnected() else coordinator.markError()
                                                connectionState = coordinator.state
                                                message = context.getString(if (isDown) R.string.disconnected else R.string.connection_failed)
                                            }.onFailure {
                                                coordinator.markError()
                                                connectionState = coordinator.state
                                                message = context.getString(R.string.connection_failed)
                                            }
                                            busy = false
                                        }
                                    }
                                } else {
                                    val consentIntent = VpnService.prepare(context)
                                    coordinator.beginPreparation()
                                    connectionState = coordinator.state
                                    if (consentIntent == null) connectAfterConsent()
                                    else vpnConsentLauncher.launch(consentIntent)
                                }
                            }
                        ) {
                            Text(stringResource(when {
                                busy -> R.string.please_wait
                                connected -> R.string.disconnect
                                else -> R.string.connect
                            }))
                        }
                        OutlinedButton(
                            enabled = !busy && !connected && !transitionInProgress,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { documentLauncher.launch(arrayOf("text/plain", "application/octet-stream", "*/*")) }
                        ) { Text(stringResource(R.string.import_wireguard_config)) }
                        if (hasConfiguration && !connected) {
                            TextButton(
                                enabled = !busy,
                                onClick = {
                                    val current = selectedProfile
                                    if (current != null) {
                                        val next = profiles.map { if (it.id == current.id) it.copy(configUri = null) else it }
                                        updateProfiles(next, current.id)
                                        releasePermissionIfUnused(context, current.configUri, next)
                                        message = context.getString(R.string.config_cleared)
                                    }
                                }
                            ) { Text(stringResource(R.string.clear_config)) }
                        }
                        message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.profiles), style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.weight(1f))
                    OutlinedButton(enabled = !busy && !connected && !transitionInProgress, onClick = { showAddDialog = true }) {
                        Text(stringResource(R.string.add_profile))
                    }
                }
            }
            if (profiles.isEmpty()) {
                item { Text(stringResource(R.string.no_profiles), modifier = Modifier.padding(vertical = 12.dp)) }
            }
            items(profiles, key = { it.id }) { profile ->
                Card(
                    onClick = {
                        if (!connected && !busy && !transitionInProgress) {
                            selectedProfileId = profile.id
                            AppPreferences.saveSelectedProfile(context, profile.id)
                            message = null
                        }
                    },
                    colors = CardDefaults.cardColors(
                        containerColor = if (selectedProfileId == profile.id) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(profile.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(if (profile.configUri == null) R.string.profile_needs_config else R.string.profile_ready),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        TextButton(
                            enabled = !connected && !busy && !transitionInProgress,
                            onClick = {
                                val next = profiles.filterNot { it.id == profile.id }
                                val nextSelected = if (selectedProfileId == profile.id) next.firstOrNull()?.id else selectedProfileId
                                updateProfiles(next, nextSelected)
                                releasePermissionIfUnused(context, profile.configUri, next)
                            }
                        ) { Text(stringResource(R.string.delete)) }
                    }
                }
            }
            item {
                Text(
                    stringResource(R.string.privacy_note),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
                )
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(stringResource(R.string.add_profile)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.profile_name)) },
                        singleLine = true
                    )
                    Text(stringResource(R.string.wireguard_engine_ready), style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(enabled = name.isNotBlank(), onClick = {
                    val profile = LocalProfile(UUID.randomUUID().toString(), name.trim(), PROVIDER_ID, null)
                    val next = profiles + profile
                    updateProfiles(next, profile.id)
                    showAddDialog = false
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}
