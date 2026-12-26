@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.uwu.animex.ui.search

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.apollographql.apollo.api.Optional
import com.uwu.animex.data.api.Api
import com.uwu.animex.data.model.Movie
import com.uwu.animex.graphql.GetStudioProfileQuery
import com.uwu.animex.sync.anilist.AniListApolloClient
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

private data class StudioAnime(
    val anilistId: Int,
    val movie: Movie,
    val searchTitles: List<String>,
)

private fun normalizeStudioTitle(value: String): String =
    value.lowercase().replace(Regex("[\\p{Punct}\\s]+"), "").trim()

private fun Movie.matchesStudioTitles(titles: List<String>): Boolean {
    val aliases = buildList {
        title?.takeIf { it.isNotBlank() }?.let(::add)
        synonyms.orEmpty().split(Regex("[,;|/\\n]")).map(String::trim)
            .filter(String::isNotBlank).forEach(::add)
    }.map(::normalizeStudioTitle).toSet()
    return titles.any { normalizeStudioTitle(it) in aliases }
}

@Composable
fun StudioProfileScreen(
    studio: String,
    studioId: Int? = null,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val movies = remember(studio, studioId) { mutableStateListOf<StudioAnime>() }
    val resolving = remember(studio, studioId) { mutableStateSetOf<Int>() }
    var studioName by remember(studio, studioId) { mutableStateOf(studio) }
    var favourites by remember(studio, studioId) { mutableStateOf<Int?>(null) }
    var siteUrl by remember(studio, studioId) { mutableStateOf<String?>(null) }
    var isAnimationStudio by remember(studio, studioId) { mutableStateOf<Boolean?>(null) }
    var page by remember(studio, studioId) { mutableStateOf(1) }
    var hasNext by remember(studio, studioId) { mutableStateOf(true) }
    var loading by remember(studio, studioId) { mutableStateOf(false) }
    var refreshing by remember(studio, studioId) { mutableStateOf(false) }
    var error by remember(studio, studioId) { mutableStateOf<String?>(null) }
    var loadMoreError by remember(studio, studioId) { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val backdrop = rememberBlurBackdrop()
    val scale = rememberHomeCardScale()

    suspend fun load(reset: Boolean) {
        if (loading) return
        loading = true
        if (reset) {
            refreshing = true
            page = 1
            hasNext = true
            movies.clear()
            error = null
            loadMoreError = null
        }
        if (!reset) loadMoreError = null
        try {
            val response = withContext(Dispatchers.IO) {
                AniListApolloClient.query(
                    GetStudioProfileQuery(
                        id = studioId?.let { Optional.Present(it) } ?: Optional.Absent,
                        search = if (studioId == null) Optional.Present(studio.trim()) else Optional.Absent,
                        page = Optional.Present(if (reset) 1 else page),
                        perPage = Optional.Present(24),
                    ),
                )
            }
            val profile = response.Studio
            if (profile == null) {
                error = "Studio tidak ditemukan di AniList"
                hasNext = false
            } else {
                studioName = profile.name
                favourites = profile.favourites
                siteUrl = profile.siteUrl
                isAnimationStudio = profile.isAnimationStudio
                val connection = profile.media
                val mapped = connection?.nodes.orEmpty().mapNotNull { item ->
                    val id = item?.id ?: return@mapNotNull null
                    if (item.type?.name != "ANIME") return@mapNotNull null
                    val titles = listOfNotNull(
                        item.title?.english,
                        item.title?.romaji,
                        item.title?.native,
                    ).map(String::trim).filter(String::isNotBlank).distinct()
                    val title = titles.firstOrNull() ?: return@mapNotNull null
                    StudioAnime(
                        anilistId = id,
                        movie = Movie(
                            id = null,
                            title = title,
                            synonyms = titles.drop(1).joinToString(", "),
                            image_poster = item.coverImage?.extraLarge ?: item.coverImage?.large,
                            type = item.format?.name,
                            year = (item.seasonYear ?: item.startDate?.year)?.toString(),
                            score = item.averageScore?.toString(),
                            favorites = item.popularity?.toString(),
                            genre = item.genres.orEmpty().joinToString(", "),
                            studio = studioName,
                            episode_index = item.episodes?.let { "$it eps" },
                        ),
                        searchTitles = titles,
                    )
                }
                val knownAnimeIds = movies.mapTo(mutableSetOf()) { it.anilistId }
                movies.addAll(
                    mapped.distinctBy { it.anilistId }
                        .filter { anime -> knownAnimeIds.add(anime.anilistId) },
                )
                hasNext = connection?.pageInfo?.hasNextPage == true
                page = (if (reset) 1 else page) + 1
            }
        } catch (t: Throwable) {
            if (movies.isEmpty()) {
                error = t.message ?: "Gagal memuat studio dari AniList"
            } else if (!reset) {
                loadMoreError = "Gagal memuat halaman berikutnya"
        } finally {
            loading = false
            refreshing = false
        }
    }

    LaunchedEffect(studio, studioId) { load(true) }
    val lastVisible by remember {
        derivedStateOf { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
    }
    LaunchedEffect(lastVisible, movies.size, hasNext, loading) {
        if (hasNext && !loading && loadMoreError == null && movies.isNotEmpty() && lastVisible >= movies.size - 9) load(false)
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
                        item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                            Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp)) {
                                Text(
                                    if (isAnimationStudio == true) "Studio animasi" else "Studio",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                favourites?.let {
                                    Text(
                                        "$it favorit di AniList",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                siteUrl?.let { url ->
                                    Text(
                                        "Lihat profil di AniList",
                                        modifier = Modifier.clickable {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                            }
                                        }.padding(top = 6.dp),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                        items(movies, key = { "studio-anime-${it.anilistId}" }) { anime ->
                            PortraitCard(
                                anime.movie,
                                Modifier.fillMaxWidth(),
                                showPopularity = true,
                                showEpisodeLabel = false,
                                showPosterScore = false,
                            ) {
                                if (anime.anilistId !in resolving) {
                                    resolving.add(anime.anilistId)
                                    scope.launch {
                                        try {
                                            val found = withContext(Dispatchers.IO) {
                                                val results = anime.searchTitles.flatMap { title ->
                                                    runCatching { Api.search(title) }.getOrDefault(emptyList())
                                                }.distinctBy { it.id }
                                                results.firstOrNull { it.matchesStudioTitles(anime.searchTitles) }
                                            }
                                            found?.id?.takeIf { it.isNotBlank() }?.let(onOpen)
                                        } finally {
                                            resolving.remove(anime.anilistId)
                                        }
                                    }
                                }
                            }
                        }
                        if (loading && movies.isNotEmpty()) {
                            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                                Column(
                                    Modifier.fillMaxWidth().padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    CircularProgressIndicator(Modifier.padding(4.dp))
                                    Text(
                                        "Memuat halaman berikutnya…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        } else if (loadMoreError != null) {
                            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                                Text(
                                    "Gagal memuat. Ketuk untuk mencoba lagi",
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        scope.launch { load(false) }
                                    }.padding(20.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
