@file:OptIn(ExperimentalMaterial3Api::class)

package com.uwu.animex.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CommentsDisabled
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.VerticalAlignTop
import androidx.compose.material.icons.outlined.VerticalAlignBottom
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uwu.animex.R
import com.uwu.animex.data.local.AnimeinAccountPrefs
import com.uwu.animex.data.local.AppStrings
import com.uwu.animex.data.local.Appearance
import com.uwu.animex.data.local.CuplixPrefs
import com.uwu.animex.data.local.HomeSection
import com.uwu.animex.data.local.HomeCardStyle
import com.uwu.animex.data.local.HomeCardElement
import com.uwu.animex.data.local.defaultHomeCardStyle
import com.uwu.animex.data.local.HomeSectionPrefs
import com.uwu.animex.data.local.NavigationPrefs
import com.uwu.animex.data.local.NavigationEntry
import com.uwu.animex.data.local.NavigationProfilePrefs
import com.uwu.animex.data.local.NavigationProfileTarget
import com.uwu.animex.ui.common.AppModalBottomSheet
import com.uwu.animex.ui.common.ShapedIconBadge
import com.uwu.animex.ui.common.SheetItemSurface
import com.uwu.animex.ui.common.SheetOptionItem
import com.uwu.animex.ui.common.animateItemExpressive
import com.uwu.animex.ui.common.groupedItemShape
import com.uwu.animex.ui.common.hapticClick
import com.uwu.animex.ui.home.icon
import com.uwu.animex.ui.theme.HOME_CARD_SCALE_MAX
import com.uwu.animex.ui.theme.HOME_CARD_SCALE_MIN
import com.uwu.animex.ui.theme.HOME_CARD_SCALE_STEP
import com.uwu.animex.ui.theme.coerceToHomeCardScale
import com.uwu.animex.ui.theme.toUiScalePercent

