package com.chocho.studio.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseUpdateInfo(
    val currentVersion: String,
    val latestTag: String,
    val releaseTitle: String,
    val releaseNotes: String,
    val releasePageUrl: String,
    val apkDownloadUrl: String?,
    val apkFileName: String?,
    val apkSizeBytes: Long,
    val hasNewVersion: Boolean
)

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data class Available(val info: ReleaseUpdateInfo) : UpdateCheckState
    data class UpToDate(val info: ReleaseUpdateInfo) : UpdateCheckState
    data class Error(
        val message: String,
        val fallbackUrl: String = GitHubUpdateChecker.REPO_RELEASES_URL
    ) : UpdateCheckState
}

object GitHubUpdateChecker {
    const val AUTHOR_GITHUB_URL = "https://github.com/mzqs233/"
    const val REPO_URL = "https://github.com/mzqs233/ChoChoStudio"
    const val REPO_RELEASES_URL = "https://github.com/mzqs233/ChoChoStudio/releases"
    private const val LATEST_RELEASE_API_URL =
        "https://api.github.com/repos/mzqs233/ChoChoStudio/releases/latest"

    suspend fun checkLatestRelease(currentVersion: String): UpdateCheckState =
        withContext(Dispatchers.IO) {
            var conn: HttpURLConnection? = null
            try {
                val url = URL(LATEST_RELEASE_API_URL)
                conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "ChoChoStudio-Android/$currentVersion")
                }

                val code = conn.responseCode
                if (code == 404) {
                    return@withContext UpdateCheckState.Error("暂未检测到已发布的正式 Release")
                }
                if (code == 403) {
                    return@withContext UpdateCheckState.Error("GitHub 请求频率受限，请稍后再试或直接访问 Release 页面")
                }
                if (code !in 200..299) {
                    return@withContext UpdateCheckState.Error("检查更新失败（HTTP $code）")
                }

                val bodyText = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use {
                    it.readText()
                }
                val json = JSONObject(bodyText)
                val tagName = json.optString("tag_name", "").ifBlank { "v$currentVersion" }
                val title = json.optString("name", "").ifBlank { tagName }
                val notes = json.optString("body", "").trim().ifBlank { "暂无详细更新说明。" }
                val htmlUrl = json.optString("html_url", "").ifBlank { REPO_RELEASES_URL }

                var apkUrl: String? = null
                var apkName: String? = null
                var apkSize: Long = 0L

                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    // Prefer .apk asset directly; fallback to .zip if only zipped APK is attached
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name", "")
                        val dlUrl = asset.optString("browser_download_url", "")
                        if (dlUrl.isBlank()) continue
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = dlUrl
                            apkName = name
                            apkSize = asset.optLong("size", 0L)
                            break
                        } else if (apkUrl == null && name.endsWith(".zip", ignoreCase = true)) {
                            apkUrl = dlUrl
                            apkName = name
                            apkSize = asset.optLong("size", 0L)
                        }
                    }
                }

                val hasNew = isNewerVersion(remote = tagName, local = currentVersion)
                val info = ReleaseUpdateInfo(
                    currentVersion = normalizeTagDisplay(currentVersion),
                    latestTag = normalizeTagDisplay(tagName),
                    releaseTitle = title,
                    releaseNotes = notes,
                    releasePageUrl = htmlUrl,
                    apkDownloadUrl = apkUrl,
                    apkFileName = apkName,
                    apkSizeBytes = apkSize,
                    hasNewVersion = hasNew
                )
                if (hasNew) {
                    UpdateCheckState.Available(info)
                } else {
                    UpdateCheckState.UpToDate(info)
                }
            } catch (e: Exception) {
                UpdateCheckState.Error("无法连接 GitHub，请检查网络或代理设置")
            } finally {
                conn?.disconnect()
            }
        }

    fun openUrlSafely(context: Context, url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) String.format("%.1f MB", mb) else "${bytes / 1024} KB"
    }

    private fun normalizeTagDisplay(raw: String): String {
        val cleaned = raw.trim()
        return if (cleaned.startsWith("v", ignoreCase = true)) cleaned else "v$cleaned"
    }

    private fun isNewerVersion(remote: String, local: String): Boolean {
        val rParts = parseVersionParts(remote)
        val lParts = parseVersionParts(local)
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val rv = rParts.getOrElse(i) { 0 }
            val lv = lParts.getOrElse(i) { 0 }
            if (rv != lv) return rv > lv
        }
        return false
    }

    private fun parseVersionParts(version: String): List<Int> {
        val clean = version.trim().removePrefix("v").removePrefix("V")
            .substringBefore("-")
            .substringBefore("+")
        return clean.split(".").mapNotNull { part ->
            part.takeWhile { it.isDigit() }.toIntOrNull()
        }
    }
}
