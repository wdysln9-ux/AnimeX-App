@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.uwu.animex.ui.main

import android.os.SystemClock

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.uwu.animex.R
import com.uwu.animex.data.anilist.AniList
import com.uwu.animex.data.api.Api
import com.uwu.animex.data.local.AnimeinAccountPrefs
import com.uwu.animex.data.local.Appearance
import com.uwu.animex.data.local.NavigationPrefs
import com.uwu.animex.data.local.NavigationEntry
import com.uwu.animex.data.local.NavigationProfilePrefs
import com.uwu.animex.data.local.NavigationProfileTarget
import com.uwu.animex.data.local.SearchHistory
import com.uwu.animex.data.mal.Mal
import com.uwu.animex.data.mal.MalLibrary
import com.uwu.animex.data.model.Cuplix
import com.uwu.animex.data.tracker.SyncSource
import com.uwu.animex.data.tracker.SyncSourcePref
import com.uwu.animex.notifications.subscription.NotificationHistory
import com.uwu.animex.ui.background.AnimatedBackground
import com.uwu.animex.ui.background.LocalAnimatedBackgroundActive
import com.uwu.animex.ui.background.rememberActiveBackground
import com.uwu.animex.ui.background.screenContainerColor
import com.uwu.animex.ui.anilist.AniListProfileScreen
import com.uwu.animex.ui.bookmark.BookmarkScreen
import com.uwu.animex.ui.common.AnimatedNavIcon
import com.uwu.animex.ui.common.AppBadgedBox
import com.uwu.animex.ui.common.AppMotion
import com.uwu.animex.ui.common.FloatingGlassButton
import com.uwu.animex.ui.common.FloatingTabBarOverlay
import com.uwu.animex.ui.common.LocalBlurBackdrop
import com.uwu.animex.ui.common.LocalBottomInset
import com.uwu.animex.ui.common.LocalMiniPlayerInset
import com.uwu.animex.ui.common.LocalTopInset
import com.uwu.animex.ui.common.PaginatedMovieGrid
import com.uwu.animex.ui.common.UiState
import com.uwu.animex.ui.common.floatingTabBarSpace
import com.uwu.animex.ui.common.floatingTopBarSpace
import com.uwu.animex.ui.common.hapticClick
import com.uwu.animex.ui.common.rememberHapticAction
import com.uwu.animex.ui.common.stableNavBarBottomPadding
import com.uwu.animex.ui.common.stableStatusBarTopPadding
import com.uwu.animex.ui.home.HomeScreen
import com.uwu.animex.ui.navigation.rememberMainPagerState
import com.uwu.animex.ui.profile.AccountAvatar
import com.uwu.animex.ui.profile.AnimeinProfileScreen
import com.uwu.animex.ui.schedule.ScheduleScreen
import com.uwu.animex.ui.schedule.rememberNewReleaseCount
import com.uwu.animex.ui.search.ExploreScreen
import com.uwu.animex.ui.search.SearchHistoryList
import com.uwu.animex.ui.theme.GlassStyle
import com.uwu.animex.ui.theme.LocalWindowLayoutInfo
import com.uwu.animex.ui.theme.barGlass
import com.uwu.animex.ui.theme.isProgressiveBlurActive
import com.uwu.animex.ui.theme.progressiveBlurEffect
import com.uwu.animex.ui.theme.rememberBlurBackdrop
import com.uwu.animex.ui.theme.resolveGlassStyle
import com.uwu.animex.ui.theme.topScrim
import com.uwu.animex.ui.viewmodel.BookmarkViewModel
import com.uwu.animex.ui.viewmodel.ExploreViewModel
import com.uwu.animex.ui.viewmodel.ExploreViewModels
import com.uwu.animex.ui.viewmodel.HomeViewModel
import com.uwu.animex.ui.viewmodel.ScheduleViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.layerBackdrop

private data class NavItem(
    val entry: NavigationEntry,
    val tabIndex: Int = -1,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val useAccountAvatar: Boolean = false,
    val avatarTarget: NavigationProfileTarget? = null,
)

private const val SCHEDULE_TAB = 1

private const val BOOKMARK_TAB = 3

private val MAIN_FADE_EXTRA = 16.dp

