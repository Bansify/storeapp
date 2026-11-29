package com.bansify.store.data.repoman

import android.content.Context
import com.bansify.store.core.AppGraph
import com.bansify.store.data.download.DownloadTask
import com.bansify.store.data.install.InstallMethod
import com.bansify.store.data.model.CatalogResponse
import com.bansify.store.data.model.StoreApp
import com.bansify.store.data.model.StoreRelease
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

/**
 * User-added F-Droid-compatible repositories.
 *
 * Each repo is read through its `index-v1.jar`, the same artefact the official
 * clients use: the jar holds one JSON file listing apps and packages. We parse
 * only what the store needs — name, summary, icon, version, APK path and size —
 * and never mirror the files: an install points straight at the repository.
 */
class ExtraRepoRepository(
    private val context: Context,
    private val http: OkHttpClient,
) {

    private val file = File(context.filesDir, "extra_repos.json")
    private val mutex = Mutex()
    private val _repos = MutableStateFlow<List<ExtraRepo>>(emptyList())
    val repos: StateFlow<List<ExtraRepo>> = _repos.asStateFlow()

    private val _catalog = MutableStateFlow(CatalogResponse())
    val catalog: StateFlow<CatalogResponse> = _catalog.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val api = http.newBuilder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    // ── Persistence ─────────────────────────────────────────────────────────

    suspend fun load() = withContext(Dispatchers.IO) {
        val parsed = runCatching {
            if (!file.exists()) emptyList() else decode(file.readText())
        }.getOrDefault(emptyList())
        _repos.value = parsed
    }

    private suspend fun persist(list: List<ExtraRepo>) = withContext(Dispatchers.IO) {
        runCatching { file.writeText(encode(list)) }
        _repos.value = list
    }

    // ── Public API ──────────────────────────────────────────────────────────

    /** Adds a repository URL and reads its index once, so the user sees a count. */
    suspend fun add(rawUrl: String): Result<ExtraRepo> = mutex.withLock {
        val normalised = normalise(rawUrl)
            ?: return@withLock Result.failure(
                IllegalArgumentException("Paste the repository URL, e.g. https://molly.im/fdroid/repo"),
            )
        if (_repos.value.any { it.id == normalised }) {
            return@withLock Result.failure(IllegalArgumentException("That repository is already added."))
        }
        _busy.value = true
        try {
            val repo = readRepo(normalised)
            persist(_repos.value + repo)
            refreshCatalogLocked()
            if (repo.error != null) Result.failure(IllegalStateException(repo.error)) else Result.success(repo)
        } finally {
            _busy.value = false
        }
    }

    suspend fun refresh(id: String) = mutex.withLock {
        val current = _repos.value.firstOrNull { it.id == id } ?: return@withLock
        _busy.value = true
        try {
            val updated = readRepo(current.repoUrl).copy(name = current.name)
            persist(_repos.value.map { if (it.id == id) updated else it })
            refreshCatalogLocked()
        } finally {
            _busy.value = false
        }
    }

    suspend fun refreshAll() = mutex.withLock {
        if (_repos.value.isEmpty()) return@withLock
        _busy.value = true
        try {
            val updated = _repos.value.map { repo ->
                readRepo(repo.repoUrl).copy(name = repo.name)
            }
            persist(updated)
            refreshCatalogLocked()
        } finally {
            _busy.value = false
        }
    }

    suspend fun remove(id: String) = mutex.withLock {
        persist(_repos.value.filterNot { it.id == id })
        refreshCatalogLocked()
    }

    /** Installs one app straight from the repository that publishes it. */
    suspend fun install(app: StoreApp, release: StoreRelease, method: InstallMethod): DownloadTask? =
        AppGraph.downloader.enqueue(app, release, method, autoInstall = false)

    // ── Index reading ───────────────────────────────────────────────────────

    private fun normalise(raw: String): String? {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isEmpty()) return null
        val withScheme = if (trimmed.startsWith("http")) trimmed else "https://$trimmed"
        return if (withScheme.contains('.') && withScheme.contains('/')) withScheme else null
    }

    private data class ParsedRepo(
        val name: String,
        val apps: List<StoreApp>,
        val releases: List<StoreRelease>,
    )

    private suspend fun readRepo(repoUrl: String): ExtraRepo = withContext(Dispatchers.IO) {
        val indexUrl = "$repoUrl/index-v1.jar"
        try {
            val bytes = fetch(indexUrl)
            val parsed = parseIndex(bytes, repoUrl)
            ExtraRepo(
                id = repoUrl,
                name = parsed.name.ifBlank { repoUrl.removePrefix("https://") },
                repoUrl = repoUrl,
                indexUrl = indexUrl,
                appCount = parsed.apps.size,
                releaseCount = parsed.releases.size,
                lastChecked = System.currentTimeMillis(),
                error = null,
            ).also {
                _parsedCache[repoUrl] = CatalogResponse(
                    apps = parsed.apps,
                    releases = parsed.releases,
                    source = parsed.name,
                )
            }
        } catch (error: Throwable) {
            ExtraRepo(
                id = repoUrl,
                name = repoUrl.removePrefix("https://"),
                repoUrl = repoUrl,
                indexUrl = indexUrl,
                lastChecked = System.currentTimeMillis(),
                error = error.message ?: "Could not read the index",
            )
        }
    }

    private fun fetch(url: String): ByteArray {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "BansifyStore-Android")
            .build()
        api.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code} for $url")
            }
            return response.body?.bytes() ?: throw IllegalStateException("Empty index")
        }
    }

    /** Reads `index-v1.json` out of the jar and maps it to store models. */
    private fun parseIndex(jar: ByteArray, repoUrl: String): ParsedRepo {
        var json: String? = null
        ZipInputStream(jar.inputStream().buffered()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.name.endsWith("index-v1.json")) {
                    json = zip.readBytes().toString(Charsets.UTF_8)
                    break
                }
                zip.closeEntry()
            }
        }
        val text = json ?: throw IllegalStateException("No index-v1.json inside index-v1.jar")
        val root = JSONObject(text)

        val meta = root.optJSONObject("repo")
        val repoName = meta?.optString("name").orEmpty()

        val appsJson = root.optJSONArray("apps")
        val packagesJson = root.optJSONArray("packages")

        // Newest package per app id, so each app gets exactly one release.
        val newest = HashMap<String, JSONObject>()
        if (packagesJson != null) {
            for (i in 0 until packagesJson.length()) {
                val pkg = packagesJson.optJSONObject(i) ?: continue
                val name = pkg.optString("packageName")
                if (name.isBlank()) continue
                val code = pkg.optLong("versionCode")
                val current = newest[name]
                if (current == null || code > current.optLong("versionCode")) newest[name] = pkg
            }
        }

        val apps = ArrayList<StoreApp>()
        val releases = ArrayList<StoreRelease>()
        if (appsJson != null) {
            for (i in 0 until appsJson.length()) {
                val app = appsJson.optJSONObject(i) ?: continue
                val pkg = app.optString("packageName")
                if (pkg.isBlank()) continue
                val pkgInfo = newest[pkg]
                val icon = app.optString("icon")
                val categories = app.optJSONArray("categories")
                val category = categories?.optString(0).orEmpty()
                val appId = "repo:$pkg"
                apps += StoreApp(
                    id = appId,
                    packageName = pkg,
                    name = app.optString("name").ifBlank { pkg },
                    developerName = app.optString("authorName").orEmpty(),
                    category = category,
                    kind = "app",
                    status = "published",
                    shortDesc = app.optString("summary"),
                    fullDesc = app.optString("description"),
                    iconUrl = if (icon.isBlank()) "" else "$repoUrl/$icon",
                    source = repoName.ifBlank { "Repository" },
                )
                if (pkgInfo != null) {
                    val apkName = pkgInfo.optString("apkName")
                    releases += StoreRelease(
                        id = "repo:$pkg:${pkgInfo.optLong("versionCode")}",
                        appId = appId,
                        versionCode = pkgInfo.optLong("versionCode"),
                        versionName = pkgInfo.optString("versionName"),
                        apkProvider = "fdroid",
                        apkUrl = if (apkName.isBlank()) "" else "$repoUrl/$apkName",
                        apkSizeBytes = pkgInfo.optLong("size"),
                        apkSha256 = pkgInfo.optString("hash").ifBlank { null },
                        minSdk = pkgInfo.optInt("minSdkVersion").takeIf { it > 0 },
                        permissions = emptyList(),
                        changelog = "",
                        isLive = true,
                        reviewStatus = "approved",
                    )
                }
            }
        }
        return ParsedRepo(
            name = repoName,
            apps = apps,
            releases = releases,
        )
    }

    private val _parsedCache = HashMap<String, CatalogResponse>()

    private suspend fun refreshCatalogLocked() = withContext(Dispatchers.IO) {
        val merged = ArrayList<StoreApp>()
        val mergedReleases = ArrayList<StoreRelease>()
        _repos.value.forEach { repo ->
            val cached = _parsedCache[repo.id] ?: return@forEach
            merged += cached.apps
            mergedReleases += cached.releases
        }
        _catalog.value = CatalogResponse(
            apps = merged.sortedBy { it.name.lowercase() },
            releases = mergedReleases,
            source = "Repositories",
        )
    }

    // ── JSON codec ──────────────────────────────────────────────────────────

    private fun encode(list: List<ExtraRepo>): String {
        val array = org.json.JSONArray()
        list.forEach { r ->
            array.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("name", r.name)
                    put("repoUrl", r.repoUrl)
                    put("indexUrl", r.indexUrl)
                    put("appCount", r.appCount)
                    put("releaseCount", r.releaseCount)
                    put("lastChecked", r.lastChecked)
                    put("error", r.error ?: "")
                },
            )
        }
        return array.toString()
    }

    private fun decode(raw: String): List<ExtraRepo> {
        val array = org.json.JSONArray(raw)
        return (0 until array.length()).mapNotNull { index ->
            val o = array.optJSONObject(index) ?: return@mapNotNull null
            ExtraRepo(
                id = o.optString("id"),
                name = o.optString("name"),
                repoUrl = o.optString("repoUrl"),
                indexUrl = o.optString("indexUrl"),
                appCount = o.optInt("appCount"),
                releaseCount = o.optInt("releaseCount"),
                lastChecked = o.optLong("lastChecked"),
                error = o.optString("error").ifBlank { null },
            )
        }
    }
}
