package com.ventario.lir.data.update

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

internal data class ParsedReleasePayload(
    val release: GitHubReleaseInfo,
    val checksumDownloadUrl: String?,
    val checksumApiAssetUrl: String?,
)

/**
 * Checks GitHub Releases for `Dreftian/Foxtro`, downloads release APKs (public or token-authenticated),
 * verifies SHA-256 digests, and constructs Android installation intents.
 */
object GitHubUpdateService {

    const val GITHUB_OWNER = com.ventario.lir.data.update.GITHUB_OWNER
    const val GITHUB_REPO = com.ventario.lir.data.update.GITHUB_REPO
    const val RELEASES_PAGE_URL = com.ventario.lir.data.update.RELEASES_PAGE_URL
    const val LATEST_RELEASE_API_URL = com.ventario.lir.data.update.LATEST_RELEASE_API_URL

    private const val GITHUB_API_VERSION = "2022-11-28"
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 30_000
    private const val MAX_REDIRECTS = 5
    private const val BUFFER_SIZE = 8 * 1024
    private const val UPDATES_SUBDIR = "updates"
    private const val CHECKSUMS_ASSET_NAME = "SHA256SUMS.txt"
    private const val APK_MIME_TYPE = "application/vnd.android.package-archive"

    private val REDIRECT_CODES = setOf(
        HttpURLConnection.HTTP_MOVED_PERM,
        HttpURLConnection.HTTP_MOVED_TEMP,
        HttpURLConnection.HTTP_SEE_OTHER,
        307,
        308,
    )

    private val SHA256_HEX_REGEX = Regex("^[0-9a-fA-F]{64}$")
    private val SHA256_SUM_LINE_REGEX = Regex("^([0-9a-fA-F]{64})\\s+\\*?(.+)$")

    private val jsonCodec = Json {
        ignoreUnknownKeys = true
    }

    @Serializable
    private data class GitHubReleaseDto(
        @SerialName("tag_name")
        val tagName: String = "",
        val name: String? = null,
        val body: String? = null,
        @SerialName("html_url")
        val htmlUrl: String? = null,
        @SerialName("published_at")
        val publishedAt: String? = null,
        val assets: List<GitHubAssetDto> = emptyList(),
    )

    @Serializable
    private data class GitHubAssetDto(
        val url: String = "",
        val name: String = "",
        val size: Long = 0L,
        val digest: String? = null,
        @SerialName("browser_download_url")
        val browserDownloadUrl: String = "",
    )

    private data class SemVer(
        val core: List<Long>,
        val preRelease: List<String>?,
    ) : Comparable<SemVer> {
        override fun compareTo(other: SemVer): Int {
            val maxLen = maxOf(core.size, other.core.size)
            for (i in 0 until maxLen) {
                val left = core.getOrElse(i) { 0L }
                val right = other.core.getOrElse(i) { 0L }
                if (left != right) return left.compareTo(right)
            }
            val leftPre = preRelease
            val rightPre = other.preRelease
            return when {
                leftPre == null && rightPre == null -> 0
                leftPre == null -> 1
                rightPre == null -> -1
                else -> comparePreRelease(leftPre, rightPre)
            }
        }
    }

    fun normalizeVersion(raw: String): String =
        raw.trim().replaceFirst(Regex("^[vV]+"), "").trim()

    fun isNewerVersion(remoteTagOrVersion: String, currentVersion: String): Boolean {
        val remote = parseSemVer(remoteTagOrVersion) ?: return false
        val current = parseSemVer(currentVersion) ?: return false
        return remote > current
    }

    fun parseLatestReleaseJson(jsonText: String): GitHubReleaseInfo? =
        parseLatestReleaseWithChecksumAsset(jsonText)?.release

