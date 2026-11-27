package com.mpdplayer

import android.os.Handler
import android.os.Looper
import android.util.Log
import java.util.concurrent.CopyOnWriteArrayList

object EpgManager {
    // Stores: EPG_URL -> (Channel_Key -> EpgData)
    private val epgSourceData = mutableMapOf<String, Map<String, EpgData>>()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val listeners = CopyOnWriteArrayList<() -> Unit>()

    // Map: PlaylistName -> List of EPG URLs from that playlist
    private val playlistToEpgUrls = mutableMapOf<String, Set<String>>()

    fun updateData(sourceUrl: String, newData: Map<String, EpgData>) {
        if (newData.isEmpty()) return
        synchronized(epgSourceData) {
            epgSourceData[sourceUrl] = newData
            Log.d("EpgManager", "EPG updated for $sourceUrl. Keys: ${newData.size}")
        }
        mainHandler.post { listeners.forEach { it() } }
    }

    fun associatePlaylistWithEpg(playlistName: String, urls: List<String>) {
        synchronized(playlistToEpgUrls) {
            playlistToEpgUrls[playlistName] = urls.toSet()
        }
    }

    /** Lookup keys in priority order, built with the same normalization as EpgParser. */
    private fun lookupKeys(tvgId: String, name: String): List<String> {
        val keys = LinkedHashSet<String>()
        val id = tvgId.trim().lowercase()
        if (id.isNotBlank()) {
            keys.add(id)
            keys.add(EpgKey.normalized(id))
            keys.add(EpgKey.canonical(id))
        }
        val nameLower = name.trim().lowercase()
        if (nameLower.isNotBlank()) {
            keys.add(nameLower)
            keys.add(EpgKey.normalized(nameLower))
            keys.add(EpgKey.canonical(nameLower))
            // Legacy clean form, for EPG caches written by older app versions.
            val legacyClean = nameLower.replace("hd", "").replace("sd", "").replace("india", "").trim()
            if (legacyClean.length > 2) keys.add(legacyClean)
        }
        return keys.toList()
    }

    fun getEpgForChannel(channel: Channel, preferredPlaylistName: String? = null): EpgData? {
        val keys = lookupKeys(channel.tvgId, channel.name)
        if (keys.isEmpty()) return null

        synchronized(epgSourceData) {
            val preferredUrls = if (preferredPlaylistName != null) {
                playlistToEpgUrls[preferredPlaylistName] ?: emptySet()
            } else emptySet()

            preferredUrls.forEach { url ->
                epgSourceData[url]?.let { findInMap(it, keys)?.let { data -> return data } }
            }

            epgSourceData.forEach { (url, dataMap) ->
                if (url !in preferredUrls) {
                    findInMap(dataMap, keys)?.let { return it }
                }
            }
            return null
        }
    }

    private fun findInMap(dataMap: Map<String, EpgData>, keys: List<String>): EpgData? {
        keys.forEach { key -> dataMap[key]?.let { return it } }
        return null
    }

    // Legacy support
    fun getEpgForChannel(tvgId: String, channelName: String): EpgData? {
        val keys = lookupKeys(tvgId, channelName)
        synchronized(epgSourceData) {
            epgSourceData.values.forEach { dataMap ->
                findInMap(dataMap, keys)?.let { return it }
            }
        }
        return null
    }

    fun getPlaylistEpgMap(): Map<String, Set<String>> {
        synchronized(playlistToEpgUrls) {
            return playlistToEpgUrls.toMap()
        }
    }

    fun setPlaylistEpgMap(map: Map<String, Set<String>>) {
        synchronized(playlistToEpgUrls) {
            playlistToEpgUrls.clear()
            playlistToEpgUrls.putAll(map)
        }
    }

    fun hasData(): Boolean {
        synchronized(epgSourceData) {
            return epgSourceData.isNotEmpty()
        }
    }

    fun clearAll() {
        synchronized(epgSourceData) {
            epgSourceData.clear()
        }
        mainHandler.post { listeners.forEach { it() } }
    }

    fun addListener(l: () -> Unit) = listeners.add(l)
    fun removeListener(l: () -> Unit) = listeners.remove(l)
}
