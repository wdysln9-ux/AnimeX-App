@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.uwu.animex.ui.common

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uwu.animex.R
import com.uwu.animex.core.cache.CacheKind
import com.uwu.animex.core.cache.CachePolicy
import com.uwu.animex.core.network.runSuspendCatching
import com.uwu.animex.data.api.AniZip
import com.uwu.animex.data.api.Api
import com.uwu.animex.data.local.AppStrings
import com.uwu.animex.data.local.History
import com.uwu.animex.data.local.HomeCardElement
import com.uwu.animex.data.local.HomeCardStyle
import com.uwu.animex.data.local.Progress
import com.uwu.animex.data.model.Movie
import com.uwu.animex.ui.common.hapticClick
import com.uwu.animex.ui.common.homeCardContainer
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.squircle.squircleClip

@Composable
fun rememberTotalEpisodes(
    movieId: String?,
    refreshTick: Int = 0,
): Int? {
    val state by produceState<Int?>(movieId?.let { TotalEpisodesCache[it]?.total }, movieId, refreshTick) {
        if (movieId == null) {
            value = 0
            return@produceState
        }
        val total = fetchTotalEpisodes(movieId)
        value = if (total > 0) total else (value ?: 0)
    }
    return state
}

private suspend fun fetchTotalEpisodes(movieId: String): Int {
    val cached = TotalEpisodesCache[movieId]
    if (cached != null &&
        System.currentTimeMillis() - cached.at < CachePolicy.ttlMs(CacheKind.EPISODES)
    ) {
        return cached.total
    }
    val eps = runSuspendCatching { Api.episodes(movieId, force = cached != null) }.getOrNull()
    val max = eps.orEmpty().mapNotNull { it.index?.toIntOrNull() }.maxOrNull() ?: 0
    if (max > 0) {
        val ids = eps.orEmpty().mapNotNull { it.id }
        TotalEpisodesCache[movieId] = CachedTotal(max, System.currentTimeMillis(), ids)
        return max
    }
    return cached?.total ?: 0
}

@Composable
fun rememberContinueWatching(history: List<Movie>): List<Movie> {
    val watches by Progress.watches.collectAsStateWithLifecycle()

    val totals =
        remember(history) {
            mutableStateMapOf<String, Int>().apply {
                history.forEach { m ->
                    val id = m.id ?: return@forEach
                    TotalEpisodesCache[id]?.total?.takeIf { it > 0 }?.let { put(id, it) }
                }
            }
        }
    LaunchedEffect(history) {
        history.forEach { m ->
            val id = m.id ?: return@forEach
            if (!Progress.isDoneWatch(m.episode_id?.let { watches[it] })) return@forEach
            launch {
                val t = fetchTotalEpisodes(id)
                if (t > 0 && totals[id] != t) totals[id] = t
            }
        }
    }
    return history.filter { m ->
        if (!Progress.isDoneWatch(m.episode_id?.let { watches[it] })) return@filter true
        val ep = m.episode_index?.toIntOrNull() ?: return@filter true
        val total = m.id?.let { totals[it] } ?: return@filter false
        total > ep
    }
}

fun invalidateTotalEpisodes() {
    TotalEpisodesCache.replaceAll { _, v -> CachedTotal(v.total, 0L, v.episodeIds) }
}

internal class CachedTotal(
    val total: Int,
    val at: Long,
    val episodeIds: List<String> = emptyList(),
)

internal val TotalEpisodesCache = java.util.concurrent.ConcurrentHashMap<String, CachedTotal>()

private fun formatClock(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val sec = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%02d:%02d".format(m, sec)
}

private fun continueWatchTimestamp(movie: Movie): Long? {
    val raw = (movie.key_time ?: movie.key_time_update)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    raw.toLongOrNull()?.let { return if (it < 10_000_000_000L) it * 1000L else it }
    val patterns = listOf(
        "yyyy-MM-dd HH:mm:ss",
        "yyyy-MM-dd HH:mm:ss.SSS",
        "yyyy-MM-dd'T'HH:mm:ss",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "d MMM yyyy, HH:mm",
        "d MMMM yyyy, HH:mm",
        "d MMM, HH:mm",
        "d MMMM, HH:mm",
    )
    for (pattern in patterns) {
        for (locale in listOf(Locale.US, Locale("id", "ID"))) {
            runCatching {
                return SimpleDateFormat(pattern, locale).parse(raw)?.time
            }
        }
    }
    return null
}