    internal fun parseLatestReleaseWithChecksumAsset(jsonText: String): ParsedReleasePayload? {
        if (jsonText.isBlank()) return null
        val dto = runCatching { jsonCodec.decodeFromString<GitHubReleaseDto>(jsonText) }
            .getOrNull() ?: return null

        val tagName = dto.tagName.trim()
        if (tagName.isEmpty()) return null

        val apkAssets = dto.assets.filter { asset ->
            asset.name.trim().endsWith(".apk", ignoreCase = true) &&
                (asset.browserDownloadUrl.isNotBlank() || asset.url.isNotBlank())
        }
        val apkAsset = apkAssets.firstOrNull {
            it.name.trim().startsWith("Foxtro-", ignoreCase = true)
        } ?: apkAssets.firstOrNull() ?: return null

        val checksumAsset = dto.assets.firstOrNull { asset ->
            asset.name.trim().equals(CHECKSUMS_ASSET_NAME, ignoreCase = true) &&
                (asset.browserDownloadUrl.isNotBlank() || asset.url.isNotBlank())
        }

        val release = GitHubReleaseInfo(
            tagName = tagName,
            versionName = normalizeVersion(tagName),
            releaseName = dto.name?.trim()?.takeIf { it.isNotEmpty() } ?: tagName,
            body = dto.body.orEmpty(),
            htmlUrl = dto.htmlUrl?.trim()?.takeIf { it.isNotEmpty() }
                ?: "$RELEASES_PAGE_URL/tag/$tagName",
            publishedAt = dto.publishedAt.orEmpty(),
            apkAssetName = apkAsset.name.trim(),
            apkDownloadUrl = apkAsset.browserDownloadUrl.trim(),
            apkApiAssetUrl = apkAsset.url.trim(),
            apkSizeBytes = apkAsset.size,
            expectedSha256 = parseDigestSha256(apkAsset.digest),
        )

        return ParsedReleasePayload(
            release = release,
            checksumDownloadUrl = checksumAsset?.browserDownloadUrl?.trim()?.takeIf { it.isNotEmpty() },
            checksumApiAssetUrl = checksumAsset?.url?.trim()?.takeIf { it.isNotEmpty() },
        )
    }

    fun parseSha256Sums(sumsText: String, targetFileName: String): String? {
        val target = targetFileName.trim()
        if (sumsText.isBlank() || target.isEmpty()) return null

        for (rawLine in sumsText.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            val match = SHA256_SUM_LINE_REGEX.matchEntire(line) ?: continue
            val hash = match.groupValues[1].lowercase(Locale.ROOT)
            val fileSpec = match.groupValues[2].trim()
            val fileName = fileSpec.substringAfterLast('/').substringAfterLast('\\')
            if (fileName == target) {
                return hash
            }
        }
        return null
    }

