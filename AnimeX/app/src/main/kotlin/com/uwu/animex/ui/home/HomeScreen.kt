@file:OptIn(ExperimentalMaterial3Api::class)

package com.uwu.animex.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.uwu.animex.core.network.runSuspendCatching
import com.uwu.animex.data.api.CuplixFeedState
import com.uwu.animex.data.api.CuplixHomeFeed
import com.uwu.animex.data.api.isCuplixPlayable
import com.uwu.animex.data.local.AnimeinAccountPrefs
import com.uwu.animex.data.local.CuplixPrefs
import com.uwu.animex.data.local.History
import com.uwu.animex.data.user.AnimeinProfileCache
import com.uwu.animex.data.user.UserSession
import com.uwu.animex.data.local.HomeSection
import com.uwu.animex.data.local.HomeCardStyle
import com.uwu.animex.data.local.HomeCardElement
import com.uwu.animex.data.local.HomeSectionLayout
import com.uwu.animex.data.local.HomeSectionPrefs
import com.uwu.animex.data.manra.ManraApi
import com.uwu.animex.data.manra.ManraSummary
import com.uwu.animex.data.model.Cuplix
import com.uwu.animex.data.model.HomeData
import com.uwu.animex.data.model.Movie
import com.uwu.animex.ui.common.ContinueWatchingRow
import com.uwu.animex.ui.common.ContinueWatchingStyleRow
import com.uwu.animex.ui.common.CuplixRow
import com.uwu.animex.ui.common.ExpressivePullToRefreshBox
import com.uwu.animex.ui.common.HomePlaceholder
import com.uwu.animex.ui.common.LocalBottomInset
import com.uwu.animex.ui.common.LocalTopInset
import com.uwu.animex.ui.common.NewTitleRow
import com.uwu.animex.ui.common.PortraitRow
import com.uwu.animex.ui.common.SectionHeader
import com.uwu.animex.ui.common.UiState
import com.uwu.animex.ui.common.UiStateContent
import com.uwu.animex.ui.common.WaitingRow
import com.uwu.animex.ui.common.animateItemExpressive
import com.uwu.animex.ui.common.appScrollEndHaptic
import com.uwu.animex.ui.common.rememberContinueWatching
import com.uwu.animex.ui.common.mergeContinueWatchingHistory
import com.uwu.animex.ui.manra.ManraRow
import com.uwu.animex.ui.schedule.DAYS
import com.uwu.animex.ui.viewmodel.HomeViewModel
import com.uwu.animex.ui.viewmodel.ScheduleViewModel
import java.util.Calendar

@Composable
fun HomeScreen(
    onOpen: (String) -> Unit,
    onMore: (String) -> Unit,
    onPlay: (episodeId: String, title: String, movieId: String?, epIndex: String?) -> Unit = { _, _, _, _ -> },
    onPlayCuplix: (Cuplix) -> Unit = {},
    onOpenManra: (String) -> Unit = {},
    viewModel: HomeViewModel = viewModel(),
    scheduleViewModel: ScheduleViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val scheduleState by scheduleViewModel.state.collectAsStateWithLifecycle()
    val layout by HomeSectionPrefs.layout.collectAsStateWithLifecycle()
    val needsTodaySchedule = HomeSection.Today in layout.order && HomeSection.Today !in layout.hidden
    val displayState =
        if (state is UiState.Ready && needsTodaySchedule && scheduleState is UiState.Loading) {
            UiState.Loading
        } else {
            state
        }
    val listState = rememberLazyListState()
    var historyRefreshTick by remember { mutableStateOf(0) }
    ExpressivePullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            previewCache = null
            CuplixHomeFeed.markStale()
            viewModel.refresh()
            historyRefreshTick++
            if (needsTodaySchedule) scheduleViewModel.refresh()
        },
        errors = viewModel.refreshError,
        modifier = Modifier.fillMaxSize(),
    ) {
        UiStateContent(
            state = displayState,
            onRetry = {
                viewModel.refresh()
                historyRefreshTick++
                if (needsTodaySchedule && scheduleState is UiState.Error) scheduleViewModel.refresh()
            },
            loading = { HomePlaceholder() },
        ) { data ->
            HomeContent(data, layout, historyRefreshTick, scheduleState, listState, onOpen, onMore, onPlay, onPlayCuplix, onOpenManra)
        }
    }
}