@Composable
internal fun HomeGroup() {
    val cs = MaterialTheme.colorScheme
    val settings by Appearance.settings.collectAsStateWithLifecycle()
    val layout by HomeSectionPrefs.layout.collectAsStateWithLifecycle()
    val cuplixEnabled by CuplixPrefs.enabled.collectAsStateWithLifecycle()
    val animeinAccountEnabled by AnimeinAccountPrefs.enabled.collectAsStateWithLifecycle()
    var showSheet by rememberSaveable { mutableStateOf(false) }
    var showNavigationSheet by rememberSaveable { mutableStateOf(false) }
    var showCardScaleDialog by rememberSaveable { mutableStateOf(false) }
    val itemCount = 8

    SettingGroup(
        icon = Icons.Outlined.Dashboard,
        title = stringResource(R.string.settings_home_content),
        initiallyExpanded = false,
    ) {
        PrefItem(
            icon = Icons.Outlined.ViewAgenda,
            title = stringResource(R.string.settings_home_reorder),
            subtitle =
                stringResource(
                    if (layout.isDefault) {
                        R.string.settings_home_reorder_default
                    } else {
                        R.string.settings_home_reorder_custom
                    },
                ),
            shape = itemShape(0, itemCount),
            container = itemContainer(),
            content = cs.onSurface,
            onClick = { showSheet = true },
            badge = cs.primary,
            badgeTint = cs.onPrimary,
        )
        PrefItem(
            icon = Icons.Outlined.ViewCarousel,
            title = AppStrings.get(R.string.str_poster_size),
            subtitle = AppStrings.get(R.string.fmt_of_default_size, settings.homeCardScale.toUiScalePercent()),
            shape = itemShape(1, itemCount),
            container = itemContainer(),
            content = cs.onSurface,
            badge = cs.primary,
            badgeTint = cs.onPrimary,
            onClick = { showCardScaleDialog = true },
        )
        SwitchItem(
            icon = Icons.Outlined.Tag,
            title = AppStrings.get(R.string.str_compact_numbers),
            subtitle = AppStrings.get(R.string.str_shorten_view_and_favorite_counts_e),
            shape = itemShape(2, itemCount),
            checked = settings.compactNumbers,
            enabled = true,
            onChange = Appearance::setCompactNumbers,
        )
        SwitchItem(
            icon = Icons.Outlined.VisibilityOff,
            title = AppStrings.get(R.string.str_hide_views_favorites),
            subtitle = AppStrings.get(R.string.str_hide_view_and_favorite_counts_on),
            shape = itemShape(3, itemCount),
            checked = settings.hideStats,
            enabled = true,
            onChange = Appearance::setHideStats,
        )
        SwitchItem(
            icon = Icons.Outlined.PlayCircleOutline,
            title = stringResource(R.string.settings_home_disable_cuplix),
            subtitle = stringResource(R.string.settings_home_disable_cuplix_subtitle),
            shape = itemShape(4, itemCount),
            checked = !cuplixEnabled,
            enabled = true,
            onChange = { CuplixPrefs.setEnabled(!it) },
        )
        SwitchItem(
            icon = Icons.Outlined.CommentsDisabled,
            title = stringResource(R.string.settings_disable_animein_account),
            subtitle = stringResource(R.string.settings_disable_animein_account_subtitle),
            shape = itemShape(5, itemCount),
            checked = !animeinAccountEnabled,
            enabled = true,
            onChange = { AnimeinAccountPrefs.setEnabled(!it) },
        )
        SwitchItem(
            icon = Icons.Outlined.ViewAgenda,
            title = "Hilangkan kartu",
            subtitle = "Satukan latar dengan background dan hilangkan padding wadah kartu",
            shape = itemShape(6, itemCount),
            checked = layout.flatCards,
            enabled = true,
            onChange = HomeSectionPrefs::setFlatCards,
        )
        PrefItem(
            icon = Icons.Outlined.Tune,
            title = "Atur navigasi",
            subtitle = "Atur tombol, urutan, dan posisi navigasi",
            shape = itemShape(7, itemCount),
            container = itemContainer(),
            content = cs.onSurface,
            onClick = { showNavigationSheet = true },
            badge = cs.primary,
            badgeTint = cs.onPrimary,
        )
    }


    if (showSheet) {
        HomeSectionSheet(onDismiss = { showSheet = false })
    }
    if (showNavigationSheet) {
        NavigationSettingsSheet(onDismiss = { showNavigationSheet = false })
    }

    if (showCardScaleDialog) {
        LiveScaleDialog(
            icon = Icons.Outlined.ViewCarousel,
            title = AppStrings.get(R.string.str_poster_size),
            description =
                AppStrings.get(R.string.str_adjust_card_width_in_home_rows) +
                    AppStrings.get(R.string.str_changes_preview_live_as_you_drag),
            currentScale = settings.homeCardScale,
            min = HOME_CARD_SCALE_MIN,
            max = HOME_CARD_SCALE_MAX,
            step = HOME_CARD_SCALE_STEP,
            coerce = { it.coerceToHomeCardScale() },
            onApply = Appearance::setHomeCardScale,
            onDismiss = { showCardScaleDialog = false },
        )
    }
}

