package com.example.update

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

@Serializable
data class GitHubReleaseResponse(
    val tag_name: String = "",
    val name: String = "",
    val body: String = "",
    val html_url: String = "",
    val published_at: String = "",
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubReleaseAsset> = emptyList()
)

@Serializable
data class GitHubReleaseAsset(
    val name: String = "",
    val size: Long = 0L,
    val browser_download_url: String = "",
    val digest: String? = null
)

data class GitHubReleaseUpdate(
    val tagName: String,
    val title: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val publishedAt: String,
    val apkName: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val sha256AssetUrl: String?,
    val inlineSha256: String?
)

sealed interface UpdateCheckOutcome {
    data class UpdateAvailable(val release: GitHubReleaseUpdate) : UpdateCheckOutcome
    data class UpToDate(val currentVersion: String, val latestTag: String) : UpdateCheckOutcome
    data class Error(val message: String) : UpdateCheckOutcome
}

data class VerifiedApkResult(
    val apkUri: Uri,
    val fileName: String,
    val sha256Hex: String
)

class GitHubUpdateManager(private val context: Context) {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .addNetworkInterceptor { chain ->
            val request = chain.request()
            if (!isTrustedGitHubUrl(request.url.toString())) {
                throw IOException("Blocked untrusted download host: ${request.url.host}")
            }
            chain.proceed(request)
        }
        .build()

    suspend fun checkForUpdates(
        currentVersionName: String = BuildConfig.VERSION_NAME
    ): UpdateCheckOutcome = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url(LATEST_RELEASE_API_URL)
                .addHeader("Accept", "application/vnd.github+json")
                .addHeader("User-Agent", "HisabBee-Android/${BuildConfig.VERSION_NAME}")
                .get()
                .build()