    fun computeSha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(BUFFER_SIZE)
        file.inputStream().use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(Locale.ROOT, it) }
    }

    suspend fun checkForUpdates(
        currentVersion: String,
        token: String? = null,
        apiUrl: String = LATEST_RELEASE_API_URL,
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val cleanToken = token?.trim()?.takeIf { it.isNotEmpty() }
        val userAgent = userAgent(currentVersion)

        try {
            val connection = openFollowingRedirects(
                initialUrl = apiUrl,
                accept = "application/vnd.github+json",
                userAgent = userAgent,
                token = cleanToken,
                isGitHubApiRequest = true,
            )
            val code: Int
            val body: String
            try {
                code = connection.responseCode
                body = (if (code in 200..299) connection.inputStream else connection.errorStream)
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    .orEmpty()
            } finally {
                connection.disconnect()
            }

            if (code in setOf(401, 403, 404)) {
                return@withContext UpdateCheckResult.Error(
                    message = authOrPrivateRepoMessage(code, cleanToken != null),
                    isAuthOrPrivateRepo = true,
                    httpCode = code,
                )
            }

            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error(
                    message = "GitHub respondió con HTTP $code al comprobar actualizaciones.",
                    isAuthOrPrivateRepo = false,
                    httpCode = code,
                )
            }

            val parsed = parseLatestReleaseWithChecksumAsset(body)
                ?: return@withContext UpdateCheckResult.Error(
                    message = "El release más reciente de $GITHUB_OWNER/$GITHUB_REPO no incluye un APK descargable.",
                    isAuthOrPrivateRepo = false,
                    httpCode = code,
                )

            var release = parsed.release
            if (release.expectedSha256 == null) {
                val fallbackSha = fetchChecksumFallback(
                    parsed = parsed,
                    token = cleanToken,
                    userAgent = userAgent,
                )
                if (fallbackSha != null) {
                    release = release.copy(expectedSha256 = fallbackSha)
                }
            }

            val checkedAt = System.currentTimeMillis()
            if (isNewerVersion(release.tagName, currentVersion)) {
                UpdateCheckResult.UpdateAvailable(
                    currentVersion = currentVersion,
                    release = release,
                    checkedAtEpochMs = checkedAt,
                )
            } else {
                UpdateCheckResult.UpToDate(
                    currentVersion = currentVersion,
                    latestTag = release.tagName,
                    htmlUrl = release.htmlUrl,
                    checkedAtEpochMs = checkedAt,
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            UpdateCheckResult.Error(
                message = t.message?.takeIf { it.isNotBlank() }
                    ?: "No se pudo conectar con GitHub para buscar actualizaciones.",
                isAuthOrPrivateRepo = false,
                httpCode = null,
            )
        }
    }

    suspend fun downloadApk(
        context: Context,
        release: GitHubReleaseInfo,
        token: String? = null,
        onProgress: (Float) -> Unit = {},
    ): Result<File> = withContext(Dispatchers.IO) {
        val cleanToken = token?.trim()?.takeIf { it.isNotEmpty() }
        val updatesDir = File(context.cacheDir, UPDATES_SUBDIR).apply { mkdirs() }
        cleanOldUpdateFiles(updatesDir)

        val safeName = File(release.apkAssetName).name.ifBlank { "foxtro-update.apk" }
        val targetFile = File(updatesDir, safeName)
        val partFile = File(updatesDir, "$safeName.part")

        val useApiAsset = cleanToken != null && release.apkApiAssetUrl.isNotBlank()
        val downloadUrl = when {
            useApiAsset -> release.apkApiAssetUrl
            release.apkDownloadUrl.isNotBlank() -> release.apkDownloadUrl
            else -> release.apkApiAssetUrl
        }
        val requestToken = if (useApiAsset) cleanToken else null

        if (downloadUrl.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("El release no tiene una URL de descarga para el APK."),
            )
        }

        try {
            onProgress(0f)
            val connection = openFollowingRedirects(
                initialUrl = downloadUrl,
                accept = "application/octet-stream",
                userAgent = userAgent(release.versionName),
                token = requestToken,
            )
            try {
                val code = connection.responseCode
                if (code !in 200..299) {
                    throw IllegalStateException("No se pudo descargar el APK (HTTP $code).")
                }

                val totalBytes = connection.contentLengthLong.takeIf { it > 0L }
                    ?: release.apkSizeBytes

                var downloaded = 0L
                var lastReportedProgress = 0f
                val buffer = ByteArray(BUFFER_SIZE)

                connection.inputStream.use { input ->
                    partFile.outputStream().use { output ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0L) {
                                val progress = (downloaded.toFloat() / totalBytes.toFloat())
                                    .coerceIn(0f, 1f)
                                if (progress - lastReportedProgress >= 0.01f || progress >= 1f) {
                                    lastReportedProgress = progress
                                    onProgress(progress)
                                }
                            }
                        }
                        output.flush()
                    }
                }
            } finally {
                connection.disconnect()
            }

            if (targetFile.exists()) {
                targetFile.delete()
            }
            if (!partFile.renameTo(targetFile)) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }

            val expectedSha = release.expectedSha256?.trim()?.takeIf { it.isNotEmpty() }
            if (expectedSha != null) {
                val actualSha = computeSha256Hex(targetFile)
                if (!actualSha.equals(expectedSha, ignoreCase = true)) {
                    targetFile.delete()
                    throw SecurityException(
                        "La suma SHA-256 del APK descargado no coincide con el release.",
                    )
                }
            }

            onProgress(1f)
            Result.success(targetFile)
        } catch (ce: CancellationException) {
            partFile.delete()
            targetFile.delete()
            throw ce
        } catch (t: Throwable) {
            partFile.delete()
            targetFile.delete()
            Result.failure(t)
        }
    }

    fun canInstallUnknownApps(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        return context.packageManager.canRequestPackageInstalls()
    }

    fun buildUnknownSourcesSettingsIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        ).apply {
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }

    fun buildInstallIntent(context: Context, apkFile: File): Intent {
        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, APK_MIME_TYPE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private suspend fun fetchChecksumFallback(
        parsed: ParsedReleasePayload,
        token: String?,
        userAgent: String,
    ): String? {
        val useApiUrl = token != null && !parsed.checksumApiAssetUrl.isNullOrBlank()
        val checksumUrl = when {
            useApiUrl -> parsed.checksumApiAssetUrl
            !parsed.checksumDownloadUrl.isNullOrBlank() -> parsed.checksumDownloadUrl
            else -> parsed.checksumApiAssetUrl
        } ?: return null

        val accept = if (useApiUrl) "application/octet-stream" else "text/plain, application/octet-stream"
        val effectiveToken = if (useApiUrl) token else null

        return try {
            val connection = openFollowingRedirects(
                initialUrl = checksumUrl,
                accept = accept,
                userAgent = userAgent,
                token = effectiveToken,
            )
            try {
                if (connection.responseCode !in 200..299) return null
                val sumsText = connection.inputStream.bufferedReader().use { it.readText() }
                parseSha256Sums(sumsText, parsed.release.apkAssetName)
            } finally {
                connection.disconnect()
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            null
        }
    }

    private fun openFollowingRedirects(
        initialUrl: String,
        accept: String,
        userAgent: String,
        token: String?,
        isGitHubApiRequest: Boolean = false,
        maxRedirects: Int = MAX_REDIRECTS,
    ): HttpURLConnection {
        var currentUrl = URL(initialUrl)
        var sameOriginHost = true

        for (hop in 0..maxRedirects) {
            val connection = currentUrl.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.instanceFollowRedirects = false
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.setRequestProperty("Accept", accept)
            connection.setRequestProperty("User-Agent", userAgent)
            if (isGitHubApiRequest && sameOriginHost) {
                connection.setRequestProperty("X-GitHub-Api-Version", GITHUB_API_VERSION)
            }
            if (sameOriginHost && !token.isNullOrBlank()) {
                connection.setRequestProperty("Authorization", "Bearer $token")
            }

            val code = try {
                connection.responseCode
            } catch (t: Throwable) {
                connection.disconnect()
                throw t
            }

            if (code in REDIRECT_CODES) {
                val location = connection.getHeaderField("Location")
                connection.disconnect()
                if (location.isNullOrBlank() || hop == maxRedirects) {
                    throw IOException("Demasiadas redirecciones o cabecera Location vacía (HTTP $code).")
                }
                val nextUrl = URL(currentUrl, location)
                if (!nextUrl.host.equals(currentUrl.host, ignoreCase = true)) {
                    sameOriginHost = false
                }
                currentUrl = nextUrl
                continue
            }

            return connection
        }

        throw IOException("Se superó el límite de redirecciones al conectar con GitHub.")
    }

    private fun cleanOldUpdateFiles(updatesDir: File) {
        updatesDir.listFiles()?.forEach { file ->
            if (
                file.isFile &&
                (file.name.endsWith(".apk", ignoreCase = true) ||
                    file.name.endsWith(".apk.part", ignoreCase = true))
            ) {
                file.delete()
            }
        }
    }

    private fun parseDigestSha256(digest: String?): String? {
        val raw = digest?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val hex = if (raw.startsWith("sha256:", ignoreCase = true)) {
            raw.substringAfter(':').trim()
        } else {
            raw
        }
        return hex.takeIf { SHA256_HEX_REGEX.matches(it) }?.lowercase(Locale.ROOT)
    }

    private fun parseSemVer(raw: String): SemVer? {
        val normalized = normalizeVersion(raw).substringBefore('+').trim()
        if (normalized.isEmpty()) return null

        val dashIndex = normalized.indexOf('-')
        val corePart = if (dashIndex >= 0) normalized.substring(0, dashIndex) else normalized
        val prePart = if (dashIndex >= 0) normalized.substring(dashIndex + 1).trim() else ""

        val coreSegments = corePart.split('.')
        if (coreSegments.isEmpty()) return null
        val coreNumbers = coreSegments.map { segment ->
            segment.toLongOrNull() ?: return null
        }
        val preIdentifiers = prePart
            .takeIf { it.isNotEmpty() }
            ?.split('.')
            ?.filter { it.isNotEmpty() }
            ?.takeIf { it.isNotEmpty() }

        return SemVer(core = coreNumbers, preRelease = preIdentifiers)
    }

    private fun comparePreRelease(left: List<String>, right: List<String>): Int {
        val minLen = minOf(left.size, right.size)
        for (i in 0 until minLen) {
            val l = left[i]
            val r = right[i]
            if (l == r) continue
            val lNum = l.toLongOrNull()
            val rNum = r.toLongOrNull()
            return when {
                lNum != null && rNum != null -> lNum.compareTo(rNum)
                lNum != null -> -1
                rNum != null -> 1
                else -> l.compareTo(r, ignoreCase = true)
            }
        }
        return left.size.compareTo(right.size)
    }

    private fun userAgent(version: String): String {
        val cleanVersion = normalizeVersion(version).ifBlank { "1.0.0" }
        return "Foxtro-Android/$cleanVersion"
    }

    private fun authOrPrivateRepoMessage(httpCode: Int, hasToken: Boolean): String = when (httpCode) {
        401 -> "Token de GitHub rechazado o expirado (HTTP 401). Configura un token válido para $GITHUB_OWNER/$GITHUB_REPO."
        403 -> if (hasToken) {
            "Acceso denegado o límite de API excedido (HTTP 403) en $GITHUB_OWNER/$GITHUB_REPO. Verifica los permisos del token."
        } else {
            "Acceso denegado o límite de API alcanzado (HTTP 403). Si $GITHUB_OWNER/$GITHUB_REPO es privado, configura un token de GitHub."
        }
        else -> if (hasToken) {
            "No se encontró un release público o accesible en $GITHUB_OWNER/$GITHUB_REPO (HTTP 404). Verifica que exista un release publicado y que el token tenga acceso."
        } else {
            "$GITHUB_OWNER/$GITHUB_REPO puede ser privado o no tener un release público todavía (HTTP 404). Configura un token de GitHub o publica el repositorio y su release."
        }
    }
}
