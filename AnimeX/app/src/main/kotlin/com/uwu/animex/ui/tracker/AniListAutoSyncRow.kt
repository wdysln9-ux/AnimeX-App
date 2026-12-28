package com.uwu.animex.ui.tracker

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.uwu.animex.data.anilist.AniList
import com.uwu.animex.data.model.Movie

@Composable
internal fun AniListAutoSyncRow(movie: Movie) {
    var enabled by remember(movie.id) { mutableStateOf(AniList.isAnimeAutoSyncForced(movie.id)) }
    SwitchRow(
        icon = Icons.Outlined.Sync,
        title = "Auto sync AniList",
        checked = enabled,
        onChange = {
            enabled = it
            AniList.setAnimeAutoSync(movie.id, it)
        },
    )
}
