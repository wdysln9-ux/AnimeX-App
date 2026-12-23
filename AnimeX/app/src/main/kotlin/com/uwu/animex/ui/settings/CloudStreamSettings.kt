package com.uwu.animex.ui.settings

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.uwu.animex.cloudstream.CloudStreamPlugin
import com.uwu.animex.cloudstream.CloudStreamRepository
import com.uwu.animex.cloudstream.CloudStreamRepositoryManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private object CloudStreamSettingsStore {
    private const val FILE = "cloudstream_settings"
    private const val KEY_AUTO_RESOLVE = "auto_resolve"

    fun autoResolve(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_RESOLVE, true)

    fun setAutoResolve(context: Context, enabled: Boolean) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_RESOLVE, enabled)
            .apply()
    }
}

@Composable
internal fun CloudStreamGroup() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val manager = remember(context) { CloudStreamRepositoryManager(context) }
    var autoResolve by remember {
        mutableStateOf(CloudStreamSettingsStore.autoResolve(context))
    }
    var showRepositories by rememberSaveable { mutableStateOf(false) }
    var repositoryUrls by remember { mutableStateOf(manager.repositoryUrls()) }
    var repositories by remember { mutableStateOf<List<CloudStreamRepository>>(emptyList()) }
    var installedIds by remember { mutableStateOf(manager.installedIds()) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }

    fun refreshRepositories() {
        scope.launch {
            busy = true
            val result = runCatching { withContext(Dispatchers.IO) { manager.allRepositories() } }
            repositories = result.getOrDefault(emptyList())
            repositoryUrls = manager.repositoryUrls()
            installedIds = manager.installedIds()
            status = result.exceptionOrNull()?.message
            busy = false
        }
    }

    SettingGroup(
        icon = Icons.Outlined.Cloud,
        title = "CloudStream",
        initiallyExpanded = false,
    ) {
        SwitchItem(
            icon = Icons.Outlined.Extension,
            title = "Auto Resolve",
            subtitle = "Cocokkan anime dan episode dari provider di latar belakang",
            shape = itemShape(0, 2),
            checked = autoResolve,
            enabled = true,
            onChange = {
                autoResolve = it
                CloudStreamSettingsStore.setAutoResolve(context, it)
            },
        )
        PrefItem(
            icon = Icons.Outlined.Cloud,
            title = "Repository & ekstensi",
            subtitle = "${repositoryUrls.size} repository · ${installedIds.size} ekstensi terpasang",
            shape = itemShape(1, 2),
            container = itemContainer(),
            content = MaterialTheme.colorScheme.onSurface,
            badge = MaterialTheme.colorScheme.primary,
            badgeTint = MaterialTheme.colorScheme.onPrimary,
            onClick = {
                showRepositories = true
                refreshRepositories()
            },
        )
    }

    if (showRepositories) {
        var newRepository by rememberSaveable { mutableStateOf("") }
        var error by rememberSaveable { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { if (!busy) showRepositories = false },
            title = { Text("CloudStream extensions") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        "Tambahkan repository CloudStream untuk mencari dan memasang provider .cs3.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = newRepository,
                        onValueChange = {
                            newRepository = it
                            error = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("URL repo.json") },
                        placeholder = { Text("https://…/repo.json") },
                        isError = error != null,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            enabled = !busy && newRepository.isNotBlank(),
                            onClick = {
                                val value = newRepository.trim()
                                scope.launch {
                                    busy = true
                                    error = null
                                    val result = runCatching {
                                        withContext(Dispatchers.IO) { manager.addRepository(value) }
                                    }
                                    if (result.isSuccess) {
                                        newRepository = ""
                                        refreshRepositories()
                                    } else {
                                        error = result.exceptionOrNull()?.message ?: "Gagal membaca repository."
                                    }
                                    busy = false
                                }
                            },
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null)
                            Text("Tambah")
                        }
                        if (busy) CircularProgressIndicator(modifier = Modifier.padding(8.dp))
                    }
                    error?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    status?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    repositoryUrls.forEach { url ->
                        val repository = repositories.firstOrNull { it.url == url }
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(repository?.name ?: url, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        repository?.let { "${it.plugins.size} ekstensi tersedia" } ?: url,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(
                                    enabled = !busy,
                                    onClick = {
                                        manager.removeRepository(url)
                                        repositoryUrls = manager.repositoryUrls()
                                        repositories = repositories.filterNot { it.url == url }
                                    },
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus repository")
                                }
                            }
                            repository?.plugins?.forEach { plugin ->
                                PluginRow(
                                    plugin = plugin,
                                    installed = plugin.installId in installedIds,
                                    enabled = !busy,
                                    onInstall = {
                                        scope.launch {
                                            busy = true
                                            status = null
                                            val result = runCatching {
                                                withContext(Dispatchers.IO) { manager.install(plugin) }
                                            }
                                            installedIds = manager.installedIds()
                                            status = result.fold(
                                                { "Berhasil memasang ${plugin.name}." },
                                                { it.message ?: "Gagal memasang ${plugin.name}." },
                                            )
                                            busy = false
                                        }
                                    },
                                    onUninstall = {
                                        manager.uninstall(plugin)
                                        installedIds = manager.installedIds()
                                        status = "${plugin.name} dihapus."
                                    },
                                )
                            }
                        }
                    }
                    if (repositoryUrls.isEmpty()) {
                        Text("Belum ada repository. Tambahkan URL repo.json untuk mulai.")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { if (!busy) showRepositories = false }) { Text("Selesai") }
            },
        )
    }
}

@Composable
private fun PluginRow(
    plugin: CloudStreamPlugin,
    installed: Boolean,
    enabled: Boolean,
    onInstall: () -> Unit,
    onUninstall: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(plugin.name, style = MaterialTheme.typography.bodyMedium)
            Text(
                listOfNotNull(plugin.language, plugin.types.joinToString().takeIf { it.isNotBlank() }).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(
            enabled = enabled,
            onClick = if (installed) onUninstall else onInstall,
        ) {
            Text(if (installed) "Hapus" else "Pasang")
        }
    }
}