@Composable
private fun HomeSectionSheet(onDismiss: () -> Unit) {
    val layout by HomeSectionPrefs.layout.collectAsStateWithLifecycle()
    val cuplixEnabled by CuplixPrefs.enabled.collectAsStateWithLifecycle()
    val animeinAccountEnabled by AnimeinAccountPrefs.enabled.collectAsStateWithLifecycle()
    val sections =
        remember(layout.order, cuplixEnabled, animeinAccountEnabled) {
            layout.order.filter {
                (it != HomeSection.Cuplix || cuplixEnabled) &&
                    (it != HomeSection.Manra || animeinAccountEnabled)
            }
        }
    var styleSection by rememberSaveable { mutableStateOf<HomeSection?>(null) }
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )

    AppModalBottomSheet(
        modifier = Modifier.statusBarsPadding(),
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        LazyColumn(Modifier.weight(1f, fill = false)) {
            itemsIndexed(sections, key = {
                _,
                section,
                ->
                section.key
            }, contentType = { _, _ -> "section" }) { index, section ->
                HomeSectionRow(
                    section = section,
                    index = index,
                    sections = sections,
                    hidden = layout.hidden,
                    cardStyle = layout.cardStyle(section),
                    onStyleClick = { styleSection = section },
                    modifier = animateItemExpressive(),
                )
            }
            if (!layout.isDefault) {
                item(key = "reset") {
                    Column(animateItemExpressive().padding(top = 12.dp)) {
                        SheetOptionItem(
                            index = 0,
                            count = 1,
                            icon = Icons.Outlined.RestartAlt,
                            label = stringResource(R.string.settings_home_reset_default),
                            selected = false,
                            onClick = HomeSectionPrefs::reset,
                        )
                    }
                }
            }
            item(key = "bottom") { Spacer(Modifier.height(24.dp)) }
        }
    }
    styleSection?.let { section ->
        HomeCardStyleSheet(
            section = section,
            selected = layout.cardStyle(section),
            hiddenElements = layout.hiddenElements(section),
            onSelect = { HomeSectionPrefs.setCardStyle(section, it) },
            onElementToggle = { element, hidden -> HomeSectionPrefs.setCardElementHidden(section, element, hidden) },
            onDismiss = { styleSection = null },
        )
    }
}