@Composable
private fun rememberNavItems(): List<NavItem> =
    listOf(
        NavItem(NavigationEntry.Home, 0, stringResource(R.string.nav_home), Icons.Outlined.Home, Icons.Filled.Home),
        NavItem(NavigationEntry.Schedule, 1, stringResource(R.string.nav_schedule), Icons.Outlined.DateRange, Icons.Filled.DateRange),
        NavItem(NavigationEntry.Explore, 2, stringResource(R.string.nav_explore), Icons.Outlined.Explore, Icons.Filled.Explore),
        NavItem(
            NavigationEntry.Bookmark, 3,
            stringResource(R.string.nav_bookmark),
            Icons.Outlined.BookmarkBorder,
            Icons.Filled.Bookmark,
        ),
    )

private const val PRELOAD_HOME_TIMEOUT_MS = 3_000L

private var coldStartRevalidated = false

@Composable
private fun NavIcon(
    item: NavItem,
    selected: Boolean,
    badge: Int,
) {
    AppBadgedBox(count = badge) {
        if (item.useAccountAvatar) {
            AnimatedNavIcon(selected = selected) {
                AccountAvatar(size = 24.dp, selected = selected, target = item.avatarTarget)
            }
        } else {
            AnimatedNavIcon(selected, item.icon, item.label, selectedIcon = item.selectedIcon)
        }
    }
}

@Composable
private fun PreloadTabData(syncSource: SyncSource): Int {
    val homeVm: HomeViewModel = viewModel()
    var preloadOthers by remember { mutableStateOf(false) }
    LaunchedEffect(homeVm) {
        withTimeoutOrNull(PRELOAD_HOME_TIMEOUT_MS) { homeVm.state.first { it !is UiState.Loading } }
        preloadOthers = true
    }
    var newReleases = 0
    if (preloadOthers) {
        val scheduleVm: ScheduleViewModel = viewModel()
        newReleases = rememberNewReleaseCount(scheduleVm)
        val exploreVm: ExploreViewModel = viewModel(factory = ExploreViewModels.exploreFactory())
        val bookmarkVm: BookmarkViewModel = viewModel()
        LaunchedEffect(syncSource) { bookmarkVm.refresh() }
        LaunchedEffect(Unit) {
            if (coldStartRevalidated) return@LaunchedEffect
            coldStartRevalidated = true
            homeVm.revalidate()
            scheduleVm.revalidate()
            exploreVm.revalidate()
            bookmarkVm.revalidate()
        }
    }
    return newReleases
}

