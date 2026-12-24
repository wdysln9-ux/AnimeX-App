@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)

package com.uwu.animex.ui.detail

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Recommend
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import com.uwu.animex.R
import com.uwu.animex.data.api.Translator
import com.uwu.animex.data.local.AppStrings
import com.uwu.animex.ui.common.ContainerSurface
import com.uwu.animex.ui.common.containerContentPadding
import com.uwu.animex.ui.common.isContainerFlattened
import com.uwu.animex.ui.common.AppLoadingIndicator
import com.uwu.animex.ui.common.hapticClick
import com.uwu.animex.ui.viewmodel.TrackerLink
import com.uwu.animex.ui.viewmodel.TrackerRecommendation
import com.uwu.animex.ui.viewmodel.TrackerRelation
import com.uwu.animex.ui.viewmodel.TrackerStaff
import com.uwu.animex.ui.viewmodel.TrackerStreamingEpisode

@Composable
internal fun TrackerStaffCard(
    staff: List<TrackerStaff>,
    modifier: Modifier = Modifier,
) {
    val ctx = LocalPlatformContext.current
    ContainerSurface(
        id = "detail_staff",
        shape = InfoCardShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier,
    ) {
        Column(Modifier.fillMaxWidth().containerContentPadding("detail_staff", 16.dp, 14.dp)) {
            CardLabel(AppStrings.get(R.string.str_main_staff), Icons.Outlined.Person)
            StaggeredTwoColumnGrid(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                spacing = 8.dp,
            ) {
                staff.forEach { member ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (!member.imageUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(ctx).data(member.imageUrl).build(),
                                    contentDescription = member.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(36.dp).clip(CircleShape),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = member.role,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    modifier =
                                        Modifier.basicMarquee(
                                            iterations = Int.MAX_VALUE,
                                            repeatDelayMillis = 2_000,
                                            initialDelayMillis = 1_200,
                                        ),
                                )
                                Text(
                                    text = member.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TrackerRelationsCard(
    relations: List<TrackerRelation>,
    onOpenTitle: (TrackerRelation) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ctx = LocalPlatformContext.current
    ContainerSurface(
        id = "detail_related",
        shape = InfoCardShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier,
        removeWhenFlattened = true,
    ) {
        Column(Modifier.fillMaxWidth().containerContentPadding("detail_related", 0.dp, 14.dp)) {
            Box(Modifier.padding(horizontal = if (isContainerFlattened("detail_related")) 0.dp else 16.dp)) {
                CardLabel(AppStrings.get(R.string.str_relations), Icons.Outlined.AccountTree)
            }
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                contentPadding = PaddingValues(horizontal = if (isContainerFlattened("detail_related")) 0.dp else 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(relations, key = { "${it.id}_${it.relationType}" }) { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color =
                            if (isContainerFlattened("detail_related_card_bg")) {
                                androidx.compose.ui.graphics.Color.Transparent
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                        modifier =
                            Modifier
                                .width(118.dp)
                                .hapticClick(role = Role.Button) { onOpenTitle(item) },
                    ) {
                        Column {
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(2f / 3f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                            ) {
                                if (!item.coverUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(ctx).data(item.coverUrl).build(),
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                                ) {
                                    Text(
                                        text = formatRelationType(item.relationType),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Column(Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val meta =
                                    listOfNotNull(
                                        item.format?.let(::formatMediaFormat),
                                        item.episodes?.let { "$it ep" },
                                    ).joinToString(" · ")
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(top = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TrackerRecommendationsCard(
    recommendations: List<TrackerRecommendation>,
    onOpenTitle: (TrackerRecommendation) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ctx = LocalPlatformContext.current
    ContainerSurface(
        id = "detail_recommendations",
        shape = InfoCardShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier,
        removeWhenFlattened = true,
    ) {
        Column(Modifier.fillMaxWidth().containerContentPadding("detail_recommendations", 0.dp, 14.dp)) {
            Box(Modifier.padding(horizontal = if (isContainerFlattened("detail_recommendations")) 0.dp else 16.dp)) {
                CardLabel(AppStrings.get(R.string.str_recommendations), Icons.Outlined.Recommend)
            }
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                contentPadding = PaddingValues(horizontal = if (isContainerFlattened("detail_recommendations")) 0.dp else 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(recommendations, key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color =
                            if (isContainerFlattened("detail_recommendations_card_bg")) {
                                androidx.compose.ui.graphics.Color.Transparent
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                        modifier =
                            Modifier
                                .width(118.dp)
                                .hapticClick(role = Role.Button) { onOpenTitle(item) },
                    ) {
                        Column {
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(2f / 3f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                            ) {
                                if (!item.coverUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(ctx).data(item.coverUrl).build(),
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                item.score?.let { sc ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f),
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                                    ) {
                                        Text(
                                            text = "$sc%",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Column(Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val meta =
                                    listOfNotNull(
                                        item.format?.let(::formatMediaFormat),
                                        if (item.rating > 0) "+${item.rating}" else null,
                                    ).joinToString(" · ")
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(top = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TrackerStreamingEpisodesCard(
    episodes: List<TrackerStreamingEpisode>,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    val ctx = LocalPlatformContext.current
    ContainerSurface(
        id = "detail_episode_list",
        shape = InfoCardShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier,
    ) {
        Column(Modifier.fillMaxWidth().containerContentPadding("detail_episode_list", 0.dp, 14.dp)) {
            Box(Modifier.padding(horizontal = if (isContainerFlattened("detail_episode_list")) 0.dp else 16.dp)) {
                CardLabel(AppStrings.get(R.string.str_official_streaming), Icons.Outlined.LiveTv)
            }
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                contentPadding = PaddingValues(horizontal = if (isContainerFlattened("detail_episode_list")) 0.dp else 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(episodes, key = { it.url }) { ep ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier =
                            Modifier
                                .width(180.dp)
                                .hapticClick(role = Role.Button) {
                                    val _ = runCatching { uriHandler.openUri(ep.url) }
                                },
                    ) {
                        Column {
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                            ) {
                                if (!ep.thumbnail.isNullOrBlank()) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(ctx).data(ep.thumbnail).build(),
                                        contentDescription = ep.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                ep.site?.let { site ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                                        modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp),
                                    ) {
                                        Text(
                                            text = site,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = ep.title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TrackerBackgroundCard(
    text: String,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable(text) { mutableStateOf(false) }
    var translated by remember(text) { mutableStateOf(Translator.cached(text)) }

    LaunchedEffect(text) {
        if (translated != null || text.isBlank()) return@LaunchedEffect
        translated = Translator.toIndonesian(text)
    }

    val shownText = translated ?: text
    var overflowing by remember(shownText) { mutableStateOf(false) }
    ContainerSurface(
        id = "detail_tracker_info",
        shape = InfoCardShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec()),
    ) {
        Column(Modifier.fillMaxWidth().containerContentPadding("detail_tracker_info", 16.dp, 14.dp)) {
            CardLabel(AppStrings.get(R.string.str_background), Icons.Outlined.Info)
            Text(
                shownText,
                style = MaterialTheme.typography.bodyMedium,
                lineHeight = MaterialTheme.typography.bodyLarge.lineHeight,
                maxLines = if (expanded) Int.MAX_VALUE else SynopsisCollapsedLines,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { if (!expanded && it.hasVisualOverflow) overflowing = true },
                modifier = Modifier.padding(top = 8.dp),
            )
            val showExpandButton = overflowing || expanded
            if (showExpandButton) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (showExpandButton) {
                        val rotation by animateFloatAsState(
                            targetValue = if (expanded) 180f else 0f,
                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                            label = "background-chevron",
                        )
                        Surface(
                            onClick = hapticClick { expanded = !expanded },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ) {
                            Row(
                                Modifier.padding(start = 14.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    if (expanded) {
                                        AppStrings.get(
                                            R.string.str_close,
                                        )
                                    } else {
                                        AppStrings.get(R.string.str_more)
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                )
                                Icon(
                                    Icons.Outlined.ExpandMore,
                                    contentDescription =
                                        if (expanded) {
                                            AppStrings.get(R.string.str_close_synopsis)
                                        } else {
                                            AppStrings.get(R.string.str_read_more)
                                        },
                                    modifier = Modifier.padding(start = 2.dp).size(18.dp).rotate(rotation),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TrackerLinksCard(
    links: List<TrackerLink>,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current
    ContainerSurface(
        id = "detail_external_links",
        shape = InfoCardShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier,
    ) {
        Column(Modifier.fillMaxWidth().containerContentPadding("detail_external_links", 16.dp, 14.dp)) {
            CardLabel(AppStrings.get(R.string.str_external_links), Icons.Outlined.Link)
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                links.forEach { link ->
                    val label =
                        if (!link.language.isNullOrBlank()) {
                            "${link.site} · ${link.language}"
                        } else {
                            link.site
                        }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier =
                            Modifier.hapticClick(role = Role.Button) {
                                val _ = runCatching { uriHandler.openUri(link.url) }
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(
                                Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
