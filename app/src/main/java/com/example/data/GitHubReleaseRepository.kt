package com.example.data

import com.example.ui.components.toPersianDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.util.Locale

data class GitHubReleaseAsset(
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val contentType: String,
)

data class GitHubRelease(
    val id: Long,
    val tagName: String,
    val name: String,
    val body: String,
    val htmlUrl: String,
    val publishedAt: String,
    val isPrerelease: Boolean,
    val assets: List<GitHubReleaseAsset>,
) {
    val apkAsset: GitHubReleaseAsset?
        get() {
            val apks = assets.filter { it.name.endsWith(".apk", ignoreCase = true) }
            return apks.firstOrNull { !it.name.contains("debug", ignoreCase = true) }
                ?: apks.firstOrNull()
        }
}

sealed interface GitHubReleaseUiState {
    data object NotConfigured : GitHubReleaseUiState
    data object Idle : GitHubReleaseUiState
    data object Loading : GitHubReleaseUiState
    data class Success(
        val releases: List<GitHubRelease>,
        val latestRelease: GitHubRelease?,
        val hasUpdate: Boolean,
        val currentVersion: String,
        val checkedAtEpochMs: Long,
    ) : GitHubReleaseUiState

    data class Error(val message: String) : GitHubReleaseUiState
}

class GitHubReleaseRepository {

    suspend fun fetchReleases(repoSlug: String): Result<List<GitHubRelease>> =
        withContext(Dispatchers.IO) {
            val normalized = normalizeRepoSlug(repoSlug)
                ?: return@withContext Result.failure(
                    IllegalArgumentException("فرمت نام مخزن نامعتبر است. نمونه درست: username/roozkar"),
                )

            val endpoint = "https://api.github.com/repos/$normalized/releases?per_page=10"
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                    setRequestProperty("User-Agent", "Roozkar-Android")
                }