/** Keep the AnimeIn account list canonical while using local watch records as a timestamp/episode backup. */
fun mergeContinueWatchingHistory(accountHistory: List<Movie>, localHistory: List<Movie>): List<Movie> {
    if (localHistory.isEmpty()) return accountHistory
    if (accountHistory.isEmpty()) return localHistory
    val localById = localHistory.mapNotNull { movie ->
        movie.id?.takeIf { it.isNotBlank() }?.let { it to movie }
    }.toMap()
    val accountIds = accountHistory.mapNotNull { it.id?.takeIf { id -> id.isNotBlank() } }.toSet()
    val merged = accountHistory.map { remote ->
        val id = remote.id?.takeIf { it.isNotBlank() } ?: return@map remote
        val local = localById[id] ?: return@map remote
        val remoteTime = continueWatchTimestamp(remote)
        val localTime = continueWatchTimestamp(local)
        if (remoteTime == null || (localTime != null && localTime > remoteTime)) {
            remote.copy(
                episode_id = local.episode_id ?: remote.episode_id,
                episode_index = local.episode_index ?: remote.episode_index,
                key_time = local.key_time ?: remote.key_time,
                key_time_update = local.key_time_update ?: remote.key_time_update,
            )
        } else {
            remote
        }
    }
    val localFallbacks = localHistory.filter { movie ->
        val id = movie.id?.takeIf { it.isNotBlank() } ?: return@filter false
        id !in accountIds
    }
    return merged + localFallbacks
}

