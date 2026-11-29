package com.bansify.store.data.inspect

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/**
 * VirusTotal file report by SHA-256.
 *
 * The key is the user's own and stays on the device: no Bansify server sees it,
 * and nothing is uploaded — a hash lookup only.
 */
data class VtReport(
    val malicious: Int,
    val suspicious: Int,
    val harmless: Int,
    val undetected: Int,
    val reputation: Int,
    val label: String,
    val permalink: String,
) {
    val engines: Int get() = malicious + suspicious + harmless + undetected
    val isClean: Boolean get() = malicious == 0 && suspicious == 0
}

object VirusTotal {

    sealed interface Result {
        data class Found(val report: VtReport) : Result
        /** VirusTotal has never seen this hash. */
        data object Unknown : Result
        data class Failed(val message: String) : Result
    }

    suspend fun lookup(
        http: OkHttpClient,
        apiKey: String,
        sha256: String,
    ): Result = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext Result.Failed("Add a VirusTotal API key in Settings first.")
        if (sha256.isBlank()) return@withContext Result.Failed("No hash to look up.")
        val request = Request.Builder()
            .url("https://www.virustotal.com/api/v3/files/$sha256")
            .header("x-apikey", apiKey.trim())
            .build()
        runCatching {
            http.newCall(request).execute().use { response ->
                when {
                    response.code == 404 -> Result.Unknown
                    response.code == 401 -> Result.Failed("That API key was rejected by VirusTotal.")
                    response.code == 429 -> Result.Failed("VirusTotal rate limit reached — try again later.")
                    !response.isSuccessful -> Result.Failed("VirusTotal returned HTTP ${response.code}.")
                    else -> {
                        val body = JSONObject(response.body?.string().orEmpty())
                        val attributes = body.optJSONObject("data")?.optJSONObject("attributes")
                            ?: return@use Result.Failed("Unexpected VirusTotal response.")
                        val stats = attributes.optJSONObject("last_analysis_stats")
                        Result.Found(
                            VtReport(
                                malicious = stats?.optInt("malicious") ?: 0,
                                suspicious = stats?.optInt("suspicious") ?: 0,
                                harmless = stats?.optInt("harmless") ?: 0,
                                undetected = stats?.optInt("undetected") ?: 0,
                                reputation = attributes.optInt("reputation"),
                                label = attributes.optString("meaningful_name")
                                    .ifBlank { attributes.optString("type_description") },
                                permalink = "https://www.virustotal.com/gui/file/$sha256",
                            ),
                        )
                    }
                }
            }
        }.getOrElse { Result.Failed(it.message ?: "Could not reach VirusTotal.") }
    }
}