@Composable
private fun HomeSectionRow(
    section: HomeSection,
    index: Int,
    sections: List<HomeSection>,
    hidden: Set<HomeSection>,
    cardStyle: HomeCardStyle,
    onStyleClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val count = sections.size
    val cs = MaterialTheme.colorScheme
    val moveUp = hapticClick { HomeSectionPrefs.move(section, -1, sections) }
    val moveDown = hapticClick { HomeSectionPrefs.move(section, 1, sections) }
    SheetItemSurface(
        shape = groupedItemShape(index, count),
        modifier = modifier,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ShapedIconBadge(icon = section.icon)
            Text(
                section.title,
                modifier = Modifier.weight(1f).padding(start = 16.dp),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Normal,
                color = cs.onSurface,
            )
            IconButton(onClick = { HomeSectionPrefs.setHidden(section, section !in hidden) }) {
                Icon(
                    if (section in hidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = if (section in hidden) "Tampilkan katalog" else "Sembunyikan katalog",
                    tint = if (section in hidden) cs.onSurfaceVariant else cs.primary,
                )
            }
            if (section !in setOf(HomeSection.Cuplix, HomeSection.Manra)) {
                IconButton(onClick = onStyleClick) {
                    Icon(
                        Icons.Outlined.Tune,
                        contentDescription = "Atur jenis tampilan ${section.title}",
                        tint = if (cardStyle != defaultHomeCardStyle(section)) cs.primary else cs.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = moveUp, enabled = index > 0) {
                Icon(
                    Icons.Outlined.KeyboardArrowUp,
                    contentDescription = stringResource(R.string.str_move_up),
                )
            }
            IconButton(onClick = moveDown, enabled = index < count - 1) {
                Icon(
                    Icons.Outlined.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.str_move_down),
                )
            }
        }
    }
}

@Composable
private fun NavigationSettingsSheet(onDismiss: () -> Unit) {
    val layout by NavigationPrefs.layout.collectAsStateWithLifecycle()
    val followSwipe by NavigationPrefs.followSwipe.collectAsStateWithLifecycle()
    val mainPageSwipeEnabled by NavigationPrefs.mainPageSwipeEnabled.collectAsStateWithLifecycle()
    val target by NavigationProfilePrefs.target.collectAsStateWithLifecycle()
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    AppModalBottomSheet(
        modifier = Modifier.statusBarsPadding(),
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            Modifier.fillMaxWidth().weight(1f, fill = false)
                .verticalScroll(rememberScrollState()).padding(horizontal = 12.dp),
        ) {
            Text(
                "Tombol navigasi",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp, top = 18.dp, bottom = 8.dp),
            )
            SheetItemSurface(shape = groupedItemShape(0, 1)) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Ikuti jari saat swipe", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Highlight tab bergerak mengikuti posisi swipe halaman.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Checkbox(
                        checked = followSwipe,
                        onCheckedChange = NavigationPrefs::setFollowSwipe,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            SheetItemSurface(shape = groupedItemShape(0, 1)) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Swipe halaman utama", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Izinkan berpindah halaman utama dengan menggeser layar. Halaman anime tetap bisa diswipe.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Checkbox(
                        checked = mainPageSwipeEnabled,
                        onCheckedChange = NavigationPrefs::setMainPageSwipeEnabled,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            val showScheduleBadge by NavigationPrefs.showScheduleBadge.collectAsStateWithLifecycle()
            SheetItemSurface(shape = groupedItemShape(0, 1)) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Badge rilis baru", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Tampilkan atau sembunyikan angka jumlah rilis baru hari ini pada tab Jadwal.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Checkbox(
                        checked = showScheduleBadge,
                        onCheckedChange = NavigationPrefs::setShowScheduleBadge,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            layout.order.forEachIndexed { index, entry ->
                NavigationEntryRow(
                    entry = entry,
                    index = index,
                    count = layout.order.size,
                    hidden = entry in layout.hidden,
                    top = entry in layout.top,
                    onToggle = { NavigationPrefs.setHidden(entry, entry !in layout.hidden) },
                    onSetTop = { NavigationPrefs.setTop(entry, it) },
                    onMoveUp = { NavigationPrefs.move(entry, -1) },
                    onMoveDown = { NavigationPrefs.move(entry, 1) },
                )
                if (entry == NavigationEntry.Profile) {
                    Text(
                        "Buka profil menggunakan",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp),
                    )
                    listOf(
                        NavigationProfileTarget.ANILIST to "AniList",
                        NavigationProfileTarget.ANIMEIN to "Animein",
                    ).forEachIndexed { targetIndex, option ->
                        SheetOptionItem(
                            index = targetIndex,
                            count = 2,
                            icon = Icons.Outlined.AccountCircle,
                            label = option.second,
                            selected = target == option.first,
                            onClick = { NavigationProfilePrefs.setTarget(option.first) },
                        )
                    }
                }
            }
            if (!layout.isDefault) {
                Column(Modifier.padding(top = 14.dp)) {
                    SheetOptionItem(
                        index = 0,
                        count = 1,
                        icon = Icons.Outlined.RestartAlt,
                        label = "Atur ulang navigasi",
                        selected = false,
                        onClick = NavigationPrefs::reset,
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun NavigationEntryRow(
    entry: NavigationEntry,
    index: Int,
    count: Int,
    hidden: Boolean,
    top: Boolean,
    onToggle: () -> Unit,
    onSetTop: (Boolean) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val (label, icon) = when (entry) {
        NavigationEntry.Home -> "Beranda" to Icons.Outlined.Home
        NavigationEntry.Schedule -> "Jadwal" to Icons.Outlined.DateRange
        NavigationEntry.Explore -> "Jelajah" to Icons.Outlined.Explore
        NavigationEntry.Search -> "Cari" to Icons.Outlined.Search
        NavigationEntry.Bookmark -> "Markah" to Icons.Outlined.BookmarkBorder
        NavigationEntry.Profile -> "Profil" to Icons.Outlined.AccountCircle
        NavigationEntry.GlobalChat -> "Chat Global" to Icons.Outlined.Forum
        NavigationEntry.Nobar -> "Nobar" to Icons.Outlined.PlayCircleOutline
        NavigationEntry.Notifications -> "Notifikasi" to Icons.Outlined.Notifications
        NavigationEntry.Settings -> "Pengaturan" to Icons.Outlined.Settings
    }
    SheetItemSurface(shape = groupedItemShape(index, count)) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
            ShapedIconBadge(icon = icon)
            Text(
                label,
                modifier = Modifier.weight(1f).padding(start = 12.dp),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Normal,
                color = cs.onSurface,
            )
            if (entry != NavigationEntry.Settings) {
                IconButton(onClick = onToggle) {
                    Icon(
                        if (hidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (hidden) "Tampilkan $label" else "Sembunyikan $label",
                        tint = if (hidden) cs.onSurfaceVariant else cs.primary,
                    )
                }
            }
            IconButton(onClick = onMoveUp, enabled = index > 0) {
                Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "Pindahkan $label ke atas")
            }
                IconButton(onClick = onMoveDown, enabled = index < count - 1) {
                    Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "Pindahkan $label ke bawah")
                }
            }
            Text(
                "Tempatkan di",
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, top = 2.dp, bottom = 4.dp),
            )
            Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp).padding(bottom = 8.dp)) {
                SheetOptionItem(
                    index = 0,
                    count = 2,
                    icon = Icons.Outlined.VerticalAlignTop,
                    label = "Top Bar",
                    selected = top,
                    onClick = { onSetTop(true) },
                )
                SheetOptionItem(
                    index = 1,
                    count = 2,
                    icon = Icons.Outlined.VerticalAlignBottom,
                    label = "Navigasi Bawah",
                    selected = !top,
                    onClick = { onSetTop(false) },
                )
            }
        }
    }
}

