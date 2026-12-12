package com.horizon.weather.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Locale

sealed interface UpdateCheckResult {
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class UpdateAvailable(
        val latestVersion: String,
        val notes: String,
        val downloadUrl: String,
        val isAppImageAsset: Boolean = false,
    ) : UpdateCheckResult
    data class NoReleasesYet(val currentVersion: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

object GitHubUpdateChecker {
    private const val LATEST_RELEASE_URL =
        "https://api.github.com/repos/darkside281/HorizonWeather_Linux/releases/latest"

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun checkLatestRelease(currentVersion: String): UpdateCheckResult = withContext(Dispatchers.IO) {
        try {
            val conn = (URL(LATEST_RELEASE_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "HorizonWeatherLinux/$currentVersion")
            }
            try {
                val code = conn.responseCode
                if (code == 404) {
                    return@withContext UpdateCheckResult.NoReleasesYet(currentVersion)
                }
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code !in 200..299) {
                    return@withContext UpdateCheckResult.Error("GitHub returned HTTP $code")
                }

                val release = json.decodeFromString<GitHubReleaseDto>(body)
                val latest = release.tagName.trim().removePrefix("v").removePrefix("V")
                val current = currentVersion.trim().removePrefix("v").removePrefix("V")

                if (isNewerVersion(latest, current)) {
                    val appImageAsset = release.assets.firstOrNull {
                        it.name.endsWith(".AppImage", ignoreCase = true)
                    }
                    UpdateCheckResult.UpdateAvailable(
                        latestVersion = "v$latest",
                        notes = release.body?.trim().orEmpty().take(240),
                        downloadUrl = appImageAsset?.downloadUrl ?: release.htmlUrl,
                        isAppImageAsset = appImageAsset != null,
                    )
                } else {
                    UpdateCheckResult.UpToDate("v$current")
                }
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.localizedMessage ?: "Unable to reach GitHub")
        }
    }

    suspend fun downloadAndInstallAppImage(
        downloadUrl: String,
        targetAppImage: File,
        onProgress: (progress: Float, statusText: String) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        val tmpFile = File(targetAppImage.parentFile, "${targetAppImage.name}.update.tmp")
        try {
            var currentUrl = downloadUrl
            var conn: HttpURLConnection? = null
            var redirects = 0
            while (redirects < 6) {
                val c = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = true
                    connectTimeout = 15000
                    readTimeout = 30000
                    setRequestProperty("User-Agent", "HorizonWeatherLinux/${DesktopPlatform.APP_VERSION}")
                }
                val code = c.responseCode
                if (code in 300..399) {
                    val loc = c.getHeaderField("Location")
                    c.disconnect()
                    if (loc.isNullOrBlank()) {
                        return@withContext Result.failure(IllegalStateException("Redirect missing Location"))
                    }
                    currentUrl = loc
                    redirects++
                } else {
                    conn = c
                    break
                }
            }

            val activeConn = conn ?: return@withContext Result.failure(IllegalStateException("Too many redirects"))
            try {
                val code = activeConn.responseCode
                if (code !in 200..299) {
                    return@withContext Result.failure(IllegalStateException("Download failed (HTTP $code)"))
                }
                val totalBytes = activeConn.contentLengthLong
                if (tmpFile.exists()) tmpFile.delete()

                activeConn.inputStream.use { input ->
                    FileOutputStream(tmpFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var downloaded = 0L
                        var lastReport = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastReport >= 120L || (totalBytes > 0L && downloaded >= totalBytes)) {
                                lastReport = now
                                val mbDown = downloaded / (1024.0 * 1024.0)
                                val frac = if (totalBytes > 0L) (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else -1f
                                val label = if (totalBytes > 0L) {
                                    val mbTotal = totalBytes / (1024.0 * 1024.0)
                                    String.format(Locale.US, "Downloading %.1f / %.1f MB", mbDown, mbTotal)
                                } else {
                                    String.format(Locale.US, "Downloading %.1f MB...", mbDown)
                                }
                                onProgress(frac, label)
                            }
                        }
                    }
                }

                tmpFile.setExecutable(true, false)
                try {
                    Files.move(
                        tmpFile.toPath(),
                        targetAppImage.toPath(),
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE,
                    )
                } catch (_: Exception) {
                    Files.move(
                        tmpFile.toPath(),
                        targetAppImage.toPath(),
                        StandardCopyOption.REPLACE_EXISTING,
                    )
                }
                Result.success(targetAppImage)
            } finally {
                activeConn.disconnect()
            }
        } catch (e: Exception) {
            if (tmpFile.exists()) tmpFile.delete()
            Result.failure(e)
        }
    }

    private fun isNewerVersion(latest: String, current: String): Boolean {
        val lParts = latest.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val cParts = current.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(lParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val l = lParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (l != c) return l > c
        }
        return false
    }
}

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String,
    @SerialName("html_url") val htmlUrl: String,
    val body: String? = null,
    val assets: List<GitHubAssetDto> = emptyList(),
)

@Serializable
private data class GitHubAssetDto(
    val name: String,
    @SerialName("browser_download_url") val downloadUrl: String,
)
