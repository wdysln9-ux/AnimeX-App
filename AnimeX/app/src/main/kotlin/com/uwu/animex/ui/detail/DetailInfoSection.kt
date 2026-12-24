@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.uwu.animex.ui.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import android.widget.Toast
import java.text.Normalizer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import com.uwu.animex.R
import com.uwu.animex.data.local.AppStrings
import com.uwu.animex.data.api.Api
import kotlinx.coroutines.launch
import com.uwu.animex.ui.common.ContainerSurface
import com.uwu.animex.ui.common.containerContentPadding
import com.uwu.animex.data.model.Movie
import com.uwu.animex.data.tracker.SyncSource
import com.uwu.animex.ui.viewmodel.AnimeScoreInfo
import com.uwu.animex.ui.viewmodel.TrackerAiring
import com.uwu.animex.ui.viewmodel.TrackerLink
import com.uwu.animex.ui.viewmodel.TrackerRanking
import com.uwu.animex.ui.viewmodel.TrackerRecommendation
import com.uwu.animex.ui.viewmodel.TrackerRelation
import com.uwu.animex.ui.viewmodel.TrackerScoreBucket
import com.uwu.animex.ui.viewmodel.TrackerStaff
import com.uwu.animex.ui.viewmodel.TrackerStatusBucket
import com.uwu.animex.ui.viewmodel.TrackerStreamingEpisode
import com.uwu.animex.ui.viewmodel.TrackerTag
import com.uwu.animex.graphql.GetPublicAnimeByIdQuery
import com.uwu.animex.sync.anilist.AniListApolloClient
import com.uwu.animex.sync.anilist.AniListApi
import com.apollographql.apollo.api.Optional

