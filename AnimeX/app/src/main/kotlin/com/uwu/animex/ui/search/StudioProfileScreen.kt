@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.uwu.animex.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.apollographql.apollo.api.Optional
import com.uwu.animex.data.api.TitleMatcher
import com.uwu.animex.data.model.Movie
import com.uwu.animex.graphql.GetStudioProfileQuery
import com.uwu.animex.graphql.type.MediaSort
import com.uwu.animex.sync.anilist.AniListApolloClient
import com.uwu.animex.ui.common.AnimatedEmptyState
import com.uwu.animex.ui.common.AppDialog
import com.uwu.animex.ui.common.Poster
import com.uwu.animex.ui.common.resolvedPoster
import com.uwu.animex.ui.common.BlurContentBox
import com.uwu.animex.ui.common.ExpressivePullToRefreshBox
import com.uwu.animex.ui.common.FloatingTopBar
import com.uwu.animex.ui.common.LocalBottomInset
import com.uwu.animex.ui.common.PortraitCard
import com.uwu.animex.ui.common.floatingTopBarSpace
import com.uwu.animex.ui.common.rememberHomeCardScale
import com.uwu.animex.ui.theme.rememberBlurBackdrop
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class StudioSort(val label: String) {
    NEWEST("Terbaru"),
    OLDEST("Terlama"),
    POPULARITY("Popularitas"),
    TITLE("Judul"),
}

private data class StudioAnime(
    val anilistId: Int,
    val movie: Movie,
    val searchTitles: List<String>,
)

