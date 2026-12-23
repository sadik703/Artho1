package com.example.data.remote

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val versionTag: String,
    val downloadUrl: String,
    val releasePageUrl: String,
    val releaseNotes: String
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val info: AppUpdateInfo) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data object NotConfigured : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object AppUpdateChecker {
    private const val CONNECT_TIMEOUT_MS = 6_000
    private const val READ_TIMEOUT_MS = 6_000
    private const val PREFERRED_ASSET_NAME = "Artho-latest.apk"
    const val AUTO_CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L // 6 hours

    suspend fun checkLatestRelease(
        repoSlug: String = BuildConfig.GITHUB_REPO,
        currentVersionName: String = BuildConfig.VERSION_NAME
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val cleanRepo = repoSlug.trim().removePrefix("https://github.com/").trim('/')
        if (cleanRepo.isBlank() || !cleanRepo.contains('/')) {
            return@withContext UpdateCheckResult.NotConfigured
        }

        var connection: HttpURLConnection? = null
        try {
            val apiUrl = URL("https://api.github.com/repos/$cleanRepo/releases/latest")
            connection = (apiUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Artho-Android/${currentVersionName}")
            }

            val code = connection.responseCode
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error("HTTP $code")
            }

            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tagName = json.optString("tag_name").trim()
            if (tagName.isBlank()) {
                return@withContext UpdateCheckResult.UpToDate
            }

            if (!isNewerVersion(remoteTag = tagName, currentVersion = currentVersionName)) {
                return@withContext UpdateCheckResult.UpToDate
            }

            val releasePageUrl = json.optString("html_url")
                .ifBlank { "https://github.com/$cleanRepo/releases/latest" }
            val downloadUrl = extractApkDownloadUrl(json)
                ?: "https://github.com/$cleanRepo/releases/latest/download/$PREFERRED_ASSET_NAME"
            val notes = json.optString("body")
                .replace("**", "")
                .lines()
                .map { it.trim() }
                .filter { it.isNotBlank() && !it.startsWith("Tap Artho-latest.apk") }
                .take(4)
                .joinToString("\n")

            UpdateCheckResult.UpdateAvailable(
                AppUpdateInfo(
                    versionTag = tagName,
                    downloadUrl = downloadUrl,
                    releasePageUrl = releasePageUrl,
                    releaseNotes = notes
                )
            )
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.localizedMessage ?: "Network unavailable")
        } finally {
            connection?.disconnect()
        }
    }

    private fun extractApkDownloadUrl(releaseJson: JSONObject): String? {
        val assets = releaseJson.optJSONArray("assets") ?: return null
        var fallbackApkUrl: String? = null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name")
            val url = asset.optString("browser_download_url").takeIf { it.isNotBlank() } ?: continue
            if (name.equals(PREFERRED_ASSET_NAME, ignoreCase = true)) {
                return url
            }
            if (fallbackApkUrl == null && name.endsWith(".apk", ignoreCase = true)) {
                fallbackApkUrl = url
            }
        }
        return fallbackApkUrl
    }

    /**
     * Compares dotted numeric versions after stripping any leading 'v'/'V' prefix.
     * Example: "v1.0.10" is newer than "1.0.9".
     */
    internal fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
        val remoteParts = parseVersionParts(remoteTag)
        val currentParts = parseVersionParts(currentVersion)
        if (remoteParts.isEmpty() || currentParts.isEmpty()) {
            return remoteTag.trim() != currentVersion.trim()
        }
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
        val numericPrefix = cleaned.takeWhile { it.isDigit() || it == '.' }
        return numericPrefix.split('.')
            .filter { it.isNotBlank() }
            .mapNotNull { it.toIntOrNull() }
    }

    fun openDownloadUrl(context: Context, url: String): Boolean {
        if (!url.startsWith("https://")) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.isSuccess
    }
}