            httpClient.newCall(req).execute().use { resp ->
                when (resp.code) {
                    404 -> return@withContext UpdateCheckOutcome.Error(
                        "No published GitHub releases found yet for $GITHUB_OWNER/$GITHUB_REPO."
                    )
                    403, 429 -> return@withContext UpdateCheckOutcome.Error(
                        "GitHub rate limit reached. Please try again in a few minutes."
                    )
                }
                if (!resp.isSuccessful) {
                    return@withContext UpdateCheckOutcome.Error(
                        "Unable to check GitHub releases (HTTP ${resp.code})."
                    )
                }
                val body = readBoundedText(resp, MAX_RELEASE_JSON_BYTES)
                    ?: return@withContext UpdateCheckOutcome.Error("Empty response from GitHub Releases.")
                parseLatestRelease(body, currentVersionName)
            }
        } catch (e: IOException) {
            UpdateCheckOutcome.Error(e.localizedMessage ?: "Network error while checking for updates.")
        } catch (_: Exception) {
            UpdateCheckOutcome.Error("Could not parse release metadata from GitHub.")
        }
    }

    suspend fun downloadAndVerifyUpdate(
        release: GitHubReleaseUpdate,
        onStageChange: (String) -> Unit,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<VerifiedApkResult> = withContext(Dispatchers.IO) {
        try {
            if (!isTrustedGitHubUrl(release.apkDownloadUrl)) {
                return@withContext Result.failure(SecurityException("Untrusted APK download URL."))
            }

            onStageChange("Fetching SHA-256 checksum...")
            val expectedSha256 = resolveExpectedSha256(release)
                ?: return@withContext Result.failure(
                    IllegalStateException(
                        "Missing SHA-256 verification checksum for this release. Download manually from GitHub Releases instead."
                    )
                )

            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            updatesDir.listFiles()?.forEach { oldFile ->
                oldFile.delete()
            }

            val safeName = release.apkName
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                .ifBlank { "HisabBee-${release.tagName}.apk" }
            val apkFile = File(updatesDir, safeName)

            onStageChange("Downloading ${release.apkName}...")
            val downloadReq = Request.Builder()
                .url(release.apkDownloadUrl)
                .addHeader("Accept", "application/octet-stream")
                .addHeader("User-Agent", "HisabBee-Android/${BuildConfig.VERSION_NAME}")
                .get()
                .build()

            httpClient.newCall(downloadReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IOException("APK download failed (HTTP ${resp.code}).")
                }
                val body = resp.body ?: throw IOException("Empty APK response from GitHub.")
                val reportedLength = body.contentLength()
                if (reportedLength > MAX_APK_BYTES) {
                    throw IOException("Release APK exceeds the 150 MB safety limit.")
                }
                val totalExpected = if (reportedLength > 0L) reportedLength else release.apkSizeBytes.coerceAtLeast(0L)

                body.byteStream().use { input ->
                    FileOutputStream(apkFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var downloaded = 0L
                        var lastReportedBytes = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            downloaded += read
                            if (downloaded > MAX_APK_BYTES) {
                                apkFile.delete()
                                throw IOException("Downloaded APK exceeds the 150 MB safety limit.")
                            }
                            output.write(buffer, 0, read)
                            if (downloaded - lastReportedBytes >= 64 * 1024L || downloaded == totalExpected) {
                                lastReportedBytes = downloaded
                                onProgress(downloaded, totalExpected)
                            }
                        }
                        onProgress(downloaded, totalExpected)
                    }
                }
            }

            onStageChange("Verifying SHA-256 checksum...")
            val actualSha256 = computeSha256(apkFile)
            if (!actualSha256.equals(expectedSha256, ignoreCase = true)) {
                apkFile.delete()
                return@withContext Result.failure(
                    SecurityException("SHA-256 verification failed. The downloaded APK was removed for safety.")
                )
            }

            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            onStageChange("Verified & ready to install")
            Result.success(
                VerifiedApkResult(
                    apkUri = apkUri,
                    fileName = safeName,
                    sha256Hex = actualSha256
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun resolveExpectedSha256(release: GitHubReleaseUpdate): String? {
        release.inlineSha256?.let { inline ->
            parseSha256Text(inline)?.let { return it }
        }
        val checksumUrl = release.sha256AssetUrl ?: return null
        if (!isTrustedGitHubUrl(checksumUrl)) {
            throw SecurityException("Untrusted SHA-256 checksum URL.")
        }
        val req = Request.Builder()
            .url(checksumUrl)
            .addHeader("Accept", "text/plain, application/octet-stream")
            .addHeader("User-Agent", "HisabBee-Android/${BuildConfig.VERSION_NAME}")
            .get()
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IOException("Could not download release SHA-256 checksum (HTTP ${resp.code}).")
            }
            val text = readBoundedText(resp, MAX_CHECKSUM_BYTES) ?: return null
            return parseSha256Text(text)
        }
    }

    private fun readBoundedText(response: Response, maxBytes: Int): String? {
        val body = response.body ?: return null
        val contentLength = body.contentLength()
        if (contentLength > maxBytes) {
            throw IOException("GitHub response exceeds the safety size limit.")
        }
        body.byteStream().use { input ->
            val buffer = ByteArray(4096)
            val output = ByteArrayOutputStream()
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                total += read
                if (total > maxBytes) {
                    throw IOException("GitHub response exceeds the safety size limit.")
                }
                output.write(buffer, 0, read)
            }
            return output.toString(Charsets.UTF_8.name())
        }
    }

    companion object {
        const val GITHUB_OWNER = "al-amin404"
        const val GITHUB_REPO = "LedgerFlow"
        const val LATEST_RELEASE_API_URL =
            "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
        const val RELEASES_PAGE_URL =
            "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases"

        private const val MAX_RELEASE_JSON_BYTES = 512 * 1024
        private const val MAX_CHECKSUM_BYTES = 4 * 1024
        private const val MAX_APK_BYTES = 150 * 1024 * 1024L

        private val TRUSTED_HOSTS = setOf(
            "api.github.com",
            "github.com",
            "objects.githubusercontent.com",
            "release-assets.githubusercontent.com",
            "github-releases.githubusercontent.com"
        )

        private val json = Json { ignoreUnknownKeys = true }
        private val SHA256_REGEX = Regex("\\b([a-fA-F0-9]{64})\\b")

        fun isTrustedGitHubUrl(url: String): Boolean {
            val parsed = url.toHttpUrlOrNull() ?: return false
            if (!parsed.isHttps) return false
            val host = parsed.host.lowercase()
            return host in TRUSTED_HOSTS
        }

        fun parseSha256Text(raw: String): String? {
            return SHA256_REGEX.find(raw)?.groupValues?.getOrNull(1)?.lowercase()
        }

        fun computeSha256(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(8192)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    digest.update(buffer, 0, read)
                }
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }

        fun parseVersionSegments(rawVersion: String): List<Int> {
            val clean = rawVersion.trim()
                .removePrefix("v")
                .removePrefix("V")
                .substringBefore('-')
                .substringBefore('+')
            if (clean.isBlank()) return emptyList()
            return clean.split('.').mapNotNull { part ->
                part.takeWhile { it.isDigit() }.toIntOrNull()
            }
        }

        fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
            val remote = parseVersionSegments(remoteTag)
            val current = parseVersionSegments(currentVersion)
            if (remote.isEmpty() || current.isEmpty()) return false

            val maxLen = maxOf(remote.size, current.size)
            for (i in 0 until maxLen) {
                val r = remote.getOrElse(i) { 0 }
                val c = current.getOrElse(i) { 0 }
                if (r > c) return true
                if (r < c) return false
            }

            // Equal numeric core: never replace stable with a pre-release tag of same version
            val remoteIsPrerelease = remoteTag.contains('-')
            val currentIsPrerelease = currentVersion.contains('-')
            return !remoteIsPrerelease && currentIsPrerelease
        }

        fun parseLatestRelease(
            jsonBody: String,
            currentVersionName: String
        ): UpdateCheckOutcome {
            val dto = json.decodeFromString<GitHubReleaseResponse>(jsonBody)
            if (dto.draft || dto.prerelease || dto.tag_name.isBlank()) {
                return UpdateCheckOutcome.UpToDate(
                    currentVersion = currentVersionName,
                    latestTag = currentVersionName
                )
            }

            if (!isNewerVersion(dto.tag_name, currentVersionName)) {
                return UpdateCheckOutcome.UpToDate(
                    currentVersion = currentVersionName,
                    latestTag = dto.tag_name
                )
            }

            val apkAsset = dto.assets.firstOrNull { asset ->
                asset.name.endsWith(".apk", ignoreCase = true) &&
                    isTrustedGitHubUrl(asset.browser_download_url)
            } ?: return UpdateCheckOutcome.Error(
                "Release ${dto.tag_name} does not contain an APK asset yet."
            )

            val expectedShaAssetName = "${apkAsset.name}.sha256"
            val shaAsset = dto.assets.firstOrNull { asset ->
                asset.name.equals(expectedShaAssetName, ignoreCase = true) &&
                    isTrustedGitHubUrl(asset.browser_download_url)
            } ?: dto.assets.firstOrNull { asset ->
                asset.name.endsWith(".sha256", ignoreCase = true) &&
                    isTrustedGitHubUrl(asset.browser_download_url)
            }

            val inlineSha = apkAsset.digest?.let { parseSha256Text(it) }
            val safeHtmlUrl = dto.html_url.takeIf { isTrustedGitHubUrl(it) } ?: RELEASES_PAGE_URL

            return UpdateCheckOutcome.UpdateAvailable(
                GitHubReleaseUpdate(
                    tagName = dto.tag_name,
                    title = dto.name.ifBlank { "HisabBee ${dto.tag_name}" },
                    releaseNotes = dto.body.ifBlank { "Bug fixes and improvements." },
                    htmlUrl = safeHtmlUrl,
                    publishedAt = dto.published_at,
                    apkName = apkAsset.name,
                    apkDownloadUrl = apkAsset.browser_download_url,
                    apkSizeBytes = apkAsset.size,
                    sha256AssetUrl = shaAsset?.browser_download_url,
                    inlineSha256 = inlineSha
                )
            )
        }
    }
}