@Composable
internal fun InfoSection(
    m: Movie,
    scores: AnimeScoreInfo = AnimeScoreInfo(),
    syncSource: SyncSource = SyncSource.LOCAL,
    modifier: Modifier = Modifier,
    inset: Dp = 16.dp,
    onOpenAnimeByTitle: (String) -> Unit = {},
    onOpenStudio: (Int, String) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val openRelatedAnime: (TrackerRelation) -> Unit = { item ->
        if (showAni) {
            runCatching {
                uriHandler.openUri(item.siteUrl?.takeIf { it.isNotBlank() } ?: "https://anilist.co/anime/${item.id}")
            }
        } else {
            scope.launch {
                val title = item.title
                val normalizedTitle = normalizeRelatedAnimeTitle(title)
                val searchTitles = listOf(title, normalizeRelatedAnimeSearchPhrase(title)).distinct()
                val matches = searchTitles.flatMap { query -> Api.search(query) }
                val match = matches.distinctBy { it.id }.firstOrNull { movie ->
                    val names = listOf(movie.title.orEmpty()) + movie.synonyms.orEmpty().split(Regex("[,;|/\\n]"))
                    names.any { normalizeRelatedAnimeTitle(it) == normalizedTitle }
                }
                val movieId = match?.id?.takeIf { it.isNotBlank() }
                if (movieId != null) {
                    onOpenAnimeByTitle(movieId)
                } else {
                    Toast.makeText(context, "Anime \"$title\" tidak ditemukan di katalog AnimeX", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    val openRelatedRecommendation: (TrackerRecommendation) -> Unit = { item ->
        if (showAni) {
            runCatching {
                uriHandler.openUri(item.siteUrl?.takeIf { it.isNotBlank() } ?: "https://anilist.co/anime/${item.id}")
            }
        } else {
            scope.launch {
                val title = item.title
                val normalizedTitle = normalizeRelatedAnimeTitle(title)
                val searchTitles = listOf(title, normalizeRelatedAnimeSearchPhrase(title)).distinct()
                val matches = searchTitles.flatMap { query -> Api.search(query) }
                val match = matches.distinctBy { it.id }.firstOrNull { movie ->
                    val names = listOf(movie.title.orEmpty()) + movie.synonyms.orEmpty().split(Regex("[,;|/\\n]"))
                    names.any { normalizeRelatedAnimeTitle(it) == normalizedTitle }
                }
                val movieId = match?.id?.takeIf { it.isNotBlank() }
                if (movieId != null) onOpenAnimeByTitle(movieId)
                else Toast.makeText(context, "Anime \"$title\" tidak ditemukan di katalog AnimeX", Toast.LENGTH_SHORT).show()
            }
        }
    }
    var studioLinks by remember(scores.aniListId) { mutableStateOf<List<Pair<Int, String>>>(emptyList()) }
    LaunchedEffect(scores.aniListId, scores.malId) {
        val aniId = scores.aniListId ?: scores.malId?.let { malId ->
            runCatching { AniListApi.fetchPublicInfo(aniId = null, malId = malId)?.aniId }.getOrNull()
        }
        if (aniId != null) {
            runCatching {
                val data = AniListApolloClient.query(
                    GetPublicAnimeByIdQuery(id = Optional.Present(aniId)),
                )
                data.Media?.studioCredits?.edges.orEmpty().mapNotNull { edge ->
                    edge?.node?.let { it.id to it.name }
                }
            }.onSuccess { studioLinks = it }
        } else {
            studioLinks = emptyList()
        }
    }
    val showMal = syncSource == SyncSource.MAL
    val showAni = syncSource == SyncSource.ANILIST
    val trackerStats = buildTrackerStatEntries(scores, showMal = showMal, showAni = showAni)
    val trackerTitle = if (showMal) "MyAnimeList" else "AniList"
    val nowSec = remember(scores.nextAiring) { System.currentTimeMillis() / 1000L }
    val nextAiring = if (showAni) scores.nextAiring?.takeIf { it.airingAt > nowSec } else null
    val rankings = if (showAni) scores.rankings else emptyList()
    val scoreDist = if (showAni) scores.scoreDistribution else emptyList()
    val statusDist =
        when {
            showAni && scores.statusDistribution.isNotEmpty() -> scores.statusDistribution
            showMal -> scores.malStatusDistribution
            else -> emptyList()
        }
    val tags = if (showAni) scores.tags else emptyList()
    val staff = if (showAni) scores.staff else emptyList()
    val relations =
        when {
            showAni && scores.relations.isNotEmpty() -> scores.relations
            showMal -> scores.malRelations
            else -> emptyList()
        }
    val recommendations =
        when {
            showAni && scores.recommendations.isNotEmpty() -> scores.recommendations
            showMal -> scores.malRecommendations
            else -> emptyList()
        }
    val streamingEpisodes = if (showAni) scores.streamingEpisodes else emptyList()
    val background = if (showMal) scores.malBackground?.takeIf { it.isNotBlank() } else null
    val links = buildTrackerLinks(scores, showMal = showMal, showAni = showAni)
    val aired = airedDates(m)
    val period =
        aired?.let {
            if (isAiredFinished(m.status)) {
                Triple(
                    AppStrings.get(R.string.str_airing_period),
                    "${it.first} – ${it.second}",
                    Icons.Outlined.CalendarMonth,
                )
            } else {
                Triple(AppStrings.get(R.string.str_airing_start), it.first, Icons.Outlined.CalendarMonth)
            }
        }
    val synonyms =
        m.synonyms
            .cleanInfo()
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.takeIf { it.isNotEmpty() }
    val hasAnyTracker =
        nextAiring != null ||
            trackerStats.isNotEmpty() ||
            rankings.isNotEmpty() ||
            scoreDist.isNotEmpty() ||
            statusDist.isNotEmpty() ||
            tags.isNotEmpty() ||
            staff.isNotEmpty() ||
            relations.isNotEmpty() ||
            recommendations.isNotEmpty() ||
            streamingEpisodes.isNotEmpty() ||
            background != null ||
            links.isNotEmpty() ||
            studioLinks.isNotEmpty()
    if (!hasAnyTracker && period == null && synonyms == null && studioLinks.isEmpty()) return

    var lastNextAiring by remember { mutableStateOf<TrackerAiring?>(null) }
    if (nextAiring != null) lastNextAiring = nextAiring
    var lastTrackerStats by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    if (trackerStats.isNotEmpty()) lastTrackerStats = trackerStats
    var lastRankings by remember { mutableStateOf<List<TrackerRanking>>(emptyList()) }
    if (rankings.isNotEmpty()) lastRankings = rankings
    var lastScoreDist by remember { mutableStateOf<List<TrackerScoreBucket>>(emptyList()) }
    if (scoreDist.isNotEmpty()) lastScoreDist = scoreDist
    var lastStatusDist by remember { mutableStateOf<List<TrackerStatusBucket>>(emptyList()) }
    if (statusDist.isNotEmpty()) lastStatusDist = statusDist
    var lastTags by remember { mutableStateOf<List<TrackerTag>>(emptyList()) }
    if (tags.isNotEmpty()) lastTags = tags
    var lastStaff by remember { mutableStateOf<List<TrackerStaff>>(emptyList()) }
    if (staff.isNotEmpty()) lastStaff = staff
    var lastRelations by remember { mutableStateOf<List<TrackerRelation>>(emptyList()) }
    if (relations.isNotEmpty()) lastRelations = relations
    var lastRecommendations by remember { mutableStateOf<List<TrackerRecommendation>>(emptyList()) }
    if (recommendations.isNotEmpty()) lastRecommendations = recommendations
    var lastStreamingEpisodes by remember { mutableStateOf<List<TrackerStreamingEpisode>>(emptyList()) }
    if (streamingEpisodes.isNotEmpty()) lastStreamingEpisodes = streamingEpisodes
    var lastBackground by remember { mutableStateOf<String?>(null) }
    if (background != null) lastBackground = background
    var lastLinks by remember { mutableStateOf<List<TrackerLink>>(emptyList()) }
    if (links.isNotEmpty()) lastLinks = links

    val sectionEnter = fadeIn(tween(240)) + expandVertically(tween(280))
    val sectionExit = fadeOut(tween(180)) + shrinkVertically(tween(220))
    Column(
        modifier.fillMaxWidth().padding(horizontal = inset).padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AnimatedVisibility(visible = nextAiring != null, enter = sectionEnter, exit = sectionExit) {
            lastNextAiring?.let { airing ->
                TrackerNextAiringCard(airing = airing, modifier = Modifier.fillMaxWidth())
            }
        }
        AnimatedVisibility(visible = trackerStats.isNotEmpty(), enter = sectionEnter, exit = sectionExit) {
            if (lastTrackerStats.isNotEmpty()) {
                TrackerStatsCard(
                    title = trackerTitle,
                    entries = lastTrackerStats,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        AnimatedVisibility(visible = rankings.isNotEmpty(), enter = sectionEnter, exit = sectionExit) {
            if (lastRankings.isNotEmpty()) {
                TrackerRankingsCard(rankings = lastRankings, modifier = Modifier.fillMaxWidth())
            }
        }
        AnimatedVisibility(
            visible = scoreDist.isNotEmpty() || statusDist.isNotEmpty(),
            enter = sectionEnter,
            exit = sectionExit,
        ) {
            if (lastScoreDist.isNotEmpty() || lastStatusDist.isNotEmpty()) {
                TrackerDistributionCard(
                    scoreDistribution = lastScoreDist,
                    statusDistribution = lastStatusDist,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        AnimatedVisibility(visible = tags.isNotEmpty(), enter = sectionEnter, exit = sectionExit) {
            if (lastTags.isNotEmpty()) {
                TrackerTagsCard(tags = lastTags, modifier = Modifier.fillMaxWidth())
            }
        }
        AnimatedVisibility(visible = staff.isNotEmpty(), enter = sectionEnter, exit = sectionExit) {
            if (lastStaff.isNotEmpty()) {
                TrackerStaffCard(staff = lastStaff, modifier = Modifier.fillMaxWidth())
            }
        }
        AnimatedVisibility(visible = relations.isNotEmpty(), enter = sectionEnter, exit = sectionExit) {
            if (lastRelations.isNotEmpty()) {
                TrackerRelationsCard(relations = lastRelations, onOpenTitle = openRelatedRecommendation, modifier = Modifier.fillMaxWidth())
            }
        }
        AnimatedVisibility(visible = recommendations.isNotEmpty(), enter = sectionEnter, exit = sectionExit) {
            if (lastRecommendations.isNotEmpty()) {
                TrackerRecommendationsCard(
                    recommendations = lastRecommendations,
                    onOpenTitle = openRelatedAnime,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        AnimatedVisibility(visible = streamingEpisodes.isNotEmpty(), enter = sectionEnter, exit = sectionExit) {
            if (lastStreamingEpisodes.isNotEmpty()) {
                TrackerStreamingEpisodesCard(
                    episodes = lastStreamingEpisodes,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        AnimatedVisibility(visible = background != null, enter = sectionEnter, exit = sectionExit) {
            lastBackground?.let { bg ->
                TrackerBackgroundCard(text = bg, modifier = Modifier.fillMaxWidth())
            }
        }
        if (studioLinks.isNotEmpty()) {
            ContainerSurface(
                id = "detail_studios",
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    Modifier.fillMaxWidth().containerContentPadding("detail_studios", 14.dp, 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Studio", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    studioLinks.forEach { (studioId, studioName) ->
                        Text(
                            studioName,
                            modifier = Modifier.fillMaxWidth().clickable { onOpenStudio(studioId, studioName) }.padding(vertical = 4.dp),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
        period?.let { (label, value, icon) -> InfoTile(label, value, Modifier.fillMaxWidth(), icon) }
        synonyms?.let { SynonymsTile(it, Modifier.fillMaxWidth()) }
        AnimatedVisibility(visible = links.isNotEmpty(), enter = sectionEnter, exit = sectionExit) {
            if (lastLinks.isNotEmpty()) {
                TrackerLinksCard(links = lastLinks, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun TrackerNextAiringCard(
    airing: TrackerAiring,
    modifier: Modifier = Modifier,
) {
    val countdown = formatCountdown(airing.airingAt)
    val localDate = remember(airing.airingAt) { formatLocalAiringDate(airing.airingAt) }
    ContainerSurface(
        id = "detail_next_episode",
        shape = InfoCardShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().containerContentPadding("detail_next_episode", 16.dp, 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(44.dp)
                        .clip(MaterialShapes.Cookie9Sided.toShape())
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = AppStrings.get(R.string.str_next_episode),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                )
                Text(
                    text = "${AppStrings.get(R.string.fmt_episode_number, airing.episode)} · $countdown",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (localDate.isNotBlank()) {
                    Text(
                        text = localDate,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
internal fun StaggeredTwoColumnGrid(
    modifier: Modifier = Modifier,
    spacing: Dp = 8.dp,
    content: @Composable () -> Unit,
) {
    Layout(
        content = content,
        modifier = modifier,
    ) { measurables, constraints ->
        val gapPx = spacing.roundToPx()
        val colWidth = ((constraints.maxWidth - gapPx).coerceAtLeast(0)) / 2
        val itemConstraints =
            constraints.copy(
                minWidth = colWidth,
                maxWidth = colWidth,
                minHeight = 0,
            )
        val placeables = measurables.map { it.measure(itemConstraints) }
        val colHeights = IntArray(2)
        val positions = ArrayList<Pair<Int, Int>>(placeables.size)
        for (p in placeables) {
            val col = if (colHeights[0] <= colHeights[1]) 0 else 1
            val x = col * (colWidth + gapPx)
            val y = colHeights[col]
            positions.add(x to y)
            colHeights[col] = y + p.height + gapPx
        }
        val totalHeight = (maxOf(colHeights[0], colHeights[1]) - gapPx).coerceAtLeast(0)
        layout(constraints.maxWidth, totalHeight) {
            placeables.forEachIndexed { index, p ->
                val (x, y) = positions[index]
                p.placeRelative(x, y)
            }
        }
    }
}

private fun normalizeRelatedAnimeSearchPhrase(value: String): String {
    var phrase = Normalizer.normalize(value, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase()
        .replace(Regex("(\\d+)(st|nd|rd|th)\\b"), "$1")
        .replace(Regex("\\b(first|1st)\\s+season\\b"), "season 1")
        .replace(Regex("\\b(second|2nd)\\s+season\\b"), "season 2")
        .replace(Regex("\\b(third|3rd)\\s+season\\b"), "season 3")
        .replace(Regex("\\b(fourth|4th)\\s+season\\b"), "season 4")
        .replace(Regex("\\b(fifth|5th)\\s+season\\b"), "season 5")
        .replace(Regex("\\b(\\d+)\\s+season\\b"), "season $1")
        .replace(Regex("\\bseason\\s+(first|one)\\b"), "season 1")
        .replace(Regex("\\bseason\\s+(second|two)\\b"), "season 2")
        .replace(Regex("\\bseason\\s+(third|three)\\b"), "season 3")
        .replace(Regex("\\bseason\\s+(fourth|four)\\b"), "season 4")
        .replace(Regex("\\bseason\\s+(fifth|five)\\b"), "season 5")
    val romanNumbers = mapOf("ii" to "2", "iii" to "3", "iv" to "4", "v" to "5", "vi" to "6")
    phrase = Regex("\\b(ii|iii|iv|v|vi)\\b").replace(phrase) { match ->
        val before = phrase.substring(0, match.range.first).trimEnd().substringAfterLast(' ')
        val after = phrase.substring(match.range.last + 1).trim()
        if (before in setOf("season", "part", "cour") || after.isEmpty()) romanNumbers[match.value] ?: match.value
        else match.value
    }
    return phrase.replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim().replace(Regex("\\s+"), " ")
}

private fun normalizeRelatedAnimeTitle(value: String): String =
    normalizeRelatedAnimeSearchPhrase(value).replace(" ", "")
