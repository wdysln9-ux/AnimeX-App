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
    Bookmark("bookmark"),
    Profile("profile"),
    GlobalChat("global_chat"),
    Notifications("notifications"),
    Settings("settings"),
}

enum class NavigationBarPosition { TOP, BOTTOM }

data class NavigationLayout(
    val order: List<NavigationEntry> = NavigationEntry.entries,
    val hidden: Set<NavigationEntry> = setOf(NavigationEntry.Profile),
    val position: NavigationBarPosition = NavigationBarPosition.BOTTOM,
) {
    val isDefault: Boolean
        get() = order == NavigationEntry.entries &&
            hidden == setOf(NavigationEntry.Profile) &&
            position == NavigationBarPosition.BOTTOM
}

object NavigationPrefs {
    private const val FILE = "navigation_prefs"
    private const val ORDER = "order"
    private const val HIDDEN = "hidden"
    private const val POSITION = "position"
    private lateinit var appContext: Context
    private val _layout = MutableStateFlow(NavigationLayout())
    val layout: StateFlow<NavigationLayout> = _layout.asStateFlow()

    fun init(context: Context) {
        if (::appContext.isInitialized) return
        appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        val hiddenRaw = prefs.getString(HIDDEN, null)
        _layout.value = build(
            parse(prefs.getString(ORDER, null)),
            hiddenRaw?.let { parse(it).toSet() } ?: setOf(NavigationEntry.Profile),
            runCatching { NavigationBarPosition.valueOf(prefs.getString(POSITION, NavigationBarPosition.BOTTOM.name).orEmpty()) }
                .getOrDefault(NavigationBarPosition.BOTTOM),
        )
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

    fun setPosition(position: NavigationBarPosition) {
        _layout.update { it.copy(position = position) }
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
        position: NavigationBarPosition,
    ) = NavigationLayout(
        order + NavigationEntry.entries.filterNot { it in order },
        hidden - NavigationEntry.Settings,
        position,
    )

    private fun persist() {
        if (!::appContext.isInitialized) return
        val value = _layout.value
        appContext.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putString(ORDER, value.order.joinToString(",") { it.key })
            .putString(HIDDEN, value.hidden.joinToString(",") { it.key })
            .putString(POSITION, value.position.name)
            .apply()
    }
}