@Composable
fun MainScreen(
    onOpen: (String) -> Unit,
    onMore: (String) -> Unit,
    onFilter: (kind: String, id: String, title: String) -> Unit = { _, _, _ -> },
    onOpenCategory: () -> Unit = {},
    onOpenStudio: () -> Unit = {},
    onOpenYear: () -> Unit = {},
    onOpenType: () -> Unit = {},
    onOpenExploreChar: () -> Unit = {},
    onOpenCharTalk: (npcId: String, npcName: String, npcImage: String) -> Unit = { _, _, _ -> },
    onPlay: (episodeId: String, title: String, movieId: String?, epIndex: String?) -> Unit = { _, _, _, _ -> },
    onPlayCuplix: (Cuplix) -> Unit = {},
    onOpenManra: (String) -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenNavigationProfile: () -> Unit = {},
    onOpenAnimeinLogin: () -> Unit = {},
    onOpenAnimeinFavorites: () -> Unit = {},
    onOpenAnimeinHistory: () -> Unit = {},
    onOpenAnimeinCuplix: () -> Unit = {},
    onOpenAnimeinWaifu: () -> Unit = {},
    isNavigationProfileActive: Boolean = false,
    requestedMainTab: Int = -1,
    onMainTabRequestConsumed: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenGlobalChat: () -> Unit = {},
    onOpenNobar: () -> Unit = {},
    onOpenUpdate: () -> Unit = {},
    isAtRoot: Boolean = true,
) {
    val tabStateHolder = rememberSaveableStateHolder()
    val malLoggedIn by Mal.loggedIn.collectAsStateWithLifecycle()
    val aniListLoggedIn by AniList.loggedIn.collectAsStateWithLifecycle()
    val syncPref by SyncSourcePref.source.collectAsStateWithLifecycle()
    val syncSource = SyncSourcePref.effective(syncPref, malLoggedIn, aniListLoggedIn)

    val newReleases = PreloadTabData(syncSource)
    val animeinAccountEnabled by AnimeinAccountPrefs.enabled.collectAsStateWithLifecycle()
    val historyCount = NotificationHistory.items
        .collectAsStateWithLifecycle()
        .value.size
    LaunchedEffect(malLoggedIn) {
        if (malLoggedIn) MalLibrary.refresh()
    }

    val textFieldState = rememberTextFieldState()
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    val searchExpandHaptic = rememberHapticAction()
    LaunchedEffect(searchExpanded) {
        if (searchExpanded) {
            searchExpandHaptic()
        }
    }
    val statusBarTop = stableStatusBarTopPadding()
    val estimatedBarHeight = floatingTopBarSpace()
    var query by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }.collect {
            if (it.isBlank() || (query.isNotBlank() && it.trim() != query)) {
                query = ""
            }
        }
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    fun closeSearch() {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        textFieldState.clearText()
        query = ""
        searchExpanded = false
    }

    fun submit(text: String) {
        val q = text.trim()
        if (q.isEmpty()) return
        query = q
        SearchHistory.record(q)
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    fun clearSearch() {
        textFieldState.clearText()
        query = ""
    }

    val hasSearchText = textFieldState.text.isNotEmpty() || query.isNotBlank()

    BackHandler(
        enabled = isAtRoot && hasSearchText && !searchExpanded,
    ) { clearSearch() }

    BackHandler(
        enabled = isAtRoot && searchExpanded,
    ) { closeSearch() }

    val renderExpandedSearchContent: @Composable (FocusRequester) -> Unit = { pillFocusRequester ->
        val searchSubmitHaptic = rememberHapticAction()
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        pillFocusRequester.requestFocus()
                        keyboardController?.show()
                    },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = hapticClick { closeSearch() },
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.str_back),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            BasicTextField(
                state = textFieldState,
                modifier =
                    Modifier
                        .weight(1f)
                        .padding(start = 4.dp, end = if (hasSearchText) 4.dp else 12.dp)
                        .focusRequester(pillFocusRequester),
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                onKeyboardAction = {
                    searchSubmitHaptic()
                    submit(textFieldState.text.toString())
                },
                lineLimits = TextFieldLineLimits.SingleLine,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                decorator = { innerTextField ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (textFieldState.text.isEmpty()) {
                            Text(
                                stringResource(R.string.search_placeholder),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        innerTextField()
                    }
                },
            )
            if (hasSearchText) {
                IconButton(
                    onClick = hapticClick { clearSearch() },
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(
                        Icons.Outlined.Close,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }

    // Keep the main destination menu in the same floating bottom position as anime tabs.
    // NavigationRail on wide/landscape layouts placed Home, Explore, etc. halfway down the left edge.
    val landscape = false
    val baseNav = rememberNavItems()
    val navigationLayout by NavigationPrefs.layout.collectAsStateWithLifecycle()
    val followSwipe by NavigationPrefs.followSwipe.collectAsStateWithLifecycle()
    val mainPageSwipeEnabled by NavigationPrefs.mainPageSwipeEnabled.collectAsStateWithLifecycle()
    val showScheduleBadge by NavigationPrefs.showScheduleBadge.collectAsStateWithLifecycle()
    val profileTarget by NavigationProfilePrefs.target.collectAsStateWithLifecycle()
    val navItems = navigationLayout.order
        .filter { it !in navigationLayout.hidden }
        .filter { it != NavigationEntry.GlobalChat || animeinAccountEnabled }
        .mapNotNull { entry ->
            when (entry) {
                NavigationEntry.Home, NavigationEntry.Schedule, NavigationEntry.Explore, NavigationEntry.Bookmark ->
                    baseNav.firstOrNull { it.entry == entry }
                NavigationEntry.Search -> NavItem(entry, label = "Cari", icon = Icons.Outlined.Search, selectedIcon = Icons.Outlined.Search)
                NavigationEntry.Profile -> NavItem(
                    entry = entry,
                    tabIndex = 4,
                    label = if (profileTarget == NavigationProfileTarget.ANILIST) "AniList" else "Animein",
                    icon = Icons.Outlined.AccountCircle,
                    selectedIcon = Icons.Filled.AccountCircle,
                    useAccountAvatar = true,
                    avatarTarget = profileTarget,
                )
                NavigationEntry.GlobalChat -> NavItem(entry, label = stringResource(R.string.nav_global_chat), icon = Icons.Outlined.Forum, selectedIcon = Icons.Outlined.Forum)
                NavigationEntry.Nobar -> NavItem(entry, label = "Nobar", icon = Icons.Outlined.PlayCircleOutline, selectedIcon = Icons.Outlined.PlayCircleOutline)
                NavigationEntry.Notifications -> NavItem(entry, label = stringResource(R.string.nav_notifications), icon = Icons.Outlined.Notifications, selectedIcon = Icons.Outlined.Notifications)
                NavigationEntry.Settings -> NavItem(entry, label = stringResource(R.string.nav_settings), icon = Icons.Outlined.Settings, selectedIcon = Icons.Outlined.Settings)
            }
        }
    val topNavItems = navItems.filter { it.entry in navigationLayout.top }
    val bottomNavItems = navItems.filterNot { it.entry in navigationLayout.top }
    // Reserve the full toolbar lane from the first composition. Previously this
    // depended on a search-toolbar size callback, so cold start used only the
    // status-bar inset and let page content slide underneath the top bar.
    val baseTopInset = if (landscape) 0.dp else estimatedBarHeight
    // Top-positioned entries are actions in the existing top toolbar, not a second bar.
    val topInset = baseTopInset
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { baseNav.size + 1 })
    val mainPagerState = rememberMainPagerState(pagerState)
    val currentPage = mainPagerState.pagerState.currentPage
    LaunchedEffect(currentPage, pagerState.isScrollInProgress) {
        mainPagerState.syncPage()
    }
    val tab = mainPagerState.selectedPage
    val selectTab: (Int) -> Unit = { i ->
        if (i in 0..baseNav.size && i != tab) mainPagerState.animateToPage(i)
        if (query.isNotBlank()) clearSearch()
    }
    var lastExploreClickAt by remember { mutableStateOf(0L) }
    val selectNavigationItem: (Int) -> Unit = { index ->
        navItems.getOrNull(index)?.let { item ->
            when (item.entry) {
                NavigationEntry.Search -> { searchExpanded = true }
                NavigationEntry.Explore -> {
                    val now = SystemClock.elapsedRealtime()
                    val isDoubleClick = lastExploreClickAt != 0L && now - lastExploreClickAt <= 650L
                    lastExploreClickAt = if (isDoubleClick) 0L else now
                    if (isDoubleClick) {
                        searchExpanded = true
                    } else {
                        selectTab(item.tabIndex)
                    }
                }
                NavigationEntry.Home, NavigationEntry.Schedule, NavigationEntry.Bookmark ->
                    selectTab(item.tabIndex)
                NavigationEntry.Profile -> selectTab(item.tabIndex)
                NavigationEntry.GlobalChat -> onOpenGlobalChat()
                NavigationEntry.Nobar -> onOpenNobar()
                NavigationEntry.Notifications -> onOpenNotifications()
                NavigationEntry.Settings -> onOpenProfile()
            }
        }
    }
    LaunchedEffect(requestedMainTab) {
        if (requestedMainTab in 0 until baseNav.size) {
            mainPagerState.animateToPage(requestedMainTab)
            onMainTabRequestConsumed()
        }
    }

    val tabBackEventState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = tabBackEventState,
        isBackEnabled = isAtRoot && !searchExpanded && !hasSearchText && tab != 0,
        onBackCompleted = { selectTab(0) },
    )

    val backdrop = rememberBlurBackdrop()
    val appearance by Appearance.settings.collectAsStateWithLifecycle()
    Scaffold(containerColor = screenContainerColor()) { _ ->
        val navBottomInset = if (landscape) 0.dp else stableNavBarBottomPadding() + 8.dp
        val bottomInset = (if (landscape || bottomNavItems.isEmpty()) 0.dp else floatingTabBarSpace() + 8.dp) + LocalMiniPlayerInset.current
        Row(Modifier.fillMaxSize()) {
            if (landscape) {
                NavigationRail(
                    containerColor = Color.Transparent,
                ) {
                    Column(
                        Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        navItems.forEachIndexed { i, item ->
                            val selected = item.tabIndex >= 0 && tab == item.tabIndex
                            NavigationRailItem(
                                selected = selected,
                                onClick = hapticClick { selectNavigationItem(i) },
                                icon = {
                                    when (item.entry) {
                                        NavigationEntry.Notifications -> AppBadgedBox(count = historyCount) {
                                            NavIcon(item, selected, 0)
                                        }
                                        NavigationEntry.Schedule -> NavIcon(item, selected, if (showScheduleBadge) newReleases else 0)
                                        else -> NavIcon(item, selected, 0)
                                    }
                                },
                                label = { Text(item.label) },
                            )
                        }
                    }
                }
            }

            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .then(
                        if (landscape) {
                            Modifier.windowInsetsPadding(
                                WindowInsets.safeDrawing.only(
                                    WindowInsetsSides.Top + WindowInsetsSides.End + WindowInsetsSides.Bottom,
                                ),
                            )
                        } else {
                            Modifier
                        },
                    ),
            ) {
                CompositionLocalProvider(
                    LocalTopInset provides topInset,
                    LocalBottomInset provides bottomInset,
                    LocalBlurBackdrop provides (if (!landscape) backdrop else null),
                ) {
                    val renderBackdropBg = !landscape && backdrop != null && LocalAnimatedBackgroundActive.current
                    Box(
                        Modifier
                            .fillMaxSize()
                            .then(if (!landscape && backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
                    ) {
                        if (renderBackdropBg) {
                            AnimatedBackground(
                                type = rememberActiveBackground(),
                                enableParallax = appearance.backgroundParallax,
                            )
                        }
                        androidx.compose.animation.AnimatedVisibility(
                            visible = !searchExpanded,
                            enter =
                                fadeIn(tween(220, delayMillis = 60, easing = LinearOutSlowInEasing)) +
                                    scaleIn(tween(280, easing = AppMotion.EaseOutQuint), initialScale = 0.96f),
                            exit =
                                fadeOut(tween(110, easing = FastOutLinearInEasing)) +
                                    scaleOut(tween(180, easing = FastOutLinearInEasing), targetScale = 0.96f),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            HorizontalPager(
                                state = mainPagerState.pagerState,
                                userScrollEnabled = mainPageSwipeEnabled,
                                overscrollEffect = null,
                                beyondViewportPageCount = 1,
                                modifier = Modifier.fillMaxSize(),
                            ) { currentTab ->
                                tabStateHolder.SaveableStateProvider(key = currentTab) {
                                    when (currentTab) {
                                        0 -> HomeScreen(onOpen, onMore, onPlay, onPlayCuplix, onOpenManra)
                                        1 -> ScheduleScreen(onOpen)
                                        2 ->
                                            ExploreScreen(
                                                onFilter = onFilter,
                                                onOpen = onOpen,
                                                onOpenCategory = onOpenCategory,
                                                onOpenStudio = onOpenStudio,
                                                onOpenYear = onOpenYear,
                                                onOpenType = onOpenType,
                                                onOpenExploreChar = onOpenExploreChar,
                                                onOpenCharTalk = onOpenCharTalk,
                                                onOpenSearch = { searchExpanded = true },
                                            )
                                        3 -> BookmarkScreen(onOpen)
                                        else -> {
                                            if (profileTarget == NavigationProfileTarget.ANILIST) {
                                                AniListProfileScreen(
                                                    onBack = { selectTab(0) },
                                                    onOpenDetail = onOpen,
                                                    embeddedInMain = true,
                                                )
                                            } else {
                                                AnimeinProfileScreen(
                                                    onBack = { selectTab(0) },
                                                    onLogin = onOpenAnimeinLogin,
                                                    onOpenFavorites = onOpenAnimeinFavorites,
                                                    onOpenHistory = onOpenAnimeinHistory,
                                                    onOpenCuplix = onOpenAnimeinCuplix,
                                                    onOpenWaifu = onOpenAnimeinWaifu,
                                                    embeddedInMain = true,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        androidx.compose.animation.AnimatedVisibility(
                            visible = searchExpanded,
                            enter =
                                fadeIn(tween(220, delayMillis = 50, easing = LinearOutSlowInEasing)) +
                                    slideInVertically(tween(280, easing = AppMotion.EaseOutQuint)) { it / 16 },
                            exit =
                                fadeOut(tween(110, easing = FastOutLinearInEasing)) +
                                    slideOutVertically(tween(180, easing = FastOutLinearInEasing)) { it / 16 },
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            val motionScheme = MaterialTheme.motionScheme
                            AnimatedContent(
                                targetState = query.isNotBlank(),
                                transitionSpec = { AppMotion.crossfade(motionScheme) },
                                label = "search-body",
                                modifier = Modifier.fillMaxSize(),
                            ) { showingResults ->
                                if (showingResults) {
                                    CompositionLocalProvider(
                                        LocalTopInset provides (if (landscape) 72.dp else topInset),
                                        LocalBottomInset provides (navBottomInset + LocalMiniPlayerInset.current),
                                    ) {
                                        PaginatedMovieGrid(
                                            loadKey = "search" to query,
                                            loader = { page, force -> Api.search(query, page = page, force = force) },
                                            onOpen = onOpen,
                                        )
                                    }
                                } else {
                                    SearchHistoryList(
                                        typed = textFieldState.text.toString(),
                                        onPick = {
                                            textFieldState.setTextAndPlaceCursorAtEnd(it)
                                            submit(it)
                                        },
                                        onFill = { textFieldState.setTextAndPlaceCursorAtEnd(it) },
                                        onOpenSuggestion = { movie ->
                                            val id = movie.id
                                            if (id.isNullOrBlank()) {
                                                val t = movie.title.orEmpty()
                                                textFieldState.setTextAndPlaceCursorAtEnd(t)
                                                submit(t)
                                            } else {
                                                movie.title?.let { SearchHistory.record(it) }
                                                onOpen(id)
                                            }
                                        },
                                        topContentPadding = if (landscape) 72.dp else topInset + 8.dp,
                                    )
                                }
                            }
                        }
                    }
                }

                if (!landscape && searchExpanded) {
                    val searchGlassStyle = resolveGlassStyle(backdrop, appearance.barEffect)
                    val portraitFocusRequester = remember { FocusRequester() }
                    LaunchedEffect(searchExpanded) {
                        if (searchExpanded && query.isBlank()) {
                            portraitFocusRequester.requestFocus()
                            keyboardController?.show()
                        }
                    }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = statusBarTop + 8.dp)
                            .padding(horizontal = 16.dp),
                    ) {
                        Row(
                            modifier =
                                Modifier
                                    .align(Alignment.CenterEnd)
                                    .height(56.dp)
                                    .barGlass(
                                        style = searchGlassStyle,
                                        backdrop = backdrop,
                                        shape = CircleShape,
                                        container = MaterialTheme.colorScheme.surfaceContainer,
                                        drawFlatBackground = true,
                                    ).clip(CircleShape)
                                    .animateContentSize(
                                        animationSpec =
                                            tween(
                                                durationMillis = AppMotion.AOIGRAM_TOOLBAR_MS,
                                                easing = AppMotion.EaseOutQuint,
                                            ),
                                        alignment = Alignment.CenterEnd,
                                    ).then(if (searchExpanded) Modifier.fillMaxWidth() else Modifier)
                                    .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            renderExpandedSearchContent(portraitFocusRequester)
                        }
                    }
                } else if (landscape && searchExpanded) {
                    val landscapeFocusRequester = remember { FocusRequester() }
                    LaunchedEffect(Unit) {
                        landscapeFocusRequester.requestFocus()
                        keyboardController?.show()
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, start = 16.dp, end = 16.dp)
                            .height(56.dp)
                            .barGlass(
                                style = GlassStyle.Flat,
                                backdrop = null,
                                shape = CircleShape,
                                container = MaterialTheme.colorScheme.surfaceContainer,
                                drawFlatBackground = true,
                            ).clip(CircleShape)
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        renderExpandedSearchContent(landscapeFocusRequester)
                    }
                }

                if (!landscape && topNavItems.isNotEmpty()) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !searchExpanded,
                        enter = fadeIn(tween(200, delayMillis = 80, easing = LinearOutSlowInEasing)) +
                            scaleIn(tween(260, easing = AppMotion.EaseOutQuint), initialScale = 0.96f),
                        exit = fadeOut(tween(120, easing = FastOutLinearInEasing)) +
                            scaleOut(tween(180, easing = FastOutLinearInEasing), targetScale = 0.96f),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        val topGlassStyle = resolveGlassStyle(backdrop, appearance.barEffect)
                        // Anchor the actions to the same top-right toolbar lane used by AnimeX.
                        Box(Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = statusBarTop + 8.dp, end = 16.dp)
                                    .height(56.dp)
                                    .barGlass(
                                        style = topGlassStyle,
                                        backdrop = backdrop,
                                        shape = CircleShape,
                                        container = MaterialTheme.colorScheme.surfaceContainer,
                                        drawFlatBackground = true,
                                    )
                                    .clip(CircleShape)
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                topNavItems.forEach { item ->
                                    IconButton(
                                        onClick = hapticClick { selectNavigationItem(navItems.indexOf(item)) },
                                        shapes = IconButtonDefaults.shapes(),
                                    ) {
                                        val selected = item.tabIndex >= 0 && tab == item.tabIndex
                                        when (item.entry) {
                                            NavigationEntry.Notifications -> AppBadgedBox(count = historyCount) {
                                                NavIcon(item, selected, 0)
                                            }
                                            NavigationEntry.Schedule -> NavIcon(item, selected, if (showScheduleBadge) newReleases else 0)
                                            else -> NavIcon(item, selected, 0)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (!landscape && bottomNavItems.isNotEmpty()) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !searchExpanded,
                        enter = fadeIn(tween(200, delayMillis = 60, easing = LinearOutSlowInEasing)) +
                            slideInVertically(tween(260, easing = AppMotion.EaseOutQuint)) { it / 3 },
                        exit = fadeOut(tween(120, easing = FastOutLinearInEasing)) +
                            slideOutVertically(tween(180, easing = FastOutLinearInEasing)) { it / 3 },
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        // AnimatedVisibility is not a BoxScope parent. Give the
                        // overlay a real full-screen Box so its bottom/center
                        // alignment modifiers are applied by the actual parent.
                        Box(Modifier.fillMaxSize()) {
                            FloatingTabBarOverlay(
                                items = bottomNavItems,
                                selectedIndex = { bottomNavItems.indexOfFirst { it.tabIndex == tab }.coerceAtLeast(0) },
                                selectedPosition = if (followSwipe) {
                                    {
                                        val pagePosition = mainPagerState.swipePosition
                                        val indexedItems = bottomNavItems.mapIndexedNotNull { index, item ->
                                            if (item.tabIndex >= 0) index to item.tabIndex.toFloat() else null
                                        }.sortedBy { it.second }
                                        val before = indexedItems.lastOrNull { it.second <= pagePosition }
                                        val after = indexedItems.firstOrNull { it.second >= pagePosition }
                                        when {
                                            before == null -> after?.first?.toFloat() ?: 0f
                                            after == null -> before.first.toFloat()
                                            before.second == after.second -> before.first.toFloat()
                                            else -> {
                                                val fraction = ((pagePosition - before.second) /
                                                    (after.second - before.second)).coerceIn(0f, 1f)
                                                before.first + (after.first - before.first) * fraction
                                            }
                                        }
                                    }
                                } else null,
                                onSelected = { i -> bottomNavItems.getOrNull(i)?.let { selectNavigationItem(navItems.indexOf(it)) } },
                            backdrop = backdrop,
                            fadeExtra = MAIN_FADE_EXTRA,
                            atTop = false,
                            topOffset = topInset + 8.dp,
                            label = { it.label },
                            icon = { item, _ ->
                                val selected = item.tabIndex >= 0 && tab == item.tabIndex
                                when (item.entry) {
                                    NavigationEntry.Notifications -> AppBadgedBox(count = historyCount) { NavIcon(item, selected, 0) }
                                    NavigationEntry.Schedule -> NavIcon(item, selected, if (showScheduleBadge) newReleases else 0)
                                    else -> NavIcon(item, selected, 0)
                                }
                            },
                            )
                        }
                    }
                }
            }
        }
    }
}
