package com.whale.net

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

data class LocalProfile(val id: String, val name: String, val provider: String)

private object AppPreferences {
    private const val FILE = "whale_net_preferences"
    private const val LANGUAGE = "language"
    private const val PROFILES = "profiles"

    fun language(context: Context): String = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        .getString(LANGUAGE, "en") ?: "en"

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
    val code = AppPreferences.language(base)
    val locale = Locale.forLanguageTag(code)
    Locale.setDefault(locale)
    val config = Configuration(base.resources.configuration)
    config.setLocale(locale)
    config.setLayoutDirection(locale)
    return base.createConfigurationContext(config)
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
    var profiles by remember { mutableStateOf(AppPreferences.profiles(context)) }
    var showAddDialog by remember { mutableStateOf(false) }
    var languageMenu by remember { mutableStateOf(false) }
    var selectedProfileId by remember { mutableStateOf<String?>(profiles.firstOrNull()?.id) }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.app_name)) },
            actions = {
                TextButton(onClick = { languageMenu = true }) { Text(stringResource(R.string.language)) }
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
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.connection_status), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.not_connected), style = MaterialTheme.typography.headlineSmall)
                        Text(stringResource(R.string.engine_pending), style = MaterialTheme.typography.bodyMedium)
                        Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.connect_unavailable))
                        }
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
                Text(stringResource(R.string.privacy_note), style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp, bottom = 24.dp))
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var provider by remember { mutableStateOf("") }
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
