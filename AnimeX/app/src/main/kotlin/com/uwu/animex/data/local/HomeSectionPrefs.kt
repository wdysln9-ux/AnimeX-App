package com.uwu.animex.data.local

import android.content.Context
import com.uwu.animex.R
import com.uwu.animex.core.storage.PrefKeys
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject

enum class HomeSection(
    val key: String,
    private val titleProvider: () -> String,
) {
    Cuplix("cuplix", { "Cuplix" }),
    Manra("manra", { AppStrings.get(R.string.str_manra) }),
    ContinueWatching("history", { AppStrings.get(R.string.str_continue_watching) }),
    NewEpisodes("update", { AppStrings.get(R.string.str_new_episodes) }),
    Hot("hot", { AppStrings.get(R.string.str_trending) }),
    NewTitles("new", { AppStrings.get(R.string.str_new_titles) }),
    Today("today", { AppStrings.get(R.string.str_today_s_schedule) }),
    Waiting("waiting", { AppStrings.get(R.string.str_most_anticipated) }),
    Popular("popular", { AppStrings.get(R.string.str_popular) }),
    Random("random", { "Jas Por Yu" }),

    ;

    val title: String
        get() = titleProvider()
}

enum class HomeCardStyle(val label: String) {
    Portrait("Portrait"), Trending("Trending"), Popular("Popular"), NewTitle("Judul Baru"), Waiting("Paling Ditunggu"), ContinueWatching("Lanjut Tonton"),
}

enum class HomeCardElement(val label: String) {
    Title("Judul"), Genre("Genre"), Label("Label episode / jenis"),
    Views("Jumlah penonton"), Favorites("Favorit / skor"),
    ReleaseDate("Tanggal rilis"), Schedule("Jadwal tayang"),
    Synopsis("Sinopsis"), Rank("Peringkat"),
    ContinuePoster("Poster episode"), ContinuePlayIcon("Ikon putar"),
    ContinueTitle("Judul anime"), ContinueEpisode("Nomor episode"),
    ContinueTime("Waktu menonton"), ContinueProgress("Progress menonton"),
}

fun defaultHomeCardStyle(section: HomeSection): HomeCardStyle = when (section) {
    HomeSection.ContinueWatching -> HomeCardStyle.ContinueWatching
    HomeSection.Hot, HomeSection.Random -> HomeCardStyle.Trending
    HomeSection.Popular -> HomeCardStyle.Popular
    HomeSection.NewTitles -> HomeCardStyle.NewTitle
    HomeSection.Waiting -> HomeCardStyle.Waiting
    else -> HomeCardStyle.Portrait
}

data class HomeSectionLayout(
    val order: List<HomeSection> = HomeSection.entries,
    val hidden: Set<HomeSection> = emptySet(),
    val cardStyles: Map<HomeSection, HomeCardStyle> = emptyMap(),
    val hiddenCardElements: Map<HomeSection, Set<HomeCardElement>> = emptyMap(),
    val flatCards: Boolean = false,
) {
    val isDefault: Boolean get() = order == HomeSection.entries && hidden.isEmpty() && cardStyles.isEmpty() && hiddenCardElements.isEmpty() && !flatCards
    fun cardStyle(section: HomeSection): HomeCardStyle = cardStyles[section] ?: defaultHomeCardStyle(section)
    fun hiddenElements(section: HomeSection): Set<HomeCardElement> = hiddenCardElements[section].orEmpty()
}

object HomeSectionPrefs {
    private const val HIDDEN_KEY = "hidden_sections"
    private const val CARD_STYLES_KEY = "card_styles"
    private const val HIDDEN_CARD_ELEMENTS_KEY = "hidden_card_elements"
    private const val FLAT_CARDS_KEY = "flat_home_cards"
    private lateinit var appContext: Context

    private val _layout = MutableStateFlow(HomeSectionLayout())
    val layout: StateFlow<HomeSectionLayout> = _layout.asStateFlow()