@Composable
private fun HomeCardStyleSheet(
    section: HomeSection,
    selected: HomeCardStyle,
    hiddenElements: Set<HomeCardElement>,
    onSelect: (HomeCardStyle) -> Unit,
    onElementToggle: (HomeCardElement, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val isContinueStyle = selected == HomeCardStyle.ContinueWatching
    val availableElements = if (isContinueStyle) {
        listOf(
            HomeCardElement.ContinuePoster,
            HomeCardElement.ContinuePlayIcon,
            HomeCardElement.ContinueTitle,
            HomeCardElement.ContinueEpisode,
            HomeCardElement.ContinueTime,
            HomeCardElement.ContinueProgress,
        )
    } else when (selected) {
        HomeCardStyle.Portrait -> listOf(HomeCardElement.Title, HomeCardElement.Genre, HomeCardElement.Label, HomeCardElement.Views, HomeCardElement.Favorites, HomeCardElement.ReleaseDate, HomeCardElement.Schedule)
        HomeCardStyle.Trending -> listOf(HomeCardElement.Title, HomeCardElement.Label, HomeCardElement.Views, HomeCardElement.Favorites, HomeCardElement.Rank)
        HomeCardStyle.Popular -> listOf(HomeCardElement.Title, HomeCardElement.Genre, HomeCardElement.Views, HomeCardElement.Favorites, HomeCardElement.Rank)
        HomeCardStyle.NewTitle -> listOf(HomeCardElement.Title, HomeCardElement.Label, HomeCardElement.Views, HomeCardElement.Favorites, HomeCardElement.ReleaseDate, HomeCardElement.Schedule)
        HomeCardStyle.Waiting -> listOf(HomeCardElement.Title, HomeCardElement.Genre, HomeCardElement.Favorites, HomeCardElement.ReleaseDate, HomeCardElement.Synopsis)
    }
    AppModalBottomSheet(
        modifier = Modifier.statusBarsPadding(),
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).verticalScroll(rememberScrollState())) {
            Text(
                if (section == HomeSection.ContinueWatching) "Gaya kartu Lanjut Tonton" else "Jenis tampilan ${section.title}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            HomeCardStyle.entries.forEachIndexed { index, style ->
                SheetOptionItem(
                    index = index,
                    count = HomeCardStyle.entries.size,
                    icon = Icons.Outlined.ViewCarousel,
                    label = style.label,
                    selected = selected == style,
                    onClick = { onSelect(style) },
                )
            }
            Text(
                if (isContinueStyle) "Tampilkan informasi kartu" else "Sembunyikan elemen",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 18.dp, bottom = 6.dp),
            )
            availableElements.forEach { element ->
                Row(
                    Modifier.fillMaxWidth().hapticClick {
                        onElementToggle(element, element !in hiddenElements)
                    }.padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(element.label, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
                    Checkbox(
                        checked = if (isContinueStyle) element !in hiddenElements else element in hiddenElements,
                        onCheckedChange = { checked ->
                            onElementToggle(element, if (isContinueStyle) !checked else checked)
                        },
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
