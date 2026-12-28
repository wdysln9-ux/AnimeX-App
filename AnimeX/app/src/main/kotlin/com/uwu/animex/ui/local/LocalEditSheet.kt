@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.uwu.animex.ui.local

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import android.widget.Toast
import com.uwu.animex.R
import com.uwu.animex.data.local.AppStrings
import com.uwu.animex.data.anilist.AniList
import com.uwu.animex.data.local.Bookmarks
import com.uwu.animex.data.local.WatchStatus
import com.uwu.animex.data.model.Movie
import com.uwu.animex.sync.SyncStatus
import com.uwu.animex.sync.SyncWatchType
import com.uwu.animex.ui.common.AppModalBottomSheet
import com.uwu.animex.ui.common.hapticClick
import com.uwu.animex.ui.tracker.TrackerStatusToggleRow
import com.uwu.animex.ui.tracker.AniListAutoSyncRow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun LocalEditSheet(
    movie: Movie,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val aniListLoggedIn by AniList.loggedIn.collectAsState()
    var status by remember { mutableStateOf(Bookmarks.status(movie.id)) }
    var aniListStatus by remember(movie.id) { mutableStateOf<WatchStatus?>(null) }
    var aniListEntryExists by remember(movie.id) { mutableStateOf(false) }
    var aniListId by remember(movie.id) { mutableStateOf<Int?>(null) }
    var aniProgress by remember(movie.id) { mutableIntStateOf(0) }
    var aniTotal by remember(movie.id) { mutableStateOf<Int?>(null) }
    var syncingProgress by remember { mutableStateOf(false) }

    LaunchedEffect(movie.id, aniListLoggedIn) {
        if (!aniListLoggedIn) {
            aniListStatus = null
            aniListEntryExists = false
            aniListId = null
            aniProgress = 0
            aniTotal = null
            return@LaunchedEffect
        }
        runCatching { AniList.preload(movie, force = true) }
        val result = AniList.preloaded(movie.id)
        val entry = AniList.editPreloaded(movie.id)?.entry
        aniListId = result?.id?.toIntOrNull() ?: AniList.aniListIdFor(movie.id)
        aniListEntryExists = entry != null || result?.myStatus != null
        aniProgress = entry?.progress ?: result?.myStatus?.watchedEpisodes ?: 0
        aniTotal = result?.totalEpisodes?.takeIf { it > 0 }
            ?: aniListId?.let { AniList.cachedTotal(it) }
        aniListStatus = when (result?.myStatus?.status) {
            SyncWatchType.WATCHING -> WatchStatus.WATCHING
            SyncWatchType.PLANTOWATCH -> WatchStatus.PLAN_TO_WATCH
            SyncWatchType.COMPLETED -> WatchStatus.COMPLETED
            SyncWatchType.ONHOLD -> WatchStatus.ON_HOLD
            SyncWatchType.DROPPED -> WatchStatus.DROPPED
            else -> null
        }
    }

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
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(bottom = 32.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = hapticClick(block = onDismiss),
                    shapes = ButtonDefaults.shapes(),
                ) { Text(AppStrings.get(R.string.str_cancel)) }
                Button(
                    onClick =
                        hapticClick {
                            Bookmarks.setStatus(movie, status)
                            onDismiss()
                        },
                    shapes = ButtonDefaults.shapes(),
                ) { Text(AppStrings.get(R.string.str_save)) }
            }

            AniListAutoSyncRow(movie)

            Text(
                "Status AniList",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                style = androidx.compose.material3.MaterialTheme.typography.titleSmall,
            )
            if (!aniListLoggedIn) {
                Text(
                    "Hubungkan akun AniList untuk melihat status dan mengirim progres episode.",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    if (aniListEntryExists) {
                        "Progres episode"
                    } else {
                        "Belum ada entri anime ini di AniList."
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (aniListEntryExists) {
                    val sliderMax = (aniTotal ?: maxOf(aniProgress, 100)).coerceAtLeast(1)
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Episode ditonton")
                        Text(
                            if (aniTotal != null) "$aniProgress / $aniTotal" else "$aniProgress episode",
                            color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                        )
                    }
                    Slider(
                        value = aniProgress.toFloat().coerceIn(0f, sliderMax.toFloat()),
                        onValueChange = { aniProgress = it.roundToInt().coerceIn(0, sliderMax) },
                        valueRange = 0f..sliderMax.toFloat(),
                        enabled = !syncingProgress,
                    )
                    Button(
                        onClick = hapticClick {
                            val targetId = aniListId ?: return@hapticClick
                            scope.launch {
                                syncingProgress = true
                                val result = runCatching {
                                    AniList.update(targetId, SyncStatus(watchedEpisodes = aniProgress))
                                }
                                result.onSuccess { ok ->
                                    Toast.makeText(
                                        context,
                                        if (ok) "Progres episode berhasil dikirim ke AniList." else "Gagal mengirim progres AniList.",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                    if (ok) {
                                        runCatching { AniList.preload(movie, force = true) }
                                        AniList.preloaded(movie.id)?.let { refreshed ->
                                            aniProgress = refreshed.myStatus?.watchedEpisodes ?: aniProgress
                                            aniTotal = refreshed.totalEpisodes?.takeIf { it > 0 } ?: aniTotal
                                        }
                                    }
                                }.onFailure {
                                    Toast.makeText(
                                        context,
                                        it.message ?: "Gagal mengirim progres AniList.",
                                        Toast.LENGTH_LONG,
                                    ).show()
                                }
                                syncingProgress = false
                            }
                        },
                        enabled = !syncingProgress && aniListEntryExists && aniListId != null,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(if (syncingProgress) "Mengirim..." else "Sync progres ke AniList")
                    }
                }
                Spacer(Modifier.padding(top = 4.dp))
                TrackerStatusToggleRow(
                    isSelected = { aniListStatus == it },
                    onSelect = {},
                )
            }

            Text(
                "Status Lokal",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                style = androidx.compose.material3.MaterialTheme.typography.titleSmall,
            )
            TrackerStatusToggleRow(
                isSelected = { status == it },
                onSelect = { status = it },
            )
        }
    }
}
