@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.uwu.animex.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.uwu.animex.data.api.Api
import com.uwu.animex.data.model.Movie
import com.uwu.animex.ui.common.AnimatedEmptyState
import com.uwu.animex.ui.common.BlurContentBox
import com.uwu.animex.ui.common.ExpressivePullToRefreshBox
import com.uwu.animex.ui.common.FloatingTopBar
import com.uwu.animex.ui.common.LocalBottomInset
import com.uwu.animex.ui.common.PortraitCard
import com.uwu.animex.ui.common.floatingTopBarSpace
import com.uwu.animex.ui.common.rememberHomeCardScale
import com.uwu.animex.ui.theme.rememberBlurBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun StudioProfileScreen(
    studio: String,
    studioId: Int? = null,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val movies = remember(studio) { mutableStateListOf<Movie>() }
    var studioName by remember(studio) { mutableStateOf(studio) }
    var studioFilter by remember(studio) { mutableStateOf(studio) }
    var page by remember(studio) { mutableStateOf(0) }
    var hasNext by remember(studio) { mutableStateOf(true) }
    var loading by remember(studio) { mutableStateOf(false) }
    var refreshing by remember(studio) { mutableStateOf(false) }
    var error by remember(studio) { mutableStateOf<String?>(null) }
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val backdrop = rememberBlurBackdrop()
    val scale = rememberHomeCardScale()

    suspend fun load(reset: Boolean) {
        if (loading) return
        loading = true
        if (reset) {
            refreshing = true
            page = 0
            hasNext = true
            movies.clear()
            error = null
        }
        try {
            if (reset) {
                // Resolve the displayed studio name to AnimeX's own studio identifier.
                val studios = withContext(Dispatchers.IO) { Api.exploreStudios() }
                val normalize: (String) -> String = { value ->
                    value.lowercase(Locale.ROOT)
                        .replace("&", "and")
                        .replace(Regex("[^\\p{L}\\p{N}]"), "")
                }
                val wanted = normalize(studio)
                val resolved = studios.firstOrNull { normalize(it.displayName) == wanted }
                    ?: studios.firstOrNull {
                        val candidate = normalize(it.displayName)
                        candidate.contains(wanted) || wanted.contains(candidate)
                    }
                studioName = resolved?.displayName ?: studio
                studioFilter = resolved?.id?.takeIf { it.isNotBlank() } ?: resolved?.displayName ?: studio
            }
            val batch = withContext(Dispatchers.IO) {
                Api.exploreMovies(
                    kind = "studio",
                    idOrName = studioFilter,
                    title = studioName,
                    page = if (reset) 0 else page,
                    sort = "newest",
                    force = reset,
                )
            }
            val unique = batch.filter { !it.id.isNullOrBlank() }
                .distinctBy { it.id }
                .filterNot { movie -> movies.any { it.id == movie.id } }
            movies.addAll(unique)
            hasNext = batch.size >= Api.API_LIMIT
            page = (if (reset) 0 else page) + 1
            if (reset && movies.isEmpty()) error = "Belum ada anime untuk studio ini"
        } catch (t: Throwable) {
            if (movies.isEmpty()) error = t.message ?: "Gagal memuat daftar anime studio"
        } finally {
            loading = false
            refreshing = false
        }
    }

    LaunchedEffect(studio) { load(true) }
    val lastVisible by remember {
        derivedStateOf { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
    }
    LaunchedEffect(lastVisible, movies.size, hasNext, loading) {
        if (hasNext && !loading && movies.isNotEmpty() && lastVisible >= movies.size - 5) load(false)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FloatingTopBar(
                backdrop = backdrop,
                onBack = onBack,
                title = {
                    Text(studioName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
            )
        },
    ) { padding ->
        BlurContentBox(padding, backdrop) {
            ExpressivePullToRefreshBox(
                isRefreshing = refreshing,
                onRefresh = { scope.launch { load(true) } },
                modifier = Modifier.fillMaxSize(),
                errors = null,
            ) {
                if (error != null && movies.isEmpty() && !loading) {
                    AnimatedEmptyState(icon = Icons.Outlined.SearchOff, title = error.orEmpty())
                } else {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Adaptive(100.dp * scale),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = 12.dp,
                            top = floatingTopBarSpace() + 12.dp,
                            bottom = 16.dp + LocalBottomInset.current,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(movies, key = { it.id.orEmpty() }) { movie ->
                            PortraitCard(
                                movie,
                                Modifier.fillMaxWidth(),
                                showPopularity = true,
                                showEpisodeLabel = false,
                                showPosterScore = false,
                            ) {
                                val title = movie.title.orEmpty()
                                scope.launch {
                                    val found = withContext(Dispatchers.IO) {
                                        Api.search(title).firstOrNull { candidate ->
                                            candidate.title.equals(title, ignoreCase = true) ||
                                                candidate.synonyms.orEmpty()
                                                    .split(Regex("[,;|/\\n]"))
                                                    .any { it.equals(title, true) }
                                        }
                                    }
                                    found?.id?.let(onOpen)
                                }
                            }
                        }
                        if (loading) {
                            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                                Box(
                                    Modifier.fillMaxWidth().padding(16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(Modifier.padding(4.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
