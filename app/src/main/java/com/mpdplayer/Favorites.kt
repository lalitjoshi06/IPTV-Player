package com.mpdplayer

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/** Single source of truth for the favorites list stored in SharedPreferences. */
object Favorites {
    private const val PREFS_NAME = "mpd_player_prefs"
    private const val KEY = "favorites_list"
    private val gson = Gson()
    private val listType = object : TypeToken<MutableList<String>>() {}.type

    fun get(context: Context): MutableList<String> = try {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY, "[]")
        val stored: MutableList<String> = gson.fromJson(raw, listType) ?: mutableListOf()
        val seen = HashSet<String>()
        stored.filterTo(mutableListOf()) { key -> key.isNotBlank() && seen.add(key) }
    } catch (e: Exception) {
        mutableListOf()
    }

    fun save(context: Context, keys: List<String>) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY, gson.toJson(keys)).apply()
    }

    /** Key used by older app versions, still honoured when reading favorites. */
    fun legacyKey(channel: Channel): String = channel.tvgId.ifBlank { channel.name }

    fun contains(context: Context, channel: Channel): Boolean {
        val keys = get(context)
        val key = Channel.favoriteKey(channel)
        val legacy = legacyKey(channel)
        return keys.contains(key) || (legacy != key && keys.contains(legacy))
    }

    /** @return true if the channel is a favorite after the toggle. */
    fun toggle(context: Context, channel: Channel): Boolean {
        val keys = get(context)
        val key = Channel.favoriteKey(channel)
        val legacy = legacyKey(channel)
        val wasFavorite = keys.contains(key) || (legacy != key && keys.contains(legacy))

        if (wasFavorite) {
            keys.remove(key)
            if (legacy != key) keys.remove(legacy)
        } else {
            // Never keep both the modern and the legacy key for the same channel.
            if (legacy != key) keys.remove(legacy)
            keys.add(key)
        }
        save(context, keys)
        return !wasFavorite
    }
}