@Composable
private fun HomeContent(
    h: HomeData,
    layout: HomeSectionLayout,
    historyRefreshTick: Int,
    scheduleState: UiState<List<Movie>>,
    listState: LazyListState,
    onOpen: (String) -> Unit,
    onMore: (String) -> Unit,
    onPlay: (episodeId: String, title: String, movieId: String?, epIndex: String?) -> Unit,
    onPlayCuplix: (Cuplix) -> Unit,
    onOpenManra: (String) -> Unit,
) {
    val localHistory by History.items.collectAsStateWithLifecycle()
    val animeinUser by UserSession.user.collectAsStateWithLifecycle()
    val animeinLoggedIn by UserSession.loggedIn.collectAsStateWithLifecycle()
    val profileHistory by AnimeinProfileCache.state.collectAsStateWithLifecycle()

    LaunchedEffect(animeinUser?.id, historyRefreshTick) {
        val userId = animeinUser?.id?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        runCatching { AnimeinProfileCache.refreshHistoryMovies(userId) }
    }

    // While logged in, use the AnimeIn account's one-entry-per-anime history.
    // The home endpoint is a temporary account-backed fallback while the profile
    // history endpoint is loading. Local history is only used after logout.
    val accountHistory =
        if (animeinLoggedIn) {
            if (profileHistory.userId == animeinUser?.id && profileHistory.histLoaded) {
                profileHistory.historyMovies
            } else {
                h.history
            }
        } else {
            emptyList()
        }
    val continueSource =
        if (animeinLoggedIn) mergeContinueWatchingHistory(accountHistory, localHistory) else localHistory
    val continueWatching = rememberContinueWatching(continueSource)
    val cuplixFeed by CuplixHomeFeed.state.collectAsStateWithLifecycle()
    val cuplixEnabled by CuplixPrefs.enabled.collectAsStateWithLifecycle()
    val animeinAccountEnabled by AnimeinAccountPrefs.enabled.collectAsStateWithLifecycle()
    val cuplixSeeded = cuplixFeed.baseToken == h.cuplixToken
    val cuplixView =
        if (cuplixSeeded || cuplixFeed.clips.isNotEmpty()) {
            cuplixFeed
        } else {
            CuplixFeedState(clips = h.cuplix.filter(::isCuplixPlayable), hasMore = false)
        }
    val cuplixClips = if (cuplixEnabled) cuplixView.clips else emptyList()
    LaunchedEffect(h.cuplixToken, cuplixFeed.baseToken) {
        if (CuplixHomeFeed.state.value.baseToken != h.cuplixToken) {
            CuplixHomeFeed.seed(h.cuplix, h.cuplixNext, h.cuplixToken, appendToExisting = true)
        }
    }
    val needsInitialCuplix = cuplixEnabled && cuplixView.clips.isEmpty()
    LaunchedEffect(needsInitialCuplix) {
        if (needsInitialCuplix) CuplixHomeFeed.ensureLoaded()
    }
    var fallbackManra by remember { mutableStateOf<List<ManraSummary>>(emptyList()) }
    val manraItems = h.manra.ifEmpty { fallbackManra }
    val needsInitialManra = animeinAccountEnabled && manraItems.isEmpty()
    LaunchedEffect(needsInitialManra) {
        if (needsInitialManra) {
            runSuspendCatching { ManraApi.list(page = 1) }
                .onSuccess { if (it.isNotEmpty()) fallbackManra = it }
        }
    }
    val todayLabel = remember { DAYS[(Calendar.getInstance().get(Calendar.DAY_OF_WEEK) + 5) % 7] }
    val today =
        (scheduleState as? UiState.Ready)
            ?.value
            ?.filter { it.day.equals(todayLabel, true) }
            .orEmpty()

    LazyColumn(
        Modifier.fillMaxSize().appScrollEndHaptic(),
        state = listState,
        contentPadding = PaddingValues(top = 16.dp + LocalTopInset.current, bottom = 8.dp + LocalBottomInset.current),
    ) {
        val previewSource = h.random
            .ifEmpty { h.hot }
            .ifEmpty { h.new }
        if (previewSource.isNotEmpty()) {
            item(key = "preview") {
                val previewList = remember(previewSource) { cachedPreviewList(previewSource) }
                RandomPreviewPager(previewList, onOpen, onPlay)
            }
        }
        layout.order.filterNot { it in layout.hidden }.forEach { entry ->
            when (entry) {
                HomeSection.Cuplix ->
                    if (cuplixEnabled &&
                        (cuplixClips.isNotEmpty() || cuplixView.loadingMore || cuplixView.loadMoreFailed)
                    ) {
                        item(key = "header:Cuplix") {
                            Box(animateItemExpressive()) {
                                SectionHeader("Cuplix", { onMore("cuplix") }, icon = entry.icon)
                            }
                        }
                        item(key = "content:Cuplix") {
                            Box(animateItemExpressive()) {
                                CuplixRow(
                                    clips = cuplixClips,
                                    onPlay = onPlayCuplix,
                                    hasMore = cuplixView.hasMore,
                                    loadingMore = cuplixView.loadingMore,
                                    loadMoreFailed = cuplixView.loadMoreFailed,
                                    onLoadMore = CuplixHomeFeed::loadMore,
                                    onRetryLoadMore = CuplixHomeFeed::retryLoadMore,
                                )
                            }
                        }
                    }

                HomeSection.Manra ->
                    if (animeinAccountEnabled && manraItems.isNotEmpty()) {
                        item(key = "header:Manra") {
                            Box(animateItemExpressive()) {
                                SectionHeader(entry.title, { onMore("manra") }, icon = entry.icon)
                            }
                        }
                        item(key = "content:Manra") {
                            Box(animateItemExpressive()) {
                                ManraRow(manraItems, onOpenManra)
                            }
                        }
                    }

                HomeSection.ContinueWatching -> {
                    val history = continueWatching
                    section(
                        entry.title,
                        entry.icon,
                        history,
                        if (history.isNotEmpty()) {
                            { onMore("history") }
                        } else {
                            null
                        },
                        keepSlot = true,
                    ) {
                        if (layout.cardStyle(entry) == HomeCardStyle.ContinueWatching) {
                            ContinueWatchingRow(
                                history,
                                onOpen,
                                onPlay,
                                onRemove = { movie -> if (!animeinLoggedIn) movie.id?.let(History::remove) },
                                hiddenElements = layout.hiddenElements(entry),
                                style = HomeCardStyle.ContinueWatching,
                                allowRemove = !animeinLoggedIn,
                            )
                        } else {
                            HomeMovieCatalog(
                                history,
                                layout.cardStyle(entry),
                                onOpen,
                                layout.hiddenElements(entry),
                            )
                        }
                    }
                }

                HomeSection.NewEpisodes ->
                    section(entry.title, entry.icon, h.update, { onMore("update") }) {
                        HomeMovieCatalog(h.update, layout.cardStyle(entry), onOpen, layout.hiddenElements(entry), genreAsChip = true)
                    }

                HomeSection.Hot ->
                    section(entry.title, entry.icon, h.hot, { onMore("hot") }) { HomeMovieCatalog(h.hot, layout.cardStyle(entry), onOpen, layout.hiddenElements(entry)) }

                HomeSection.NewTitles ->
                    section(entry.title, entry.icon, h.new, { onMore("new") }) { HomeMovieCatalog(h.new, layout.cardStyle(entry), onOpen, layout.hiddenElements(entry)) }

                HomeSection.Today ->
                    section(entry.title, entry.icon, today, { onMore("today") }, keepSlot = true) {
                        HomeMovieCatalog(today, layout.cardStyle(entry), onOpen, layout.hiddenElements(entry), showTime = true)
                    }

                HomeSection.Waiting ->
                    section(entry.title, entry.icon, h.waiting, { onMore("waiting") }) { HomeMovieCatalog(h.waiting, layout.cardStyle(entry), onOpen, layout.hiddenElements(entry)) }

                HomeSection.Popular ->
                    section(
                        entry.title,
                        entry.icon,
                        h.popular,
                        { onMore("popular") },
                    ) { HomeMovieCatalog(h.popular, layout.cardStyle(entry), onOpen, layout.hiddenElements(entry)) }

                HomeSection.Random ->
                    section(entry.title, entry.icon, h.random, { onMore("random") }) {
                        HomeMovieCatalog(h.random, layout.cardStyle(entry), onOpen, layout.hiddenElements(entry), showRank = entry in layout.cardStyles)
                    }
            }
        }
    }
}

