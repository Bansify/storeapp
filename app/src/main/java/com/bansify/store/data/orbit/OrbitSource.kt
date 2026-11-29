package com.bansify.store.data.orbit

/**
 * One app the user follows directly from the page it is published on.
 *
 * This is the Obtainium-style half of the store: the Bansify catalogue, F-Droid
 * and IzzyOnDroid stay the curated shelves, while Orbit lets someone paste a
 * repository or a direct APK link and keep that app updated from its own
 * releases — no Bansify server in the middle.
 */
data class OrbitSource(
    /** Normalised identity of the source: the repo path or the file URL. */
    val id: String,
    val url: String,
    /** github | gitlab | codeberg | direct */
    val host: String,
    val owner: String = "",
    val repo: String = "",
    val name: String = "",
    val packageName: String = "",
    val iconUrl: String? = null,
    val latestVersion: String = "",
    val latestUrl: String = "",
    val latestSize: Long = 0,
    val latestNotes: String = "",
    val lastChecked: Long = 0,
    val error: String? = null,
    /** stable | beta — beta also follows pre-releases. */
    val channel: String = CHANNEL_STABLE,
) {
    val isDirect: Boolean get() = host == "direct"
    val isBeta: Boolean get() = channel == CHANNEL_BETA
    val displayName: String get() = name.ifBlank { repo.ifBlank { url } }
    val hasRelease: Boolean get() = latestUrl.isNotBlank()

    companion object {
        const val CHANNEL_STABLE = "stable"
        const val CHANNEL_BETA = "beta"
    }
}
