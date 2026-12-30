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
    ContainerOption("detail_synopsis", "Wadah sinopsis"),
    ContainerOption("detail_alt_titles", "Wadah judul alternatif"),
    ContainerOption("detail_stats", "Wadah utama statistik anime"),
    ContainerOption("detail_stat_rank", "Wadah info peringkat"),
    ContainerOption("detail_stat_popularity", "Wadah info popularitas"),
    ContainerOption("detail_stat_mean_score", "Wadah info rata-rata skor"),
    ContainerOption("detail_stat_members", "Wadah info anggota"),
    ContainerOption("detail_stat_favorites", "Wadah info favorit"),
    ContainerOption("detail_stat_trending", "Wadah info trending"),
    ContainerOption("detail_stat_scored_by", "Wadah info jumlah pemberi skor"),
    ContainerOption("detail_stat_source", "Wadah info sumber cerita"),
    ContainerOption("detail_stat_country", "Wadah info negara asal"),
    ContainerOption("detail_stat_producers", "Wadah info produser"),
    ContainerOption("detail_stat_hashtag", "Wadah info hashtag"),
    ContainerOption("detail_stat_licensed", "Wadah info lisensi"),
    ContainerOption("detail_stat_age_rating", "Wadah info rating usia"),
    ContainerOption("detail_stat_content_classification", "Wadah info klasifikasi konten"),
    ContainerOption("detail_stat_adult", "Wadah info konten dewasa"),
    ContainerOption("detail_rankings", "Wadah peringkat AniList seperti #10 Highest Rated"),
    ContainerOption("detail_airing", "Wadah informasi penayangan"),
    ContainerOption("detail_episode_list", "Wadah daftar layanan streaming episode"),
    ContainerOption("detail_staff", "Wadah staf produksi"),
    ContainerOption("detail_recommendations", "Wadah bagian rekomendasi anime AniList"),
    ContainerOption("detail_related", "Wadah bagian anime terkait AniList"),
    ContainerOption("detail_recommendations_card_bg", "Background kartu rekomendasi anime AniList"),
    ContainerOption("detail_related_card_bg", "Background kartu anime terkait AniList"),
    ContainerOption("detail_tags_genres", "Wadah tag dan genre"),
    ContainerOption("detail_score_distribution", "Wadah distribusi skor"),
    ContainerOption("detail_status_distribution", "Wadah distribusi status penonton AniList (Watching, Completed, dan lainnya)"),
    ContainerOption("detail_next_episode", "Wadah jadwal episode berikutnya"),
    ContainerOption("detail_external_links", "Wadah tautan eksternal"),
    ContainerOption("detail_tracker_info", "Wadah informasi latar belakang AniList/MAL"),
)
private val episodeDescriptionOptions = listOf(
    ContainerOption("watch_description_stats", "Wadah statistik episode"),
    ContainerOption("watch_description_summary", "Wadah ringkasan episode"),
    ContainerOption("watch_description_synopsis", "Wadah sinopsis anime"),
    ContainerOption("watch_description_metadata", "Wadah informasi tambahan"),
    ContainerOption("watch_description_anime_link", "Wadah tautan halaman detail anime"),
)
private val discussionOptions = listOf(
    ContainerOption("episode_comment_item", "Wadah setiap komentar"),
    ContainerOption("episode_comment_reply", "Wadah setiap balasan komentar"),
    ContainerOption("discussion_comment_item", "Wadah setiap komentar di diskusi"),
    ContainerOption("discussion_comment_reply", "Wadah setiap balasan di diskusi"),
)
private val characterOptions = listOf(
    ContainerOption("character_info", "Wadah informasi karakter"),
)
private val galleryOptions = listOf(
    ContainerOption("gallery_poster_card", "Wadah setiap poster"),
    ContainerOption("gallery_cover_card", "Wadah setiap cover"),
)
private val catalogOptions = listOf(
    ContainerOption("cuplix_rail_card", "Wadah kartu Cuplix di rail katalog"),
    ContainerOption("manra_rail_card", "Wadah kartu Manra di rail katalog"),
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
            "Aktifkan untuk menghilangkan pembungkus beserta latar, garis tepi, sudut, bayangan, dan padding dalamnya. Background setiap kartu anime terkait dan rekomendasi AniList juga bisa diatur secara terpisah.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        )
        ContainerOptionSection("Detail Anime", detailOptions, settings.flattenedContainers)
        ContainerOptionSection("Deskripsi Episode", episodeDescriptionOptions, settings.flattenedContainers)
        ContainerOptionSection("Diskusi dan Komentar", discussionOptions, settings.flattenedContainers)
        ContainerOptionSection("Karakter", characterOptions, settings.flattenedContainers)
        ContainerOptionSection("Galeri", galleryOptions, settings.flattenedContainers)
        ContainerOptionSection("Katalog", catalogOptions, settings.flattenedContainers)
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
            subtitle = "",
            shape = itemShape(index, options.size),
            checked = option.id in selected,
            enabled = true,
            onChange = { Appearance.setContainerFlattened(option.id, it) },
        )
    }
}
