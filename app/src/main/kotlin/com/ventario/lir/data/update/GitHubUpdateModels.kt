package com.ventario.lir.data.update

import kotlinx.serialization.Serializable

const val GITHUB_OWNER = "Dreftian"
const val GITHUB_REPO = "Foxtro"
const val RELEASES_PAGE_URL = "https://github.com/Dreftian/Foxtro/releases"
const val LATEST_RELEASE_API_URL = "https://api.github.com/repos/Dreftian/Foxtro/releases/latest"

/**
 * Metadata for an installable Foxtro APK release published on GitHub Releases.
 */
@Serializable
data class GitHubReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseName: String,
    val body: String,
    val htmlUrl: String,
    val publishedAt: String,
    val apkAssetName: String,
    val apkDownloadUrl: String,
    val apkApiAssetUrl: String,
    val apkSizeBytes: Long,
    val expectedSha256: String?,
)

/**
 * Outcome of checking GitHub Releases for a newer Foxtro APK version.
 */
sealed interface UpdateCheckResult {
    data class UpToDate(
        val currentVersion: String,
        val latestTag: String,
        val htmlUrl: String,
        val checkedAtEpochMs: Long,
    ) : UpdateCheckResult

    data class UpdateAvailable(
        val currentVersion: String,
        val release: GitHubReleaseInfo,
        val checkedAtEpochMs: Long,
    ) : UpdateCheckResult

    data class Error(
        val message: String,
        val isAuthOrPrivateRepo: Boolean = false,
        val httpCode: Int? = null,
    ) : UpdateCheckResult
}
