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
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewAgenda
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
    var showCardScaleDialog by rememberSaveable { mutableStateOf(false) }
    val itemCount = 6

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
    }

    if (showSheet) {
        HomeSectionSheet(onDismiss = { showSheet = false })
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
            if (section !in setOf(HomeSection.Cuplix, HomeSection.Manra, HomeSection.ContinueWatching)) {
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
    val availableElements = when (selected) {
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
                "Jenis tampilan ${section.title}",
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
                "Sembunyikan elemen",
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
                        checked = element in hiddenElements,
                        onCheckedChange = { onElementToggle(element, it) },
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
