package com.uwu.animex.data.api

import android.content.Context
import com.apollographql.apollo.api.Optional
import com.apollographql.cache.normalized.FetchPolicy
import com.google.gson.reflect.TypeToken
import com.uwu.animex.core.cache.CacheKind
import com.uwu.animex.core.cache.CachePolicy
import com.uwu.animex.core.cache.JsonDiskCache
import com.uwu.animex.core.cache.TtlCache
import com.uwu.animex.core.network.runSuspendCatching
import com.uwu.animex.data.mal.Mal
import com.uwu.animex.data.model.Movie
import com.uwu.animex.graphql.GetCharacterDetailQuery
import com.uwu.animex.graphql.GetCharactersByMalIdQuery
import com.uwu.animex.graphql.GetCharactersBySearchQuery
import com.uwu.animex.graphql.fragment.CharacterMediaFields
import com.uwu.animex.sync.anilist.AniListApolloClient
import com.uwu.animex.graphql.type.CharacterRole as GqlCharacterRole

enum class CharacterRole { MAIN, SUPPORTING, BACKGROUND }

data class Person(
    val name: String,
    val image: String?,
)

data class AnimeCharacter(
    val id: Int? = null,
    val character: Person,
    val role: CharacterRole?,
    val voiceActor: Person?,
)

data class CharacterDetail(
    val id: Int,
    val romajiName: String,
    val nativeName: String?,
    val aliases: List<String>,
    val image: String?,
    val description: String?,
    val gender: String?,
    val age: String?,
    val birthday: String?,
    val siteUrl: String?,
)

internal object TitleNoise {
    val parenBracket = Regex("\\(.*?\\)|\\[.*?]")
    val subIndo = Regex("(?i)subtitle indonesia|sub indo")
    val whitespace = Regex("\\s+")
}

object CharacterRepo {
    private val listType = object : TypeToken<List<AnimeCharacter>>() {}.type
    private val disk = JsonDiskCache(dirName = "characters_cache", maxFiles = 512)
    private val cache =
        TtlCache<String, List<AnimeCharacter>>(maxEntries = 40, ttlMs = { CachePolicy.ttlMs(CacheKind.STABLE) })
    private val detailCache =
        TtlCache<Int, CharacterDetail>(maxEntries = 120, ttlMs = { CachePolicy.ttlMs(CacheKind.STABLE) })

    fun init(context: Context) {
        disk.init(context)
    }

    fun trim() {
        disk.trim(CachePolicy.ttlMs(CacheKind.STABLE))
    }

    fun clearCache() {
        cache.clear()
        detailCache.clear()
        disk.clear()
    }

    suspend fun load(movie: Movie): List<AnimeCharacter> {
        val key = movie.id ?: return emptyList()
        cache.get(key)?.let { return it }
        disk.read<List<AnimeCharacter>>(key, listType, CachePolicy.ttlMs(CacheKind.STABLE))?.let {
            cache.put(key, it)
            return it
        }

        val result = runSuspendCatching { fetch(movie) }.getOrNull() ?: return emptyList()
        cache.put(key, result)
        if (result.isNotEmpty()) disk.write(key, result)
        return result
    }

    suspend fun loadDetail(id: Int): CharacterDetail? {
        detailCache.get(id)?.let { return it }
        val detail = runSuspendCatching {
            val character =
                AniListApolloClient.queryOrNull(
                    GetCharacterDetailQuery(id = Optional.present(id)),
                    fetchPolicy = FetchPolicy.CacheFirst,
                )?.Character ?: return@runSuspendCatching null
            val name = character.name
            CharacterDetail(
                id = character.id,
                romajiName = pickName(name?.userPreferred, name?.full, name?.native) ?: "",
                nativeName = name?.native?.takeIf { it.isNotBlank() },
                aliases = name?.alternative.orEmpty().filterNotNull().filter { it.isNotBlank() }.distinct(),
                image = pickImage(character.image?.large, character.image?.medium),
                description = character.description?.takeIf { it.isNotBlank() },
                gender = character.gender?.takeIf { it.isNotBlank() },
                age = character.age?.takeIf { it.isNotBlank() },
                birthday = listOfNotNull(character.dateOfBirth?.day, character.dateOfBirth?.month, character.dateOfBirth?.year)
                    .takeIf { it.isNotEmpty() }?.joinToString("/") ,
                siteUrl = character.siteUrl,
            )
        }.getOrNull() ?: return null
        detailCache.put(id, detail)
        return detail
    }

    private suspend fun fetch(movie: Movie): List<AnimeCharacter> {
        Mal.malIdFor(movie.id)?.let { malId ->
            val media =
                AniListApolloClient
                    .queryOrNull(
                        GetCharactersByMalIdQuery(idMal = Optional.present(malId)),
                        fetchPolicy = FetchPolicy.CacheFirst,
                    )?.Media
                    ?.characterMediaFields
            if (media != null) return parse(media)
        }

        for (q in titleQueries(movie.title.orEmpty())) {
            val media =
                AniListApolloClient
                    .queryOrNull(
                        GetCharactersBySearchQuery(search = Optional.present(q)),
                        fetchPolicy = FetchPolicy.CacheFirst,
                    )?.Media
                    ?.characterMediaFields
            if (media != null) {
                val list = parse(media)
                if (list.isNotEmpty()) return list
            }
        }
        return emptyList()
    }

    private fun titleQueries(title: String): List<String> {
        val noParen = title.replace(TitleNoise.parenBracket, " ")
        val clean = noParen.replace(TitleNoise.subIndo, " ")
        return listOf(title, clean)
            .map { it.replace(TitleNoise.whitespace, " ").trim().take(64) }
            .filter { it.length >= 3 }
            .distinct()
    }

    private fun parse(media: CharacterMediaFields): List<AnimeCharacter> {
        val edges = media.characters?.edges ?: return emptyList()
        return edges.mapNotNull { edge ->
            val node = edge?.node ?: return@mapNotNull null
            val name =
                pickName(node.name?.userPreferred, node.name?.full, node.name?.native)
                    ?: return@mapNotNull null
            val charImage = pickImage(node.image?.large, node.image?.medium)
            AnimeCharacter(
                id = node.id,
                character = Person(name, charImage),
                role =
                    when (edge.role) {
                        GqlCharacterRole.MAIN -> CharacterRole.MAIN
                        GqlCharacterRole.SUPPORTING -> CharacterRole.SUPPORTING
                        GqlCharacterRole.BACKGROUND -> CharacterRole.BACKGROUND
                        else -> null
                    },
                voiceActor =
                    edge.voiceActors
                        ?.firstNotNullOfOrNull { va ->
                            if (va == null) return@firstNotNullOfOrNull null
                            val vaName =
                                pickName(va.name?.userPreferred, va.name?.full, va.name?.native)
                                    ?: return@firstNotNullOfOrNull null
                            Person(vaName, pickImage(va.image?.large, va.image?.medium))
                        },
            )
        }
    }

    private fun pickName(
        userPreferred: String?,
        full: String?,
        native: String?,
    ): String? =
        userPreferred?.takeIf { it.isNotBlank() }
            ?: full?.takeIf { it.isNotBlank() }
            ?: native?.takeIf { it.isNotBlank() }

    private fun pickImage(
        large: String?,
        medium: String?,
    ): String? = large?.takeIf { it.isNotBlank() } ?: medium?.takeIf { it.isNotBlank() }
}
