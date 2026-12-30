package com.taskflow.app.data.update

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.taskflow.app.BuildConfig
import com.taskflow.app.data.plan.MiniJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class AppReleaseInfo(
    val versionName: String,
    val releaseUrl: String,
    val apkUrl: String?,
    val notes: String
)

sealed interface UpdateCheckState {
    data object Offline : UpdateCheckState
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data class UpdateAvailable(val release: AppReleaseInfo) : UpdateCheckState
    data class UpToDate(val currentVersion: String) : UpdateCheckState
    data class Error(val message: String) : UpdateCheckState
}

object AppUpdateChecker {
    const val REPO = "zerone19/taskflow-android"
    const val LATEST_RELEASE_API = "https://api.github.com/repos/$REPO/releases/latest"
    const val RELEASES_PAGE = "https://github.com/$REPO/releases"
    private const val TRUSTED_PREFIX = "https://github.com/$REPO/"
    private const val MAX_RESPONSE_BYTES = 512 * 1024

    fun isOnline(context: Context): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = manager.activeNetwork ?: return false
        val caps = manager.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    fun normalizeVersion(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V")

    fun isNewerVersion(candidate: String, current: String): Boolean {
        val nextParts = parseNumericParts(candidate)
        val curParts = parseNumericParts(current)
        if (nextParts.isEmpty() || curParts.isEmpty()) return false
        val maxLen = maxOf(nextParts.size, curParts.size)
        for (i in 0 until maxLen) {
            val a = nextParts.getOrElse(i) { 0 }
            val b = curParts.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return false
    }

    private fun parseNumericParts(version: String): List<Int> {
        val core = normalizeVersion(version).substringBefore('-').substringBefore('+')
        if (core.isEmpty()) return emptyList()
        val parts = core.split('.')
        val numbers = parts.mapNotNull { it.toIntOrNull() }
        return if (numbers.size == parts.size) numbers else emptyList()
    }

    fun isTrustedReleaseUrl(url: String?): Boolean {
        val clean = url?.trim() ?: return false
        return clean.startsWith(TRUSTED_PREFIX)
    }

    fun parseRelease(json: String): Result<AppReleaseInfo> = runCatching {
        val root = MiniJson.parse(json) as? Map<*, *>
            ?: error("Respons pembaruan tidak valid.")
        require(root["draft"] as? Boolean != true) { "Rilis masih berstatus draf." }
        require(root["prerelease"] as? Boolean != true) { "Rilis masih prarilis." }
        val tag = (root["tag_name"] as? String)?.let(::normalizeVersion).orEmpty()
        require(tag.isNotEmpty()) { "Versi rilis tidak ditemukan." }
        val htmlUrl = (root["html_url"] as? String)?.trim()
            ?.takeIf(::isTrustedReleaseUrl) ?: RELEASES_PAGE
        val assets = root["assets"] as? List<*> ?: emptyList<Any?>()
        val apkUrl = assets.mapNotNull { entry ->
            val obj = entry as? Map<*, *> ?: return@mapNotNull null
            val name = (obj["name"] as? String).orEmpty()
            val downloadUrl = (obj["browser_download_url"] as? String)?.trim()
            if (name.endsWith(".apk", ignoreCase = true) && isTrustedReleaseUrl(downloadUrl)) {
                downloadUrl
            } else {
                null
            }
        }.firstOrNull()
        val notes = (root["body"] as? String)?.trim().orEmpty()
        AppReleaseInfo(
            versionName = tag,
            releaseUrl = htmlUrl,
            apkUrl = apkUrl,
            notes = notes
        )
    }

    fun evaluate(json: String, currentVersion: String): UpdateCheckState {
        val release = parseRelease(json).getOrElse {
            return UpdateCheckState.Error(it.message ?: "Gagal membaca info pembaruan.")
        }
        return if (isNewerVersion(release.versionName, currentVersion)) {
            UpdateCheckState.UpdateAvailable(release)
        } else {
            UpdateCheckState.UpToDate(normalizeVersion(currentVersion))
        }
    }

    suspend fun checkLatest(currentVersion: String = BuildConfig.VERSION_NAME): UpdateCheckState =
        withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 5_000
                    readTimeout = 5_000
                    instanceFollowRedirects = true
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "TaskFlow-Android/${normalizeVersion(currentVersion)}")
                }
                val code = connection.responseCode
                if (code == 404) {
                    return@withContext UpdateCheckState.UpToDate(normalizeVersion(currentVersion))
                }
                if (code !in 200..299) {
                    return@withContext UpdateCheckState.Error("Server rilis merespons kode $code.")
                }
                val body = connection.inputStream.use { input ->
                    val buffer = ByteArrayOutputStream()
                    val chunk = ByteArray(4096)
                    var total = 0
                    while (true) {
                        val read = input.read(chunk)
                        if (read <= 0) break
                        total += read
                        require(total <= MAX_RESPONSE_BYTES) { "Respons pembaruan terlalu besar." }
                        buffer.write(chunk, 0, read)
                    }
                    buffer.toString(Charsets.UTF_8.name())
                }
                evaluate(body, currentVersion)
            } catch (_: Exception) {
                UpdateCheckState.Error("Tidak dapat memeriksa pembaruan sekarang.")
            } finally {
                connection?.disconnect()
            }
        }
}