private fun LazyListScope.section(
    title: String,
    icon: ImageVector,
    list: List<Movie>,
    onMoreClick: (() -> Unit)?,
    keepSlot: Boolean = false,
    content: @Composable () -> Unit,
) {
    if (list.isEmpty()) {
        if (keepSlot) {
            item(key = "header:$title") { Spacer(Modifier.height(0.dp)) }
            item(key = "content:$title") { Spacer(Modifier.height(0.dp)) }
        }
        return
    }
    item(key = "header:$title") { Box(animateItemExpressive()) { SectionHeader(title, onMoreClick, icon = icon) } }
    item(key = "content:$title") { Box(animateItemExpressive()) { content() } }
}

private var previewCache: List<Movie>? = null

private fun cachedPreviewList(source: List<Movie>): List<Movie> =
    previewCache ?: source.shuffled().also { previewCache = it }

@Composable
private fun HomeMovieCatalog(
    list: List<Movie>,
    style: HomeCardStyle,
    onOpen: (String) -> Unit,
    hiddenElements: Set<HomeCardElement> = emptySet(),
    showTime: Boolean = false,
    genreAsChip: Boolean = false,
    showRank: Boolean = true,
) {
    when (style) {
        HomeCardStyle.Portrait -> PortraitRow(list, onOpen, showTime = showTime, genreAsChip = genreAsChip, hiddenElements = hiddenElements)
        HomeCardStyle.Trending -> HotBlock(list, onOpen, showRank = showRank, hiddenElements = hiddenElements)
        HomeCardStyle.Popular -> PopularBlock(list, onOpen, hiddenElements)
        HomeCardStyle.NewTitle -> NewTitleRow(list, onOpen, hiddenElements)
        HomeCardStyle.Waiting -> WaitingRow(list, onOpen, hiddenElements)
        HomeCardStyle.ContinueWatching -> ContinueWatchingStyleRow(list, onOpen, hiddenElements)
    }
}
