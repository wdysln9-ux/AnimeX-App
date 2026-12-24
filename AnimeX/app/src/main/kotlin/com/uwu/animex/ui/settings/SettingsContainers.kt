package com.uwu.animex.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.uwu.animex.data.local.Appearance

private data class ContainerOption(val id: String, val label: String)

private val detailOptions = listOf(
    ContainerOption("detail_main_info", "Wadah informasi utama anime"),
    ContainerOption("detail_synopsis", "Wadah sinopsis"),
    ContainerOption("detail_alt_titles", "Wadah judul alternatif"),
    ContainerOption("detail_studio_producer", "Wadah studio dan produser"),
    ContainerOption("detail_stats", "Wadah statistik anime"),
    ContainerOption("detail_airing", "Wadah informasi penayangan"),
    ContainerOption("detail_episode_list", "Wadah daftar episode"),
    ContainerOption("detail_episode_group", "Wadah pengelompokan episode"),
    ContainerOption("detail_season_info", "Wadah informasi musim"),
    ContainerOption("detail_trailer", "Wadah trailer"),
    ContainerOption("detail_staff", "Wadah staf produksi"),
    ContainerOption("detail_voice_cast", "Wadah pengisi suara"),
    ContainerOption("detail_characters", "Wadah karakter"),
    ContainerOption("detail_recommendations", "Wadah rekomendasi anime"),
    ContainerOption("detail_related", "Wadah anime terkait"),
    ContainerOption("detail_tags_genres", "Wadah tag dan genre"),
    ContainerOption("detail_score_distribution", "Wadah distribusi skor"),
    ContainerOption("detail_next_episode", "Wadah jadwal episode berikutnya"),
    ContainerOption("detail_external_links", "Wadah tautan eksternal"),
    ContainerOption("detail_tracker_info", "Wadah informasi tambahan AniList/MAL"),
)
private val discussionOptions = listOf(
    ContainerOption("discussion_comment_item", "Wadah setiap komentar"),
    ContainerOption("discussion_reply", "Wadah balasan komentar"),
    ContainerOption("discussion_comment_content", "Wadah isi komentar"),
    ContainerOption("discussion_comment_extra", "Wadah informasi tambahan komentar"),
)
private val galleryOptions = listOf(
    ContainerOption("gallery_cover_info", "Wadah informasi cover"),
    ContainerOption("gallery_image_info", "Wadah informasi gambar"),
    ContainerOption("gallery_grouping", "Wadah pengelompokan galeri"),
)
private val characterOptions = listOf(
    ContainerOption("character_info", "Wadah informasi karakter"),
)

@Composable
internal fun ContainerSettingsGroup() {
    val settings by Appearance.settings.collectAsStateWithLifecycle()
    SettingGroup(
        icon = Icons.Outlined.Layers,
        title = "Hilangkan wadah",
        initiallyExpanded = false,
    ) {
        Text(
            "Aktifkan untuk menghilangkan pembungkus beserta latar, garis tepi, sudut, bayangan, dan padding dalamnya. Isi tetap ditampilkan. Pengaturan kartu tetap terpisah.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        )
        ContainerOptionSection("Detail Anime", detailOptions, settings.flattenedContainers)
        ContainerOptionSection("Diskusi dan Komentar", discussionOptions, settings.flattenedContainers)
        ContainerOptionSection("Galeri", galleryOptions, settings.flattenedContainers)
        ContainerOptionSection("Karakter", characterOptions, settings.flattenedContainers)
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ContainerOptionSection(
    title: String,
    options: List<ContainerOption>,
    selected: Set<String>,
) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth().padding(start = 8.dp, top = 12.dp, bottom = 4.dp),
    )
    options.forEachIndexed { index, option ->
        SwitchItem(
            icon = Icons.Outlined.ViewAgenda,
            title = option.label,
            subtitle = null,
            shape = itemShape(index, options.size),
            checked = option.id in selected,
            enabled = true,
            onChange = { Appearance.setContainerFlattened(option.id, it) },
        )
    }
}
