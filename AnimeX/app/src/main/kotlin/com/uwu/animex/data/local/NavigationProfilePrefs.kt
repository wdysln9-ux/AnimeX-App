package com.uwu.animex.data.local

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class NavigationProfileTarget { ANIMEIN, ANILIST }

object NavigationProfilePrefs {
    private lateinit var appContext: Context
    private val _target = MutableStateFlow(NavigationProfileTarget.ANILIST)
    val target: StateFlow<NavigationProfileTarget> = _target.asStateFlow()

    fun init(context: Context) {
        if (::appContext.isInitialized) return
        appContext = context.applicationContext
        val stored = appContext.getSharedPreferences("navigation_profile", Context.MODE_PRIVATE)
            .getString("target", NavigationProfileTarget.ANILIST.name)
        _target.value = runCatching { NavigationProfileTarget.valueOf(stored.orEmpty()) }
            .getOrDefault(NavigationProfileTarget.ANILIST)
    }

    fun setTarget(value: NavigationProfileTarget) {
        _target.value = value
        if (::appContext.isInitialized) {
            appContext.getSharedPreferences("navigation_profile", Context.MODE_PRIVATE)
                .edit().putString("target", value.name).apply()
        }
    }
}
