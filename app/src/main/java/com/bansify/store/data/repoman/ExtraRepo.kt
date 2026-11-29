package com.bansify.store.data.repoman

/**
 * A third-party repository that speaks the F-Droid index format.
 *
 * The built-in shelves (F-Droid, IzzyOnDroid) stay as they are; these are repos
 * the user adds by URL — Guardian Project, Molly, Briar, microG and friends.
 */
data class ExtraRepo(
    /** Normalised repository URL, without a trailing slash. */
    val id: String,
    val name: String,
    val repoUrl: String,
    val indexUrl: String,
    val appCount: Int = 0,
    val releaseCount: Int = 0,
    val lastChecked: Long = 0,
    val error: String? = null,
) {
    val host: String get() = repoUrl.removePrefix("https://").removePrefix("http://").substringBefore('/')
}
