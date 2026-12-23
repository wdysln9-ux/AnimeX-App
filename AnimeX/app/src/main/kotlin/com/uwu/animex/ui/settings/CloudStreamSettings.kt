package com.uwu.animex.ui.settings

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private object CloudStreamSettingsStore {
    private const val FILE = "cloudstream_settings"
    private const val KEY_REPOSITORIES = "repositories"
    private const val KEY_AUTO_RESOLVE = "auto_resolve"

    fun repositories(context: Context): List<String> =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getStringSet(KEY_REPOSITORIES, emptySet())
            .orEmpty()
            .toList()
            .sorted()

    fun setRepositories(context: Context, values: List<String>) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_REPOSITORIES, values.toSet())
            .apply()
    }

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
    var repositories by remember {
        mutableStateOf(CloudStreamSettingsStore.repositories(context))
    }
    var autoResolve by remember {
        mutableStateOf(CloudStreamSettingsStore.autoResolve(context))
    }
    var showRepositories by rememberSaveable { mutableStateOf(false) }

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
            title = "Repository ekstensi",
            subtitle = if (repositories.isEmpty()) "Belum ada repository" else "${repositories.size} repository ditambahkan",
            shape = itemShape(1, 2),
            container = itemContainer(),
            content = MaterialTheme.colorScheme.onSurface,
            badge = MaterialTheme.colorScheme.primary,
            badgeTint = MaterialTheme.colorScheme.onPrimary,
            onClick = { showRepositories = true },
        )
    }

    if (showRepositories) {
        var newRepository by rememberSaveable { mutableStateOf("") }
        var error by rememberSaveable { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showRepositories = false },
            title = { Text("Repository CloudStream") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        "Tambahkan alamat repository CloudStream untuk sumber ekstensi.",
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
                        label = { Text("URL repository") },
                        placeholder = { Text("https://…") },
                        isError = error != null,
                    )
                    error?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    if (repositories.isNotEmpty()) {
                        Text("Repository tersimpan", style = MaterialTheme.typography.titleSmall)
                        repositories.forEach { repository ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    repository,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                IconButton(
                                    onClick = {
                                        repositories = repositories - repository
                                        CloudStreamSettingsStore.setRepositories(context, repositories)
                                    },
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Hapus repository")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val value = newRepository.trim()
                        if (!value.startsWith("https://") && !value.startsWith("http://")) {
                            error = "Masukkan URL repository yang valid."
                        } else if (value in repositories) {
                            error = "Repository tersebut sudah ditambahkan."
                        } else {
                            repositories = (repositories + value).sorted()
                            CloudStreamSettingsStore.setRepositories(context, repositories)
                            newRepository = ""
                            error = null
                        }
                    },
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Text("Tambah")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRepositories = false }) {
                    Text("Selesai")
                }
            },
        )
    }
}
