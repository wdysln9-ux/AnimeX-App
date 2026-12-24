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

@Composable
fun StudioProfileScreen(
    studio: String,
    studioId: Int? = null,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val movies = remember(studio, studioId) { mutableStateListOf<Movie>() }
    var studioName by remember(studio, studioId) { mutableStateOf(studio) }
    var favourites by remember(studio, studioId) { mutableStateOf<Int?>(null) }
    var siteUrl by remember(studio, studioId) { mutableStateOf<String?>(null) }
    var isAnimationStudio by remember(studio, studioId) { mutableStateOf<Boolean?>(null) }
    var page by remember(studio, studioId) { mutableStateOf(1) }
    var hasNext by remember(studio, studioId) { mutableStateOf(true) }
    var loading by remember(studio, studioId) { mutableStateOf(false) }
    var refreshing by remember(studio, studioId) { mutableStateOf(false) }
    var error by remember(studio, studioId) { mutableStateOf<String?>(null) }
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
        }
        try {
            val response = withContext(Dispatchers.IO) {
                AniListApolloClient.query(
                    GetStudioProfileQuery(
                        id = Optional.Present(studioId),
                        search = Optional.Present(if (studioId == null) studio else null),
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
                    val title = item.title?.english?.takeIf { it.isNotBlank() }
                        ?: item.title?.romaji?.takeIf { it.isNotBlank() }
                        ?: item.title?.native?.takeIf { it.isNotBlank() }
                        ?: return@mapNotNull null
                    Movie(
                        id = "anilist:$id",
                        title = title,
                        image_poster = item.coverImage?.extraLarge ?: item.coverImage?.large,
                        type = item.format?.name,
                        year = (item.seasonYear ?: item.startDate?.year)?.toString(),
                        score = item.averageScore?.toString(),
                        favorites = item.popularity?.toString(),
                        genre = item.genres.orEmpty().joinToString(", "),
                        studio = studioName,
                        episode_index = item.episodes?.let { "$it eps" },
                    )
                }
                movies.addAll(mapped.filterNot { movie -> movies.any { it.id == movie.id } })
                hasNext = connection?.pageInfo?.hasNextPage == true
                page = (if (reset) 1 else page) + 1
            }
        } catch (t: Throwable) {
            if (movies.isEmpty()) error = t.message ?: "Gagal memuat studio dari AniList"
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
