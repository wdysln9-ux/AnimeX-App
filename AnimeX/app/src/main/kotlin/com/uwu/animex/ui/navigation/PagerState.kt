package com.uwu.animex.ui.navigation

import com.uwu.animex.data.local.Appearance
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlin.math.abs

class MainPagerState(
    val pagerState: PagerState,
    private val coroutineScope: CoroutineScope,
) {
    var selectedPage by mutableIntStateOf(pagerState.currentPage)
        private set

    val swipePosition: Float
        get() = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
            .coerceIn(0f, (pagerState.pageCount - 1).coerceAtLeast(0).toFloat())

    var isNavigating by mutableStateOf(false)
        private set

    private var navJob: Job? = null

    fun animateToPage(targetIndex: Int) {
        if (targetIndex == selectedPage) return

        navJob?.cancel()

        selectedPage = targetIndex
        isNavigating = true

        navJob =
            coroutineScope.launch {
                val myJob = coroutineContext.job
                try {
                    if (Appearance.settings.value.disableNavigationAnimations) {
                        pagerState.scrollToPage(targetIndex)
                        return@launch
                    }
                    pagerState.scroll(MutatePriority.UserInput) {
                        val distance = abs(targetIndex - pagerState.currentPage).coerceAtLeast(2)
                        val duration = 100 * distance + 100
                        val layoutInfo = pagerState.layoutInfo
                        val pageSize = layoutInfo.pageSize + layoutInfo.pageSpacing
                        val currentDistanceInPages =
                            targetIndex - pagerState.currentPage - pagerState.currentPageOffsetFraction
                        val scrollPixels = currentDistanceInPages * pageSize

                        var previousValue = 0f
                        animate(
                            initialValue = 0f,
                            targetValue = scrollPixels,
                            animationSpec = tween(easing = EaseInOut, durationMillis = duration),
                        ) { currentValue, _ ->
                            previousValue += scrollBy(currentValue - previousValue)
                        }
                    }

                    if (pagerState.currentPage != targetIndex) {
                        pagerState.scrollToPage(targetIndex)
                    }
                } finally {
                    if (navJob == myJob) {
                        selectedPage =
                            if (pagerState.currentPage == targetIndex) {
                                targetIndex
                            } else {
                                pagerState.currentPage
                            }
                        isNavigating = false
                    }
                }
            }
    }

    /**
     * Repositions the pager when a tab is inserted before the currently selected
     * logical page (for example, Seasons appearing before Characters).
     */
    fun remapPage(targetIndex: Int) {
        navJob?.cancel()
        selectedPage = targetIndex
        isNavigating = true
        navJob =
            coroutineScope.launch {
                val myJob = coroutineContext.job
                try {
                    pagerState.scrollToPage(targetIndex)
                } finally {
                    if (navJob == myJob) {
                        selectedPage = pagerState.currentPage
                        isNavigating = false
                    }
                }
            }
    }

    fun syncPage() {
        // Follow the pager's current page immediately instead of waiting for
        // the swipe animation to settle, keeping the tab highlight responsive.
        if (!isNavigating && selectedPage != pagerState.currentPage) {
            selectedPage = pagerState.currentPage
        }
    }
}

@Composable
fun rememberMainPagerState(
    pagerState: PagerState,
    coroutineScope: CoroutineScope = rememberCoroutineScope(),
): MainPagerState =
    remember(pagerState, coroutineScope) {
        MainPagerState(pagerState, coroutineScope)
    }