                val code = connection.responseCode
                when (code) {
                    in 200..299 -> {
                        val rawBody = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                        Result.success(parseReleasesJson(rawBody))
                    }
                    404 -> Result.failure(
                        IOException("مخزن «$normalized» در گیت‌هاب پیدا نشد یا هنوز عمومی نیست."),
                    )
                    403, 429 -> Result.failure(
                        IOException("محدودیت تعداد درخواست به گیت‌هاب فعال شده است. چند دقیقه دیگر دوباره تلاش کنید."),
                    )
                    else -> Result.failure(
                        IOException("خطای سرور گیت‌هاب (کد ${code.toPersianDigits()})."),
                    )
                }
            } catch (_: UnknownHostException) {
                Result.failure(IOException("اتصال اینترنت برقرار نیست."))
            } catch (_: SocketTimeoutException) {
                Result.failure(IOException("زمان انتظار برای پاسخ گیت‌هاب به پایان رسید."))
            } catch (e: IOException) {
                Result.failure(IOException(e.message ?: "خطا در دریافت لیست نسخه‌ها از گیت‌هاب."))
            } catch (_: Exception) {
                Result.failure(IOException("پاسخ دریافتی از گیت‌هاب قابل پردازش نبود."))
            } finally {
                connection?.disconnect()
            }
        }

    companion object {
        const val DEFAULT_REPO_SLUG = "rhosseinr/rooz-e-kar"
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 12_000
        private val REPO_SLUG_REGEX = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")

        fun normalizeRepoSlug(raw: String): String? {
            var cleaned = raw.trim()
            if (cleaned.isEmpty()) return null
            cleaned = cleaned
                .removePrefix("https://github.com/")
                .removePrefix("http://github.com/")
                .removePrefix("https://www.github.com/")
                .removePrefix("github.com/")
                .trimEnd('/')
                .removeSuffix(".git")
                .trimEnd('/')

            // Allow pasting a /releases URL as well
            val segments = cleaned.split('/').filter { it.isNotBlank() }
            if (segments.size < 2) return null
            val candidate = "${segments[0]}/${segments[1]}"
            if (!REPO_SLUG_REGEX.matches(candidate)) return null
            if (segments[0] == "." || segments[0] == ".." || segments[1] == "." || segments[1] == "..") {
                return null
            }
            return candidate
        }

        fun isSafeGitHubUrl(rawUrl: String): Boolean {
            return try {
                val url = URL(rawUrl)
                val host = url.host.lowercase(Locale.ROOT)
                url.protocol == "https" && (
                    host == "github.com" ||
                        host == "objects.githubusercontent.com" ||
                        host.endsWith(".github.com")
                    )
            } catch (_: Exception) {
                false
            }
        }

        internal fun parseReleasesJson(rawJson: String): List<GitHubRelease> {
            val array = JSONArray(rawJson)
            val result = mutableListOf<GitHubRelease>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                if (obj.optBoolean("draft", false)) continue
                result.add(parseReleaseObject(obj))
            }
            return result
        }

        private fun parseReleaseObject(obj: JSONObject): GitHubRelease {
            val assetsArray = obj.optJSONArray("assets")
            val assets = mutableListOf<GitHubReleaseAsset>()
            if (assetsArray != null) {
                for (j in 0 until assetsArray.length()) {
                    val assetObj = assetsArray.optJSONObject(j) ?: continue
                    val downloadUrl = assetObj.optString("browser_download_url")
                    if (!isSafeGitHubUrl(downloadUrl)) continue
                    assets.add(
                        GitHubReleaseAsset(
                            name = assetObj.optString("name"),
                            downloadUrl = downloadUrl,
                            sizeBytes = assetObj.optLong("size", 0L),
                            contentType = assetObj.optString("content_type"),
                        ),
                    )
                }
            }
            val tagName = obj.optString("tag_name")
            val htmlUrl = obj.optString("html_url")
            return GitHubRelease(
                id = obj.optLong("id", 0L),
                tagName = tagName,
                name = obj.optString("name").ifBlank { tagName },
                body = obj.optString("body").trim(),
                htmlUrl = if (isSafeGitHubUrl(htmlUrl)) htmlUrl else "",
                publishedAt = obj.optString("published_at"),
                isPrerelease = obj.optBoolean("prerelease", false),
                assets = assets,
            )
        }

        /**
         * Returns true if [remoteTag] represents a strictly newer semantic version than [currentVersion].
         */
        fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
            val remote = parseSemVer(remoteTag) ?: return false
            val current = parseSemVer(currentVersion) ?: return false
            val maxLen = maxOf(remote.numbers.size, current.numbers.size)
            for (i in 0 until maxLen) {
                val r = remote.numbers.getOrElse(i) { 0 }
                val c = current.numbers.getOrElse(i) { 0 }
                if (r != c) return r > c
            }
            // Stable release outranks prerelease with same numeric core
            return when {
                remote.prerelease == null && current.prerelease != null -> true
                remote.prerelease != null && current.prerelease == null -> false
                remote.prerelease != null && current.prerelease != null ->
                    remote.prerelease.compareTo(current.prerelease, ignoreCase = true) > 0
                else -> false
            }
        }

        private data class ParsedSemVer(
            val numbers: List<Int>,
            val prerelease: String?,
        )

        private fun parseSemVer(raw: String): ParsedSemVer? {
            val stripped = raw.trim()
                .removePrefix("v")
                .removePrefix("V")
                .substringBefore('+')
                .trim()
            if (stripped.isEmpty()) return null
            val dashIndex = stripped.indexOf('-')
            val core = if (dashIndex >= 0) stripped.substring(0, dashIndex) else stripped
            val pre = if (dashIndex >= 0) stripped.substring(dashIndex + 1).ifBlank { null } else null
            val nums = core.split('.').map { part ->
                part.trim().toIntOrNull() ?: return null
            }
            if (nums.isEmpty()) return null
            return ParsedSemVer(numbers = nums, prerelease = pre)
        }

        fun formatIsoDateFa(isoDate: String): String {
            val datePart = isoDate.substringBefore('T').trim()
            if (datePart.length < 10) return ""
            return datePart.replace('-', '/').toPersianDigits()
        }

        fun formatBytesFa(bytes: Long): String {
            if (bytes <= 0L) return ""
            val kb = bytes / 1024.0
            val mb = kb / 1024.0
            return if (mb >= 1.0) {
                String.format(Locale.US, "%.1f مگابایت", mb).replace('.', '٫').toPersianDigits()
            } else {
                "${kb.toInt().coerceAtLeast(1).toPersianDigits()} کیلوبایت"
            }
        }
    }
}