    fun init(context: Context) {
        if (::appContext.isInitialized) return
        appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PrefKeys.HomeSection.FILE, Context.MODE_PRIVATE)
        _layout.value = build(
            parse(prefs.getString(PrefKeys.HomeSection.ORDER, null)),
            parse(prefs.getString(HIDDEN_KEY, null)).toSet(),
            parseCardStyles(prefs.getString(CARD_STYLES_KEY, null)),
            parseHiddenCardElements(prefs.getString(HIDDEN_CARD_ELEMENTS_KEY, null)),
            prefs.getBoolean(FLAT_CARDS_KEY, false),
        )
    }

    fun move(
        section: HomeSection,
        delta: Int,
        among: List<HomeSection> = HomeSection.entries,
    ) {
        _layout.update { current ->
            val other = among.indexOf(section).takeIf { it >= 0 }?.let { among.getOrNull(it + delta) }
            if (other == null) {
                current
            } else {
                val list = current.order.toMutableList()
                val first = list.indexOf(section)
                val second = list.indexOf(other)
                list[first] = other
                list[second] = section
                current.copy(order = list)
            }
        }
        persist()
    }

    fun setHidden(section: HomeSection, hidden: Boolean) {
        _layout.update { current ->
            current.copy(hidden = if (hidden) current.hidden + section else current.hidden - section)
        }
        persist()
    }

    fun setFlatCards(enabled: Boolean) {
        _layout.update { it.copy(flatCards = enabled) }
        persist()
    }

    fun setCardStyle(section: HomeSection, style: HomeCardStyle) {
        _layout.update { current ->
            val styles = current.cardStyles.toMutableMap()
            styles[section] = style
            current.copy(cardStyles = styles)
        }
        persist()
    }

    fun setCardElementHidden(section: HomeSection, element: HomeCardElement, hidden: Boolean) {
        _layout.update { current ->
            val elements = current.hiddenCardElements.toMutableMap()
            val sectionElements = elements[section].orEmpty().toMutableSet()
            if (hidden) sectionElements.add(element) else sectionElements.remove(element)
            if (sectionElements.isEmpty()) elements.remove(section) else elements[section] = sectionElements
            current.copy(hiddenCardElements = elements)
        }
        persist()
    }

    fun reset() {
        _layout.value = HomeSectionLayout()
        persist()
    }

    fun exportJson(): JSONObject =
        JSONObject()
            .put("order", JSONArray(_layout.value.order.map { it.key }))
            .put("hidden", JSONArray(_layout.value.hidden.map { it.key }))
            .put("cardStyles", JSONObject(_layout.value.cardStyles.mapKeys { it.key.key }.mapValues { it.value.name }))
            .put("hiddenCardElements", JSONObject(_layout.value.hiddenCardElements.mapKeys { it.key.key }.mapValues { it.value.map { element -> element.name } }))
            .put("flatCards", _layout.value.flatCards)

    fun restoreJson(o: JSONObject) {
        val order = o.optJSONArray("order")?.let { arr ->
            parse((0 until arr.length()).joinToString(",") { arr.optString(it) })
        }
        val hidden = o.optJSONArray("hidden")?.let { arr ->
            parse((0 until arr.length()).joinToString(",") { arr.optString(it) }).toSet()
        }.orEmpty()
        val styleJson = o.optJSONObject("cardStyles")
        val styles = styleJson?.let { json -> HomeSection.entries.mapNotNull { section ->
            HomeCardStyle.entries.firstOrNull { it.name == json.optString(section.key) }?.let { section to it }
        }.toMap() }.orEmpty()
        val hiddenElements = o.optJSONObject("hiddenCardElements")?.let { json ->
            HomeSection.entries.mapNotNull { section ->
                val arr = json.optJSONArray(section.key) ?: return@mapNotNull null
                val values = (0 until arr.length()).mapNotNull { i -> HomeCardElement.entries.firstOrNull { it.name == arr.optString(i) } }.toSet()
                if (values.isEmpty()) null else section to values
            }.toMap()
        }.orEmpty()
        _layout.value = build(order.orEmpty(), hidden, styles, hiddenElements, o.optBoolean("flatCards", false))
        persist()
    }

    private fun parse(raw: String?): List<HomeSection> =
        raw
            .orEmpty()
            .split(',')
            .mapNotNull { key -> HomeSection.entries.firstOrNull { it.key == key } }
            .distinct()

    private fun parseCardStyles(raw: String?): Map<HomeSection, HomeCardStyle> = runCatching {
        val json = JSONObject(raw.orEmpty())
        HomeSection.entries.mapNotNull { section -> HomeCardStyle.entries.firstOrNull { it.name == json.optString(section.key) }?.let { section to it } }.toMap()
    }.getOrDefault(emptyMap())

    private fun parseHiddenCardElements(raw: String?): Map<HomeSection, Set<HomeCardElement>> = runCatching {
        val json = JSONObject(raw.orEmpty())
        HomeSection.entries.mapNotNull { section ->
            val arr = json.optJSONArray(section.key) ?: return@mapNotNull null
            val values = (0 until arr.length()).mapNotNull { i -> HomeCardElement.entries.firstOrNull { it.name == arr.optString(i) } }.toSet()
            if (values.isEmpty()) null else section to values
        }.toMap()
    }.getOrDefault(emptyMap())

    private fun build(order: List<HomeSection>, hidden: Set<HomeSection> = emptySet(), cardStyles: Map<HomeSection, HomeCardStyle> = emptyMap(), hiddenCardElements: Map<HomeSection, Set<HomeCardElement>> = emptyMap(), flatCards: Boolean = false): HomeSectionLayout =
        HomeSectionLayout(order + HomeSection.entries.filterNot { it in order }, hidden, cardStyles, hiddenCardElements, flatCards)

    private fun persist() {
        if (!::appContext.isInitialized) return
        val value = _layout.value
        appContext
            .getSharedPreferences(PrefKeys.HomeSection.FILE, Context.MODE_PRIVATE)
            .edit()
            .putString(PrefKeys.HomeSection.ORDER, value.order.joinToString(",") { it.key })
            .putString(HIDDEN_KEY, value.hidden.joinToString(",") { it.key })
            .putString(CARD_STYLES_KEY, JSONObject(value.cardStyles.mapKeys { it.key.key }.mapValues { it.value.name }).toString())
            .putString(HIDDEN_CARD_ELEMENTS_KEY, JSONObject(value.hiddenCardElements.mapKeys { it.key.key }.mapValues { it.value.map { element -> element.name } }).toString())
            .putBoolean(FLAT_CARDS_KEY, value.flatCards)
            .apply()
    }
}