private fun continueWatchDayLabel(timestamp: Long, now: Long = System.currentTimeMillis()): String {
    fun dayStart(value: Long): Calendar = Calendar.getInstance().apply {
        timeInMillis = value
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val date = dayStart(timestamp)
    val today = dayStart(now)
    if (date.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
        date.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
    ) return "Hari ini"
    val sameYear = date.get(Calendar.YEAR) == today.get(Calendar.YEAR)
    val pattern = if (sameYear) "d MMMM" else "d MMMM yyyy"
    return SimpleDateFormat(pattern, Locale("id", "ID")).format(Date(timestamp))
}

private val ContinueImageCache = java.util.concurrent.ConcurrentHashMap<String, String>()

private val ContinueZipCache = java.util.concurrent.ConcurrentHashMap<String, String>()

private class ContinueZip(
    val settled: Boolean,
    val image: String?,
)

private const val CONTINUE_ZIP_WAIT_MS = 1_500L

@Composable
private fun rememberContinueImage(
    m: Movie,
    episodeIndex: String?,
): String? {
    val movieId = m.id
    val key = "$movieId:$episodeIndex"
    val fallback = m.coverOrPoster()
    val immediate = movieId == null || episodeIndex == null || ContinueImageCache.containsKey(key)
    val settledKey by produceState<String?>(if (immediate) key else null, key) {
        if (movieId == null || episodeIndex == null || ContinueImageCache.containsKey(key)) {
            value = key
            return@produceState
        }
        val result = runSuspendCatching { Api.findEpisode(movieId, episodeIndex) }
        if (result.isSuccess) {
            ContinueImageCache[key] = result
                .getOrNull()
                ?.image
                ?.takeIf { it.isNotBlank() }
                .orEmpty()
        }
        value = key
    }
    val zip by produceState(
        ContinueZipCache[key]?.let { ContinueZip(true, it.takeIf { s -> s.isNotBlank() }) }
            ?: ContinueZip(movieId == null || episodeIndex?.trim()?.toIntOrNull() == null, null),
        key,
    ) {
        val n = episodeIndex?.trim()?.toIntOrNull()
        if (movieId == null || n == null) {
            value = ContinueZip(true, null)
            return@produceState
        }
        ContinueZipCache[key]?.let {
            value = ContinueZip(true, it.takeIf { s -> s.isNotBlank() })
            return@produceState
        }
        val info = runSuspendCatching { AniZip.load(movieId) }.getOrNull()
        if (info == null) {
            value = ContinueZip(true, null)
            return@produceState
        }
        val img = info.episodes[n]?.image.orEmpty()
        ContinueZipCache[key] = img
        value = ContinueZip(true, img.takeIf { it.isNotBlank() })
    }
    var gaveUp by remember(key) { mutableStateOf(false) }
    LaunchedEffect(key) {
        delay(CONTINUE_ZIP_WAIT_MS)
        gaveUp = true
    }

    val chosen = remember(key) { arrayOfNulls<String>(1) }
    if (chosen[0] == null) {
        val zipImage = zip.image
        val preview = ContinueImageCache[key]?.takeIf { it.isNotBlank() }
        chosen[0] =
            when {
                zipImage != null -> zipImage
                !(zip.settled || gaveUp) -> null
                preview != null -> preview
                settledKey == key -> fallback
                else -> null
            }
    }
    return chosen[0]
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContinueWatchingCard(
    m: Movie,
    modifier: Modifier,
    onLongClick: () -> Unit,
    scale: Float = 1f,
    hiddenElements: Set<HomeCardElement> = emptySet(),
    style: HomeCardStyle = HomeCardStyle.Portrait,
    useEpisodeThumbnail: Boolean = false,
    onClick: () -> Unit,
) {
    val watch by remember(m.episode_id) { Progress.watchFlow(m.episode_id) }
        .collectAsStateWithLifecycle(initialValue = Progress.watchOf(m.episode_id))
    val done = Progress.isDoneWatch(watch)
    val epNum = m.episode_index?.toIntOrNull()

    val w = watch
    val hasTime = !done && w != null && w.dur > 0
    val episodeLabel =
        if (done && epNum != null) "Ep ${epNum + 1}" else "Ep ${m.episode_index ?: "1"}"
    val timeLabel = if (hasTime) "${formatClock(w.pos)} / ${formatClock(w.dur)}" else null
    val showPoster = HomeCardElement.ContinuePoster !in hiddenElements
    val showPlayIcon = HomeCardElement.ContinuePlayIcon !in hiddenElements
    val showTitle = HomeCardElement.ContinueTitle !in hiddenElements
    val showEpisode = HomeCardElement.ContinueEpisode !in hiddenElements
    val showTime = HomeCardElement.ContinueTime !in hiddenElements
    val showProgress = HomeCardElement.ContinueProgress !in hiddenElements
    val targetIndex = if (done && epNum != null) (epNum + 1).toString() else m.episode_index
    val image = if (useEpisodeThumbnail) rememberContinueImage(m, targetIndex) else m.coverOrPoster()
    val click = onClick

    val vertical = style == HomeCardStyle.Popular || style == HomeCardStyle.Waiting
    val posterWidth = when (style) {
        HomeCardStyle.NewTitle -> 70.dp
        HomeCardStyle.Trending -> 144.dp
        else -> 126.dp
    } * scale
    val posterHeight = when (style) {
        HomeCardStyle.NewTitle -> 99.dp
        HomeCardStyle.Trending -> 84.dp
        else -> 72.dp
    } * scale
    val cardModifier = modifier.hapticClick(onLongClick = onLongClick, onClick = click)
        .homeCardContainer(padding = 8.dp, radius = 20.dp)
    @Composable
    fun PosterContent() {
        if (showPoster) {
            Box(Modifier.size(if (vertical) 136.dp * scale else posterWidth, if (vertical) 160.dp * scale else posterHeight), Alignment.Center) {
                Poster(image, Modifier.matchParentSize(), 10.dp, keepPrevious = true)
                if (showPlayIcon) {
                    Box(Modifier.size(40.dp).clip(CircleShape).background(Color(0x99000000)), Alignment.Center) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = Color.White)
                    }
                }
                if (hasTime && showEpisode) {
                    Text(
                        "Ep ${m.episode_index ?: "1"}",
                        modifier = Modifier.align(Alignment.TopStart).padding(4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
                if (hasTime && showProgress) {
                    LinearProgressIndicator(
                        progress = { Progress.fractionOf(w).coerceIn(0f, 1f) },
                        modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 6.dp, vertical = 4.dp).fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color(0x66FFFFFF),
                    )
                }
            }
        }
    }
    @Composable
    fun CardInfo(modifier: Modifier) {
        if (showTitle || (showEpisode && !hasTime) || (showTime && timeLabel != null)) {
            Column(modifier) {
                if (showTitle) {
                    Text(m.title.orEmpty(), style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (showTime && timeLabel != null) {
                    Text(timeLabel, color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelMedium, maxLines = 1,
                        modifier = Modifier.padding(top = 4.dp))
                } else if (showEpisode && !hasTime) {
                    Text(episodeLabel, color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelMedium, maxLines = 1,
                        modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
    if (vertical) {
        Column(cardModifier.width(152.dp * scale)) {
            PosterContent()
            if (showPoster) Spacer(Modifier.size(8.dp))
            CardInfo(Modifier.fillMaxWidth())
        }
    } else {
        Row(cardModifier.width(when (style) {
            HomeCardStyle.Trending -> 320.dp * scale
            HomeCardStyle.NewTitle -> 280.dp * scale
            else -> 280.dp * scale
        }), verticalAlignment = Alignment.CenterVertically) {
            PosterContent()
            if (showPoster) Spacer(Modifier.width(12.dp))
            CardInfo(Modifier.weight(1f))
        }
    }
}

@Composable
private fun rememberContinueResume(
    onOpen: (String) -> Unit,
    onPlay: (episodeId: String, title: String, movieId: String?, epIndex: String?) -> Unit,
): (Movie) -> Unit {
    var resolving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    return remember(onOpen, onPlay) {
        fun resume(m: Movie) {
            val movieId = m.id ?: return
            val epId = m.episode_id
            val idx = m.episode_index
            if (epId == null || idx == null) {
                onOpen(movieId)
                return
            }
            if (!Progress.isDoneWatch(Progress.watchOf(epId))) {
                History.stage(m, idx, epId)
                onPlay(epId, "${m.title.orEmpty()} - Ep $idx", movieId, idx)
                return
            }
            if (resolving) return
            resolving = true
            scope.launch {
                try {
                    val next = (Api.lookupNextEpisode(movieId, idx) as? Api.NextEpisodeLookup.Exists)?.episode
                    val nextId = next?.id
                    if (next != null && nextId != null) {
                        History.stage(m, next.index, nextId)
                        onPlay(nextId, "${m.title.orEmpty()} - Ep ${next.index.orEmpty()}", movieId, next.index)
                    } else {
                        onOpen(movieId)
                    }
                } finally {
                    resolving = false
                }
            }
        }
        ::resume
    }
}

@Composable
fun ContinueWatchingRow(
    list: List<Movie>,
    onOpen: (String) -> Unit,
    onPlay: (episodeId: String, title: String, movieId: String?, epIndex: String?) -> Unit,
    onRemove: (Movie) -> Unit,
    hiddenElements: Set<HomeCardElement> = emptySet(),
    style: HomeCardStyle = HomeCardStyle.Portrait,
    allowRemove: Boolean = true,
) {
    var selectedMovie by remember { mutableStateOf<Movie?>(null) }
    val resume = rememberContinueResume(onOpen, onPlay)

    val scale = rememberHomeCardScale()
    val orderedList = remember(list) {
        list.sortedByDescending { continueWatchTimestamp(it) ?: Long.MIN_VALUE }
    }
    val listState = rememberLazyListState()
    LaunchedEffect(orderedList) {
        listState.scrollToItem(0)
    }
    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(orderedList, key = { it.id ?: it.hashCode() }, contentType = { "continue" }) { m ->
            ContinueWatchingCard(
                m,
                Modifier.width(when (style) {
                    HomeCardStyle.Popular, HomeCardStyle.Waiting -> 152.dp * scale
                    HomeCardStyle.Trending -> 320.dp * scale
                    else -> 280.dp * scale
                }).then(animateItemExpressive()),
                onLongClick = { selectedMovie = m },
                scale = scale,
                hiddenElements = hiddenElements,
                style = style,
                useEpisodeThumbnail = true,
            ) { resume(m) }
        }
    }

    selectedMovie?.let { movie ->
        ContinueWatchingActionsSheet(
            movie = movie,
            onDismiss = { selectedMovie = null },
            onOpen = { movie.id?.let(onOpen); selectedMovie = null },
            onRemove = if (allowRemove) ({ onRemove(movie); selectedMovie = null }) else null,
        )
    }
}

@Composable
fun ContinueWatchingStyleRow(
    list: List<Movie>,
    onOpen: (String) -> Unit,
    hiddenElements: Set<HomeCardElement> = emptySet(),
) {
    val scale = rememberHomeCardScale()
    val orderedList = remember(list) {
        list.sortedByDescending { continueWatchTimestamp(it) ?: Long.MIN_VALUE }
    }
    val listState = rememberLazyListState()
    LaunchedEffect(orderedList) {
        listState.scrollToItem(0)
    }
    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(orderedList, key = { it.id ?: it.hashCode() }, contentType = { "continueStyle" }) { m ->
            ContinueWatchingCard(
                m,
                Modifier.width(280.dp * scale).then(animateItemExpressive()),
                onLongClick = {},
                scale = scale,
                hiddenElements = hiddenElements,
            ) { m.id?.let(onOpen) }
        }
    }
}

@Composable
fun ContinueWatchingGrid(
    list: List<Movie>,
    onOpen: (String) -> Unit,
    onPlay: (episodeId: String, title: String, movieId: String?, epIndex: String?) -> Unit,
    bottomPad: Dp,
    onRemove: (Movie) -> Unit,
    allowRemove: Boolean = true,
) {
    var selectedMovie by remember { mutableStateOf<Movie?>(null) }
    val resume = rememberContinueResume(onOpen, onPlay)

    val datedGroups = remember(list) {
        list.sortedByDescending { continueWatchTimestamp(it) ?: Long.MIN_VALUE }
            .groupBy { movie -> continueWatchTimestamp(movie)?.let(::continueWatchDayLabel) ?: "Tanggal tidak diketahui" }
            .toList()
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(320.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding =
            PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentTopPadding(),
                bottom = bottomPad + LocalBottomInset.current,
            ),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        datedGroups.forEachIndexed { groupIndex, (dayLabel, movies) ->
            item(
                key = "continue-day-$groupIndex-$dayLabel",
                span = { GridItemSpan(maxLineSpan) },
                contentType = "continue-day-header",
            ) {
                Text(
                    dayLabel,
                    modifier = Modifier.fillMaxWidth().padding(top = if (groupIndex == 0) 0.dp else 12.dp, bottom = 4.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            items(movies, key = { it.id ?: it.hashCode() }, contentType = { "continue" }) { m ->
                ContinueWatchingCard(
                    m,
                    Modifier.fillMaxWidth(),
                    onLongClick = { selectedMovie = m },
                    useEpisodeThumbnail = true,
                ) { resume(m) }
            }
        }
    }

    selectedMovie?.let { movie ->
        ContinueWatchingActionsSheet(
            movie = movie,
            onDismiss = { selectedMovie = null },
            onOpen = { movie.id?.let(onOpen); selectedMovie = null },
            onRemove = if (allowRemove) ({ onRemove(movie); selectedMovie = null }) else null,
        )
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ContinueWatchingActionsSheet(
    movie: Movie,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onRemove: (() -> Unit)?,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cs = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Text(
                movie.title.orEmpty(),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            ListItem(
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                headlineContent = { Text("Lihat Detail Anime") },
                leadingContent = { Icon(Icons.Outlined.Info, contentDescription = null) },
                modifier = Modifier.hapticClick(onClick = onOpen),
            )
            if (onRemove != null) {
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    headlineContent = { Text("Hapus anime ini dari riwayat", color = cs.error) },
                    leadingContent = {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = cs.error)
                    },
                    modifier = Modifier.hapticClick(onClick = onRemove),
                )
            }
        }
    }
}
