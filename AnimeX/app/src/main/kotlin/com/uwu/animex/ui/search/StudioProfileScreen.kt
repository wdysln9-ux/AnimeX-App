@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.uwu.animex.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.uwu.animex.data.api.Api
import com.uwu.animex.ui.background.screenContainerColor
import com.uwu.animex.ui.common.AnimatedEmptyState
import com.uwu.animex.ui.common.BlurContentBox
import com.uwu.animex.ui.common.ExpressivePullToRefreshBox
import com.uwu.animex.ui.common.FloatingTopBar
import com.uwu.animex.ui.common.LocalBottomInset
import com.uwu.animex.ui.common.LocalTopInset
import com.uwu.animex.ui.common.PortraitCard
import com.uwu.animex.ui.common.rememberHomeCardScale
import com.uwu.animex.ui.common.rememberHideStats
import com.uwu.animex.ui.theme.rememberBlurBackdrop
import com.uwu.animex.ui.viewmodel.PagedListViewModel

@Composable
fun StudioProfileScreen(
    studio: String,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
) {
    val vm: PagedListViewModel = viewModel(
        key = "studio-profile-$studio",
        factory = PagedListViewModel.factory(
            loader = { page, force ->
                Api.search(studio, page = page, force = force)
                    .filter { it.studio.equals(studio, ignoreCase = true) }
            },
        ),
    )
    val state by vm.state.collectAsStateWithLifecycle()
    val backdrop = rememberBlurBackdrop()
    val scale = rememberHomeCardScale()
    rememberHideStats()
    Scaffold(
        containerColor = screenContainerColor(),
        topBar = {
            FloatingTopBar(
                backdrop = backdrop,
                onBack = onBack,
                title = {
                    Text(studio, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
            )
        },
    ) { padding ->
        BlurContentBox(padding, backdrop) {
            ExpressivePullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = vm::refresh,
                errors = vm.refreshError,
                modifier = Modifier.fillMaxSize(),
            ) {
                when {
                    state.loading && state.items.isEmpty() ->
                        androidx.compose.material3.LoadingIndicator()
                    state.error != null && state.items.isEmpty() ->
                        AnimatedEmptyState(icon = Icons.Outlined.SearchOff, title = state.error.orEmpty())
                    state.items.isEmpty() ->
                        AnimatedEmptyState(icon = Icons.Outlined.SearchOff, title = "Belum ada anime dari studio ini")
                    else ->
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(112.dp * scale),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 12.dp,
                                end = 12.dp,
                                top = 12.dp + LocalTopInset.current,
                                bottom = 16.dp + LocalBottomInset.current,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(state.items, key = { it.id ?: it.title.orEmpty() }) { movie ->
                                PortraitCard(
                                    m = movie,
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    movie.id?.let(onOpen)
                                }
                            }
                            if (state.hasMore) {
                                item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                                    androidx.compose.material3.TextButton(
                                        onClick = { vm.loadMore() },
                                        modifier = Modifier.padding(12.dp),
                                    ) {
                                        Text(if (state.loadingMore) "Memuat…" else "Muat lainnya")
                                    }
                                }
                            }
                        }
                }
            }
        }
    }
}
