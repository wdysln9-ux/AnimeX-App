@file:OptIn(ExperimentalMaterial3Api::class)

package com.uwu.animex.ui.character

import android.widget.TextView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.uwu.animex.data.api.AnimeCharacter
import com.uwu.animex.data.api.CharacterDetail
import com.uwu.animex.data.api.Translator
import com.uwu.animex.ui.common.containerContentPadding
import com.uwu.animex.ui.common.isContainerFlattened
import com.uwu.animex.ui.viewmodel.CharacterDetailUi
import io.noties.markwon.Markwon
import io.noties.markwon.ext.strikethrough.StrikethroughPlugin
import io.noties.markwon.ext.tables.TablePlugin
import io.noties.markwon.ext.tasklist.TaskListPlugin

@Composable
fun CharacterDetailSheet(
    character: AnimeCharacter,
    ui: CharacterDetailUi,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val flattenedInfo = isContainerFlattened("character_info")
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = if (flattenedInfo) RectangleShape else RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        containerColor = if (flattenedInfo) androidx.compose.ui.graphics.Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        when {
            ui.loading && ui.detail == null -> {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(12.dp))
                    Text("Memuat detail karakter…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            ui.detail != null -> CharacterDetailContent(character, ui.detail)
            else -> {
                Column(Modifier.fillMaxWidth().padding(24.dp)) {
                    Text("Detail karakter tidak dapat dimuat.", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(onClick = onDismiss) { Text("Tutup") }
                }
            }
        }
    }
}

@Composable
private fun CharacterDetailContent(
    character: AnimeCharacter,
    detail: CharacterDetail,
) {
    val context = LocalContext.current
    val markwon = remember(context) {
        Markwon.builder(context)
            .usePlugin(TablePlugin.create(context))
            .usePlugin(TaskListPlugin.create(context))
            .usePlugin(StrikethroughPlugin.create())
            .build()
    }
    var translated by remember(detail.id, detail.description) { mutableStateOf<String?>(null) }
    var showOriginal by remember(detail.id) { mutableStateOf(false) }
    LaunchedEffect(detail.id, detail.description) {
        translated = detail.description?.let { Translator.toIndonesian(it) }
    }
    val body = if (showOriginal) detail.description else translated ?: detail.description
    val bodyColor = MaterialTheme.colorScheme.onSurface.toArgb()
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).containerContentPadding("character_info", 20.dp, 0.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = ImageRequest.Builder(context).data(detail.image ?: character.character.image).build(),
                contentDescription = detail.romajiName,
                modifier = Modifier.size(width = 112.dp, height = 152.dp),
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(detail.romajiName, style = MaterialTheme.typography.titleLarge)
                detail.nativeName?.let {
                    Text(it, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                detail.aliases.takeIf { it.isNotEmpty() }?.let {
                    Text("Alias: " + it.joinToString(", "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            detail.gender?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary) }
            detail.age?.let { Text("Usia: $it", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary) }
            detail.birthday?.let { Text("Ulang tahun: $it", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary) }
        }
        character.voiceActor?.let { va ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(model = va.image, contentDescription = va.name, modifier = Modifier.size(42.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Pengisi suara", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(va.name, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        Text("Biografi", style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { showOriginal = false }, enabled = showOriginal) { Text("Indonesia") }
            OutlinedButton(onClick = { showOriginal = true }, enabled = !showOriginal) { Text("Asli") }
            if (translated == null && !detail.description.isNullOrBlank()) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
            }
        }
        if (body.isNullOrBlank()) {
            Text("Belum ada biografi untuk karakter ini.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            AndroidView(
                modifier = Modifier.fillMaxWidth().padding(bottom = 28.dp),
                factory = { TextView(it).apply { textSize = 14f; setTextColor(bodyColor); setLineSpacing(0f, 1.18f) } },
                update = { view ->
                    view.setTextColor(bodyColor)
                    markwon.setMarkdown(view, body)
                },
            )
        }
    }
}
