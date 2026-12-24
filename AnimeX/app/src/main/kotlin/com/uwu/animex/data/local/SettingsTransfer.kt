package com.uwu.animex.data.local

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Transfers user-facing preferences only. Account credentials, tokens, history,
 * downloads and other personal data are intentionally excluded.
 */
object SettingsTransfer {
    private const val FORMAT = "animex-settings"
    private const val VERSION = 1

    private val allowedFiles = setOf(
        "appearance",
        "player",
        "home_sections",
        "navigation_prefs",
        "navigation_profile",
        "notification_prefs",
        "network_settings",
        "language",
        "sync_source",
        "animein_account",
        "cuplix",
        "episode_sort",
        "api_state",
    )

    fun export(context: Context): String {
        val root = JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
        val files = JSONObject()
        allowedFiles.sorted().forEach { name ->
            val values = context.getSharedPreferences(name, Context.MODE_PRIVATE).all
            if (values.isNotEmpty()) {
                val entries = JSONObject()
                values.forEach { (key, value) ->
                    val encoded = encode(value)
                    if (encoded != null) entries.put(key, encoded)
                }
                if (entries.length() > 0) files.put(name, entries)
            }
        }
        root.put("preferences", files)
        return root.toString(2)
    }

    fun import(context: Context, json: String): Int {
        val root = JSONObject(json)
        require(root.optString("format") == FORMAT) { "File bukan backup pengaturan AnimeX." }
        require(root.optInt("version") == VERSION) { "Versi file pengaturan tidak didukung." }
        val files = root.optJSONObject("preferences")
            ?: throw IllegalArgumentException("Data pengaturan tidak ditemukan.")
        var imported = 0
        allowedFiles.forEach { name ->
            val entries = files.optJSONObject(name) ?: return@forEach
            val editor = context.getSharedPreferences(name, Context.MODE_PRIVATE).edit()
            entries.keys().forEach { key ->
                val value = decode(entries.optJSONObject(key) ?: return@forEach)
                when (value) {
                    is String -> editor.putString(key, value)
                    is Boolean -> editor.putBoolean(key, value)
                    is Int -> editor.putInt(key, value)
                    is Long -> editor.putLong(key, value)
                    is Float -> editor.putFloat(key, value)
                    is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
                    else -> return@forEach
                }
                imported++
            }
            editor.apply()
        }
        require(imported > 0) { "Tidak ada pengaturan yang bisa diimpor." }
        return imported
    }

    private fun encode(value: Any?): JSONObject? {
        val type: String
        val encoded: Any
        when (value) {
            is String -> { type = "string"; encoded = value }
            is Boolean -> { type = "boolean"; encoded = value }
            is Int -> { type = "int"; encoded = value }
            is Long -> { type = "long"; encoded = value }
            is Float -> { type = "float"; encoded = value.toDouble() }
            is Set<*> -> {
                type = "string_set"
                encoded = JSONArray(value.filterIsInstance<String>().sorted())
            }
            else -> return null
        }
        return JSONObject().put("type", type).put("value", encoded)
    }

    private fun decode(item: JSONObject): Any? {
        val value = item.opt("value")
        return when (item.optString("type")) {
            "string" -> value as? String
            "boolean" -> value as? Boolean
            "int" -> (value as? Number)?.toInt()
            "long" -> (value as? Number)?.toLong()
            "float" -> (value as? Number)?.toFloat()
            "string_set" -> (value as? JSONArray)?.let { array ->
                buildSet { for (i in 0 until array.length()) array.optString(i).takeIf(String::isNotEmpty)?.let(::add) }
            }
            else -> null
        }
    }
}
