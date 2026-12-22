package com.whale.net

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.net.VpnService
import android.net.Uri
import android.os.Bundle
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
import com.whale.net.platform.ProviderCatalog
import com.whale.net.platform.wireguard.WireGuardProviderAdapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.UUID

data class LocalProfile(val id: String, val name: String, val provider: String)

private object AppPreferences {
    private const val FILE = "whale_net_preferences"
    private const val LANGUAGE = "language"
    private const val PROFILES = "profiles"

    fun language(context: Context): String =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(LANGUAGE, "en") ?: "en"

    fun saveLanguage(context: Context, language: String) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(LANGUAGE, language).apply()
    }

    fun profiles(context: Context): List<LocalProfile> {
        val raw = context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(PROFILES, "[]") ?: "[]"
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                LocalProfile(item.optString("id"), item.optString("name"), item.optString("provider"))
            }
        }.getOrDefault(emptyList())
    }

    fun saveProfiles(context: Context, profiles: List<LocalProfile>) {
        val array = JSONArray()
        profiles.forEach { profile ->
            array.put(JSONObject().put("id", profile.id).put("name", profile.name).put("provider", profile.provider))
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

/** Reads a user-selected document with a strict size limit. The bytes are never persisted. */
private fun readConfiguration(context: Context, uri: Uri): String {
    val output = ByteArrayOutputStream()
    val input = requireNotNull(context.contentResolver.openInputStream(uri)) { "Unable to open selected document" }
    input.use { stream ->
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val count = stream.read(buffer)
            if (count < 0) break
            total += count
            require(total <= MAX_CONFIG_BYTES) { "Configuration file is too large" }
            output.write(buffer, 0, count)
        }
    }
    return output.toByteArray().toString(Charsets.UTF_8)
}

private const val MAX_CONFIG_BYTES = 1024 * 1024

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
    var showAddDialog by remember { mutableStateOf(false) }
    var languageMenu by remember { mutableStateOf(false) }
    var selectedProfileId by remember { mutableStateOf<String?>(profiles.firstOrNull()?.id) }
    var configText by remember { mutableStateOf<String?>(null) }
    var configLoaded by remember { mutableStateOf(false) }
    var connected by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    val wireGuard = remember(context) {
        runCatching {
            ProviderCatalog.get(context).find(WireGuardProviderAdapter.PROVIDER_ID) as? WireGuardProviderAdapter
        }.getOrNull()
    }

    val connectAfterConsent: () -> Unit = {
        val selectedConfig = configText
        if (selectedConfig.isNullOrBlank()) {
            message = context.getString(R.string.import_config_first)
        } else if (wireGuard == null) {
            message = context.getString(R.string.engine_unavailable)
        } else if (!busy) {
            busy = true
            message = null
            scope.launch {
                val result = runCatching { withContext(Dispatchers.IO) { wireGuard.connect(selectedConfig) } }
                result.onSuccess { isUp ->
                    connected = isUp
                    message = context.getString(if (isUp) R.string.connection_established else R.string.connection_failed)
                }.onFailure {
                    // Do not surface exception text: parser/backend messages may contain configuration details.
                    connected = false
                    message = context.getString(R.string.connection_failed)
                }
                busy = false
            }
        }
    }

    val vpnConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            connectAfterConsent()
        } else {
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
                        val text = readConfiguration(context, uri)
                        requireNotNull(wireGuard) { "WireGuard engine unavailable" }.validateConfiguration(text)
                        text
                    }
                }
                result.onSuccess { text ->
                    configText = text
                    configLoaded = true
                    connected = false
                    message = context.getString(R.string.config_loaded)
                }.onFailure {
                    configText = null
                    configLoaded = false
                    message = context.getString(R.string.invalid_config)
                }
                busy = false
            }
        }
    }

    LaunchedEffect(wireGuard) {
        val adapter = wireGuard ?: return@LaunchedEffect
        connected = runCatching { withContext(Dispatchers.IO) { adapter.isConnected() } }.getOrDefault(false)
    }

    val selectedProfile = profiles.firstOrNull { it.id == selectedProfileId }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.app_name)) },
            actions = {
                TextButton(
                    enabled = !connected && !busy,
                    onClick = { languageMenu = true }
                ) { Text(stringResource(R.string.language)) }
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
                            stringResource(if (connected) R.string.connected else R.string.not_connected),
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(stringResource(R.string.wireguard_engine_ready), style = MaterialTheme.typography.bodyMedium)
                        if (configLoaded) Text(stringResource(R.string.config_loaded), style = MaterialTheme.typography.bodySmall)
                        Button(
                            enabled = !busy && (connected || configText != null),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                if (connected) {
                                    val adapter = wireGuard
                                    if (adapter == null) {
                                        message = context.getString(R.string.engine_unavailable)
                                    } else {
                                        busy = true
                                        message = null
                                        scope.launch {
                                            val result = runCatching { withContext(Dispatchers.IO) { adapter.disconnect() } }
                                            result.onSuccess { isDown ->
                                                connected = !isDown
                                                message = context.getString(if (isDown) R.string.disconnected else R.string.connection_failed)
                                            }.onFailure {
                                                message = context.getString(R.string.connection_failed)
                                            }
                                            busy = false
                                        }
                                    }
                                } else {
                                    val consentIntent = VpnService.prepare(context)
                                    if (consentIntent == null) connectAfterConsent()
                                    else vpnConsentLauncher.launch(consentIntent)
                                }
                            }
                        ) {
                            Text(
                                stringResource(
                                    when {
                                        busy -> R.string.please_wait
                                        connected -> R.string.disconnect
                                        else -> R.string.connect
                                    }
                                )
                            )
                        }
                        OutlinedButton(
                            enabled = !busy && !connected,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { documentLauncher.launch(arrayOf("text/plain", "application/octet-stream", "*/*")) }
                        ) { Text(stringResource(R.string.import_wireguard_config)) }
                        if (configLoaded && !connected) {
                            TextButton(
                                enabled = !busy,
                                onClick = {
                                    configText = null
                                    configLoaded = false
                                    message = context.getString(R.string.config_cleared)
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
                    OutlinedButton(onClick = { showAddDialog = true }) { Text(stringResource(R.string.add_profile)) }
                }
            }
            if (profiles.isEmpty()) {
                item { Text(stringResource(R.string.no_profiles), modifier = Modifier.padding(vertical = 12.dp)) }
            }
            items(profiles, key = { it.id }) { profile ->
                Card(
                    onClick = { selectedProfileId = profile.id },
                    colors = CardDefaults.cardColors(
                        containerColor = if (selectedProfileId == profile.id) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(profile.name, style = MaterialTheme.typography.titleMedium)
                            Text(profile.provider, style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = {
                            profiles = profiles.filterNot { it.id == profile.id }
                            AppPreferences.saveProfiles(context, profiles)
                            if (selectedProfileId == profile.id) selectedProfileId = profiles.firstOrNull()?.id
                        }) { Text(stringResource(R.string.delete)) }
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
        var provider by remember { mutableStateOf("WireGuard") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(stringResource(R.string.add_profile)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.profile_name)) }, singleLine = true)
                    OutlinedTextField(value = provider, onValueChange = { provider = it }, label = { Text(stringResource(R.string.provider_label)) }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(enabled = name.isNotBlank() && provider.isNotBlank(), onClick = {
                    val profile = LocalProfile(UUID.randomUUID().toString(), name.trim(), provider.trim())
                    profiles = profiles + profile
                    AppPreferences.saveProfiles(context, profiles)
                    selectedProfileId = profile.id
                    showAddDialog = false
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }
}