private sealed interface StudioGridItem {
    data class Year(val value: String) : StudioGridItem
    data class Anime(val value: StudioAnime) : StudioGridItem
}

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
    var isAnimationStudio by remember(studio, studioId) { mutableStateOf<Boolean?>(null) }
    var page by remember(studio, studioId) { mutableStateOf(1) }
    var hasNext by remember(studio, studioId) { mutableStateOf(true) }
    var loading by remember(studio, studioId) { mutableStateOf(false) }
    var refreshing by remember(studio, studioId) { mutableStateOf(false) }
    var error by remember(studio, studioId) { mutableStateOf<String?>(null) }
    var sortOrder by remember(studio, studioId) { mutableStateOf(StudioSort.NEWEST) }
    var showSortSheet by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf<Pair<StudioAnime, List<Movie>>?>(null) }
    val sortSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // AniList dapat menempatkan tanggal yang belum diketahui (TBA) di awal
    // meskipun sort tanggal menaik. Untuk "Terlama", pindahkan item tanpa
    // tahun ke belakang agar anime bertanggal paling lama tetap muncul dahulu.
    val sortedMovies = remember(movies.toList(), sortOrder) {
        val loaded = movies.toList()
        if (sortOrder == StudioSort.OLDEST) {
            loaded.filter { it.movie.year?.toIntOrNull() != null } +
                loaded.filter { it.movie.year?.toIntOrNull() == null }
        } else {
            loaded
        }
    }
    val gridItems = remember(sortedMovies, sortOrder) {
        if (sortOrder == StudioSort.NEWEST || sortOrder == StudioSort.OLDEST) {
            sortedMovies.groupBy { it.movie.year?.toIntOrNull()?.toString() ?: "TBA" }
                .flatMap { (year, entries) ->
                    listOf(StudioGridItem.Year(year)) + entries.map(StudioGridItem::Anime)
                }
        } else {
            sortedMovies.map(StudioGridItem::Anime)
        }
    }
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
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
        }
        try {
            val response = withContext(Dispatchers.IO) {
                AniListApolloClient.query(
                    GetStudioProfileQuery(
                        id = studioId?.let { Optional.Present(it) } ?: Optional.Absent,
                        search = if (studioId == null) Optional.Present(studio.trim()) else Optional.Absent,
                        page = Optional.Present(if (reset) 1 else page),
                        perPage = Optional.Present(24),
                        sort = Optional.Present(
                            listOf(
                                when (sortOrder) {
                                    StudioSort.NEWEST -> MediaSort.START_DATE_DESC
                                    StudioSort.OLDEST -> MediaSort.START_DATE
                                    StudioSort.POPULARITY -> MediaSort.POPULARITY_DESC
                                    StudioSort.TITLE -> MediaSort.TITLE_ROMAJI
                                },
                            ),
                        ),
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
            }
        } finally {
            loading = false
            refreshing = false
        }
    }

    LaunchedEffect(studio, studioId, sortOrder) { load(true) }
    val lastVisible by remember {
        derivedStateOf { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
    }
    LaunchedEffect(lastVisible, movies.size, hasNext, loading) {
        if (hasNext && !loading && movies.isNotEmpty() && lastVisible >= movies.size - 5) load(false)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            FloatingTopBar(
                backdrop = backdrop,
                onBack = onBack,
                title = {
                    Text(studioName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                actions = {
                    androidx.compose.foundation.layout.Box(
                        Modifier
                            .size(48.dp)
                            .clickable { showSortSheet = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.material3.Icon(
                            Icons.Outlined.Sort,
                            contentDescription = "Urutkan anime studio",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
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
                    Box(Modifier.fillMaxSize()) {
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
                            Column(
                                Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    if (isAnimationStudio == true) "Studio" else "Produser",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                favourites?.let {
                                    Text(
                                        "$it favorit",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        items(
                            gridItems,
                            key = {
                                when (it) {
                                    is StudioGridItem.Year -> "studio-year-${it.value}"
                                    is StudioGridItem.Anime -> "studio-anime-${it.value.anilistId}"
                                }
                            },
                            span = { entry ->
                                if (entry is StudioGridItem.Year) {
                                    androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan)
                                } else {
                                    androidx.compose.foundation.lazy.grid.GridItemSpan(1)
                                }
                            },
                        ) { entry ->
                            when (entry) {
                                is StudioGridItem.Year -> {
                                    Text(
                                        entry.value,
                                        modifier = Modifier.fillMaxWidth().padding(
                                            start = 4.dp,
                                            top = 14.dp,
                                            bottom = 4.dp,
                                        ),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = androidx.compose.ui.graphics.Color.White,
                                    )
                                }
                                is StudioGridItem.Anime -> {
                                    val anime = entry.value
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
                                                    val match = withContext(Dispatchers.IO) {
                                                        TitleMatcher.find(
                                                            titles = anime.searchTitles,
                                                            wantedType = anime.movie.type,
                                                            wantedYear = anime.movie.year?.toIntOrNull(),
                                                        )
                                                    }
                                                    when {
                                                        !match.best?.id.isNullOrBlank() -> onOpen(match.best!!.id!!)
                                                        match.ranked.isNotEmpty() -> picking = anime to match.ranked
                                                        else -> snackbarHostState.showSnackbar("${anime.movie.title.orEmpty()} belum ditemukan di AnimeIn")
                                                    }
                                                } catch (e: CancellationException) {
                                                    throw e
                                                } catch (e: Exception) {
                                                    snackbarHostState.showSnackbar("Gagal mencari anime di AnimeIn")
                                                } finally {
                                                    resolving.remove(anime.anilistId)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (loading && movies.isNotEmpty()) {
                            item(
                                key = "studio-loading-footer",
                                span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 28.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(28.dp),
                                        strokeWidth = 3.dp,
                                    )
                                }
                            }
                        }
                        }
                    }
                }
            }
        }
        picking?.let { (anime, candidates) ->
            AppDialog(
                icon = Icons.Outlined.Link,
                onDismiss = { picking = null },
                title = "Pilih anime yang mungkin sama",
                text = {
                    Column {
                        Text(
                            anime.movie.title.orEmpty(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                        candidates.take(8).forEach { candidate ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val id = candidate.id ?: return@clickable
                                        picking = null
                                        onOpen(id)
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Poster(
                                    candidate.resolvedPoster(),
                                    Modifier.size(40.dp, 56.dp),
                                    8.dp,
                                )
                                Text(
                                    candidate.title.orEmpty(),
                                    modifier = Modifier.padding(start = 12.dp),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    androidx.compose.material3.TextButton(onClick = { picking = null }) {
                        Text("Batal")
                    }
                },
            )
        }
        if (showSortSheet) {
            ModalBottomSheet(
                onDismissRequest = { showSortSheet = false },
                sheetState = sortSheetState,
            ) {
                Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                    Text(
                        "Urutkan berdasarkan",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                    )
                    StudioSort.entries.forEach { option ->
                        ListItem(
                            colors = ListItemDefaults.colors(
                                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                            ),
                            headlineContent = { Text(option.label) },
                            leadingContent = {
                                RadioButton(
                                    selected = sortOrder == option,
                                    onClick = {
                                        sortOrder = option
                                        showSortSheet = false
                                    },
                                )
                            },
                            modifier = Modifier.clickable {
                                sortOrder = option
                                showSortSheet = false
                            },
                        )
                    }
                }
            }
        }
    }
}
