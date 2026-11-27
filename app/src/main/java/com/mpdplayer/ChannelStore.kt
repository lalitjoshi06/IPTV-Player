package com.mpdplayer

/**
 * In-process registry of the loaded channels.
 *
 * Activities used to serialize the entire channel list as a Gson string in an
 * Intent extra. With large playlists that exceeds the Binder transaction limit
 * and causes TransactionTooLargeException. The registry keeps the list in
 * memory instead; Intents only carry the identifiers needed to resolve a
 * channel.
 */
object ChannelStore {
    @Volatile
    private var snapshot: List<Channel> = emptyList()

    fun update(channels: List<Channel>) {
        snapshot = channels.toList()
    }

    fun all(): List<Channel> = snapshot

    fun find(mpdUrl: String, tvgId: String = "", name: String = ""): Channel? {
        if (mpdUrl.isNotBlank()) {
            snapshot.firstOrNull { it.mpdUrl == mpdUrl }?.let { return it }
            snapshot.firstOrNull { source -> source.sources.any { it.url == mpdUrl } }?.let { return it }
        }
        if (tvgId.isNotBlank()) {
            snapshot.firstOrNull { it.tvgId.equals(tvgId, ignoreCase = true) }?.let { return it }
        }
        if (name.isNotBlank()) {
            snapshot.firstOrNull { it.name.equals(name, ignoreCase = true) }?.let { return it }
        }
        return null
    }
}
