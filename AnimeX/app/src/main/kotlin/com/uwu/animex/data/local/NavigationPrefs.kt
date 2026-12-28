package com.uwu.animex.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray

enum class NavigationEntry(val key: String) {
    Home("home"),
    Schedule("schedule"),
    Explore("explore"),
    Search("search"),
    Bookmark("bookmark"),
    Profile("profile"),
    GlobalChat("global_chat"),
    Nobar("nobar"),
    Notifications("notifications"),
    Settings("settings"),
}

enum class NavigationBarPosition { TOP, BOTTOM }

data class NavigationLayout(
    val order: List<NavigationEntry> = NavigationEntry.entries,
    val hidden: Set<NavigationEntry> = setOf(NavigationEntry.Nobar),
    val top: Set<NavigationEntry> = emptySet(),
) {
    val isDefault: Boolean
        get() = order == NavigationEntry.entries &&
            hidden == setOf(NavigationEntry.Nobar) &&
            top.isEmpty()
}

object NavigationPrefs {
    private const val FILE = "navigation_prefs"
    private const val ORDER = "order"
    private const val HIDDEN = "hidden"
    private const val TOP = "top"
    private const val FOLLOW_SWIPE = "follow_swipe"
    private const val ENABLE_MAIN_PAGE_SWIPE = "enable_main_page_swipe"
    private const val SHOW_SCHEDULE_BADGE = "show_schedule_badge"
    private lateinit var appContext: Context
    private val _layout = MutableStateFlow(NavigationLayout())
    val layout: StateFlow<NavigationLayout> = _layout.asStateFlow()
    private val _followSwipe = MutableStateFlow(false)
    val followSwipe: StateFlow<Boolean> = _followSwipe.asStateFlow()
    private val _mainPageSwipeEnabled = MutableStateFlow(true)
    val mainPageSwipeEnabled: StateFlow<Boolean> = _mainPageSwipeEnabled.asStateFlow()
    private val _showScheduleBadge = MutableStateFlow(true)
    val showScheduleBadge: StateFlow<Boolean> = _showScheduleBadge.asStateFlow()

    fun init(context: Context) {
        if (::appContext.isInitialized) return
        appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        _followSwipe.value = prefs.getBoolean(FOLLOW_SWIPE, false)
        _mainPageSwipeEnabled.value = prefs.getBoolean(ENABLE_MAIN_PAGE_SWIPE, true)
        _showScheduleBadge.value = prefs.getBoolean(SHOW_SCHEDULE_BADGE, true)
        val hiddenRaw = prefs.getString(HIDDEN, null)
        val orderRaw = prefs.getString(ORDER, null)
        val defaultHidden = if (orderRaw.orEmpty().split(',').contains(NavigationEntry.Nobar.key)) {
            emptySet()
        } else {
            setOf(NavigationEntry.Nobar)
        }
        _layout.value = build(
            parse(orderRaw),
            (hiddenRaw?.let { parse(it).toSet() - NavigationEntry.Profile } ?: emptySet()) + defaultHidden,
            parse(prefs.getString(TOP, null)).toSet().ifEmpty {
                if (prefs.getString(TOP, null) == null &&
                    runCatching { NavigationBarPosition.valueOf(prefs.getString("position", NavigationBarPosition.BOTTOM.name).orEmpty()) }
                        .getOrDefault(NavigationBarPosition.BOTTOM) == NavigationBarPosition.TOP
                ) NavigationEntry.entries.toSet() else emptySet()
            },
        )
    }

    fun setMainPageSwipeEnabled(enabled: Boolean) {
        _mainPageSwipeEnabled.value = enabled
        if (::appContext.isInitialized) {
            appContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
                .putBoolean(ENABLE_MAIN_PAGE_SWIPE, enabled)
                .apply()
        }
    }

    fun setFollowSwipe(enabled: Boolean) {
        _followSwipe.value = enabled
        if (::appContext.isInitialized) {
            appContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
                .putBoolean(FOLLOW_SWIPE, enabled)
                .apply()
        }
    }

    fun setShowScheduleBadge(enabled: Boolean) {
        _showScheduleBadge.value = enabled
        if (::appContext.isInitialized) {
            appContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
                .putBoolean(SHOW_SCHEDULE_BADGE, enabled)
                .apply()
        }
    }

    fun move(entry: NavigationEntry, delta: Int) {
        _layout.update { current ->
            val index = current.order.indexOf(entry)
            val target = current.order.getOrNull(index + delta) ?: return@update current
            val order = current.order.toMutableList()
            order[index] = target
            order[index + delta] = entry
            current.copy(order = order)
        }
        persist()
    }

    fun setHidden(entry: NavigationEntry, hidden: Boolean) {
        if (entry == NavigationEntry.Settings) return
        _layout.update { current ->
            current.copy(hidden = if (hidden) current.hidden + entry else current.hidden - entry)
        }
        persist()
    }

    fun setTop(entry: NavigationEntry, top: Boolean) {
        _layout.update { current ->
            current.copy(top = if (top) current.top + entry else current.top - entry)
        }
        persist()
    }

    fun reset() {
        _layout.value = NavigationLayout()
        persist()
    }

    private fun parse(raw: String?): List<NavigationEntry> =
        raw.orEmpty().split(',').mapNotNull { key ->
            NavigationEntry.entries.firstOrNull { it.key == key }
        }.distinct()

    private fun build(
        order: List<NavigationEntry>,
        hidden: Set<NavigationEntry>,
        top: Set<NavigationEntry>,
    ) = NavigationLayout(
        order = order + NavigationEntry.entries.filterNot { it in order },
        hidden = hidden - NavigationEntry.Settings,
        top = top,
    )

    private fun persist() {
        if (!::appContext.isInitialized) return
        val value = _layout.value
        appContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putString(ORDER, value.order.joinToString(",") { it.key })
            .putString(HIDDEN, value.hidden.joinToString(",") { it.key })
            .putString(TOP, value.top.joinToString(",") { it.key })
            .apply()
    }
}
