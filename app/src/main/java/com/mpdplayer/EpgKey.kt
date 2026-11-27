package com.mpdplayer

/** Shared key normalization for EPG lookups (used by both parser and manager). */
object EpgKey {
    private val NON_ALNUM = Regex("[^a-z0-9]")
    private val QUALITY_TOKENS = Regex("(hd|sd|india)")

    fun normalized(value: String): String = NON_ALNUM.replace(value.lowercase().trim(), "")

    /** Canonical lookup key: alphanumeric, lowercase, with HD/SD/India tokens removed. */
    fun canonical(value: String): String {
        val norm = normalized(value)
        val stripped = QUALITY_TOKENS.replace(norm, "")
        return if (stripped.length >= 3) stripped else norm
    }
}
