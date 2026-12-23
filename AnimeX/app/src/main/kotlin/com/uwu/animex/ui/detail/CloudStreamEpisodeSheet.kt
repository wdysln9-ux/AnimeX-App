@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.uwu.animex.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.uwu.animex.cloudstream.CloudStreamEpisodeBridge
import com.uwu.animex.cloudstream.CloudStreamEpisodeMatch
import com.uwu.animex.cloudstream.CloudStreamPlayableLink
import com.uwu.animex.cloudstream.CloudStreamTitleMatch
import com.uwu.animex.core.network.toUserMessage
import com.uwu.animex.data.api.Api
import com.uwu.animex.data.model.Movie
import kotlinx.coroutines.launch

@Composable
internal fun CloudStreamEpisodeSheet(
    movie: Movie,
    movieId: String,
    onDismiss: () -> Unit,
    onPlay: (episodeId: String, title: String, movieId: String?, epIndex: String?) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var matches by remember(movieId) { mutableStateOf<List<CloudStreamTitleMatch>>(emptyList()) }
    var episodes by remember { mutableStateOf<List<CloudStreamEpisodeMatch>>(emptyList()) }
    var selectedMatch by remember { mutableStateOf<CloudStreamTitleMatch?>(null) }
    var selectedEpisode by remember { mutableStateOf<CloudStreamEpisodeMatch?>(null) }
    var sources by remember { mutableStateOf<List<CloudStreamPlayableLink>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(movieId) {
        loading = true
        error = null
        val title = movie.title.orEmpty()
        val aliases = movie.synonyms.orEmpty().split(',', ';', '|').map(String::trim).filter(String::isNotBlank)
        val result = runCatching { CloudStreamEpisodeBridge.findAnime(title, aliases) }
        matches = result.getOrDefault(emptyList())
        if (result.isFailure) error = result.exceptionOrNull()?.toUserMessage()
        loading = false
    }

    LaunchedEffect(selectedMatch) {
        val match = selectedMatch ?: return@LaunchedEffect
        loading = true
        error = null
        episodes = runCatching { CloudStreamEpisodeBridge.findEpisodes(match) }.getOrDefault(emptyList())
        selectedEpisode = null
        sources = emptyList()
        loading = false
    }

    LaunchedEffect(selectedEpisode) {
        val episode = selectedEpisode ?: return@LaunchedEffect
        loading = true
        error = null
        val result = runCatching { CloudStreamEpisodeBridge.resolve(episode) }
        sources = result.getOrDefault(emptyList())
        if (result.isFailure) error = result.exceptionOrNull()?.toUserMessage()
        loading = false
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Sumber CloudStream", style = MaterialTheme.typography.titleLarge)
            Text(movie.title.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (loading) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator()
                    Text("Memuat sumber CloudStream…")
                }
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            if (selectedMatch == null) {
                if (!loading && matches.isEmpty()) {
                    Text("Tidak ditemukan anime yang cocok. Pastikan provider CloudStream sudah terpasang dan aktif.")
                }
                matches.forEach { match ->
                    TextButton(
                        onClick = { selectedMatch = match },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(match.title, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "${match.provider} • kecocokan ${match.score}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else if (selectedEpisode == null) {
                TextButton(onClick = { selectedMatch = null }) { Text("← Pilih anime lain") }
                episodes.forEach { episode ->
                    TextButton(
                        onClick = { selectedEpisode = episode },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            buildString {
                                if (episode.seasonNumber != null) append("S${episode.seasonNumber} • ")
                                append("Episode ${episode.episodeNumber ?: "?"} — ${episode.title}")
                            },
                        )
                    }
                }
                if (!loading && episodes.isEmpty()) Text("Provider ini tidak menyediakan daftar episode.")
            } else {
                TextButton(onClick = { selectedEpisode = null }) { Text("← Pilih episode lain") }
                Text(selectedEpisode?.title.orEmpty(), style = MaterialTheme.typography.titleMedium)
                if (!loading && sources.isEmpty()) Text("Tidak ada stream yang berhasil di-resolve dari episode ini.")
                sources.forEach { source ->
                    Text(
                        "${source.name} • ${source.quality.takeIf { it > 0 }?.let { "${it}p" } ?: "Auto"}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Button(
                    onClick = {
                        val chosen = selectedEpisode ?: return@Button
                        val number = chosen.episodeNumber
                            ?: Regex("\\d+").find(chosen.title)?.value?.toIntOrNull()
                        if (number == null || sources.isEmpty()) {
                            error = "Episode atau stream tidak bisa dipetakan ke daftar episode AnimeX."
                            return@Button
                        }
                        scope.launch {
                            loading = true
                            val apiEpisode = runCatching {
                                Api.episodes(movieId).firstOrNull { it.index?.trim()?.toIntOrNull() == number }
                            }.getOrNull()
                            if (apiEpisode?.id.isNullOrBlank()) {
                                error = "Episode ${number} tidak ditemukan di daftar AnimeX."
                                loading = false
                                return@launch
                            }
                            val ep = apiEpisode!!
                            CloudStreamEpisodeBridge.stageSources(ep.id.orEmpty(), sources)
                            onPlay(ep.id.orEmpty(), "${movie.title.orEmpty()} - Ep ${ep.index.orEmpty()}", movieId, ep.index)
                            onDismiss()
                        }
                    },
                    enabled = sources.isNotEmpty() && !loading,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Putar di AnimeX")
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
