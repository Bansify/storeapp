package com.bansify.store.data.orbit

import android.content.Context
import com.bansify.store.core.AppGraph
import com.bansify.store.data.download.DownloadTask
import com.bansify.store.data.install.InstallMethod
import com.bansify.store.data.model.StoreApp
import com.bansify.store.data.model.StoreRelease
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Follows apps from the page they are published on.
 *
 * Resolution is deliberately narrow and honest: GitHub, GitLab and Codeberg
 * release APIs, or a direct APK URL. No scraping and no mirror guessing — if a
 * project does not publish a release asset we say so instead of inventing one.
 *
 * Each source has a channel. "stable" ignores pre-releases; "beta" follows the
 * newest release even when the host marks it as a pre-release.
 */
class OrbitRepository(
    private val context: Context,
    private val http: OkHttpClient,
) {

    private val file = File(context.filesDir, "orbit_sources.json")
    private val mutex = Mutex()
    private val _sources = MutableStateFlow<List<OrbitSource>>(emptyList())
    val sources: StateFlow<List<OrbitSource>> = _sources.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val api = http.newBuilder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    // ── Persistence ─────────────────────────────────────────────────────────

    suspend fun load() = withContext(Dispatchers.IO) {
        val parsed = runCatching {
            if (!file.exists()) emptyList() else decode(file.readText())
        }.getOrDefault(emptyList())
        _sources.value = parsed
    }

    private suspend fun persist(list: List<OrbitSource>) = withContext(Dispatchers.IO) {
        runCatching { file.writeText(encode(list)) }
        _sources.value = list
    }

    // ── Public API ──────────────────────────────────────────────────────────

    /** Adds a repository or APK URL, resolving its newest release first. */
    suspend fun add(rawUrl: String): Result<OrbitSource> = mutex.withLock {
        val parsed = parseUrl(rawUrl) ?: return@withLock Result.failure(
            IllegalArgumentException("Paste a GitHub, GitLab or Codeberg repository, or a direct .apk link."),
        )
        if (_sources.value.any { it.id == parsed.id }) {
            return@withLock Result.failure(IllegalArgumentException("That source is already in Orbit."))
        }
        _busy.value = true
        try {
            val resolved = resolve(parsed)
            persist(_sources.value + resolved)
            Result.success(resolved)
        } catch (error: Throwable) {
            val failed = parsed.copy(error = error.message ?: "Could not read the releases")
            persist(_sources.value + failed)
            Result.failure(error)
        } finally {
            _busy.value = false
        }
    }

    suspend fun refresh(id: String) = mutex.withLock {
        val current = _sources.value.firstOrNull { it.id == id } ?: return@withLock
        _busy.value = true
        try {
            val resolved = runCatching { resolve(current) }
                .getOrElse { current.copy(error = it.message ?: "Could not read the releases") }
            persist(_sources.value.map { if (it.id == id) resolved else it })
        } finally {
            _busy.value = false
        }
    }

    suspend fun refreshAll() = mutex.withLock {
        if (_sources.value.isEmpty()) return@withLock
        _busy.value = true
        try {
            val updated = _sources.value.map { source ->
                runCatching { resolve(source) }
                    .getOrElse { source.copy(error = it.message ?: "Could not read the releases") }
            }
            persist(updated)
        } finally {
            _busy.value = false
        }
    }

    suspend fun remove(id: String) = mutex.withLock {
        persist(_sources.value.filterNot { it.id == id })
    }

    /** Flips stable/beta for one source and re-reads its releases. */
    suspend fun setChannel(id: String, channel: String) = mutex.withLock {
        val current = _sources.value.firstOrNull { it.id == id } ?: return@withLock
        val switched = current.copy(channel = channel, error = null)
        val resolved = runCatching { resolve(switched) }
            .getOrElse { switched.copy(error = it.message ?: "Could not read the releases") }
        persist(_sources.value.map { if (it.id == id) resolved else it })
    }

    /**
     * Imports an Obtainium export: `{"apps":[{"id":"https://github.com/o/r", ...}]}`.
     * Anything Orbit cannot parse is skipped and counted as a miss.
     */
    suspend fun importObtainium(json: String): Result<Pair<Int, Int>> = mutex.withLock {
        val root = runCatching { JSONObject(json) }.getOrNull()
            ?: return@withLock Result.failure(IllegalArgumentException("That is not an Obtainium export file."))
        val apps = root.optJSONArray("apps") ?: JSONArray()
        if (apps.length() == 0) {
            return@withLock Result.failure(IllegalArgumentException("No apps found in that export."))
        }
        _busy.value = true
        var added = 0
        var skipped = 0
        try {
            val working = _sources.value.toMutableList()
            val known = working.map { it.id }.toMutableSet()
            for (index in 0 until apps.length()) {
                val entry = apps.optJSONObject(index) ?: continue
                val raw = entry.optString("url").ifBlank { entry.optString("id") }
                val parsed = parseUrl(raw)
                if (parsed == null || !known.add(parsed.id)) {
                    skipped++
                    continue
                }
                val resolved = runCatching { resolve(parsed) }
                    .getOrElse { parsed.copy(error = it.message ?: "Could not read the releases") }
                working += resolved
                added++
            }
            persist(working)
            Result.success(added to skipped)
        } finally {
            _busy.value = false
        }
    }

    /** Hands the source's newest asset to the normal download + install path. */
    suspend fun install(source: OrbitSource, method: InstallMethod): DownloadTask? {
        if (!source.hasRelease) return null
        val app = StoreApp(
            id = "orbit:${source.id}",
            packageName = source.packageName.ifBlank { source.id },
            name = source.displayName,
            developerName = source.owner.ifBlank { source.host },
            category = "Orbit",
            kind = "app",
            status = "published",
            shortDesc = "Followed from ${source.host}",
            fullDesc = "Installed through Orbit from ${source.url}",
            iconUrl = source.iconUrl.orEmpty(),
            source = "Orbit",
        )
        val release = StoreRelease(
            id = "orbit:${source.id}:${source.latestVersion}",
            appId = app.id,
            versionCode = 0,
            versionName = source.latestVersion,
            // "orbit" tells the downloader to use the URL as-is instead of
            // routing the file through the Bansify Worker.
            apkProvider = "orbit",
            apkUrl = source.latestUrl,
            apkSizeBytes = source.latestSize,
            changelog = source.latestNotes,
            isLive = true,
            reviewStatus = "approved",
        )
        return AppGraph.downloader.enqueue(app, release, method, autoInstall = false)
    }

    // ── URL parsing ─────────────────────────────────────────────────────────

    fun parseUrl(raw: String): OrbitSource? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val withScheme = if (trimmed.startsWith("http")) trimmed else "https://$trimmed"
        val uri = withScheme.toHttpUrlOrNull() ?: return null
        val host = uri.host.lowercase()
        val parts = uri.pathSegments.filter { it.isNotBlank() }

        fun repoSource(kind: String, base: String): OrbitSource? {
            if (parts.size < 2) return null
            val owner = parts[0]
            val repo = parts[1].removeSuffix(".git")
            return OrbitSource(
                id = "$kind:$owner/$repo",
                url = "$base/$owner/$repo",
                host = kind,
                owner = owner,
                repo = repo,
                name = repo,
            )
        }

        if (host.endsWith("github.com")) return repoSource("github", "https://github.com")
        if (host.endsWith("gitlab.com")) return repoSource("gitlab", "https://gitlab.com")
        if (host.endsWith("codeberg.org")) return repoSource("codeberg", "https://codeberg.org")

        if (uri.encodedPath.endsWith(".apk", ignoreCase = true)) {
            val name = uri.encodedPath.substringAfterLast('/').removeSuffix(".apk")
            return OrbitSource(
                id = "direct:$withScheme",
                url = withScheme,
                host = "direct",
                name = name,
                latestVersion = "direct",
                latestUrl = withScheme,
                latestSize = 0,
                lastChecked = System.currentTimeMillis(),
            )
        }
        return null
    }

    // ── Release resolution ──────────────────────────────────────────────────

    private suspend fun resolve(source: OrbitSource): OrbitSource = when (source.host) {
        "github" -> resolveGitHub(source)
        "gitlab" -> resolveGitLab(source)
        "codeberg" -> resolveCodeberg(source)
        else -> source.copy(
            latestUrl = source.url,
            lastChecked = System.currentTimeMillis(),
            error = null,
        )
    }

    private suspend fun resolveGitHub(source: OrbitSource): OrbitSource {
        val body = if (source.isBeta) {
            val list = getJsonArray("https://api.github.com/repos/${source.owner}/${source.repo}/releases?per_page=10")
            firstWithApk(list) { it.optBoolean("prerelease", false) }
                ?: throw IllegalStateException("No release with an .apk asset")
        } else {
            getJson("https://api.github.com/repos/${source.owner}/${source.repo}/releases/latest")
        }
        val tag = body.optString("tag_name").ifBlank { body.optString("name") }
        val assets = body.optJSONArray("assets") ?: JSONArray()
        val apk = pickApk(assets) { it.optString("name") to it.optString("browser_download_url") }
            ?: throw IllegalStateException("No .apk asset in the latest release")
        return source.copy(
            name = body.optString("name").ifBlank { source.repo },
            latestVersion = tag.ifBlank { "latest" },
            latestUrl = apk.second,
            latestSize = apk.third,
            latestNotes = body.optString("body").take(600),
            lastChecked = System.currentTimeMillis(),
            error = null,
        )
    }

    /** Newest entry that actually carries an APK; beta prefers pre-releases. */
    private fun firstWithApk(list: JSONArray, preferPrerelease: (JSONObject) -> Boolean): JSONObject? {
        val objects = (0 until list.length()).mapNotNull { list.optJSONObject(it) }
        val ordered = if (objects.any(preferPrerelease)) {
            objects.sortedByDescending(preferPrerelease)
        } else {
            objects
        }
        return ordered.firstOrNull { obj ->
            val assets = obj.optJSONArray("assets") ?: JSONArray()
            pickApk(assets) { it.optString("name") to it.optString("browser_download_url") } != null
        }
    }

    private suspend fun resolveGitLab(source: OrbitSource): OrbitSource {
        val project = "${source.owner}/${source.repo}".replace("/", "%2F")
        val arr = getJsonArray("https://gitlab.com/api/v4/projects/$project/releases?per_page=10")
        val releases = (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
        val release = if (source.isBeta) {
            releases.firstOrNull()
        } else {
            releases.firstOrNull { !looksPrerelease(it.optString("tag_name").ifBlank { it.optString("name") }) }
        } ?: throw IllegalStateException("No releases published")
        val tag = release.optString("tag_name")
        val links = release.optJSONObject("assets")?.optJSONArray("links") ?: JSONArray()
        val apk = pickApk(links) {
            it.optString("name") to it.optString("direct_asset_url", it.optString("url"))
        } ?: throw IllegalStateException("No .apk link in the latest release")
        return source.copy(
            name = release.optString("name").ifBlank { source.repo },
            latestVersion = tag.ifBlank { "latest" },
            latestUrl = apk.second,
            latestSize = apk.third,
            latestNotes = release.optString("description").take(600),
            lastChecked = System.currentTimeMillis(),
            error = null,
        )
    }

    private suspend fun resolveCodeberg(source: OrbitSource): OrbitSource {
        val arr = getJsonArray("https://codeberg.org/api/v1/repos/${source.owner}/${source.repo}/releases?limit=10")
        val releases = (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
        val release = if (source.isBeta) {
            releases.firstOrNull()
        } else {
            releases.firstOrNull { !it.optBoolean("prerelease", false) }
        } ?: throw IllegalStateException("No releases published")
        val tag = release.optString("tag_name")
        val assets = release.optJSONArray("assets") ?: JSONArray()
        val apk = pickApk(assets) { it.optString("name") to it.optString("browser_download_url") }
            ?: throw IllegalStateException("No .apk asset in the latest release")
        return source.copy(
            name = release.optString("name").ifBlank { source.repo },
            latestVersion = tag.ifBlank { "latest" },
            latestUrl = apk.second,
            latestSize = apk.third,
            latestNotes = release.optString("body").take(600),
            lastChecked = System.currentTimeMillis(),
            error = null,
        )
    }

    private fun looksPrerelease(label: String): Boolean {
        val lower = label.lowercase()
        return listOf("alpha", "beta", "rc", "preview", "nightly", "dev").any { it in lower }
    }

    /** Prefers an arm64 or universal APK, then any APK. */
    private fun pickApk(
        assets: JSONArray,
        fields: (JSONObject) -> Pair<String, String>,
    ): Triple<String, String, Long>? {
        val candidates = (0 until assets.length()).mapNotNull { index ->
            val obj = assets.optJSONObject(index) ?: return@mapNotNull null
            val (name, url) = fields(obj)
            if (!name.endsWith(".apk", ignoreCase = true) || url.isBlank()) return@mapNotNull null
            Triple(name, url, obj.optLong("size", 0L))
        }
        if (candidates.isEmpty()) return null
        return candidates.firstOrNull { it.first.contains("arm64", true) }
            ?: candidates.firstOrNull { it.first.contains("universal", true) }
            ?: candidates.first()
    }

    private suspend fun getJson(url: String): JSONObject = withContext(Dispatchers.IO) {
        JSONObject(fetch(url))
    }

    private suspend fun getJsonArray(url: String): JSONArray = withContext(Dispatchers.IO) {
        JSONArray(fetch(url))
    }

    private fun fetch(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "BansifyStore/Orbit")
            .build()
        api.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code} from ${response.request.url.host}")
            }
            return response.body?.string().orEmpty()
        }
    }

    // ── JSON codec ──────────────────────────────────────────────────────────

    private fun encode(list: List<OrbitSource>): String {
        val array = JSONArray()
        list.forEach { s ->
            array.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("url", s.url)
                    put("host", s.host)
                    put("owner", s.owner)
                    put("repo", s.repo)
                    put("name", s.name)
                    put("packageName", s.packageName)
                    put("iconUrl", s.iconUrl ?: "")
                    put("latestVersion", s.latestVersion)
                    put("latestUrl", s.latestUrl)
                    put("latestSize", s.latestSize)
                    put("latestNotes", s.latestNotes)
                    put("lastChecked", s.lastChecked)
                    put("error", s.error ?: "")
                    put("channel", s.channel)
                },
            )
        }
        return array.toString()
    }

    private fun decode(raw: String): List<OrbitSource> {
        val array = JSONArray(raw)
        return (0 until array.length()).mapNotNull { index ->
            val o = array.optJSONObject(index) ?: return@mapNotNull null
            OrbitSource(
                id = o.optString("id"),
                url = o.optString("url"),
                host = o.optString("host"),
                owner = o.optString("owner"),
                repo = o.optString("repo"),
                name = o.optString("name"),
                packageName = o.optString("packageName"),
                iconUrl = o.optString("iconUrl").ifBlank { null },
                latestVersion = o.optString("latestVersion"),
                latestUrl = o.optString("latestUrl"),
                latestSize = o.optLong("latestSize"),
                latestNotes = o.optString("latestNotes"),
                lastChecked = o.optLong("lastChecked"),
                error = o.optString("error").ifBlank { null },
                channel = o.optString("channel").ifBlank { OrbitSource.CHANNEL_STABLE },
            )
        }
    }
}
