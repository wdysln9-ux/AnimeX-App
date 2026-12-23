package com.uwu.animex.cloudstream

import com.uwu.animex.data.model.Server
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Normalizer
import java.util.Locale

data class CloudStreamTitleMatch(val provider: String, val title: String, val url: String, val score: Int)
data class CloudStreamEpisodeMatch(
    val provider: String, val title: String, val url: String, val episodeData: String,
    val episodeNumber: Int?, val seasonNumber: Int?,
)
data class CloudStreamPlayableLink(
    val provider: String, val name: String, val url: String, val quality: Int,
    val referer: String?, val headers: Map<String, String>, val isM3u8: Boolean,
)

/** Non-blocking app-facing API for matching anime and resolving CloudStream episode links. */
object CloudStreamEpisodeBridge {
    private val stagedSources = ConcurrentHashMap<String, List<Server>>()

    fun stageSources(episodeId: String, sources: List<CloudStreamPlayableLink>) {
        if (episodeId.isBlank()) return
        val servers = sources.map { source ->
            Server(
                id = episodeId,
                link = source.url,
                quality = source.quality.takeIf { it > 0 }?.let { "${it}p" } ?: "Auto",
                name = "${source.provider} • ${source.name}",
                type = if (source.isM3u8) "hls" else "direct",
                domain = source.provider,
                headers = source.headers,
                referer = source.referer,
            )
        }.sortedByDescending { it.qualityValue }
        if (servers.isNotEmpty()) stagedSources[episodeId] = servers
    }

    fun takeStagedSources(episodeId: String): List<Server>? = stagedSources.remove(episodeId)

    private fun normalize(value: String): String =
        Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
            .replace(Regex("\\b(1st|first) season\\b"), "season 1")
            .replace(Regex("\\b(2nd|second) season\\b"), "season 2")
            .replace(Regex("\\b(3rd|third) season\\b"), "season 3")
            .replace(Regex("\\b(4th|fourth) season\\b"), "season 4")
            .replace(Regex("\\b(\\d+)(st|nd|rd|th) season\\b"), "season $1")
            .replace(Regex("\\s+"), " ")

    private fun similarity(left: String, right: String): Int {
        val a = normalize(left); val b = normalize(right)
        if (a.isBlank() || b.isBlank()) return 0
        if (a == b) return 100
        if (a.contains(b) || b.contains(a)) return 88
        val aw = a.split(" ").toSet(); val bw = b.split(" ").toSet()
        val union = (aw + bw).size
        return if (union == 0) 0 else ((aw intersect bw).size * 100) / union
    }

    suspend fun findAnime(
        title: String,
        aliases: List<String> = emptyList(),
        providers: List<String> = emptyList(),
        minimumScore: Int = 45,
    ): List<CloudStreamTitleMatch> = withContext(Dispatchers.IO) {
        val queries = (listOf(title) + aliases).map(String::trim).filter(String::isNotBlank).distinct()
        // Resolve the installed provider list on Dispatchers.IO as well; the runtime may
        // need to initialize plugin metadata and must never block the Compose caller.
        val activeProviders = providers.ifEmpty {
            CloudStreamRuntime.providers().mapNotNull { it["name"] as? String }
        }
        activeProviders.flatMap { provider ->
            queries.flatMap { query ->
                runCatching { CloudStreamRuntime.search(provider, query) }.getOrDefault(emptyList())
                    .mapNotNull { item ->
                        val resultTitle = item["title"] as? String ?: return@mapNotNull null
                        val url = item["url"] as? String ?: return@mapNotNull null
                        val score = queries.maxOf { similarity(it, resultTitle) }
                        if (score < minimumScore) null else CloudStreamTitleMatch(provider, resultTitle, url, score)
                    }
            }
        }.distinctBy { "${it.provider}|${it.url}" }
            .sortedWith(compareByDescending<CloudStreamTitleMatch> { it.score }.thenBy { it.provider })
    }

    suspend fun findEpisodes(match: CloudStreamTitleMatch): List<CloudStreamEpisodeMatch> =
        withContext(Dispatchers.IO) {
            val detail = CloudStreamRuntime.loadAnime(match.provider, match.url) ?: return@withContext emptyList()
            val episodes = detail["episodes"] as? List<*> ?: return@withContext emptyList()
            episodes.mapNotNull { raw ->
                val item = raw as? Map<*, *> ?: return@mapNotNull null
                val data = item["data"] as? String ?: return@mapNotNull null
                CloudStreamEpisodeMatch(
                    provider = match.provider,
                    title = item["name"] as? String ?: "Episode",
                    url = match.url,
                    episodeData = data,
                    episodeNumber = (item["episode"] as? Number)?.toInt(),
                    seasonNumber = (item["season"] as? Number)?.toInt(),
                )
            }.sortedWith(compareBy<CloudStreamEpisodeMatch> { it.seasonNumber ?: 1 }.thenBy { it.episodeNumber ?: Int.MAX_VALUE })
        }

    suspend fun resolve(episode: CloudStreamEpisodeMatch, fast: Boolean = true): List<CloudStreamPlayableLink> =
        withContext(Dispatchers.IO) {
            val result = CloudStreamRuntime.resolve(episode.provider, episode.episodeData, fast)
            val sources = result["sources"] as? List<*> ?: return@withContext emptyList()
            sources.mapNotNull { raw ->
                val item = raw as? Map<*, *> ?: return@mapNotNull null
                val url = item["url"] as? String ?: return@mapNotNull null
                val headers = (item["headers"] as? Map<*, *>)?.mapNotNull { (k, v) ->
                    if (k is String && v is String) k to v else null
                }?.toMap().orEmpty()
                CloudStreamPlayableLink(
                    provider = episode.provider,
                    name = item["name"] as? String ?: episode.provider,
                    url = url,
                    quality = (item["quality"] as? Number)?.toInt() ?: 0,
                    referer = item["referer"] as? String,
                    headers = headers,
                    isM3u8 = item["isM3u8"] as? Boolean ?: url.contains(".m3u8", true),
                )
            }
        }
}
